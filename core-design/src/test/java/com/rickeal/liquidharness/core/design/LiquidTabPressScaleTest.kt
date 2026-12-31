package com.rickeal.liquidharness.core.design

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W217：底栏页签按压放大的纯逻辑与结构判据。
 *
 * 真机复现：按压时内容被放大 ~1.67×（1.2 × 78/56）越出坞带被裁；
 * 裁决采用「只放大内容、不放大胶囊外壳」——内容缩放钳到 [TabContentPressScaleMax]，
 * 胶囊层不再乘弹簧 scale，几何预算保证内容柱不超过胶囊高。
 */
class LiquidTabPressScaleTest {

    /**
     * 纯函数：W217 收紧后内容缩放恒 1f（按压内容不放大：1.2 实测仍被胶囊按压 lens
     * 顶到 56dp 胶囊边缘裁切）；registered=false 同值。
     * 变异自证：把上限 [TabContentPressScaleMax] 改回 1.25 ⇒ 1.2f 断言红。
     * 注：目标值 [TabContentPressScale] 由 contentPressScaleConstantsStayWithinMax 钉；
     * registered 分支在 Max=1.0 现值下与 registered=true 同值（判别力仅在 Max>1 时生效）。
     */
    @Test
    fun tabContentPressScaleClampsAndRespectsRegistration() {
        assertEquals(1f, tabContentPressScale(0f, registered = true), 1e-4f)
        assertEquals(1f, tabContentPressScale(1f, registered = true), 1e-4f)
        assertEquals("W217：按压内容不放大", 1f, tabContentPressScale(1.2f, registered = true), 1e-4f)
        assertEquals("弹簧过冲必须钳到 1f", 1f, tabContentPressScale(1.5f, registered = true), 1e-4f)
        assertEquals("低于 1 的值不得缩回去", 1f, tabContentPressScale(0.5f, registered = true), 1e-4f)
        assertEquals(
            "未选中格恒 1f（2026-09-26 裁定）",
            1f,
            tabContentPressScale(1.25f, registered = false),
            1e-4f,
        )
    }

    /**
     * 常量约束：W217 按压内容缩放关闭（目标 = 上限 = 1.0）。
     * 变异自证：把目标或上限改回 1.2/1.25 ⇒ 本条红。
     */
    @Test
    fun contentPressScaleConstantsStayWithinMax() {
        assertEquals(1f, TabContentPressScale, 1e-4f)
        assertEquals(1f, TabContentPressScaleMax, 1e-4f)
        assertTrue(
            "目标缩放不得超过上限",
            TabContentPressScale <= TabContentPressScaleMax,
        )
    }

    /**
     * 几何预算：内容柱（含缩放上限）不得超过胶囊高（1.0 × 40 = 40 ≤ 56）。
     */
    @Test
    fun contentPressScaleGeometryFitsCapsuleHeight() {
        val scaled = TabContentPressScaleMax * TabContentNaturalHeight.value
        assertTrue(
            "内容柱放大后 $scaled dp 不得超过胶囊高 ${TabCapsuleHeight.value} dp",
            scaled <= TabCapsuleHeight.value,
        )
    }

    /**
     * 源码钉：宿主按压缩放取常量；面板/回显行走 tabContentPressScale；胶囊层不再乘弹簧 scale。
     * 变异自证：改回 pressedScale = TabPressedHeight.value / ... 或加回 scaleX = dampedDragAnimation.scaleX ⇒ 本条红。
     */
    @Test
    fun pressScaleWiringUsesContentScaleNotCapsuleScale() {
        val host = readSource(
            "src/main/java/com/rickeal/liquidharness/core/design/LiquidTabDragHost.kt",
        )
        assertTrue(
            "宿主 pressedScale 必须取 TabContentPressScale",
            host.contains("pressedScale = TabContentPressScale"),
        )
        assertFalse("TabPressedHeight 已删，不得再出现", host.contains("TabPressedHeight"))

        val layers = readSource(
            "src/main/java/com/rickeal/liquidharness/core/design/LiquidTabLayers.kt",
        )
        assertTrue("面板/回显行必须走 tabContentPressScale", layers.contains("tabContentPressScale("))
        assertFalse(
            "胶囊层不得再乘弹簧 scaleX",
            layers.contains("scaleX = dampedDragAnimation.scaleX"),
        )
        assertFalse(
            "胶囊层不得再乘弹簧 scaleY",
            layers.contains("scaleY = dampedDragAnimation.scaleY"),
        )
    }

    /**
     * Gradle 单测工作目录 = 模块目录；IDE 里可能是仓库根 —— 两个候选都试。
     */
    private fun readSource(relative: String): String {
        val candidates = listOf(File(relative), File("core-design/$relative"))
        val source = candidates.firstOrNull { it.isFile }?.readText()
        assertNotNull(
            source,
            "$relative 源码不可达（已试 ${candidates.joinToString { it.path }}）——" +
                "本钉子必须能读到源码，不得静默跳过",
        )
        return source!!
    }
}
