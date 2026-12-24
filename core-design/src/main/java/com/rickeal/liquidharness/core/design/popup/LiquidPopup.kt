package com.rickeal.liquidharness.core.design.popup

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.rickeal.liquidharness.core.design.GlassDefaults
import com.rickeal.liquidharness.core.design.GlassMaterial
import com.rickeal.liquidharness.core.design.LiquidGlassSurface
import com.rickeal.liquidharness.core.design.LocalGlassColors
import com.rickeal.liquidharness.core.design.LocalGlassConfig
import com.rickeal.liquidharness.core.design.liquid.EmptyBackdrop
import com.rickeal.liquidharness.core.design.liquid.LocalBackdrop
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * blob 弹出的内容淡入映射与弹簧规格（W126 批A / ⑩）：双轴弹簧不同步形成「蛋形」，
 * 内容延迟淡入；纯函数与常量供 JVM 判据（LiquidPopupTest）。
 */
object LiquidPopupProgress {

    /** 纵向先行量（ms）：两轴相位差 = 「纵向蛋形」来源。 */
    const val SCALE_Y_LEAD_MS: Int = 40

    /** 内容 late-fade 起点（两轴最小 scale 达该值后才渐显）。 */
    const val CONTENT_ALPHA_START: Float = 0.35f

    /** 起跳 / 收回的可见 scale 下限（首帧 = 触发钮大小的圆角块，不是零尺寸点）。 */
    const val SCALE_FLOOR: Float = 0.18f

    /** 面板整体不透明度：scale 从 [SCALE_FLOOR] 到 1 的线性映射（到下限即全透明）。 */
    fun panelAlpha(scale: Float): Float =
        ((scale - SCALE_FLOOR) / (1f - SCALE_FLOOR)).coerceIn(0f, 1f)

    /**
     * anchor（主窗口坐标 px）→ 面板内 [TransformOrigin]（P1 坐标系修正）：
     * 全屏根实测 rootOrigin + 面板实测 panelOrigin/panelSize；panelSize=0 兜底中心，
     * 越界 clamp 到 [0,1]。
     */
    fun pivotFractionOf(
        anchor: Offset,
        rootOrigin: Offset,
        panelOrigin: Offset,
        panelSize: Offset,
    ): TransformOrigin {
        if (panelSize.x <= 0f || panelSize.y <= 0f) return TransformOrigin(0.5f, 0.5f)
        val anchorInPopup = anchor - rootOrigin
        return TransformOrigin(
            pivotFractionX = ((anchorInPopup.x - panelOrigin.x) / panelSize.x).coerceIn(0f, 1f),
            pivotFractionY = ((anchorInPopup.y - panelOrigin.y) / panelSize.y).coerceIn(0f, 1f),
        )
    }

    /**
     * 右对齐放置 + 屏内 clamp：面板右缘对齐 anchor.x、顶边 = anchor.y + gap（TopEnd 基准）；
     * x 夹在 [margin, rootWidth − margin] 内（W128：W127 溢出菜单左缘被裁 4dp 的回归）。
     */
    fun placementOffsetTopEnd(
        anchorX: Float,
        anchorY: Float,
        rootWidthPx: Int,
        panelWidthPx: Int,
        gapPx: Float,
        marginPx: Float,
    ): IntOffset {
        val rawX = anchorX - rootWidthPx
        val minOffset = marginPx - (rootWidthPx - panelWidthPx)
        val maxOffset = panelWidthPx - marginPx
        val x = if (minOffset <= maxOffset) rawX.coerceIn(minOffset, maxOffset) else rawX
        return IntOffset(x = x.roundToInt(), y = (anchorY + gapPx).roundToInt())
    }

    /**
     * W140 D：左下锚点的「向上展开」放置（附件菜单）—— 左缘对齐 anchor.x、底边 = anchor.y − gap
     * （面板整体落在锚点上方，底边贴 anchor 上留 gap）；x 夹在 [margin, rootWidth − panelWidth − margin]，
     * y 下界夹 marginPx（W141：锚点靠顶/面板过高时不落到屏外；向下翻转需锚点高度，未做）。
     * 与 [placementOffsetTopEnd]（TopEnd 向下展开，不需要面板高）对称；本模式必须给 panelHeightPx。
     */
    fun placementOffsetBottomStart(
        anchorX: Float,
        anchorY: Float,
        rootWidthPx: Int,
        panelWidthPx: Int,
        panelHeightPx: Int,
        gapPx: Float,
        marginPx: Float,
    ): IntOffset {
        val minOffset = marginPx
        val maxOffset = rootWidthPx - panelWidthPx - marginPx
        val x = if (minOffset <= maxOffset) anchorX.coerceIn(minOffset, maxOffset) else anchorX
        return IntOffset(
            x = x.roundToInt(),
            y = (anchorY - gapPx - panelHeightPx).coerceAtLeast(marginPx).roundToInt(),
        )
    }

    /** 入场位移量（dp）：面板自触发钮方向「落下」，与 scale 同源弹簧、收回反向（W134/C2）。 */
    const val ENTRY_DRIFT_DP: Float = 8f

    /**
     * 入场位移（px）：scale 从 [SCALE_FLOOR] → 1 时 driftPx → 0（与两轴弹簧同源、
     * 同函数族，供 JVM 判据钉端点/单调）。
     */
    fun entryTranslationY(scale: Float, driftPx: Float): Float {
        val t = ((scale - SCALE_FLOOR) / (1f - SCALE_FLOOR)).coerceIn(0f, 1f)
        return driftPx * (1f - t)
    }

    /** 内容 alpha：两轴最小 scale 从 [CONTENT_ALPHA_START] 到 1f 的 smoothstep（端点斜率 0）。 */
    fun contentAlpha(scale: Float): Float {
        val t = ((scale - CONTENT_ALPHA_START) / (1f - CONTENT_ALPHA_START)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    /** 纵向弹簧：刚度更大 + 欠阻尼 ⇒ 先到位且过冲更明显。 */
    fun scaleYSpec() = spring<Float>(dampingRatio = 0.7f, stiffness = 500f)

    /** 横向弹簧：稍软一档，追赶纵向形成蛋形窗口。 */
    fun scaleXSpec() = spring<Float>(dampingRatio = 0.7f, stiffness = 400f)

    /** 面板距屏幕左右缘的最小留白（W128 溢出菜单左缘被裁的 clamp）。 */
    val SCREEN_MARGIN: Dp = 16.dp

    /** 收回：两轴同步临界 tween（无过冲）。 */
    fun dismissSpec() = tween<Float>(durationMillis = 180, easing = FastOutSlowInEasing)
}

/**
 * ⑩ LiquidPopup：从触发锚点以 blob 形变展开的玻璃弹出面板。
 * - 面板从 [anchor]（窗口坐标 px）以 TransformOrigin 做不对称双轴弹簧 scale，内容按
 *   两轴最小 scale 延迟淡入；reduceMotion 跳过动画；点面板外 = [onDismiss]。
 * - 关闭流程：调用方把 [visible] 置 false → 播收回动画 → 结束才停止组合（调用方须保持
 *   本组件持续组合，不要外面套 `if (visible)` 短路）。
 * - 独立窗口 backdrop：Popup 跑在独立窗口，玻璃恒退化为 tint+rim
 *   （`LocalBackdrop provides EmptyBackdrop`）。
 *
 * @param anchor 触发点在窗口坐标系 px 位置的延迟读取 lambda（只在 offset/graphicsLayer 阶段现读，零重组）。
 * @param focusable 是否抢占焦点（溢出菜单传 true，非模态面板默认 false）。
 * @param placeAtAnchor 右缘对齐 anchor.x、顶边 = anchor.y + anchorGap。
 * @param placeAboveAnchor 左缘对齐 anchor.x、底边 = anchor.y − anchorGap（向上展开；附件菜单）。
 * @param anchorGap 面板顶边与锚点的间距（默认 6dp）。
 */
@Composable
fun LiquidPopup(
    visible: Boolean,
    anchor: () -> Offset,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.BottomStart,
    popupOffset: IntOffset = IntOffset.Zero,
    panelModifier: Modifier = Modifier,
    focusable: Boolean = false,
    placeAtAnchor: Boolean = false,
    placeAboveAnchor: Boolean = false,
    anchorGap: Dp = 6.dp,
    content: @Composable () -> Unit,
) {
    // render：是否仍要组合（含收回动画期间）。
    var render by remember { mutableStateOf(visible) }
    // 起跳 / 收回都落到可见下限（参考视频首帧是按钮大小的圆角块，不是零尺寸点）。
    val scaleYAnim = remember { Animatable(if (visible) 1f else LiquidPopupProgress.SCALE_FLOOR) }
    val scaleXAnim = remember { Animatable(if (visible) 1f else LiquidPopupProgress.SCALE_FLOOR) }
    val reduceMotion = LocalGlassConfig.current.reduceMotion

    LaunchedEffect(visible) {
        when {
            visible -> {
                render = true
                if (reduceMotion) {
                    scaleYAnim.snapTo(1f)
                    scaleXAnim.snapTo(1f)
                } else {
                    coroutineScope {
                        launch { scaleYAnim.animateTo(1f, LiquidPopupProgress.scaleYSpec()) }
                        // 纵向先行：横向晚 [SCALE_Y_LEAD_MS] 启动，追赶窗口内两轴不同步 = 蛋形。
                        delay(LiquidPopupProgress.SCALE_Y_LEAD_MS.toLong())
                        launch { scaleXAnim.animateTo(1f, LiquidPopupProgress.scaleXSpec()) }
                    }
                }
            }
            render -> {
                if (reduceMotion) {
                    scaleYAnim.snapTo(LiquidPopupProgress.SCALE_FLOOR)
                    scaleXAnim.snapTo(LiquidPopupProgress.SCALE_FLOOR)
                } else {
                    coroutineScope {
                        launch {
                            scaleYAnim.animateTo(
                                LiquidPopupProgress.SCALE_FLOOR,
                                LiquidPopupProgress.dismissSpec(),
                            )
                        }
                        launch {
                            scaleXAnim.animateTo(
                                LiquidPopupProgress.SCALE_FLOOR,
                                LiquidPopupProgress.dismissSpec(),
                            )
                        }
                    }
                }
                render = false
            }
        }
    }
    if (!render) return

    Popup(
        alignment = Alignment.TopStart,
        offset = IntOffset.Zero,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = focusable),
    ) {
        LiquidPopupContent(
            anchor = anchor,
            onDismiss = onDismiss,
            modifier = modifier,
            alignment = alignment,
            popupOffset = popupOffset,
            panelModifier = panelModifier,
            placeAtAnchor = placeAtAnchor,
            placeAboveAnchor = placeAboveAnchor,
            anchorGap = anchorGap,
            scaleYAnim = scaleYAnim,
            scaleXAnim = scaleXAnim,
            content = content,
        )
    }
}

/** [LiquidPopup] 的弹出层内容（外提守 G11）：EmptyBackdrop + 全屏根实测 + blob 面板。 */
@Composable
private fun LiquidPopupContent(
    anchor: () -> Offset,
    onDismiss: () -> Unit,
    modifier: Modifier,
    alignment: Alignment,
    popupOffset: IntOffset,
    panelModifier: Modifier,
    placeAtAnchor: Boolean,
    placeAboveAnchor: Boolean,
    anchorGap: Dp,
    scaleYAnim: Animatable<Float, AnimationVector1D>,
    scaleXAnim: Animatable<Float, AnimationVector1D>,
    content: @Composable () -> Unit,
) {
    // P0：Popup 是独立窗口，主窗口录制的壁纸层在这里对不齐也用不上（与
    // LiquidDialog 同一结论）⇒ 恒 EmptyBackdrop，玻璃退化为 tint+rim。
    val colors = LocalGlassColors.current
    val view = LocalView.current
    CompositionLocalProvider(LocalBackdrop provides EmptyBackdrop) {
        // 弹出层全屏根的屏幕坐标与尺寸（W128：placeAtAnchor 的 anchor 也是屏幕坐标）。
        var rootOrigin by remember { mutableStateOf(Offset.Zero) }
        var rootSize by remember { mutableStateOf(IntSize.Zero) }
        // 面板左上角的窗口坐标与尺寸（用于把 anchor 换算成面板内的 TransformOrigin）。
        var panelOrigin by remember { mutableStateOf(Offset.Zero) }
        var panelSize by remember { mutableStateOf(Offset.Zero) }
        // 锚点偏移与变换原点均在 offset/graphicsLayer 阶段现读（首帧未实测回退 popupOffset，alpha=0 不可见）。
        val resolvedAlignment = when {
            placeAtAnchor -> Alignment.TopEnd
            placeAboveAnchor -> Alignment.TopStart
            else -> alignment
        }
        // 全屏透明层：点面板外 = 收起（占住点击，防止穿透到底下内容）。
        // W134/B1：不再压暗底层 —— scrim 已删（层级感由面板实底 + 自带阴影承担）。
        Box(
            modifier = modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    rootSize = coords.size
                    val loc = IntArray(2)
                    view.getLocationOnScreen(loc)
                    rootOrigin = Offset(loc[0].toFloat(), loc[1].toFloat())
                }
                .clickable(interactionSource = null, indication = null, onClick = onDismiss),
        ) {
            Box(
                modifier = panelModifier
                    .align(resolvedAlignment)
                    .offset {
                        resolveAnchoredOffset(
                            anchor = anchor(),
                            rootOrigin = rootOrigin,
                            rootSize = rootSize,
                            panelSize = panelSize,
                            placeAtAnchor = placeAtAnchor,
                            placeAboveAnchor = placeAboveAnchor,
                            anchorGapPx = anchorGap.toPx(),
                            marginPx = LiquidPopupProgress.SCREEN_MARGIN.toPx(),
                            fallback = popupOffset,
                        )
                    }
                    .onGloballyPositioned { coords ->
                        panelOrigin = coords.positionInWindow()
                        panelSize = Offset(coords.size.width.toFloat(), coords.size.height.toFloat())
                    }
                    .graphicsLayer {
                        val scale = minOf(scaleXAnim.value, scaleYAnim.value)
                        transformOrigin = LiquidPopupProgress.pivotFractionOf(
                            anchor = anchor(),
                            rootOrigin = rootOrigin,
                            panelOrigin = panelOrigin,
                            panelSize = panelSize,
                        )
                        scaleX = scaleXAnim.value
                        scaleY = scaleYAnim.value
                        // W134/C2：入场位移轴（与 scale 同源弹簧）——自触发钮方向落下 8dp → 0。
                        translationY = LiquidPopupProgress.entryTranslationY(
                            scale, LiquidPopupProgress.ENTRY_DRIFT_DP.dp.toPx(),
                        )
                        // 收回「落到按钮块再淡出」：到下限时面板已全透明。
                        alpha = LiquidPopupProgress.panelAlpha(scale)
                    },
            ) {
                // W128：独立窗口只能走退化玻璃（tint 0.22 近透明）⇒ 补一层实底防底层文字穿透。
                Box(
                    modifier = Modifier.matchParentSize().background(
                        colors.glassTint.copy(alpha = 0.96f),
                        RoundedCornerShape(GlassDefaults.RadiusLg),
                    ),
                )
                LiquidGlassSurface(
                    modifier = Modifier,
                    material = GlassMaterial.REGULAR,
                    cornerRadius = GlassDefaults.RadiusLg,
                    capsule = false,
                ) {
                    Box(
                        modifier = Modifier.graphicsLayer {
                            alpha = LiquidPopupProgress.contentAlpha(minOf(scaleXAnim.value, scaleYAnim.value))
                        },
                    ) {
                        content()
                    }
                }
            }
        }
    }
}

/**
 * W140 D：锚点相对定位偏移（外提守 G11；W141 起 `internal` 供 JVM 判据）——
 * [placeAtAnchor] 右对齐向下展开（[LiquidPopupProgress.placementOffsetTopEnd]）；
 * [placeAboveAnchor] 左对齐向上展开（[LiquidPopupProgress.placementOffsetBottomStart]）；
 * 两者互斥（同时 true 直接 `require` 失败 —— W141 P3：不再静默取前者）；
 * 其余 / 首帧未实测（size 为 0 或任一维 ≤0）回退 [fallback]。
 */
internal fun resolveAnchoredOffset(
    anchor: Offset,
    rootOrigin: Offset,
    rootSize: IntSize,
    panelSize: Offset,
    placeAtAnchor: Boolean,
    placeAboveAnchor: Boolean,
    anchorGapPx: Float,
    marginPx: Float,
    fallback: IntOffset,
): IntOffset {
    require(!(placeAtAnchor && placeAboveAnchor)) { "placeAtAnchor and placeAboveAnchor are mutually exclusive" }
    return when {
        placeAtAnchor && rootSize != IntSize.Zero && panelSize.x > 0f && panelSize.y > 0f ->
            LiquidPopupProgress.placementOffsetTopEnd(
                anchorX = anchor.x - rootOrigin.x,
                anchorY = anchor.y - rootOrigin.y,
                rootWidthPx = rootSize.width,
                panelWidthPx = panelSize.x.roundToInt(),
                gapPx = anchorGapPx,
                marginPx = marginPx,
            )
        placeAboveAnchor && rootSize != IntSize.Zero && panelSize.x > 0f && panelSize.y > 0f ->
            LiquidPopupProgress.placementOffsetBottomStart(
                anchorX = anchor.x - rootOrigin.x,
                anchorY = anchor.y - rootOrigin.y,
                rootWidthPx = rootSize.width,
                panelWidthPx = panelSize.x.roundToInt(),
                panelHeightPx = panelSize.y.roundToInt(),
                gapPx = anchorGapPx,
                marginPx = marginPx,
            )
        else -> fallback
    }
}
