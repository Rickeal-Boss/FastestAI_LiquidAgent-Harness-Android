package com.rickeal.liquidharness.feature.chat

import com.rickeal.liquidharness.core.agent.context.compactTriggerChars
import com.rickeal.liquidharness.core.agent.context.compressTargets
import com.rickeal.liquidharness.core.agent.context.contextLimitOf
import com.rickeal.liquidharness.core.agent.context.shouldApply
import com.rickeal.liquidharness.core.agent.log.AgentLogStore
import com.rickeal.liquidharness.core.agent.policy.AgentPolicy
import com.rickeal.liquidharness.core.agent.tool.tools.planMirrorNeedsRefresh
import com.rickeal.liquidharness.core.agent.tool.tools.planTruthOf
import com.rickeal.liquidharness.core.data.AppContainer
import com.rickeal.liquidharness.core.data.AttachmentImporter
import com.rickeal.liquidharness.core.data.ContextLimitWriteback
import com.rickeal.liquidharness.core.data.contextWindowCap
import com.rickeal.liquidharness.core.data.degradeTo
import com.rickeal.liquidharness.core.data.runIgnoringCancellation
import com.rickeal.liquidharness.core.model.AgentMode
import com.rickeal.liquidharness.core.model.ChatMessage
import com.rickeal.liquidharness.core.model.ConversationIdentity
import com.rickeal.liquidharness.core.model.PlanStep
import com.rickeal.liquidharness.core.model.RemoteEndpoint
import com.rickeal.liquidharness.core.model.branch as branchIdentity
import com.rickeal.liquidharness.core.model.newConversation as newConversationIdentity
import com.rickeal.liquidharness.core.model.switchConversationIdentity
import com.rickeal.liquidharness.core.chat.ChatUiState
import com.rickeal.liquidharness.core.chat.EventReducer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 自动压缩的字符成本当量（分隔卡 / 切点指针 / 一行落账）：256 < MIN_SAVINGS_CHARS/2，
 *  保证净收益达阈值不被成本吃掉；字符量纲，与 W6 L3 硬预算同源，不调 TokenEstimator。 */
private const val AUTO_COMPACT_COST_CHARS = 256

/** 单条消息最多 4 张图：再多会让单次请求的图片 token 吃掉正文预算。 */
private const val MAX_ATTACHMENTS = 4

/**
 * 「会话级」写入动作：手动压缩 / 导入 / 端点重读 / 输入与附件。
 * 从 `ChatViewModel` 拆出是 G10 单文件 500 行的处置（非分层）：这些动作与
 * run / 流式节流 / 审批句柄零耦合，只读一次 `state` 快照、写一次，不碰
 * `runGate` / `flushBuffer` / `pendingApprovalDeferred`。依赖显式注入，故不需要 ViewModel 私有成员。
 *
 * [compressContext] 的压缩计算跑在 `Dispatchers.Default`（W177：纯 CPU 字符遍历，长对话
 * 可达百 ms 级，在 Main.immediate 上跑 = 点压缩卡帧）；写回仍回 `scope`（Main.immediate），
 * 「压缩完时代次已变」竞态由 W173 的 `bubbles` 引用身份守卫兜住（守卫正是为挂起点设计的）。
 */
internal class ConversationOps(
    private val container: AppContainer,
    private val state: MutableStateFlow<ChatUiState>,
    private val scope: CoroutineScope,
) : BranchOpsPort {

    /**
     * 400 超窗学到的真实窗口写回端点（W6 收口）。
     *
     * 依赖用 lambda 注入而不是让 [ContextLimitWriteback] 持有 container：
     * 那条判据（「Failed(hint) ⇒ 写回被调用一次且参数正确」）只能在 JVM 上用一个记账
     * lambda 断言，`AppContainer` 造不出来（见 `ContextLimitWriteback` 的类头）。
     */
    private val limitWriteback = ContextLimitWriteback { endpointId, verified ->
        container.recordContextLimit(endpointId, verified)
    }

    /** 事件里带 `contextLimitHint` 时写回。**异步、静默**，不阻塞事件处理。 */
    fun offerContextLimit(endpointId: String?, verified: Int?) {
        scope.launch { limitWriteback.offer(endpointId, verified) }
    }

    /**
     * 把启用的 MCP server 工具注册进 [sandboxId] 的注册表（W101 搬入）。逐个 server 做，
     * 单个失败只影响它自己；**不抛异常、不上屏错误**（可选增强，失败在设置页显示）。
     * 末尾 `markMcpSynced` 是 D7 判据（逐出后重建的空表靠「未打标」识别并重放）。
     * W156：解析包 IO——首次解析某 sid 会 mkdirs + getSystemService（阻塞），而三处调用点
     * （冷启 init / 新对话 / 逐出后首条 run）全在 Main；同文件 [syncPlanMirror] 早已同款。
     */
    override suspend fun syncMcpTools(sandboxId: String) {
        val registry = withContext(Dispatchers.IO) { container.toolRegistry(sandboxId) }
        val servers = degradeTo(emptyList()) { container.mcpServers.list() }
        for (server in servers.filter { it.enabled }) {
            runIgnoringCancellation { container.mcpTools.refresh(server, registry) }
        }
        container.markMcpSynced(sandboxId)
    }

    /**
     * 重新读取活跃端点（从设置页返回必须调：否则出现「顶栏显示旧模型、请求已打到新端点」）。
     * 状态条**分母**取生效硬预算而非端点声明窗口：声明 1M + 档位 32K 时用声明值当分母会让
     * 状态条永不报警，而压缩早在 20 928 就发生了（算式见 [contextLimitOf]）。
     */
    suspend fun refreshEndpoint() {
        val endpoint = container.activeEndpoint()
        val windowCap = contextWindowCap(container)
        state.update {
            it.copy(
                endpointLabel = endpoint?.let(::labelOf),
                contextLimit = contextLimitOf(endpoint, windowCap),
            )
        }
    }

    fun onInputChange(text: String) {
        state.update { it.copy(input = text) }
    }

    /**
     * W99：切换会话模式（Ask / Plan / Agent）。
     *
     * 只写 UI 状态，**不写盘**：模式是「这段对话现在怎么跑」，与 `SettingsRepository.agentMode`
     * （下一段对话的默认值）是两件事。落盘由设置页 / 顶部选择器另写，UI 不在这里做双写。
     */
    fun setMode(mode: AgentMode) {
        state.update { it.copy(mode = mode) }
    }

    /**
     * 导入图片 / 文本附件到待发送附件（共用 [add] 的上限与失败路径）。
     * 解码 / 读取是阻塞 IO，`AttachmentImporter` 内部已切 IO 线程 ⇒ Composable 不碰字节。
     */
    fun attachImage(uri: String, name: String) {
        scope.launch { add(container.attachments.importImage(uri, name)) }
    }

    /** 导入一个文本 / Markdown 附件（同一上限、同一失败路径，见 [add]）。 */
    fun attachText(uri: String, name: String) {
        scope.launch { add(container.attachments.importText(uri, name)) }
    }

    /** 附件入列公共落点：上限 [MAX_ATTACHMENTS] 条、失败走 `errorMessage`（不静默）；图片与文本共用一份。
     *  W177：超限不再静默丢弃（「点了没反应」类缺陷，与 P3-3 同型），置可见错误码 [ATTACHMENT_LIMIT]。 */
    private fun add(result: AttachmentImporter.Result) {
        when (result) {
            is AttachmentImporter.Result.Ok -> state.update {
                if (it.attachments.size >= MAX_ATTACHMENTS) {
                    it.copy(errorMessage = ATTACHMENT_LIMIT)
                } else {
                    it.copy(attachments = it.attachments + result.attachment)
                }
            }

            is AttachmentImporter.Result.Failed -> state.update {
                it.copy(errorMessage = "attachment failed: " + result.reason)
            }
        }
    }

    /** 移除一张待发送附件。 */
    fun removeAttachment(id: String) {
        state.update { snapshot -> snapshot.copy(attachments = snapshot.attachments.filterNot { it.id == id }) }
    }

    fun dismissError() {
        state.update { it.copy(errorMessage = null) }
    }

    private fun labelOf(endpoint: RemoteEndpoint): String =
        if (endpoint.modelId.isBlank()) endpoint.name else endpoint.name + " · " + endpoint.modelId

    /**
     * W110 批2 **宿主核验**：读工具侧计划真值，分家时以真值刷新 UI 镜像并落一条固定形态账。
     *
     * 读侧 [planTruthOf] 会触发 holder 懒加载（磁盘 IO）⇒ 该读在 IO 线程。⚠️**挂起点恢复后必须
     * 复检代次**（[isActive]）：窗口内用户「新对话 / 分支」会把镜像重置成另一个沙箱，此时写回
     * 旧沙箱真值就是跨会话串台，且新会话的真值为空不会自愈。
     *
     * @return 工具侧真值（null = 该沙箱没有计划工具 ⇒ 调用方按 UI 镜像兜底）。
     */
    override suspend fun syncPlanMirror(sandboxId: String, isActive: () -> Boolean): List<PlanStep>? {
        val truth = withContext(Dispatchers.IO) {
            planTruthOf(container.toolRegistry(sandboxId))
        }
        if (!isActive()) return truth
        val mirror = state.value.plan
        if (truth != null && planMirrorNeedsRefresh(mirror, truth)) {
            // 固定形态账（PROBE_FORMS 白名单）：分家可追，且数字位不受模型正文影响。
            AgentLogStore.warn("plan_mirror=drift ui=" + mirror.size + " tool=" + truth.size)
            state.update { it.copy(plan = truth) }
        }
        return truth
    }

    /**
     * 会话级自动压缩（W7，用户裁决 (a)：正常结束只是**评估时点**，真压由体积 + 收益阈值定）。
     * **唯一调用点**：`ChatViewModel.runOnce` 的 `collect` 内按 `shouldEvaluate(event)` 分流 —
     * 绝不挂 `finally`、也不能只看 streaming 归零（`Finished` 与 `Cancelled` 共用 `finish()`）。
     * **每次评估必落可见账**（noop 也写 reason）：否则「评估了没压」与「根本没接上」不可分。
     * **量纲分工**：触发线用字符；压缩目标走 token 软预算（与手动同源，压完不再立刻熔断）。
     * W173：`launch` 后过 DataStore / `activeEndpoint()` 挂起点，期间切会话或发下一条
     * 消息会换 `bubbles` 引用；所有 `state.update` 以 `it.bubbles !== snapshot.bubbles`
     * 作身份守卫，旧压缩指针绝不落进新会话 / 新轮次。
     */
    fun autoCompactOnSettled() {
        val snapshot = state.value
        // ⚠️ 不判 `isStreaming`：`EventReducer.finish` 已置 false，清缓冲在 runOnce 的 finally
        // 里做 ⇒ 它不能当「气泡已落库」的代理（W7 真机实摔：判了它，自动压缩被静默早退）。
        if (snapshot.bubbles.isEmpty()) return
        // W184（性能）：已压缩过 ⇒ `shouldApply` 必然 already_compressed 拒绝（一段会话最多压一次，
        // 与手动压缩前置拒绝同语义）。提前 noop 落账退出，省掉每次 run 结束白跑的
        // `compressBubbles`（长对话 O(n) 映射 + token 估算，百 ms 级 CPU）与 3 次 DataStore/端点 IO。
        if (snapshot.compression != null) {
            val line = "auto_compact=noop reason=already_compressed"
            AgentLogStore.warn(line)
            persist(line)
            return
        }
        scope.launch {
            if (!container.settings.compressContext.first()) return@launch
            val endpoint = container.activeEndpoint() ?: return@launch
            val windowCap = contextWindowCap(container)
            val policy = AgentPolicy(maxContextTokens = windowCap)
            // W54 · P0-2：token 软预算 + 字符硬上限同车给（与内核 PreStepBudget 同尺）。
            val (budget, charCap) = compressTargets(endpoint, policy)
            // W63：触发线按档位给（同一 policy，严格低于 L3 cap）。
            val triggerChars = compactTriggerChars(endpoint, policy)
            // 试算：compressBubbles 是纯 suspend 函数，不改 state；只有 shouldApply 判
            // applied=true 才把产物落到 compression（未压轮次保留严格前缀 ⇒ 缓存可能命中）。
            // W177：CPU 遍历移出 Main（长对话百 ms 级，settled 瞬间不卡帧）；守卫见下。
            val outcome = withContext(Dispatchers.Default) {
                compressBubbles(snapshot.bubbles, budget, charBudget = charCap)
            }
            val committedChars = committedCharsOf(snapshot.bubbles, snapshot.compression)
            // 空转（越线且试算没压动）单独归因：`insufficient_savings` 只留给「已产出压缩区
            // 但净收益不足」；未越线由 shouldApply 给 below_trigger，已压缩态由 already_compressed 负责。
            if (committedChars > triggerChars &&
                snapshot.compression == null && !outcome.applied
            ) {
                val line = "auto_compact=noop reason=nothing_to_drop"
                AgentLogStore.warn(line)
                persist(line)
                return@launch
            }
            val savingChars = committedChars - committedCharsOf(snapshot.bubbles, outcome.compression)
            val decision = shouldApply(
                committedChars,
                savingChars,
                AUTO_COMPACT_COST_CHARS,
                snapshot.compression != null,
                triggerChars = triggerChars,
            )
            if (!decision.applied) {
                val line = "auto_compact=noop reason=" + decision.reason
                AgentLogStore.warn(line)
                persist(line)
                return@launch
            }
            // W10/S3：尾部摘要形态保留头锚 ⇒ 前缀缓存**只**在头锚之后分叉。W11-03/W122：
            // 二值 `cache_invalidated=false`（整段未失效）是过度声明，改 partial + 断点归因。
            // W123（外审 F2）：cut_after 取产物实值（applied ⇒ 非空），单位 = 气泡序号。
            val ledger = "auto_compact dropped=" + outcome.droppedMessages +
                " kept=" + outcome.keptMessages.size +
                " cache_invalidated=partial head_anchor_preserved=true" +
                " cut_after=" + cutAfterOf(outcome)
            AgentLogStore.info(ledger)
            persist(ledger)
            state.update {
                // W173：身份守卫——挂起期间会话/轮次已换则不写回旧压缩指针。
                if (it.bubbles !== snapshot.bubbles) return@update it
                it.copy(compression = outcome.compression)
            }
        }
    }

    /**
     * 手动压缩（W6）。压的是「气泡映射出的 history」，不是内核上下文：history 真值源 =
     * [ChatUiState.bubbles]；内核侧没有跨 run 上下文可压（`RunState` 每 run 新建）⇒ 压缩
     * 必须在这里做、产物落到 [ChatUiState.compression]，否则下一次 run 又从全量气泡重建。
     *
     * 三条前置拒绝（静默返回，不弹错误）：在途 run（改写的是另一份副本 ⇒ 界面已压、请求
     * 没压的不一致）/ 已压缩过（切点重复无语义）/ 没有气泡。UI 侧同时禁用入口。
     *
     * 代价必须落账：成功记 `manual_compress dropped=N kept=M cache_invalidated=partial
     * head_anchor_preserved=true cut_after=K`（INFO；头锚段仍命中、头锚后分叉）；
     * `cut_after` 单位 = 气泡序号，取产物实值（W123）。无损放弃记 WARN +
     * [MANUAL_COMPRESS_NOOP] 错误码 —— 用户点了按钮什么都没发生必须有一句话解释。
     * W173：与 [autoCompactOnSettled] 同款身份守卫，挂起期间 bubbles 换引用则不写回。
     */
    fun compressContext(focus: String = "") {
        val snapshot = state.value
        if (snapshot.isStreaming || snapshot.compression != null || snapshot.bubbles.isEmpty()) {
            return
        }
        scope.launch {
            val endpoint = container.activeEndpoint()
            if (endpoint == null) {
                state.update {
                    if (it.bubbles !== snapshot.bubbles) return@update it
                    it.copy(errorMessage = NO_ENDPOINT)
                }
                return@launch
            }
            // 预算与自动压缩同源（`contextBudgetTokens` + 同一个窗口档位），只是不扣工具面：
            // 工具声明由内核每轮现算，UI 侧复制一份就是第二个真值源。少扣一点 = 多留一点
            // 历史，方向是保守的（真超了还有内核的自动压缩兜底）。
            val windowCap = contextWindowCap(container)
            // W54 · P0-2：与 PreStepBudget 同一字符 cap，压完不再「立刻熔断」。
            val (budget, charCap) = compressTargets(endpoint, AgentPolicy(maxContextTokens = windowCap))
            // W100/批D：`/compact [focus]` 的重点只进摘要尾部注记，不改压缩算法与切点。
            // W177：同 autoCompact —— 压缩计算移出 Main，点按钮不卡帧。
            val outcome = withContext(Dispatchers.Default) {
                compressBubbles(snapshot.bubbles, budget, charBudget = charCap, focus = focus)
            }
            if (!outcome.applied) {
                AgentLogStore.warn("manual_compress=noop reason=" + outcome.reason)
                state.update {
                    if (it.bubbles !== snapshot.bubbles) return@update it
                    it.copy(errorMessage = MANUAL_COMPRESS_NOOP)
                }
                return@launch
            }
            // W10/S3 + W11-03/W122：头锚保留 ⇒ partial（断点 = 头锚之后），不是 false。
            val ledger = "manual_compress dropped=" + outcome.droppedMessages +
                " kept=" + outcome.keptMessages.size +
                " cache_invalidated=partial head_anchor_preserved=true" +
                " cut_after=" + cutAfterOf(outcome)
            AgentLogStore.info(ledger)
            persist(ledger)
            state.update {
                // W173：身份守卫——挂起期间会话/轮次已换则不写回旧压缩指针与错误提示。
                if (it.bubbles !== snapshot.bubbles) return@update it
                // W122 真机实摔：上一次 noop 留下的 errorMessage 在成功后不清 ⇒ 界面继续显示
                // 「没有可压缩的内容」而实际已压（本波 32K 档真机复现）。成功路径必须清错；
                // W123（外审 F1）起只清本路径两码，不无条件全清（窗口内无关错误不被抹掉）。
                it.copy(
                    compression = outcome.compression,
                    errorMessage = errorAfterCompressSuccess(it.errorMessage),
                )
            }
        }
    }

    /**
     * 撤销手动压缩：只清指针，不回滚内容。撤销同样是一次**部分**前缀失效事件
     * （history 变回全量，但仍只在头锚之后分叉），所以也落账 —— 排查「缓存为什么
     * 只剩头锚命中」时，先后顺序就是全部线索。
     *
     * W11-03/W122：与压缩侧同口径 —— 撤销后与压缩态相比仍只在前缀头锚之后分叉 ⇒
     * `cache_invalidated=partial`（原二值 `true` 同样过度声明，头锚段并未失效）。
     * W125 外审 P3-1：`cut_after` 走 [cutAfterOfCompression]（auto/manual/undo 三写点同一入口）。
     */
    fun undoCompress() {
        val cutAfter = cutAfterOfCompression(state.value.compression) ?: return
        state.update { it.copy(compression = null) }
        val ledger = "manual_compress undone cache_invalidated=partial" +
            " head_anchor_preserved=true cut_after=" + cutAfter
        AgentLogStore.info(ledger)
        persist(ledger)
    }

    /**
     * 一行账**双出口**：`AgentLogStore`（进程内环形缓冲，诊断页/现场读）+ `AppContainer.logs`
     * （`filesDir/harness/logs/`，重启后仍可查）。
     *
     * 两处都要：只写缓冲则重启后无痕；只写文件则当场看诊断页读不到。写盘失败**只丢这一条账**，
     * 绝不影响 UI（磁盘满不该让「点压缩」变崩溃）。⚠️ 不用 `runCatching`（会吞
     * `CancellationException`，`AGENTS.md` §五.4），显式前置重抛。
     */
    private fun persist(line: String) {
        scope.launch {
            try {
                container.logs.append("INFO", line)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // 落盘失败不是用户问题，也不该覆盖内存里的那一条。
            }
        }
    }

    /**
     * 会话导入（W6）：把解析好的题面物化成一整段会话。
     *
     * @param reset 重置会话回调（= `ChatViewModel.newConversation`）。**必须复用**它 —— 它已
     *   处理四件必须做的事（递增代次、取消在途 run、清审批句柄与授权缓存、清节流缓冲）；
     *   少做任何一件都会留下串台路径（如旧 run 的 `Cancelled` 被追加进新题面）。
     * 物化是纯函数 [toChatBubbles]；空列表直接返回（点一下把对话弄丢是事故）。
     */
    fun importConversation(messages: List<ChatMessage>, reset: () -> Unit) {
        if (messages.isEmpty()) return
        reset()
        state.update { it.copy(bubbles = messages.toChatBubbles()) }
        AgentLogStore.info("session import: " + messages.size + " messages")
    }
}

/**
 * W123（W122 外审 F1）：成功压缩**只清本路径留下**的错误码。errorMessage 单字符串、
 * 无来源标识，无条件置 `null` 会把压缩协程窗口内其他路径（`run failed` 摘要等）的
 * 错误一并抹掉；只清 noop 提示与端点缺失两码。纯函数 ⇒ JVM 可测（本类需 `AppContainer`）。
 */
internal fun errorAfterCompressSuccess(current: String?): String? =
    if (current == MANUAL_COMPRESS_NOOP || current == NO_ENDPOINT) null else current


internal class SessionIdentityState(private val container: AppContainer) : BranchSessionPort {

    /** 当前会话身份（sandboxId 定工具根，promptTemplate 是本段快照）。 */
    override var identity: ConversationIdentity = newConversationIdentity()
        private set

    /** 下一段对话的默认模式（设置页可改；本段对话用 `ChatUiState.mode`）。 */
    var defaultMode: AgentMode = AgentMode.AGENT
        private set

    /** 下一段对话的提示词模板（空串 = 默认）。 */
    var defaultTemplate: String = ""
        private set

    /**
     * 首启引导门闩（W102）：`bootstrap` 的 `first()`/`load()` 是挂起点，窗口期内 [identity]
     * 还是构造期随机 sid；此时发消息会让首条 run 建到重启后不再被引用的工具根。
     * 发送侧运行体先 await 本门闩；**必须 finally 开门**（抛异常不开门 = 发送永久挂起，
     * 比错一个 sid 更坏）。
     */
    private val ready = CompletableDeferred<Unit>()

    /** 等首启引导完成（立即返回 = 已完成）。 */
    suspend fun awaitReady() = ready.await()

    /**
     * 启动引导。顺序不可交换：先读设置，再恢复/新建身份 —— 首会话的 `promptTemplate` 快照
     * 必须取到设置里的当前值。@param onSaveFailed 首启写盘失败时的留痕回调（固定账码）。
     */
    suspend fun bootstrap(onSaveFailed: () -> Unit) {
        try {
            defaultMode = container.settings.agentMode.first()
            defaultTemplate = container.settings.promptTemplate.first()
            val loaded = container.sessionStore.load()
            identity = loaded ?: newConversationIdentity(promptTemplate = defaultTemplate).also {
                // 首启没有旧值可回退：写失败只能留痕（不静默），内存态照常可用。
                if (!container.sessionStore.save(it)) onSaveFailed()
            }
            // B8：恢复/新建的 sid 必须在首帧挂起点之前成为「当前会话」指针（零 IO）。
            container.activateSession(identity.sandboxId)
        } finally {
            ready.complete(Unit)
            // W117：引导收口同时开工具页的冷启门闩 —— 引导失败也开门，防工具页永久挂起。
            container.settleSessionBootstrap()
        }
    }

    /**
     * 换一段新会话身份。
     *
     * @return true = 落盘成功且内存态已切换；false = 保留旧身份（与磁盘一致）。
     */
    suspend fun rotate(onSaveFailed: () -> Unit): Boolean {
        val previous = identity
        val candidate = newConversationIdentity(promptTemplate = defaultTemplate)
        val saved = container.sessionStore.save(candidate)
        identity = switchConversationIdentity(saved, candidate, previous)
        // B8：拨「当前会话」指针与身份切换同刻（零 IO）——工具页此后不可能读到旧会话的表。
        container.activateSession(identity.sandboxId)
        if (!saved) onSaveFailed()
        return saved
    }

    /** 默认模式：只更新缓存（下一段对话生效），写盘由宿主负责。 */
    fun setDefaultMode(mode: AgentMode) {
        defaultMode = mode
    }

    /**
     * 从当前身份**分支**（W110 批4）：新 conversationId + 沿用父 sandboxId（共享文件工作区
     * 与计划状态，见 `w105-acceptance` 规则值①②③）+ 全新上下文 + 沿用父模板快照。
     *
     * 与 [rotate] 同一 TOCTOU 纪律：**落盘成功才切换内存态**，失败保留旧身份并留痕。
     */
    override suspend fun branch(onSaveFailed: () -> Unit): Boolean {
        val previous = identity
        val candidate = branchIdentity(previous)
        val saved = container.sessionStore.save(candidate)
        identity = switchConversationIdentity(saved, candidate, previous)
        // B8：分支同样在身份切换同刻拨指针（沿父 sid，拨指针幂等）。
        container.activateSession(identity.sandboxId)
        if (!saved) onSaveFailed()
        return saved
    }

    /**
     * 回到父对话（W123，分支单向门收口）：恢复分支前暂存的父身份。与 [rotate] / [branch]
     * 同一 TOCTOU 纪律（落盘成功才切换内存态），失败保留当前身份并留痕 —— 调用方
     * （`BranchReturnOps`）据返回值决定是否切断父链接。父身份沿分支链沙箱 ⇒ 拨指针幂等。
     */
    override suspend fun restoreParent(parent: ConversationIdentity, onSaveFailed: () -> Unit): Boolean {
        val previous = identity
        val saved = container.sessionStore.save(parent)
        identity = switchConversationIdentity(saved, parent, previous)
        container.activateSession(identity.sandboxId)
        if (!saved) onSaveFailed()
        return saved
    }

    /** 保存下一段对话的提示词模板（空串 = 恢复默认）。只写设置，不动本段快照。 */
    suspend fun saveTemplate(template: String) {
        container.settings.setPromptTemplate(template)
        // 重新读一次：设置层可能对空串做「删键恢复默认」的归一（W100/批D）。
        defaultTemplate = container.settings.promptTemplate.first()
    }
}
