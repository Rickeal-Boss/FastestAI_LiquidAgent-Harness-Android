package com.rickeal.liquidharness.core.design

import androidx.compose.ui.graphics.Color
import kotlin.math.pow
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.Test

/**
 * W133 弹窗文字低对比度的**对比度复合数值判据**（探路件 §七·2，v2 裁决版）。
 *
 * ## 面板底色常量（单一真值，物理实测而非设计 token）
 *
 * 覆盖层（LiquidDialog 面板）在浅色主题下也渲染为恒深板——GlassColorScheme
 * onOverlay KDoc 实测亮度 **#59~#7F**（THICK 玻璃 + 内 scrim + 平台 dim）。
 * 本判据取两端为常量：
 *  - `PANEL_DEEP = #595959`（深端）：深墨错色在此最不可读 ⇒ 「错色必红」数值锚；
 *  - `PANEL_LIGHT = #7F7F7F`（浅端）：白族在此最弱 ⇒ 契约下限复核。
 *
 * ## 判据语义（一个行为一条）
 *
 *  1. 白族 overlay 文字在深端面板可读（onOverlay/onOverlayMuted ≥ 4.5，
 *     onOverlaySubtle ≥ 3.0 小字档）——证明「就地 current 读」的修复方向正确；
 *  2. 错色（浅色主题 onGlassMuted 深墨）在深端 < 3.0、在浅端 < 4.5——
 *     **两端都不达标**，证明 W133 截图的「正文糊」是必然而非偶发；
 *     任何人改亮 onGlassMuted 或改暗面板使错色「变可读」，本判据红（政策变更须显式）。
 *
 * 复合口径 = WCAG 2.x sRGB：文字 alpha 合成到面板底色后算对比度
 * （source-over：fg×α + bg×(1−α)）。色值一律引用 [lightGlassColorScheme] 字段
 * 不抄 hex（防双源，同 [GlassTintPairTest] 对 wallpaperMid 的纪律）；
 * 面板两常量是物理实测值（非 token），KDoc 记录来源，改动 = 显式政策变更。
 *
 * 变异必红：把断言阈值放宽到错色通过（如 4.5→3.0 用于错色）⇒ 判据 2 RED；
 * 把 onOverlayMuted 调暗 ⇒ 判据 1 RED。
 */
class OverlayContrastMathTest {

    /** 覆盖层面板亮度实测深端（GlassColorScheme onOverlay KDoc #59~#7F 下界）。 */
    private val panelDeep = Color(0xFF595959)

    /** 覆盖层面板亮度实测浅端（同上，上界）。 */
    private val panelLight = Color(0xFF7F7F7F)

    // ---- WCAG 2.x sRGB（与 GlassTintPairTest 同款测试侧纯函数）----

    private fun channel(v: Float): Float =
        if (v <= 0.03928f) v / 12.92f else ((v + 0.055f) / 1.055f).pow(2.4f)

    private fun luminance(c: Color): Float =
        0.2126f * channel(c.red) + 0.7152f * channel(c.green) + 0.0722f * channel(c.blue)

    private fun contrast(a: Color, b: Color): Float {
        val lighter = maxOf(luminance(a), luminance(b))
        val darker = minOf(luminance(a), luminance(b))
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    /** source-over 合成：文字色按自身 alpha 叠面板底色。 */
    private fun compositeOver(fg: Color, panel: Color): Color = Color(
        red = fg.red * fg.alpha + panel.red * (1f - fg.alpha),
        green = fg.green * fg.alpha + panel.green * (1f - fg.alpha),
        blue = fg.blue * fg.alpha + panel.blue * (1f - fg.alpha),
    )

    // ---- 判据 1：白族 overlay 文字在深端面板可读 ----

    @Test
    fun overlayWhiteFamilyIsReadableOnDeepPanel() {
        val light = lightGlassColorScheme()
        val onOverlay = compositeOver(light.onOverlay, panelDeep)
        val onOverlayMuted = compositeOver(light.onOverlayMuted, panelDeep)
        val onOverlaySubtle = compositeOver(light.onOverlaySubtle, panelDeep)
        assertTrue(
            contrast(onOverlay, panelDeep) >= 4.5f,
            "onOverlay（主文字白）复合对比度须 ≥4.5，实取 ${contrast(onOverlay, panelDeep)}",
        )
        assertTrue(
            contrast(onOverlayMuted, panelDeep) >= 4.5f,
            "onOverlayMuted（次级文字）复合对比度须 ≥4.5，实取 ${contrast(onOverlayMuted, panelDeep)}",
        )
        assertTrue(
            contrast(onOverlaySubtle, panelDeep) >= 3.0f,
            "onOverlaySubtle（小字档）复合对比度须 ≥3.0，实取 ${contrast(onOverlaySubtle, panelDeep)}",
        )
    }

    // ---- 判据 2：错色（浅色 onGlassMuted 深墨）在深面板两端都不可读 ----

    @Test
    fun wrongLightOnGlassMutedIsUnreadableOnDeepPanel() {
        val wrong = lightGlassColorScheme().onGlassMuted // 0xCC10121A 深墨（provider 外捕获所得）
        val atDeep = contrast(compositeOver(wrong, panelDeep), panelDeep)
        val atLight = contrast(compositeOver(wrong, panelLight), panelLight)
        assertTrue(
            atDeep < 3.0f,
            "错色 onGlassMuted 在深端面板对比度 $atDeep 应 <3.0（W133「正文糊」数值锚）——" +
                "若本条转绿 = 面板/文字色政策变更，须显式重审",
        )
        assertTrue(
            atLight < 4.5f,
            "错色 onGlassMuted 在浅端面板对比度 $atLight 应 <4.5（两端均不达 AA 正文）",
        )
    }

    // ---- 契约：asOverlayColors 幂等 + 只换 onGlass 三件套 ----

    @Test
    fun asOverlayColorsIsIdempotentAndSwapsOnlyOnGlassTriplet() {
        val light = lightGlassColorScheme()
        val overlaid = light.asOverlayColors()
        assertEquals(light.onOverlay, overlaid.onGlass, "onGlass → onOverlay")
        assertEquals(light.onOverlayMuted, overlaid.onGlassMuted, "onGlassMuted → onOverlayMuted")
        assertEquals(light.onOverlaySubtle, overlaid.onGlassSubtle, "onGlassSubtle → onOverlaySubtle")
        assertEquals(light.accent, overlaid.accent, "accent 不动（scrim/强调色零变化）")
        assertEquals(light.glassShadow, overlaid.glassShadow, "glassShadow 不动（scrim 复用同一字段）")
        // 幂等：对已覆盖化 scheme 再调一次结果不变（GlassColorScheme KDoc 契约）。
        assertEquals(overlaid, overlaid.asOverlayColors(), "asOverlayColors 必须幂等")
    }
}
