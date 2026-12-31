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
