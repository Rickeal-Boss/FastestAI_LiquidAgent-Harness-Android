package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.agent.log.AgentLogStore
import java.io.File
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.time.format.DateTimeParseException

/**
 * W99 诊断日志出口（B 方案）的**格式与收集**。全部是 JVM 可测的纯逻辑。
 *
 * ## 为什么生成器要重做形态校验，而不是信任 `logs/`
 *
 * `harness/logs/` 里今天很干净，靠的是**写点自觉**而不是出口判据：
 * 通道 A（`DiagnosticLogSink`）过 `PROBE_FORMS` 白名单，通道 B
 * （`ConversationOps.persist()` 的压缩账行）**绕过白名单直写**，只过
 * `AgentLogStore.sanitizeUserFacing`。所以导出件不得假设输入干净 ——
 * 形态校验前移到本类，逐行再过一次白名单谓词（由 `:app` 注入 `DiagnosticLogSink.isProbeLine`）与一次脱敏。
 *
 * ## 保留期口径（2 天）
 *
 * 按**导出可见期**实现，不动 `AgentLogFileStore` 的轮转语义：落盘行以
 * `<ISO-8601> <LEVEL> <message>` 开头（`AgentLogFileStore.appendBlocking`），
 * 本类剥出时间戳后按 `Instant` 过滤。
 *
 * 三条 fail-closed：
 * - 解析失败 / 缺时间戳 / 缺级别 ⇒ **拒**（计入 `rejected_lines`）；
 * - 时间戳在 `now + 容差` 之后 ⇒ **拒**（时钟回拨后的未来行不可信）；
 * - 早于保留期 ⇒ 静默过期（不计入拒收，它只是不在窗口内）。
 *
 * ## 元信息 allowlist（六字段，不多不少）
 *
 * `app_version` / `wave` / `generated_at` / `total_lines` / `rejected_lines` /
 * `schema`（首行头）。**明确不含** `Build.MODEL` / `MANUFACTURER` / `BRAND` /
 * `VERSION.RELEASE`、设备序列号、端点名、provider、baseUrl、账号字段。
 */
object DiagnosticsFormat {

    /** 产物 schema 版本。字段增删必须 +1（导出件要能被外部按版本读）。 */
    const val SCHEMA_VERSION: Int = 1

    /** 固定名 + 覆盖写：不删临时件，因此不存在「接收方读空」的删除时机问题。 */
    const val FILE_NAME: String = "diagnostics.txt"

    const val MIME: String = "text/plain"

    /** 产物里的波次标记（ASCII，进元信息 allowlist）。 */
    const val WAVE: String = "W99"

    /** 单次导出的行数上限：3 × 256KB 落盘上限下够用，且预览不会无界。 */
    const val MAX_LINES: Int = 4000

    /** 元信息块结束行。 */
    const val META_END: String = "---"

    /** 导出可见期。 */
    val RETENTION: Duration = Duration.ofDays(2)

    /** 未来时间戳容差：超过即视为时钟异常，拒收。 */
    const val FUTURE_TOLERANCE_MINUTES: Long = 10

    /** 落盘行前缀里的级别取值（`AgentLogStore.Level` 的 `name`）。 */
    val LEVELS: Set<String> = setOf("INFO", "WARN", "ERROR")
}

/** 导出件元信息。字段集合 = allowlist，**不许**扩成设备信息。 */
data class DiagnosticsMeta(
    val appVersion: String,
    val wave: String,
    val generatedAt: String,
    val totalLines: Int,
    val rejectedLines: Int,
    val schemaVersion: Int,
) {

    fun render(): String = buildString {
        append("# LiquidHarness diagnostics schema=").append(schemaVersion).append('\n')
        append("app_version=").append(appVersion).append('\n')
        append("wave=").append(wave).append('\n')
        append("generated_at=").append(generatedAt).append('\n')
        append("total_lines=").append(totalLines).append('\n')
        append("rejected_lines=").append(rejectedLines).append('\n')
        append(DiagnosticsFormat.META_END).append('\n')
    }
}

/** 一次导出的内容。`lines` 只含通过形态校验的账行（**不含**时间戳前缀）。 */
data class DiagnosticsReport(
    val lines: List<String>,
    val meta: DiagnosticsMeta,
) {

    /** 产物全文 = 元信息块 + 逐行账行。 */
    val text: String = meta.render() + lines.joinToString(separator = "") { it + "\n" }
}

/** 落盘行解析结果。`message` 已去掉 `<ISO> <LEVEL> ` 前缀。 */
data class ParsedLogLine(
    val at: Instant,
    val level: String,
    val message: String,
)

object DiagnosticsExporter {

    /**
     * 收集 + 过滤 + 生成报告。**不写盘、不碰 Android API**（JVM 单测直接调）。
     *
     * @param now 注入时间源（单测冻结时钟；生产用 `Instant.now()`）。
     */
    suspend fun collect(
        store: AgentLogFileStore,
        appVersion: String,
        now: Instant = Instant.now(),
        isProbeLine: (String) -> Boolean,
    ): DiagnosticsReport {
        val raw = store.recentLines(limit = DiagnosticsFormat.MAX_LINES)
        val kept = ArrayList<String>(raw.size)
        var rejected = 0
        val tooOld = now.minus(DiagnosticsFormat.RETENTION)
        val tooNew = now.plus(Duration.ofMinutes(DiagnosticsFormat.FUTURE_TOLERANCE_MINUTES))
        for (line in raw) {
            val parsed = parseLogLine(line)
            if (parsed == null) {
                rejected++
                continue
            }
            if (parsed.at.isAfter(tooNew)) {
                // 未来行：时钟回拨兜底「不做」的代价在这里体现 —— 只能 fail-closed 拒。
                rejected++
                continue
            }
            if (parsed.at.isBefore(tooOld)) continue
            // 二次脱敏（落盘时已脱一次；导出件是外发面，宁可多跑一遍）。
            val safe = AgentLogStore.sanitizeUserFacing(parsed.message)
            // 形态校验前移：通道 B 的直写行若不在白名单里，在这里被拦下。
            // 白名单实现由 `:app` 注入（`DiagnosticLogSink.isProbeLine` 是那个模块的 internal，
            // 且 `PROBE_FORMS` 不下沉共享模块 —— W97 批A 漏登记、W98 批E 19→17 都真判过红）。
            if (!isProbeLine(safe)) {
                rejected++
                continue
            }
            kept.add(safe)
        }
        val meta = DiagnosticsMeta(
            appVersion = appVersion,
            wave = DiagnosticsFormat.WAVE,
            generatedAt = now.toString(),
            totalLines = kept.size,
            rejectedLines = rejected,
            schemaVersion = DiagnosticsFormat.SCHEMA_VERSION,
        )
        return DiagnosticsReport(kept, meta)
    }

    /**
     * 覆盖写固定名产物。返回 `null` = 写失败（目录建不出来 / IO 错）。
     *
     * **不删临时件**：分享是 `startActivity(chooser)` 的异步一跳，此刻删除会让接收方
     * 读到空 `content://`。产物常驻一份最新内容，这是如实登记的已知残留面，
     * 不写成「用后即焚」。
     */
    fun write(dir: File, report: DiagnosticsReport): File? {
        if (!dir.exists() && !dir.mkdirs()) return null
        val target = File(dir, DiagnosticsFormat.FILE_NAME)
        return try {
            target.writeText(report.text, Charsets.UTF_8)
            target
        } catch (e: IOException) {
            null
        }
    }

    /** 解析 `<ISO> <LEVEL> <message>`。任何一段缺失 ⇒ null（fail-closed）。 */
    /** 公开仅为跨模块判据（`:app` 的出口用例直接钉形态）；纯函数、零 IO。 */
    fun parseLogLine(line: String): ParsedLogLine? {
        val firstSpace = line.indexOf(' ')
        if (firstSpace <= 0) return null
        val at = try {
            Instant.parse(line.substring(0, firstSpace))
        } catch (e: DateTimeParseException) {
            return null
        }
        val rest = line.substring(firstSpace + 1)
        val secondSpace = rest.indexOf(' ')
        if (secondSpace <= 0) return null
        val level = rest.substring(0, secondSpace)
        if (level !in DiagnosticsFormat.LEVELS) return null
        return ParsedLogLine(at, level, rest.substring(secondSpace + 1))
    }
}
