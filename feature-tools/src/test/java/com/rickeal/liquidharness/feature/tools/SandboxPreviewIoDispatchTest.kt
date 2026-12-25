package com.rickeal.liquidharness.feature.tools

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * W181：沙箱预览的取文件路径（resolve = canonicalFile 磁盘解析）必须在 IO 调度器上。
 *
 * `onPreview` 跑在 viewModelScope（Main）：旧实现先同步 `resolve(...)`（两次
 * canonicalFile 磁盘查询）再进 `ioOrNull`，点预览时主线程做文件系统解析。
 * 修复 = resolve 收进 `ioOrNull { ... }`（withContext(Dispatchers.IO)）。
 * 变异（退回同步 resolve）⇒ 本判据必红。
 */
class SandboxPreviewIoDispatchTest {

    @Test
    fun previewResolveRunsInsideIoBlock() {
        val source = readSource()
        val start = source.indexOf("fun onPreview(node: SandboxTreeNode)")
        assertTrue("找不到 fun onPreview(node: SandboxTreeNode) —— 本钉子不得静默跳过", start >= 0)
        val body = source.substring(start, source.indexOf("fun dismissPreview()", start))
        assertTrue(
            "onPreview 的 resolve(...) 必须包在 ioOrNull { ... } 内（主线程 canonicalFile 磁盘 IO；" +
                "退回同步 resolve ⇒ 变异必红）",
            body.contains("val file = ioOrNull { resolve(node.path.dropLast(1), node.entry.name) }"),
        )
        val before = body.substringBefore("val file =")
        assertTrue("resolve(...) 调用不得出现在 ioOrNull 之前", !before.contains("resolve("))
    }

    private fun readSource(): String {
        val rel = "src/main/java/com/rickeal/liquidharness/feature/tools/SandboxFiles.kt"
        val candidates = listOf(File(rel), File("feature-tools/$rel"))
        val source = candidates.firstOrNull { it.isFile }?.readText()
        assertNotNull("SandboxFiles.kt 源码不可达（已试 $candidates）—— 本钉子不得静默跳过", source)
        return source!!
    }
}
