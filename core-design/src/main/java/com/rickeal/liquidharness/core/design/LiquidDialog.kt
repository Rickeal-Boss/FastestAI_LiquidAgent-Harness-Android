package com.rickeal.liquidharness.core.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rickeal.liquidharness.core.design.liquid.EmptyBackdrop
import com.rickeal.liquidharness.core.design.liquid.LocalBackdrop
import com.rickeal.liquidharness.core.design.liquid.drawBackdrop
import com.rickeal.liquidharness.core.design.liquid.highlight.Highlight
import com.rickeal.liquidharness.core.design.liquid.shadow.InnerShadow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 液态弹窗（本仓唯一对话框组件）：自绘玻璃面板 + 进出场动画。
 * 独立窗口 ⇒ [LocalBackdrop] 恒 [EmptyBackdrop]、恒走退化路径（常驻 THICK 底色 +
 * accent 描边 + 常驻高光）；宽度自管（fillMaxWidth + 左右 20dp，usePlatformDefaultWidth=false）；
 * 背景深度模糊经 [LocalOverlayBlurState] 登记 SHELL 由 MainShell 处理（requestDismiss 提前归还）。
 * 入场 Animatable 0→1（scale 0.9→1 + alpha 0→1），出场播完再真正 dismiss；三条关闭路径汇入
 * [requestDismiss]。弹窗本体不挂按压手势（会破坏内容滚动）。
 *
 * @param actions 动作区在玻璃面板**外**（独立玻璃胶囊 + 8dp 间隔 + 按钮组错峰淡入，
 *   见 [DialogActions]）；回调 `dismiss` 必须先播完出场动画（调用方不可直接翻转显隐）。
 */
@Composable
fun LiquidDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    icon: ImageVector? = null,
    material: GlassMaterial = GlassMaterial.THICK,
    dismissOnClickOutside: Boolean = true,
    actions: (@Composable (dismiss: () -> Unit) -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    // 覆盖层根取 overlay 白族（只换 onGlass 三件套，玻璃本体像素不变）。
    val colors = LocalGlassColors.current.asOverlayColors()
    val tokens = LocalGlassTokens.current
    val spec = GlassMaterials.of(material)
    val density = LocalDensity.current
    // 覆盖层 scrim 透明度在组合期取值（draw lambda 不能读 CompositionLocal）。
    val overlayOpacity = LocalGlassConfig.current.overlayOpacity
    val reduceMotion = LocalGlassConfig.current.reduceMotion
    // 背景深度模糊登记令牌（由 MainShell 执行模糊）。
    val overlayBlur = LocalOverlayBlurState.current
    val blurToken = remember { Any() }

    // 窗口显隐 + 防重入 + 进出场进度。
    var visible by remember { mutableStateOf(true) }
    var dismissing by remember { mutableStateOf(false) }
    val appear = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    // 进场 0→1（弹簧规格取自 LocalLiquidMotion，须组合期读取）。
    val enterMotion = LocalLiquidMotion.current
    LaunchedEffect(enterMotion) {
        appear.animateTo(1f, LiquidMotion.floatSpring(enterMotion))
    }

    // 统一关闭入口：先播完出场动画再真正 dismiss。
    fun requestDismiss() {
        if (dismissing) return
        dismissing = true
        // 提前归还模糊登记（配出场动画）。
        overlayBlur.release(blurToken)
        scope.launch {
            appear.animateTo(0f, LiquidMotion.floatSpring(LiquidMotion.Snappy))
            visible = false
            onDismissRequest()
        }
    }

    if (!visible) return

    Dialog(
        onDismissRequest = { requestDismiss() },
        properties = DialogProperties(
            dismissOnClickOutside = dismissOnClickOutside,
            usePlatformDefaultWidth = false,
        ),
    ) {
        // 模糊登记兜底归还（挂 Dialog 内容生命周期）。
        DisposableEffect(overlayBlur, blurToken) {
            overlayBlur.acquire(blurToken, OverlayBlurScope.SHELL)
            onDispose { overlayBlur.release(blurToken) }
        }
        // 独立窗口：降级为 EmptyBackdrop。
        CompositionLocalProvider(
            LocalBackdrop provides EmptyBackdrop,
        ) {
            val radius = tokens.radiusXl
            val radiusPx = with(density) { radius.toPx() }
            val hasHeader = icon != null || title != null || subtitle != null

            // 面板 + actions 的总容器（外提见 [DialogShell]）。
            DialogShell(
                modifier = modifier,
                radius = radius,
                radiusPx = radiusPx,
                hasHeader = hasHeader,
                icon = icon,
                title = title,
                subtitle = subtitle,
                colors = colors,
                spec = spec,
                overlayOpacity = overlayOpacity,
                appear = appear,
                reduceMotion = reduceMotion,
                actions = actions,
                onDismiss = { requestDismiss() },
                content = content,
            )
        }
    }
}

/** 弹窗总容器（外提守 G11）：左右 20dp + 高度上限 90%（W88）+ 玻璃面板 + 面板外动作区。 */
@Composable
private fun DialogShell(
    modifier: Modifier,
    radius: Dp,
    radiusPx: Float,
    hasHeader: Boolean,
    icon: ImageVector?,
    title: String?,
    subtitle: String?,
    colors: GlassColorScheme,
    spec: GlassMaterialSpec,
    overlayOpacity: Float,
    appear: Animatable<Float, AnimationVector1D>,
    reduceMotion: Boolean,
    actions: (@Composable (dismiss: () -> Unit) -> Unit)?,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    // W88 横屏修正：高度上限 90% 窗口高（留 10% 遮罩可见）。
    @Suppress("ConfigurationScreenWidthHeight")
    val maxDialogHeight = (LocalConfiguration.current.screenHeightDp.dp * 0.9f)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .heightIn(max = maxDialogHeight),
    ) {
        CompositionLocalProvider(LocalGlassColors provides colors.asOverlayColors()) {
            LiquidDialogPanel(
                modifier = Modifier.weight(1f, fill = false),
                radius = radius,
                radiusPx = radiusPx,
                hasHeader = hasHeader,
                icon = icon,
                title = title,
                subtitle = subtitle,
                colors = colors,
                spec = spec,
                overlayOpacity = overlayOpacity,
                appear = appear,
                content = content,
            )
            if (actions != null) {
                Spacer(Modifier.height(8.dp))
                DialogActions(
                    onDismiss = onDismiss,
                    reduceMotion = reduceMotion,
                    actions = actions,
                )
            }
        }
    }
}

/**
 * 弹窗动作区（按钮拆开 v2）：独立玻璃胶囊按钮组，在玻璃面板外、留 8dp，右对齐；
 * 错峰淡入（延 50ms 后 180ms，reduceMotion 直达）。
 */
@Composable
private fun DialogActions(
    onDismiss: () -> Unit,
    reduceMotion: Boolean,
    actions: @Composable (dismiss: () -> Unit) -> Unit,
) {
    val actionAlpha = remember { Animatable(0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            actionAlpha.snapTo(1f)
        } else {
            delay(50)
            actionAlpha.animateTo(1f, tween(durationMillis = 180, easing = FastOutSlowInEasing))
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = actionAlpha.value },
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
    ) {
        // 把内部 dismiss 入口交给动作区：调用方用它关闭才能保住出场动画。
        actions { onDismiss() }
    }
}

/** 弹窗玻璃面板（actions 已移到面板外，结构判据钉此形态；绘制层序逐字未动）。 */
@Composable
private fun LiquidDialogPanel(
    modifier: Modifier,
    radius: Dp,
    radiusPx: Float,
    hasHeader: Boolean,
    icon: ImageVector?,
    title: String?,
    subtitle: String?,
    colors: GlassColorScheme,
    spec: GlassMaterialSpec,
    overlayOpacity: Float,
    appear: Animatable<Float, AnimationVector1D>,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .drawBackdrop(
                backdrop = EmptyBackdrop,
                shape = { RoundedCornerShape(radius) },
                // 退化路径：无 blur / lens（背景为空，采样不到任何像素）。
                effects = {},
                // 常驻高光（不随按压 —— 退化路径的承诺之一，与 LiquidBottomTabs 一致）。
                highlight = { Highlight.Default },
                // 外阴影让弹窗"浮"在遮罩之上；内阴影给玻璃厚度。
                // W132 柔光波：Shadow.Default（黑 0.10，叠 0.9 scrim 上不可见）改
                // DIALOG 档静态双层 —— contact 冷深 + accent 蓝 halo ≤20dp 封顶。
                shadow = { glassDialogShadow(colors, 1f) },
                innerShadow = { InnerShadow.Default },
                layerBlock = {
                    // 进出场：scale 0.9→1 + alpha 0→1。
                    val progress = appear.value
                    val scale = lerp(0.9f, 1f, progress)
                    scaleX = scale
                    scaleY = scale
                    alpha = progress
                },
                onDrawSurface = {
                    // 退化路径（背景恒 EmptyBackdrop）：常驻 THICK 底色 + accent 描边。
                    // 描边用 drawRoundRect + Stroke（半径 = radiusXl，与 shape 的
                    // RoundedCornerShape 完全一致），避免 drawOutline 的引用解析问题。
                    drawRect(colors.glassTint.copy(alpha = spec.backgroundAlpha))
                    drawRoundRect(
                        color = colors.accent.copy(alpha = 0.35f),
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                },
            )
            // 覆盖层 scrim（Wave 21）：插在 drawBackdrop（表面绘制）之后、内边距之前
            // —— 绘制层序上位于玻璃表面之上、内容之下，且覆盖整个面板（含内边距带）。
            // 用 drawBehind 而非 wrap Box：本文件层级是 Column 非 BoxScope。
            .drawBehind {
                // W128：双 Dialog 叠加实测上层透出下层文字（THICK tint .36 + scrim .45 仅遮挡 ~65%）；
                // scrim 保底 0.9（cfg overlayOpacity 仍可更高；W131 订正注释漂移 —— 旧注释写 0.8）。
                drawRect(colors.glassShadow.copy(alpha = maxOf(overlayOpacity, 0.9f)))
            }
            .padding(20.dp),
    ) {
        if (hasHeader) {
            LiquidDialogHeader(
                icon = icon,
                title = title,
                subtitle = subtitle,
                colors = colors,
            )
        }
        // 内容区可滚 + 弹性占位（W88）：超过上限时**只有内容区**滚动，
        // 头部与 actions 恒在可视区内（这是"够不到按钮"的真正解法）。
        // weight(fill = false)：内容短时保持原高度（不拉伸），长时吃掉剩余空间。
        Box(
            modifier = Modifier
                .padding(top = if (hasHeader) 12.dp else 0.dp)
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
        ) {
            content()
        }
    }
}

/** 弹窗头部：图标 + 标题 + 副标题。外提理由同上（G11）。 */
@Composable
private fun LiquidDialogHeader(
    icon: ImageVector?,
    title: String?,
    subtitle: String?,
    colors: GlassColorScheme,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                // 装饰性图标：语义由 title 承担，避免读两遍。
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(28.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onGlass,
                )
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onGlassMuted,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}
