package com.rickeal.liquidharness.core.agent.loop

import com.rickeal.liquidharness.core.model.FinishReason
import com.rickeal.liquidharness.core.model.ToolCall

/**
 * 本轮生成的结论。
 *
 * 三态而不是 Boolean：`Terminated` 与 `TextOnly` 在旧仓曾共用「继续」语义，
 * 结果失败分支被静默当成正常收尾（`AgentRunner.kt:955-959` 的同类事故）。
 */
sealed interface RoundOutcome {

    /** 只出了文本，没有工具调用 ⇒ 本轮即终点。 */
    data class TextOnly(val finishReason: FinishReason?) : RoundOutcome

    /** 有工具调用（W2 起由 `ToolCallExecutor` 执行；W1 无工具时该分支不可达）。 */
    data class ToolCalls(val calls: List<ToolCall>, val finishReason: FinishReason?) : RoundOutcome

    /** 已 emit 终态事件，调用方直接返回 `Step.Terminated`。 */
    data object Terminated : RoundOutcome
}
