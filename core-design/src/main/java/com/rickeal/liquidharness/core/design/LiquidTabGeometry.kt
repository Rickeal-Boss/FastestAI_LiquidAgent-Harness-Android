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

/** 胶囊按下时的高度（Kyant0 BottomTabs 实测 56dp → 78dp）。 */
internal val TabPressedHeight = 78.dp

/** 单个页签描述（core-design 不依赖导航库，由调用方映射）。 */
@Immutable
data class TabSpec(
    val label: String,
    val icon: ImageVector,
)

/**
 * 按压缩放下发通道（由主组件按 [DampedDragAnimation.pressProgress] 驱动）。
 * 入参 = 该页签是否参与注册缩放；可见行仅「真选中格且胶囊压在其上」为 true
 * （2026-09-26 真机裁定：其余格恒 1f，双影消失；复合缩放 = lerp(1,1.2,p) × scaleY）。
 */
internal val LocalLiquidBottomTabScale = LocalPressScaleRegistration
