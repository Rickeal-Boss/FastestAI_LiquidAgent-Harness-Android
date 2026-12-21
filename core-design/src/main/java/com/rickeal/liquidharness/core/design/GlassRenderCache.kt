package com.rickeal.liquidharness.core.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

/**
 * W144-F1：effects 的组合期输入指纹（data class 结构比较）。
 * 全部字段组合期稳定；pressProgress 是绘制期 state 读，不进 key（onObservedReadsChanged
 * 兜底）。key 不变 ⇒ DrawBackdropNode.update 跳过 invalidateDrawCache ⇒ RenderEffect 链
 * 不重建、GPU blur/lens pass 不重跑（打字路径核心）。
 */
internal data class GlassEffectsKey(
    val enableBackdrop: Boolean,
    val enableRefraction: Boolean,
    val enableDispersion: Boolean,
    val blurPx: Float,
    val refractionHeightPx: Float,
    val refractionAmountPx: Float,
    val safeIntensity: Float,
)

/**
 * W144-F1：effects 指纹构造（外提自 [liquidGlass]，守 G11 单方法 120 行）。
 * 每次重组新建实例，比较语义在 DrawBackdropElement.update（结构 equals）。
 */
@Composable
internal fun rememberGlassEffectsKey(
    enableBackdrop: Boolean,
    enableRefraction: Boolean,
    enableDispersion: Boolean,
    blurRadius: Dp,
    refractionHeight: Dp,
    refractionAmount: Dp,
    safeIntensity: Float,
): GlassEffectsKey = with(LocalDensity.current) {
    GlassEffectsKey(
        enableBackdrop = enableBackdrop,
        enableRefraction = enableRefraction,
        enableDispersion = enableDispersion,
        blurPx = blurRadius.toPx(),
        refractionHeightPx = refractionHeight.toPx(),
        refractionAmountPx = refractionAmount.toPx(),
        safeIntensity = safeIntensity,
    )
}

/**
 * W144-F1：玻璃底色 + 内描边渐变 Brush 组合期缓存（外提自 [liquidGlass]，守 G11）。
 * 原实现每帧 draw 内新建 native LinearGradientShader；默认 endY=Infinity ⇒ 渲染期按
 * size 解析，与旧显式 endY=size.height 逐像素等价。
 */
@Composable
internal fun rememberGlassBrushes(
    spec: GlassMaterialSpec,
    colors: GlassColorScheme,
    material: GlassMaterial,
    safeIntensity: Float,
    tint: Color?,
    overlayPanel: Boolean,
): Pair<Brush, Brush> = remember(colors, material, safeIntensity, tint, overlayPanel) {
    val surfaceFill = if (tint != null) {
        // W132 染色玻璃 → W135 通透渐变（裁决 ⑥）：跳过 backgroundAlpha（含三预设档
        // alphaK）—— 染色底不随材质厚薄/预设档洗成粉彩（GlassTintPairTest 钉）。
        val fillAlpha = (minOf(tint.alpha, GLASS_TINT_FILL_ALPHA) * safeIntensity)
            .coerceIn(0f, 1f)
        Brush.verticalGradient(
            colors = listOf(
                tintLighten(tint).copy(alpha = fillAlpha),
                tint.copy(alpha = fillAlpha),
                tintDarken(tint).copy(alpha = fillAlpha),
            ),
        )
    } else {
        val baseAlpha = (spec.backgroundAlpha * safeIntensity).coerceIn(0f, 1f)
        Brush.verticalGradient(
            colors = listOf(
                colors.glassTint.copy(alpha = baseAlpha),
                colors.glassTintElevated.copy(alpha = (baseAlpha * 0.72f).coerceIn(0f, 1f)),
            ),
        )
    }
    // 内描边：顶亮底暗；覆盖层面板压低白边峰值（顶 ×0.34、底 ×0.5），
    // 边缘与面板同族不再"白框"（真机取样实锤）。
    val borderAlpha = (spec.borderAlpha * safeIntensity).coerceIn(0f, 1f)
    val borderTopAlpha = if (overlayPanel) borderAlpha * 0.34f else borderAlpha
    val borderBottomAlpha =
        if (overlayPanel) borderAlpha * 0.5f else (borderAlpha * 0.8f).coerceIn(0f, 1f)
    val borderBrush = Brush.verticalGradient(
        colors = listOf(
            colors.glassBorderTop.copy(alpha = borderTopAlpha),
            Color.Transparent,
            colors.glassBorderBottom.copy(alpha = borderBottomAlpha),
        ),
    )
    surfaceFill to borderBrush
}
