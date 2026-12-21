package com.rickeal.liquidharness.core.design

import androidx.compose.animation.core.Spring
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * TabGlide 慢速胶囊规格判据（W130/E R2）—— 钉死临界阻尼 + 慢档域 + 与 TabSwitch 的分工。
 *
 * **为什么需要这组钉子**：TabGlide 是对 Wave 6（2026-09-24 真机修正）决议的**反转** ——
 * Wave 6 把胶囊弹簧改快（临界 1000f ≈120ms）是因为当时页转场只有 260ms 快放；
 * W130 把页转场放慢到 1:1 整页平移 400ms 后，慢胶囊（≈320ms）与慢页同窗滑行成为
 * 新的正确次序。反转本身有回归风险（有人「修复」时会拿 Wave 6 的判据改回去），
 * 必须把**分工结构**钉住：TabGlide 慢、TabSwitch 快、两者并存而非替换。
 *
 * 变异自证：
 * - 把 TabGlide stiffness 改成 1000f（退回 TabSwitch 档）⇒ `tabGlideIsSlowDomain` 红；
 * - 把 TabGlide dampingRatio 改成 0.8f（欠阻尼）⇒ `tabGlideIsCriticallyDamped` 红；
 * - 把 TabSwitch stiffness 改成 400f（Wave 6 前的慢档）⇒ `tabSwitchKeepsWaveSixFastSpec` 红。
 *
 * 判别力边界（如实声明）：本件钉的是**规格参数**，不证「胶囊滑行真的被眼睛看见」——
 * 收敛时长（≈320ms）是 ω/ζ 推算，观感属真机面（merge 会话主批行使，本波不做真机）。
 */
class LiquidMotionTabGlideTest {

    @Test
    fun tabGlideIsCriticallyDamped() {
        // Wave 6 病理②「漂移越界」的防线：欠阻尼过冲在快连点下会冲出玻璃条两端。
        // 临界阻尼 = 再慢也无过冲（LiquidTabLayers 另有 coerceIn 防御层）。
        assertEquals(
            "TabGlide 必须临界阻尼（ζ=1，无过冲）",
            Spring.DampingRatioNoBouncy,
            LiquidMotion.TabGlide.dampingRatio,
            0f,
        )
    }

    @Test
    fun tabGlideIsSlowDomain() {
        // 慢档域：严格慢于 TabSwitch 快档（与 400ms 慢平移同窗），且落在慢扫域（≤300f）。
        assertTrue(
            "TabGlide 必须严格慢于 TabSwitch（同窗慢放的前提）",
            LiquidMotion.TabGlide.stiffness < LiquidMotion.TabSwitch.stiffness,
        )
        assertEquals("TabGlide stiffness = 150f（≈320ms 收敛）", 150f, LiquidMotion.TabGlide.stiffness, 0f)
    }

    @Test
    fun tabSwitchKeepsWaveSixFastSpec() {
        // Wave 6 决议在快档路径上**不变**：页内控件（GlassSegmented 等）与拖动松手
        // 仍走临界快弹簧。TabSwitch 被改慢 ⇒ 页内选中反馈迟滞，本条必红。
        assertEquals(
            "TabSwitch 保持 Wave 6 快档 1000f（≈120ms）",
            1000f,
            LiquidMotion.TabSwitch.stiffness,
            0f,
        )
        assertEquals(
            "TabSwitch 保持临界阻尼",
            Spring.DampingRatioNoBouncy,
            LiquidMotion.TabSwitch.dampingRatio,
            0f,
        )
    }

    @Test
    fun glideAndSwitchAreDistinctSpecsNotReplacement() {
        // 反转的形态保证：TabGlide 是**新增**规格，不是把 TabSwitch 改慢（GlassSegmented
        // 等页内控件不连坐）。两者作为对象必须可区分。
        assertFalse(
            "TabGlide 与 TabSwitch 必须是两份不同规格（并存而非替换）",
            LiquidMotion.TabGlide == LiquidMotion.TabSwitch,
        )
        // floatSpring 接线：工厂必须原样透传 TabGlide 参数（断簧/换簧即断滑行）。
        val spring = LiquidMotion.floatSpring(LiquidMotion.TabGlide)
        assertEquals("floatSpring(TabGlide) 透传临界阻尼", LiquidMotion.TabGlide.dampingRatio, spring.dampingRatio, 0f)
        assertEquals("floatSpring(TabGlide) 透传 stiffness", LiquidMotion.TabGlide.stiffness, spring.stiffness, 0f)
    }
}
