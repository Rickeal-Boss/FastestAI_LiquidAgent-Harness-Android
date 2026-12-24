package com.rickeal.liquidharness.core.design.liquid.interactive

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import kotlin.math.abs
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/*
   Copyright 2025 Kyant

   Licensed under the Apache License, Version 2.0 (the "License");
   you may not use this file except in compliance with the License.
   You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.
 */

/** 按压进度弹簧（W128：0.5/300 → 0.65/480，收敛加快、仍欠阻尼）。 */
private val PressSpring = spring<Float>(
    dampingRatio = 0.65f,
    stiffness = 480f,
    visibilityThreshold = 0.001f,
)

/** 跟手偏移的归位弹簧（W128：0.5/300 → 0.72/540，缩短松手后拉伸态滞留尾巴）。 */
private val OffsetSettleSpring = spring<Float>(
    dampingRatio = 0.72f,
    stiffness = 540f,
    visibilityThreshold = 0.001f,
)

/** 纵向意图阈值：tan(30°) = 0.577（对齐 foundation 分轴：|dy| > |dx| * tan30°）。 */
private const val VERTICAL_INTENT_TAN30 = 0.577f

/**
 * 交互高光：`pressProgress`（按下 0→1，玻璃按实）与 `offset`（拖拽偏移，tanh 阻尼位移 +
 * 各向异性拉伸）供 layerBlock 读。`.clickable(...)` 在前、`.then(gestureModifier)` 在后。
 *
 * 纵向意图两条路径：`continuousOnVertical = false`（滑块/开关/页签，break 让位滚动）；
 * `true`（纯视觉控件：按钮/Chip/FAB/图标钮/设置行，不消费不 break，父级滚动照常）。
 * `reduceMotion` 去掉按压/归位弹簧。
 *
 * W171：触摸落点 [touchOffset] 只在 draw 阶段读取，改为普通字段 + [HighlightDrawNode.invalidateDraw]
 * （W163 抽屉同款纪律）—— 旧版 `mutableStateOf` 在每次 pointer move 写组合态，导致所有挂载
 * InteractiveHighlight 的玻璃按钮/图标钮/设置行逐帧重组；现仅重绘，零重组。
 */
@Stable
class InteractiveHighlight(
    private val animationScope: CoroutineScope,
    private val position: ((size: Size, offset: Offset) -> Offset)? = null,
    private val continuousOnVertical: Boolean = false,
    private val reduceMotion: Boolean = false,
) {

    private val pressAnimatable = Animatable(0f)
    private val offsetXAnimatable = Animatable(0f)
    private val offsetYAnimatable = Animatable(0f)

    /** 累计的原始拖拽偏移（不受动画影响，抬手后归零）。 */
    private var rawOffsetX = 0f
    private var rawOffsetY = 0f

    /** 触摸落点：draw 阶段专用，变化时由 [HighlightDrawNode] 显式 invalidateDraw，不进快照。 */
    private var touchOffset = Offset.Zero
    private var drawNode: HighlightDrawNode? = null
    private var haloBrush: Brush? = null

    /** 按压进度 0~1。 */
    val pressProgress: Float get() = pressAnimatable.value

    /** 阻尼后的拖拽偏移（px）。 */
    val offset: Offset get() = Offset(offsetXAnimatable.value, offsetYAnimatable.value)

    /** 更新触摸点并请求重绘（不写 snapshot 状态 ⇒ 不触发重组）。 */
    private fun updateTouchOffset(value: Offset) {
        touchOffset = value
        drawNode?.invalidateDraw()
    }

    internal fun attachDrawNode(node: HighlightDrawNode) { drawNode = node }
    internal fun detachDrawNode(node: HighlightDrawNode) {
        if (drawNode === node) drawNode = null
    }

    /** 视觉层：在触摸点/指定中心画一圈柔和镜面高光，必须放在 `drawBackdrop(...)` 之后。 */
    val modifier: Modifier = HighlightDrawElement(this)

    /** 绘制按压高光（先整片轻微提亮，再触摸点径向光晕，均叠加 Plus）。 */
    fun drawPressOverlay(scope: ContentDrawScope) = with(scope) {
        val progress = pressAnimatable.value
        if (progress > 0.001f) {
            drawRect(color = Color.White.copy(alpha = 0.08f * progress), blendMode = BlendMode.Plus)
            val center = position?.invoke(size, touchOffset) ?: touchOffset
            val radius = minOf(size.width, size.height) * 1.5f
            // 径向衰减复刻上游 AGSL smoothstep(radius, radius*0.5, dist) 的 colorStops 近似。
            // 单位半径缓存 Brush + withTransform 平移缩放 + drawCircle alpha 套印：按压帧不再重建 shader。
            val brush = haloBrush ?: Brush.radialGradient(
                colorStops = arrayOf(
                    0f to Color.White,
                    0.333f to Color.White,
                    0.5f to Color.White.copy(alpha = 0.5f),
                    0.875f to Color.White.copy(alpha = 0.023f / 0.15f),
                    1f to Color.Transparent,
                ),
                center = Offset.Zero,
                radius = 1f,
            ).also { haloBrush = it }
            withTransform({
                translate(left = center.x, top = center.y)
                scale(radius, radius, pivot = Offset.Zero)
            }) {
                drawCircle(brush = brush, radius = 1f, center = Offset.Zero, alpha = 0.15f * progress, blendMode = BlendMode.Plus)
            }
        }
        drawContent()
    }

    /** 手势层：按下 → 记录按压与落点；拖动 → 累加偏移；抬手 → 归位。 */
    val gestureModifier: Modifier = Modifier.pointerInput(this) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var previous = down.position
            var accumulatedX = 0f
            var accumulatedY = 0f
            var yielding = false
            // slop 在循环外取一次快照：手势跑到后面时 composition 可能已 dispose。
            val slop = viewConfiguration.touchSlop
            updateTouchOffset(down.position)
            setPressed(true)
            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    val current = change.position
                    val dragAmount = current - previous
                    previous = current
                    updateTouchOffset(current)
                    if (dragAmount != Offset.Zero) {
                        // 累加有符号净位移（非 abs/路径长度），越过 slop 才 consume：
                        // 否则 clickable 因 isConsumed 取消按压 → 所有玻璃控件点击失效。
                        accumulatedX += dragAmount.x
                        accumulatedY += dragAmount.y
                        val reach = Offset(abs(accumulatedX), abs(accumulatedY)).getDistance()
                        if (reach >= slop) {
                            if (abs(accumulatedY) > abs(accumulatedX) * VERTICAL_INTENT_TAN30) {
                                if (continuousOnVertical) {
                                    // 纯视觉控件：不消费、不 break，父级滚动与跟手形变并存。
                                    yielding = true
                                } else {
                                    // 数值型控件：让位即 break，避免一边滚页面一边改数值。
                                    break
                                }
                            }
                        }
                        if (!yielding && abs(accumulatedX) >= slop) change.consume()
                        rawOffsetX += dragAmount.x
                        rawOffsetY += dragAmount.y
                        // 拖动中瞬时跟手（UNDISPATCHED 当帧生效）；果冻来自松手欠阻尼归位。
                        animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                            offsetXAnimatable.snapTo(rawOffsetX)
                            offsetYAnimatable.snapTo(rawOffsetY)
                        }
                    }
                }
            } finally {
                // 归位必须在 finally：父级抢走手势或 pointerInput 取消时 awaitPointerEvent 抛 CE，
                // 循环后语句执行不到 ⇒ pressProgress 永远卡在 1（一直显示按下高亮）。
                setPressed(false)
                rawOffsetX = 0f
                rawOffsetY = 0f
                if (reduceMotion) {
                    animationScope.launch {
                        offsetXAnimatable.snapTo(0f)
                        offsetYAnimatable.snapTo(0f)
                    }
                } else {
                    animationScope.launch {
                        offsetXAnimatable.animateTo(0f, OffsetSettleSpring)
                        offsetYAnimatable.animateTo(0f, OffsetSettleSpring)
                    }
                }
            }
        }
    }

    /**
     * 供手势源被静态宿主独占命中的调用点驱动按压进度（典型 LiquidBottomTabs 由
     * DampedDragAnimation 的 onDragStarted/onDragStopped 回调驱动）。与 gestureModifier 幂等。
     */
    fun setPressed(pressed: Boolean) {
        val target = if (pressed) 1f else 0f
        animationScope.launch {
            if (reduceMotion) {
                pressAnimatable.snapTo(target)
            } else {
                pressAnimatable.animateTo(targetValue = target, animationSpec = PressSpring)
            }
        }
    }
}

/** W171：draw 节点 —— 触摸落点变化时只 invalidateDraw，不写 snapshot 状态。 */
internal class HighlightDrawElement(
    private val highlight: InteractiveHighlight,
) : ModifierNodeElement<HighlightDrawNode>() {

    override fun create(): HighlightDrawNode = HighlightDrawNode(highlight)
    override fun update(node: HighlightDrawNode) { node.highlight = highlight }
    override fun InspectorInfo.inspectableProperties() { name = "interactiveHighlight" }
    override fun equals(other: Any?): Boolean =
        other is HighlightDrawElement && highlight === other.highlight
    override fun hashCode(): Int = System.identityHashCode(highlight)
}

internal class HighlightDrawNode(
    var highlight: InteractiveHighlight,
) : DrawModifierNode, Modifier.Node() {

    override fun onAttach() { highlight.attachDrawNode(this) }
    override fun onDetach() { highlight.detachDrawNode(this) }
    override fun ContentDrawScope.draw() { highlight.drawPressOverlay(this) }
}
