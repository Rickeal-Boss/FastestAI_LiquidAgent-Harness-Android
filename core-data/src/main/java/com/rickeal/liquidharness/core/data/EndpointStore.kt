package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.agent.log.AgentLogStore
import com.rickeal.liquidharness.core.model.ProviderKind
import com.rickeal.liquidharness.core.model.RemoteEndpoint
import com.rickeal.liquidharness.core.model.UiPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.builtins.ListSerializer

/**
 * 端点清单的 CRUD。持久化是一份 JSON 数组（`endpoints.json`），**不含密钥** ——
 * 密钥在 [EndpointSecretStore]，清单里只有 `hasSecret: Boolean`。
 *
 * ## 预置策略（为什么「只种一次」）
 *
 * 首次启动（文件不存在）写入三组预置端点，方便用户开箱即用。但**文件一旦存在就
 * 绝不补种**：用户删掉 Ollama 是因为他不想要，不是因为他没配置好。
 * 「每次启动补齐预置」会让删除操作永远无效，这是最容易被写成 bug 的一条。
 *
 * ## 为什么用固定 id 而不是 `newId()`
 *
 * 预置端点的 id 参与密钥文件名（`secrets/<id>.bin`）与「当前活跃端点」的持久化。
 * 随机 id 每次首启都不同，等于把「活跃端点」指向一个已经不存在的 id。
 */
class EndpointStore(
    private val files: JsonFileStore,
    private val seeds: List<RemoteEndpoint> = defaultSeeds(),
) {

    /** 串行化读改写：两个并发的 upsert 各写一次文件会丢掉其中一次修改。 */
    private val mutex = Mutex()

    /** 内存镜像：任何落盘都同步更新，供 [observe] 做响应式端点观察（W9-01 P1-3）。 */
    private val cache = MutableStateFlow<List<RemoteEndpoint>?>(null)

    suspend fun list(): List<RemoteEndpoint> = mutex.withLock { loadOrSeed() }

    suspend fun get(id: String): RemoteEndpoint? = list().firstOrNull { it.id == id }

    /**
     * W187（外审 P3-1）：**盘上真值**查询（不经 [loadOrSeed] 的 cache 回退、不补种、不动文件）。
     *
     * [get] 在清单存在但解析失败时会回退到内存镜像（取消窗口的旧镜像仍含已删端点 ⇒ 误报「仍在」）；
     * 真值复核必须直接问盘：可读可解析 ⇒ PRESENT / ABSENT；读/解析失败（含文件缺失）⇒ UNKNOWN
     * （真值不明）。W188（外审 P3-1 p3）：缺失与解析失败在 [JsonFileStore.read] 同为 null，单次读盘
     * 即兜住两态（旧形态先 exists 再 read 多一次 IO 且「文件缺失」分支无判据承重）。
     * 只读不动文件：UNKNOWN 不像 [loadOrSeed] 那样另存 `.corrupt` 备份 ⇒ 坏清单现场不保全（W189 注，诊断仅 warn 账）。
     */
    internal suspend fun diskPresence(id: String): DiskPresence {
        val stored = files.read(FILE_NAME, ListSerializer(RemoteEndpoint.serializer()))
            ?: return DiskPresence.UNKNOWN
        return if (stored.any { it.id == id }) DiskPresence.PRESENT else DiskPresence.ABSENT
    }

    /** 同 id 覆盖，否则追加。返回写后的完整清单（按写入顺序）。 */
    suspend fun upsert(endpoint: RemoteEndpoint): List<RemoteEndpoint> = mutex.withLock {
        val current = loadOrSeed()
        val next = if (current.any { it.id == endpoint.id }) {
            current.map { if (it.id == endpoint.id) endpoint else it }
        } else {
            current + endpoint
        }
        persist(next)
        next
    }

    suspend fun remove(id: String): List<RemoteEndpoint> = mutex.withLock {
        val next = loadOrSeed().filterNot { it.id == id }
        persist(next)
        next
    }

    /**
     * 写回**实测**窗口（W5-02 的学习式写回，唯一数据来源是真实运行的 400）。
     *
     * ## 三条约束
     *
     * 1. **只接受正数**：`maximum context length is 0` 之类的报文是网关噪声，
     *    写进去会让预算算式变成 0 ⇒ 下一次 run 必然误熔断。
     * 2. **端点不存在就什么都不做**（返回 null）：调用方可能是在「删端点」之后收到
     *    迟到的失败事件，这里不许把已删的端点复活（不 `upsert`，只 `map`）。
     * 3. **值没变就不落盘**：这个写回会在每次超窗失败后发生，无脑重写文件是白 IO，
     *    而且会让 `endpoints.json` 的 mtime 抖动（诊断时看不出「配置到底改过没有」）。
     *
     * @return 写后的完整清单；`null` = 参数非法 / 端点不存在（**未写盘**）。
     */
    suspend fun recordVerifiedContextLength(id: String, verified: Int): List<RemoteEndpoint>? =
        mutex.withLock {
            if (verified <= 0) return@withLock null
            val current = loadOrSeed()
            val target = current.firstOrNull { it.id == id } ?: return@withLock null
            if (target.verifiedContextLength == verified) return@withLock current
            val next = current.map {
                if (it.id == id) it.copy(verifiedContextLength = verified) else it
            }
            persist(next)
            next
        }

    /**
     * 读文件；**只有文件不存在**才写入预置并返回预置（只发生一次）。
     *
     * ## 为什么必须 `exists()` 分开判（W54 · P0-1）
     *
     * [JsonFileStore.read] 对「文件不存在」与「文件在但解析失败」（坏 JSON / schema 升级 /
     * 写入半截）**都返回 null**。只判 `read != null` 会把后一种当成首次启动，走
     * `persist(seeds)` 把用户已有的 `endpoints.json` 覆盖成三组预置 —— 端点、活跃端点 id、
     * 密钥关联一次全丢，而类头明写「文件一旦存在就绝不补种」。
     *
     * 解析失败时的动作是**只读不种**：原文件一字节不动（另存一份 `.corrupt` 备份），
     * 返回内存镜像或空清单。宁可让用户看到「没有可用端点」，也不替他决定丢掉配置。
     */
    private suspend fun loadOrSeed(): List<RemoteEndpoint> {
        val stored = files.read(FILE_NAME, ListSerializer(RemoteEndpoint.serializer()))
        if (stored != null) {
            cache.value = stored
            return stored
        }
        if (files.exists(FILE_NAME)) {
            val backedUp = files.backup(FILE_NAME)
            AgentLogStore.error(
                "endpoint_store=unreadable file=" + FILE_NAME + " backup=" + backedUp,
            )
            val fallback = cache.value.orEmpty()
            cache.value = fallback
            return fallback
        }
        // 播种失败不该让 `list()` 抛：此时内存里仍有一份可用的预置清单。
        // 真正的用户写操作（upsert / remove / recordVerified）必须显式失败，见 [persist]。
        if (!files.write(FILE_NAME, ListSerializer(RemoteEndpoint.serializer()), seeds)) {
            AgentLogStore.error("endpoint_store=seed_write_failed file=" + FILE_NAME)
        }
        cache.value = seeds
        return seeds
    }

    /**
     * 写盘并把内存镜像推进到新值。
     *
     * **写失败必须抛**（W54 · P0-1 第二条）：[JsonFileStore.write] 用返回值表达失败，
     * 旧实现丢弃返回值 ⇒ UI 显示「保存成功」、重启后配置消失。
     * [EndpointSaveException] 继承 `IOException`，`SettingsViewModel` 的既有
     * `catch (EndpointSaveException)` / `catch (IOException)` 两条分支都能接住。
     */
    private suspend fun persist(endpoints: List<RemoteEndpoint>) {
        if (!files.write(FILE_NAME, ListSerializer(RemoteEndpoint.serializer()), endpoints)) {
            throw EndpointSaveException(
                EndpointSaveError.SAVE_FAILED,
                "endpoint list write failed: " + FILE_NAME,
            )
        }
        cache.value = endpoints
    }

    /**
     * 响应式观察端点清单（W9-01 P1-3）。冷流：订阅即读盘并持续转发后续落盘。
     * 落盘点（[persist]）同步更新 [cache]，故同一进程内任何 upsert / remove /
     * recordVerifiedContextLength 都会让订阅者立即拿到新清单 —— 活跃端点能力位
     * （supportsVision 等）变化不再依赖页面重入才被读到（修复 P1-3 的根因）。
     */
    fun observe(): Flow<List<RemoteEndpoint>> = flow {
        loadOrSeed() // 预热 cache
        emitAll(cache.filterNotNull())
    }

    companion object {
        const val FILE_NAME: String = "endpoints.json"

        /** 预置 id 是稳定契约（密钥文件名 / 活跃端点引用），不要改成随机值。 */
        const val SEED_OPENAI: String = "seed-openai"
        const val SEED_DEEPSEEK: String = "seed-deepseek"
        const val SEED_OLLAMA: String = "seed-ollama"

        /**
         * 三组预置。`allowPrivateNetwork` 只对 Ollama 打开 ——
         * 它是本机 / 局域网地址（模拟器访问宿主机是 `10.0.2.2`），
         * 其余两家是公网 https，保持 fail-closed。
         */
        fun defaultSeeds(): List<RemoteEndpoint> = listOf(
            RemoteEndpoint(
                id = SEED_OPENAI,
                name = "OpenAI",
                kind = ProviderKind.OPENAI_COMPATIBLE,
                preset = UiPreset.OPENAI,
                baseUrl = "https://api.openai.com/v1",
                modelId = "gpt-4o-mini",
                contextLength = 128_000,
                maxOutputTokens = 16_384,
                supportsTools = true,
                supportsReasoning = false,
            ),
            RemoteEndpoint(
                id = SEED_DEEPSEEK,
                name = "DeepSeek",
                kind = ProviderKind.OPENAI_COMPATIBLE,
                preset = UiPreset.DEEPSEEK,
                baseUrl = "https://api.deepseek.com/v1",
                modelId = "deepseek-chat",
                contextLength = 65_536,
                maxOutputTokens = 8_192,
                supportsTools = true,
                supportsReasoning = false,
            ),
            RemoteEndpoint(
                id = SEED_OLLAMA,
                name = "Ollama (local)",
                kind = ProviderKind.OPENAI_COMPATIBLE,
                preset = UiPreset.OLLAMA_LOCAL,
                baseUrl = "http://10.0.2.2:11434/v1",
                modelId = "llama3.1",
                contextLength = 32_768,
                maxOutputTokens = 4_096,
                supportsTools = false,
                supportsReasoning = false,
                allowPrivateNetwork = true,
            ),
        )
    }
}

/** W187：端点清单的盘上真值三态（见 [EndpointStore.diskPresence]）。UNKNOWN = 清单缺失或读/解析失败。 */
internal enum class DiskPresence { PRESENT, ABSENT, UNKNOWN }
