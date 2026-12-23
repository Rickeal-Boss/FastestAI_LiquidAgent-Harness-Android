package com.rickeal.liquidharness.core.design

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** W166：思考三点指示器单 Canvas 绘制钉（3 个 graphicsLayer 节点逐帧失效 → 1 个 draw 节点）。 */
class GlassThinkingIndicatorTest {

    private fun readSource(): String {
        val candidates = listOf(
            "src/main/java/com/rickeal/liquidharness/core/design/GlassIndicators.kt",
            "../core-design/src/main/java/com/rickeal/liquidharness/core/design/GlassIndicators.kt",
        )
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "GlassIndicators.kt 源码不可达——本钉子不得静默跳过")
        return source!!
    }

    @Test
    fun thinkingIndicatorDrawsThreeDotsInSingleCanvasReadingStateAtDrawTime() {
        val source = readSource()
        val start = source.indexOf("fun GlassThinkingIndicator(")
        assertTrue(start > 0, "GlassThinkingIndicator 必须存在")
        val end = source.indexOf("fun GlassEmptyState(", start)
        val body = source.substring(start, if (end > start) end else source.length)
        assertTrue(body.contains("Canvas("), "三点必须在单个 Canvas 内绘制（回退 3 个图层节点 = 每帧 3 次失效必红）")
        for (dot in listOf("dot0", "dot1", "dot2")) {
            assertTrue(body.contains("$dot.value"), "画布必须在 draw 期读 $dot 的 State.value（组合期读 = 每帧重组）")
        }
        assertFalse(body.contains("graphicsLayer"), "不得回退逐点 graphicsLayer 缩放（每帧 3 个 RenderNode 失效）")
        assertFalse(body.contains("CircleShape"), "不得回退逐点 background(CircleShape) 节点")
    }
}
