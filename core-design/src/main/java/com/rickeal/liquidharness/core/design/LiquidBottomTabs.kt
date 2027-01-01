package com.rickeal.liquidharness.core.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.liquid.Backdrop
import com.rickeal.liquidharness.core.design.liquid.EmptyBackdrop
import com.rickeal.liquidharness.core.design.liquid.LocalBackdrop
import com.rickeal.liquidharness.core.design.liquid.backdrops.LayerBackdrop
import com.rickeal.liquidharness.core.design.liquid.backdrops.rememberLayerBackdrop
import com.rickeal.liquidharness.core.design.liquid.interactive.DampedDragAnimation
import com.rickeal.liquidharness.core.design.liquid.interactive.InteractiveHighlight
import kotlinx.coroutines.Job

/**
 * 真·LiquidBottomTabs：选中指示胶囊随选中项横向滑动的底部页签（四层结构）：
 *  1. 滑动指示面板 [LiquidTabPanelLayer]；2. 隐形回显行 [LiquidTabEchoLayer]（tint 强调色，
 *  第 3 层折射素材）；3. 滑动指示胶囊 [LiquidTabCapsuleLayer]（只挂按压高光手势，拖动在
 *  静态宿主 [LiquidTabDragHostSurface]）；4. 选中格图标按压缩放 [LocalLiquidBottomTabScale]。
 * W2U-2 拆分：几何常量在 `LiquidTabGeometry.kt`，拖拽宿主在 `LiquidTabDragHost.kt`，
 * 四层渲染在 `LiquidTabLayers.kt`；拖拽状态机机理见 [rememberTabDragAnimation] KDoc。
 */
@Composable
fun LiquidBottomTabs(
    tabs: List<TabSpec>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (tabs.isEmpty()) {
        // 空页签：`fillMaxWidth(1f/0)` 会算出 NaN 约束，直接占位返回。
        Box(modifier = modifier)
        return
    }
    val tabsCount = tabs.size
    val safeSelectedIndex = selectedIndex.coerceIn(0, tabsCount - 1)

    val colors = LocalGlassColors.current
    val config = LocalGlassConfig.current
    // 底色材质 THICK（真机反馈「透明度不要太高」）；blur / lens 沿用 Kyant0 实测值（8 / 24,24）。
    val thick = GlassMaterials.of(GlassMaterial.THICK)

    // 全屏壁纸背景源（等价 Kyant0 的 backdrop 参数）+ 回显行录制层（tabsBackdrop）。
    val wallpaperBackdrop = if (config.enableBackdropBlur) LocalBackdrop.current else EmptyBackdrop
    val tabsBackdrop = rememberLayerBackdrop()

    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val animationScope = rememberCoroutineScope()

    // 手势回调里要读的布局量用 State 承载（不是闭包捕获 val）：分屏 / 旋转后旧闭包
    // 仍用旧宽度 → 胶囊跟手比例失真。显式 .floatValue 访问器免装箱（与 DDA 同一决定）。
    val tabWidthState = remember { mutableFloatStateOf(0f) }
    val containerWidthState = remember { mutableFloatStateOf(0f) }
    val panelOffsetPx = remember { mutableFloatStateOf(0f) }
    val panelOffset = rememberPanelOffset(panelOffsetPx, containerWidthState, density)
    // 松手回弹的在途协程（新一次拖动要先取消它，否则两路互相覆盖、面板又抖）。
    val panelReboundJob = remember { mutableStateOf<Job?>(null) }

    // 内部选中态：单击页签与拖动胶囊都只改它。同时持有 State 对象（传给拖拽宿主 /
    // 行内容）与读写点，同一状态。
    val currentIndexState = remember { mutableIntStateOf(safeSelectedIndex) }

    // ⚠️ consumeSlopPx 必须 8dp（见 rememberTabDragAnimation KDoc）——「点击选中页签没反应」的保险丝。
    val consumeSlopPx = with(density) { 8.dp.toPx() }

    // onSelected / 触感的最新引用（用户动作位点直接回调，绝不进收集器）。
    val onSelectedCallbackState = rememberUpdatedState(onSelected)
    val haptics = rememberGlassHaptics()
    val hapticsState = rememberUpdatedState(haptics)

    // holder 回填（按压高光复活）：interactiveHighlight 与 DDA 互相前向引用，
    // DDA 闭包需要驱动按压高光 ⇒ holder + SideEffect（合法性论证见 DragHost KDoc）。
    val highlightPressDriver = remember { mutableStateOf<InteractiveHighlight?>(null) }

    val dampedDragAnimation = rememberTabDragAnimation(
        animationScope = animationScope, tabsCount = tabsCount, safeSelectedIndex = safeSelectedIndex,
        consumeSlopPx = consumeSlopPx, density = density, isLtr = isLtr,
        tabWidthState = tabWidthState, containerWidthState = containerWidthState,
        panelOffset = panelOffset, panelOffsetPx = panelOffsetPx, panelReboundJob = panelReboundJob,
        currentIndex = currentIndexState, onSelectedCallback = onSelectedCallbackState,
        currentHaptics = hapticsState, highlightPressDriver = highlightPressDriver,
    )

    // 外部选中态回写 + 内部态弹簧到位（两个 LaunchedEffect，数据流机理见 DragHost）。
    TabSelectionSyncEffects(
        dampedDragAnimation = dampedDragAnimation,
        selectedIndex = selectedIndex,
        safeSelectedIndex = safeSelectedIndex,
        currentIndex = currentIndexState,
    )

    val tabsReduceMotion = LocalGlassConfig.current.reduceMotion
    val interactiveHighlight = rememberTabHighlight(
        animationScope = animationScope,
        reduceMotion = tabsReduceMotion,
        dampedDragAnimation = dampedDragAnimation,
        tabsCount = tabsCount,
        isLtr = isLtr,
        tabWidthState = tabWidthState,
    )
    // holder 回填：组合提交后把实例交给手势回调使用（必须在 interactiveHighlight
    // 声明之后，前向引用会编译红）。
    SideEffect { highlightPressDriver.value = interactiveHighlight }
    val highlightIndexState = rememberTabHighlightIndex(
        dampedDragAnimation = dampedDragAnimation,
        currentIndex = { currentIndexState.intValue },
        tabsCount = tabsCount,
    )

    // 页签点击三件套（与 onTap / onDragStopped 完全同款同序）。
    val onTabClick: (Int) -> Unit = { index ->
        currentIndexState.intValue = index
        onSelectedCallbackState.value(index)
        hapticsState.value.tick()
    }

    LiquidBottomTabsLayout(
        modifier = modifier,
        tabs = tabs,
        tabsCount = tabsCount,
        density = density,
        isLtr = isLtr,
        tabWidthState = tabWidthState,
        containerWidthState = containerWidthState,
        panelOffset = panelOffset,
        dampedDragAnimation = dampedDragAnimation,
        currentIndex = currentIndexState,
        highlightIndex = { highlightIndexState.value },
        onTabClick = onTabClick,
        wallpaperBackdrop = wallpaperBackdrop,
        tabsBackdrop = tabsBackdrop,
        config = config,
        thick = thick,
        colors = colors,
        interactiveHighlight = interactiveHighlight,
    )
}

/**
 * 壳的布局半区（守住主函数 G11 ≤120）：Box + BoxWithConstraints + 格宽推导 + 内层
 * wrapper 平移 + 三层渲染 + 静态手势宿主。外层 Box 静态；panelOffset 只挂内层 wrapper；
 * 手势宿主是最后一个兄弟（z 序最上）—— 三者分属不同节点（坐标反馈纪律）。
 */
@Composable
private fun LiquidBottomTabsLayout(
    modifier: Modifier,
    tabs: List<TabSpec>,
    tabsCount: Int,
    density: Density,
    isLtr: Boolean,
    tabWidthState: MutableFloatState,
    containerWidthState: MutableFloatState,
    panelOffset: State<Float>,
    dampedDragAnimation: DampedDragAnimation,
    currentIndex: MutableIntState,
    highlightIndex: () -> Int,
    onTabClick: (Int) -> Unit,
    wallpaperBackdrop: Backdrop,
    tabsBackdrop: LayerBackdrop,
    config: GlassConfig,
    thick: GlassMaterialSpec,
    colors: GlassColorScheme,
    interactiveHighlight: InteractiveHighlight,
) {
    Box(modifier = modifier) {
        BoxWithConstraints(
            contentAlignment = Alignment.CenterStart,
        ) {
            // 格宽由 padding(horizontal = TabPad) 决定 ⇒ 这里必须用 TabPad * 2f 单一来源，
            // 否则改 TabPad 时与胶囊 translationX 静默漂移。
            val tabWidth = with(density) {
                (constraints.maxWidth.toFloat() - (TabPad * 2f).toPx()) / tabsCount
            }
            // 窄容器（分屏 / 自由窗口）单项宽度跌破 48dp 触摸标准时退化为纯图标
            // （此处 56.dp 是最小宽度阈值，与 TabCapsuleHeight 仅数值巧合）。
            val compactTabs = with(density) { (tabWidth.toDp()) < 56.dp }
            // 带守卫的写入：值没变不触发失效（避免组合期写状态的重组循环）。
            if (tabWidthState.floatValue != tabWidth) tabWidthState.floatValue = tabWidth
            val maxWidthPx = constraints.maxWidth.toFloat()
            if (containerWidthState.floatValue != maxWidthPx) containerWidthState.floatValue = maxWidthPx

            // 两行（可见 / 回显）共用同一份内容 lambda：保证可见行与回显行逐帧一致。
            val tabsContent: @Composable RowScope.(Boolean) -> Unit = { isEchoRow ->
                LiquidTabRowContent(
                    tabs = tabs,
                    highlightIndex = highlightIndex,
                    currentIndex = { currentIndex.intValue },
                    compactTabs = compactTabs,
                    isEchoRow = isEchoRow,
                    onTabClick = onTabClick,
                )
            }

            // 内层 wrapper：只承载 panelOffset 平移，把视觉三层整体平移（每帧只 1 个 layer
            // 失效）。`contentAlignment = CenterStart` **必须保留**：胶囊是
            // `fillMaxWidth(1/tabsCount) × 56dp`，不居起点会贴顶。
            Box(
                modifier = Modifier
                    .graphicsLayer { translationX = panelOffset.value }
                    .fillMaxWidth(),
                contentAlignment = Alignment.CenterStart,
            ) {
                LiquidTabPanelLayer(
                    tabsContent = tabsContent,
                    dampedDragAnimation = dampedDragAnimation,
                    wallpaperBackdrop = wallpaperBackdrop,
                    config = config,
                    thick = thick,
                    colors = colors,
                    interactiveHighlight = interactiveHighlight,
                )
                LiquidTabEchoLayer(
                    tabsContent = tabsContent,
                    dampedDragAnimation = dampedDragAnimation,
                    wallpaperBackdrop = wallpaperBackdrop,
                    tabsBackdrop = tabsBackdrop,
                    config = config,
                    thick = thick,
                    colors = colors,
                    interactiveHighlight = interactiveHighlight,
                )
                LiquidTabCapsuleLayer(
                    tabsCount = tabsCount,
                    isLtr = isLtr,
                    tabWidthState = tabWidthState,
                    containerWidthState = containerWidthState,
                    dampedDragAnimation = dampedDragAnimation,
                    wallpaperBackdrop = wallpaperBackdrop,
                    tabsBackdrop = tabsBackdrop,
                    config = config,
                    thick = thick,
                    colors = colors,
                    interactiveHighlight = interactiveHighlight,
                )
            }

            // 静态手势宿主：必须是**最后一个兄弟**（z 序最上），见其 KDoc。
            LiquidTabDragHostSurface(dampedDragAnimation)
        }
    }
}
