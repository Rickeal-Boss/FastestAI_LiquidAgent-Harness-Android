package com.rickeal.liquidharness.core.design.liquid

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.ObserverModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.observeReads
import androidx.compose.ui.node.requireDensity
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.rickeal.liquidharness.core.design.liquid.backdrops.LayerBackdrop
import com.rickeal.liquidharness.core.design.liquid.highlight.Highlight
import com.rickeal.liquidharness.core.design.liquid.highlight.HighlightElement
import com.rickeal.liquidharness.core.design.liquid.internal.ShapeProvider
import com.rickeal.liquidharness.core.design.liquid.internal.recordLayer
import com.rickeal.liquidharness.core.design.liquid.platform.isRenderEffectSupported
import com.rickeal.liquidharness.core.design.liquid.shadow.InnerShadow
import com.rickeal.liquidharness.core.design.liquid.shadow.InnerShadowElement
import com.rickeal.liquidharness.core.design.liquid.shadow.Shadow
import com.rickeal.liquidharness.core.design.liquid.shadow.ShadowElement

private val DefaultHighlight = { Highlight.Default }
private val DefaultShadow = { Shadow.Default }
private val DefaultOnDrawBackdrop: DrawScope.(DrawScope.() -> Unit) -> Unit = { it() }

/** 纯背景绘制（不带高光/阴影）：只需要"背景 + 效果链"的场景用。 */
fun Modifier.drawPlainBackdrop(
    backdrop: Backdrop,
    shape: () -> Shape,
    effects: BackdropEffectScope.() -> Unit,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
    exportedBackdrop: LayerBackdrop? = null,
    onDrawBehind: (DrawScope.() -> Unit)? = null,
    onDrawBackdrop: DrawScope.(drawBackdrop: DrawScope.() -> Unit) -> Unit = DefaultOnDrawBackdrop,
    onDrawSurface: (DrawScope.() -> Unit)? = null,
    onDrawFront: (DrawScope.() -> Unit)? = null,
    effectsKey: Any? = null
): Modifier {
    val shapeProvider = ShapeProvider(shape)
    return this
        .then(if (layerBlock != null) Modifier.graphicsLayer(layerBlock) else Modifier)
        .then(
            DrawBackdropElement(
                backdrop, shapeProvider, effects, layerBlock, exportedBackdrop,
                onDrawBehind, onDrawBackdrop, onDrawSurface, onDrawFront, effectsKey
            )
        )
}

/** **液态玻璃主入口**：背景录制 → 效果链（blur/lens/色散/vibrancy）→ 玻璃本体 → 前景；顺序 onDrawBehind → onDrawBackdrop → onDrawSurface → drawContent → onDrawFront，缺层退化为「磨砂塑料」。端口自 Kyant0 backdrop 库（Apache-2.0）。 */
fun Modifier.drawBackdrop(
    backdrop: Backdrop,
    shape: () -> Shape,
    effects: BackdropEffectScope.() -> Unit,
    highlight: (() -> Highlight?)? = DefaultHighlight,
    shadow: (() -> Shadow?)? = DefaultShadow,
    innerShadow: (() -> InnerShadow?)? = null,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
    exportedBackdrop: LayerBackdrop? = null,
    onDrawBehind: (DrawScope.() -> Unit)? = null,
    onDrawBackdrop: DrawScope.(drawBackdrop: DrawScope.() -> Unit) -> Unit = DefaultOnDrawBackdrop,
    onDrawSurface: (DrawScope.() -> Unit)? = null,
    onDrawFront: (DrawScope.() -> Unit)? = null,
    effectsKey: Any? = null,
    /**
     * W218：是否启用 W159/W160 的滚动冻结窗（默认启用，既有调用点零变化）。
     * 冻结只拦「布局变化后 600ms 窗内」的纯布局驱动重录（贴旧层的前提是玻璃随被滚内容一起动）。
     * W218 真机复现的回显漂移真因是胶囊位移值未进 observed 面（无 stamp 来源、背景不重录），
     * 已修（effects 内读 value）；对**玻璃在静态内容上方滑动**的节点（底栏胶囊）传 false，
     * 是「窗内也不贴旧层」的防御纵深，并非该缺陷的根因修复。
     */
    freezeBackdrop: Boolean = true,
): Modifier {
    val shapeProvider = ShapeProvider(shape)
    return this
        .then(if (layerBlock != null) Modifier.graphicsLayer(layerBlock) else Modifier)
        .then(if (innerShadow != null) InnerShadowElement(shapeProvider, innerShadow) else Modifier)
        .then(if (shadow != null) ShadowElement(shapeProvider, shadow) else Modifier)
        .then(if (highlight != null) HighlightElement(shapeProvider, highlight) else Modifier)
        .then(
            DrawBackdropElement(
                backdrop, shapeProvider, effects, layerBlock, exportedBackdrop,
                onDrawBehind, onDrawBackdrop, onDrawSurface, onDrawFront, effectsKey, freezeBackdrop,
            )
        )
}

private class DrawBackdropElement(
    val backdrop: Backdrop,
    val shapeProvider: ShapeProvider,
    val effects: BackdropEffectScope.() -> Unit,
    val layerBlock: (GraphicsLayerScope.() -> Unit)?,
    val exportedBackdrop: LayerBackdrop?,
    val onDrawBehind: (DrawScope.() -> Unit)?,
    val onDrawBackdrop: DrawScope.(drawBackdrop: DrawScope.() -> Unit) -> Unit,
    val onDrawSurface: (DrawScope.() -> Unit)?,
    val onDrawFront: (DrawScope.() -> Unit)?,
    val effectsKey: Any? = null,
    val freezeBackdrop: Boolean = true,
) : ModifierNodeElement<DrawBackdropNode>() {

    override fun create(): DrawBackdropNode = DrawBackdropNode(
        backdrop = backdrop,
        shapeProvider = shapeProvider,
        effects = effects,
        layerBlock = layerBlock,
        exportedBackdrop = exportedBackdrop,
        onDrawBehind = onDrawBehind,
        onDrawBackdrop = onDrawBackdrop,
        onDrawSurface = onDrawSurface,
        onDrawFront = onDrawFront,
        effectsKey = effectsKey,
        freezeBackdrop = freezeBackdrop,
    )

    override fun update(node: DrawBackdropNode) {
        node.backdrop = backdrop
        node.shapeProvider = shapeProvider
        node.effects = effects
        node.layerBlock = layerBlock
        node.freezeBackdrop = freezeBackdrop
        if (node.exportedBackdrop != exportedBackdrop) {
            node.exportedBackdrop?.layerCoordinates = null
            node.exportedBackdrop = exportedBackdrop
        }
        node.onDrawBehind = onDrawBehind
        node.onDrawBackdrop = onDrawBackdrop
        node.onDrawSurface = onDrawSurface
        node.onDrawFront = onDrawFront
        // W144-F1：effectsKey 非空时结构比较——纯 content 重组（key 不变）跳过 invalidateDrawCache
        // ⇒ RenderEffect 链不重建、GPU pass 不重跑；null = 旧行为（每次重组重算）。
        if (effectsKey == null || node.effectsKey != effectsKey) {
            node.effectsKey = effectsKey
            node.invalidateDrawCache()
        }
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "drawBackdrop"
        properties["backdrop"] = backdrop
        properties["shapeProvider"] = shapeProvider
        properties["effects"] = effects
        properties["layerBlock"] = layerBlock
        properties["exportedBackdrop"] = exportedBackdrop
        properties["onDrawBehind"] = onDrawBehind
        properties["onDrawBackdrop"] = onDrawBackdrop
        properties["onDrawSurface"] = onDrawSurface
        properties["onDrawFront"] = onDrawFront
        properties["effectsKey"] = effectsKey
    }

    /** 稳定化 equals：只比 [backdrop]/[exportedBackdrop]（语义身份，换背景源必须重建节点）。
     * 其余字段变化由 [update] 全量重赋传导，行为无损（外审 1-A1）。 */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DrawBackdropElement) return false
        if (backdrop != other.backdrop) return false
        if (exportedBackdrop != other.exportedBackdrop) return false
        return true
    }

    override fun hashCode(): Int {
        var result = backdrop.hashCode()
        result = 31 * result + (exportedBackdrop?.hashCode() ?: 0)
        return result
    }
}

private class DrawBackdropNode(
    var backdrop: Backdrop,
    var shapeProvider: ShapeProvider,
    var effects: BackdropEffectScope.() -> Unit,
    var layerBlock: (GraphicsLayerScope.() -> Unit)?,
    var exportedBackdrop: LayerBackdrop?,
    var onDrawBehind: (DrawScope.() -> Unit)?,
    var onDrawBackdrop: DrawScope.(drawBackdrop: DrawScope.() -> Unit) -> Unit,
    var onDrawSurface: (DrawScope.() -> Unit)?,
    var onDrawFront: (DrawScope.() -> Unit)?,
    var effectsKey: Any? = null,
    var freezeBackdrop: Boolean = true,
) : LayoutModifierNode, DrawModifierNode, GlobalPositionAwareModifierNode,
    ObserverModifierNode, Modifier.Node() {

    private val effectScope = object : BackdropEffectScopeImpl() {
        override val shape: Shape get() = shapeProvider.innerShape
    }

    private var graphicsLayer: GraphicsLayer? = null

    /** W144-F1 合成缓存层（过 effect 后的贴图，纯 content 重绘 drawLayer(out)）；renderEffect 变/背景重录置 dirty，合成后清零。 */
    private var effectOutput: GraphicsLayer? = null
    private var effectDirty = true
    /** W145-F1 合成层自身输入指纹（戳+尺寸），与源层 record 键分离——缓存命中才真跳过重合成。 */
    private var effectOutputStamp = -1
    private var effectOutputSize = IntSize.Zero
    private val layoutLayerBlock: GraphicsLayerScope.() -> Unit = {
        clip = true
        shape = shapeProvider.shape
        compositingStrategy = CompositingStrategy.Offscreen
    }

    /** 超预算节点的「瘦」内容图层：只留裁剪/形状、不带 Offscreen（全高离屏纹理必失败，真机纯黑）；内容直进父显示列表，圆角裁剪仍生效。 */
    private val layoutLayerBlockLean: GraphicsLayerScope.() -> Unit = {
        clip = true
        shape = shapeProvider.shape
    }

    /** 降级日志只打一次，避免每帧刷屏；回到预算内自动复位。 */
    private var budgetDegraded = false

    private var layoutCoordinates: LayoutCoordinates? by mutableStateOf(null, neverEqualPolicy())

    private var padding by mutableFloatStateOf(0f)

    /** W142 性能：backdrop 录制缓存（键 = backdropStamp + 层尺寸；纯 content 变化两键不变 ⇒ 跳过重录与 blur）。 */
    private var backdropStamp = 0
    private var recordedStamp = -1

    /** W143（ⓒ-1 销账）：上次布局（位置+尺寸）；坐标未变不 bump 戳。 */
    private var lastLayout: Pair<Offset, IntSize>? = null

    /** W159/W160 冻结窗口：最后一次「布局变化」（位置或尺寸）的时刻（uptimeMillis；0 = 从未变化过）。 */
    private var lastBackdropLayoutAt = 0L

    /** W159/W195：解冻重绘的延迟回调（主线程 Handler；单次挂起 + 到期按剩余窗口重排）。 */
    private var unfreezeHandler: Handler? = null
    private val unfreezeRunnable: Runnable = Runnable {
        val remain = BACKDROP_FREEZE_WINDOW_MS - (SystemClock.uptimeMillis() - lastBackdropLayoutAt)
        if (remain > 0) unfreezeHandler?.postDelayed(unfreezeRunnable, remain) else invalidateDraw()
    }
    private val recordBackdropBlock: (DrawScope.() -> Unit) = {
        val canvas = drawContext.canvas
        val padding = padding

        if (padding != 0f) {
            canvas.translate(padding, padding)
        }
        onDrawBackdrop {
            with(backdrop) {
                drawBackdrop(
                    density = effectScope,
                    coordinates = layoutCoordinates,
                    layerBlock = layerBlock
                )
            }
        }
        if (padding != 0f) {
            canvas.translate(-padding, -padding)
        }
    }

    private val drawBackdropLayer: DrawScope.() -> Unit = {
        val layer = graphicsLayer
        if (layer != null) {
            val padding = padding
            val target = IntSize(
                size.width.toInt() + padding.toInt() * 2,
                size.height.toInt() + padding.toInt() * 2
            )
            val mustRecord = needsBackdropRecord(backdropStamp, target, recordedStamp, layer.size)
            // W159/W160：冻结窗内布局驱动的 stamp bump 暂不重录（贴旧层；滚动贴原图、小增量拉伸）；首帧/超容差/超窗不冻，超时由 Handler 调度解冻。
            // W219：freezeBackdrop 并入纯函数首参（逐节点短路；false = 布局变化后窗内也不贴旧层的防御纵深）。
            val frozen = mustRecord && shouldFreezeBackdropRecord(
                freezeEnabled = freezeBackdrop,
                hasRecordedLayer = recordedStamp != -1,
                sizeDeltaWithinTolerance = withinFreezeSizeTolerance(
                    target, layer.size, BACKDROP_FREEZE_SIZE_TOLERANCE_DP.dp.toPx()
                ),
                msSinceLastLayoutChange = SystemClock.uptimeMillis() - lastBackdropLayoutAt,
                freezeWindowMs = BACKDROP_FREEZE_WINDOW_MS,
            )
            if (mustRecord && !frozen) {
                recordLayer(
                    density = this@DrawBackdropNode.requireDensity(),
                    layer = layer,
                    size = target,
                    block = recordBackdropBlock
                )
                recordedStamp = backdropStamp
                effectDirty = true // W145-F1：背景重录 ⇒ 合成缓存作废（防陈旧贴图）
            }
            // W144-F1：小节点（≤ EFFECT_CACHE_MAX_AREA_PX）且有效果链时懒建合成缓存层（显存守恒，大节点不建）。
            if (effectOutput == null && layer.renderEffect != null && effectCacheWithinBudget(target)) {
                effectOutput = requireGraphicsContext().createGraphicsLayer()
                effectDirty = true
            }
            // W152-F2：每次 draw 复核预算——流式气泡长高越界后释放第二层（防越界仍常驻/重录，显存守卫失效）。
            val staleOut = effectOutput
            if (staleOut != null && !effectCacheWithinBudget(target)) {
                requireGraphicsContext().releaseGraphicsLayer(staleOut)
                effectOutput = null
                effectOutputStamp = -1
                effectOutputSize = IntSize.Zero
            }
            val out = effectOutput
            // W145-F1/W152/W161：命中跳过重合成；冻结帧仅拦纯布局驱动，空层（stamp=-1/零尺寸）与 effectDirty 必合成。
            val outBlank = out != null && (effectOutputStamp == -1 || out.size == IntSize.Zero)
            val needsSynth = needsEffectResynthesize(
                effectDirty, backdropStamp, target, effectOutputStamp, effectOutputSize
            )
            if (out != null && shouldResynthesizeEffect(outBlank, effectDirty, frozen, needsSynth)) {
                // 合成前源层 topLeft 归零：out 尺寸含 padding，沿用 -padding 会叠加双重偏移。
                layer.topLeft = IntOffset.Zero
                recordLayer(density = this@DrawBackdropNode.requireDensity(), layer = out, size = target) {
                    if (shouldStretchFrozenSource(frozen, layer.size, target)) {
                        scale(target.width / layer.size.width.toFloat(), target.height / layer.size.height.toFloat(), pivot = Offset.Zero) { drawLayer(layer) }
                    } else { drawLayer(layer) }
                }
                effectOutputStamp = backdropStamp
                effectOutputSize = target
                effectDirty = false
            }
            val topLeft = if (padding != 0f) {
                IntOffset(-padding.toInt(), -padding.toInt())
            } else {
                IntOffset.Zero
            }
            layer.topLeft = topLeft
            // W160：冻结帧尺寸已变 ⇒ 以左上角为轴拉伸贴旧层（padding 连同贴图同比缩放 ≤6px，blur 低通不可辨；零尺寸兜底防 Infinity）。
            if (out != null) {
                out.topLeft = topLeft
                if (frozen && out.size != target && out.size.width > 0 && out.size.height > 0) {
                    scale(
                        target.width / out.size.width.toFloat(),
                        target.height / out.size.height.toFloat(),
                        pivot = Offset.Zero,
                    ) { drawLayer(out) }
                } else {
                    drawLayer(out)
                }
            } else if (frozen && layer.size != target && layer.size.width > 0 && layer.size.height > 0) {
                scale(
                    target.width / layer.size.width.toFloat(),
                    target.height / layer.size.height.toFloat(),
                    pivot = Offset.Zero,
                ) { drawLayer(layer) }
            } else {
                drawLayer(layer)
            }
        }
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        val withinBudget = GlassLayerBudget.allows(placeable.width.toFloat(), placeable.height.toFloat())
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(
                IntOffset.Zero,
                layerBlock = if (withinBudget) layoutLayerBlock else layoutLayerBlockLean
            )
        }
    }

    override fun ContentDrawScope.draw() {
        // 超预算节点不建任何离屏层（全高申请纹理真机整块黑），只画底色 + 内容 = 半透明实底。
        val withinBudget = GlassLayerBudget.allows(size.width, size.height)
        if (withinBudget) {
            budgetDegraded = false
            val sync = effectScope.update(this)
            if (sync != SCOPE_SYNC_NONE) updateEffects(markDirtyOnChange = sync != SCOPE_SYNC_SIZE)
        } else if (!budgetDegraded) {
            budgetDegraded = true
            // 每节点仅首次超预算报一条（`budgetDegraded` 门控），生产会输出。
            android.util.Log.d(
                "LiquidGlass",
                "glass: layer budget exceeded (${size.width.toInt()}x${size.height.toInt()}) - " +
                    "backdrop/offscreen layers skipped, drawing flat. " +
                    "Long single-item content (e.g. model bubble) is the expected trigger."
            )
        }

        onDrawBehind?.invoke(this)
        if (withinBudget) {
            drawBackdropLayer()
        }
        onDrawSurface?.invoke(this)
        drawContent()
        onDrawFront?.invoke(this)

        if (withinBudget) {
            exportedBackdrop?.graphicsLayer?.let { layer ->
                recordLayer(density = this@DrawBackdropNode.requireDensity(), layer = layer) {
                    onDrawBehind?.invoke(this)
                    drawBackdropLayer()
                    onDrawSurface?.invoke(this)
                    onDrawFront?.invoke(this)
                }
            }
        }
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        if (coordinates.isAttached) {
            if (backdrop.isCoordinatesDependent) {
                layoutCoordinates = coordinates
            } else {
                if (layoutCoordinates != null) {
                    layoutCoordinates = null
                }
            }
            exportedBackdrop?.layerCoordinates = coordinates
        }
        // W143（ⓒ-1 销账）：兄弟重组（流式文本变高）也回调本方法；坐标未变则背景没变，仅实际变化才 bump。
        val position = coordinates.positionInRoot()
        val last = lastLayout
        if (last == null || last.first != position || last.second != coordinates.size) {
            // W159/W160：任何布局变化都重排冻结计时（滚动每帧位移、流式逐 token 长高）；首帧不调度（无旧层可贴，必须立刻重录）。
            val relayout = last != null
            lastLayout = position to coordinates.size
            backdropStamp++
            if (relayout) {
                lastBackdropLayoutAt = SystemClock.uptimeMillis()
                scheduleBackdropUnfreeze()
            }
        }
    }

    /** W159：停止布局变化 [BACKDROP_FREEZE_WINDOW_MS] 后触发一次重绘以解冻重录（静止后没有逐帧回调兜底）。 */
    private fun scheduleBackdropUnfreeze() {
        val handler = unfreezeHandler ?: Handler(Looper.getMainLooper()).also { unfreezeHandler = it }
        if (!handler.hasCallbacks(unfreezeRunnable)) handler.postDelayed(unfreezeRunnable, BACKDROP_FREEZE_WINDOW_MS)
    }

    override fun onObservedReadsChanged() {
        // 缺一不可（审查1-A11）：invalidateDrawCache 重跑 observeEffects 把 pressProgress
        // 写进 renderEffect/padding；invalidateDraw 请求重绘（手动改 rEF 不会自动重绘）。
        invalidateDrawCache()
        invalidateDraw()
        // W142：observed 状态变 ⇒ bump 戳强制重录（纯 content 变化不走这里）。
        backdropStamp++
    }

    fun invalidateDrawCache() { observeEffects() }

    private fun observeEffects() {
        observeReads { updateEffects() }
    }

    private fun updateEffects(markDirtyOnChange: Boolean = true) {
        if (!isRenderEffectSupported()) return

        effectScope.apply(effects)
        val effect = effectScope.renderEffect
        val layer = graphicsLayer
        if (layer != null) {
            // W144-F1/W166：非「仅尺寸同步」且引用变 ⇒ 合成缓存作废；尺寸变仍换 renderEffect（lens 的
            // size uniform 烧在效果里），但冻结帧不置脏 ⇒ 跳过重合成、旧 out 拉伸贴图（流式换行不再每行重合成）。
            if (markDirtyOnChange && layer.renderEffect !== effect) effectDirty = true
            layer.renderEffect = effect
        }
        if (effect == null) {
            // 背景模糊被关（用户设置）：缓存层语义失效，释放回退原路径并作废合成指纹。
            effectOutput?.let { requireGraphicsContext().releaseGraphicsLayer(it) }
            effectOutput = null
            effectOutputStamp = -1
            effectOutputSize = IntSize.Zero
        }
        padding = effectScope.padding
    }

    override fun onAttach() {
        val graphicsContext = requireGraphicsContext()
        graphicsLayer = graphicsContext.createGraphicsLayer()

        observeEffects()
    }

    override fun onDetach() {
        unfreezeHandler?.removeCallbacks(unfreezeRunnable)
        unfreezeHandler = null
        val graphicsContext = requireGraphicsContext()
        graphicsLayer?.let { layer ->
            graphicsContext.releaseGraphicsLayer(layer)
            graphicsLayer = null
        }
        effectOutput?.let { layer ->
            graphicsContext.releaseGraphicsLayer(layer)
            effectOutput = null
        }
        // W161：释放/摘除即作废录制与合成指纹；重挂或越界回归必须重录重合成（防贴零尺寸旧层）。
        effectOutputStamp = -1
        effectOutputSize = IntSize.Zero
        recordedStamp = -1
        lastLayout = null
        lastBackdropLayoutAt = 0L
        effectDirty = true

        effectScope.reset()
        layoutCoordinates = null
        exportedBackdrop?.layerCoordinates = null
    }
}

/** W142 性能判据：`true` = 重录背景图层（戳变或尺寸变；含首次 -1）；纯 content 重绘两键不变 ⇒ 跳过。 */
internal fun needsBackdropRecord(stamp: Int, target: IntSize, recordedStamp: Int, recordedSize: IntSize): Boolean =
    stamp != recordedStamp || target != recordedSize

/** W152-F1：效果合成缓存层的预算判据（创建与越界释放共用；宽高 >0 且在 [GlassLayerBudget.allowsEffectCache] 内）。 */
internal fun effectCacheWithinBudget(target: IntSize): Boolean =
    target.width > 0 && target.height > 0 &&
        GlassLayerBudget.allowsEffectCache(target.width.toFloat(), target.height.toFloat())

/** W152-F1：合成层是否需要重录（dirty 或自身戳/尺寸变）；抽纯函数使逻辑回退可被真值表判据拦住。 */
internal fun needsEffectResynthesize(
    effectDirty: Boolean, stamp: Int, target: IntSize, outputStamp: Int, outputSize: IntSize
): Boolean = effectDirty || needsBackdropRecord(stamp, target, outputStamp, outputSize)

/**
 * W190：玻璃高光 / 阴影三节点的离屏层录制守卫。录制输入指纹未变 ⇒ 跳过 `GraphicsLayer.record`
 * （纯 content 重绘 / 打字热路径每帧重录离屏层是根因候选）；首次（recordedKey == null）必录。
 */
internal fun needsGlassLayerRecord(key: Any?, recordedKey: Any?): Boolean = recordedKey == null || key != recordedKey
