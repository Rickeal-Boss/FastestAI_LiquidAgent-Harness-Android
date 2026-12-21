package com.rickeal.liquidharness.core.design.liquid.shadow

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.graphics.lerp

/** 外阴影的外扩彩色柔光层（W132 柔光波 B 双层光）：大半径、下偏置、低 α 的外溢彩晕。 */
@Immutable
data class ShadowHalo(
    val radius: Dp,
    val color: Color,
    val alpha: Float = 1f,
    val offset: DpOffset = DpOffset(0f.dp, radius / 2f),
)

/**
 * 外阴影：让玻璃"浮"在壁纸上，而不是贴在贴纸上。
 *
 * 与 Material 的 elevation 阴影不同：这里是**按 shape outline 画的真阴影**，
 * 支持自定义半径 / 偏移 / 颜色 / 混合模式。[halo] 非 null ⇒ 双层光（外圈彩晕先画）。
 *
 * 端口自 Kyant0 backdrop 库（Apache-2.0）。
 */
@Immutable
data class Shadow(
    val radius: Dp = 24f.dp,
    val offset: DpOffset = DpOffset(0f.dp, radius / 6f),
    val color: Color = Color.Black.copy(alpha = 0.1f),
    val alpha: Float = 1f,
    val blendMode: BlendMode = DrawScope.DefaultBlendMode,
    val halo: ShadowHalo? = null,
) {

    companion object {
        @Stable
        val Default: Shadow = Shadow()
    }
}

@Stable
fun lerp(start: Shadow, stop: Shadow, fraction: Float): Shadow {
    val startHalo = start.halo
    val stopHalo = stop.halo
    val halo = if (startHalo != null && stopHalo != null) ShadowHalo(
        radius = lerp(startHalo.radius, stopHalo.radius, fraction),
        color = lerp(startHalo.color, stopHalo.color, fraction),
        alpha = startHalo.alpha + (stopHalo.alpha - startHalo.alpha) * fraction,
        offset = lerp(startHalo.offset, stopHalo.offset, fraction),
    ) else if (fraction < 0.5f) startHalo else stopHalo
    return Shadow(
        radius = lerp(start.radius, stop.radius, fraction),
        offset = lerp(start.offset, stop.offset, fraction),
        color = lerp(start.color, stop.color, fraction),
        // Float 的 lerp 在 androidx.compose.ui.util（不是 unit/graphics），
        // 这里直接手算，避免引入第三个同名 lerp 造成解析歧义。
        alpha = start.alpha + (stop.alpha - start.alpha) * fraction,
        blendMode = if (fraction < 0.5f) start.blendMode else stop.blendMode,
        halo = halo,
    )
}
