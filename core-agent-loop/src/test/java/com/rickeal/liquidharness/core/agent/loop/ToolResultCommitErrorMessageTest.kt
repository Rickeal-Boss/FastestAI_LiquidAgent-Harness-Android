package com.rickeal.liquidharness.core.agent.loop

import com.rickeal.liquidharness.core.model.AgentEvent
import com.rickeal.liquidharness.core.model.Role
import com.rickeal.liquidharness.core.model.ToolCall
import com.rickeal.liquidharness.core.model.ToolResult
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 聚合降级按有效长度记账的判据（W173 F5）。
 *
 * `output` 为空而 `errorMessage` 超长时，旧 `boundAggregate` 以 `output.length` 求和恒 0，
 * 整批超长失败结果原样进 TOOL 消息；修复后按 `maxOf(output, errorMessage)` 记账并把
 * 最旧一条换成占位、清掉其 errorMessage（否则占位后仍超长）。
 */
class ToolResultCommitErrorMessageTest {

    @Test
    fun oversizedErrorMessagesTriggerAggregateOmission() {
        val events = mutableListOf<AgentEvent>()
        val ctx = testContext(events)
        val calls = (1..3).map { ToolCall(id = "c$it", name = "read", argumentsJson = "{}") }
        val results = calls.map {
            ToolResult(callId = it.id, name = it.name, ok = false, errorMessage = "e".repeat(25_000))
        }

        runBlocking { ToolResultCommit().commit(ctx, calls, results) }

        val tool = ctx.state.working().last()
        assertEquals(Role.TOOL, tool.role)
        assertEquals("[omitted: aggregated limit, 25000 chars]", tool.toolResults[0].output)
        assertNull(tool.toolResults[0].errorMessage)
        assertTrue(tool.toolResults[0].truncated)
        assertEquals(25_000, tool.toolResults[1].errorMessage?.length)
        assertEquals(25_000, tool.toolResults[2].errorMessage?.length)
        assertEquals(listOf("c1", "c2", "c3"), tool.toolResults.map { it.callId })
    }
}
