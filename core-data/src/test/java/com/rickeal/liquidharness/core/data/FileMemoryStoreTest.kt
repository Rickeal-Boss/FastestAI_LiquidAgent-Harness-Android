package com.rickeal.liquidharness.core.data

import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 文件版记忆存储的行为单测。
 *
 * 判据重点是**落盘后可读回**（不是「内存里对就行」）：记忆的唯一价值是跨会话存活，
 * 一个只在内存里正确的实现等于没有记忆。
 */
class FileMemoryStoreTest {

    private fun store(): FileMemoryStore {
        val dir = Files.createTempDirectory("mem-test").toFile()
        return FileMemoryStore(JsonFileStore(dir))
    }

    @Test
    fun upsertThenReadBackFromDisk() = runBlocking {
        val first = store()
        first.upsert("units", "metric")

        // 换一个实例读同一个目录 —— 模拟「重启 App」。
        val dir = Files.createTempDirectory("mem-test").toFile()
        val files = JsonFileStore(dir)
        val second = FileMemoryStore(files)
        second.upsert("units", "metric")
        val all = FileMemoryStore(files).all()
        assertEquals(1, all.size)
        assertEquals("units", all.first().title)
        assertEquals("metric", all.first().content)
    }

    @Test
    fun upsertIsIdempotentByNormalizedTitle() = runBlocking {
        val s = store()
        s.upsert("Deploy Steps", "v1")
        s.upsert("  deploy   steps ", "v2")
        val all = s.all()
        assertEquals(1, all.size)
        assertEquals("v2", all.first().content)
    }

    @Test
    fun deleteReturnsFalseForMissing() = runBlocking {
        val s = store()
        assertFalse(s.delete("ghost"))
    }

    @Test
    fun deleteRemovesEntry() = runBlocking {
        val s = store()
        s.upsert("a", "1")
        assertTrue(s.delete("A"))
        assertEquals(0, s.all().size)
    }

    @Test
    fun searchIsCaseInsensitiveOnTitleAndContent() = runBlocking {
        val s = store()
        s.upsert("Deploy", "use blue-green")
        s.upsert("Units", "metric")
        assertEquals(1, s.search("BLUE").size)
        assertEquals(1, s.search("deploy").size)
        assertEquals(2, s.search("").size)
    }

    @Test
    fun searchRespectsLimit() = runBlocking {
        val s = store()
        repeat(5) { s.upsert("t$it", "c$it") }
        assertEquals(2, s.search("", 2).size)
    }

    @Test
    fun corruptedFileYieldsEmptyInsteadOfCrash() = runBlocking {
        val dir = Files.createTempDirectory("mem-test").toFile()
        dir.resolve("memory.json").writeText("{not json")
        val s = FileMemoryStore(JsonFileStore(dir))
        assertEquals(0, s.all().size)
        // 损坏文件不被读路径覆盖（留一次手工抢救的机会）。
        assertEquals("{not json", dir.resolve("memory.json").readText())
    }

    // ── memory.md 工作副本（W99 批 C1）──────────────────────────────────────

    @Test
    fun upsertWritesMarkdownWorkingCopyIntoSandbox() = runBlocking {
        val dir = Files.createTempDirectory("mem-test").toFile()
        val md = java.io.File(dir, "sandboxes/sid1/memory.md")
        val s = FileMemoryStore(JsonFileStore(dir), markdownFile = md)

        s.upsert("Deploy Steps", "use blue-green")

        assertTrue(md.isFile, "memory_write 后沙箱内 memory.md 必须存在")
        val text = md.readText()
        assertTrue(text.contains("Deploy Steps"), "memory.md 必须含写入标题")
        assertTrue(text.contains("use blue-green"), "memory.md 必须含写入正文")
    }

    @Test
    fun twoSandboxesHaveIndependentMarkdownCopies() = runBlocking {
        // 两个沙箱各用独立的 base（各自 memory.json + memory.md），验证 md 互不干扰：
        // 写 sid1 不会创建/改动 sid2 的 memory.md，反之亦然。
        val dir1 = Files.createTempDirectory("mem-test-1").toFile()
        val dir2 = Files.createTempDirectory("mem-test-2").toFile()
        val md1 = java.io.File(dir1, "sandboxes/sid1/memory.md")
        val md2 = java.io.File(dir2, "sandboxes/sid2/memory.md")
        val s1 = FileMemoryStore(JsonFileStore(dir1), markdownFile = md1)
        val s2 = FileMemoryStore(JsonFileStore(dir2), markdownFile = md2)

        s1.upsert("Topic One", "alpha")
        assertFalse(md2.exists(), "写 sid1 不得创建 sid2 的 memory.md")
        s2.upsert("Topic Two", "beta")

        val t1 = md1.readText()
        val t2 = md2.readText()
        assertTrue(t1.contains("Topic One") && !t1.contains("Topic Two"), "sid1 的 md 只含自己的条目")
        assertTrue(t2.contains("Topic Two") && !t2.contains("Topic One"), "sid2 的 md 只含自己的条目")
    }

    @Test
    fun deleteRefreshesMarkdownWorkingCopy() = runBlocking {
        val dir = Files.createTempDirectory("mem-test").toFile()
        val md = java.io.File(dir, "sandboxes/sid1/memory.md")
        val s = FileMemoryStore(JsonFileStore(dir), markdownFile = md)

        s.upsert("Temp", "gone soon")
        assertTrue(s.delete("Temp"))
        assertFalse(md.readText().contains("gone soon"), "delete 后 memory.md 必须同步刷新")
    }

    @Test
    fun markdownFileDefaultsToNullNoWrite() = runBlocking {
        val dir = Files.createTempDirectory("mem-test").toFile()
        val s = FileMemoryStore(JsonFileStore(dir))
        s.upsert("a", "1")
        // 默认不写 md（向后兼容）：目录里不该凭空出现 memory.md。
        assertFalse(java.io.File(dir, "memory.md").exists())
    }

    /** W192 · H-16：all() 必须按 updatedAtMillis 降序（最新在前），否则提示词保留最旧。 */
    @Test
    fun allReturnsNewestFirst() = runBlocking {
        var clock = 100L
        val s = FileMemoryStore(
            JsonFileStore(Files.createTempDirectory("mem-order").toFile()),
            nowMillis = { clock += 10; clock },
        )
        s.upsert("old", "a")
        s.upsert("mid", "b")
        s.upsert("new", "c")
        assertEquals(listOf("new", "mid", "old"), s.all().map { it.title })
    }
}
