package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.agent.tool.ToolRegistry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * [SessionRegistry] 的三条判据（canonical #4）：
 *
 * 1. **同 sid 同一实例** —— 分支链共享沙箱，MCP 工具面不能因 run 重建而分家；
 * 2. **异 sid 隔离** —— 会话 A 的 `file_write` 永不落到会话 B 的根；
 * 3. **sid 白名单 fail-closed** —— 非法 id 在 builder 之前抛，不给路径穿越留方言。
 *
 * builder 用计数假实现（返回空 [ToolRegistry]），全程不碰 Android / 磁盘。
 */
class SessionRegistryTest {

    /** 记录每个 sid 被构造的次数，同时验证「缓存命中不重复构造」。 */
    private class CountingBuilder {
        val calls = mutableListOf<String>()
        val registry = SessionRegistry(builder = { sid ->
            calls += sid
            ToolRegistry()
        })
    }

    @Test
    fun sameSandboxIdReturnsSameInstanceAndBuildsOnce() {
        val b = CountingBuilder()
        val first = b.registry.forSession("abc123")
        val second = b.registry.forSession("abc123")
        assertSame(first, second, "同 sandboxId 必须是同一实例（分支链共享工具面）")
        assertEquals(listOf("abc123"), b.calls, "缓存命中不得重复构造")
        assertEquals(1, b.registry.size)
    }

    @Test
    fun differentSandboxIdsAreIsolated() {
        val b = CountingBuilder()
        val a = b.registry.forSession("sessionA")
        val other = b.registry.forSession("sessionB")
        assertNotSame(a, other, "不同 sandboxId 必须互相隔离")
        assertEquals(listOf("sessionA", "sessionB"), b.calls)
        assertEquals(2, b.registry.size)
    }

    @Test
    fun newIdShapedSandboxIsAccepted() {
        // newId() 产出 32 位 hex —— 生产路径的实际形态，必须放行。
        val b = CountingBuilder()
        val sid = "0123456789abcdef0123456789abcdef"
        b.registry.forSession(sid)
        assertEquals(listOf(sid), b.calls)
    }

    @Test
    fun pathEscapeSandboxIdsAreRejectedBeforeBuilder() {
        val b = CountingBuilder()
        val bad = listOf(
            "../evil",
            "a/b",
            "a\\b",
            "..",
            "%2e%2e",
            "a\u0000b",
            "",
            " ",
            "a b",
            "C:",
        )
        for (sid in bad) {
            assertFailsWith<IllegalArgumentException>("应拒绝 sandboxId=$sid") {
                b.registry.forSession(sid)
            }
        }
        // 关键：被拒的 id 一个都没进 builder（不落目录、不建工具面）。
        assertTrue(b.calls.isEmpty(), "非法 sid 必须在 builder 之前抛，实际 calls=${b.calls}")
        assertEquals(0, b.registry.size)
    }

    /**
     * W100：LRU 上限。容量 2 时建 A→B，再摸一次 A（把 A 移到队尾），然后建 C ⇒ 被逐出的是 B。
     *
     * 判据形态：**再取 B 必须重新构造**（builder 调用 +1）且拿到的是新实例；A 仍命中旧实例。
     * 这条正控同时证明「逐出后 MCP 需重下发」这条 KDoc 不是空话。
     */
    @Test
    fun evictsLeastRecentlyUsedSessionBeyondCapacity() {
        val calls = mutableListOf<String>()
        val registry = SessionRegistry(
            builder = { sid -> calls += sid; ToolRegistry() },
            maxSessions = 2,
        )
        val firstA = registry.forSession("aaa")
        registry.forSession("bbb")
        // 摸 A ⇒ A 变最近使用，B 成为最久未用。
        assertSame(firstA, registry.forSession("aaa"))
        registry.forSession("ccc")
        assertEquals(2, registry.size, "上限 2：逐出后仍是 2")
        assertEquals(listOf("aaa", "bbb", "ccc"), calls, "逐出本身不重建")
        val rebuiltB = registry.forSession("bbb")
        assertEquals(listOf("aaa", "bbb", "ccc", "bbb"), calls, "被逐出的 B 必须重建")
        assertNotSame(rebuiltB, firstA)
        // 此时被逐出的是 aaa（第 6 步插入 bbb 时它是最久未用）⇒ ccc 仍命中缓存，不重建。
        registry.forSession("ccc")
        assertEquals(4, calls.size, "ccc 仍在缓存里：命中不得重建")
    }

    /** 容量必须为正：0 会让「每次 forSession 都逐出」变成静默空转。 */
    @Test
    fun rejectsNonPositiveCapacity() {
        assertFailsWith<IllegalArgumentException> {
            SessionRegistry(builder = { ToolRegistry() }, maxSessions = 0)
        }
    }
}
