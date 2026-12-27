package com.rickeal.liquidharness.core.chat

import androidx.compose.runtime.Immutable
import com.rickeal.liquidharness.core.model.AgentMode
import com.rickeal.liquidharness.core.model.Attachment
import com.rickeal.liquidharness.core.model.PlanStep
import com.rickeal.liquidharness.core.model.Role
import com.rickeal.liquidharness.core.model.TerminationReason

/**
 * 一条**已定稿**的上屏气泡。
 *
 * 与 `core-model.ChatMessage` 刻意分开：`ChatMessage` 是**线上契约**（含 toolCalls /
 * toolResults，会被序列化进请求），本类是**视图状态**（含 reasoning / 折叠用工具轨迹）。
 * 混用会导致「把半截流式文本当成历史发回模型」。
 *
 * @param streaming 历史气泡恒 false；true 只出现在 UI 侧用 [StreamingState] 临时拼出的在途气泡。
 * @param reasoning 思考通道内容：与正文分开展示、不回灌模型。
 * @param traces 本气泡产出的工具轨迹（run 结束由归约器从 [ChatUiState.toolTraces] 搬进来）。
 */
@Immutable
data class ChatBubble(
    val id: String,
    val role: Role,
    val text: String,
    val streaming: Boolean = false,
    val reasoning: String = "",
    val traces: List<ToolTrace> = emptyList(),
    /**
     * 本气泡的附件（W3）。只有 USER 气泡会非空。
     *
     * 只用于**展示缩略图**与回灌 history：图片本体在 `Attachment.base64` 里，
     * 随 `ChatMessage` 一起走请求体，不依赖这里的 `localPath`（缓存可能被系统清掉）。
     */
    val attachments: List<Attachment> = emptyList(),
)

/**
 * 顶栏/输入区上方的一行状态提示。
 *
 * 用枚举而不是字符串：本模块不许出现中文硬编码（G16），文案由 `ChatScreen` 映射；
 * 枚举让「哪些状态值得提示」成为可枚举清单，而不是散落的布尔。
 */
enum class ChatStatus {
    /** 同一 round 正在重发请求（网络抖动 / 5xx）。真机实测：没有这行提示时，
     *  用户看到的是「三个点永远在跳」，无法区分「慢」与「死」。 */
    RETRYING,

    /**
     * 请求已发出、**首个字节还没到**。进入：`RoundStarted`；离开：首个正文 / 思考 /
     * 工具调用帧，或任何终态事件。
     *
     * 与 [RETRYING] 分开：重试是「在动，只是重来」，等待是「一个字节都没回」——后者用户
     * 可能需要查网络，混成一句话会让「卡死」看起来像「在重试」。
     *
     * 🔴 `UsageUpdated` **不解除**本状态（有意）：UI 语义 = 「模型开口」，usage 是计费账，
     * 有些端点上先于正文到达，把它当开口会让状态行提前消失（像死机）。看门狗（内核）
     * 另算「连接有产出」。归约器只行使前一条（见 `EventReducer` 的 `UsageUpdated` 分支）。
     */
    WAITING_FIRST_BYTE,

    /** 用户主动停止且本轮没有任何正文产出 —— 需要一个「已停止」的落点，
     *  否则提问气泡下面空着，看起来像回答丢失。 */
    CANCELLED_EMPTY,

    /**
     * 本轮回答**可能不完整**（`Finished` 带截断诊断卡，W24-02）。
     *
     * 触发判据只有一条：`Finished.report?.kind == TRUNCATED_KIND`（内核 `RunTermination`
     * 在 `finishReason == LENGTH` 时落的诊断卡）。此时气泡仍然生成（已收到的内容不丢），
     * 状态行额外提示「回答可能不完整」。
     *
     * ⚠️ 刻意**不**动 `terminatedBy`：自动压缩的闸门是 `terminatedBy == ModelStopped`
     * （`SettledCompressPolicy.shouldEvaluate`），把截断改判成别的终止原因会**静默关掉**
     * 正常结束后的自动压缩。截断只是「回答质量」的提示，不是新的终止原因。
     */
    TRUNCATED,

    /**
     * W193 · P2-1：回答被供应商内容过滤扣留（`Finished.report?.kind == FILTERED_KIND`）。
     *
     * 与 [TRUNCATED] 分开：过滤不是「已达输出上限」，且过滤时通常**没有任何正文**——
     * 旧实现只看 `TRUNCATED_KIND`，FILTER 会落成 `CANCELLED_EMPTY`/`null`，与正常结束不可区分。
     * 同样**不改** `terminatedBy`（自动压缩闸门仍只看 `ModelStopped`）。
     */
    FILTERED,

    /**
     * W182：身份切换（新对话 / 分支 / 回到父对话）落盘在途。由 UI 从
     * [ChatUiState.identitySwitching] 派生、不经归约器写入：发送键据此禁用并给出可见提示，
     * 避免窗口内点击被静默吞掉。
     */
    SWITCHING_IDENTITY,
}

/**
 * 等待态状态行的秒数：毫秒 → 整秒（向下取整，下限 0）。
 *
 * 抽成纯函数是为了能在 JVM 单测里断言「秒数怎么跳」（Compose 侧只负责每秒累加 1000ms）；
 * 文案本体（含中文）在 `strings.xml`（G16），本函数只产出数字。W66 跨模块搬迁 ⇒ public。
 */
fun waitingSeconds(elapsedMillis: Long): Int =
    (elapsedMillis / 1_000L).toInt().coerceAtLeast(0)

/** 工具轨迹状态。RUNNING 与 FAILED **永不折叠**（见 `ToolTraceGroup`）。 */
enum class ToolTraceStatus { RUNNING, OK, FAILED, SKIPPED }

/** 一条工具轨迹。[id] = `ToolCall.id`（结果/跳过只按它更新，不新建，`AGENTS.md` §五.3）。 */
@Immutable
data class ToolTrace(
    val id: String,
    val name: String,
    val arguments: String,
    val status: ToolTraceStatus = ToolTraceStatus.RUNNING,
    val result: String? = null,
    val elapsedMillis: Long = 0L,
)

/**
 * 流式通道内容。与 bubbles 分开：气泡低频（一轮一条）、流式高频（120ms 一次 flush），
 * 同一字段会让每次 flush 换掉气泡列表引用、LazyColumn 的 item 跳过全部失效。
 * **单一真源**：在途文本只在这里，定稿才变 [ChatBubble]。
 */
@Immutable
data class StreamingState(
    val text: String = "",
    val reasoning: String = "",
    val isStreaming: Boolean = false,
) {
    val isEmpty: Boolean get() = text.isEmpty() && reasoning.isEmpty()
}

/**
 * 一次等待用户裁决的工具调用（只承载展示字段）。裁决句柄**刻意不在这里**（状态对象会被复制、
 * 进 Compose 快照、被日志打印，塞挂起句柄既泄漏又无展示价值），留在 [ChatViewModel] 私有字段。
 *
 * 🔴 **唯一写者 = ChatViewModel 的审批 handler**：写卡与存句柄必须同一处，否则「卡在、句柄不在」。
 */
@Immutable
data class PendingApproval(
    val callId: String,
    val toolName: String,
    val arguments: String,
    /** 产生这张卡的 run 代次；点击回传时与 callId 一起校验，避免旧卡消费新卡。 */
    val generation: Int = 0,
)

/**
 * 对话页状态。
 *
 * 全部字段不可变 + `copy` 更新 ⇒ [EventReducer] 可以是纯函数（旧仓把归约与副作用缠在
 * `ChatViewModel` 里，流式节流这类逻辑只能靠真机验证）。
 *
 * 刻意**不含** `availableModels` / `activeModel` / `capabilityMode` / `disclosureMode` /
 * `config`：本仓是纯 API 路径，没有「本机加载哪个模型」「能力档位」这些概念。
 */
@Immutable
data class ChatUiState(
    /** 已定稿气泡。在途内容在 [streaming]。 */
    val bubbles: List<ChatBubble> = emptyList(),
    /** 在途流式内容（低频流的另一半：高频，只被流式 item 读）。 */
    val streaming: StreamingState = StreamingState(),
    /** 本次 run 的工具轨迹；终态时整体搬进气泡的 [ChatBubble.traces]。 */
    val toolTraces: List<ToolTrace> = emptyList(),
    /** 非空 = 渲染一张等待授权的提示卡。唯一写者是 `ChatViewModel` 的审批 handler（见 [PendingApproval]）。 */
    val pendingApproval: PendingApproval? = null,
    /** 输入框草稿。 */
    val input: String = "",
    /**
     * 会话上下文代次：每次 `resetForNewContext()`（新对话 / 分支 / 导入）自增。
     * 输入栏以 `remember(inputEpoch)` 持有本地草稿——只跟 `draft` 值时，「空→空」重置
     * （本地打字未同步、VM draft 仍为 ""）效应不重启，旧草稿会残留进新会话（W152-F1）。
     */
    val inputEpoch: Int = 0,
    /** 是否有在途 run。发送按钮与停止按钮都看它。 */
    val isStreaming: Boolean = false,
    /** W182：身份切换在途（落盘窗口）。此间发送键禁用并显示切换提示，不得静默吞掉点击。 */
    val identitySwitching: Boolean = false,
    /** 用户可见的错误文案。null = 无错误。 */
    val errorMessage: String? = null,
    /** 顶栏副标题：当前端点名 + 模型。null = 未配置端点。 */
    val endpointLabel: String? = null,
    /** 最近一次 usage 的 prompt 侧 token 数（上下文占用量）。0 = 尚无数据。 */
    val contextTokens: Int = 0,
    /** 端点声明的上下文窗口（`RemoteEndpoint.contextLength`）。0 = 未知。 */
    val contextLimit: Int = 0,
    /** 上一轮的用量摘要（如 `1.2k in / 340 out`）。 */
    val usageLabel: String? = null,
    /** 当前轮次 / 轮次上限（顶栏「3/12 轮」）。 */
    val round: Int = 0,
    val maxRounds: Int = 0,
    /** 非正常终止原因。只用于渲染一行小字；null = 正常结束。 */
    val terminatedBy: TerminationReason? = null,
    /** 输入框待发送的附件（W3）。发送成功后清空；发送失败**不清空**（否则要重新选图）。 */
    val attachments: List<Attachment> = emptyList(),
    /** 非空 = 输入区上方渲染一行状态提示（重试中 / 等待首字节 / 已停止；切换中见 SWITCHING_IDENTITY，UI 侧优先派生）。 */
    val status: ChatStatus? = null,
    /**
     * 会话模式（W99），默认 [AgentMode.AGENT]。只存**本段对话当前模式**；下一段的默认值在
     * `SettingsRepository.agentMode`（两个真值源刻意分开：切模式是会话动作，改默认值是设置动作）。
     * `newConversation()` 回到设置里的默认模式、**不保留**当前模式。
     */
    val mode: AgentMode = AgentMode.AGENT,
    /**
     * 会话级压缩的产物描述（W10/S3，尾部摘要前置形态）。
     *
     * 非空 = 压缩区 `[droppedFromId..droppedToId]` 段不再进 history，摘要追加在尾部。
     * 只影响「发回模型的字节」：气泡本体仍留在 [bubbles] 里可回看。**不是第二份内容**，
     * 只是指针描述；撤销 = 清空本字段（`ChatViewModel.undoCompress`），无需回滚数据。
     */
    val compression: SessionCompression? = null,
    /**
     * 当前会话的计划（批 E）。
     *
     * **镜像，不是真值源**：真值在 `core-agent` 的 `PlanStateHolder`（per-session 工具表，
     * W110 起随沙箱落盘），本字段只由 `AgentEvent.PlanUpdated` 单向刷新。UI 不反写 ——
     * 反写会让「用户改了顺序但模型没看见」的分家成为可能。空 = 没有计划。
     */
    val plan: List<PlanStep> = emptyList(),
) {
    /** 发送按钮可用性：非流式、非身份切换在途、有输入或有附件、已配置端点。 */
    val canSend: Boolean
        get() = !isStreaming && !identitySwitching &&
            (input.isNotBlank() || attachments.isNotEmpty()) &&
            endpointLabel != null

    /**
     * 被压缩区移出 history 的气泡数（分隔卡上的「已压缩 N 条」）。
     *
     * 派生而不是另存一个计数：多存一个数就多一处会与 [bubbles] 漂移的真值。
     * 压缩区失效（id 不在列表里）时返回 0，与 `toHistoryMessages(compression)` 的回落一致。
     */
    val compressedBubbleCount: Int
        get() {
            val c = compression ?: return 0
            val from = bubbles.indexOfFirst { it.id == c.droppedFromId }
            val to = bubbles.indexOfFirst { it.id == c.droppedToId }
            return if (from < 0 || to < 0 || to < from) 0 else to - from + 1
        }
}
