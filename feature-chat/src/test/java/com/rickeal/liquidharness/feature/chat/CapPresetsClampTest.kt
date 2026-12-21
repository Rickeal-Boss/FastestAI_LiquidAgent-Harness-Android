package com.rickeal.liquidharness.feature.chat

import com.rickeal.liquidharness.core.data.SettingsRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * W133（R1 P2-2）：CAP_PRESETS 六档与仓储钳制区间的行为判据（唯一数据源，不复制字面）。
 * 变异必红：任档改到 MAX 之外 ⇒ in/coerceIn 双红；删档 ⇒ size 红；乱序 ⇒ sorted 红。
 */
class CapPresetsClampTest {
    @Test
    fun allSixCapPresetsFitTheRepositoryClamp() {
        val min = SettingsRepository.MIN_MAX_CONTEXT_TOKENS
        val max = SettingsRepository.MAX_MAX_CONTEXT_TOKENS
        assertEquals(6, CAP_PRESETS.size, "六档（32K/128K/192K/256K/512K/1M）")
        assertEquals(CAP_PRESETS.sorted(), CAP_PRESETS, "档位必须升序")
        assertEquals(6, CAP_PRESETS.toSet().size, "档位不得重复")
        for (tier in CAP_PRESETS) {
            assertTrue(tier in min..max, "档位 $tier 落在 $min..$max 之外")
            assertEquals(tier, tier.coerceIn(min, max), "档位 $tier 会被仓储静默钳制")
        }
    }
}
