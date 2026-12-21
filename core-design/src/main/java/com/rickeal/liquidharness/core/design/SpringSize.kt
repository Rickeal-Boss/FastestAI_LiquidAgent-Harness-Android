package com.rickeal.liquidharness.core.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * D1 布局级尺寸弹簧三档规格（W127 基建批；⑥ 二阶段与 ④ 共用）。
 * 走 `Modifier.layout{}` measure 阶段现读 Animatable（内容真重排，非 graphicsLayer 视觉拉伸）。
 * 三档对照：Gesture = `DampedDragAnimation.followValue`（临界跟手）；
 * Expand=0.72/380 与 ExpandAlt=0.7/400（W126 实参）两套并存待真机 A/B；
 * Collapse=tween180 FastOutSlowIn（同 `LiquidPopupProgress.dismissSpec()`）。
 */
object SizeSpring {

    /** 连续跟手档：临界阻尼、零过冲（逐字同 DampedDragAnimation.followValue）。 */
    val Gesture: SpringSpec<Float> = spring(
        dampingRatio = 1f,
        stiffness = 1000f,
        visibilityThreshold = 0.001f,
    )

    /** 离散展开档（推定 ζ=0.72 / 380，真机 A/B 后裁决）。 */
    val Expand: SpringSpec<Float> = spring(
        dampingRatio = 0.72f,
        stiffness = 380f,
    )

    /** 离散展开档（W126 实参备选 ζ=0.7 / 400，真机 A/B 后裁决）。 */
    val ExpandAlt: SpringSpec<Float> = spring(
        dampingRatio = 0.7f,
        stiffness = 400f,
    )

    /** 离散收起档：tween 180ms FastOutSlowIn（时序可预测）。 */
    val Collapse: TweenSpec<Float> = tween(
        durationMillis = 180,
        easing = FastOutSlowInEasing,
    )
}

/**
 * 布局级尺寸弹簧状态控制器：持有 [animatable]，消费方在 measure 阶段现读 `.value`。
 * settle 判据（「动画结束即 commit」）：[expandTo]/[collapseTo] 协程收敛后才结束 ⇒
 * `isRunning == false` 时 value 即目标值。
 */
class SpringSizeState(
    private val scope: CoroutineScope,
    initial: Float,
) {
    val animatable = Animatable(initial)

    /** 连续跟手（UNDISPATCHED 首帧即生效）。 */
    fun follow(px: Float): Job = scope.launch(start = CoroutineStart.UNDISPATCHED) {
        animatable.animateTo(px, SizeSpring.Gesture)
    }

    /** 离散展开：默认 [SizeSpring.Expand]，可传 [SizeSpring.ExpandAlt] 供 A/B。 */
    fun expandTo(px: Float, spec: AnimationSpec<Float> = SizeSpring.Expand): Job =
        scope.launch { animatable.animateTo(px, spec) }

    /** 离散收起：[SizeSpring.Collapse]。 */
    fun collapseTo(px: Float): Job = scope.launch { animatable.animateTo(px, SizeSpring.Collapse) }
}

/** 组合期入口：注入 `rememberCoroutineScope()` 并 remember 状态实例。 */
@Composable
fun rememberSpringSizeState(initial: Float): SpringSizeState {
    val scope = rememberCoroutineScope()
    return remember { SpringSizeState(scope, initial) }
}

/**
 * 布局级宽度弹簧：measure 阶段现读 [state] 动画值并锁定子级约束（每帧只失效本节点子树）。
 * ⚠️ 尺寸动画期间 `DrawBackdropNode` 每帧重跑预算检查，跨临界会降级切换；消费方须配合
 * [SizeBudgetHysteresis] 守卫。
 */
fun Modifier.springWidth(state: SpringSizeState): Modifier = layout { measurable, constraints ->
    val w = state.animatable.value.toInt().coerceAtLeast(0)
    val p = measurable.measure(constraints.copy(maxWidth = w, minWidth = w))
    layout(w, p.height) { p.place(0, 0) }
}

/** 布局级高度弹簧，语义同 [springWidth]。 */
fun Modifier.springHeight(state: SpringSizeState): Modifier = layout { measurable, constraints ->
    val h = state.animatable.value.toInt().coerceAtLeast(0)
    val p = measurable.measure(constraints.copy(maxHeight = h, minHeight = h))
    layout(p.width, h) { p.place(0, 0) }
}

/**
 * 玻璃图层预算的尺寸跨临界滞后守卫（纯函数）：进入降级后须回落 10%+ 才恢复，
 * 把 `layoutLayerBlock ↔ layoutLayerBlockLean` 的切换频率压到每方向一次。
 * ⛔ 生产消费点在 `core-design-liquid` 的 `DrawBackdropNode`（本波不碰）⇒ 仅纯函数 + 判据。
 */
object SizeBudgetHysteresis {

    /** 退出降级要求的回落幅度（相对预算上限的比例）：面积须 ≤ 上限 × (1 − 10%)。 */
    const val EXIT_MARGIN_FRACTION = 0.10f

    /** 超预算 ⇒ 进入降级（无 Offscreen 绘制）。 */
    fun enterDegraded(widthPx: Int, heightPx: Int, maxAreaPx: Long): Boolean =
        widthPx.toLong() * heightPx.toLong() > maxAreaPx

    /** 面积回落到滞后窗内 ⇒ 允许退出降级（恢复 Offscreen）。 */
    fun exitDegraded(widthPx: Int, heightPx: Int, maxAreaPx: Long): Boolean {
        val exitCeiling = maxAreaPx * (1f - EXIT_MARGIN_FRACTION)
        return widthPx.toLong() * heightPx.toLong() <= exitCeiling
    }
}
