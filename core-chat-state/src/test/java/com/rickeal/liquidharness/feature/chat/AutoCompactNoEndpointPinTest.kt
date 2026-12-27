package com.rickeal.liquidharness.feature.chat

import java.io.File
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W193 · P3-2 p5：自动压缩在窗口内端点被删/切走时必须落 `auto_compact=noop reason=no_endpoint` 可见账
 * （W192 · M-3 的接线钉子）。
 *
 * 源码钉理由同 `McpSyncIoDispatchTest`：`ConversationOps` 需要 `AppContainer`，JVM 测不了。
 * 删掉该分支的 `val line = "auto_compact=noop reason=no_endpoint"` + 写账调用即红。
 */
class AutoCompactNoEndpointPinTest {

    @Test
    fun autoCompactNoEndpointBranchWritesReasonLine() {
        val rel = "src/main/java/com/rickeal/liquidharness/feature/chat/ConversationOps.kt"
        val source = listOf(File(rel), File("core-chat-state/$rel"))
            .firstOrNull { it.isFile }?.readText()
        assertNotNull("ConversationOps.kt 不可达（已试 $rel / core-chat-state/$rel）—— 本钉子不得静默跳过", source)
        val start = source!!.indexOf("fun autoCompactOnSettled()")
        assertTrue("找不到 autoCompactOnSettled", start >= 0)
        val body = source.substring(start)
        val branch = body.indexOf("if (endpoint == null) {")
        assertTrue("autoCompactOnSettled 必须显式处理端点为空（无端点不得静默早退）", branch >= 0)
        val seg = body.substring(branch, minOf(body.length, branch + 420))
        assertTrue(
            "端点为空分支必须落固定形态账行 `auto_compact=noop reason=no_endpoint`（实际：${seg.take(160)}）",
            seg.contains("val line = \"auto_compact=noop reason=no_endpoint\"") && seg.contains("AgentLogStore.warn(line)"),
        )
    }
}
