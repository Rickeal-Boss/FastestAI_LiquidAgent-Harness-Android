package com.rickeal.liquidharness.core.chat

import com.rickeal.liquidharness.core.agent.loop.FILTERED_KIND
import com.rickeal.liquidharness.core.agent.loop.TRUNCATED_KIND
import com.rickeal.liquidharness.core.model.AgentEvent
import com.rickeal.liquidharness.core.model.PromptCacheStatus
import com.rickeal.liquidharness.core.model.Role
import com.rickeal.liquidharness.core.model.SecretRedactor
import com.rickeal.liquidharness.core.model.TerminationReason
import com.rickeal.liquidharness.core.model.TokenUsage
import com.rickeal.liquidharness.core.model.ToolCall
import com.rickeal.liquidharness.core.model.ToolResult
import com.rickeal.liquidharness.core.model.cacheHitRatio
import com.rickeal.liquidharness.core.model.newId
import com.rickeal.liquidharness.core.model.promptCacheStatus
import java.util.Locale

/**
 * `AgentEvent` → [ChatUiState] 的**纯函数**归约：流式 bug（重复气泡、半截落库、取消不收敛）
 * 只有在能构造任意事件序列时才测得出（旧仓与协程副作用写在一起，只能靠真机点）。
 *
 * ## 不变量（每条都有单测钉住）
 *
 * 1. `TextDelta` / `ReasoningDelta` 只改 streaming、不碰 bubbles；定稿事件才生成气泡。
 * 2. 三个终态**必定**清空 streaming 并置 `isStreaming=false`。
 * 3. `ToolResultReceived` / `ToolSkipped` **只更新不新建**轨迹（`AGENTS.md` §五.3）。
 * 4. `ApprovalRequested` 归约器**不碰** `pendingApproval`（打开卡片是 ViewModel handler 的职责，
 *    它写完 state 还要把同一个句柄存进字段）；但**终态事件必须清**它（finish / fail / Cancelled
 *    里的 `pendingApproval = null`）—— run 已收敛，卡不能再挂着。两者不矛盾：前者是「不打开」，
 *    后者是「必须关掉」。内核仍必须发该事件（审计/日志消费方要它）。
 * 5. `Retrying`（重发）与 `StreamReset`（丢弃已流出文本）语义不同，分支刻意分开。
 */
object EventReducer {

    fun reduce(state: ChatUiState, event: AgentEvent): ChatUiState = when (event) {
        // 新一轮开始 ⇒ 请求已发出、一个字节都还没回。每轮都要重新进入：工具阶段之后的
        // 第二轮同样要等首字节，不进入就会显示「上一轮的正文」而实际上什么都没在跑。
        is AgentEvent.RoundStarted -> state.copy(
            round = event.round,
            maxRounds = event.maxRounds,
            status = ChatStatus.WAITING_FIRST_BYTE,
        )
        is AgentEvent.TextDelta -> appendText(state, event.text)
        is AgentEvent.ReasoningDelta -> appendReasoning(state, event.text)
        is AgentEvent.ToolCallStarted -> startTrace(state, event.call)
        is AgentEvent.ToolResultReceived -> finishTrace(state, event.result)
        is AgentEvent.ToolSkipped -> skipTrace(state, event.call, event.reason)
        // 审批卡**不在归约器里写**：唯一写者是 `ChatViewModel` 的审批 handler —— 它写完
        // state 还要把同一个句柄存进字段，两者配对。归约器再写一遍会形成隐式顺序依赖：
        // `onEvent` 先跑 handler 再跑 reduce，谁最后写谁赢；handler 将来多一个字段会被这份
        // 不带该字段的副本抹掉，而两边内容「看起来一样」，极难定位。
        is AgentEvent.ApprovalRequested -> state
        is AgentEvent.UsageUpdated -> state.copy(
            contextTokens = event.prompt,
            usageLabel = buildUsageLabel(
                event.prompt,
                event.completion,
                event.cachedPrompt,
                event.cacheWrite,
            ),
        )
        is AgentEvent.Finished -> finish(state, event.text, event.terminatedBy, event.report?.kind)
        is AgentEvent.Failed -> fail(state, event.message, event.terminatedBy)
        is AgentEvent.Cancelled -> finish(state, event.partialText, null)
        // 重发请求 ⇒ 服务端会从头再发一遍，旧文本必须丢弃，否则同一句话出现两遍。
        // 重试必须可见：真机实测「只显示三个点」时，用户无法区分慢与死。
        is AgentEvent.Retrying -> state.copy(
            streaming = StreamingState(isStreaming = true),
            status = ChatStatus.RETRYING,
        )
        // 丢弃本轮已流出文本 ⇒ 同上清空，但不动「是否在流式」。
        is AgentEvent.StreamReset -> state.copy(
            streaming = state.streaming.copy(text = "", reasoning = ""),
        )
        // W101/批E：计划是**单向镜像** —— 工具侧（PlanStateHolder）写，本分支只刷新 UI。
        is AgentEvent.PlanUpdated -> state.copy(plan = event.steps)
        // 以下事件本仓 W1 无对应 UI：技能系统 / MCP 都还没接，
        // 显式列出而不是 `else`，新增事件时编译期强制处理。
        is AgentEvent.MessageCommitted,
        is AgentEvent.SkillLoaded,
        is AgentEvent.ToolSourceUpdated,
        -> state
    }

    /**
     * 追加流式正文。节流由调用方（`ChatViewModel`）负责：它把 120ms 内的增量合并成一次
     * 调用，本函数只做纯追加 —— 这样「节流窗口多大」不进入归约逻辑，可独立调整。
     */
    fun appendText(state: ChatUiState, text: String): ChatUiState {
        if (text.isEmpty()) return state
        return state.copy(
            streaming = state.streaming.copy(
                text = state.streaming.text + text,
                isStreaming = true,
            ),
            isStreaming = true,
            errorMessage = null,
            // 有正文产出 ⇒ 重试已恢复，提示必须消失，否则会一直挂着。
            status = null,
        )
    }

    /**
     * 流式双通道一次合并（W195）：节流窗口内同时攒下的正文与思考只做一次 state.copy，
     * 避免 120ms 窗内两次 StateFlow 发射与两次整页重组。单通道语义与 [appendText] /
     * [appendReasoning] 逐条一致（只有思考时不清 errorMessage；任一有内容即清 status）。
     */
    fun appendDeltas(state: ChatUiState, text: String, reasoning: String): ChatUiState {
        if (text.isEmpty() && reasoning.isEmpty()) return state
        return state.copy(
            streaming = state.streaming.copy(
                text = if (text.isEmpty()) state.streaming.text else state.streaming.text + text,
                reasoning = if (reasoning.isEmpty()) state.streaming.reasoning else state.streaming.reasoning + reasoning,
                isStreaming = true,
            ),
            isStreaming = true,
            errorMessage = if (text.isNotEmpty()) null else state.errorMessage,
            status = null,
        )
    }

    /** 追加思考通道内容。与正文分开存，避免 reasoning 被当成回答正文发回模型。 */
    fun appendReasoning(state: ChatUiState, text: String): ChatUiState {
        if (text.isEmpty()) return state
        return state.copy(
            streaming = state.streaming.copy(
                reasoning = state.streaming.reasoning + text,
                isStreaming = true,
            ),
            isStreaming = true,
            // 思考也是「模型开口了」：等待态必须立刻退出，否则状态行会在思考块上方
            // 一直涨秒数，看起来像「没响应」——用户会去点停止。
            status = null,
        )
    }

    /** 追加用户气泡并清空输入框。 */
    fun appendUser(
        state: ChatUiState,
        text: String,
        attachments: List<com.rickeal.liquidharness.core.model.Attachment> = emptyList(),
    ): ChatUiState =
        if (text.isBlank() && attachments.isEmpty()) {
            state
        } else {
            state.copy(
                bubbles = state.bubbles + ChatBubble(
                    id = newId(),
                    role = Role.USER,
                    text = text,
                    attachments = attachments,
                ),
                input = "",
                // 附件随用户消息一起「消耗」：留着会跟着下一条消息再发一次（重复计费）。
                attachments = emptyList(),
                errorMessage = null,
                terminatedBy = null,
                toolTraces = emptyList(),
                // W196：流式残段一并清 —— run 未经终态事件结束时 `finally` 的兜底刷新会把半截正文留在
                // `streaming`，下一轮增量接在残段后面（Cancelled / Failed 读 `streaming.text` 定稿 ⇒ 串台）。
                streaming = StreamingState(),
            )
        }

    /**
     * 新建轨迹。**唯一的创建点** —— [finishTrace] / [skipTrace] 只更新。
     *
     * id 取 `ToolCall.id`：它就是内核侧 `ToolResult.callId` 的回传键。
     * 为空时补一个 `newId()`（坏 JSON 场景下模型可能给出空 id，补 id 好过让轨迹
     * 永远停在 RUNNING —— 那样它既更新不到也折叠不了）。
     * 参数上屏前过 [SecretRedactor]（`api_key` 等形态不得原样上屏）。
     */
    private fun startTrace(state: ChatUiState, call: ToolCall): ChatUiState {
        val trace = ToolTrace(
            id = call.id.ifBlank { newId() },
            name = call.name,
            arguments = SecretRedactor.redact(call.argumentsJson),
        )
        return state.copy(
            toolTraces = state.toolTraces + trace,
            // 首个工具调用到达 = 模型已经开口（工具优先的模型常常一个正文字都不吐）。
            // 不清掉等待态，这一轮会一直显示「正在等待模型响应」而工具卡已经在跑了。
            status = null,
        )
    }

    /**
     * 回填结果。**只更新不新建**：找不到轨迹就原样返回（`AGENTS.md` §五.3 的第一条）。
     *
     * 上屏一律用 [ToolResult.shown]（脱敏后的展示文本），不直接读 `output` ——
     * `output` 可能含 API Key 之类的原文（见 `ToolResult` KDoc）。
     */
    private fun finishTrace(state: ChatUiState, result: ToolResult): ChatUiState {
        val index = state.toolTraces.indexOfLast { it.id == result.callId }
        if (index < 0) return state
        val next = state.toolTraces.toMutableList()
        next[index] = next[index].copy(
            status = if (result.ok) ToolTraceStatus.OK else ToolTraceStatus.FAILED,
            result = result.shown,
            elapsedMillis = result.elapsedMillis,
        )
        return state.copy(toolTraces = next)
    }

    /** 跳过（策略拒绝 / 审批拒绝）。同样**只更新不新建**。 */
    private fun skipTrace(state: ChatUiState, call: ToolCall, reason: String): ChatUiState {
        val index = state.toolTraces.indexOfLast { it.id == call.id }
        if (index < 0) return state
        val next = state.toolTraces.toMutableList()
        next[index] = next[index].copy(status = ToolTraceStatus.SKIPPED, result = reason)
        return state.copy(toolTraces = next)
    }

    /**
     * 收敛：把在途内容定稿成一条气泡。
     *
     * [finalText] 为空时保留累积文本（服务端没给 `finish_reason` 的半截流场景，
     * `AGENTS.md` §五.6）；正文、思考、工具轨迹**全空**时不生成气泡 ——
     * 空气泡会让用户以为「模型回了但内容丢了」，而实际是什么都没发生。
     *
     * 工具轨迹在这里搬进气泡：run 结束后流式区整体消失，轨迹留在状态里就再也没人渲染。
     */
    private fun finish(
        state: ChatUiState,
        finalText: String,
        terminatedBy: TerminationReason?,
        reportKind: String? = null,
    ): ChatUiState {
        val text = finalText.ifEmpty { state.streaming.text }
        val reasoning = state.streaming.reasoning
        val traces = settledTraces(state.toolTraces)
        val bubbles = if (text.isBlank() && reasoning.isBlank() && traces.isEmpty()) {
            state.bubbles
        } else {
            state.bubbles + ChatBubble(
                id = newId(),
                role = Role.MODEL,
                text = text,
                reasoning = reasoning,
                traces = traces,
            )
        }
        return state.copy(
            bubbles = bubbles,
            streaming = StreamingState(),
            toolTraces = emptyList(),
            // 一个字都没产出就被停止 ⇒ 明确告诉用户「已停止」，而不是留一个空落点。
            // 有内容时不提示：气泡本身就是落点。
            // W24-02：截断诊断卡 ⇒ 状态行提示「回答可能不完整」（气泡照常生成，内容不丢）。
            // 正常结束必须**回落 null**，否则提示会永久挂着。
            // W193 · P2-1：FILTER 排在最前（过滤常无正文，不能落成「已停止（本轮无产出）」）。
            status = when {
                reportKind == FILTERED_KIND -> ChatStatus.FILTERED
                text.isBlank() && reasoning.isBlank() && traces.isEmpty() -> ChatStatus.CANCELLED_EMPTY
                reportKind == TRUNCATED_KIND -> ChatStatus.TRUNCATED
                else -> null
            },
            isStreaming = false,
            pendingApproval = null,
            terminatedBy = terminatedBy,
        )
    }

    /**
     * 失败：保留已收到的部分文本（用户至少能看到模型说到哪了），并置错误文案。
     *
     * 部分文本不设 `errorMessage` 到气泡上 —— 错误条已经在状态区显示一次，
     * 同一句话在气泡里再出现一次只是噪声。
     */
    private fun fail(
        state: ChatUiState,
        message: String,
        terminatedBy: TerminationReason?,
    ): ChatUiState {
        val text = state.streaming.text
        val reasoning = state.streaming.reasoning
        val traces = settledTraces(state.toolTraces)
        val bubbles = if (text.isBlank() && reasoning.isBlank() && traces.isEmpty()) {
            state.bubbles
        } else {
            state.bubbles + ChatBubble(
                id = newId(),
                role = Role.MODEL,
                text = text,
                reasoning = reasoning,
                traces = traces,
            )
        }
        return state.copy(
            bubbles = bubbles,
            streaming = StreamingState(),
            toolTraces = emptyList(),
            isStreaming = false,
            // W177：错误正文来自 provider / 引擎（HTTP 错误体、URL、异常消息），可能回显
            // api_key 等敏感形态 —— 上屏前必须过脱敏（与轨迹卡 `shown` 同一契约面）。
            errorMessage = SecretRedactor.redact(message),
            pendingApproval = null,
            terminatedBy = terminatedBy,
            // 失败必须清状态行：首字节超时就是在等待态里失败的，不清的话
            // 「正在等待模型响应… 120s」会一直跳，旁边还挂着一条错误 —— 用户不知道该信哪个。
            status = null,
        )
    }

    /**
     * 上下文用量标签。**纯 ASCII**（中文文案走 `strings.xml`，G16）。
     *
     * `cached` 走 [promptCacheStatus] 四态：`HIT`/`MISS` 给命中量 + 命中率；
     * `CACHE_FIELDS_NOT_REPORTED` ⇒ `(cache n/a)`（查端点是否支持缓存字段，而不是显示
     * 一个不存在命中率的 `0.0%`）；`USAGE_NOT_OBSERVED` ⇒ 空标签。
     *
     * W9-04：命中率**不自己算**（旧码 `cached * 100.0 / prompt` 与账本口径分叉），统一调
     * [cacheHitRatio]，分母一次钉死（`prompt + cacheWrite`，写入也计费）。
     *
     * ⚠️ 能力边界：本标签只回答「**这次请求有没有命中**」，不回答「为什么没命中」——缓存
     * 命中的最小前缀长度是**端点侧性质**，短前缀下 `0.0%` 是正确值。
     */
    private fun buildUsageLabel(prompt: Int, completion: Int, cached: Int?, cacheWrite: Int?): String {
        // usageObserved 的等价判据：本函数只在有 usage 时被调（prompt/completion 全 0 ⇒ 空标签）。
        val status = promptCacheStatus(cached, usageObserved = prompt > 0 || completion > 0)
        val cachePart = when (status) {
            PromptCacheStatus.USAGE_NOT_OBSERVED -> return ""
            PromptCacheStatus.CACHE_FIELDS_NOT_REPORTED -> " (cache n/a)"
            PromptCacheStatus.HIT, PromptCacheStatus.MISS -> if (prompt <= 0) {
                " (" + cached + " cached)"
            } else {
                val ratio = cacheHitRatio(
                    TokenUsage(prompt = prompt, cachedPromptTokens = cached, cacheWriteTokens = cacheWrite)
                )
                val rate = (ratio ?: 0.0) * 100.0
                // W162：命中率前置 —— W162 起用量与上下文共用一行（排版优化），行宽不足时
                // 从尾部截断，命中率（可操作的信号）必须比 cached 计数（细节）后消失。
                " (" + String.format(Locale.US, "%.1f", rate) + "%, " + cached + " cached)"
            }
        }
        return compact(prompt) + " in / " + compact(completion) + " out" + cachePart
    }

    private fun settledTraces(traces: List<ToolTrace>): List<ToolTrace> =
        if (traces.none { it.status == ToolTraceStatus.RUNNING }) traces
        else traces.map {
            if (it.status == ToolTraceStatus.RUNNING) {
                // W192 · H-13：取消 / 失败时在途轨迹必须落终态，否则气泡里永久转圈。
                it.copy(status = ToolTraceStatus.FAILED, result = it.result ?: "interrupted")
            } else {
                it
            }
        }

    private fun compact(value: Int): String = when {
        value >= 1000 -> ((value / 100) / 10.0).toString() + "k"
        else -> value.toString()
    }
}
