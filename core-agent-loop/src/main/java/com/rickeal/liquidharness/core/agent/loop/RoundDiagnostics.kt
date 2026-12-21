package com.rickeal.liquidharness.core.agent.loop

import com.rickeal.liquidharness.core.agent.log.AgentLogStore
import com.rickeal.liquidharness.core.model.FinishReason

/**
 * 首字节超时的失败文案。**纯 ASCII**：`core-agent` 的 main 源集不许有中文字面量
 * （守卫 G16），用户可见的中文由 UI 层按错误类映射（`strings.xml`）。
 *
 * 措辞里保留 `timeout` 这个词：它既是 `EngineErrorKind.TIMEOUT` 的 grep 锚点，
 * 也是「发生了什么」的全部信息 —— 不写内部词（引擎 / 会话 / SSE）。
 */
internal fun firstByteTimeoutMessage(timeoutMillis: Long): String =
    "timeout: no response from provider within " + timeoutMillis + "ms"

/**
 * 「有内容但无 `finish_reason`」= 被截断，不是正常结束（`AGENTS.md` §五.6）。
 *
 * 正常情况下 adapter 会补终帧（`ProviderAdapter.finish`）；这里再兜一层是因为
 * 半截回答被当完整回答落库是**静默缺陷** —— 不崩不报错，只是内容错。
 */
internal fun truncationFallback(ctx: TurnContext, hasToolCalls: Boolean): FinishReason? {
    val hasText = ctx.state.textLength() > 0
    if (!hasText && !hasToolCalls) return null
    AgentLogStore.warn("stream ended without finish_reason; treating as truncated (chars=" + ctx.state.textLength() + ")")
    return FinishReason.LENGTH
}
