package com.rickeal.liquidharness.core.design

import androidx.compose.ui.graphics.Color
import kotlin.math.pow
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.Test

/**
 * W132 按钮与胶囊多色配色的**两组核心判据**（探路件 §八·1/②；W135 柔光波 ⑥ 通透感重定版）：
 *
 *  1. `tintPair` 三角色 × 双主题映射精确断言（含调色板钉值）——
 *     变异 = Accent↔Warning 互换 ⇒ 本类 RED；
 *  2. **对比度复合判据**：把 WCAG 复合算式写成测试侧纯函数，复合底色引用
 *     [GlassColorScheme.wallpaperMid] 字段与生产同源填充 alpha
 *     [GLASS_TINT_FILL_ALPHA]（不抄 hex，防双源）——
 *     将来任何人改容器色值 / 填充 alpha，这里直接红。
 *
 * 复合口径（W135 重定）：填充 = 容器色 × **0.88** 叠壁纸（浅 `wallpaperMid` #F6F1E4 /
 * 深 #1A1430，以代码字段为准），且染色底为**纵向渐变**——顶 = 容器色 +8% 白、
 * 中 = 容器色、底 = 容器色 −8% 黑（[tintLighten]/[tintDarken] 生产同源），故每主题
 * 每角色断言**三端**全 ≥4.5（顶端最紧：浅 accent 4.61 / 浅 danger 4.63）。
 * **旧值负控**：旧 accent #2563EB / 旧 danger #C23634 在新规则下顶端仅 3.78 / 4.04
 * ⇒ 必红 —— 证明 W135 换容器色是必要的政策变更，不是「改测试迁就实现」。
 * 分段淡染（裁决 4）= accent 0.20 叠壁纸，同一复合公式核算双主题。
 */
class GlassTintPairTest {

    // ---- WCAG 2.x sRGB 相对亮度 / 对比度（公开标准公式，测试侧纯函数）----

    private fun channel(v: Float): Float =
        if (v <= 0.03928f) v / 12.92f else ((v + 0.055f) / 1.055f).pow(2.4f)

    private fun luminance(c: Color): Float =
        0.2126f * channel(c.red) + 0.7152f * channel(c.green) + 0.0722f * channel(c.blue)

    private fun contrast(a: Color, b: Color): Float {
        val lighter = maxOf(luminance(a), luminance(b))
        val darker = minOf(luminance(a), luminance(b))
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    /** 染色玻璃复合底色：容器色 × 指定 alpha 叠壁纸（启用态传 [GLASS_TINT_FILL_ALPHA]，禁用态 0.528）。 */
    private fun compositeOver(container: Color, wallpaper: Color, alpha: Float): Color = Color(
        red = container.red * alpha + wallpaper.red * (1f - alpha),
        green = container.green * alpha + wallpaper.green * (1f - alpha),
        blue = container.blue * alpha + wallpaper.blue * (1f - alpha),
    )

    private fun compositeOver(container: Color, wallpaper: Color): Color =
        compositeOver(container, wallpaper, GLASS_TINT_FILL_ALPHA)

    /** 分段淡染（裁决 4）：accent 0.20 叠壁纸。 */
    private fun segmentedComposite(colors: GlassColorScheme): Color {
        val k = 0.20f
        val accent = colors.accent
        val wallpaper = colors.wallpaperMid
        return Color(
            red = accent.red * k + wallpaper.red * (1f - k),
            green = accent.green * k + wallpaper.green * (1f - k),
            blue = accent.blue * k + wallpaper.blue * (1f - k),
        )
    }

    // ---- 判据 1：tintPair 映射 + 调色板钉值 ----

    @Test
    fun tintPairMapsAllThreeRolesInLightTheme() {
        val light = lightGlassColorScheme()
        assertEquals(
            light.accentContainer to light.onAccentContainer,
            light.tintPair(GlassTint.Accent),
            "Accent → (accentContainer, onAccentContainer)",
        )
        assertEquals(
            light.warningContainer to light.onWarningContainer,
            light.tintPair(GlassTint.Warning),
            "Warning → (warningContainer, onWarningContainer)",
        )
        assertEquals(
            light.dangerContainer to light.onDangerContainer,
            light.tintPair(GlassTint.Danger),
            "Danger → (dangerContainer, onDangerContainer)",
        )
    }

    @Test
    fun tintPairMapsAllThreeRolesInDarkTheme() {
        val dark = darkGlassColorScheme()
        assertEquals(
            dark.accentContainer to dark.onAccentContainer,
            dark.tintPair(GlassTint.Accent),
            "Accent → (accentContainer, onAccentContainer)",
        )
        assertEquals(
            dark.warningContainer to dark.onWarningContainer,
            dark.tintPair(GlassTint.Warning),
            "Warning → (warningContainer, onWarningContainer)",
        )
        assertEquals(
            dark.dangerContainer to dark.onDangerContainer,
            dark.tintPair(GlassTint.Danger),
            "Danger → (dangerContainer, onDangerContainer)",
        )
    }

    @Test
    fun containerPaletteIsPinnedToAdjudicatedValues() {
        // W135 通透重定版调色板（探路件 §6.4）：浅 accent/danger 加深守三端 ≥4.5；
        // warning 与三深色不变。改任何一色 = 显式政策变更，须同笔重算对比度并更新本钉值。
        val light = lightGlassColorScheme()
        assertEquals(Color(0xFF1D4ED8), light.accentContainer, "浅 accentContainer（W135 重定）")
        assertEquals(Color(0xFFFFFFFF), light.onAccentContainer, "浅 onAccentContainer（白字）")
        assertEquals(Color(0xFFD98314), light.warningContainer, "浅 warningContainer")
        assertEquals(Color(0xFF10121A), light.onWarningContainer, "浅 onWarningContainer（裁决 1 深字）")
        assertEquals(Color(0xFFB42A2A), light.dangerContainer, "浅 dangerContainer（W135 重定）")
        assertEquals(Color(0xFFFFFFFF), light.onDangerContainer, "浅 onDangerContainer（白字）")
        val dark = darkGlassColorScheme()
        assertEquals(Color(0xFF6E9BFF), dark.accentContainer, "深 accentContainer")
        assertEquals(Color(0xFF0B0D12), dark.onAccentContainer, "深 onAccentContainer（墨字）")
        assertEquals(Color(0xFFEBA94A), dark.warningContainer, "深 warningContainer")
        assertEquals(Color(0xFF0B0D12), dark.onWarningContainer, "深 onWarningContainer（墨字）")
        assertEquals(Color(0xFFFF736F), dark.dangerContainer, "深 dangerContainer")
        assertEquals(Color(0xFF0B0D12), dark.onDangerContainer, "深 onDangerContainer（墨字）")
    }

    @Test
    fun fillAlphaIsTheAdjudicatedTransparencyValue() {
        // W135 裁决 ⑥：0.92 → 0.88（染色底改纵向渐变后重算的全档达标上限）。
        // 变异 = 写回 0.92 ⇒ 本条红（旧色顶提亮下会跌破，见旧值负控）。
        assertEquals(0.88f, GLASS_TINT_FILL_ALPHA, "染色填充上限 0.88（W135 裁决 ⑥）")
    }

    // ---- 判据 2：对比度复合（WCAG，复合底色引用 wallpaperMid 字段 + 生产填充 alpha）----
    // W135：染色底是纵向渐变（顶 +8% 白 / 中 / 底 −8% 黑），三端全钉。

    private fun assertThreeEndpointsMeetAa(
        container: Color,
        on: Color,
        wallpaper: Color,
        label: String,
    ) {
        val top = compositeOver(tintLighten(container), wallpaper)
        val mid = compositeOver(container, wallpaper)
        val bottom = compositeOver(tintDarken(container), wallpaper)
        assertTrue(contrast(on, top) >= 4.5f, "$label 顶端（+8% 白）须 ≥4.5（最紧端）")
        assertTrue(contrast(on, mid) >= 4.5f, "$label 中段须 ≥4.5")
        assertTrue(contrast(on, bottom) >= 4.5f, "$label 底端（−8% 黑）须 ≥4.5")
    }

    @Test
    fun lightTintedFillCompositeContrastMeetsAa() {
        val light = lightGlassColorScheme()
        val wallpaper = light.wallpaperMid
        assertThreeEndpointsMeetAa(light.accentContainer, light.onAccentContainer, wallpaper, "浅 accent")
        assertThreeEndpointsMeetAa(light.warningContainer, light.onWarningContainer, wallpaper, "浅 warning（裁决 1 深字）")
        assertThreeEndpointsMeetAa(light.dangerContainer, light.onDangerContainer, wallpaper, "浅 danger")
    }

    @Test
    fun darkTintedFillCompositeContrastMeetsAa() {
        val dark = darkGlassColorScheme()
        val wallpaper = dark.wallpaperMid
        assertThreeEndpointsMeetAa(dark.accentContainer, dark.onAccentContainer, wallpaper, "深 accent")
        assertThreeEndpointsMeetAa(dark.warningContainer, dark.onWarningContainer, wallpaper, "深 warning")
        assertThreeEndpointsMeetAa(dark.dangerContainer, dark.onDangerContainer, wallpaper, "深 danger")
    }

    /**
     * W135 旧值负控：旧浅 accent #2563EB / 旧浅 danger #C23634 在**新规则**
     * （0.88 + 顶 +8% 白）下顶端对比度仅 3.78 / 4.04 ⇒ <4.5 必红。
     * 证明换容器色是必要政策变更，防「改测试迁就实现」——若有人把容器色改回旧值，
     * 本条直接红（三端断言也会红，双保险）。
     */
    @Test
    fun oldLightContainerColorsFailUnderNewGradientRules() {
        val light = lightGlassColorScheme()
        val wallpaper = light.wallpaperMid
        val oldAccent = Color(0xFF2563EB)
        val oldDanger = Color(0xFFC23634)
        assertTrue(
            contrast(light.onAccentContainer, compositeOver(tintLighten(oldAccent), wallpaper)) < 4.5f,
            "旧 accent #2563EB 新规则顶端须 <4.5（证明重定必要）",
        )
        assertTrue(
            contrast(light.onDangerContainer, compositeOver(tintLighten(oldDanger), wallpaper)) < 4.5f,
            "旧 danger #C23634 新规则顶端须 <4.5（证明重定必要）",
        )
    }

    @Test
    fun segmentedSelectedTintCompositeContrastMeetsAa() {
        // 裁决 4：分段选中胶囊淡染蓝 0.20 —— 双主题复合对比度全钉
        //（回显行本就是 accent 发光文字，淡染胶囊与蓝字同色系）。
        // W135 重核算：浅 12.84 / 深 12.70（accent 容器色未变，数值随重算微调）。
        val light = lightGlassColorScheme()
        assertTrue(
            contrast(light.onGlass, segmentedComposite(light)) >= 4.5f,
            "浅色分段淡染（accent 0.20 叠壁纸）墨字须 ≥4.5",
        )
        val dark = darkGlassColorScheme()
        assertTrue(
            contrast(dark.onGlass, segmentedComposite(dark)) >= 4.5f,
            "深色分段淡染（accent 0.20 叠壁纸）白字须 ≥4.5",
        )
    }

    // ---- 判据 3（W131 P2）：禁用态复合 —— 0.6 强度填充 + onGlass 内容色 ----

    /**
     * 染色按钮**禁用态**：填充 = 容器色 × (0.88 × 0.6 = 0.528) 叠壁纸
     * （[GLASS_TINT_DISABLED_INTENSITY] 表现「褪色」），内容色走 onGlass
     * （浅=墨字 / 深=白字）。旧实现内容色走 onGlassSubtle：浅 4.29:1 / 深 2.66:1
     * 双双跌破阈值（深色连 3:1 都不到，且「禁用」读不出来）。
     * W135 重核算（0.88 基）：浅 6.86 / 10.16 / 6.78，深 5.92 / 4.95 / 5.96 —— 全档 ≥4.5。
     * W134 P3-6（W132 遗留）：启用态钉三端（渐变顶/中/底），禁用态此前只算中端 ——
     * 渐变同形，三端一并钉住（变异：禁用填充强度改值 / 内容色改回 onGlassSubtle ⇒ 红）。
     */
    @Test
    fun disabledTintedFillCompositeContrastMeetsAa() {
        val fillAlpha = GLASS_TINT_FILL_ALPHA * GLASS_TINT_DISABLED_INTENSITY
        for (colors in listOf(lightGlassColorScheme(), darkGlassColorScheme())) {
            val theme = if (colors.isDark) "深色" else "浅色"
            for (tint in GlassTint.entries) {
                val container = colors.tintPair(tint).first
                val top = compositeOver(tintLighten(container), colors.wallpaperMid, fillAlpha)
                val mid = compositeOver(container, colors.wallpaperMid, fillAlpha)
                val bottom = compositeOver(tintDarken(container), colors.wallpaperMid, fillAlpha)
                assertTrue(
                    contrast(colors.onGlass, top) >= 4.5f,
                    "$theme 禁用染色（$tint，填充 alpha=$fillAlpha）顶端（+8% 白）onGlass 内容色须 ≥4.5",
                )
                assertTrue(
                    contrast(colors.onGlass, mid) >= 4.5f,
                    "$theme 禁用染色（$tint，填充 alpha=$fillAlpha）中段 onGlass 内容色须 ≥4.5",
                )
                assertTrue(
                    contrast(colors.onGlass, bottom) >= 4.5f,
                    "$theme 禁用染色（$tint，填充 alpha=$fillAlpha）底端（−8% 黑）onGlass 内容色须 ≥4.5",
                )
            }
        }
    }
}
