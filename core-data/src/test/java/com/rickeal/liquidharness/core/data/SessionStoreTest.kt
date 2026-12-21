package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.model.ConversationIdentity
import com.rickeal.liquidharness.core.model.newConversation
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * [SessionStore] 落盘往返 + [sandboxFilesFor] 的 sandboxId 白名单（canonical #4）。
 *
 * 判据重点两条：
 * 1. **落盘后可读回**（换实例模拟重启）—— 会话身份的价值就是跨进程存活；
 * 2. **路径穿越 fail-closed**：非法 sandboxId 一律抛，合法 id 落到 `sandboxes/<id>`。
 */
class SessionStoreTest {

    private fun storeWithDir(): Pair<SessionStore, java.io.File> {
        val dir = Files.createTempDirectory("session-test").toFile()
        return SessionStore(JsonFileStore(dir)) to dir
    }

    @Test
    fun saveThenLoadRoundTripAcrossInstances() = runBlocking {
        val (first, dir) = storeWithDir()
        val id = newConversation { 42L }
        assertTrue(first.save(id))

        // 换实例读同一目录 —— 模拟「重启 App」。
        val second = SessionStore(JsonFileStore(dir))
        val loaded = second.load()
        assertEquals(id, loaded)
    }

    @Test
    fun loadMissingReturnsNull() = runBlocking {
        val (store, _) = storeWithDir()
        assertNull(store.load())
    }

    @Test
    fun corruptedFileYieldsNullNotCrash() = runBlocking {
        val (store, dir) = storeWithDir()
        dir.resolve(SessionStore.FILE_NAME).writeText("{not json")
        assertNull(store.load())
        // 损坏文件不被读路径覆盖（留一次手工抢救的机会）。
        assertEquals("{not json", dir.resolve(SessionStore.FILE_NAME).readText())
    }

    // ── sandboxFilesFor：canonical #4 白名单 ────────────────────────────────

    @Test
    fun sandboxFilesForValidIdLandsUnderSandboxes() {
        val base = Files.createTempDirectory("sandbox-base").toFile()
        val store = sandboxFilesFor(base, "abc123_-XYZ")
        val expected = java.io.File(base, "sandboxes/abc123_-XYZ")
        assertEquals(expected, store.file("memory.md").parentFile)
    }

    @Test
    fun sandboxFilesForRejectsPathTraversalIds() {
        val base = Files.createTempDirectory("sandbox-base").toFile()
        val bad = listOf("../evil", "a/b", "a\\b", "..", "%2e", "a\u0000b", "", "a b")
        for (id in bad) {
            val thrown = try {
                sandboxFilesFor(base, id)
                null
            } catch (e: IllegalArgumentException) {
                e
            }
            assertTrue(thrown != null, "sandboxId 非法必须抛 IllegalArgumentException: [$id]")
        }
    }

    @Test
    fun sandboxFilesForNewIdAlwaysAccepted() {
        val base = Files.createTempDirectory("sandbox-base").toFile()
        // newId() 产出 32 位 hex，必然匹配白名单 —— 正常路径不该被误拒。
        val id = newConversation { 0L }.sandboxId
        assertFalse(sandboxFilesFor(base, id).file("x").parentFile == null)
    }

    // ── 长度上限（W100）：字符集白名单只挡穿越，不挡体积 ────────────────────

    @Test
    fun sandboxFilesForAcceptsIdOf64Chars() {
        val base = Files.createTempDirectory("sandbox-base").toFile()
        val id = "a".repeat(64)
        assertEquals(
            java.io.File(base, "sandboxes/$id"),
            sandboxFilesFor(base, id).file("x").parentFile,
        )
    }

    @Test
    fun sandboxFilesForRejectsIdOf65Chars() {
        val base = Files.createTempDirectory("sandbox-base").toFile()
        val thrown = try {
            sandboxFilesFor(base, "a".repeat(65))
            null
        } catch (e: IllegalArgumentException) {
            e
        }
        assertTrue(thrown != null, "65 字符 sandboxId 必须抛 IllegalArgumentException")
    }
}