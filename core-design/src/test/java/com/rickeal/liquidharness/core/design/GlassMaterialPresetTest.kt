package com.rickeal.liquidharness.core.design

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [GlassMaterialPreset] 表驱动判据（W128 P3-2 补课）：三档乘算因子 / `fromStorage` 回落 /
 * `GlassMaterials.of()` 乘算与 coerce 区间（原零 JVM 判据，只靠真机截图）。
 */
class GlassMaterialPresetTest {

    @Test
    fun balancedIsIdentityAndRestoresOverride() {
        try {
            GlassPresetOverride.apply(GlassMaterialPreset.BALANCED)
            assertEquals(GlassMaterials.Thick, GlassMaterials.of(GlassMaterial.THICK))
            assertEquals(GlassMaterials.Regular, GlassMaterials.of(GlassMaterial.REGULAR))
        } finally {
            GlassPresetOverride.apply(GlassMaterialPreset.BALANCED)
        }
    }

    @Test
    fun presetFactorsScaleAlphaMonotonically() {
        assertTrue(GlassMaterialPreset.TRANSLUCENT.alphaK < GlassMaterialPreset.BALANCED.alphaK)
        assertTrue(GlassMaterialPreset.RICH.alphaK > GlassMaterialPreset.BALANCED.alphaK)
        assertTrue(GlassMaterialPreset.TRANSLUCENT.blurK < GlassMaterialPreset.BALANCED.blurK)
        assertTrue(GlassMaterialPreset.RICH.blurK > GlassMaterialPreset.BALANCED.blurK)
    }

    @Test
    fun ofAppliesPresetFactorsWithinCoercedBounds() {
        try {
            for (preset in GlassMaterialPreset.entries) {
                GlassPresetOverride.apply(preset)
                for (material in GlassMaterial.entries) {
                    val spec = GlassMaterials.of(material)
                    assertTrue("alpha in 0.05..0.92", spec.backgroundAlpha in 0.05f..0.93f)
                    assertTrue("blur in 1..24dp", spec.blurRadius.value in 1f..24f)
                    assertTrue("refraction in 8..64dp", spec.refractionAmount.value in 8f..64f)
                    assertTrue("border in 0.1..1", spec.borderAlpha in 0.1f..1f)
                }
                // 乘算真的发生：同材质对比 BALANCED 基线。
                GlassPresetOverride.apply(GlassMaterialPreset.BALANCED)
                val base = GlassMaterials.of(GlassMaterial.THICK)
                GlassPresetOverride.apply(preset)
                val scaled = GlassMaterials.of(GlassMaterial.THICK)
                if (preset == GlassMaterialPreset.BALANCED) {
                    assertEquals(base, scaled)
                } else {
                    assertTrue("${preset.name} must alter spec", base != scaled)
                }
            }
        } finally {
            GlassPresetOverride.apply(GlassMaterialPreset.BALANCED)
        }
    }

    @Test
    fun fromStorageFallsBackToBalanced() {
        assertEquals(GlassMaterialPreset.BALANCED, GlassMaterialPreset.fromStorage(null))
        assertEquals(GlassMaterialPreset.BALANCED, GlassMaterialPreset.fromStorage("bogus"))
        assertEquals(GlassMaterialPreset.RICH, GlassMaterialPreset.fromStorage("RICH"))
        assertEquals(GlassMaterialPreset.TRANSLUCENT, GlassMaterialPreset.fromStorage("TRANSLUCENT"))
    }
}
