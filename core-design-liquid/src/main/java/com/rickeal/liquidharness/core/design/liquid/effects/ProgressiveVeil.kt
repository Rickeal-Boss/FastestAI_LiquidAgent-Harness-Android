package com.rickeal.liquidharness.core.design.liquid.effects

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toIntSize
import com.rickeal.liquidharness.core.design.liquid.Backdrop
import com.rickeal.liquidharness.core.design.liquid.LocalBackdrop
import com.rickeal.liquidharness.core.design.liquid.internal.recordLayer
import java.util.concurrent.atomic.AtomicReference

/** 遮盖带贴屏幕哪条边。顶 / 底共用同一套 [ProgressiveVeilDefaults] —— 这就是「统一视觉遮盖」。 */
enum class VeilEdge { Top, Bottom }

/** 遮盖强度随距离的衰减曲线：`t=0` 贴悬浮条（返回 1f），`t=1` 远端（必须 0f，否则带外留硬边）。 */
typealias VeilFalloff = (Float) -> Float

/** ⑪ 统一视觉遮盖参数族：顶 / 底两处必须取同一套值，改这里 = 改全局观感。 */
object ProgressiveVeilDefaults {
    /** 24dp：截图#2 的判据是「强模糊遮盖：轮廓在、不可辨」。`GlassMaterial` 的 3~12dp 是玻璃**自身**的「柔化」档（目的相反，不能当标尺）；同为「让背景不可读」的 `GlassConfig.overlayBlurRadius` 默认 20f，遮盖带比覆盖层窄、要在短距离内把字形抹掉 ⇒ 取略高。 */
    val BlurMax: Dp = 24.dp
    /** 32dp ≈ 顶栏玻璃条 `GlassTokens.topBarHeight`(56dp) 的 0.57 倍：截图#1 的雾化带落在胶囊自身高度的一半到三分之二；再高会在横屏手机 308dp 的窗口高度里把首条消息永久吃掉一大截。 */
    val VeilHeight: Dp = 32.dp
    /** 0.16f ≈ 顶栏 `GlassMaterial.ULTRA_THIN` backgroundAlpha(0.09) 的 1.8 倍：两张截图的雾化带都不是纯模糊（纯模糊在纯色壁纸上不可见），取同值则与玻璃条下缘分不出界，又远低于 `THICK` 的 0.72「实底」档。 */
    const val TintAlpha: Float = 0.16f
    /** smoothstep：两端斜率为 0 ⇒ 截图#1 那种「无可见起止硬边」；线性渐变归零处斜率突变，肉眼会把它读成带子的下缘。 */
    val FalloffCurve: VeilFalloff = { t ->
        val c = t.coerceIn(0f, 1f)
        1f - c * c * (3f - 2f * c)
    }
    /** 罩色。`core-design-liquid` 零业务依赖（G7）⇒ 拿不到主题配色，由宿主传主题玻璃底色。 */
    val Tint: Color = Color.White
}

/**
 * **渐进式微模糊悬浮遮盖**（⑨，路线 c = 统一 blur 层 + alpha 渐变 mask；可变半径需 AGSL，留后续按需升）。
 *
 * 只发射一个高 [veilHeight] 的 `Spacer` ⇒ **叠加层，不改布局**：宿主必须把它 `align` 到内容之上的兄弟节点。
 *
 * **面积 / 帧率**：遮盖带自身 = 屏宽 × 32dp，1080px@d3 ⇒ 1080×96 ≈ 10.4 万 px²、平板 2560px@d2 ⇒ 2560×64 ≈ 16.4 万 px² —— 恒低于 `GlassLayerBudget` 400 万上限两个数量级，故本组件不设预算守卫；真正的预算风险在宿主侧的内容录制层（视口全尺寸：1080×1800 ≈ 194 万 px²，平板 2560×1600 ≈ 410 万 px² **会超上限，而 `layerBackdrop` 没有守卫**）。每帧 = 内容重绘进录制层 + 一次 separable blur + mask 合成 + tint 渐变。
 *
 * **降级开关**：[enabled]=false 整个组件不发射（宿主传现役 `GlassConfig.enableBackdropBlur`，沿用既有 IME / 低端机路径，不新造）；[frozen]=true 静止帧缓存模糊（不再逐帧重录、只重放上一帧）。⚠️ **重放帧的失效条件只有尺寸变化**（W136 P2-3 订正：旧 KDoc「滚动中会冻在旧画面上」与真实语义相反）—— 静止期**内容**变更（换壁纸 / 预设 / 开关 / 主题 / 解码完成）与**位置**变化（veil 被移动，coordinates 变而尺寸不变）都会继续重放旧帧（W137 补注，三席复审 U7），宿主须在内容/位置可变的场景避免传 true（设置页 O1 因此于 W136 回退）；自动掉帧检测**未实现**，当前只能由宿主显式传 true。
 */
@Composable
fun ProgressiveVeil(
    modifier: Modifier = Modifier,
    backdrop: Backdrop = LocalBackdrop.current,
    edge: VeilEdge = VeilEdge.Top,
    blurMax: Dp = ProgressiveVeilDefaults.BlurMax,
    veilHeight: Dp = ProgressiveVeilDefaults.VeilHeight,
    tintAlpha: Float = ProgressiveVeilDefaults.TintAlpha,
    falloffCurve: VeilFalloff = ProgressiveVeilDefaults.FalloffCurve,
    tint: Color = ProgressiveVeilDefaults.Tint,
    enabled: Boolean = true,
    frozen: Boolean = false,
) {
    if (!enabled) return
    val blurLayer = rememberGraphicsLayer()
    // W196：saveLayer 空 Paint 复用（此前每帧新建；drawWithCache 的 onDrawBehind 逐帧执行）。
    val layerPaint = remember { Paint() }
    // 刻意用 AtomicReference 而不是 snapshot 状态：只在绘制阶段读写，状态写入会每次触发重绘失效。
    val recorded = remember { AtomicReference(IntSize.Zero) }
    // W172：coordinates 只在 draw 阶段读取 —— 用普通 AtomicReference + 自定义节点显式 invalidateDraw（W163/W171 同款纪律），
    // 避免 IME / 页签坞 / insets 位置变化时写组合态触发重组与 drawWithCache 重建（9 采样 + 3 套 Brush + BlurEffect）。
    val coordinates = remember { AtomicReference<LayoutCoordinates?>(null) }
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(veilHeight)
            .then(remember { VeilCoordinatesElement(coordinates) })
            .drawWithCache {
                val heightPx = size.height
                // 9 个采样（两端各 2 个落在斜率≈0 区，足够连续）；底边遮盖取 1-fraction。
                val stops = Array(9) { i -> val f = i / 8f; f to falloffCurve(if (edge == VeilEdge.Top) f else 1f - f) }
                // mask 只吃 src 的 alpha（DstIn），颜色本身无所谓；tint 走正常 SrcOver。
                val brush = { color: Color, k: Float -> Brush.verticalGradient(*Array(stops.size) { stops[it].first to color.copy(alpha = k * stops[it].second) }, startY = 0f, endY = heightPx) }
                val maskBrush = brush(Color.Black, 1f)
                val tintBrush = brush(tint, tintAlpha)
                blurLayer.renderEffect = BlurEffect(null, blurMax.toPx(), blurMax.toPx(), TileMode.Clamp)
                onDrawBehind {
                    val at = coordinates.get()
                    if (at != null && (!frozen || recorded.get() != size.toIntSize())) {
                        recordLayer(density = this, layer = blurLayer) {
                            with(backdrop) { drawBackdrop(this@recordLayer, at, null) }
                        }
                        recorded.set(size.toIntSize())
                    }
                    // W125 真机黑带根因：DstIn 必须画进**真离屏层**（saveLayer）—— 画进第二张 GraphicsLayer 的录制时 alpha 会丢。
                    drawContext.canvas.saveLayer(Rect(0f, 0f, size.width, size.height), layerPaint)
                    drawLayer(blurLayer)
                    drawRect(maskBrush, blendMode = BlendMode.DstIn)
                    drawContext.canvas.restore()
                    drawRect(tintBrush)
                }
            },
    )
}

/** W172：坐标只进 draw 阶段引用，位置变化显式 invalidateDraw，不写快照组合态。 */
private class VeilCoordinatesElement(
    private val coordinates: AtomicReference<LayoutCoordinates?>,
) : ModifierNodeElement<VeilCoordinatesNode>() {

    override fun create(): VeilCoordinatesNode = VeilCoordinatesNode(coordinates)
    override fun update(node: VeilCoordinatesNode) { node.coordinates = coordinates }
    override fun InspectorInfo.inspectableProperties() { name = "veilCoordinates" }
    override fun equals(other: Any?): Boolean =
        other is VeilCoordinatesElement && coordinates === other.coordinates
    override fun hashCode(): Int = System.identityHashCode(coordinates)
}

private class VeilCoordinatesNode(
    var coordinates: AtomicReference<LayoutCoordinates?>,
) : DrawModifierNode, GlobalPositionAwareModifierNode, Modifier.Node() {

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        this.coordinates.set(coordinates)
        invalidateDraw()
    }
    override fun ContentDrawScope.draw() { drawContent() }
}
