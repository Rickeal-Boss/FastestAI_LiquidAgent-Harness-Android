package com.rickeal.liquidharness.core.design

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 思考中的三点呼吸指示器（错相位 + 缩放，不用线性位移）。
 *
 * W166：3 点改由**单个 Canvas** 在 draw 期读 3 个动画 State 现值绘制（原 3 个
 * `graphicsLayer`+`background` 节点 = 每帧 3 次图层失效/3 个 RenderNode）；仍在用的
 * `rememberInfiniteTransition` 持续动画（流式轮次胶囊全程显示）每帧只失效这一个绘制节点。
 */
@Composable
fun GlassThinkingIndicator(
    modifier: Modifier = Modifier,
    // 文案由调用方传入（G16 的延伸：本模块不放用户可见文案）。null ⇒ 只渲染三点。
    label: String? = null,
) {
    val colors = LocalGlassColors.current
    val transition = rememberInfiniteTransition(label = "thinking")
    val dotSpec = RepeatMode.Reverse
    val dot0 = transition.animateFloat(
        initialValue = 0.55f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(620, 0, LinearEasing), dotSpec), label = "dot0",
    )
    val dot1 = transition.animateFloat(
        initialValue = 0.55f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(620, 130, LinearEasing), dotSpec), label = "dot1",
    )
    val dot2 = transition.animateFloat(
        initialValue = 0.55f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(620, 260, LinearEasing), dotSpec), label = "dot2",
    )
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 直径 7dp × 3 + 间距 8dp × 2 = 37dp；画布内圆心 (r + i×15dp, r)。draw 期读 .value ⇒ 零重组。
        Canvas(modifier = Modifier.size(width = 37.dp, height = 7.dp)) {
            val r = 3.5.dp.toPx()
            val step = 15.dp.toPx()
            drawCircle(colors.onGlassMuted, radius = r * dot0.value, center = Offset(r, r))
            drawCircle(colors.onGlassMuted, radius = r * dot1.value, center = Offset(r + step, r))
            drawCircle(colors.onGlassMuted, radius = r * dot2.value, center = Offset(r + step * 2, r))
        }
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onGlassSubtle,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
}

/**
 * 空态按钮排的单个动作。由调用方把导航/业务回调映射进来
 * （`:core-design` 不依赖导航库，见架构 §1.4）。
 */
data class GlassEmptyStateAction(
    val label: String,
    val onClick: () -> Unit,
)

/** 照片态空态护读带 alpha（浅色）。W137（三席复审 Q1）提为 const：实现与
 * WallpaperScrimContrastTest 同源消费，堵「判据硬编码同值、实现漂移不红」的缝隙。 */
internal const val GLASS_EMPTY_STATE_PLATE_ALPHA_LIGHT = 0.78f

/** 照片态空态护读带 alpha（深色）。 */
internal const val GLASS_EMPTY_STATE_PLATE_ALPHA_DARK = 0.88f

@Composable
fun GlassEmptyState(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    /**
     * 按钮排：非空时在 subtitle 下方渲染一行 [GlassButton]。
     * 空态不该只"告知"还得"给出口"——用户卡在空对话页时最需要的就是
     * 三条进入模型的路径，而不是一句干巴巴的提示。
     *
     * **建议 ≤2 个**：按钮按 `weight(1f)` 等分整行宽度，每枚的文字区随数量变窄，
     * 3 个以上会因 [GlassButton] 的单行约束而触发末尾省略号
     * （现役传 actions 的调用点 2 个：对话空态 / 沙箱错误横幅；随调用方增减，勿当不变量）。
     */
    actions: List<GlassEmptyStateAction> = emptyList(),
    action: (@Composable () -> Unit)? = null,
    /**
     * 竖向内边距。默认 40dp 是竖屏的呼吸量；**横屏手机（窗口高 COMPACT）必须收到
     * 16dp 一档** —— 实测 344dp 高的窗口里正文可视区只剩 ≈200dp，40dp 上下留白
     * 会把两个出口按钮顶出视口（真机截图：按钮被切成半截）。
     * 调用方按 `WindowSizeClass.height` 传值，本组件不自读窗口尺寸（core-design
     * 的纯展示组件不依赖窗口状态，便于预览与复用）。
     */
    verticalPadding: Dp = 40.dp,
) {
    val colors = LocalGlassColors.current
    // W136 P2-1：照片壁纸下空态文字直接压图（极端测试图 1.72~2.81:1）⇒ 加一条与照片
    // 无关的实底护读带（wallpaperSolid 单源，深浅色分档 —— 深色主题白字在亮色照片区
    // 需要更厚的底；alpha 常量与 WallpaperScrimContrastTest 同源，WCAG 模型见该判据）。
    val photoWallpaper = LocalWallpaperImage.current != null
    val plateAlpha = if (colors.isDark) GLASS_EMPTY_STATE_PLATE_ALPHA_DARK else GLASS_EMPTY_STATE_PLATE_ALPHA_LIGHT
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (photoWallpaper) {
                    Modifier.background(colors.wallpaperSolid.copy(alpha = plateAlpha))
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 32.dp, vertical = verticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.onGlassMuted,
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onGlassSubtle,
            )
        }
        if (actions.isNotEmpty()) {
            Row(
                modifier = Modifier
                    // weight 只有在 Row 自身有确定宽度时才生效 —— 不 fillMaxWidth 的话
                    // Row 是 wrapContent 宽度，weight 会被忽略，折行问题照旧。
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                for (item in actions) {
                    GlassButton(
                        text = item.label,
                        onClick = item.onClick,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        if (action != null) {
            Box(modifier = Modifier.padding(top = 10.dp)) { action() }
        }
    }
}
