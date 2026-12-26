package com.rickeal.liquidharness.core.design.liquid

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.liquid.internal.ShapeProvider
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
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

    @Test
    fun innerShapeValueStableAcrossProviders() {
        val p1 = ShapeProvider { RoundedCornerShape(16.dp) }
        val p2 = ShapeProvider { RoundedCornerShape(16.dp) }
        assertTrue(p1.shape !== p2.shape, "前提自证：两个 ShapeProvider 的包装 shape 引用必不同（旧键因此跨重组失效）")
        assertEquals(p1.innerShape, p2.innerShape, "同参 RoundedCornerShape 的 innerShape 必须值相等")
        val base = listOf(IntSize(100, 40), "style", LayoutDirection.Ltr, 2f)
        val k1 = base + p1.innerShape
        val k2 = base + p2.innerShape
        assertFalse(needsGlassLayerRecord(k2, k1), "innerShape 值相等 ⇒ 跨 ShapeProvider 重组跳过重录（守卫真命中）")
        val changed = listOf(IntSize(100, 40), "style", LayoutDirection.Ltr, RoundedCornerShape(20.dp), 2f)
        assertTrue(needsGlassLayerRecord(changed, k1), "圆角半径变 ⇒ innerShape 变 ⇒ 必录（正控）")
        assertTrue(needsGlassLayerRecord(base + p1.innerShape + 3f, k1), "density 变 ⇒ 必录")
    }

    @Test
    fun w191RecordKeyInputsLazyOutlineAndRadiusReset() {
        for (path in NODES) {
            val source = readSource(path)
            val keyIdx = source.indexOf("val recordKey = listOf(")
            assertTrue(keyIdx >= 0, "$path 必须声明 recordKey")
            val keyEnd = source.indexOf(')', keyIdx)
            assertTrue(keyEnd > keyIdx, "$path 的 recordKey 列表必须闭合（防空段假绿）")
            val keySeg = source.substring(keyIdx, keyEnd + 1).replace(" ", "")
            assertTrue(keySeg.contains("shapeProvider.innerShape"), "$path 键必须用值相等的 innerShape：$keySeg")
            assertFalse(keySeg.contains("shapeProvider.shape"), "$path 键不得再用引用不等的 shapeProvider.shape：$keySeg")
            assertTrue(keySeg.contains("=listOf(size,"), "$path 键首参必须为浮点尺寸 size（覆盖亚像素 outline）：$keySeg")
            val styleToken = if (path.contains("Highlight")) "highlight," else "shadow,"
            assertTrue(keySeg.contains(styleToken), "$path 键必须含样式 $styleToken：$keySeg")
            assertTrue(keySeg.contains("layoutDirection,") && keySeg.contains("density.density"), "$path 键必须含方向与 density：$keySeg")
            val guardIdx = source.indexOf("if (needsGlassLayerRecord(recordKey, recordedKey)) {", keyIdx)
            assertTrue(guardIdx > keyIdx, "$path 守卫必须在 recordKey 之后")
            val guardBlock = braceBlock(source, guardIdx)
            assertTrue(guardBlock.contains("Layer.record"), "$path 守卫块正控：找到离屏录制 record 调用")
            if (!path.contains("InnerShadow")) {
                val drawStart = source.indexOf("override fun ContentDrawScope.draw()")
                assertTrue(drawStart >= 0 && drawStart < guardIdx, "$path draw 起点必须在守卫前")
                assertFalse(source.substring(drawStart, guardIdx).contains("createOutline("), "$path outline 必须在守卫内懒算（纯跳过重录帧不白算）")
                assertTrue(guardBlock.contains("createOutline("), "$path 守卫块内必须计算 outline")
            }
            if (path.contains("InnerShadow")) {
                val detachIdx = source.indexOf("override fun onDetach()")
                val detachBlock = braceBlock(source, detachIdx)
                assertTrue(detachBlock.contains("releaseGraphicsLayer"), "正控：InnerShadow onDetach 抽块含释放图层")
                assertTrue(detachBlock.contains("prevRadius = Float.NaN"), "InnerShadow onDetach 必须复位 prevRadius（重挂同半径不丢 BlurEffect）")
            }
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
