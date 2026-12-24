package com.rickeal.liquidharness.core.design.liquid.effects

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * W172：ProgressiveVeil 的布局坐标不得写组合态（draw 阶段专用 + invalidateDraw）。
 *
 * 旧实现 `coordinates = remember { mutableStateOf<LayoutCoordinates?>(null) }` 在
 * onGloballyPositioned 写快照组合态，却只在 drawWithCache 的 onDrawBehind 读取 ⇒
 * IME / 页签坞展开 / insets 导致位置变化时整组件重组，并重建 9 采样 stops、
 * 3 套 Brush 与 BlurEffect（3 处生产调用：对话页顶遮盖、设置页顶遮盖、底部遮盖）。
 * 修复 = AtomicReference + DrawModifierNode/GlobalPositionAwareModifierNode 显式 invalidateDraw。
 *
 * 必红变异：coordinates 改回 mutableStateOf ⇒ 正控红；删 invalidateDraw() ⇒ 接线红。
 *
 * 判别力边界（如实声明）：文本形态抓不到等价重排；行为面由真机判据兜底
 * （IME 起落 / 页签坞展开时遮盖带始终跟随且无闪烁）。
 */
class ProgressiveVeilNoRecomposeTest {

    private fun readSource(): String {
        val candidates = listOf(
            "src/main/java/com/rickeal/liquidharness/core/design/liquid/effects/ProgressiveVeil.kt",
            "../core-design-liquid/src/main/java/com/rickeal/liquidharness/core/design/liquid/effects/ProgressiveVeil.kt",
        )
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "ProgressiveVeil.kt 源码不可达（已试 $candidates）—— 本钉子不得静默跳过")
        return source!!
    }

    @Test
    fun coordinatesAreDrawPhaseReferenceNotComposableState() {
        val source = readSource()
        assertTrue(
            source.contains("val coordinates = remember { AtomicReference<LayoutCoordinates?>(null) }"),
            "coordinates 必须是 draw 阶段 AtomicReference（组合态会导致位置变化重组）",
        )
        assertFalse(
            source.contains("mutableStateOf<LayoutCoordinates?>"),
            "coordinates 不得走 mutableStateOf（draw 阶段专用值写组合态 = 逐帧重组）",
        )
        assertTrue(
            source.contains("val at = coordinates.get()"),
            "onDrawBehind 必须读 coordinates.get()",
        )
    }

    @Test
    fun veilCoordinatesNodeInvalidatesDraw() {
        val source = readSource()
        assertTrue(
            source.contains("private class VeilCoordinatesElement(") &&
                source.contains("private class VeilCoordinatesNode("),
            "必须走 DrawModifierNode + GlobalPositionAwareModifierNode 元素对",
        )
        assertTrue(
            source.contains("override fun onGloballyPositioned(coordinates: LayoutCoordinates)") &&
                source.contains("invalidateDraw()"),
            "位置变化必须显式 invalidateDraw（否则不重绘 ⇒ 遮盖带留在旧坐标）",
        )
        assertTrue(
            source.contains(".then(remember { VeilCoordinatesElement(coordinates) })") &&
                source.indexOf(".drawWithCache {", source.indexOf(".then(remember { VeilCoordinatesElement(coordinates) })")) > source.indexOf(".then(remember { VeilCoordinatesElement(coordinates) })"),
            "VeilCoordinatesElement 必须实际挂载到 Spacer modifier 且位于 drawWithCache 之前（防 n5 删挂载）",
        )
    }
}
