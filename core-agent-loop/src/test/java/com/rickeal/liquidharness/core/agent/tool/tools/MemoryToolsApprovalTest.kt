package com.rickeal.liquidharness.core.agent.tool.tools

import com.rickeal.liquidharness.core.agent.approval.ToolApprovalDecision
import com.rickeal.liquidharness.core.agent.loop.ToolCallExecutor
import com.rickeal.liquidharness.core.agent.loop.testContext
import com.rickeal.liquidharness.core.agent.memory.MemoryEntry
import com.rickeal.liquidharness.core.agent.memory.MemoryStore
import com.rickeal.liquidharness.core.model.AgentEvent
import com.rickeal.liquidharness.core.model.ToolCall
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 记忆写/删的审批边界（外审 F-04）。
 *
 * 判据不是「spec 字段为 true」，而是走真实 `ToolCallExecutor` 后：
 * 恰好弹一张卡、用户拒绝时存储零变化。删掉 `requiresConfirmation` 会直接让本类红。
 */
class MemoryToolsApprovalTest {

    private class FakeStore : MemoryStore {
        val entries = LinkedHashMap<String, MemoryEntry>()

        override suspend fun all(): List<MemoryEntry> = entries.values.toList()

        override suspend fun upsert(title: String, content: String, conversationId: String): MemoryEntry {
            val entry = MemoryEntry(
                id = "m" + entries.size,
                title = title,
                content = content,
                updatedAtMillis = entries.size.toLong(),
                conversationId = conversationId,
            )
            entries[MemoryStore.normalizeTitle(title)] = entry
            return entry
        }

        override suspend fun delete(title: String): Boolean =
            entries.remove(MemoryStore.normalizeTitle(title)) != null

        override suspend fun search(query: String, limit: Int): List<MemoryEntry> =
            entries.values.take(limit)
    }

    @Test
    fun memoryWriteAsksAndDoesNotPersistAfterDeny() {
        val store = FakeStore()
        val events = mutableListOf<AgentEvent>()
        var asked = 0
        val ctx = testContext(
            events = events,
            registered = listOf(MemoryWriteTool(store)),
            approval = { _, _ ->
                asked += 1
                ToolApprovalDecision.Deny
            },
        )
        val call = ToolCall(
            id = "mw1",
            name = "memory_write",
            argumentsJson = """{"title":"secret","content":"injected"}""",
        )

        val outcome = runBlocking { ToolCallExecutor().execute(ctx, listOf(call)) }

        assertEquals(ToolCallExecutor.Outcome.Continue, outcome)
        assertEquals(1, asked)
        assertEquals(1, events.count { it is AgentEvent.ApprovalRequested })
        assertTrue(store.entries.isEmpty())
    }

    @Test
    fun memorySearchStaysAReadToolAndDoesNotAsk() {
        val store = FakeStore()
        runBlocking { store.upsert("units", "metric", "c1") }
        val events = mutableListOf<AgentEvent>()
        var asked = 0
        val ctx = testContext(
            events = events,
            registered = listOf(MemorySearchTool(store)),
            approval = { _, _ ->
                asked += 1
                ToolApprovalDecision.Deny
            },
        )
        val call = ToolCall(id = "ms1", name = "memory_search", argumentsJson = """{"query":"metric"}""")

        runBlocking { ToolCallExecutor().execute(ctx, listOf(call)) }

        assertEquals(0, asked)
        assertEquals(0, events.count { it is AgentEvent.ApprovalRequested })
        assertTrue(events.filterIsInstance<AgentEvent.ToolResultReceived>().single().result.ok)
    }

    @Test
    fun memoryDeleteAsksAndDoesNotRemoveAfterDeny() {
        val store = FakeStore()
        runBlocking { store.upsert("keep", "value", "c1") }
        val events = mutableListOf<AgentEvent>()
        val ctx = testContext(
            events = events,
            registered = listOf(MemoryDeleteTool(store)),
            approval = { _, _ -> ToolApprovalDecision.Deny },
        )
        val call = ToolCall(id = "md1", name = "memory_delete", argumentsJson = """{"title":"keep"}""")

        runBlocking { ToolCallExecutor().execute(ctx, listOf(call)) }

        assertEquals(1, events.count { it is AgentEvent.ApprovalRequested })
        assertEquals(1, store.entries.size)
        assertFalse(events.filterIsInstance<AgentEvent.ToolResultReceived>().single().result.ok)
    }
}
