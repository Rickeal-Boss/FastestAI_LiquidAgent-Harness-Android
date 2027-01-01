package com.rickeal.liquidharness.ui

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 一级导航纯判据的单测。
 *
 * 这些函数写错的表现全是「不报错但行为错」：页签高亮丢失、切页签时内容反向滑、
 * 返回键先退出而不是先回对话页。只有把边界钉住才能防回归。
 *
 * 纯 Kotlin / 无 Android 依赖 —— 不需要 Robolectric，JVM 单测直接跑。
 */
class AppNavigationTest {

    @Test
    fun topIndexMapsChatToZeroAndSettingsToOne() {
        assertEquals(0, topIndex(CHAT_ROUTE))
        assertEquals(1, topIndex("settings"))
    }

    @Test
    fun topIndexFallsBackToZeroForUnknownRoute() {
        // 未知 route 归到对话：宁可高亮第一项，也不要出现"没有任何页签高亮"的空态。
        assertEquals(0, topIndex(null))
        assertEquals(0, topIndex("settings-not-really"))
        assertEquals(0, topIndex("chatty"))
    }

    @Test
    fun topIndexTreatsSubRoutesAsTheirTopDestination() {
        assertEquals(1, topIndex("settings/endpoints"))
        assertEquals(1, topIndex("settings/endpoints/edit"))
        assertEquals(1, topIndex("settings?tab=about"))
    }

    @Test
    fun slideDirectionIsPositiveWhenIndexGrows() {
        assertEquals(1, slideDirection(CHAT_ROUTE, "settings"))
        // 子路由按所属一级目的地计：进入设置子页同样从右侧滑入。
        assertEquals(1, slideDirection("settings", "settings/endpoints"))
        // 同一个目的地：方向取 +1（不得为 0，0 会让 slideInHorizontally 退化成原地淡入）。
        assertEquals(1, slideDirection(CHAT_ROUTE, CHAT_ROUTE))
    }

    @Test
    fun slideDirectionIsNegativeWhenIndexShrinks() {
        assertEquals(-1, slideDirection("settings", CHAT_ROUTE))
        assertEquals(-1, slideDirection("settings/endpoints", CHAT_ROUTE))
    }

    @Test
    fun routeTopResolvesLongestPrefix() {
        assertEquals(TopDestination.SETTINGS, routeTop("settings/endpoints/edit"))
        assertEquals(TopDestination.CHAT, routeTop(CHAT_ROUTE))
        assertNull(routeTop(null))
    }

    @Test
    fun isChatRouteAcceptsEveryForm() {
        // 对话页目前只有无参路由，但 `?` 前缀判据必须提前成立 —— W3 接入会话 id 后
        // route 会变成 `chat?conversationId=xxx`，这里不改代码。
        assertTrue(isChatRoute(CHAT_ROUTE))
        assertTrue(isChatRoute("chat?conversationId=abc"))
        assertFalse(isChatRoute("settings"))
        assertFalse(isChatRoute("chatty"))
    }

    // ── W130/E：1:1 整页平移规格（R1）────────────────────────────────────────

    /**
     * 平移参数族判据（W130 R1）：入/退场必须各整页宽、slide 400ms。
     *
     * 变异自证：把 PUSH_ENTER_PARALLAX 改回 0.32f ⇒ 本条红；把 PUSH_SLIDE_MS
     * 改成 260 ⇒ 本条红。
     */
    @Test
    fun pushTransitionIsFullPageSlide400ms() {
        assertEquals("入场必须整页宽（1:1 平移，视差 0.32 已废）", 1.0f, PUSH_ENTER_PARALLAX)
        assertEquals("退场必须整页宽（1:1 平移，视差 0.14 已废）", 1.0f, PUSH_EXIT_PARALLAX)
        assertEquals("slide 时长 400ms（与 TabGlide ≈320ms 同窗慢放）", 400, PUSH_SLIDE_MS)
    }

    /**
     * AppNavHost 四转场的**源码形态**判据（与 GlassSplitStructureTest 同族的结构钉子）：
     * 只许整页平移，不许交叉淡入。
     *
     * 变异自证：给任一转场加回 `+ fadeIn(tween(...))`（或 fadeOut）⇒ 本条红；
     * 删掉某个 slideInHorizontally/slideOutHorizontally ⇒ 锚点计数 red。
     * 判别力边界（如实声明）：源码文本抓不到「等价语义改写」（例如用 alpha 动画
     * 复刻淡入）—— 语义面由真机行使（merge 会话主批）。
     */
    @Test
    fun navHostTransitionsArePureSlideWithoutCrossFade() {
        val source = readAppSource("src/main/java/com/rickeal/liquidharness/ui/AppNavHost.kt")
        assertFalse(
            "四转场不得出现 fadeIn —— 1:1 平移两页始终无缝拼接，交叉淡入只会糊掉接缝",
            source.contains("fadeIn("),
        )
        assertFalse(
            "四转场不得出现 fadeOut（同上）",
            source.contains("fadeOut("),
        )
        assertFalse("PUSH_FADE_* 常量已被删，不得再出现在转场文件里", source.contains("PUSH_FADE"))
        assertEquals(
            "push/pop 入场各一 slideInHorizontally（删滑入 ⇒ red）",
            2,
            source.split("slideInHorizontally(").size - 1,
        )
        assertEquals(
            "push/pop 退场各一 slideOutHorizontally（删滑出 ⇒ red）",
            2,
            source.split("slideOutHorizontally(").size - 1,
        )
    }

    /**
     * 返回方向判据（W130 merge 订正 / W133 P1-1 改）：pop 的 initial/target 已是「被弹出页 →
     * 归来页」，push 两转场直接读 slideDirection，pop 两转场读 popSlideDirection（同组固定 −1、
     * 跨组沿用 slideDirection）；四处一律不得再加负号（双重取反会让返回与推进同向左移）。
     */
    @Test
    fun popTransitionsReuseSlideDirectionWithoutDoubleNegation() {
        val source = readAppSource("src/main/java/com/rickeal/liquidharness/ui/AppNavHost.kt")
        assertFalse("popEnter/popExit 不得对方向函数取负（双重取反 = 同向）", source.contains("-slideDirection("))
        assertFalse("popEnter/popExit 不得对 popSlideDirection 取负（双重取反 = 同向）", source.contains("-popSlideDirection("))
        assertEquals(
            "pushEnter/pushExit 各读一次 slideDirection（删一处 ⇒ red）",
            2,
            source.split("val dir = slideDirection(").size - 1,
        )
        assertEquals(
            "popEnter/popExit 各读一次 popSlideDirection（退回 slideDirection ⇒ red）",
            2,
            source.split("val dir = popSlideDirection(").size - 1,
        )
    }

    /**
     * pop 方向**行为**判据（W131 P3 升级）：同一对路由（对话 ↔ 设置）上，pop 入场/退场
     * 偏移必须是 push 的**镜像**（符号相反）。上一条只数源码形态 —— 现场变异把
     * `* dir` 改成 `* -dir` 仍绿（挡不住符号反转）；本条用 [slideOffsetPx] 纯函数
     * 直接断言符号，符号反转必红。
     */
    @Test
    fun popOffsetsMirrorPushForSameRoutePair() {
        val width = 1080
        val pushDir = slideDirection(CHAT_ROUTE, "settings") // +1（对话 → 设置）
        val popDir = popSlideDirection("settings", CHAT_ROUTE) // −1（被弹出页 → 归来页）
        assertEquals(
            "push 入场向右（新页从右入）",
            width,
            slideOffsetPx(width, PUSH_ENTER_PARALLAX, pushDir),
        )
        assertEquals(
            "push 退场向左（旧页从左出）",
            -width,
            slideOffsetPx(width, PUSH_EXIT_PARALLAX, -pushDir),
        )
        assertEquals(
            "pop 入场必须与 push 入场镜像（新页从左回来）",
            -width,
            slideOffsetPx(width, PUSH_ENTER_PARALLAX, popDir),
        )
        assertEquals(
            "pop 退场必须与 push 退场镜像（旧页向右让出）",
            width,
            slideOffsetPx(width, PUSH_EXIT_PARALLAX, -popDir),
        )
    }

    /**
     * 同组 pop 方向判据（W133 P1-1）：`topIndex` 相等时 `slideDirection` 返回 +1，
     * popEnter/popExit 直接用它 ⇒ 设置族子页返回像前进。`popSlideDirection` 同组固定 −1、
     * 跨组沿用 `slideDirection`；push 方向不变。
     * 变异自证：改回 `slideDirection` ⇒ 同组断言 + 镜像断言红；`slideDirection` 被改成返回 −1 ⇒
     * 最后一条 push 断言红。
     */
    @Test
    fun popSlideDirectionSameGroupIsAlwaysMinusOne() {
        assertEquals(-1, popSlideDirection("settings/endpoints", "settings"))
        assertEquals(-1, popSlideDirection("settings", "settings/endpoints"))
        assertEquals(-1, popSlideDirection("settings/endpoints/edit", "settings/endpoints"))
        assertEquals(-1, popSlideDirection("settings/tools", "settings"))
        assertEquals(-1, popSlideDirection("settings", CHAT_ROUTE))
        val width = 1080
        val dir = popSlideDirection("settings/endpoints", "settings")
        assertEquals(
            "同组 pop 入场必须从左侧回来",
            -width,
            slideOffsetPx(width, PUSH_ENTER_PARALLAX, dir),
        )
        assertEquals(
            "同组 pop 退场必须向右让出",
            width,
            slideOffsetPx(width, PUSH_EXIT_PARALLAX, -dir),
        )
        assertEquals(
            "push 进入子页方向不得被改动",
            1,
            slideDirection("settings", "settings/endpoints"),
        )
    }

    // ── W217：系统返回层级回落 ─────────────────────────────────────────────

    /**
     * 对话根且无上一页 → 退出应用（含带会话参数形态）。
     * 变异自证：把 backAction 的 EXIT_APP 分支删掉 ⇒ 本条红。
     */
    @Test
    fun backActionChatRootWithoutPreviousExits() {
        assertEquals(BackAction.EXIT_APP, backAction(CHAT_ROUTE, hasPrevious = false))
        assertEquals(BackAction.EXIT_APP, backAction("chat?conversationId=x", hasPrevious = false))
    }

    /**
     * 设置族任意子页且栈内有上一页 → 只 pop 一级（工具页 → 设置总页；endpoints/edit → endpoints）。
     * 变异自证：POP_SUB 分支条件去掉 hasPrevious ⇒ 无上一页也会误判 POP_SUB（见下一条红）。
     */
    @Test
    fun backActionSettingsRoutesPopOneLevel() {
        val routes = listOf(
            "settings",
            "settings/tools",
            "settings/sandbox",
            "settings/skills",
            "settings/endpoints",
            "settings/endpoints/edit?id={id}",
            "settings/mcp",
            "settings/mcp/edit?id={id}",
            "settings/memory",
            "settings/usage",
            "settings/diagnostics",
        )
        routes.forEach { route ->
            assertEquals("route=$route 应逐级回落", BackAction.POP_SUB, backAction(route, hasPrevious = true))
        }
    }

    /**
     * 设置族无上一页 / null / 未知路由 → 收敛回对话根；对话页有上一页也 GoChat。
     * 变异自证：把 null 分支删掉 ⇒ 编译不过（when 非穷尽）或行为变 ExitApp；改 else 为 EXIT_APP ⇒ 本条红。
     */
    @Test
    fun backActionSettingsAndUnknownWithoutPreviousFallBackToChat() {
        assertEquals(BackAction.GO_CHAT, backAction(null, hasPrevious = true))
        assertEquals(BackAction.GO_CHAT, backAction(null, hasPrevious = false))
        assertEquals(BackAction.GO_CHAT, backAction("settings", hasPrevious = false))
        assertEquals(BackAction.GO_CHAT, backAction("settings/tools", hasPrevious = false))
        assertEquals(BackAction.GO_CHAT, backAction("settings-not-really", hasPrevious = true))
        assertEquals(BackAction.GO_CHAT, backAction(CHAT_ROUTE, hasPrevious = true))
        assertEquals(BackAction.GO_CHAT, backAction("chat?conversationId=x", hasPrevious = true))
    }

    /**
     * 返回后补展开坞只在「真落到对话根且返回前不在对话页」：设置子页 pop 到设置根不得展开坞。
     * 变异自证：去掉 isChatRoute 判定 ⇒ (settings, SETTINGS) 误为 true 红。
     */
    @Test
    fun shouldExpandDockAfterBackOnlyOnChatLanding() {
        assertTrue(shouldExpandDockAfterBack(CHAT_ROUTE, TopDestination.SETTINGS))
        assertFalse(shouldExpandDockAfterBack("settings", TopDestination.SETTINGS))
        assertFalse(shouldExpandDockAfterBack(CHAT_ROUTE, TopDestination.CHAT))
        assertFalse(shouldExpandDockAfterBack(null, TopDestination.SETTINGS))
        assertFalse(shouldExpandDockAfterBack("settings/tools", TopDestination.SETTINGS))
    }

    /**
     * W217：页签跳转不再保存/恢复子页状态（用户字面裁决「页签点击固定回落根路由」）。
     * 变异自证：加回任一状态保存/恢复开关 ⇒ 本条红；删掉 popUpTo 块 ⇒ popUpTo 断言红。
     */
    @Test
    fun navigateTopDoesNotRestoreSavedSubRouteState() {
        val source = readAppSource("src/main/java/com/rickeal/liquidharness/ui/AppNavigation.kt")
        assertFalse(
            "navigateTop 不得恢复子页状态（否则坞点设置落回上次子页）",
            source.contains("restoreState = true"),
        )
        assertFalse(
            "navigateTop 不得保存子页状态（popUpTo 保存会导致 restore 复活）",
            source.contains("saveState = true"),
        )
        assertTrue(
            "navigateTop 必须保留 popUpTo（删掉会回退栈无限增长、每次切页重建 ViewModel）",
            source.contains("popUpTo(graph.startDestinationId)"),
        )
    }

    /**
     * W217：twoStageBack 按 BackAction 分派（POP_SUB 分支体必须 popBackStack）。
     * 变异自证：把 POP_SUB 分支体改回 goChatRoot（W216 旧行为：子页返回直跳对话根）⇒
     * 分支体唯一字样断言红（W217 审查 P1：旧两条 contains 在 enum 定义 / drain 里恒绿）。
     */
    @Test
    fun twoStageBackDispatchesBackAction() {
        val source = readAppSource("src/main/java/com/rickeal/liquidharness/ui/AppNavigation.kt")
        assertTrue(
            "POP_SUB 分支体必须调 popBackStack 并回落 goChatRoot（唯一字面）",
            source.contains("if (!navController.popBackStack()) goChatRoot(navController)"),
        )
        assertTrue(
            "POP_SUB 分支标签必须存在",
            source.contains("BackAction.POP_SUB ->"),
        )
    }

    /**
     * W218：页签点击守卫按**当前路由**判，不按选中态判（兑现「页签点击固定回落根」的另一半：
     * 停留在 settings/tools 点「设置」页签也要回设置根）。变异自证：守卫改回
     * `destination != selected` ⇒ 两处源码钉红；纯函数把 `!=` 写反 ⇒ 真值表红。
     */
    @Test
    fun tabClickGuardIsRouteBasedNotSelectionBased() {
        assertFalse("已在页签根不动作", shouldNavigateTopForTab(TopDestination.SETTINGS.route, TopDestination.SETTINGS))
        assertTrue("停在子页点本页签须回落根", shouldNavigateTopForTab("settings/tools", TopDestination.SETTINGS))
        assertTrue("跨页签须跳转", shouldNavigateTopForTab(CHAT_ROUTE, TopDestination.SETTINGS))
        assertTrue("路由未知时保守跳转", shouldNavigateTopForTab(null, TopDestination.CHAT))
        val scaffold = readAppSource("src/main/java/com/rickeal/liquidharness/ui/AppScaffold.kt")
        val guard = "if (shouldNavigateTopForTab(navController.currentBackStackEntry?.destination?.route, destination)) {"
        assertEquals("竖栏与坞两处守卫都必须走路由判据", 2, Regex(Regex.escape(guard)).findAll(scaffold).count())
        assertFalse("不得回到按选中态判的旧守卫", scaffold.contains("destination != selected) navController.navigateTop"))
    }

    /**
     * W218（W217 深审 N1/N2 + P2-5）：navigateTop 必须保留 launchSingleTop（删掉 ⇒ 对话根再点
     * 「对话」会压入第二个 chat 条目，返回键多一次按压）；坞展开判定必须挂在调用点
     * （纯函数有单测但接线无钉 ⇒ 变异回 shouldExpandDockOnBack(selected) 仍绿）；
     * twoStageBack 返回 Unit（原返回值零消费，KDoc 承诺与实现不符）。
     */
    @Test
    fun navigationWiringPinsCoverLaunchSingleTopDockCallSiteAndUnitBack() {
        val navigation = readAppSource("src/main/java/com/rickeal/liquidharness/ui/AppNavigation.kt")
        assertTrue("navigateTop 必须保留 launchSingleTop", navigation.contains("launchSingleTop = true"))
        assertTrue(
            "twoStageBack 必须 Unit（返回值无消费者）",
            navigation.contains("internal fun twoStageBack(navController: NavHostController, activity: Activity?) {"),
        )
        val scaffold = readAppSource("src/main/java/com/rickeal/liquidharness/ui/AppScaffold.kt")
        assertTrue(
            "坞展开判定必须用落点判据（landed + selected）",
            scaffold.contains("if (shouldExpandDockAfterBack(landed, selected)) dockTarget = true"),
        )
    }

    /**
     * W218（W216 P3-1）：ShellCallbacks 三回调在 NavHost 的接线（no-op 变异后全绿的风险面）。
     * 变异自证：任一接线改成空实现 / 删除 ⇒ 对应字面红。
     */
    @Test
    fun shellCallbacksHooksAreWiredInNavHost() {
        val navHost = readAppSource("src/main/java/com/rickeal/liquidharness/ui/AppNavHost.kt")
        assertTrue("shareUsage 必须接到用量页", navHost.contains("onShareUsage = { file -> callbacks.shareUsage(context, file) }"))
        assertTrue("isProbeLine 必须接到诊断页", navHost.contains("isProbeLine = callbacks.isProbeLine,"))
        assertTrue("shareDiagnostics 必须接到诊断页", navHost.contains("onShare = { file -> callbacks.shareDiagnostics(context, file) }"))
    }

    /**
     * Gradle 单测工作目录 = 模块目录；IDE 里可能是仓库根 —— 两个候选都试
     * （同 GlassSplitStructureTest 的防 flaky 约定）。
     */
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
