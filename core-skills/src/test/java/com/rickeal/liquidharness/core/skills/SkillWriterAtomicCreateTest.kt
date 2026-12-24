package com.rickeal.liquidharness.core.skills

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * W173：`SkillWriter.create` 非原子创建留空目录永久阻塞同名技能的判据。
 *
 * 旧实现先 `dir.exists()` 判重、再 `mkdirs()` + `writeText()`；进程在两者之间被杀留下
 * 无 `SKILL.md` 的空目录时，`FileSkillSource.readAll` 跳过它但 `create()` 恒报
 * `already_exists` ⇒ 同名技能既不可见也无法重建。
 *
 * 判据：预置空目录后 `create` 必须成功且 `SkillParser` 解析通过；重复 create 仍拒绝；
 * 写入失败无残片；取消仍前置重抛且不残留临时目录。
 */
class SkillWriterAtomicCreateTest {

    private fun newDir(): File = Files.createTempDirectory("w173-skills").toFile()

    private fun noRefresh(): suspend () -> Unit = {}

    @Test
    fun recoversEmptyDirAtomicallyAndLeavesNoScraps() = runBlocking {
        val root = newDir()
        val refreshed = mutableListOf<String>()
        val writer = SkillWriter(root) { refreshed += "refresh" }

        // 预置「mkdirs 已做、SKILL.md 未写」的半成品空目录。
        val staleDir = File(root, "orphan-skill")
        assertTrue(staleDir.mkdirs())
        assertFalse(File(staleDir, "SKILL.md").exists())

        val created = writer.create("orphan-skill", "Recovered skill", "# steps\n1. survive")
        assertTrue("empty dir must not block same-name skill", created is SkillWriter.Result.Ok)
        assertEquals(listOf("refresh"), refreshed)

        val skillFile = File(staleDir, "SKILL.md")
        assertTrue(skillFile.isFile)
        val parsed = SkillParser.parse(skillFile.readText())
        assertTrue(parsed is ParseResult.Ok)
        assertEquals("orphan-skill", (parsed as ParseResult.Ok).body.meta.name)
        assertTrue(parsed.body.body.contains("1. survive"))
        assertTrue("no temp dir scrap allowed", root.listFiles().none { it.name.contains(".tmp.") })

        // 重复 create 仍按 SKILL.md 真值拒绝，不覆盖。
        val dup = writer.create("orphan-skill", "second", "body two")
        assertEquals(SkillWriter.REASON_ALREADY_EXISTS, (dup as SkillWriter.Result.Rejected).reason)
        assertFalse(skillFile.readText().contains("body two"))

        // 写入失败无残片：userDir 本身是普通文件，mkdirs 必失败。
        val blocked = File(newDir(), "not-a-dir")
        blocked.writeText("blocker")
        val failed = SkillWriter(blocked, noRefresh()).create("any-skill", "d", "b")
        assertEquals(SkillWriter.REASON_WRITE_FAILED, (failed as SkillWriter.Result.Rejected).reason)
        assertTrue(blocked.parentFile.listFiles().none { it.name.contains(".tmp.") })

        // 取消必须在 refresh 挂起点前置重抛，且临时目录已清。
        val cancelRoot = newDir()
        val cancelling = SkillWriter(cancelRoot) { throw CancellationException("cancelled") }
        try {
            cancelling.create("cancel-skill", "d", "b")
            fail("CancellationException must be rethrown")
        } catch (c: CancellationException) {
            assertEquals("cancelled", c.message)
        }
        assertTrue(cancelRoot.listFiles().none { it.name.contains(".tmp.") })
    }
}
