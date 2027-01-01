package com.rickeal.liquidharness.core.design

import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.liquid.interactive.DampedDragAnimation
import com.rickeal.liquidharness.core.design.liquid.interactive.InteractiveHighlight
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * 面板拉伸偏移（px → [State]）：拖动时整条玻璃朝拖动方向最长拉 [PANEL_OFFSET_MAX_DP]，
 * 松手弹簧归零。按容器宽归一化到 [-1,1] 再过 EaseOut，位移上界恒定、与分屏/旋转解耦。
 * ⑥ 一阶段（W127）：上限 4dp → 12dp（Wave 10 的 ≤4dp 不可辨注记随之失效，真机复验）。
 */
internal const val PANEL_OFFSET_MAX_DP = 12

@Composable
internal fun rememberPanelOffset(
    panelOffsetPx: MutableFloatState,
    containerWidthState: MutableFloatState,
    density: Density,
): State<Float> = remember(density) {
    derivedStateOf {
        val containerWidth = containerWidthState.floatValue
        val fraction = if (containerWidth > 0f) {
            (panelOffsetPx.floatValue / containerWidth).coerceIn(-1f, 1f)
        } else {
            0f
        }
        with(density) {
            PANEL_OFFSET_MAX_DP.dp.toPx() * sign(fraction) * EaseOut.transform(abs(fraction))
        }
    }
}

/**
 * 构造底栏页签的 [DampedDragAnimation]（拖拽状态机 + 起手门禁 + 点击观察通道）。
 *
 * ## 坐标反馈纪律（Wave 10 Phase 2d）
 * 手势宿主必须与「被平移的视觉节点」分离：旧实现手势与平移同挂胶囊节点 ⇒ 指针局部坐标
 * 产生一阶反馈，胶囊只走手指一半（实测斜率 0.489）。现静态宿主 [LiquidTabDragHostSurface]
 * 覆盖整条 + 内层 wrapper 单独平移；三者分属不同节点。
 * - `canStartDrag`：宿主矩形 ∩ 胶囊实时矩形（x 与 y 逐轴复刻旧抓取区）；
 * - `consumeSlopPx = 8dp`：越过 slop 才消费，「点击」与「拖动换页」路径分离；
 * - 高光手势留在胶囊上（不放静态宿主，否则按任意页签都会点亮高光）；
 * - 静态宿主独占命中 ⇒ 页签 clickable 死亡，由 `onTap` 补救（按 TabPad 边界守卫 + 格宽
 *   换算页签序号，走 clickable 同款三件套；左右 pad 带不可点）。
 *
 * ## 数据流（onSelected 只在用户位点直发，收集器不发）
 * 单击 / 拖动松手 → 写 currentIndex + 直发 onSelected + tick；外部 selectedIndex 变化
 * → LaunchedEffect 回写（拖拽中跳过）；内部态变化 → 收集器弹簧动画到位，绝不回调 onSelected
 * （否则导航回压形成反馈环自激振荡）。
 */
@Composable
internal fun rememberTabDragAnimation(
    animationScope: CoroutineScope,
    tabsCount: Int,
    safeSelectedIndex: Int,
    consumeSlopPx: Float,
    density: Density,
    isLtr: Boolean,
    tabWidthState: MutableFloatState,
    containerWidthState: MutableFloatState,
    panelOffset: State<Float>,
    panelOffsetPx: MutableFloatState,
    panelReboundJob: MutableState<Job?>,
    currentIndex: MutableIntState,
    onSelectedCallback: State<(Int) -> Unit>,
    currentHaptics: State<GlassHaptics>,
    highlightPressDriver: MutableState<InteractiveHighlight?>,
): DampedDragAnimation {
    var dragAccumPx by remember { mutableFloatStateOf(0f) }
    var dragStartValue by remember { mutableFloatStateOf(0f) }
    return remember(animationScope) {
        DampedDragAnimation(
            animationScope = animationScope,
            initialValue = safeSelectedIndex.toFloat(),
            valueRange = 0f..(tabsCount - 1).toFloat(),
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            // W218：弹簧按压缩放驱动胶囊**外壳**（几何预算见 TabCapsulePressScale）；内容侧仍经
            // tabContentPressScale 钳到 1f，不受本值影响。
            pressedScale = TabCapsulePressScale,
            consumeSlopPx = consumeSlopPx,
            canYieldToParent = false,
            canStartDrag = { pos ->
                val tabWidth = tabWidthState.floatValue
                val width = containerWidthState.floatValue
                if (tabWidth <= 0f || width <= 0f) return@DampedDragAnimation false
                val padPx = with(density) { TabPad.toPx() }
                val v = value.coerceIn(0f, (tabsCount - 1).toFloat())
                val left = if (isLtr) {
                    padPx + panelOffset.value + v * tabWidth
                } else {
                    width - padPx - (v + 1) * tabWidth + panelOffset.value
                }
                val hostH = with(density) { TabBarHeight.toPx() }
                val capsuleH = with(density) { TabCapsuleHeight.toPx() }
                val top = (hostH - capsuleH) / 2f
                val bottom = (hostH + capsuleH) / 2f
                pos.x >= left && pos.x <= left + tabWidth &&
                    pos.y >= top && pos.y <= bottom
            },
            onTap = { pos ->
                val tabWidth = tabWidthState.floatValue
                val width = containerWidthState.floatValue
                if (tabWidth <= 0f || width <= 0f) return@DampedDragAnimation
                val padPx = with(density) { TabPad.toPx() }
                if (pos.x < padPx || pos.x > width - padPx) return@DampedDragAnimation
                val index = (if (isLtr) {
                    (pos.x - padPx) / tabWidth
                } else {
                    (width - padPx - pos.x) / tabWidth
                }).toInt().coerceIn(0, tabsCount - 1)
                currentIndex.intValue = index
                onSelectedCallback.value(index)
                currentHaptics.value.tick()
            },
            onDragStarted = {
                panelReboundJob.value?.cancel()
                panelReboundJob.value = null
                dragAccumPx = 0f
                dragStartValue = this.value
                highlightPressDriver.value?.setPressed(true)
            },
            onDragStopped = {
                val targetIndex = targetValue.roundToInt().coerceIn(0, tabsCount - 1)
                currentIndex.intValue = targetIndex
                animateToValue(targetIndex.toFloat())
                onSelectedCallback.value(targetIndex)
                if (finishedNormally) currentHaptics.value.tick()
                val start = panelOffsetPx.floatValue
                if (start != 0f) {
                    panelReboundJob.value?.cancel()
                    panelReboundJob.value = animationScope.launch {
                        animate(
                            initialValue = start,
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = 1f,
                                stiffness = 300f,
                                visibilityThreshold = 0.5f,
                            ),
                        ) { value, _ -> panelOffsetPx.floatValue = value }
                    }
                }
                highlightPressDriver.value?.setPressed(false)
            },
            onDrag = { _, dragAmount ->
                panelOffsetPx.floatValue += dragAmount.x
                dragAccumPx += dragAmount.x
                val tabWidth = tabWidthState.floatValue
                if (tabWidth > 0f) {
                    val raw = dragStartValue + dragAccumPx / tabWidth * if (isLtr) 1f else -1f
                    val coerced = raw.coerceIn(0f, (tabsCount - 1).toFloat())
                    if (coerced != targetValue) followValue(coerced)
                }
            },
        )
    }
}

/**
 * 静态手势宿主：覆盖整条的静态节点（不随 panelOffset / 胶囊平移），承载拖动手势。
 * 必须是 BoxWithConstraints 的**最后一个兄弟**（z 序最上，接管整条底栏按下）；不绘制、
 * 不设语义；刻意不挂高光手势（高光保留在胶囊上）。
 */
@Composable
internal fun BoxScope.LiquidTabDragHostSurface(dampedDragAnimation: DampedDragAnimation) {
    Box(
        Modifier
            .matchParentSize()
            .then(dampedDragAnimation.modifier)
    )
}

/**
 * 页签选中态双向同步：
 * - 外部 [selectedIndex] 变化 → 写回内部态（拖拽进行中绝不回写，避免与手势互搏）；
 * - 内部态变化 → 弹簧动画到位（drop(1) 跳过初始组合；onSelected 不在此发，切断反馈环）。
 */
@Composable
internal fun TabSelectionSyncEffects(
    dampedDragAnimation: DampedDragAnimation,
    selectedIndex: Int,
    safeSelectedIndex: Int,
    currentIndex: MutableIntState,
) {
    LaunchedEffect(selectedIndex) {
        if (!dampedDragAnimation.isDragging) currentIndex.intValue = safeSelectedIndex
    }
    LaunchedEffect(dampedDragAnimation) {
        snapshotFlow { currentIndex.intValue }
            .drop(1)
            .collectLatest { index ->
                // 页切换（及外部选中态回流）走 W130 慢速规格 TabGlide —— 与 1:1 慢平移
                // 同窗（≈320ms vs 页 400ms），玻璃折射/回显位移全程可见；反转依据与
                // 病理对策见 LiquidMotion.TabGlide 的 KDoc。拖动松手仍走默认快弹簧
                // （离散释放，非慢扫语义）；GlassSegmented 不连坐（仍用 TabSwitch）。
                dampedDragAnimation.animateToValue(
                    index.toFloat(),
                    LiquidMotion.floatSpring(LiquidMotion.TabGlide),
                )
            }
    }
}
