package com.rickeal.liquidharness.core.design

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 触发钮在开合弹窗时的「渐变 + 位移 + 放大」反馈（W134/C1 线）。
 *
 * ## 落点与形态
 *
 * - 开弹窗瞬间：spring 放大至 `1 + [TriggerFxSpec.SCALE_DELTA]`、向弹窗方向轻位移
 *   [TriggerFxSpec.DRIFT_DP]，白色高光全高渐变随进度淡入淡出（峰在中段，见
 *   [triggerHaloAlpha]）；收回反向。
 * - **graphicsLayer 形变不改布局边界** ⇒ 触发钮的 `onGloballyPositioned` 实测锚点
 *   不受影响（LiquidPopup 的 anchor 语义稳定）。
 * - `reduceMotion` 时 [snap] 直达（同 LiquidPopup / DrawerReveal 的无障碍纪律）。
 *
 * ## 判据（[GlassTriggerFxTest]）
 *
 * - [triggerHaloAlpha] 端点/峰值/单峰性（纯函数可 JVM 测）；
 * - [TriggerFxSpec.spec] 临界阻尼 + 刚度域（防退化成快档）；
 * - `liquidTriggerFx` 的 graphicsLayer 绑定 active、drawWithContent 高光、
 *   reduceMotion 分支为源码形态判据（调用点钉子在 feature-chat 模块）。
 */
object TriggerFxSpec {

    /** 稳态放大量（scale 1 → 1 + 该值，≈ 参考视频的「放大」反馈）。 */
    const val SCALE_DELTA: Float = 0.12f

    /** 向弹窗方向的位移（正值 = 向下；弹窗在触发钮下方）。 */
    val DRIFT_DP: Dp = 2.5.dp

    /** 高光淡入淡出的峰值 alpha（中段；两端为 0）。 */
    const val HALO_PEAK: Float = 0.25f

    /** 弹簧规格：临界阻尼（无过冲）+ 中低刚度（柔而不弹，感知 ≈200ms）。 */
    fun spec() = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 260f,
    )
}

/**
 * 高光 alpha 曲线：progress ∈ [0,1] 上 0 → [TriggerFxSpec.HALO_PEAK] → 0，
 * 峰在 0.5（4·p·(1−p)·PEAK，端点斜率非零但两次过零，视觉上是「一次淡入淡出」）。
 */
fun triggerHaloAlpha(progress: Float): Float {
    val p = progress.coerceIn(0f, 1f)
    return (4f * p * (1f - p) * TriggerFxSpec.HALO_PEAK).coerceIn(0f, TriggerFxSpec.HALO_PEAK)
}

/**
 * 给触发钮施加开合反馈：`active = true` = 弹窗已开（放大 + 位移 + 高光淡入淡出），
 * `false` = 收回反向。已含 reduceMotion 分支；无弹窗宿主时可传常量 false（零视觉）。
 */
@Composable
fun Modifier.liquidTriggerFx(active: Boolean): Modifier {
    val reduceMotion = LocalGlassConfig.current.reduceMotion
    val progress by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else TriggerFxSpec.spec(),
        label = "triggerFx",
    )
    return graphicsLayer {
        // GraphicsLayerScope 即 Density ⇒ .dp.toPx() 直接可用（同 DrawerReveal 变换族）。
        scaleX = 1f + TriggerFxSpec.SCALE_DELTA * progress
        scaleY = 1f + TriggerFxSpec.SCALE_DELTA * progress
        translationY = TriggerFxSpec.DRIFT_DP.toPx() * progress
    }.drawWithContent {
        drawContent()
        val alpha = triggerHaloAlpha(progress)
        if (alpha > 0f) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = alpha),
                        Color.Transparent,
                    ),
                    start = Offset(0f, size.height),
                    end = Offset(0f, 0f),
                ),
            )
        }
    }
}
