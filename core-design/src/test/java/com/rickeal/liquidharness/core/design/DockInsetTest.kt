package com.rickeal.liquidharness.core.design

import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** W129：输入栏底垫随坞展开进度插值（收起贴按钮底 → 展开让出面板）。 */
class DockInsetTest {

    /**
     * W131：坞按钮直径 == 输入胶囊默认高（56dp）——收起态上沿/中心/底缘三线全齐的算术根。
     * 前提：生产走默认令牌（MainActivity 的 LiquidAgentTheme 未传 tokens ⇒ GlassDefaults.Tokens），
     * 故用 GlassTokens() 默认实例钉值；将来若引入运行时自定义令牌，本判据须随 tokens 取值升级。
     * 任一侧单改（按钮常量改回 48 / 胶囊高度改值）⇒ 本条必红。
     */
    @Test
    fun dockButtonDiameterEqualsInputCapsuleHeight() {
        assertEquals(GlassTokens().bottomBarHeight, TabDockButtonSize)
        // 显式锚定 56dp（防两侧同时被改成不一致的第三个值而等价判据仍绿）。
        assertEquals(56.dp, TabDockButtonSize)
    }

    @Test
    fun collapsedEqualsAlignWithButtonBottom() {
        // 3x 密度：4dp = 12px 收起底垫；84dp = 252px 展开底垫。
        assertEquals(12, dockBottomReservePx(collapsedPx = 12f, expandedPx = 252f, progress = 0f))
    }

    @Test
    fun expandedEqualsReservePanelBand() {
        assertEquals(252, dockBottomReservePx(collapsedPx = 12f, expandedPx = 252f, progress = 1f))
        // 中点线性插值：12 + (252-12)*0.5 = 132。
        assertEquals(132, dockBottomReservePx(collapsedPx = 12f, expandedPx = 252f, progress = 0.5f))
    }

    @Test
    fun progressClampedAndNeverNegative() {
        assertEquals(252, dockBottomReservePx(12f, 252f, 1.4f))
        assertEquals(12, dockBottomReservePx(12f, 252f, -0.3f))
        // 退化输入（展开底垫反而更小）仍不得给出负底垫。
        assertEquals(0, dockBottomReservePx(12f, -50f, 1f))
    }

    /** W140 B：IME 弹起（键盘盖住坞按钮）⇒ 左缘让位归零；未弹起时按原量取整、负值钳 0。 */
    @Test
    fun dockLeadingOffsetZeroesWhenImeVisible() {
        assertEquals(168, dockLeadingOffsetPx(168f, imeVisible = false))
        assertEquals(0, dockLeadingOffsetPx(168f, imeVisible = true))
        // 负值 / 极小值钳 0（与旧实现的 coerceAtLeast(0) 等价）。
        assertEquals(0, dockLeadingOffsetPx(-12f, imeVisible = false))
        // toInt() 截断（84.9f ⇒ 84），非四舍五入。
        assertEquals(84, dockLeadingOffsetPx(84.9f, imeVisible = false))
    }

    /**
     * W140 B 接线判据：`Modifier.dockLeadingInset()` 必须把 `WindowInsets.ime` 的可见性接进
     * [dockLeadingOffsetPx]。必红形态：删 `WindowInsets.ime` 取数 / 改回 `provider().toInt()` ⇒ RED。
     * 文本形态判据（`layout{}` 里的真实运行效果由真机 IME 弹起截图验收兜底）。
     */
    @Test
    fun dockLeadingInsetWiresImeVisibility() {
        val relative = "src/main/java/com/rickeal/liquidharness/core/design/LiquidTabDockState.kt"
        val file = listOf(File(relative), File("core-design/$relative")).firstOrNull { it.isFile }
        val source = assertNotNull(file, "$relative 源码不可达——本钉子不得静默跳过").readText()
        assertTrue(source.contains("WindowInsets.ime"), "必须取 WindowInsets.ime 实例")
        assertTrue(
            source.contains("imeInsets.getBottom(density) > 0"),
            "IME 可见性必须由 imeInsets.getBottom(density) > 0 派生",
        )
        assertTrue(
            source.contains("dockLeadingOffsetPx(provider(), imeVisible)"),
            "让位量必须经 dockLeadingOffsetPx(provider(), imeVisible) 走 IME 归零",
        )
    }
}
