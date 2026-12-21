package com.rickeal.liquidharness.core.design

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.liquid.interactive.InteractiveHighlight
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

/** 按压缩放注册通道：把胶囊复合缩放下发给真选中格内容，与折射拷贝逐帧对齐（消按压双影）。 */
internal val LocalPressScaleRegistration: ProvidableCompositionLocal<(Boolean) -> Float> =
    staticCompositionLocalOf { { _ -> 1f } }

/**
 * 跟手形变（Kyant0 `LiquidButton` 的 `layerBlock`）：按压缩放（[maxScale]）+ tanh 位移 +
 * 各向异性拉伸（沿拖动方向拉长、垂直压扁；scaleX/scaleY 故意不等）。
 * 拉伸项 W128 经 tanh 饱和：最大 ≈ maxScale/控件高（4dp/48dp≈8%），防长拖成巨型椭圆与恢复拖尾。
 */
fun pressLayerBlock(
    interactiveHighlight: InteractiveHighlight,
    maxScale: Dp = 4.dp
): GraphicsLayerScope.() -> Unit = {
    val width = size.width.coerceAtLeast(1f)
    val height = size.height.coerceAtLeast(1f)
    val progress = interactiveHighlight.pressProgress
    val scale = 1f + (maxScale.toPx() / height) * progress

    val maxOffset = size.minDimension.coerceAtLeast(1f)
    val offset = interactiveHighlight.offset
    translationX = maxOffset * tanh(0.05f * offset.x / maxOffset)
    translationY = maxOffset * tanh(0.05f * offset.y / maxOffset)

    val maxDragScale = maxScale.toPx() / height
    val offsetAngle = atan2(offset.y, offset.x)
    // W128：拉伸项经 tanh 饱和（小位移仍线性跟手）—— 原式无上限，长按上下拖拽会拉成
    // 巨型椭圆且归位按位移成正比拖尾；饱和后最大拉伸 ≈ maxScale/高（4dp/48dp ≈ 8%）。
    scaleX = scale +
        maxDragScale * tanh(abs(cos(offsetAngle) * offset.x / size.maxDimension)) *
        (width / height).coerceAtMost(1f)
    scaleY = scale +
        maxDragScale * tanh(abs(sin(offsetAngle) * offset.y / size.maxDimension)) *
        (height / width).coerceAtMost(1f)
}
