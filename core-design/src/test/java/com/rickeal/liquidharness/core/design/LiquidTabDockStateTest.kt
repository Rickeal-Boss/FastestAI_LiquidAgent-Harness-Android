package com.rickeal.liquidharness.core.design

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [LiquidTabDockState] 纯逻辑判据（W127 批2 / B 线 / ④）。
 *
 * 钉三件事：相位推导路径矩阵（收起⇒面板必经「展开中」、双向过渡无跳变）、
 * snap 路径（reduceMotion 直达 = 去掉动画而非放慢）、active 占用语义。
 * 弹簧手感（蛋形相位差 / 40ms 纵向先行 / 180ms 收回）属动画行为，JVM 无帧时钟
 * 不冒充，由宿主波的 ⑩ 接线真机判据负责。
 */
class LiquidTabDockStateTest {

    @Test
    fun dockPhaseSettledEndpoints() {
        assertEquals(TabDockPhase.Collapsed, dockPhase(expanded = false, progress = 0f))
        assertEquals(TabDockPhase.Expanded, dockPhase(expanded = true, progress = 1f))
        // 越界（弹簧过冲 / 负抖动）钳制到端点。
        assertEquals(TabDockPhase.Collapsed, dockPhase(expanded = false, progress = -0.2f))
        assertEquals(TabDockPhase.Expanded, dockPhase(expanded = true, progress = 1.5f))
    }

    @Test
    fun dockPhaseDirectJumpFromCollapsedToExpandedIsBlocked() {
        // 收起 ⇒ 面板：两端的判定条件（progress <= 0 vs >= 1）互斥 ⇒
        // 连续推进 progress 必然经过 (0,1) 区间 ⇒ 必经 Expanding。
        var sawExpanding = false
        var t = 0f
        while (t <= 1f) {
            val phase = dockPhase(expanded = true, progress = t)
            if (t in 0.001f..0.999f) {
                assertEquals("in-transit must be Expanding at t=$t", TabDockPhase.Expanding, phase)
                sawExpanding = true
            }
            t += 0.05f
        }
        assertTrue("sweep collapsed->expanded must pass Expanding", sawExpanding)
    }

    @Test
    fun dockPhaseCollapseSweepNeverHitsExpanded() {
        // 收起方向：目标非展开时，即使进度还停在 1（刚发起收起）也不是 Expanded。
        var t = 1f
        while (t >= 0f) {
            val phase = dockPhase(expanded = false, progress = t)
            assertTrue("collapse sweep must not report Expanded at t=$t", phase != TabDockPhase.Expanded)
            if (t <= 0f) break
            t -= 0.1f
            if (t < 0f) t = 0f
        }
        assertEquals(TabDockPhase.Collapsed, dockPhase(expanded = false, progress = 0f))
    }

    @Test
    fun expandedTargetAtZeroProgressIsExpandingNotCollapsed() {
        // 发起展开的第一拍（目标已翻、动画未走）：既不是收起也不是面板，是展开中。
        assertEquals(TabDockPhase.Expanding, dockPhase(expanded = true, progress = 0f))
    }

    @Test
    fun collapseJustStartedIsExpandingNotExpanded() {
        // 发起收起的第一拍（目标已翻、进度仍满）：过渡中，仍是 Expanding。
        assertEquals(TabDockPhase.Expanding, dockPhase(expanded = false, progress = 1f))
    }

    @Test
    fun initialStateIsCollapsed() = runBlocking {
        val state = LiquidTabDockState()
        assertFalse(state.expanded)
        assertEquals(0f, state.progress, 1e-6f)
        assertEquals(TabDockPhase.Collapsed, state.phase)
        assertFalse(state.active)
    }

    @Test
    fun snapExpandReachesExpandedWithoutTransit() = runBlocking {
        val state = LiquidTabDockState()
        // reduceMotion = 直达（无障碍：去掉动画，不是放慢）。
        state.setExpanded(true, reduceMotion = true)
        assertTrue(state.expanded)
        assertEquals(1f, state.axisY, 1e-6f)
        assertEquals(1f, state.axisX, 1e-6f)
        assertEquals(1f, state.progress, 1e-6f)
        assertEquals(TabDockPhase.Expanded, state.phase)
        assertTrue(state.active)
    }

    @Test
    fun snapCollapseReturnsToCollapsed() = runBlocking {
        val state = LiquidTabDockState()
        state.setExpanded(true, reduceMotion = true)
        state.setExpanded(false, reduceMotion = true)
        assertFalse(state.expanded)
        assertEquals(0f, state.progress, 1e-6f)
        assertEquals(TabDockPhase.Collapsed, state.phase)
        assertFalse(state.active)
    }

    @Test
    fun setExpandedIsIdempotentOnTarget() = runBlocking {
        val state = LiquidTabDockState()
        state.setExpanded(true, reduceMotion = true)
        state.setExpanded(true, reduceMotion = true)
        // 重复设目标态：目标与进度不变（叠加态写不回退）。
        assertTrue(state.expanded)
        assertEquals(1f, state.progress, 1e-6f)
        assertEquals(TabDockPhase.Expanded, state.phase)
    }
}
