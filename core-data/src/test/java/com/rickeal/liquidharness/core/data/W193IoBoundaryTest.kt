package com.rickeal.liquidharness.core.data

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W194：`activeEndpoint` 调用层显式 IO 边界的源码钉（W193 起；W194 收紧射程 + 归因订正）。
 *
 * 归因（W193 外审 P2-1）：`endpoints.get` → `JsonFileStore.read` 本已自带 `withContext(IO)`；
 * 这里是**调用层统一显式 IO 边界**，不是修复主线程阻塞。
 * W194 改为按花括号取 `withContext(Dispatchers.IO) { ... }` 块体（不再用固定 420 字符窗口）：
 * 断言 `endpoints.get(id)` 真在 IO 块内，且 IO 边界之前不出现端点读取（半包形态必红）。
 */
class W193IoBoundaryTest {

    @Test
    fun activeEndpointReadsEndpointStoreOnIoDispatcher() {
        val rel = "core-data/src/main/java/com/rickeal/liquidharness/core/data/AppContainer.kt"
        val source = listOf(File(rel), File("../$rel"))
            .firstOrNull { it.isFile }?.readText()
            ?: throw AssertionError("AppContainer.kt 不可达：$rel")
        val start = source.indexOf("suspend fun activeEndpoint(")
        assertTrue("找不到 activeEndpoint（索引 $start）", start >= 0)
        val ioStart = source.indexOf("withContext(Dispatchers.IO)", start)
        assertTrue("activeEndpoint 必须显式调用 withContext(Dispatchers.IO)（索引 $ioStart）", ioStart > start)
        val ioBlock = braceBlock(source, "withContext(Dispatchers.IO)", start)
        assertTrue("找不到 withContext(Dispatchers.IO) 块体", ioBlock.isNotEmpty())
        assertTrue(
            "endpoints.get(id) 必须在 withContext(Dispatchers.IO) 块体内（块外会落调用方 Main）：$ioBlock",
            ioBlock.contains("endpoints.get(id)"),
        )
        val head = source.substring(start, ioStart)
        assertTrue(
            "IO 边界之前不得调用 endpoints.get(（半包/外置形态）：${head.replace('\n', ' ').take(160)}",
            !head.contains("endpoints.get("),
        )
    }

    /** 取 `header` 之后第一个 `{ ... }` 的块体（含花括号），按花括号深度配对；找不到返回空串。 */
    private fun braceBlock(source: String, header: String, fromIndex: Int): String {
        val start = source.indexOf(header, fromIndex)
        if (start < 0) return ""
        val open = source.indexOf('{', start)
        if (open < 0) return ""
        var depth = 0
        for (i in open until source.length) {
            when (source[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return source.substring(open, i + 1)
                }
            }
        }
        return ""
    }
}
