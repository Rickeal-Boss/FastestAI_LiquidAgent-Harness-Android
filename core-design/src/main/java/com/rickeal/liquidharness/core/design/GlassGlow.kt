package com.rickeal.liquidharness.core.design

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.liquid.shadow.Shadow
import com.rickeal.liquidharness.core.design.liquid.shadow.ShadowHalo

/**
 * 柔光档位（W132 柔光波裁决 ② 的范围分档；数值 = 探路件 §6.1 起步值，真机校准前全 ⚠️）。
 * contact = 贴体接触暗影（小半径、较深）；halo = 外扩彩色柔光（大半径、下偏置、低 α）。
 * 静态（裁决 ⑧）：无按压/呼吸参数；α 乘 safeIntensity（禁用 0.6 自动生效）。
 */
@Immutable
enum class GlassGlowTier(
    val contactRadius: Dp,
    val contactOffsetY: Dp,
    val contactAlphaLight: Float,
    val contactAlphaDark: Float,
    val haloRadius: Dp,
    val haloOffsetY: Dp,
    /** 中性件（tint == null）halo α。 */
    val haloAlphaLight: Float,
    val haloAlphaDark: Float,
) {
    /** 小图标钮 / Chip（ULTRA_THIN 家族）。 */
    COMPACT(2.dp, 1.dp, 0.22f, 0.50f, 6.dp, 3.dp, 0.22f, 0.24f),
    /** 常规按钮 / 输入胶囊 / 顶栏胶囊（REGULAR 家族）。 */
    REGULAR(3.dp, 1.5f.dp, 0.22f, 0.50f, 8.dp, 4.dp, 0.24f, 0.26f),
    /** FAB（THICK 悬浮件）。 */
    RAISED(4.dp, 2.dp, 0.24f, 0.52f, 12.dp, 5.dp, 0.26f, 0.28f),
    /** 卡片（大面积，halo 调低一档）。 */
    CARD(4.dp, 2.dp, 0.18f, 0.42f, 12.dp, 5.dp, 0.20f, 0.24f),
    /** 气泡（列表高频件，最低档）。 */
    BUBBLE(3.dp, 1.5f.dp, 0.16f, 0.38f, 10.dp, 4.dp, 0.18f, 0.22f),
    /** 底栏面板 / 分段容器 / 弹层面板。 */
    PANEL(3.dp, 1.5f.dp, 0.20f, 0.45f, 12.dp, 5.dp, 0.22f, 0.24f),
    /** 分段 / 页签滑动指示胶囊（选中态常驻）。 */
    SEGMENT(2.dp, 1.dp, 0.20f, 0.45f, 8.dp, 3.dp, 0.30f, 0.28f),
    /** 弹窗（halo 封顶 20dp —— Dialog 左右仅 20dp 边距）。 */
    DIALOG(8.dp, 4.dp, 0.30f, 0.55f, 20.dp, 8.dp, 0.32f, 0.30f),
}

/**
 * 染色件 halo α 加成（探路件 §6.1 tinted 列）：染色按钮的彩晕比中性件略强
 * （Warning/Danger 0.34/0.30 浅色档、0.30 深色档，与 §6.1 表一致）。
 */
internal val TINTED_HALO_BOOST_LIGHT = 0.10f
internal val TINTED_HALO_BOOST_DARK = 0.04f

/** 接触影色（W135 探路件 §6.1）：冷深蓝黑 / 纯黑。**不是** [GlassColorScheme.glassShadow]
 *  —— 那个字段同时供 3 处 scrim 使用，禁改（探路件 §三·3.1）。 */
internal val GLOW_CONTACT_LIGHT = Color(0xFF1B2145)
internal val GLOW_CONTACT_DARK = Color(0xFF000000)

/** 染色玻璃纵向渐变的顶/底提亮量（裁决 ⑥：顶 +8% 白、底 −8% 黑）。 */
internal const val GLOW_TINT_SHADE_FRACTION = 0.08f

/** 染色玻璃填充顶色：容器色向白拉 8%（α 由调用方按 [GLASS_TINT_FILL_ALPHA] 填）。 */
internal fun tintLighten(tint: Color): Color = tintShade(tint, Color.White)

/** 染色玻璃填充底色：容器色向黑压 8%。 */
internal fun tintDarken(tint: Color): Color = tintShade(tint, Color.Black)

/**
 * sRGB **逐分量**插值（顶 +8% 白 / 底 −8% 黑）。
 *
 * ⚠️ 禁用 [androidx.compose.ui.graphics.lerp]：Compose 1.10.3 的 `Color lerp`
 * 是 **Oklab 感知空间插值**（`ColorSpaces.Oklab` convert 后插值，见 ui-graphics
 * ColorKt.lerp 反编译），同一 8% 在 Oklab 里的 sRGB 顶端对比度只有 4.49 < 4.5——
 * 探路件 §6.4 的容器色 #1D4ED8/#B42A2A 与六组三端对比度全部按 **sRGB 逐通道**
 * 线性反推，生产渐变必须与判据同源（否则 GlassTintPairTest 顶端必红）。
 */
private fun tintShade(tint: Color, toward: Color): Color {
    val base = tint.copy(alpha = 1f)
    return Color(
        red = base.red + (toward.red - base.red) * GLOW_TINT_SHADE_FRACTION,
        green = base.green + (toward.green - base.green) * GLOW_TINT_SHADE_FRACTION,
        blue = base.blue + (toward.blue - base.blue) * GLOW_TINT_SHADE_FRACTION,
    )
}

/**
 * halo 色（裁决 ⑦）：tint 非空 → 色相归一（`tint.copy(alpha = 1f)`，GlassChip 淡染 0.20
 * 的 α 不带入 halo——halo α 来自档位）；中性件 / 弹窗 → accent 蓝（浅 [GlassColorScheme.accent]
 * = #2B6BFF / 深 #6E9BFF）。
 */
internal fun GlassColorScheme.tintHaloColor(tint: Color?): Color =
    if (tint != null) tint.copy(alpha = 1f) else accent

/** 档位 → 双层 [Shadow]（α 均乘 safeIntensity；禁用/质感滑条自动生效）。 */
internal fun glowShadow(
    tier: GlassGlowTier,
    colors: GlassColorScheme,
    tint: Color?,
    intensity: Float,
): Shadow {
    val alpha = (intensity).coerceIn(0f, 1.5f)
    val isDark = colors.isDark
    val haloColor = colors.tintHaloColor(tint)
    val haloBoost = if (tint != null) {
        if (isDark) TINTED_HALO_BOOST_DARK else TINTED_HALO_BOOST_LIGHT
    } else {
        0f
    }
    return Shadow(
        radius = tier.contactRadius,
        offset = DpOffset(0.dp, tier.contactOffsetY),
        color = (if (isDark) GLOW_CONTACT_DARK else GLOW_CONTACT_LIGHT).copy(
            alpha = (if (isDark) tier.contactAlphaDark else tier.contactAlphaLight) * alpha,
        ),
        halo = ShadowHalo(
            radius = tier.haloRadius,
            color = haloColor,
            alpha = ((if (isDark) tier.haloAlphaDark else tier.haloAlphaLight) + haloBoost) *
                alpha,
            offset = DpOffset(0.dp, tier.haloOffsetY),
        ),
    )
}

/**
 * `liquidGlass` 门面的双层光入口：`tier` 非空时覆盖材质映射（CARD/BUBBLE 专用），
 * 否则按材质映射档位（ULTRA_THIN→COMPACT、THIN→REGULAR、REGULAR→REGULAR、THICK→RAISED、
 * OPAQUE→RAISED），中性/染色自动分色。
 */
internal fun glassShadow(
    spec: GlassMaterialSpec,
    colors: GlassColorScheme,
    tint: Color?,
    intensity: Float,
    tier: GlassGlowTier? = null,
): Shadow = glowShadow(glowTierFor(spec, tier), colors, tint, intensity)

/** 显式档位（CARD/BUBBLE 由调用点声明）优先；否则按材质 shadowElevation 映射。 */
internal fun glowTierFor(spec: GlassMaterialSpec, tier: GlassGlowTier?): GlassGlowTier =
    tier ?: when (spec.shadowElevation) {
        GlassMaterials.UltraThin.shadowElevation -> GlassGlowTier.COMPACT
        GlassMaterials.Thin.shadowElevation -> GlassGlowTier.REGULAR
        GlassMaterials.Regular.shadowElevation -> GlassGlowTier.REGULAR
        else -> GlassGlowTier.RAISED
    }

/** 弹窗面板（[LiquidDialog]）：contact 冷深 + halo accent 蓝，radius ≤20dp 封顶在档位表。 */
internal fun glassDialogShadow(colors: GlassColorScheme, intensity: Float): Shadow =
    glowShadow(GlassGlowTier.DIALOG, colors, tint = null, intensity = intensity)

/** 底栏面板 / 弹层面板：PANEL 档静态双层（accent 蓝低 α）。 */
internal fun glassPanelShadow(colors: GlassColorScheme, intensity: Float): Shadow =
    glowShadow(GlassGlowTier.PANEL, colors, tint = null, intensity = intensity)

/** 分段 / 页签指示胶囊（选中态常驻，不再按压才出影）。 */
internal fun glassSegmentedShadow(colors: GlassColorScheme, intensity: Float): Shadow =
    glowShadow(GlassGlowTier.SEGMENT, colors, tint = null, intensity = intensity)
