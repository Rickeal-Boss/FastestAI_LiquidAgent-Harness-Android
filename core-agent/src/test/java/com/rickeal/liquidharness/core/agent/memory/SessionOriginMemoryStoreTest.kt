package com.rickeal.liquidharness.core.agent.memory

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * W204 会话来源层单测。
 *
 * 判据两点：① upsert 的 conversationId 被 origin() 覆写（W201 观察②：模型写的记忆
 * 此前恒为空串，溯源通道未开）；② origin() 在**写入时刻**读取而非构造期快照 ——
 * per-session 工具表按 sandboxId LRU 缓存、分支后同 sid 复用同一 wrapper，快照会把
 * 首条会话的 id 永久钉死、旧表跨分支串台。内层用记录式假实现：本层只测覆写与委托
 * 形状，落盘行为是 `FileMemoryStoreTest` 的职责。
 */
class SessionOriginMemoryStoreTest {

    /** 记录每次 upsert 收到的三参（含 conversationId），供断言覆写是否发生。 */
    private class RecordingStore : MemoryStore {
        val upserts = mutableListOf<Triple<String, String, String>>()
        private val entries = mutableListOf<MemoryEntry>()

        override suspend fun all(): List<MemoryEntry> = entries.sortedByDescending { it.updatedAtMillis }

        override suspend fun upsert(
            title: String,
            content: String,
            conversationId: String,
        ): MemoryEntry {
            upserts += Triple(title, content, conversationId)
            val entry = MemoryEntry(
                title = title,
                content = content,
                conversationId = conversationId,
                updatedAtMillis = (entries.maxOfOrNull { it.updatedAtMillis } ?: 0L) + 1,
            )
            entries.removeAll { MemoryStore.normalizeTitle(it.title) == MemoryStore.normalizeTitle(title) }
            entries.add(entry)
            return entry
        }

        override suspend fun delete(title: String): Boolean =
            entries.removeAll { MemoryStore.normalizeTitle(it.title) == MemoryStore.normalizeTitle(title) }

        override suspend fun search(query: String, limit: Int): List<MemoryEntry> =
            entries.filter {
                it.title.contains(query, ignoreCase = true) || it.content.contains(query, ignoreCase = true)
            }.take(limit)
    }

    /**
     * m1：upsert 后 all() 首条 conversationId == origin 值（≠ 入参默认 ""），
     * 且覆写发生在**进入内层之前**（内层收到的第三参已是 origin 值）。
     * 必红变异：覆写退回透传入参（inner.upsert(title, content, conversationId)）⇒ 红。
     */
    @Test
    fun upsertOverridesConversationIdWithOrigin() = runBlocking {
        val inner = RecordingStore()
        val store = SessionOriginMemoryStore(inner) { "conv-204" }

        val entry = store.upsert("user prefers metric", "units")

        assertEquals("conv-204", entry.conversationId)
        assertEquals("conv-204", store.all().single().conversationId, "all() 读回的必须是 origin 值")
        assertEquals(
            "conv-204",
            inner.upserts.single().third,
            "内层收到的第三参必须是覆写后的 origin 值，不是入参默认空串",
        )
    }

    /**
     * m2：origin 动态性 —— 同一 wrapper origin=A 写一条，持有者改 B 再写一条 ⇒
     * 第二条 = B，第一条仍是 A（钉 LRU 旧表跨分支不串台）。
     * 必红变异：origin 改成构造期快照（val originId = origin()）⇒ 第二条也 = A，红。
     */
    @Test
    fun originIsReadAtWriteTimeSoReusedWrapperFollowsTheSession() = runBlocking {
        val inner = RecordingStore()
        var current = "conv-A"
        val store = SessionOriginMemoryStore(inner) { current }

        store.upsert("before branch", "1")
        current = "conv-B"
        val second = store.upsert("after branch", "2")

        assertEquals("conv-B", second.conversationId)
        assertEquals(
            listOf("conv-A", "conv-B"),
            inner.upserts.map { it.third },
            "同一 wrapper 跨会话复用时，每条写入都必须取当时刻的 origin，不得串台",
        )
    }
}
