package com.rickeal.liquidharness.core.design.liquid

import androidx.compose.ui.unit.IntSize
import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * W190：玻璃高光 / 阴影三节点（Highlight / Shadow / InnerShadow）的离屏层重录守卫
 * [needsGlassLayerRecord] 真值表 + 源码钉。
 *
 * 旧实现每帧 `ContentDrawScope.draw()` 无条件 `configurePaint` + `GraphicsLayer.record(...)`
 * （离屏重录）—— 纯 content 重绘 / 打字热路径上等于每帧重建三张离屏纹理。
 * 修复 = 录制输入指纹（尺寸 + 样式 + 方向 + shape）未变即跳过 `record`，但
 * `alpha` / `blendMode` / `drawLayer(...)`（inner 的 clip + drawLayer）仍每帧执行。
 */
class NeedsGlassLayerRecordTest {

    @Test
    fun predicateTruthTable() {
        // 首录：recordedKey == null 必录（否则高光 / 阴影永远空白）。
        assertTrue(needsGlassLayerRecord(listOf(IntSize(100, 40), "style"), null))
        // 键相同 ⇒ 跳过重录（纯 content 重绘 / 打字热路径核心负控）。
        assertFalse(
            needsGlassLayerRecord(
                listOf(IntSize(100, 40), "style"),
                listOf(IntSize(100, 40), "style"),
            ),
        )
        // 尺寸变（气泡长高）⇒ 必录。
        assertTrue(
            needsGlassLayerRecord(
                listOf(IntSize(100, 56), "style"),
                listOf(IntSize(100, 40), "style"),
            ),
        )
        // 样式变（按压反馈 alpha / 阴影半径变）⇒ 必录。
        assertTrue(
            needsGlassLayerRecord(
                listOf(IntSize(100, 40), "style2"),
                listOf(IntSize(100, 40), "style"),
            ),
        )
    }

    @Test
    fun threeNodesGuardRecordByKey() {
        for (path in NODES) {
            val source = readSource(path)
            val keyIdx = source.indexOf("val recordKey = listOf(")
            assertTrue(keyIdx >= 0, "$path 必须按录制输入计算 recordKey")
            val guardIdx = source.indexOf("if (needsGlassLayerRecord(recordKey, recordedKey)) {", keyIdx)
            assertTrue(guardIdx > keyIdx, "$path 必须以 needsGlassLayerRecord 守卫录制")
            val guardBlock = braceBlock(source, guardIdx)
            val recordIdx = guardBlock.indexOf(".record")
            assertTrue(recordIdx >= 0, "$path 的 record 必须在守卫块内（删守卫 = 每帧离屏重录回归）")
            assertTrue(
                guardBlock.indexOf("recordedKey = recordKey") in 0 until recordIdx,
                "$path 必须先记 recordedKey 再 record(",
            )
            val detachIdx = source.indexOf("override fun onDetach()")
            assertTrue(detachIdx >= 0, "$path 必须有 onDetach")
            val detachBlock = braceBlock(source, detachIdx)
            assertTrue(detachBlock.contains("recordedKey = null"), "$path 的 onDetach 必须清 recordedKey（重挂必须重录）")
        }
    }

    private fun readSource(rel: String): String {
        val candidates = listOf(File(rel), File("core-design-liquid/$rel"))
        val source = candidates.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "源码不可达（已试 $candidates）—— 本钉子不得静默跳过")
        return source!!
    }

    private fun braceBlock(source: String, from: Int): String {
        val open = source.indexOf('{', from)
        assertTrue(from >= 0 && open >= 0, "「${source.substring(from, minOf(from + 60, source.length))}」后找不到块起点")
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
        throw AssertionError("块未闭合")
    }

    private companion object {
        val NODES = listOf(
            "src/main/java/com/rickeal/liquidharness/core/design/liquid/highlight/HighlightModifier.kt",
            "src/main/java/com/rickeal/liquidharness/core/design/liquid/shadow/ShadowModifier.kt",
            "src/main/java/com/rickeal/liquidharness/core/design/liquid/shadow/InnerShadowModifier.kt",
        )
    }
}
