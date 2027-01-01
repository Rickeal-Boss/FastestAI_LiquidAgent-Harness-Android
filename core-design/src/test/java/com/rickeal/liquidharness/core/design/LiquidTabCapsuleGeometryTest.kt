package com.rickeal.liquidharness.core.design

import java.io.File
import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W218：底栏胶囊「坞盒 = 硬边界」几何判据 + 折射内容静态的结构钉。
 *
 * 真机复现（6db6858）：① 回显内容被胶囊带着走（LayerBackdrop 坐标只在布局回调刷新，胶囊靠
 * graphicsLayer.translationX 位移）⇒ 拖到邻格仍显示原页签；② 面板按压外扩 16dp；③ 胶囊速度拉伸
 * 无约束（56→67dp 越出坞条、端格越出槽宽）。本类把①②③的修法钉成可必红的判据。
 */
class LiquidTabCapsuleGeometryTest {

    /** 360dp 宽屏、2 格：格宽 (332 − 8) / 2 = 162dp = 486px（3x）；TabPad = 4dp = 12px。 */
    private val tabW = 486f
    private val pad = 12f

    /** 位移换算：LTR 正向、RTL 沿「层宽 − (v+1)×格宽」原式；两端点与渲染值线性一致。 */
    @Test
    fun translationFollowsRenderValueBothDirections() {
        assertEquals(0f, tabCapsuleTranslationX(0f, tabW, isLtr = true, layerWidthPx = tabW), 1e-3f)
        assertEquals(tabW, tabCapsuleTranslationX(1f, tabW, isLtr = true, layerWidthPx = tabW), 1e-3f)
        assertEquals(tabW / 2f, tabCapsuleTranslationX(0.5f, tabW, isLtr = true, layerWidthPx = tabW), 1e-3f)
        assertEquals(0f, tabCapsuleTranslationX(0f, tabW, isLtr = false, layerWidthPx = tabW), 1e-3f)
        assertEquals(-tabW, tabCapsuleTranslationX(1f, tabW, isLtr = false, layerWidthPx = tabW), 1e-3f)
    }

    /**
     * 按压外壳缩放的几何预算：横向两端增量 ≤ TabPad（任何弹簧值），纵向 56dp × 值 ≤ 64dp。
     * 变异自证：把横向 coerce 上限 padPx 放宽 / 纵向下界改 0.95 ⇒ 红。
     */
    @Test
    fun pressScaleStaysInsideDockGeometry() {
        assertEquals("未按压恒 1f", 1f, tabCapsulePressScaleX(1f, tabW, pad), 1e-4f)
        assertEquals("低于 1 的弹簧值不得缩回去", 1f, tabCapsulePressScaleX(0.8f, tabW, pad), 1e-4f)
        for (spring in listOf(1.02f, 1.08f, 1.2f, 1.5f)) {
            val sx = tabCapsulePressScaleX(spring, tabW, pad)
            assertTrue("spring=$spring 横向增量 ${(sx - 1f) * tabW}px 不得超过 TabPad", (sx - 1f) * tabW <= pad + 1e-2f)
            val sy = tabCapsulePressScaleY(spring)
            assertTrue("spring=$spring 纵向 ${TabCapsuleHeight * sy} 不得超过坞条高", TabCapsuleHeight * sy <= TabBarHeight)
        }
        assertEquals("格宽非正时退化为 1f（防 NaN）", 1f, tabCapsulePressScaleX(1.2f, 0f, pad), 1e-4f)
        assertTrue("常量本身必须在纵向预算内", TabCapsuleHeight * TabCapsulePressScale < TabBarHeight)
    }

    /**
     * 速度拉伸的硬边界：任意端格/中段 × 正反速度，横向 ≤ 1 + 2·free/格宽、纵向 ≤ 坞高/胶囊高；
     * 中段仍保留上游 1.25 的拉伸上限（反馈没被关掉）。
     * 变异自证：去掉 coerceAtMost(ceiling) ⇒ 端格断言红。
     */
    @Test
    fun velocityStretchNeverLeavesPanelOrBar() {
        for (v in listOf(0f, 0.25f, 0.5f, 1f)) {
            for (vel in listOf(-40f, -10f, 0f, 10f, 40f)) {
                val sx = tabCapsuleScaleX(1.08f, vel, v, tabsCount = 2, tabWidthPx = tabW, padPx = pad)
                val free = pad + minOf(v, 1f - v) * tabW
                assertTrue("sx=$sx v=$v vel=$vel 越出面板内缘", sx <= 1f + 2f * free / tabW + 1e-3f)
                assertTrue("sx=$sx 压扁下限", sx >= 0.8f)
                val sy = tabCapsuleScaleY(1.08f, vel)
                assertTrue("sy=$sy vel=$vel 越出坞条", TabCapsuleHeight * sy <= TabBarHeight)
            }
        }
        assertEquals("中段拉伸上限沿用上游", 1.25f, tabCapsuleScaleX(1f, 40f, 0.5f, 2, tabW, pad), 1e-3f)
        assertEquals("端格拉伸只许吃掉 TabPad", 1f + 2f * pad / tabW, tabCapsuleScaleX(1f, 40f, 0f, 2, tabW, pad), 1e-3f)
    }

    /**
     * 结构钉（LiquidTabLayers.kt）：回显层按实时位移手工对位（静态折射）；面板按压外扩已删；
     * 胶囊位移进 observed 面（effects 内首个读）；胶囊 lens 位移量不再 ≥ 内容边距 8dp。
     * W219：对位起点纯函数化（生产必调 tabEchoLayoutX）+ 中心枢轴字面 + scale→translate 顺序钉。
     * 变异自证：删 translate 行 / pivot 改 Offset.Zero / 交换 scale-translate 顺序 / layoutX 改回
     * 内联分支 / 加回 16dp 面板放大 / 删 effects 内 value 读 / 位移量改回 14dp ⇒ 红。
     */
    @Test
    fun staticEchoAndPanelContainmentSourcePins() {
        val layers = readSource("src/main/java/com/rickeal/liquidharness/core/design/LiquidTabLayers.kt")
        assertTrue("回显层必须按实时位移对位", layers.contains("translate(left = -(layoutX + tx))"))
        assertTrue("回显层必须直接画录制层", layers.contains("drawLayer(layer)"))
        assertFalse("面板按压外扩（1 + 16dp/宽）必须已删", layers.contains("16f.dp.toPx() / size.width"))
        assertTrue(
            "胶囊位移必须进 observed 面触发背景重录",
            Regex("""effects = \{\s*(?://[^\n]*\n\s*)*dampedDragAnimation\.value""").containsMatchIn(layers),
        )
        assertTrue("胶囊 lens 位移量 6dp", layers.contains("refractionAmount = 6f.dp.toPx() * progress * refractionK"))
        assertFalse("胶囊 lens 位移量不得回到 14dp", layers.contains("refractionAmount = 14f.dp.toPx()"))
        // 冻结窗：胶囊必须逐帧重录（拖动全程每帧都是布局位移，不关冻结 = 全程贴拖动前的旧层）。
        assertTrue("胶囊必须关闭滚动冻结窗", layers.contains("freezeBackdrop = false"))
        // W219：对位链纯函数化 —— 生产必须真调 tabEchoLayoutX（改回内联分支 = 钉红）。
        assertTrue("回显布局起点必须走 tabEchoLayoutX 纯函数", layers.contains("val layoutX = tabEchoLayoutX("))
        assertTrue(
            "中心枢轴字面不得改（改 Offset.Zero = 逆变换失配）",
            layers.contains("pivot = Offset(width / 2f, height / 2f)"),
        )
        assertTrue(
            "变换顺序必须先 scale 后 translate（交换 = 恒等式破）",
            layers.indexOf("scale(") in 0 until layers.indexOf("translate("),
        )
        val modifier = readSource(
            "../core-design-liquid/src/main/java/com/rickeal/liquidharness/core/design/liquid/DrawBackdropModifier.kt",
        )
        assertTrue(
            "DrawBackdropNode 必须把 freezeBackdrop 并入冻结判定",
            modifier.contains("val frozen = mustRecord && shouldFreezeBackdropRecord(") &&
                modifier.contains("freezeEnabled = freezeBackdrop,"),
        )
    }

    /**
     * W219：回显对位恒等式 —— `tabShellForwardX(tabEchoInverseX(x)) == x`（纵向同断言）。
     * 绘制侧的「scale 中心枢轴 + translate」与外壳正向变换互逆：回显内容落在与录制时相同的
     * wrapper 坐标上（不被胶囊带着走）。样本域取生产域：回显层坐标 ∈ [0, T]、tx 走真实换算式。
     * 变异自证：tabEchoInverseX 去掉 /sx ⇒ 红。
     */
    @Test
    fun echoInverseCancelsShellForwardTransform() {
        val density = 3f
        fun px(dpV: Float) = dpV * density
        val containerW = px(360f)
        val capsuleH = px(56f)
        val layoutY = px(4f) // 坞条内胶囊纵向起点：(64 − 56)/2
        val rng = Random(2190219L)
        var samples = 0
        for (tabDp in floatArrayOf(64.8f, 108f, 162f, 360f)) {
            val t = px(tabDp)
            for (isLtr in booleanArrayOf(true, false)) {
                val layoutX = tabEchoLayoutX(isLtr, containerW, t, pad)
                repeat(25) {
                    val sx = 0.8f + rng.nextFloat() * 0.45f // [0.8, 1.25]
                    val sy = 0.8f + rng.nextFloat() * 0.45f
                    val tx = tabCapsuleTranslationX(rng.nextFloat(), t, isLtr, t)
                    val x = rng.nextFloat() * t
                    assertEquals(
                        "横向恒等式破 sx=$sx tx=$tx layoutX=$layoutX T=$t",
                        x,
                        tabShellForwardX(tabEchoInverseX(x, sx, layoutX, tx, t), sx, layoutX, tx, t),
                        1e-3f,
                    )
                    val y = rng.nextFloat() * capsuleH
                    assertEquals(
                        "纵向恒等式破 sy=$sy layoutY=$layoutY",
                        y,
                        tabShellForwardY(tabEchoInverseY(y, sy, layoutY, capsuleH), sy, layoutY, capsuleH),
                        1e-3f,
                    )
                    samples += 2
                }
            }
        }
        assertTrue("随机样本不得缩水（≥200）", samples >= 200)
    }

    /** W219：回显布局起点分支（内联实现搬进纯函数后的行为钉）。变异：RTL 分支返回 padPx ⇒ 红。 */
    @Test
    fun echoLayoutXFollowsRtl() {
        val containerW = 3f * 360f
        assertEquals(
            "LTR 起点就是 TabPad",
            pad,
            tabEchoLayoutX(isLtr = true, containerWidthPx = containerW, tabWidthPx = tabW, padPx = pad),
            1e-4f,
        )
        assertEquals(
            "RTL 起点 = 容器宽 − TabPad − 格宽",
            containerW - pad - tabW,
            tabEchoLayoutX(isLtr = false, containerWidthPx = containerW, tabWidthPx = tabW, padPx = pad),
            1e-4f,
        )
        // 端点：容器刚好容纳单格（pad + 格宽 + pad）时 RTL 起点回到 pad，与 LTR 对称。
        assertEquals(
            "单格满容 RTL 起点应回到 TabPad",
            pad,
            tabEchoLayoutX(isLtr = false, containerWidthPx = 2 * pad + tabW, tabWidthPx = tabW, padPx = pad),
            1e-4f,
        )
        // 端点：格宽占满容器（无 pad 余量）时 RTL 起点为 −pad（贴外缘）。
        assertEquals(
            "格宽占满容器时 RTL 起点应为 −TabPad",
            -pad,
            tabEchoLayoutX(isLtr = false, containerWidthPx = tabW, tabWidthPx = tabW, padPx = pad),
            1e-4f,
        )
    }

    /** Gradle 单测工作目录 = 模块目录；IDE 里可能是仓库根 —— 两个候选都试。 */
    private fun readSource(relative: String): String {
        val candidates = listOf(File(relative), File("core-design/$relative"))
        val source = candidates.firstOrNull { it.isFile }?.readText()
        assertNotNull(
            source,
            "$relative 源码不可达（已试 ${candidates.joinToString { it.path }}）—— 本钉必须能读到源码，不得静默跳过",
        )
        return source!!
    }
}
