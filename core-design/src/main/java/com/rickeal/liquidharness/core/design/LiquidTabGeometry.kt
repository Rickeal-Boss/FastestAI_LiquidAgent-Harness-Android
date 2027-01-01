package com.rickeal.liquidharness.core.design

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * vibrancy 饱和度系数（页签域，1.22f 同 LiquidGlassModifier 同源取值）。
 * 刻意改名 `TabVibrancySaturation` 避让 LiquidGlassModifier.kt:47 KDoc 明言的同包 internal 冲突。
 */
internal const val TabVibrancySaturation = 1.22f

/**
 * 页签几何单一来源（布局与起手门禁两处共用；改一处忘另一处会让门禁静默错位）。
 * W2U-2 拆分自 LiquidBottomTabs.kt，可见性 private → internal（拖拽宿主 / 四层渲染消费）。
 */
internal val TabBarHeight = 64.dp
internal val TabCapsuleHeight = 56.dp
internal val TabPad = 4.dp

/**
 * W217：按压内容缩放目标 1.0（关闭内容放大）。真机实测：原 TabPressedHeight=78dp 把胶囊
 * 拉到 78dp 越出 64dp 坞条，且 1.2×78/56≈1.67 倍内容越界被裁；降到 1.2 后仍被按压 lens
 * 顶到 56dp 胶囊边缘裁切 ⇒ 采「只放大内容」方案并把目标收紧到 1.0（内容保持常态尺寸，
 * 按压反馈保留高光/折射/内阴影）。
 */
internal const val TabContentPressScale = 1.0f

/** W217：按压内容缩放上限 1.0（与目标同值；弹簧过冲钳回 1f，不再放大）。 */
internal const val TabContentPressScaleMax = 1.0f

/** 页签内容柱名义高（22dp 图标 + 2dp 间距 + 16dp 标签行高）：缩放预算用。 */
internal val TabContentNaturalHeight = 40.dp

/** W217：内容按压缩放（registered=false 恒 1f，守 2026-09-26「未选中格恒不放大」裁定）。 */
internal fun tabContentPressScale(springScale: Float, registered: Boolean): Float =
    if (registered) springScale.coerceIn(1f, TabContentPressScaleMax) else 1f

/**
 * W218：按压时胶囊**外壳**的弹簧缩放目标（内容仍恒 1f，见 [TabContentPressScale]）。
 * 外壳缩放是几何**预算**而非自由值：纵向 56dp × 1.08 = 60.5dp ≤ 坞条 64dp；横向由
 * [tabCapsuleScaleX] 按端格余量封顶，任何格数都不会越过 TabPad 撞出面板。
 * 真机依据：W217 只关掉了内容放大，面板按压外扩 16dp / 胶囊无约束 ±20% 速度拉伸才是越界源。
 */
internal const val TabCapsulePressScale = 1.08f

/** W218：胶囊纵向缩放离坞条上下缘的保留量（比例），弹簧过冲也不贴边。 */
internal const val TabCapsuleEdgeMargin = 0.01f

/** W218：速度各向异性拉伸的钳制幅度（原 ±0.2：横向 1.25、纵向 1.2 ⇒ 56→67dp 越出 64dp 坞条）。 */
internal const val TabCapsuleStretchMax = 0.2f

/**
 * 胶囊横向位移（px）：渲染值钳回页签区间后换算；RTL 沿用「层宽 − (v+1)×格宽」原式。
 * 布局 [LiquidTabLayers] 的 translationX 与回显行对位共用，杜绝两处漂移。
 */
internal fun tabCapsuleTranslationX(renderValue: Float, tabWidthPx: Float, isLtr: Boolean, layerWidthPx: Float): Float =
    if (isLtr) renderValue * tabWidthPx else layerWidthPx - (renderValue + 1f) * tabWidthPx

/** 回显层布局起点（px）：LTR = TabPad；RTL = 容器宽 − TabPad − 格宽（绘制与判据共用，防两处漂移）。 */
internal fun tabEchoLayoutX(isLtr: Boolean, containerWidthPx: Float, tabWidthPx: Float, padPx: Float): Float =
    if (isLtr) padPx else containerWidthPx - padPx - tabWidthPx

/** 回显层坐标 → 胶囊局部（中心枢轴逆缩放 + 撤平移）：`drawTabEchoUnderCapsule` 手工对位的纯函数形。 */
internal fun tabEchoInverseX(xEcho: Float, sx: Float, layoutX: Float, tx: Float, tabWidthPx: Float): Float =
    tabWidthPx / 2f + (xEcho - layoutX - tx - tabWidthPx / 2f) / sx

/** 胶囊局部 → wrapper（外壳中心枢轴缩放 + 平移的正向合成）；与 [tabEchoInverseX] 复合 = 恒等。 */
internal fun tabShellForwardX(q: Float, sx: Float, layoutX: Float, tx: Float, tabWidthPx: Float): Float =
    layoutX + tx + (tabWidthPx / 2f) * (1f - sx) + q * sx

/** 纵向同 [tabEchoInverseX]（高度 H，无平移）。 */
internal fun tabEchoInverseY(yEcho: Float, sy: Float, layoutY: Float, heightPx: Float): Float =
    heightPx / 2f + (yEcho - layoutY - heightPx / 2f) / sy

/** 纵向同 [tabShellForwardX]；与 [tabEchoInverseY] 复合 = 恒等。 */
internal fun tabShellForwardY(q: Float, sy: Float, layoutY: Float, heightPx: Float): Float =
    layoutY + (heightPx / 2f) * (1f - sy) + q * sy

/** 胶囊外壳按压横向缩放：弹簧增量换算成像素后钳到 TabPad（端格外缘刚好贴面板内缘，不越过）。 */
internal fun tabCapsulePressScaleX(springScale: Float, tabWidthPx: Float, padPx: Float): Float {
    if (tabWidthPx <= 0f) return 1f
    val growth = ((springScale - 1f) * tabWidthPx).coerceIn(0f, padPx)
    return 1f + growth / tabWidthPx
}

/** 胶囊外壳按压纵向缩放：钳到「56dp × 值 ≤ 64dp − 保留量」。 */
internal fun tabCapsulePressScaleY(springScale: Float): Float =
    springScale.coerceIn(1f, tabCapsuleHeightRatio() - TabCapsuleEdgeMargin)

/** 坞条高 / 胶囊高（64/56 ≈ 1.143）= 胶囊纵向缩放的硬上限来源。 */
internal fun tabCapsuleHeightRatio(): Float = TabBarHeight / TabCapsuleHeight

/**
 * 胶囊横向总缩放（按压 × 速度拉伸），**以面板内缘为硬边界**：
 * 胶囊两端到面板内缘的余量 free = TabPad + min(v, n−1−v)×格宽 ⇒ 总缩放 ≤ 1 + 2·free/格宽。
 * 端格 ⇒ ≤ 1 + 2·TabPad/格宽；中段放开到上游的 1.25 上限。速度量纲沿用旧式 `/10f`（手感不变）。
 */
internal fun tabCapsuleScaleX(
    springScale: Float,
    velocity: Float,
    renderValue: Float,
    tabsCount: Int,
    tabWidthPx: Float,
    padPx: Float,
): Float {
    if (tabWidthPx <= 0f) return 1f
    val last = (tabsCount - 1).coerceAtLeast(0).toFloat()
    val v = velocity / 10f
    val raw = 1f / (1f - (v * 0.75f).coerceIn(-TabCapsuleStretchMax, TabCapsuleStretchMax))
    val press = tabCapsulePressScaleX(springScale, tabWidthPx, padPx)
    val free = padPx + minOf(renderValue, last - renderValue).coerceAtLeast(0f) * tabWidthPx
    val ceiling = 1f + 2f * free / tabWidthPx
    return (press * raw).coerceAtMost(ceiling)
}

/** 胶囊纵向总缩放（按压 × 速度拉伸）钳到坞条高度预算：任何速度/弹簧过冲都不越出 64dp 坞条。 */
internal fun tabCapsuleScaleY(springScale: Float, velocity: Float): Float {
    val v = velocity / 10f
    val raw = 1f - (v * 0.25f).coerceIn(-TabCapsuleStretchMax, TabCapsuleStretchMax)
    return (tabCapsulePressScaleY(springScale) * raw).coerceAtMost(tabCapsuleHeightRatio() - TabCapsuleEdgeMargin)
}

/** 单个页签描述（core-design 不依赖导航库，由调用方映射）。 */
@Immutable
data class TabSpec(
    val label: String,
    val icon: ImageVector,
)

/**
 * 按压缩放下发通道（由主组件按 [DampedDragAnimation.scaleY] 驱动）。
 * 入参 = 该页签是否参与注册缩放；可见行仅「真选中格且胶囊压在其上」为 true
 * （2026-09-26 真机裁定：其余格恒 1f，双影消失；W217 起缩放只作用于内容，
 * 由 [tabContentPressScale] 钳到 [TabContentPressScaleMax]，不再乘胶囊外壳）。
 */
internal val LocalLiquidBottomTabScale = LocalPressScaleRegistration
