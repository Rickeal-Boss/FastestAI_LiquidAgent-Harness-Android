package com.rickeal.liquidharness.core.skills

import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 批 F：`skill_create` 落盘器的判据。
 *
 * 核心断言是**往返**：写进去的 SKILL.md 必须能被 `SkillParser` 读回、且名字一致 ——
 * 「写成功但 skill_list 里永远不出现」是本功能最可能的静默失败形态。
 */
class SkillWriterTest {

    private fun newDir(): File = Files.createTempDirectory("w101-skills").toFile()

    private fun writer(dir: File, refreshed: MutableList<String> = mutableListOf()) =
        SkillWriter(dir) { refreshed += "refresh" }

    @Test
    fun createWritesParseableSkillAndRefreshesCatalog() = runBlocking {
        val dir = newDir()
        val refreshed = mutableListOf<String>()
        val result = writer(dir, refreshed).create("pdf-extract", "Extract text from PDFs", "# steps\n1. read")

        assertTrue(result is SkillWriter.Result.Ok)
        assertEquals(listOf("refresh"), refreshed)

        val file = File(File(dir, "pdf-extract"), "SKILL.md")
        assertTrue(file.isFile)
        val parsed = SkillParser.parse(file.readText())
        assertTrue(parsed is ParseResult.Ok)
        assertEquals("pdf-extract", (parsed as ParseResult.Ok).body.meta.name)
        assertEquals("Extract text from PDFs", parsed.body.meta.description)
        assertTrue(parsed.body.body.contains("1. read"))
    }

    /** 名称是目录名 + 加载键：大写、路径分隔符、编码穿越一律拒，且**不落任何文件**。 */
    @Test
    fun createRejectsUnsafeNamesAndWritesNothing() = runBlocking {
        val dir = newDir()
        listOf("../escape", "a/b", "a\\b", "UPPER", "%2f", "a".repeat(65), "").forEach { bad ->
            val result = writer(dir).create(bad, "d", "b")
            assertTrue(result is SkillWriter.Result.Rejected, "should reject name: " + bad)
            assertEquals(SkillWriter.REASON_INVALID_NAME, (result as SkillWriter.Result.Rejected).reason)
        }
        assertTrue(dir.listFiles().isNullOrEmpty())
    }

    @Test
    fun createRejectsInvalidDescriptionAndBody() = runBlocking {
        val dir = newDir()
        val emptyDesc = writer(dir).create("ok-name", "   ", "body")
        assertEquals(SkillWriter.REASON_INVALID_DESCRIPTION, (emptyDesc as SkillWriter.Result.Rejected).reason)

        val longDesc = writer(dir).create("ok-name", "d".repeat(201), "body")
        assertEquals(SkillWriter.REASON_INVALID_DESCRIPTION, (longDesc as SkillWriter.Result.Rejected).reason)

        val emptyBody = writer(dir).create("ok-name", "d", "  ")
        assertEquals(SkillWriter.REASON_INVALID_BODY, (emptyBody as SkillWriter.Result.Rejected).reason)
    }

    /** 不覆盖：同名目录存在 ⇒ 拒绝。覆盖是不可逆的用户数据损失（本批无确认 UI）。 */
    @Test
    fun createRefusesToOverwriteExistingSkill() = runBlocking {
        val dir = newDir()
        assertTrue(writer(dir).create("dup", "first", "body one") is SkillWriter.Result.Ok)

        val second = writer(dir).create("dup", "second", "body two")

        assertEquals(SkillWriter.REASON_ALREADY_EXISTS, (second as SkillWriter.Result.Rejected).reason)
        assertFalse(File(File(dir, "dup"), "SKILL.md").readText().contains("body two"))
    }
}
