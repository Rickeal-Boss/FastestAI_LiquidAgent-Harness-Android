package com.rickeal.liquidharness.core.design

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.rickeal.liquidharness.core.design.liquid.interactive.InteractiveHighlight

/**
 * 悬浮玻璃顶栏：导航 / 标题 / actions 三段独立（段间 8dp），标题段可关玻璃并做折叠动效。
 *
 * W134 用户订正（W129 语义的最终形态，两份外审 P1-1 修复）：reveal 进度 p 0→1 时
 * 三段横向向屏幕水平中心汇聚并**在可见窗内**（[DRAWER_REVEAL_CONVERGE_WINDOW_P] 前，
 * 抽屉盖住中心之前）完全融合为一枚居中小胶囊 —— ☰/actions 边汇聚边淡出、标题文字
 * 渐隐，终态只剩 56dp 小胶囊（几何量在 [RevealTopBarRow] 的 layout 阶段现读 provider，
 * 零重组；p=0 与旧 Row 逐项等价）。
 */
@Composable
fun GlassTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    titleAlignment: Alignment.Horizontal = Alignment.Start,
    /** false = 标题段不挂液体玻璃（只留文字；设置页无玻璃大标题 W128）。 */
    titleGlass: Boolean = true,
    /** 非 null = 折叠动效：0f 标题居中 → 1f 左对齐且副标题淡出（逐帧现读，无重组）。 */
    collapseProgress: (() -> Float)? = null,
    /** 非 null = 标题胶囊可点（W129 端点切换入口；按压走同一 InteractiveHighlight）。 */
    onTitleClick: (() -> Unit)? = null,
    titleClickLabel: String? = null,
) {
    val colors = LocalGlassColors.current
    val tokens = LocalGlassTokens.current
    val animationScope = rememberCoroutineScope()
    val reduceMotion = LocalGlassConfig.current.reduceMotion
    val interactiveHighlight = remember(animationScope, reduceMotion) {
        InteractiveHighlight(
            animationScope = animationScope,
            continuousOnVertical = true,
            reduceMotion = reduceMotion,
        )
    }
    // W130 / H 线顶栏消隐：抽屉滑出时三段错峰（导航→标题→actions）模糊淡出。
    // 段数按实际渲染计；无 provider 或进度 0 = 原样零成本（见 DrawerReveal.kt）。
    val hasNav = navigationIcon != null
    val hasActions = actions != null
    val revealCount = (if (hasNav) 1 else 0) + 1 + (if (hasActions) 1 else 0)
    val titleRevealIndex = if (hasNav) 1 else 0
    val titleClick = if (onTitleClick == null) Modifier else Modifier.clickable(
        interactionSource = null, indication = null, onClickLabel = titleClickLabel,
        role = Role.Button, onClick = onTitleClick,
    )
    val titleSurface = if (titleGlass) {
        // 只挂 gestureModifier；clickable 必须在 gestureModifier 之前（Kyant0 原序）。
        Modifier.liquidGlass(
            material = GlassMaterial.ULTRA_THIN,
            cornerRadius = tokens.radiusFull,
            refractionHeight = 24.dp,
            refractionAmount = 24.dp,
            dispersion = false,
            pressProgress = { interactiveHighlight.pressProgress },
            layerBlock = pressLayerBlock(interactiveHighlight = interactiveHighlight, maxScale = 4.dp),
            // W139 P2-1：照片态副标题（onGlassSubtle）护读实底。
            photoGuard = true,
        ).then(titleClick).then(interactiveHighlight.gestureModifier)
    } else {
        titleClick
    }
    Column(modifier = modifier.fillMaxWidth()) {
        // W134：三段在可见窗内汇聚并融合为居中小胶囊（见 RevealTopBarRow）。
        RevealTopBarRow(
            revealCount = revealCount,
            titleRevealIndex = titleRevealIndex,
            navigationIcon = navigationIcon,
            actions = actions,
            titleModifier = Modifier
                .heightIn(min = tokens.topBarHeight)
                .then(titleSurface)
                .padding(horizontal = 6.dp),
        ) {
            Column(
                modifier = Modifier
                    // W134：标题文字随胶囊收窄渐隐，终态只剩干净的小胶囊玻璃。
                    .drawerRevealContentFade()
                    .fillMaxWidth().padding(horizontal = 2.dp),
                horizontalAlignment = if (collapseProgress == null) titleAlignment else Alignment.Start,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onGlass,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = titleAlignOf(collapseProgress, titleAlignment),
                    modifier = Modifier.collapseLineShift(collapseProgress),
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onGlassSubtle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = titleAlignOf(collapseProgress, titleAlignment),
                        modifier = Modifier
                            .collapseLineShift(collapseProgress)
                            .then(
                                if (collapseProgress == null) Modifier else Modifier.graphicsLayer {
                                    alpha = 1f - collapseProgress().coerceIn(0f, 1f)
                                },
                            ),
                    )
                }
            }
        }
    }
}

/**
 * 顶栏三段行（W134 定形）：`p` 0→1 时 ☰ 向右、actions 向左滑向屏幕水平中心，标题胶囊
 * 同时收窄到 [DRAWER_REVEAL_MERGE_WIDTH_DP]，三段**在可见窗内**（抽屉盖住中心前）融合
 * 为一个居中的小胶囊 —— nav/actions 边汇聚边淡出（[revealConvergeFadeOut]）、标题文字
 * 渐隐，终态只剩小胶囊。
 *
 * `p` 在 **layout 阶段**现读 provider（alpha/blur 另走 [drawerReveal] 的 draw 阶段）⇒
 * 零重组；无 provider ⇒ p=0，place 结果与原 Row（spacedBy 8dp + weight(1f)）逐像素
 * 等价（等价性由 [revealTopBarGeometry] 的 JVM 判据钉住，DrawerRevealTest）。
 */
@Composable
private fun RevealTopBarRow(
    revealCount: Int,
    titleRevealIndex: Int,
    navigationIcon: (@Composable () -> Unit)?,
    actions: (@Composable RowScope.() -> Unit)?,
    titleModifier: Modifier,
    titleContent: @Composable () -> Unit,
) {
    val tokens = LocalGlassTokens.current
    val reveal = LocalDrawerRevealProgress.current
    val windowP = LocalDrawerRevealConvergeWindow.current
    Layout(
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .heightIn(min = tokens.topBarHeight),
        content = {
            if (navigationIcon != null) {
                // 独立圆玻璃由内容自带，间隙由 measure 的 gap 统一；消隐错峰第 0 段。
                // W134：convergeFade —— 几何汇聚段在收束点前淡出，终态只剩标题胶囊。
                Box(
                    modifier = Modifier.drawerReveal(
                        index = 0, count = revealCount, convergeFade = true,
                    ),
                ) { navigationIcon() }
            }
            Box(
                // W134：标题段不再消隐 —— 胶囊是「融合」的终态可见物；文字淡出由
                // titleContent 里的 drawerRevealContentFade 承担。
                modifier = titleModifier,
                // 旧 Row 的 verticalAlignment = CenterVertically 等价：标题列在段高内垂直居中。
                contentAlignment = Alignment.CenterStart,
            ) { titleContent() }
            if (actions != null) {
                Row(
                    modifier = Modifier.drawerReveal(
                        index = titleRevealIndex + 1, count = revealCount, convergeFade = true,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            }
        },
    ) { measurables, constraints ->
        // 几何量取全局 reveal p，经可见窗映射（revealTopBarGeometry 内部）——
        // 融合在抽屉盖住中心前完成（W134 P1-1）。
        val p = reveal?.invoke() ?: 0f
        val hasNav = navigationIcon != null
        val hasActions = actions != null
        val w = constraints.maxWidth
        val gap = 8.dp.roundToPx()
        val loose = Constraints(maxWidth = w, maxHeight = constraints.maxHeight)
        var next = 0
        val navP = if (hasNav) measurables[next++].measure(loose) else null
        val titleMeasurable = measurables[next++]
        val actP = if (hasActions) measurables[next].measure(loose) else null
        val navW = navP?.width ?: 0
        val actW = actP?.width ?: 0
        // 布局算式抽成纯函数（W134 P3-3）：p=0 等价旧 Row、可见窗终点三段中心重合、
        // 单调 —— 全部由 DrawerRevealTest 钉住，本 Layout 只做「量 + 调它 + place」。
        val geo = revealTopBarGeometry(
            w = w,
            navW = navW,
            actW = actW,
            gap = gap,
            hasNav = hasNav,
            hasActions = hasActions,
            mergeW = DRAWER_REVEAL_MERGE_WIDTH_DP.dp.roundToPx(),
            progress = p,
            windowP = windowP,
        )
        val titleP = titleMeasurable.measure(
            Constraints(minWidth = geo.titleW, maxWidth = geo.titleW, maxHeight = constraints.maxHeight),
        )
        val height = maxOf(navP?.height ?: 0, titleP.height, actP?.height ?: 0, constraints.minHeight)
            .coerceAtMost(constraints.maxHeight)
        layout(w, height) {
            navP?.placeRelative(geo.navX.roundToInt(), (height - navP.height) / 2)
            titleP.placeRelative(geo.titleX.roundToInt(), (height - titleP.height) / 2)
            actP?.placeRelative(geo.actionsX.roundToInt(), (height - actP.height) / 2)
        }
    }
}

/**
 * 折叠标题的**逐行**偏移（W131 P2 修复）：旧实现把整列当一块居中，列宽由最宽行
 * （副标题）决定，短行（标题）被列内 `Alignment.Start` 钉在列左缘 ⇒ 0f 时标题中心
 * 361 ≠ 副标题中心 540（外审像素实测）。现在每行自己撑满可用宽、按**自身宽度**算
 * 偏移 `(maxW − w) × 0.5 × (1 − p)`：0f 行内居中 → 1f 左对齐，与 KDoc 口径一致。
 * layout 测量阶段现读闭包，无重组；null（无折叠动效）原样返回。
 */
private fun Modifier.collapseLineShift(collapse: (() -> Float)?): Modifier {
    if (collapse == null) return this
    return layout { measurable, constraints ->
        val maxW = constraints.maxWidth
        val p = collapse().coerceIn(0f, 1f)
        val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = maxW))
        layout(maxW, placeable.height) {
            placeable.place(((maxW - placeable.width) * 0.5f * (1f - p)).roundToInt(), 0)
        }
    }
}

/** 标题对齐：无折叠动效时按入参（Start/End/Center），有折叠动效时恒左对齐。 */
private fun titleAlignOf(collapse: (() -> Float)?, alignment: Alignment.Horizontal): TextAlign =
    if (collapse == null) alignment.toTextAlign() else TextAlign.Start

/** 横向 Alignment → TextAlign（未识别回退 Start）。 */
private fun Alignment.Horizontal.toTextAlign(): TextAlign = when (this) {
    Alignment.Start -> TextAlign.Start
    Alignment.End -> TextAlign.End
    Alignment.CenterHorizontally -> TextAlign.Center
    else -> TextAlign.Start
}

/** 底部玻璃栏外圈纵向留边（W129：ChatInputSlot 贴坞按钮底对齐需减去该值；横向 16dp 保净空）。 */
val GlassBottomBarVerticalMargin = 6.dp

/** 底部玻璃栏（导航 / 输入栏容器）：刻意不接跟手手势，大面积容器关色散。 */
@Composable
fun GlassBottomBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val tokens = LocalGlassTokens.current
    Row(
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = GlassBottomBarVerticalMargin)
            .heightIn(min = tokens.bottomBarHeight)
            .liquidGlass(
                material = GlassMaterial.THICK,
                cornerRadius = tokens.radiusXl,
                // 全宽大面积：关色散（7 次采样）。折射仍开，用 THICK 材质自带的 16/28。
                dispersion = false,
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
