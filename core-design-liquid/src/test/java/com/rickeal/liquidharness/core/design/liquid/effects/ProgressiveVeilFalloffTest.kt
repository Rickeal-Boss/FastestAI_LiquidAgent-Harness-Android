package com.rickeal.liquidharness.core.design.liquid.effects

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [ProgressiveVeilDefaults.FalloffCurve] 表驱动判据（W126 批E / W125 外审 P2-2）。
 *
 * 钉三件事：端点值（贴条=1 / 远端=0，远端非 0 会留硬边）、两端斜率（smoothstep
 * 端点斜率为 0 =「无可见起止硬边」的依据）、9 采样单调性（mask 渐变不能回折）。
 * 绘制合成形态（DstIn + saveLayer）由真机像素判据负责，本类不冒充。
 */
class ProgressiveVeilFalloffTest {

    private val falloff = ProgressiveVeilDefaults.FalloffCurve

    @Test
    fun endpointsAreOneAndZero() {
        assertEquals(1f, falloff(0f), 1e-6f)
        assertEquals(0f, falloff(1f), 1e-6f)
    }

    @Test
    fun endpointSlopesAreZero() {
        // smoothstep 两端斜率 = 0：线性渐变归零处斜率突变换来的「带子下缘」观感被消除。
        val eps = 1e-3f
        val slopeAtStart = (falloff(eps) - falloff(0f)) / eps
        val slopeAtEnd = (falloff(1f) - falloff(1f - eps)) / eps
        assertTrue("start slope must be ~0", slopeAtStart < 0.05f)
        assertTrue("end slope must be ~0", slopeAtEnd < 0.05f)
    }

    @Test
    fun midpointIsHalf() {
        // smoothstep(0.5) = 0.5（三次曲线的中点对称性）。
        assertEquals(0.5f, falloff(0.5f), 1e-4f)
    }

    @Test
    fun nineSamplesAreMonotonicNonIncreasing() {
        // ProgressiveVeil 的 9 采样 mask（i/8f）：强度从贴条到远端单调不增，回折 = 带内出现亮暗条纹。
        var prev = falloff(0f)
        for (i in 1..8) {
            val cur = falloff(i / 8f)
            assertTrue("falloff must be non-increasing at i=$i", cur <= prev + 1e-6f)
            prev = cur
        }
    }

    @Test
    fun outOfRangeInputIsClamped() {
        // coerceIn(0,1)：采样越界不产生负强度或 >1 的过冲。
        assertEquals(1f, falloff(-0.5f), 1e-6f)
        assertEquals(0f, falloff(1.5f), 1e-6f)
    }
}
