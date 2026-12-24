package com.rickeal.liquidharness.core.agent.tool

import com.rickeal.liquidharness.core.agent.policy.AgentPolicy
import com.rickeal.liquidharness.core.model.ToolCall
import com.rickeal.liquidharness.core.model.ToolEffect
import com.rickeal.liquidharness.core.model.ToolResult
import com.rickeal.liquidharness.core.model.ToolSpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * 单条限长对 `errorMessage` 生效的判据（W173 F5）。
 *
 * 消费端 `output.ifBlank { errorMessage }` 会把失败结果的长 errorMessage 整段发给
 * provider；旧 `clamp` 只看 `output.length`，超长错误信息完全绕过出口限长。
 */
class ToolResultLimiterErrorMessageTest {

    private val policy = AgentPolicy()
    private val limiter = ToolResultLimiter()
    private val call = ToolCall(id = "c1", name = "read", argumentsJson = "{}")
    private val tool = StubTool(ToolSpec(name = "read", description = "d", effect = ToolEffect.READ))

    @Test
    fun oversizedErrorMessageIsClampedWithMarkerAndSmallOneIsUntouched() {
        val big = ToolResult(
            callId = "c1", name = "read", ok = false,
            errorMessage = "e".repeat(50_000),
        )

        val clamped = limiter.clamp(call, big, tool, policy)

        assertTrue(clamped.truncated)
        val error = clamped.errorMessage ?: throw AssertionError("errorMessage must be retained")
        assertTrue(error.length <= policy.maxToolResultChars, "error=${error.length}")
        assertTrue(error.endsWith("chars omitted]"), error.takeLast(48))
        assertEquals(big.output, clamped.output)
        assertFalse(clamped.ok)

        val small = ToolResult(callId = "c1", name = "read", ok = false, errorMessage = "short error")
        assertSame(small, limiter.clamp(call, small, tool, policy))
    }

    private class StubTool(override val spec: ToolSpec) : Tool {
        override suspend fun invoke(argumentsJson: String): ToolResult =
            ToolResult(callId = "c1", name = spec.name, ok = true, output = "ok")
    }
}
