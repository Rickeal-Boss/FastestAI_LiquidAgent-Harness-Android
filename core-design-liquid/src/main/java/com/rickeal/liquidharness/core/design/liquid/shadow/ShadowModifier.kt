package com.rickeal.liquidharness.core.design.liquid.shadow

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import com.rickeal.liquidharness.core.design.liquid.GlassLayerBudget
import com.rickeal.liquidharness.core.design.liquid.internal.ShapeProvider
import com.rickeal.liquidharness.core.design.liquid.needsGlassLayerRecord
import com.rickeal.liquidharness.core.design.liquid.internal.blur
import kotlin.math.abs
import kotlin.math.ceil

/**
 * 外阴影绘制节点。在内容**之前**画阴影（所以阴影在内容下方）。
 *
 * 端口自 Kyant0 backdrop 库（Apache-2.0）。
 */
internal class ShadowElement(
    val shapeProvider: ShapeProvider,
    val shadow: () -> Shadow?
) : ModifierNodeElement<ShadowNode>() {

    override fun create(): ShadowNode = ShadowNode(shapeProvider, shadow)

    override fun update(node: ShadowNode) {
        node.shapeProvider = shapeProvider
        node.shadow = shadow
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "shadow"
        properties["shapeProvider"] = shapeProvider
        properties["shadow"] = shadow
    }

    /**
     * 稳定化 equals（外部审查报告1-A1）：本 Element 的全部字段（shapeProvider /
     * shadow lambda）都是每次调用新建的函数对象，JVM 引用比较永远失配 → 重组即
     * 重建节点 → AGSL 反复编译。改为恒等（同类型即相等），字段变化由 [update]
     * 全量重赋 + invalidateDraw 传导 —— node 两字段均为 var，update 无遗漏。
     */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        return other is ShadowElement
    }

    override fun hashCode(): Int = javaClass.hashCode()
}

internal class ShadowNode(
    var shapeProvider: ShapeProvider,
    var shadow: () -> Shadow?
) : DrawModifierNode, Modifier.Node() {

    override val shouldAutoInvalidate: Boolean = false

    private var shadowLayer: GraphicsLayer? = null

    /** W190：上次录制输入指纹（null = 未录 / 已摘除）；命中跳过离屏重录，alpha/blendMode/drawLayer 仍每帧执行。 */
    private var recordedKey: Any? = null

    private val paint = Paint()

    override fun ContentDrawScope.draw() {
        val shadow = shadow() ?: return drawContent()
        val halo = shadow.halo
        val radius = shadow.radius.toPx()
        val offsetX = shadow.offset.x.toPx()
        val offsetY = shadow.offset.y.toPx()
        // 双层光：扩边按两层最大半径取（halo 更大时 shadowSize 必须罩住 halo 外溢）。
        val haloR = halo?.radius?.toPx() ?: 0f
        val maxR = maxOf(radius, haloR)
        val haloOffX = halo?.offset?.x?.toPx() ?: 0f
        val haloOffY = halo?.offset?.y?.toPx() ?: 0f
        val padX = maxR * 4f + abs(offsetX) + abs(haloOffX)
        val padY = maxR * 4f + abs(offsetY) + abs(haloOffY)
        // 预算按 **inflate 后**的阴影层尺寸判（W132 修 v1 缺陷：旧实现只判节点尺寸，
        // 节点本身在预算内但外扩后可超 4096/4M，层分配失败真机整块黑）。
        if (!GlassLayerBudget.allows(size.width + padX, size.height + padY)) return drawContent()

        val shadowLayer = shadowLayer
        if (shadowLayer != null) {
            val size = size
            val density: Density = this
            val layoutDirection = layoutDirection

            val shadowSize = IntSize(
                ceil(size.width + padX).toInt(),
                ceil(size.height + padY).toInt(),
            )
            shadowLayer.alpha = shadow.alpha
            shadowLayer.blendMode = shadow.blendMode
            val recordKey = listOf(size, shadow, layoutDirection, shapeProvider.innerShape, density.density)
            if (needsGlassLayerRecord(recordKey, recordedKey)) {
                recordedKey = recordKey
                val outline = shapeProvider.shape.createOutline(size, layoutDirection, density)
                shadowLayer.record(shadowSize) {
                    val canvas = drawContext.canvas
                    // pass 1（halo）：大半径低 α 彩晕先画，用自身 offset 下偏置。
                    // α 乘链 = halo.color.alpha（语义色）× halo.alpha（档位强度）——漏乘
                    // 后者会让 halo 以 accent 不透明全强度画出（界面糊成一片色）。
                    if (halo != null) {
                        paint.color = halo.color.copy(alpha = halo.color.alpha * halo.alpha)
                        paint.blur(haloR)
                        translate(maxR * 2f + haloOffX, maxR * 2f + haloOffY) {
                            canvas.drawOutline(outline, paint)
                        }
                    }
                    // pass 2（接触影）：小半径贴体暗影；Clear 挖掉节点内部 —— halo 在
                    // 节点内的重叠被一并挖除（玻璃下透双影）。
                    paint.color = shadow.color
                    paint.blur(radius)
                    translate(maxR * 2f + offsetX, maxR * 2f + offsetY) {
                        canvas.drawOutline(outline, paint)
                        canvas.translate(-offsetX, -offsetY)
                        canvas.drawOutline(outline, ShadowMaskPaint)
                    }
                }
            }

            translate(-maxR * 2f, -maxR * 2f) {
                drawLayer(shadowLayer)
            }
        }

        drawContent()
    }

    override fun onAttach() {
        val graphicsContext = requireGraphicsContext()
        shadowLayer = graphicsContext.createGraphicsLayer().apply {
            compositingStrategy = CompositingStrategy.Offscreen
        }
    }

    override fun onDetach() {
        val graphicsContext = requireGraphicsContext()
        shadowLayer?.let { layer ->
            graphicsContext.releaseGraphicsLayer(layer)
            shadowLayer = null
        }
        recordedKey = null
    }
}

private val ShadowMaskPaint = Paint().apply {
    blendMode = BlendMode.Clear
}
