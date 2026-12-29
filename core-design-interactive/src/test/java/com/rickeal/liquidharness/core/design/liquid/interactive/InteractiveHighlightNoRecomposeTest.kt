package com.rickeal.liquidharness.core.design.liquid.interactive

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * W171：InteractiveHighlight 触摸落点不得走组合态（draw 阶段专用 + invalidateDraw）。
 *
 * 旧实现 `private var touchOffset by mutableStateOf(Offset.Zero)` 在每次 pointer move 写
 * snapshot 状态；而它只在 `drawWithContent` 的 draw 阶段读取 ⇒ 所有挂载本高光的玻璃按钮 /
 * 图标钮 / Chip / FAB / 设置行在拖拽期间逐帧重组（连带 liquidGlass effects 链重算）。
 * 修复 = 普通字段 + DrawModifierNode 显式 invalidateDraw（W163 抽屉同款纪律）。
 *
 * 必红变异：把 `touchOffset` 改回 `by mutableStateOf` ⇒ 正控红；删 `drawNode?.invalidateDraw()`
 * ⇒ 接线断言红。
 *
 * 判别力边界（如实声明）：文本形态抓不到等价重排；行为面由真机判据兜底
 * （拖拽玻璃按钮/设置行时高光跟手且无逐帧重组抖动）。
 */
class InteractiveHighlightNoRecomposeTest {

    private fun readSource(): String {
        val candidates = listOf(
            "src/main/java/com/rickeal/liquidharness/core/design/liquid/interactive/InteractiveHighlight.kt",
            "../core-design-liquid/src/main/java/com/rickeal/liquidharness/core/design/liquid/interactive/InteractiveHighlight.kt",
        )
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "InteractiveHighlight.kt 源码不可达（已试 $candidates）—— 本钉子不得静默跳过")
        return source!!
    }

    @Test
    fun touchOffsetIsDrawPhaseFieldNotComposableState() {
        val source = readSource()
        assertTrue(
            source.contains("private var touchOffset = Offset.Zero"),
            "touchOffset 必须是 draw 阶段普通字段（组合态会导致每次 pointer move 重组）",
        )
        assertFalse(
            source.contains("touchOffset by mutableStateOf"),
            "touchOffset 不得走 mutableStateOf（draw 阶段专用值写组合态 = 逐帧重组）",
        )
        assertTrue(
            source.contains("drawNode?.invalidateDraw()"),
            "updateTouchOffset 必须显式 invalidateDraw（否则落点变化不重绘）",
        )
    }

    @Test
    fun highlightDrawNodeIsWired() {
        val source = readSource()
        assertTrue(
            source.contains("internal class HighlightDrawElement(") &&
                source.contains("internal class HighlightDrawNode("),
            "必须走 DrawModifierNode 元素对（draw 阶段承载高光，不触发重组）",
        )
        assertTrue(
            source.contains("override fun onAttach()") &&
                source.contains("override fun onDetach()"),
            "HighlightDrawNode 必须登记/摘除 drawNode 引用（防持有已分离节点）",
        )
        assertTrue(
            source.contains("override fun ContentDrawScope.draw() { highlight.drawPressOverlay(this) }"),
            "绘制必须委托 drawPressOverlay（与旧 drawWithContent 视觉语义一致）",
        )
        assertTrue(
            source.contains("val modifier: Modifier = HighlightDrawElement(this)"),
            "modifier 必须实际挂载 HighlightDrawElement（防裸 Modifier 使 drawNode 从未创建）",
        )
        assertTrue(
            source.contains("override fun onAttach() { highlight.attachDrawNode(this) }") &&
                source.contains("override fun onDetach() { highlight.detachDrawNode(this) }"),
            "onAttach/onDetach 必须非空调用 attach/detachDrawNode（防 n7 空 onAttach）",
        )
        assertTrue(
            source.contains("haloBrush ?:") && source.contains("alpha = 0.15f * progress"),
            "按压高光必须复用缓存 Brush 并以 drawCircle alpha 套印（防回退每帧新建 Brush）",
        )
    }
}
