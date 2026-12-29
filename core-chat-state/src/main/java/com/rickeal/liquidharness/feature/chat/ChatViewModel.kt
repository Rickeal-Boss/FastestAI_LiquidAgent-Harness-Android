package com.rickeal.liquidharness.feature.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.rickeal.liquidharness.core.agent.AgentRequest
import com.rickeal.liquidharness.core.agent.AgentRunner
import com.rickeal.liquidharness.core.agent.approval.ApprovalGenerationGate
import com.rickeal.liquidharness.core.agent.approval.ToolApprovalCache
import com.rickeal.liquidharness.core.agent.approval.ToolApprovalDecision
import com.rickeal.liquidharness.core.agent.approval.ToolApprovalHandler
import com.rickeal.liquidharness.core.agent.context.shouldEvaluate
import com.rickeal.liquidharness.core.agent.log.AgentLogStore
import com.rickeal.liquidharness.core.agent.tool.tools.renderPlanSection
import com.rickeal.liquidharness.core.data.AppContainer
import com.rickeal.liquidharness.core.data.degradeTo
import com.rickeal.liquidharness.core.data.runIgnoringCancellation
import com.rickeal.liquidharness.core.model.AgentEvent
import com.rickeal.liquidharness.core.model.ChatMessage
import com.rickeal.liquidharness.core.model.ConversationIdentity
import com.rickeal.liquidharness.core.model.Role
import com.rickeal.liquidharness.core.model.SecretRedactor
import com.rickeal.liquidharness.core.chat.ChatBubble
import com.rickeal.liquidharness.core.chat.ChatUiState
import com.rickeal.liquidharness.core.chat.EventReducer
import com.rickeal.liquidharness.core.chat.PendingApproval
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** 端点未配置时的错误码（上屏文案由 `strings.xml` 按 key 映射，G16）；W95 迁入本模块后为模块公开。 */
const val NO_ENDPOINT = "no endpoint configured"

/** 前置装配失败（F-06）。固定 ASCII 码，避免把异常正文（可能含本机路径）上屏。 */
const val RUN_SETUP_FAILED = "run setup failed"

/** 附件条数超上限（W177）。固定 ASCII 码：超限是用户可纠正动作，必须可见可重试。 */
const val ATTACHMENT_LIMIT = "attachment limit reached"

/** 对话页 ViewModel：**组装请求**、**跑 run**、**把事件喂给归约器**（[EventReducer] 纯函数）；流式节流 120ms 属调度故放这里。 */
class ChatViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    private var activeRunner: AgentRunner? = null

    /** 身份 / 默认模式 / 模板的状态机（W101 外提）；[identity] 是只读投影，调用点零改动。 */
    private val session = SessionIdentityState(container)
    private val identity: ConversationIdentity get() = session.identity

    /** 待刷新的流式正文 / 思考（只在主线程访问）；[StreamFlushBuffer] 自身不加锁。 */
    private val flushBuffer = StreamFlushBuffer()
    private val reasoningBuffer = StreamFlushBuffer()
    private var flushJob: Job? = null
    private val switchGate = IdentitySwitchGate()

    /** run 代次与审批归属：换上下文 / stop 后旧 run 的迟到事件与迟到审批回调全部失效。 */
    private val runGate = ApprovalGenerationGate()

    /** 可被 `@`/`/` 引用的 skill 名（装饰/剥引导见 [ChatSkillInput]）；init 读一次，对话页重入与 run 收尾经 [refreshSkillNames] 重读（W196）。 */
    private val _skillNames = MutableStateFlow<List<String>>(emptyList())
    val skillNames: StateFlow<List<String>> = _skillNames.asStateFlow()

    /** 在途审批等待句柄（[ChatUiState.pendingApproval] 的配对物：有卡 ⇔ 有句柄）。只在主线程访问。 */
    private var pendingApprovalDeferred: CompletableDeferred<ToolApprovalDecision>? = null

    /** 会话级审批授权（`ToolApprovalFlow` 每 run 一实例 ⇒ 缓存必须挂这里）；换上下文时换新。 */
    private var approvalCache = ToolApprovalCache()

    /** 会话级动作（压缩 / 导入 / 端点重读 / 输入与附件 / 分支身份）实现；单列成类只为守 G10 500 行（见 [ConversationOps] 类头），不碰时序三件套。 */
    private val ops = ConversationOps(container, _state, viewModelScope)

    /** 分支 / 回到父对话（W123）；实现见 [BranchReturnOps]（G10 顶格外提）。 */
    private val branchOps = BranchReturnOps(
        _state, session, ops, viewModelScope, runGate,
        resetForNewContext = ::resetForNewContext,
        onIdentitySaveFailed = ::onIdentitySaveFailed, switchGate = switchGate,
    )

    /** 非空 = 存在可回退的父对话（UI 溢出菜单「回到父对话」的渲染开关）。 */
    val canReturnToParent: StateFlow<Boolean> get() = branchOps.canReturnToParent

    init {
        observeSessionFootprint(state, container, viewModelScope)
        viewModelScope.launch { refreshSkillNames() }
        viewModelScope.launch { refreshEndpoint() }
        // 顺序有意义：先读设置 + 恢复会话身份（首次启动即落盘），再同步 MCP —— 否则重启后
        // syncMcpTools 会用构造期的新 sid 建 registry，MCP 工具注册进「错的沙箱」。
        viewModelScope.launch {
            // 账码用字面量（w55 按首个字符串字面量发现写点；`warn(常量)` 会被跳过）。
            session.bootstrap { AgentLogStore.warn("conversation_identity_save_failed") }
            // 首会话的 mode 必须取持久化默认值（否则新装首会话仍显示 AGENT）。
            _state.update { it.copy(mode = session.defaultMode) }
            // MCP 工具清单同步：一次会话一次（远端 tools/list 是网络往返）。
            syncMcpTools(identity.sandboxId)
        }
    }

    /** MCP 工具面同步（实现见 [ConversationOps.syncMcpTools]）；显式传 sid 防落盘窗口串沙箱。 */
    private suspend fun syncMcpTools(sandboxId: String) = ops.syncMcpTools(sandboxId)

    /** 端点 / 输入 / 附件 / 错误条的写入点（W39 外提）；调用点与签名零改动。 */
    suspend fun refreshEndpoint() = ops.refreshEndpoint()

    /** W196：技能名重读 —— 新建 / 停用技能后，`@`/`/` 面板与发送装饰的白名单此前要到进程重启才更新。 */
    suspend fun refreshSkillNames() { _skillNames.value = ChatSkillInput.loadSkillNames(container) }

    fun onInputChange(text: String) = ops.onInputChange(text)
    fun attachImage(uri: String, name: String) = ops.attachImage(uri, name)

    fun attachText(uri: String, name: String) = ops.attachText(uri, name)

    fun removeAttachment(id: String) = ops.removeAttachment(id)

    fun dismissError() = ops.dismissError()

    /** W99：会话模式切换（Ask / Plan / Agent）。实现见 [ConversationOps.setMode]。 */
    fun setMode(mode: com.rickeal.liquidharness.core.model.AgentMode) = ops.setMode(mode)

    /** 送回审批选择：顺序 = 先清句柄 → 再清 state → 最后 complete（防同帧重点击与 complete 同步恢复出新卡被后清抹掉）。 */
    fun resolveApproval(generation: Int, callId: String, decision: ToolApprovalDecision) {
        // 点击必须同时匹配代次与 callId：旧卡的迟到点击不得消费新卡的句柄。
        if (!runGate.resolveCurrent(generation, callId)) return
        val deferred = pendingApprovalDeferred ?: return
        pendingApprovalDeferred = null
        _state.update { it.copy(pendingApproval = null) }
        deferred.complete(decision)
    }

    /** 开一段新对话（在途 run 先取消，迟到事件与审批回调由 [runGate] 挡掉）。@return false = 切换在途未执行（W185：导入侧感知未 reset）。 */
    fun newConversation(): Boolean {
        // W182：切换在途拒绝重入（与 branch 同纪律）：第二次快照会抓到 reset 后的空白。
        if (switchGate.isSwitching()) return false
        val previous = _state.value
        resetForNewContext()
        // W184（P2）：resetBubbles = reset 后「无人写入」锚；导入复用本方法 reset ⇒ 落盘失败不得恢复旧气泡盖掉导入内容。
        val resetBubbles = _state.value.bubbles
        _state.update { it.copy(identitySwitching = true) }
        // W180：代次在 reset 后捕获；失败恢复只写给仍属本次 reset 的 state（窗口内发送/再次切换由代次门挡掉）。
        val generation = runGate.currentGeneration()
        // 落盘成功才切身份；发送侧只等本次身份提交（不等后续 MCP 网络同步）。
        val token = switchGate.begin()
        viewModelScope.launch {
            try {
                // W176：失败恢复必须在 action 内（token.done 在 finally 才释放）——等待中的 runOnce 醒来时 UI 与身份已一致。
                val saved = switchGate.run(token) {
                    val ok = session.rotate(::onIdentitySaveFailed)
                    if (!ok && runGate.isCurrent(generation)) {
                        _state.update {
                            // W184：气泡已被导入换引用时只报错、不恢复旧气泡（导入内容不丢）；
                            // errorMessage 照写——身份落盘失败在任何场景都必须可见。
                            val restored = if (it.bubbles !== resetBubbles) it else it.copy(
                                bubbles = previous.bubbles,
                                compression = previous.compression,
                                mode = previous.mode,
                            )
                            restored.copy(errorMessage = IDENTITY_SAVE_FAILED)
                        }
                    }
                    ok
                }
                if (!switchGate.isSwitching()) _state.update { it.copy(identitySwitching = false) }
                if (saved == true) {
                    // W182：迟到成功不碰新意图的链接与工具面（与 W180 恢复门对称）。
                    if (!runGate.isCurrent(generation)) return@launch
                    branchOps.clearParentLink()
                    syncMcpTools(session.identity.sandboxId)
                }
            } finally {
                if (!switchGate.isSwitching()) _state.update { it.copy(identitySwitching = false) }
            }
        }
        return true
    }

    /** 从当前对话**分支**（W110 批4；W123 起含暂存父对话，实现见 [BranchReturnOps] 类头）。 */
    fun branchConversation() = branchOps.branch()

    /** 回到父对话（W123，单向门收口）。单层、一次性；语义见 [BranchReturnOps] 类头。 */
    fun returnToParent() = branchOps.returnToParent()

    /** 身份落盘失败账码（唯一写点：w55 按首个字面量认领。两个身份切换路径共用）。 */
    private fun onIdentitySaveFailed() = AgentLogStore.warn("conversation_identity_save_failed")

    /**
     * 新上下文（新对话 / 分支）的**唯一清理段**：代次失效 → 拆刷新循环与缓冲 → 取消审批句柄 →
     * 换审批缓存 → 取消在途 runner → 重置 state。顺序有意：反过来会留「空白会话 + 有残段」窗口。
     */
    private fun resetForNewContext() {
        runGate.newConversation()
        flushJob?.cancel()
        flushJob = null
        flushBuffer.clear()
        reasoningBuffer.clear()
        // 旧 run 的审批句柄必须一起取消：只 cancel 协程时内核可能正挂在 await 上，而重置
        // state 已经把卡抹掉了 —— 句柄若还活着，一次迟到点击就会给已作废的 run 回传裁决。
        pendingApprovalDeferred?.cancel()
        pendingApprovalDeferred = null
        // 新会话 = 新会话授权边界：清旧表并换新实例。旧 run 持有旧引用，迟到回调即使绕过
        // 代次门也只会写进已清空的旧表。
        approvalCache.clear()
        approvalCache = ToolApprovalCache()
        val runnerToCancel = activeRunner
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) { runnerToCancel?.cancel() }
        _state.update {
            ChatUiState(
                endpointLabel = it.endpointLabel,
                contextLimit = it.contextLimit,
                mode = session.defaultMode,
                inputEpoch = it.inputEpoch + 1, // W152-F1：代次自增 ⇒ 输入栏 remember(inputEpoch) 重置本地草稿（空→空也清）
            )
        }
    }

    /**
     * 发送。身份切换在途直接拒绝（返回 false 保留草稿）；canSend + isStreaming 用 CAS 一次
     * 原子迁移防连点双跑。@return true = 已接受；false = 被拒（W152 输入栏只在 true 时清本地草稿）
     */
    fun send(): Boolean {
        val snapshot = _state.value
        if (!snapshot.canSend) return false
        // W180：切换窗口内不得开跑——否则 rotate 失败后本轮会拿旧身份 + reset 后的空历史继续。
        if (switchGate.isSwitching()) return false
        val text = snapshot.input.trim()
        val attachments = snapshot.attachments
        if (text.isEmpty() && attachments.isEmpty()) return false

        // 历史取**发送前**的气泡（不含本条输入：本次输入走 AgentRequest.userInput，
        // 内核自己追加到工作副本尾部，见 AgentRequest.userInput 的 KDoc）。手动压缩的
        // 压缩区在这里生效：压缩区气泡不再进 history（头部头锚保序 ⇒ 前缀缓存命中延续）。
        val history = snapshot.bubbles.toHistoryMessages(snapshot.compression)

        // 发送侧装饰（/name 行首归一 + 白名单过滤，见 ChatSkillInput）：气泡与 wire 用**同一份**
        // 装饰后文本 ⇒ 跨轮请求体逐字节稳定（外审 N1），显示侧由 ChatBubble 剥引导还原原文。
        val decorated = ChatSkillInput.decorateInput(text, _skillNames.value)

        val claimed = _state.compareAndSet(
            snapshot,
            EventReducer.appendUser(snapshot, decorated, attachments).copy(isStreaming = true),
        )
        if (!claimed) return false

        val generation = runGate.startRun()
        // 等首启引导（见 runOnce 头注释）；await 在 try 内 ⇒ finally 恒覆盖 streaming 复位。
        viewModelScope.launch { runOnce(decorated, attachments, history, generation) }
        return true
    }

    /**
     * 停止。先断连接（`engine.stop()`），再让协程自然收敛（`AGENTS.md` §五.5）。审批句柄先取消：
     * 内核可能正挂在 `await()` 上，异步 cancel 前必须让回调 `finally` 立刻抹卡。
     */
    fun stop() {
        pendingApprovalDeferred?.cancel()
        pendingApprovalDeferred = null
        val hadCard = runGate.stop()
        if (hadCard) _state.update { it.copy(pendingApproval = null) }
        val runnerToCancel = activeRunner
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) { runnerToCancel?.cancel() }
    }

    /**
     * 手动压缩（W6）。实现与全部理由见 [ConversationOps.compressContext] —— 外提是 G10 的处置，
     * 不是分层：它与本类时序逻辑零耦合。
     */
    fun compressContext(focus: String = "") = ops.compressContext(focus)

    /** W100/批D：保存下一段对话的提示词模板（空串 = 恢复默认）。只写设置，不动本段快照。 */
    fun saveTemplate(template: String) {
        viewModelScope.launch { session.saveTemplate(template) }
    }

    /**
     * W101/P1-2：设置页改「默认模式」的写口。必须同时刷新缓存与写盘 —— 只写 DataStore 时
     * `newConversation()` 读的仍是 init 时的旧值。本段会话 `state.mode` 不动（默认值管下一段）。
     */
    fun setDefaultMode(mode: com.rickeal.liquidharness.core.model.AgentMode) {
        session.setDefaultMode(mode)
        viewModelScope.launch { container.settings.setAgentMode(mode) }
    }

    /** 撤销手动压缩（只清指针）。见 [ConversationOps.undoCompress]。 */
    fun undoCompress() = ops.undoCompress()

    /** 会话导入（W6）。重置走 [newConversation]，物化走 [toChatBubbles]；W186：false = 切换在途被丢弃，调用方保留待导重试。 */
    fun importConversation(messages: List<ChatMessage>): Boolean =
        ops.importConversation(messages) { newConversation() }

    private suspend fun runOnce(
        decoratedText: String,
        attachments: List<com.rickeal.liquidharness.core.model.Attachment>,
        history: List<ChatMessage>,
        generation: Int,
    ) {
        try {
            // 等首启引导（否则首帧用构造期随机 sid）。await 在 try 内 —— 等待中被 stop / 换新
            // 对话作废时下一行失效退出仍走 finally 清 streaming（stop 不改代次 ⇒ isCurrent 仍通过）。
            session.awaitReady()
            if (!switchGate.awaitCurrent()) {
                // W176：超时不再静默——发送已被接受（气泡已 append），留可见错误提示可重试。
                _state.update { it.copy(errorMessage = IDENTITY_SWITCH_TIMEOUT) }
                return
            }
            if (!runGate.isActive(generation)) return
            // 首次挂起前捕获缓存实例：换上下文会换新实例，本 run 只能写自己那张表。
            val runCache = approvalCache
            // 身份也在首个挂起点前**快照一次**：本 run 的工具根与模板必须来自同一次 identity 读取，中途切换会话不该让「runner 用新 sid、system 用旧模板」。
            val runIdentity = identity
            container.memoryOrigin.conversationId = runIdentity.conversationId // W204：本 run 的记忆写入溯源到本会话（写入时读取）
            val endpoint = container.activeEndpoint()
            // activeEndpoint 是挂起点：恢复后可能已换代次 / 已停止。
            if (!runGate.isActive(generation)) return
            if (endpoint == null) {
                _state.update { it.copy(isStreaming = false, errorMessage = NO_ENDPOINT) }
                return
            }
            // W101/D7：工具表被 LRU 逐出后重建时只剩内置工具，MCP 需重放一次。只在
            // 「建表后尚未同步」时发生（正常路径由 init / newConversation 打好标记）。
            if (container.needsMcpSync(runIdentity.sandboxId)) {
                syncMcpTools(runIdentity.sandboxId)
                if (!runGate.isActive(generation)) return
            }
            val runner = container.agentRunnerFor(endpoint, runIdentity.sandboxId)
            activeRunner = runner
            if (!runGate.isActive(generation)) return
            // 记忆与技能段在 run 开始时**快照一次**：run 内 system 字节必须稳定
            // （00-brief A8），否则每轮都要整段重算 prompt cache。
            val promptContext = container.promptContext()
            if (!runGate.isActive(generation)) return
            // W110 批2：宿主核验 —— 工具侧是计划真值源（重启/分支后镜像可能为空），
            // 分家时以真值刷新镜像并落账。挂起点恢复后必须复检代次（窗口内换会话会串台）。
            val planTruth = ops.syncPlanMirror(runIdentity.sandboxId) { runGate.isActive(generation) }
            if (!runGate.isActive(generation)) return
            runner.run(
                AgentRequest(
                    history = history,
                    userInput = decoratedText,
                    userAttachments = attachments,
                    endpoint = endpoint,
                    memoryText = promptContext.memoryText.ifBlank { null },
                    skillsSection = promptContext.skillsSection,
                    // W110 批2：注入源 = 工具侧真值（不可无损回读 ⇒ 空串，不注入）。
                    // W111：truth=null ⇔ 沙箱无计划工具 ⇒ 段门控必 false，镜像兜底不生效（防空值保留）。
                    planSection = renderPlanSection(planTruth ?: _state.value.plan).orEmpty(),
                    mode = _state.value.mode,
                    // 模板用**建会话时的快照**：system 段在 run 内必须字节稳定（中途改模板会
                    // 让整段前缀按全价重算）。
                    systemInstruction = runIdentity.promptTemplate,
                    workspaceFullAccess = container.settings.workspaceFullAccess.first(),
                ),
                approval = approvalHandler(generation),
                // 会话级授权：跨 run 生效，[newConversation] 时换新实例（见字段 KDoc）。
                // 传本 run 启动时捕获的实例：即便中途换会话，旧 run 也只能写旧表。
                approvalCache = runCache,
            ).collect { event ->
                if (runGate.isCurrent(generation)) {
                    // 400 学到的真实窗口必须落盘，否则下一轮仍按超报值算预算（同一 400 每轮重演）。
                    // 放这里而不是 onEvent：`onEvent` 是普通函数，而写回是 suspend；
                    // 且 `endpoint` 只是 runOnce 的局部变量，onEvent 拿不到。
                    if (event is AgentEvent.Failed) {
                        ops.offerContextLimit(endpoint.id, event.contextLimitHint)
                    }
                    // W9-01 命题②（W40）：autoCompact 必须在 onEvent **之后** —— 旧序先取快照
                    // 会让评估少最终回答那一轮（committedChars 偏小，临界档位漏触发）；G23 只钉唯一调用点。
                    // `.autoCompactOnSettled(` 唯一调用点）对本序仍成立。
                    onEvent(event, generation)
                    if (shouldEvaluate(event)) ops.autoCompactOnSettled()
                }
            }
        } catch (c: CancellationException) {
            // 取消必须原样透传（挂起点吞 CE 会让 Job 从 cancelled 变 completed）。
            throw c
        } catch (t: Throwable) {
            // 前置装配异常会让 isStreaming 永真；收敛 UI 并给固定 ASCII 错误码，异常正文不上屏。
            if (runGate.isCurrent(generation)) {
                _state.update { it.copy(isStreaming = false, errorMessage = RUN_SETUP_FAILED) }
            }
        } finally {
            // 终态事件到达前必须先排空缓冲，否则最后一段增量会丢（`onEvent` 里已排过一次，这里兜「收集被取消、没走到终态事件」的路径）。
            if (runGate.isCurrent(generation)) flushNow(generation)
            if (runGate.isCurrent(generation)) {
                activeRunner = null
                _state.update { it.copy(isStreaming = false) }
                viewModelScope.launch { refreshSkillNames() } // W196：run 内可能经 skill_create 落了新技能，收尾即重读白名单。
            }
        }
    }

    /**
     * 审批回调（W101 从 [runOnce] 外提 —— G11 处置，逻辑逐字未改）。代次门 + 归属登记：
     * 旧 run 迟到的回调必须直接取消（不写新 state、不写已清空的缓存）。一次审批 = 一个句柄。
     */
    private fun approvalHandler(generation: Int): ToolApprovalHandler =
        ToolApprovalHandler { call, _ ->
            if (!runGate.beginApproval(generation, call.id)) {
                throw CancellationException("stale approval callback")
            }
            val deferred = CompletableDeferred<ToolApprovalDecision>()
            pendingApprovalDeferred = deferred
            _state.update {
                it.copy(
                    pendingApproval = PendingApproval(
                        callId = call.id,
                        toolName = call.name,
                        arguments = SecretRedactor.redact(call.argumentsJson),
                        generation = generation,
                    ),
                )
            }
            try {
                deferred.await()
            } finally {
                // 取消 / 超时时 `await` 抛 CancellationException，这条 finally 是「UI 上不留
                // 永远点不掉的卡」的唯一保证。⚠️ 不要用 runCatching 包它：取消必须透传，否则内核
                // 收不到停止；归属清理由 gate 判（旧票不属当前代次）。
                if (runGate.finishApproval(generation, call.id)) {
                    if (pendingApprovalDeferred === deferred) pendingApprovalDeferred = null
                    _state.update {
                        if (it.pendingApproval?.callId == call.id) {
                            it.copy(pendingApproval = null)
                        } else {
                            it
                        }
                    }
                }
            }
        }

    private fun onEvent(event: AgentEvent, generation: Int) {
        when (event) {
            is AgentEvent.TextDelta -> {
                flushBuffer.append(event.text)
                ensureFlushLoop(generation)
            }
            is AgentEvent.ReasoningDelta -> {
                reasoningBuffer.append(event.text)
                ensureFlushLoop(generation)
            }
            else -> {
                // 结构事件到达前先排空缓冲：否则 Finished(text) 会把气泡定稿成服务端全文，
                // 缓冲里还没刷出的增量被下一条覆盖。
                flushNow(generation)
                _state.update { EventReducer.reduce(it, event) }
            }
        }
    }

    /**
     * 启动（或复用）节流循环。[generation] 启动时捕获；只由 [onEvent] 调用（调用点已过代次门）。
     */
    private fun ensureFlushLoop(generation: Int) {
        if (flushJob?.isActive == true) return
        flushJob = viewModelScope.launch {
            while (isActive) {
                // W196：间隔随已上屏内容长度放宽（长回答每窗整段重排版；W197：思考长度同计入）；终帧由结构事件立即排空，不受此影响。
                delay(StreamFlushBuffer.nextDelayMillis(_state.value.streaming.text.length + _state.value.streaming.reasoning.length))
                if (!flushNow(generation)) break
            }
        }
    }

    /**
     * 把缓冲刷进 state。@return 本次是否真刷出内容（false = 缓冲空或代次失效，循环可退出）。
     * 代次守卫：`cancel()` 异步，被取消的协程可能已越过 `delay` 落到已重置的 state 上
     * （幽灵气泡 + isStreaming 永久 true）——代次不一致直接丢缓冲。
     */
    private fun flushNow(generation: Int): Boolean {
        if (!runGate.isCurrent(generation)) {
            flushBuffer.clear()
            reasoningBuffer.clear()
            return false
        }
        val chunk = flushBuffer.drain()
        val reasoning = reasoningBuffer.drain()
        if (chunk.isEmpty() && reasoning.isEmpty()) return false
        _state.update { EventReducer.appendDeltas(it, chunk, reasoning) }
        return true
    }

    /** 手动构造工厂：本项目禁 Hilt / Koin，DI 只走 `AppContainer`。 */
    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ChatViewModel(container) as T
    }
}
