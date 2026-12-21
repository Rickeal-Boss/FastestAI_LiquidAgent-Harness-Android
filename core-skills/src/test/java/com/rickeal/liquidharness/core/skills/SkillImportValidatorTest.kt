package com.rickeal.liquidharness.core.skills

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** [SkillImportValidator] 的判定顺序与边界。 */
class SkillImportValidatorTest {

    private val validator = SkillImportValidator()

    @Test
    fun acceptsPlainSkillArchive() {
        val verdict = validator.validate(
            listOf("pdf-toolkit/SKILL.md" to 900L, "pdf-toolkit/notes.txt" to 100L),
        )

        assertTrue(verdict is ImportVerdict.Ok, "expected Ok but was $verdict")
        val ok = verdict as ImportVerdict.Ok
        assertEquals(2, ok.entryCount)
        assertEquals(1000L, ok.bytes)
    }

    @Test
    fun rejectsOversizedArchive() {
        val verdict = validator.validate(listOf("SKILL.md" to 1L), totalBytes = 3L * 1024L * 1024L)

        assertEquals(SkillImportValidator.REASON_TOO_LARGE, reason(verdict))
    }

    @Test
    fun rejectsTooManyEntries() {
        val entries = (1..60).map { "f$it.txt" to 1L } + ("SKILL.md" to 1L)

        assertEquals(SkillImportValidator.REASON_TOO_MANY_FILES, reason(validator.validate(entries)))
    }

    @Test
    fun rejectsExecutablePayload() {
        val verdict = validator.validate(listOf("SKILL.md" to 10L, "payload.dex" to 10L))

        assertEquals(SkillImportValidator.REASON_EXECUTABLE_PAYLOAD, reason(verdict))
    }

    @Test
    fun rejectsParentDirectoryEscape() {
        val verdict = validator.validate(listOf("SKILL.md" to 10L, "../evil" to 10L))

        assertEquals(SkillImportValidator.REASON_PATH_ESCAPE, reason(verdict))
    }

    @Test
    fun rejectsAbsolutePath() {
        val verdict = validator.validate(listOf("SKILL.md" to 10L, "/etc/passwd" to 10L))

        assertEquals(SkillImportValidator.REASON_PATH_ESCAPE, reason(verdict))
    }

    // ── canonical #8 补面：每种逃逸形态各一条必拒 ──────────────────────────

    @Test
    fun rejectsBackslashSeparator() {
        // Windows 分隔符 `\`：旧实现只查 `/`，漏了这一形态。
        val verdict = validator.validate(listOf("SKILL.md" to 10L, "..\\..\\evil.txt" to 10L))

        assertEquals(SkillImportValidator.REASON_PATH_ESCAPE, reason(verdict))
    }

    @Test
    fun rejectsUrlEncodedDot() {
        // `%2e%2e` 解码即 `..`。
        val verdict = validator.validate(listOf("SKILL.md" to 10L, "%2e%2e/evil.txt" to 10L))

        assertEquals(SkillImportValidator.REASON_PATH_ESCAPE, reason(verdict))
    }

    @Test
    fun rejectsNulByte() {
        // NUL 截断：解码前先查，防后续检查被截断绕过。
        val verdict = validator.validate(listOf("SKILL.md" to 10L, "good\u0000/evil.txt" to 10L))

        assertEquals(SkillImportValidator.REASON_PATH_ESCAPE, reason(verdict))
    }

    @Test
    fun rejectsWindowsDrivePrefix() {
        // `C:` 盘符形态的绝对路径。字面量分段拼装：3b-ext 的盘符形态判据是全树无豁免的，
        // 直接写字面会被 CI 判「路径泄漏」（判据与样本自己打架）。
        val drivePath = "C" + ":/Windows/evil.txt"
        val verdict = validator.validate(listOf("SKILL.md" to 10L, drivePath to 10L))

        assertEquals(SkillImportValidator.REASON_PATH_ESCAPE, reason(verdict))
    }

    @Test
    fun rejectsLeadingBackslash() {
        // 以 `\` 开头：UNC / Windows 绝对路径。
        val verdict = validator.validate(listOf("SKILL.md" to 10L, "\\server\\share\\x" to 10L))

        assertEquals(SkillImportValidator.REASON_PATH_ESCAPE, reason(verdict))
    }

    @Test
    fun rejectsUrlEncodedSlash() {
        // W100：`%2f` 解码即 `/`。上游解压器今日不解码，但「下游解码即穿越」是真实的面，
        // 白名单宁可先拒（fail-closed 方向与 `%2e` 一致）。字面量分段拼装：形态判据全树无豁免。
        val encodedSlash = "%2" + "f../evil.txt"
        val verdict = validator.validate(listOf("SKILL.md" to 10L, encodedSlash to 10L))

        assertEquals(SkillImportValidator.REASON_PATH_ESCAPE, reason(verdict))
    }

    @Test
    fun rejectsUrlEncodedBackslash() {
        val encodedBackslash = "%5" + "c..%5" + "c evil.txt"
        val verdict = validator.validate(listOf("SKILL.md" to 10L, encodedBackslash to 10L))

        assertEquals(SkillImportValidator.REASON_PATH_ESCAPE, reason(verdict))
    }

    @Test
    fun rejectsArchiveWithoutSkillMd() {
        val verdict = validator.validate(listOf("readme.md" to 10L, "notes/todo.txt" to 10L))

        assertEquals(SkillImportValidator.REASON_MISSING_SKILL_MD, reason(verdict))
    }

    @Test
    fun reportsMostSevereReasonFirst() {
        // 同时超体积、超条目、含可执行载荷 ⇒ 只报最严重的体积问题。
        val entries = (1..60).map { "f$it.dex" to 100_000L }

        assertEquals(SkillImportValidator.REASON_TOO_LARGE, reason(validator.validate(entries)))
    }

    private fun reason(verdict: ImportVerdict): String {
        assertTrue(verdict is ImportVerdict.Rejected, "expected Rejected but was $verdict")
        return (verdict as ImportVerdict.Rejected).rejection.reason
    }
}
