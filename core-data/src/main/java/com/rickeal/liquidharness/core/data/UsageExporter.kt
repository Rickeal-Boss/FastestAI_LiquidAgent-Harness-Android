package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.model.UsageLedger
import java.io.File
import java.io.IOException

/**
 * W210：Token 用量导出件（W99 诊断导出链同款形态：`core-data` 生成纯文本 + `:app` 分享）。
 * 落 `harness/diagnostics/usage.txt`（覆盖写固定名；该子树在 `file_paths.xml` 白名单内）。
 */
object UsageExportFormat {

    /** 产物 schema 版本。字段增删必须 +1（导出件要能被外部按版本读）。 */
    const val SCHEMA_VERSION: Int = 1

    /** 固定名 + 覆盖写（与 diagnostics.txt 同款）。 */
    const val FILE_NAME: String = "usage.txt"

    const val MIME: String = "text/plain"

    /** 元信息块结束行。 */
    const val META_END: String = "---"
}

object UsageExporter {

    /** 纯函数：账本 → 可读文本（meta + 总计 + 按模型 + 按端点 + 最近明细）。 */
    fun render(ledger: UsageLedger): String = buildString {
        append("# LiquidHarness usage schema=").append(UsageExportFormat.SCHEMA_VERSION).append('\n')
        append("first_at=").append(ledger.firstAtMillis ?: 0L).append('\n')
        append("last_at=").append(ledger.lastAtMillis ?: 0L).append('\n')
        append("runs=").append(ledger.total.runs).append('\n')
        append("estimated_runs=").append(ledger.total.estimatedRuns).append('\n')
        append("l2_runs=").append(ledger.total.l2Runs).append('\n')
        append("prompt=").append(ledger.total.prompt).append('\n')
        append("completion=").append(ledger.total.completion).append('\n')
        append("cached_prompt=").append(ledger.total.cachedPrompt).append('\n')
        append("cache_write=").append(ledger.total.cacheWrite).append('\n')
        append(UsageExportFormat.META_END).append('\n')
        for ((modelId, t) in ledger.byModel) {
            append("model\t").append(modelId).append('\t').append(t.prompt).append('\t')
                .append(t.completion).append('\t').append(t.runs).append('\t').append(t.l2Runs).append('\n')
        }
        for ((endpointId, t) in ledger.byEndpoint) {
            append("endpoint\t").append(endpointId).append('\t').append(t.prompt).append('\t')
                .append(t.completion).append('\t').append(t.runs).append('\t').append(t.l2Runs).append('\n')
        }
        for (e in ledger.recent) {
            append("recent\t").append(e.atMillis).append('\t').append(e.modelId).append('\t')
                .append(e.endpointId).append('\t').append(e.prompt).append('\t')
                .append(e.completion).append('\t').append(e.l2).append('\t').append(e.estimated).append('\n')
        }
    }

    /** 覆盖写 `usage.txt` 到 [dir]（不存在则建目录）；返回 null = 写失败。 */
    fun write(dir: File, ledger: UsageLedger): File? {
        if (!dir.exists() && !dir.mkdirs()) return null
        val target = File(dir, UsageExportFormat.FILE_NAME)
        return try {
            target.writeText(render(ledger), Charsets.UTF_8)
            target
        } catch (e: IOException) {
            null
        }
    }
}
