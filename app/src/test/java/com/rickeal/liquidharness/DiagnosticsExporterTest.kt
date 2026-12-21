package com.rickeal.liquidharness

import com.rickeal.liquidharness.core.data.AgentLogFileStore
import com.rickeal.liquidharness.core.data.DiagnosticsExporter
import com.rickeal.liquidharness.core.data.DiagnosticsFormat
import com.rickeal.liquidharness.core.data.DiagnosticsMeta
import com.rickeal.liquidharness.core.data.DiagnosticsReport
import java.io.File
import java.nio.file.Files
import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

/**
 * W99 诊断导出（B 方案）的出口判据。**JVM 纯逻辑**，不碰 Android API。
 *
 * ## 钉的四件事（各配一条变异方向）
 *
 * 1. **形态校验前移**：通道 B（`ConversationOps.persist()`）绕过 `PROBE_FORMS` 直写，
 *    所以导出件不得假设输入干净 —— 非白名单行在生成器里被拒。
 *    变异：删掉 `isProbeLine` 调用 ⇒ `rejectsFreeTextLines` 必红。
 * 2. **保留期 2 天**：早于窗口的行不出现在产物里；解析失败 / 未来超容差才计入
 *    `rejected_lines`（过期不是「拒收」，只是不在窗口内）。
 * 3. **元信息 allowlist 六字段**：不含设备型号 / `Build.*` / 端点标识。
 *    变异：把 `Build.MODEL` 拼进 `render()` ⇒ `metaHasExactlyAllowlistedFields` 必红。
 * 4. **固定名覆盖写**：连写两次只有一份文件、内容是最新一次（不追加、不多文件）。
 *
 * 授权面（ClipData + GRANT_READ）由 [diagnosticsShareSpec] 的纯断言钉住：
 * 把 `DiagnosticsShareAuth` 任一位改 false ⇒ 必红。
 */
class DiagnosticsExporterTest {

    private val now: Instant = Instant.parse("2026-12-06T23:30:00Z")

    private fun storeWith(lines: List<String>): AgentLogFileStore {
        val dir = Files.createTempDirectory("w99-diag").toFile()
        File(dir, "agent-0.log").writeText(lines.joinToString(separator = "") { it + "\n" })
        return AgentLogFileStore(dir)
    }

    @Test
    fun parseRequiresTimestampLevelAndMessage() {
        val ok = DiagnosticsExporter.parseLogLine(now.toString() + " INFO prefix fp=ab changed=none prompt=1")
        assertNotNull(ok)
        assertEquals("INFO", ok.level)
        assertTrue(ok.message.startsWith("prefix fp=ab"))
        assertNull(DiagnosticsExporter.parseLogLine("no timestamp here"))
        assertNull(DiagnosticsExporter.parseLogLine(now.toString() + " TRACE something"))
        assertNull(DiagnosticsExporter.parseLogLine(now.toString() + " INFO"))
    }

    @Test
    fun keepsOnlyFreshProbeLinesAndCountsRejects() = runBlocking {
        val fresh = now.minusSeconds(60).toString() + " INFO prefix fp=ab changed=none prompt=1 cached=n/a-usage"
        val expired = now.minus(Duration.ofDays(3)).toString() + " INFO auto_compact=noop reason=below_trigger"
        val future = now.plus(Duration.ofHours(1)).toString() + " INFO auto_compact=noop reason=below_trigger"
        val freeText = now.minusSeconds(30).toString() + " WARN tool threw: user typed something secret"
        val garbage = "definitely not a log line"
        val report = DiagnosticsExporter.collect(storeWith(listOf(fresh, expired, future, freeText, garbage)), "1.2.3", now, ::isProbeLine)
        assertEquals(1, report.lines.size, "only the fresh probe line survives")
        assertTrue(report.lines[0].startsWith("prefix fp=ab"))
        // 过期行不算拒收（它只是不在窗口内）；未来 / 自由文本 / 缺戳 三条计入拒收。
        assertEquals(3, report.meta.rejectedLines)
        assertEquals(1, report.meta.totalLines)
        assertFalse(report.text.contains("user typed something secret"), "free text must never reach the artifact")
    }

    @Test
    fun rejectsFreeTextLines() = runBlocking {
        val line = now.minusSeconds(5).toString() + " WARN unknown tool requested: some_tool"
        val report = DiagnosticsExporter.collect(storeWith(listOf(line)), "1.0", now, ::isProbeLine)
        assertTrue(report.lines.isEmpty())
        assertEquals(1, report.meta.rejectedLines)
    }

    @Test
    fun metaHasExactlyAllowlistedFields() = runBlocking {
        val report = DiagnosticsExporter.collect(storeWith(emptyList()), "9.9.9", now, ::isProbeLine)
        val meta = report.meta
        assertEquals("9.9.9", meta.appVersion)
        assertEquals("W99", meta.wave)
        assertEquals(DiagnosticsFormat.SCHEMA_VERSION, meta.schemaVersion)
        assertEquals(0, meta.totalLines)
        assertEquals(0, meta.rejectedLines)
        assertEquals(7, meta.render().trimEnd().lines().size, "header + five key=value + separator")
        val lower = report.text.lowercase()
        assertFalse(lower.contains("model="), "device model must not be exported")
        assertFalse(lower.contains("manufacturer"))
        assertFalse(lower.contains("brand="))
        assertFalse(lower.contains("android_version"))
    }

    @Test
    fun writeKeepsSingleFixedNameAndOverwrites() {
        val dir = Files.createTempDirectory("w99-diag-out").toFile()
        val first = DiagnosticsExporter.write(dir, reportWith("first"))
        val second = DiagnosticsExporter.write(dir, reportWith("second"))
        assertNotNull(first)
        assertNotNull(second)
        assertEquals(DiagnosticsFormat.FILE_NAME, second.name)
        assertEquals(1, dir.listFiles()!!.count { it.name == DiagnosticsFormat.FILE_NAME })
        val text = File(dir, DiagnosticsFormat.FILE_NAME).readText()
        assertTrue(text.contains("second"))
        assertFalse(text.contains("first"))
    }

    @Test
    fun shareSpecCarriesClipDataAndGrantRead() {
        val spec = diagnosticsShareSpec()
        assertEquals(DiagnosticsFormat.MIME, spec.mime)
        assertTrue(spec.clipData, "ClipData is the Android 10+ grant carrier")
        assertTrue(spec.grantRead)
    }

    /** 生产同源谓词（不是测试自造的恒真式）：白名单来自 `DiagnosticLogSink` 本身。 */
    private fun isProbeLine(message: String): Boolean = DiagnosticLogSink.isProbeLine(message)

    private fun reportWith(marker: String): DiagnosticsReport = DiagnosticsReport(
        lines = listOf(marker),
        meta = DiagnosticsMeta(
            appVersion = "1.0",
            wave = DiagnosticsFormat.WAVE,
            generatedAt = now.toString(),
            totalLines = 1,
            rejectedLines = 0,
            schemaVersion = DiagnosticsFormat.SCHEMA_VERSION,
        ),
    )
}
