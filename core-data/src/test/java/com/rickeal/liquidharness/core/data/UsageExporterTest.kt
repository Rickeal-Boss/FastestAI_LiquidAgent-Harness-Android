package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.model.UsageLedger
import com.rickeal.liquidharness.core.model.UsageRecord
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** W210：用量导出件（W99 诊断导出链同款）—— render 含各段、write 落目标目录固定名。 */
class UsageExporterTest {

    private fun ledger() = UsageLedger()
        .plus(UsageRecord("m1", 100, 20, 80, 5, false, l2 = false, endpointId = "ep-1"), 1000L)
        .plus(UsageRecord("m2", 10, 2, null, null, true, l2 = true, endpointId = "ep-1"), 2000L)

    @Test
    fun renderIncludesAllSections() {
        val text = UsageExporter.render(ledger())
        assertTrue(text.startsWith("# LiquidHarness usage schema=1"))
        // W210 审查 P3-1：行锚形态（裸 "runs=1" 会被 "l2_runs=1" 子串命中，弱断言）
        assertTrue(text.contains("\nruns=1\n"))
        assertTrue(text.contains("\nl2_runs=1\n"))
        assertTrue(text.contains("model\tm1\t"))
        assertTrue(text.contains("endpoint\tep-1\t"))
        assertTrue(text.contains("recent\t1000\tm1"))
        assertTrue(text.contains("---"))
    }

    @Test
    fun writeCreatesFileInTargetDir() {
        val dir = Files.createTempDirectory("usage-export").toFile()
        val target = UsageExporter.write(dir, ledger())
        assertTrue(target != null && target.isFile)
        assertEquals("usage.txt", target!!.name)
        assertTrue(target.readText().contains("schema=1"))
    }
}
