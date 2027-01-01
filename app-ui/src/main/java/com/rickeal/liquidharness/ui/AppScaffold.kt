package com.rickeal.liquidharness.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rickeal.liquidharness.ui.R
import com.rickeal.liquidharness.core.data.AppContainer
import com.rickeal.liquidharness.core.design.GlassPresetOverride
import com.rickeal.liquidharness.core.design.GlassWallpaper
import com.rickeal.liquidharness.core.design.LandscapeContentMaxWidth
import com.rickeal.liquidharness.core.design.LocalBottomBarOverlay
import com.rickeal.liquidharness.core.design.LocalDockLeadingInset
import com.rickeal.liquidharness.core.design.LocalDockProgress
import com.rickeal.liquidharness.core.design.LiquidTabDockState
import com.rickeal.liquidharness.core.design.TabDockButtonSize
import com.rickeal.liquidharness.core.design.rememberLiquidTabDockState
import com.rickeal.liquidharness.core.design.LocalGlassColors
import com.rickeal.liquidharness.core.design.LocalGlassConfig
import com.rickeal.liquidharness.core.design.LocalOverlayBlurState
import com.rickeal.liquidharness.core.design.LocalTopBarOverlay
import com.rickeal.liquidharness.core.design.LocalWallpaperImage
import com.rickeal.liquidharness.core.design.TabBarPlacement
import com.rickeal.liquidharness.core.design.WindowSizeClass
import com.rickeal.liquidharness.core.design.overlayBackdropBlur
import com.rickeal.liquidharness.core.design.rememberOverlayBlurProgress
import com.rickeal.liquidharness.core.design.rememberWindowSizeClass
import com.rickeal.liquidharness.core.design.tabBarPlacement
import com.rickeal.liquidharness.core.design.liquid.Backdrop
import com.rickeal.liquidharness.core.design.liquid.LocalBackdrop
import com.rickeal.liquidharness.core.design.liquid.backdrops.LayerBackdrop
import com.rickeal.liquidharness.core.design.liquid.backdrops.rememberLayerBackdrop
import com.rickeal.liquidharness.core.design.liquid.effects.ProgressiveVeil
import com.rickeal.liquidharness.core.design.liquid.effects.ProgressiveVeilDefaults
import com.rickeal.liquidharness.core.design.liquid.effects.VeilEdge
import com.rickeal.liquidharness.core.overlay.ConversationDrawer
import com.rickeal.liquidharness.core.overlay.GlassNavBar
import com.rickeal.liquidharness.core.overlay.GlassNavRail
import com.rickeal.liquidharness.core.overlay.LiquidDrawerShell
import com.rickeal.liquidharness.core.overlay.LiquidDrawerState
import com.rickeal.liquidharness.core.overlay.LocalDrawerNewConversationTick
import com.rickeal.liquidharness.core.overlay.rememberLiquidDrawerState
import kotlin.math.max
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

// 抽屉宽度（DRAWER_WIDTH）单一定义在 :core-overlay 的 ConversationDrawer.kt（同源共用）。
/** 主界面外壳：自适应一级导航（Bottom/Rail/Top，纯函数 tabBarPlacement）+ NavHost + 抽屉 + 覆盖层背景模糊；导航注册在 [AppNavHost]、页签形态在 [GlassNavBar] / [GlassNavRail]。 */
@Composable
internal fun AppScaffold(container: AppContainer, callbacks: ShellCallbacks) {
    val windowSize = rememberWindowSizeClass()
    val tabPlacement = windowSize.tabBarPlacement()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val selected = routeTop(backStackEntry?.destination?.route) ?: TopDestination.CHAT
    // LocalActivity（非 `as? Activity`）：解析失败会静默什么都不做。
    val activity: Activity? = LocalActivity.current

    val drawerState = rememberLiquidDrawerState()
    val drawerScope = rememberCoroutineScope()

    val glassCfg = LocalGlassConfig.current
    // ④（W127 批2d）：页签坞三态机 + 目标态（一次只有一个 setExpanded 在途）；返回键收坞见末尾 BackHandler。
    val dockState = rememberLiquidTabDockState()
    var dockTarget by remember { mutableStateOf(false) }
    LaunchedEffect(dockTarget) {
        dockState.setExpanded(dockTarget, glassCfg.reduceMotion)
    }
    // W130/E：页切换且坞仍收起 ⇒ Bottom 自动展开；坞内点选收起不重开（W131 来源判别）。
    DockAutoExpandOnSwitch(selected, tabPlacement, dockTarget, dockState.active) { dockTarget = true }
    // 覆盖层背景深度模糊总闸（关掉 = 全屏录制 + 高斯一起停）。
    val overlayBlurEnabled = glassCfg.enableBackdropBlur
    val overlayBlurState = LocalOverlayBlurState.current
    // 抽屉模糊强度直接由锚点位移换算（LiquidDrawerState 内置，逐帧跟手）。
    val drawerBlurProgress: () -> Float = { drawerState.blurProgress }
    val shellBlurProgress = rememberOverlayBlurProgress(
        active = { overlayBlurState.shellActive },
        enabled = overlayBlurEnabled,
    )

    // 页签玻璃动态背景源：NavHost 录进 LayerBackdrop（滚动内容从玻璃底下穿过时磨砂/折射实时跟随）；总闸关或竖栏不录。
    val recordContent = glassCfg.enableBackdropBlur && tabPlacement != TabBarPlacement.Rail
    val contentBackdrop = rememberLayerBackdrop()
    val navBarBackdrop = if (recordContent) contentBackdrop else LocalBackdrop.current

    // W196（C2）：抽屉「新建对话」此前只关抽屉（W3 遗留空动作）；计数信号下发给对话页的 ChatViewModel。
    var drawerNewConversationTick by remember { mutableIntStateOf(0) }
    CompositionLocalProvider(LocalDrawerNewConversationTick provides drawerNewConversationTick) {
    // W126 批C：M3 ModalNavigationDrawer → 自绘 LiquidDrawerShell（0.2-0.24s 平滑 ease + 跟手拖拽）。
    LiquidDrawerShell(
        state = drawerState,
        // 边缘手势只在对话页且非 Rail 形态触发（宽屏没有抽屉入口）。
        gesturesEnabled = tabPlacement != TabBarPlacement.Rail &&
            selected == TopDestination.CHAT,
        drawerContent = {
            // 宽屏也照常 compose（只是永远关着、且禁用侧滑）：壳内要 measure 它，给空内容会在取首个子项时炸。
            ConversationDrawer(
                onNewConversation = {
                    drawerNewConversationTick++
                    drawerScope.launch { drawerState.close() }
                },
                onOpenCurrentConversation = { drawerScope.launch { drawerState.close() } },
            )
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // 兜底壁纸（W135：同步透传自定义照片，否则转场帧露纯色 / 默认壁纸）。
            GlassWallpaper(
                modifier = Modifier.fillMaxSize(),
                backgroundImage = LocalWallpaperImage.current,
            )
            ShellContent(
                navController = navController,
                container = container,
                windowSize = windowSize,
                tabPlacement = tabPlacement,
                selected = selected,
                reduceMotion = glassCfg.reduceMotion,
                recordBackdrop = if (recordContent) contentBackdrop else null,
                navBarBackdrop = navBarBackdrop,
                // 抽屉入口由外壳持有（drawerState/drawerScope 在这里），ShellContent 只转发。
                onOpenDrawer = { drawerScope.launch { drawerState.open() } },
                callbacks = callbacks,
                dockState = dockState,
                dockTarget = dockTarget,
                onDockTargetChange = { dockTarget = it },
                modifier = Modifier
                    .fillMaxSize()
                    .overlayBackdropBlur(
                        // 抽屉跟手、对话框走弹簧：两者同时只可能是「抽屉开着时又弹了个对话框」。进度只在 draw 阶段读 ⇒ 逐帧变化只失效绘制，不会重组外壳。
                        progress = { max(drawerBlurProgress(), shellBlurProgress()) },
                        radius = glassCfg.overlayBlurRadius.dp,
                        enabled = overlayBlurEnabled,
                    ),
            )
        }
    }
    }

    DrawerBackHandler(
        drawerState = drawerState,
        drawerScope = drawerScope,
        onTwoStageBack = {
            // W217：层级回落；只有真的落到对话根且返回前不在对话页才补展开坞（子页 pop 到设置根不展开）。
            twoStageBack(navController, activity)
            val landed = navController.currentBackStackEntry?.destination?.route
            if (shouldExpandDockAfterBack(landed, selected)) dockTarget = true
        },
    )
    // ④：坞打开时返回键先收坞（LIFO 后注册先派发）；收起动画窗内 dockTarget 已 false ⇒ 放行不吞键。
    BackHandler(enabled = dockTarget && dockState.active) {
        dockTarget = false
    }
}

/** 外壳正文：竖栏（Rail 形态）+ NavHost + 悬浮页签条。拆出来只为守住「单方法 ≤120 行」；页签条与 NavHost 是**同一层 Box 的兄弟**（不是独立布局槽）：内容与壁纸从玻璃页签底下穿过，refraction 实时跟随（2026-09-26「Tab 悬浮叠层」需求）。 */
@Composable
private fun ShellContent(
    navController: NavHostController,
    container: AppContainer,
    windowSize: WindowSizeClass,
    tabPlacement: TabBarPlacement,
    selected: TopDestination,
    reduceMotion: Boolean,
    recordBackdrop: LayerBackdrop?,
    navBarBackdrop: Backdrop,
    onOpenDrawer: () -> Unit,
    callbacks: ShellCallbacks,
    dockState: LiquidTabDockState,
    dockTarget: Boolean,
    onDockTargetChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    // TopDestination → TabSpec 映射（W70：页签 UI 住 :core-overlay，文案/图标在壳层解析，core 模块不碰 app 的 R）。
    val tabs = topDestinationTabs()
    val selectedIndex = TopDestination.entries.indexOf(selected)
    Row(modifier = modifier) {
        if (tabPlacement == TabBarPlacement.Rail) {
            GlassNavRail(
                tabs = tabs,
                selectedIndex = selectedIndex,
                onSelect = { index ->
                    val destination = TopDestination.entries[index]
                    if (shouldNavigateTopForTab(navController.currentBackStackEntry?.destination?.route, destination)) {
                        navController.navigateTop(destination.route)
                    }
                },
                windowSize = windowSize,
                brandLabel = stringResource(R.string.nav_rail_brand),
                modifier = Modifier.fillMaxHeight(),
            )
        }
        // 悬浮页签占位：底部 84dp = 条高 64 + 上下内边距 10×2（锚定 TabDockHost 面板）；顶部 72dp = 64 + 4×2（Top 形态锚定 GlassNavBar 的 verticalPadding 4.dp）。
        // 收起态单钮的视口让位走 core-design 的 TabDockCollapsedOverlay（W222 单源，各列表页直读），不经本 CompositionLocal。
        CompositionLocalProvider(
            LocalBottomBarOverlay provides if (tabPlacement == TabBarPlacement.Bottom) 84.dp else 0.dp,
            LocalTopBarOverlay provides if (tabPlacement == TabBarPlacement.Top) 72.dp else 0.dp,
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                // W127 批2c：输入栏左缘让位（Bottom 提供，收起让出 48dp、展开归零；Rail/Top 为 null）。
                val dockLeading: (() -> Float)? = if (tabPlacement == TabBarPlacement.Bottom) {
                    val collapsedPx = with(LocalDensity.current) { TabDockButtonSize.toPx() }
                    remember(dockState, collapsedPx) { { collapsedPx * (1f - dockState.progress) } }
                } else {
                    null
                }
                // W129：底垫随坞展开进度抬升（布局阶段现读；无坞为 null）与左缘让位同步提供。
                val dockProgress: (() -> Float)? = dockLeading?.let { { dockState.progress } }
                CompositionLocalProvider(
                    LocalDockLeadingInset provides dockLeading,
                    LocalDockProgress provides dockProgress,
                ) {
                    AppNavHost(
                        navController = navController,
                        container = container,
                        reduceMotion = reduceMotion,
                        recordBackdrop = recordBackdrop,
                        onOpenDrawer = onOpenDrawer,
                        callbacks = callbacks,
                    )
                }
                if (recordBackdrop != null && tabPlacement == TabBarPlacement.Bottom && selected != TopDestination.CHAT) {
                    // W126 批D：veil 参数族随玻璃预设档乘算（与 ChatScreen 顶落点同一套因子）。
                    val veilPreset = GlassPresetOverride.preset
                    ProgressiveVeil(
                        backdrop = recordBackdrop,
                        edge = VeilEdge.Bottom,
                        tint = LocalGlassColors.current.glassTint,
                        blurMax = ProgressiveVeilDefaults.BlurMax * veilPreset.blurK,
                        tintAlpha = (ProgressiveVeilDefaults.TintAlpha * veilPreset.alphaK).coerceAtLeast(0.16f),
                        veilHeight = LocalBottomBarOverlay.current + ProgressiveVeilDefaults.VeilHeight,
                        modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
                    )
                }
                val onSelectTab: (Int) -> Unit = { index ->
                    val destination = TopDestination.entries[index]
                    if (shouldNavigateTopForTab(navController.currentBackStackEntry?.destination?.route, destination)) {
                        navController.navigateTop(destination.route)
                    }
                }
                if (tabPlacement == TabBarPlacement.Bottom) {
                    TabDockHost(
                        state = dockState,
                        tabs = tabs,
                        selectedIndex = selectedIndex,
                        onSelect = onSelectTab,
                        expanded = dockTarget,
                        onExpandedChange = onDockTargetChange,
                        panelBackdrop = navBarBackdrop,
                    )
                } else if (tabPlacement == TabBarPlacement.Top) {
                    CompositionLocalProvider(LocalBackdrop provides navBarBackdrop) {
                        GlassNavBar(
                            tabs = tabs,
                            selectedIndex = selectedIndex,
                            onSelect = onSelectTab,
                            // 横屏：状态栏仍在屏幕上沿，必须 statusBarsPadding，否则条会被时钟 / 信号图标压住；W140 A 限宽居中。
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .widthIn(max = LandscapeContentMaxWidth)
                                .fillMaxWidth()
                                .statusBarsPadding(),
                            verticalPadding = 4.dp,
                        )
                    }
                }
            }
        }
    }
}

/** 抽屉返回键（单独抽小 composable）；须注册在 NavHost 之后。W163：isOpen 走 derivedStateOf（翻转才失效），拖拽不逐帧重组本组件。 */
@Composable
private fun DrawerBackHandler(
    drawerState: LiquidDrawerState,
    drawerScope: CoroutineScope,
    onTwoStageBack: () -> Unit,
) {
    val drawerOpen by remember(drawerState) { derivedStateOf { drawerState.isOpen } }
    BackHandler(enabled = drawerOpen) {
        drawerScope.launch { drawerState.close() }
    }
    BackHandler(enabled = !drawerOpen, onBack = onTwoStageBack)
}
