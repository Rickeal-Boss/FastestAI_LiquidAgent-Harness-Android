package com.rickeal.liquidharness.core.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.liquid.shadow.Shadow
import com.rickeal.liquidharness.core.design.liquid.shadow.ShadowHalo
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.Test

/**
 * W132 柔光波双层光的**纯函数判据**（探路件 §八·2）：
 *
 *  1. **双层分档**：`glowShadow` 档位 × 主题 × tint 返回的 [Shadow] 的
 *     contact（radius/color/offset/alpha）与 [ShadowHalo]（radius/color/alpha/offset）
 *     精确值；负控 = halo == null 必红（单层旧影回归）；
 *  2. **色相规则**（裁决 ⑦）：tint == null ⇒ halo.color == accent（浅 #2B6BFF /
 *     深 #6E9BFF）；染色件 halo 保留自身色相；负控 = 三色同值 ⇒ 红；
 *  3. **层级单调/封顶**：contact r 与 halo r 档位非降、halo ≤ 通用 16dp /
 *     Dialog 20dp；负控 = 全档同值 ⇒ 红；
 *  5. **静态/禁用**：intensity=0 ⇒ 全 α 归零；intensity=0.6（禁用）⇒ α 降档；
 *  6. **空扫保护**：tint 枚举 3 角色、双主题各 1。
 */
class GlassGlowTest {

    // ---- 档位精确值（探路件 §6.1 起步值；改表须同步本钉值与探路件）----

    @Test
    fun regularTierDualLayerPinnedValues() {
        val colors = lightGlassColorScheme()
        val shadow = glowShadow(GlassGlowTier.REGULAR, colors, tint = null, intensity = 1f)
        assertEquals(3.dp, shadow.radius, "REGULAR contact r = 3dp")
        assertEquals(0.dp, shadow.offset.x, "REGULAR contact offsetX = 0")
        assertEquals(1.5f.dp, shadow.offset.y, "REGULAR contact offsetY = 1.5dp")
        assertEquals(GLOW_CONTACT_LIGHT, shadow.color.copy(alpha = 1f), "接触影色 = 冷深蓝黑")
        // Color 内部 8bit 量化（0.22f→56/255=0.2196），Float 相等须容差。
        assertEquals(0.22f, shadow.color.alpha, 0.005f, "REGULAR 浅色 contact α = 0.22")
        val halo = assertNotNull(shadow.halo, "双层光：halo 必须存在（单层旧影回归 ⇒ 本条红）")
        assertEquals(8.dp, halo.radius, "REGULAR halo r = 8dp")
        assertEquals(4.dp, halo.offset.y, "REGULAR halo offsetY = 4dp")
        assertEquals(colors.accent, halo.color.copy(alpha = 1f), "中性件 halo 色 = accent 蓝（裁决 ⑦）")
        assertEquals(0.24f, halo.alpha, 0.005f, "REGULAR 浅色中性 halo α = 0.24（乘数字段）")
    }

    @Test
    fun dialogTierHaloCappedAt20dp() {
        val shadow = glassDialogShadow(darkGlassColorScheme(), intensity = 1f)
        val halo = assertNotNull(shadow.halo, "弹窗双层光 halo 必须存在")
        assertEquals(20.dp, halo.radius, "弹窗 halo 封顶 20dp（Dialog 左右 20dp 边距）")
        assertEquals(8.dp, shadow.radius, "弹窗 contact r = 8dp")
    }

    @Test
    fun tierTableMatchesAdjudicatedParameters() {
        // 档位表钉值（§6.1）：每档 (contactR, haloR) 对；改表 = 显式政策变更。
        val expected = mapOf(
            GlassGlowTier.COMPACT to (2.dp to 6.dp),
            GlassGlowTier.REGULAR to (3.dp to 8.dp),
            GlassGlowTier.RAISED to (4.dp to 12.dp),
            GlassGlowTier.CARD to (4.dp to 12.dp),
            GlassGlowTier.BUBBLE to (3.dp to 10.dp),
            GlassGlowTier.PANEL to (3.dp to 12.dp),
            GlassGlowTier.SEGMENT to (2.dp to 8.dp),
            GlassGlowTier.DIALOG to (8.dp to 20.dp),
        )
        for ((tier, radii) in expected) {
            assertEquals(radii.first, tier.contactRadius, "$tier contactR")
            assertEquals(radii.second, tier.haloRadius, "$tier haloR")
        }
    }

    // ---- 层级单调与封顶 ----

    @Test
    fun haloRadiiMonotonicWithinGeneralTiersAndCapped() {
        // 主档链（视觉层级 compact→regular→raised）halo 非降；全档 ≤16dp 封顶、
        // DIALOG 单独 ≤20dp。档位表按视觉层级设计、非全序（CARD 12 → BUBBLE 10
        // 是有意的「大面积调低一档」），故只对主档链断言单调。
        val chain = listOf(GlassGlowTier.COMPACT, GlassGlowTier.REGULAR, GlassGlowTier.RAISED)
        var prev = 0.dp
        for (tier in chain) {
            assertTrue(tier.haloRadius >= prev, "主档链 halo 半径非降（$tier）")
            assertTrue(tier.haloRadius <= 16.dp, "通用档 halo ≤16dp 封顶（$tier）")
            prev = tier.haloRadius
        }
        for (tier in GlassGlowTier.entries) {
            val cap = if (tier == GlassGlowTier.DIALOG) 20.dp else 16.dp
            assertTrue(tier.haloRadius <= cap, "halo 封顶（$tier ≤ ${cap}）")
        }
    }

    @Test
    fun allTiersAreDistinctForRatchet() {
        // 负控：全档同值 ⇒ 档位表退化为单层 ⇒ 本条红（棘轮防呆）。
        val radii = GlassGlowTier.entries.map { it.haloRadius }.toSet()
        assertTrue(radii.size >= 4, "档位表须至少 4 个不同 halo 半径（现 ${radii.size}）")
    }

    // ---- 色相规则（裁决 ⑦）----

    @Test
    fun neutralHaloUsesAccentPerTheme() {
        val light = lightGlassColorScheme()
        val dark = darkGlassColorScheme()
        assertEquals(
            light.accent,
            glowShadow(GlassGlowTier.REGULAR, light, tint = null, intensity = 1f)
                .halo!!.color.copy(alpha = 1f),
            "浅色中性件 halo = 浅 accent #2B6BFF",
        )
        assertEquals(
            dark.accent,
            glowShadow(GlassGlowTier.REGULAR, dark, tint = null, intensity = 1f)
                .halo!!.color.copy(alpha = 1f),
            "深色中性件 halo = 深 accent #6E9BFF",
        )
    }

    @Test
    fun tintedHaloKeepsOwnHue() {
        val colors = lightGlassColorScheme()
        for (tint in listOf(Color(0xFFD98314), Color(0xFFB42A2A))) {
            assertEquals(
                tint,
                glowShadow(GlassGlowTier.REGULAR, colors, tint = tint, intensity = 1f)
                    .halo!!.color.copy(alpha = 1f),
                "染色件 halo 保留自身色相（tint=$tint）",
            )
        }
    }

    @Test
    fun tintedHaloBoostStrictlyStrongerThanNeutral() {
        // 染色 halo α 加成（探路件 §6.1 tinted 列）：同档染色 > 中性。
        val colors = lightGlassColorScheme()
        val neutral = glowShadow(GlassGlowTier.REGULAR, colors, tint = null, intensity = 1f).halo!!
        val tinted = glowShadow(GlassGlowTier.REGULAR, colors, tint = Color(0xFFB42A2A), intensity = 1f).halo!!
        assertTrue(tinted.alpha > neutral.alpha, "染色件 halo α 须高于中性件（boost > 0）")
    }

    // ---- 静态/禁用（裁决 ⑧ + 禁用 0.6）----

    @Test
    fun zeroIntensityKillsBothLayers() {
        val shadow = glowShadow(GlassGlowTier.REGULAR, lightGlassColorScheme(), tint = null, intensity = 0f)
        assertEquals(0f, shadow.color.alpha, "intensity=0 ⇒ contact α 归零")
        assertEquals(0f, shadow.halo!!.alpha, "intensity=0 ⇒ halo α 归零（乘数字段）")
    }

    @Test
    fun disabledIntensityScalesBothLayersDown() {
        val enabled = glowShadow(GlassGlowTier.REGULAR, lightGlassColorScheme(), tint = null, intensity = 1f)
        val disabled = glowShadow(GlassGlowTier.REGULAR, lightGlassColorScheme(), tint = null, intensity = 0.6f)
        assertTrue(disabled.color.alpha < enabled.color.alpha, "禁用 contact α 降档")
        assertTrue(disabled.halo!!.alpha < enabled.halo!!.alpha, "禁用 halo α 降档（乘数字段）")
    }

    // ---- 通透渐变 helper（裁决 ⑥）----

    @Test
    fun tintLightenDarkenShiftEightPercent() {
        val tint = Color(0xFF1D4ED8)
        val lightened = tintLighten(tint)
        val darkened = tintDarken(tint)
        assertTrue(lightened.red > tint.red && lightened.green > tint.green && lightened.blue > tint.blue,
            "顶色向白拉 8%（三通道不降）")
        assertTrue(darkened.red < tint.red && darkened.green < tint.green && darkened.blue < tint.blue,
            "底色向黑压 8%（三通道不升）")
        assertEquals(1f, lightened.alpha, "渐变 helper 只动 RGB，α 由调用方按 0.88 填")
    }

    // ---- 空扫保护 ----

    @Test
    fun glassTintHasExactlyThreeRoles() {
        assertEquals(3, GlassTint.entries.size, "GlassTint 恰 3 角色（蓝/橙/红，无绿色——裁决 ⑤）")
    }

    // ---- 材质 → 档位映射 + CARD/BUBBLE 接线（W133 P2）----

    @Test
    fun glassShadowMapsAllFiveMaterialsToTheirTier() {
        val colors = lightGlassColorScheme()
        val expected = mapOf(
            GlassMaterial.ULTRA_THIN to GlassGlowTier.COMPACT,
            GlassMaterial.THIN to GlassGlowTier.REGULAR,
            GlassMaterial.REGULAR to GlassGlowTier.REGULAR,
            GlassMaterial.THICK to GlassGlowTier.RAISED,
            GlassMaterial.OPAQUE to GlassGlowTier.RAISED,
        )
        for ((material, tier) in expected) {
            val spec = GlassMaterials.of(material)
            assertEquals(tier, glowTierFor(spec, null), "$material → $tier")
            val viaSpec = glassShadow(spec, colors, tint = null, intensity = 1f)
            val viaTier = glowShadow(tier, colors, tint = null, intensity = 1f)
            assertEquals(viaTier.radius, viaSpec.radius, "$material contact radius")
            assertEquals(viaTier.halo!!.radius, viaSpec.halo!!.radius, "$material halo radius")
            assertEquals(viaTier.halo!!.alpha, viaSpec.halo!!.alpha, 0.0001f, "$material halo alpha")
        }
        // 显式档位覆盖（CARD/BUBBLE）优先于材质映射。
        val regular = GlassMaterials.of(GlassMaterial.REGULAR)
        assertEquals(GlassGlowTier.CARD, glowTierFor(regular, GlassGlowTier.CARD))
        assertEquals(GlassGlowTier.BUBBLE, glowTierFor(regular, GlassGlowTier.BUBBLE))
        assertEquals(
            glowShadow(GlassGlowTier.CARD, colors, null, 1f).halo!!.radius,
            glassShadow(regular, colors, null, 1f, tier = GlassGlowTier.CARD).halo!!.radius,
            "显式 CARD 覆盖生效",
        )
    }

    @Test
    fun cardAndBubbleTiersAreConsumed() {
        val source = listOf(
            File("src/main/java/com/rickeal/liquidharness/core/design/GlassSurface.kt"),
            File("core-design/src/main/java/com/rickeal/liquidharness/core/design/GlassSurface.kt"),
        ).firstOrNull { it.isFile }?.readText()
        val text = assertNotNull(source, "GlassSurface.kt 源码不可达——本钉子不得静默跳过")
        assertEquals(1, text.split("glowTier = GlassGlowTier.CARD").size - 1, "GlassCard 必须消费 CARD 档")
        assertEquals(1, text.split("glowTier = GlassGlowTier.BUBBLE").size - 1, "GlassBubble 必须消费 BUBBLE 档")
        assertTrue(text.contains("glowTier: GlassGlowTier? = null"), "LiquidGlassSurface 须暴露 glowTier 形参")
        assertTrue(text.contains("glowTier = glowTier"), "LiquidGlassSurface 须把 glowTier 透传给 liquidGlass")
    }
}
