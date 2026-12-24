package com.rickeal.liquidharness.core.agent.context

import com.rickeal.liquidharness.core.model.ChatMessage
import com.rickeal.liquidharness.core.model.Role
import com.rickeal.liquidharness.core.model.ToolCall
import com.rickeal.liquidharness.core.model.ToolResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 硬预算原地收缩按有效长度记账的判据（W173 F5）。
 *
 * 旧 `shrinkToCharCap` 只拿 `output.length` 判占位长度，失败结果 `output=""` 时
 * `placeholder.length >= 0` 恒真 ⇒ 一条都砍不动；`replaceResult` 又留着超长
 * `errorMessage` ⇒ 即便换占位也不减字节。修复后按 `maxOf(output, errorMessage)` 记账并清空 errorMessage。
 */
class HardBudgetShrinkerErrorMessageTest {

    @Test
    fun oversizedErrorMessagesAreShrunkToPlaceholdersAndAccountedAccurately() {
        val results = (0..2).map { index ->
            ToolResult(
                callId = "c$index", name = "file_read", ok = false,
                errorMessage = "e".repeat(4_000),
            )
        }
        val messages = listOf(
            ChatMessage(id = "u", role = Role.USER, text = "x"),
            ChatMessage(
                id = "m", role = Role.MODEL,
                toolCalls = results.map { ToolCall(id = it.callId, name = it.name, argumentsJson = "{}") },
            ),
            ChatMessage(id = "t", role = Role.TOOL, toolResults = results),
        )

        val shrunk = HardBudgetShrinker.shrinkToCharCap(messages, 4_000)
        val out = shrunk.messages.flatMap { it.toolResults }

        assertEquals(2, shrunk.shrunk)
        assertTrue(out[0].output.startsWith("[omitted: hard budget, 4000 chars]"), out[0].output)
        assertNull(out[0].errorMessage)
        assertTrue(out[0].truncated)
        assertTrue(out[1].output.startsWith("[omitted: hard budget, 4000 chars]"), out[1].output)
        assertNull(out[1].errorMessage)
        assertEquals(4_000, out[2].errorMessage?.length, "newest result stays intact")
        assertEquals(
            HardBudgetShrinker.promptChars(shrunk.messages),
            shrunk.chars,
            "reported chars must match the actual effective length of the returned messages",
        )
    }
}
