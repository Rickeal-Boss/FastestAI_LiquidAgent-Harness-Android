package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.model.UsageLedger
import com.rickeal.liquidharness.core.model.UsageRecord
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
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

    /** W211：modelId / endpointId 含换行与制表符时不得注入伪造行（字段净化）；W212 加 CR。 */
    @Test
    fun renderSanitizesInjectedFields() {
        val ledger = UsageLedger()
            .plus(
                UsageRecord(
                    "m\r\nruns=999\tx", 10, 5, null, null, false,
                    l2 = false, endpointId = "ep\r\nruns=999\tx",
                ),
                1000L,
            )

        val text = UsageExporter.render(ledger)
        val lines = text.lines()
        assertTrue(!text.contains("\nruns=999"), "字段内换行不得产生伪造行")
        assertTrue(!text.contains("\r"), "字段内 CR 也必须被净化")
        assertEquals(1, lines.count { it.startsWith("model\t") }, "model 行数必须稳定为 1")
        assertEquals(1, lines.count { it.startsWith("endpoint\t") }, "endpoint 行数必须稳定为 1")
        assertEquals(1, lines.count { it.startsWith("recent\t") }, "recent 行数必须稳定为 1")
        // W212：制表符分支也必须有必红 —— 字段内 \t 未净化会让列数从 6 变 7。
        assertEquals(
            6,
            lines.first { it.startsWith("model\t") }.split("\t").size,
            "model 字段内制表符必须被净化（列数恒 6）",
        )
        assertEquals(
            6,
            lines.first { it.startsWith("endpoint\t") }.split("\t").size,
            "endpoint 字段内制表符必须被净化（列数恒 6）",
        )
    }

    /** W212：write 的 catch 面必须仍是 Exception（收窄为 IOException 即红）。 */
    @Test
    fun writeCatchFaceDoesNotSwallowError() {
        val source = listOf(
            "src/main/java/com/rickeal/liquidharness/core/data/UsageExporter.kt",
            "core-data/src/main/java/com/rickeal/liquidharness/core/data/UsageExporter.kt",
        ).map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "UsageExporter.kt 源码不可达 —— 本钉子不得静默跳过")
        val code = source!!.lines().filterNot { it.trimStart().startsWith("//") }.joinToString("\n")
        assertTrue(code.contains("catch (t: Exception)"), "write 的 catch 面必须仍是 catch (t: Exception)")
        assertTrue(!code.contains("catch (t: IOException)"), "write 的 catch 面不得收窄为 IOException")
    }

    /** W211：目标目录是已存在的普通文件时 write 返回 null（不抛异常）。 */
    @Test
    fun writeReturnsNullWhenTargetDirIsRegularFile() {
        val dir = Files.createTempDirectory("usage-export-blocked").toFile()
        val blocker = File(dir, "not-a-dir")
        blocker.writeText("x")

        val result = UsageExporter.write(blocker, ledger())

        assertNull(result, "目标目录是普通文件时必须返回 null")
    }
}
