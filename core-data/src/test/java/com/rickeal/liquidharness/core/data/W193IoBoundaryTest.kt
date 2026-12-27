package com.rickeal.liquidharness.core.data

import java.io.File
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W193：主线程 IO 边界的源码钉（`activeEndpoint` 读端点清单是阻塞文件读，W193 移 IO）。
 * 变异 = 去掉 `withContext(Dispatchers.IO)` 包裹 ⇒ 必红。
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
        val body = source.substring(start, minOf(source.length, start + 420))
        assertTrue(
            "activeEndpoint 必须在 withContext(Dispatchers.IO) 内调用 endpoints.get(id)（Caller 多在 Main）",
            body.contains("withContext(Dispatchers.IO)") && body.contains("endpoints.get(id)"),
        )
    }
}
