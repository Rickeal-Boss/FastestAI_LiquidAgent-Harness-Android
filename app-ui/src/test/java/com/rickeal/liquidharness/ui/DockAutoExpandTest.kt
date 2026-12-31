package com.rickeal.liquidharness.ui

import com.rickeal.liquidharness.core.design.TabBarPlacement
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 坞自动 blob 展开判据（W130/E R3）—— [shouldAutoExpand] 纯函数矩阵。
 *
 * 覆盖语义：只有 **Bottom 形态**、坞仍**收起**、且页签**真的切换**（首组合
 * previous == next 的冷启不算）才触发展开。本判据处理的是**非点选**换页
 * （系统返回 / twoStageBack 回主页等）；点选切页发生在坞展开态，走
 * 「选完即收」契约、不经本路径（ⓓ4 选项 c）。
 *
 * 变异自证：
 * - 去掉 `placement == TabBarPlacement.Bottom` 门 ⇒ `railAndTopNeverAutoExpand` 红；
 * - 去掉 `!dockTarget` 门 ⇒ `expandedDockDoesNotReTrigger` 红；
 * - 把 `previous != next` 改成恒真 ⇒ `sameTabNeverExpands`（冷启守卫）红。
 *
 * 判别力边界（如实声明）：本件钉的是触发判据矩阵，不证「展开动画真的被看见」——
 * 后者属真机面（merge 会话主批行使，本波不做真机）。
 */
class DockAutoExpandTest {

    @Test
    fun backNavigationToChatExpandsCollapsedDock() {
        assertTrue(
            "Bottom 形态、坞收起、真切换（设置→对话，系统返回路径）⇒ 必须展开",
            shouldAutoExpand(
                TopDestination.SETTINGS,
                TopDestination.CHAT,
                TabBarPlacement.Bottom,
                dockTarget = false,
                dockActive = false,
            ),
        )
    }

    @Test
    fun railAndTopNeverAutoExpand() {
        val placements = listOf(TabBarPlacement.Rail, TabBarPlacement.Top)
        for (placement in placements) {
            assertFalse(
                "$placement 形态无悬浮坞，不得触发自动展开",
                shouldAutoExpand(
                    TopDestination.CHAT,
                    TopDestination.SETTINGS,
                    placement,
                    dockTarget = false,
                    dockActive = false,
                ),
            )
        }
    }

    @Test
    fun sameTabNeverExpands() {
        // 冷启首组合守卫：previous == next 不得展开。
        assertFalse(
            "页签未切换（首组合 previous == next）⇒ 不得展开",
            shouldAutoExpand(
                TopDestination.CHAT,
                TopDestination.CHAT,
                TabBarPlacement.Bottom,
                dockTarget = false,
                dockActive = false,
            ),
        )
    }

    @Test
    fun expandedDockDoesNotReTrigger() {
        // 「选完即收」契约：点选切页发生时坞仍展开（dockTarget=true），本路径必须让位。
        assertFalse(
            "坞已展开（点选切页在途）⇒ 不得重复触发",
            shouldAutoExpand(
                TopDestination.CHAT,
                TopDestination.SETTINGS,
                TabBarPlacement.Bottom,
                dockTarget = true,
                dockActive = false,
            ),
        )
    }

    @Test
    fun switchingWhileDockActiveNeverAutoExpands() {
        // W130 merge 订正：点选切页同帧 dockTarget=false、dockState 仍在展开/收起中
        // （dockActive=true）⇒ 不得重触发展开（否则「选完即收」被自动展开抵消）。
        assertFalse(
            "坞仍 active（点选切页同帧）⇒ 不得自动展开",
            shouldAutoExpand(
                TopDestination.CHAT,
                TopDestination.SETTINGS,
                TabBarPlacement.Bottom,
                dockTarget = false,
                dockActive = true,
            ),
        )
    }

    @Test
    fun everyRealSwitchOnBottomExpands() {
        // 双向 + 子页返回：只要 Bottom + 收起 + 真切换都必须展开。
        assertTrue(
            "对话→设置（正向切换）必须展开",
            shouldAutoExpand(
                TopDestination.CHAT,
                TopDestination.SETTINGS,
                TabBarPlacement.Bottom,
                dockTarget = false,
                dockActive = false,
            ),
        )
        assertTrue(
            "设置→对话（返回切换）必须展开",
            shouldAutoExpand(
                TopDestination.SETTINGS,
                TopDestination.CHAT,
                TabBarPlacement.Bottom,
                dockTarget = false,
                dockActive = false,
            ),
        )
    }

    // ── W131 P2：返回补展开 + 来源判别 ──────────────────────────────────────

    @Test
    fun backFromSettingsExpandsDockExplicitly() {
        assertTrue(
            "设置页（含子页）系统返回对话页 ⇒ 必须补展开（验收链显式实现）",
            shouldExpandDockOnBack(TopDestination.SETTINGS),
        )
        assertFalse(
            "对话页按返回 = 退出应用 ⇒ 不得展开",
            shouldExpandDockOnBack(TopDestination.CHAT),
        )
    }

    /**
     * 接线**源码形态**钉（W131 P2）：DockAutoExpandOnSwitch 必须带 previousDockTarget
     * 来源判别 —— 没有它，reduceMotion（snapTo 无动画窗、dockActive 恒 false）下
     * 「选完即收」会被自动展开抵消。变异自证：删 `previousDockTarget` 声明、
     * `selectionCollapse` 判定或改 LaunchedEffect key ⇒ 本条红。判别力边界（如实）：
     * 形态钉抓不到等价改写，语义面由真机（选完即收 / 返回自动展开）兜底。
     */
    @Test
    fun autoExpandEffectUsesSelectionCollapseSourceGate() {
        val source = readAppSource("src/main/java/com/rickeal/liquidharness/ui/AppNavigation.kt")
        assertTrue(
            "效应壳必须追踪 previousDockTarget（坞内点选收起的来源判别）",
            source.contains("var previousDockTarget by remember"),
        )
        assertTrue(
            "必须算出 selectionCollapse（true→false = 选完即收）",
            source.contains("val selectionCollapse = previousDockTarget && !dockTarget"),
        )
        assertTrue(
            "点选收起必须压制自动展开（!selectionCollapse 门）",
            source.contains("!selectionCollapse"),
        )
        assertTrue(
            "效应壳必须同时响应 selected 与 dockTarget（key 缺 dockTarget 会漏刷新）",
            source.contains("LaunchedEffect(selected, dockTarget)"),
        )
    
        val scaffold = readAppSource("src/main/java/com/rickeal/liquidharness/ui/AppScaffold.kt")
        assertTrue("坞收起动画窗内返回键必须放行（enabled 含 dockTarget）", scaffold.contains("BackHandler(enabled = dockTarget && dockState.active)"))
}

    /** 同 AppNavigationTest 的防 flaky 约定：Gradle 工作目录 = 模块目录，IDE 可能是仓库根。 */
    private fun readAppSource(relative: String): String {
        val candidates = listOf(File(relative), File("app-ui/$relative"))
        val source = candidates.firstOrNull { it.isFile }?.readText()
        assertNotNull(
            source,
            "$relative 源码不可达（已试 ${candidates.joinToString { it.path }}）——" +
                "本钉子必须能读到源码，不得静默跳过",
        )
        return source!!
    }
}
