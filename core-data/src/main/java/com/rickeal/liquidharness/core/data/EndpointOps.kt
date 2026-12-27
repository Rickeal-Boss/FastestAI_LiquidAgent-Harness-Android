package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.agent.AgentRunner
import com.rickeal.liquidharness.core.agent.log.AgentLogStore
import com.rickeal.liquidharness.core.model.RemoteEndpoint
import com.rickeal.liquidharness.core.net.UnsafeUrlException
import com.rickeal.liquidharness.core.net.UrlGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import java.io.IOException

/**
 * 端点写操作（保存 / 学习式窗口写回 / 删除）—— W101 从 `AppContainer` 外提。
 *
 * 为什么搬出来：`AppContainer` 撞 G10 单文件 400 行（装配点，E 批还要在 `buildTools`
 * 注册两个工具）。搬的判据是「这三件事都是**对同一组依赖**（端点清单 / 密钥 / 设置 /
 * runner 缓存）的四步写序列」，与容器装配零耦合；容器保留同名一行门面 ⇒ 调用点零改动。
 *
 * 顺序与失败语义的完整理由见各方法 KDoc（它们原本就写在 `AppContainer` 里，逐字搬迁）。
 */
internal class EndpointOps(
    private val endpoints: EndpointStore,
    private val secrets: EndpointSecretStore,
    private val settings: SettingsRepository,
    private val runners: RunnerCache<AgentRunner>,
) {

    /**
     * 保存端点 + 密钥，并保证「首次保存的端点自动成为活跃端点」。
     *
     * 顺序是有讲究的：**先判 URL → 再落密钥 → 最后写清单**。
     * - 先判 URL：不安全的目标不许进清单（否则它会成为「已保存但一发请求就被拦」的僵尸端点）；
     * - 密钥写失败必须抛错：Keystore 异常时静默返回会让用户以为 key 存上了，
     *   之后每次请求都 401，排查方向完全错（`04-risk-register.md` R11）；
     * - 写成功但**解不开**（`hasUsable=false`）同样抛错，且**不回滚密文**：
     *   删掉会丢失「为什么解不开」的现场（Keystore 被清 / 密文被截断 / 换机恢复），
     *   而下次保存会原地覆盖。保留一份不可用密文的风险，低于失去唯一的诊断线索。
     * - 清单最后写：`hasSecret` 要按**写完之后**的真实状态回写，否则列表页的
     *   「已保存密钥」标记永远是 false（旧实现的缺陷）。
     *
     * ## `hasSecret` 用 `hasUsable` 而不是 `hasFile`（W2 外审 §四.1）
     *
     * `hasFile` 只判文件存在：写盘成功但**用当前 Keystore 解不开**时它会返回 true，
     * 于是清单写 `hasSecret=true`、UI 显示「已配置」，而每次请求必然 401。
     * 这里改成写完立刻真解密一次：
     * - 解不开 ⇒ 抛 [EndpointSaveError.SECRET_WRITE_FAILED]（「写了但用不了」必须说出来，
     *   比静默 hasSecret=true 诚实）；
     * - 解得开 ⇒ `hasSecret=true`，与「发请求时真的能取到密钥」同源。
     */
    suspend fun save(endpoint: RemoteEndpoint, apiKey: String?): List<RemoteEndpoint> {
        val safeUrl = try {
            UrlGuard.requireAllowed(endpoint.baseUrl, endpoint.allowPrivateNetwork)
        } catch (e: UnsafeUrlException) {
            // 只把原因码带出去，不把 core-net 的类型泄漏到 UI 层。
            throw EndpointSaveException(EndpointSaveError.UNSAFE_URL, e.message ?: e.reason.name)
        }
        val normalized = endpoint.copy(baseUrl = safeUrl)

        val hasSecret = withContext(Dispatchers.IO) {
            // W196：密钥 trim 后再加密落盘 —— 与 name / baseUrl / modelId 同口径（粘贴带尾随空白的 key 必 401）。
            if (apiKey != null && !secrets.write(normalized.id, apiKey.trim())) {
                throw EndpointSaveException(
                    EndpointSaveError.SECRET_WRITE_FAILED,
                    "failed to persist api key",
                )
            }
            val usable = secrets.hasUsable(normalized.id)
            // 写成功却解不开 = Keystore 刚换过密钥 / 密文被截断。此时回写 hasSecret=true
            // 会制造「显示已配置但请求 401」的假象（R11 的触发信号）。
            if (apiKey != null && !usable) {
                throw EndpointSaveException(
                    EndpointSaveError.SECRET_WRITE_FAILED,
                    "api key written but cannot be decrypted",
                )
            }
            usable
        }

        val saved = endpoints.upsert(normalized.copy(hasSecret = hasSecret))
        // 配置变了 ⇒ 旧 runner 的引擎还指着旧 baseUrl / modelId，必须失效重建。
        // 放在 upsert 之后：保存失败时不该丢掉仍与磁盘一致的那个实例。
        //
        // ⚠️ 必须走 removeIfIdle 而不是 remove（W6 / P2）：无条件 remove 之后下一次
        // getOrBuild 必然重建实例，而重建会换掉 `runMutex` —— 旧实例正跑着一条 run 时，
        // 新实例的锁是空闲的 ⇒ 再发一次就是两条并发 run 写同一份历史。
        // 忙的时候推迟失效：新配置晚一轮生效，好过并发写同一份状态。
        runners.removeIfIdle(normalized.id) { it.isBusy }
        if (settings.activeEndpointId.first() == null) {
            settings.setActiveEndpointId(normalized.id)
        }
        return saved
    }

    /**
     * 把真实运行学到的窗口写回端点（W5-02 的学习式写回终点）。
     *
     * ## 传递链（不新增任何模块边）
     *
     * `OpenAiCompatibleAdapter` 解析 400 的 `maximum context length is N`
     * → `GenerationEvent.Failed.contextLimitHint` → `RunState`
     * → `AgentEvent.Failed.contextLimitHint` → 宿主（`ChatViewModel` 的 run 收尾）
     * → **本方法** → `EndpointStore` → `endpoints.json`。
     *
     * ## 为什么不做「探窗口」请求
     *
     * 要探就必须故意发一个超窗请求（1M ≈ 115 s + 一次计费，免费池上还会撞 429）。
     * 「从真实 400 学习」是唯一可接受的通道，所以本方法只在**真的失败过**之后被调用。
     *
     * ## 为什么要顺手失效 runner 缓存
     *
     * `verifiedContextLength` 参与预算算式，而 runner 的缓存键含整个 endpoint
     * ⇒ 下一次 `agentRunnerFor` 本来就会重建。这里显式失效只是让「值已落盘」与
     * 「缓存已清」同一时刻发生；忙的时候照样推迟（`removeIfIdle`）。
     *
     * @param verified 服务端回报的真实窗口。`<= 0` 一律忽略（网关噪声不许写进预算）。
     */
    suspend fun recordContextLimit(endpointId: String, verified: Int) {
        val updated = endpoints.recordVerifiedContextLength(endpointId, verified) ?: return
        val applied = updated.firstOrNull { it.id == endpointId }?.verifiedContextLength
        AgentLogStore.info(
            "context_limit_learned endpoint=" + endpointId + " verified=" + applied
        )
        runners.removeIfIdle(endpointId) { it.isBusy }
    }

    /**
     * 删端点必须**同时删密钥**：否则 Keystore 里留下一份无主密钥（`01-architecture` §十一）。
     * 先删密钥（失败即抛，清单原样保留 ⇒「端点与密钥均保留」文案为真）；再删清单；
     * 活跃端点回退降级为 best-effort（失败只留痕：端点已删，不得回写成「仍保留」）。
     *
     * ## W183（P2-1）：「密钥已删 + 清单写失败」的复合失败态
     *
     * 先删密钥的顺序在清单写失败时会留下一份「有配置无密钥」的端点（密钥文件已不可逆删除，
     * 清单里 `hasSecret` 仍为 true）。因此删密钥**前**先备份密文：清单写失败时把密文回写
     * 原路径——回写成功 ⇒ 端点与密钥都在，[EndpointSaveError.SAVE_FAILED] 文案为真；
     * 回写也失败 ⇒ 抛 [EndpointSaveError.SECRET_RESTORE_FAILED]，UI 明示「密钥已丢、请重填」。
     * 活跃端点读（`first()`）与写同属一个 best-effort try：读失败同样只留痕，不外泄成
     * 「删除失败、端点仍保留」。
     *
     * ## W185（P2-1 残余）：备份读失败与协程取消两条窄边界
     *
     * - 备份读失败（≠无文件）由 [EndpointSecretStore.readCiphertext] 直接抛
     *   SECRET_WRITE_FAILED：密钥未删、清单原样，「端点与密钥均保留」文案为真；
     * - 回写包 [NonCancellable]：已取消的 Job 上普通 `withContext` 会立即再抛
     *   CancellationException，回写根本不执行（W183 形态在取消窗口的残余）；
     * - `secrets.remove` 与 `endpoints.remove` 的取消窗口都补 `catch (CancellationException)`：
     *   取消 ≠ 清单写失败——按盘上真值复核后再决定回写（W186/W187 订正本段旧措辞），不得留
     *   「密钥已丢 + 端点仍在」且无任何提示。取消路径回写失败无法上屏（协程已取消），落 warn 账。
     *
     * ## W186（外审 P2-1）：「清单写在取消窗口被断」≠「清单未写成功」
     *
     * `JsonFileStore.write` 的 `withContext(Dispatchers.IO)` 可能在 rename **已落盘**后才在
     * 收口抛取消 ⇒ 此时端点已不在清单，无条件回写备份会造出「端点已删、密文复活」的无主密钥。
     * 故 `endpoints.remove` 的取消分支改走 [restoreBackupOnListCancel]：先复核清单真值，
     * 端点仍在才回写；已删则不复位密文（删除已完成）。
     */
    suspend fun delete(id: String): List<RemoteEndpoint> {
        val backup = withContext(Dispatchers.IO) { secrets.readCiphertext(id) }
        val keyRemoved = try {
            withContext(Dispatchers.IO) { secrets.remove(id) }
        } catch (c: CancellationException) {
            // unlink 可能已完成而 withContext 在收口时被取消：密钥已删、清单未动。
            if (backup != null && !restoreBackupNonCancellable(id, backup)) {
                AgentLogStore.warn("endpoint_secret_restore_failed_on_cancel")
            }
            throw c
        }
        if (!keyRemoved) {
            throw EndpointSaveException(EndpointSaveError.SECRET_WRITE_FAILED, "failed to delete api key")
        }
        val remaining = try {
            endpoints.remove(id)
        } catch (e: EndpointSaveException) {
            if (backup != null && !restoreBackupNonCancellable(id, backup)) {
                throw EndpointSaveException(
                    EndpointSaveError.SECRET_RESTORE_FAILED,
                    "endpoint list write failed and secret restore failed",
                )
            }
            throw e
        } catch (c: CancellationException) {
            // W186：清单写在取消窗口被断时 rename 可能已落盘 ⇒ 复核清单真值后再决定回写。
            if (!restoreBackupOnListCancel(endpoints, secrets, id, backup)) {
                AgentLogStore.warn("endpoint_secret_restore_failed_on_cancel")
            }
            throw c
        }
        runners.remove(id)
        try {
            if (settings.activeEndpointId.first() == id) {
                settings.setActiveEndpointId(remaining.firstOrNull()?.id)
            }
        } catch (e: IOException) {
            AgentLogStore.warn("endpoint_active_update_failed")
        }
        return remaining
    }

    /**
     * W185：清单未写成功（或密钥 unlink 已完成但流程被取消）时的密文回写。
     * **必须**在 [NonCancellable] 下执行——取消窗口内普通 withContext 不再执行块体，
     * 回写会静默跳过。@return false = 有备份但回写失败（调用方按恢复失败处置）。
     */
    private suspend fun restoreBackupNonCancellable(id: String, backup: ByteArray): Boolean =
        withContext(NonCancellable + Dispatchers.IO) { secrets.restoreCiphertext(id, backup) }
}

/**
 * W186（外审 P2-1）：`endpoints.remove` 在取消窗口被断时的密文处置。
 *
 * 取消 ≠ 清单写失败：`JsonFileStore.write` 的 `withContext(Dispatchers.IO)` 可能在 rename
 * 已落盘后才在收口抛 `CancellationException`。故回写前先复核**盘上清单真值**
 * （[EndpointStore.diskPresence]，不经 cache 回退——W187 外审 P3-1：解析失败回退的旧镜像
 * 仍含已删端点，会误报「仍在」）：
 * - [DiskPresence.PRESENT] ⇒ 清单写确实未落盘，回写备份密文（`NonCancellable`）；
 * - [DiskPresence.ABSENT] ⇒ 删除已完成，**不**回写（否则 endpoints 已删而 `secrets/<id>.bin` 复活）；
 * - [DiskPresence.UNKNOWN]（清单缺失 / 读或解析失败）⇒ 真值不明按保守方向回写（宁可多留密文，
 *   不可丢密钥）并落 warn 账 `endpoint_list_truth_unknown_on_cancel`。⚠️ 已裁决代价（W187 外审 P3-2）：
 *   若 rename 已落盘（端点已删）而清单随后损坏/被外部截断，本次回写会留下「清单无该端点、密文仍在」
 *   的孤儿密文；只落 warn 账、无后续清理或上屏提示（凭据资产优先保密钥，方向不改）。
 *   UNKNOWN 只读真值查询、不保全 `.corrupt` 现场（[EndpointStore.diskPresence] 只读不动文件，W189 注）。
 *
 * @return false = 需要回写（PRESENT 或 UNKNOWN）但回写失败（调用方落 warn 账）；true = 已恢复或无需回写（backup 为空 / ABSENT）。
 */
internal suspend fun restoreBackupOnListCancel(
    endpoints: EndpointStore,
    secrets: EndpointSecretStore,
    id: String,
    backup: ByteArray?,
): Boolean {
    if (backup == null) return true
    val presence = try {
        withContext(NonCancellable) { endpoints.diskPresence(id) }
    } catch (c: CancellationException) {
        throw c
    } catch (t: Throwable) {
        DiskPresence.UNKNOWN
    }
    if (presence == DiskPresence.ABSENT) return true
    if (presence == DiskPresence.UNKNOWN) AgentLogStore.warn("endpoint_list_truth_unknown_on_cancel")
    return withContext(NonCancellable + Dispatchers.IO) { secrets.restoreCiphertext(id, backup) }
}
