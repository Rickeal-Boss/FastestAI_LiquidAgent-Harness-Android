package com.rickeal.liquidharness.core.design.liquid

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.rickeal.liquidharness.core.design.liquid.platform.RuntimeShader
import com.rickeal.liquidharness.core.design.liquid.platform.RuntimeShaderCache
import com.rickeal.liquidharness.core.design.liquid.platform.RuntimeShaderCacheImpl

/**
 * 液态玻璃的效果作用域：在 `effects { ... }` DSL 里取当前节点的尺寸/形状，
 * 注册 RenderEffect / RuntimeShader / lens / blur 等。
 *
 * 实现见 [BackdropEffectScopeImpl]。
 */
sealed interface BackdropEffectScope : Density, RuntimeShaderCache {

    /** 当前节点的尺寸（像素） */
    val size: Size

    val layoutDirection: LayoutDirection

    /** 当前节点的形状（已缓存 outline） */
    val shape: Shape

    /**
     * 因 blur / lens 边缘效果需要额外绘制的留白（像素）。
     * 设置后 DrawBackdropNode 会把背景源扩展 padding 像素后再绘制，保证边缘效果不被截断。
     */
    var padding: Float

    /**
     * 当前累积的 RenderEffect 链。`effects {}` 块里调用 blur/lens/colorFilter 会改写它。
     * 块结束时由 BackdropEffectScopeImpl.apply() 重置，由 DrawBackdropNode 一次性写进 GraphicsLayer。
     */
    var renderEffect: RenderEffect?
}

internal abstract class BackdropEffectScopeImpl : BackdropEffectScope, RuntimeShaderCache {

    override var density: Float = 1f
    override var fontScale: Float = 1f
    override var size: Size = Size.Unspecified
    override var layoutDirection: LayoutDirection = LayoutDirection.Ltr
    override var padding: Float = 0f
    override var renderEffect: RenderEffect? = null

    private val runtimeShaderCache = RuntimeShaderCacheImpl()

    override fun obtainRuntimeShader(key: String, string: String): RuntimeShader {
        return runtimeShaderCache.obtainRuntimeShader(key, string)
    }

    /** 同步当前 DrawScope 状态。返回位掩码（[SCOPE_SYNC_SIZE] / [SCOPE_SYNC_EFFECT]，0 = 无变化）。 */
    fun update(scope: DrawScope): Int {
        val effectInputChanged = scope.density != density || scope.fontScale != fontScale ||
            scope.layoutDirection != layoutDirection
        val sync = scopeSyncMask(effectInputChanged, scope.size != size)
        if (sync != SCOPE_SYNC_NONE) {
            density = scope.density
            fontScale = scope.fontScale
            layoutDirection = scope.layoutDirection
            size = scope.size
        }
        return sync
    }

    /**
     * 进入新的 effects 块：重置 padding / renderEffect，运行用户 lambda。
     */
    fun apply(effects: BackdropEffectScope.() -> Unit) {
        padding = 0f
        renderEffect = null
        effects()
    }

    /**
     * 节点 detach 时清空，释放 shader 缓存。
     */
    fun reset() {
        density = 1f
        fontScale = 1f
        size = Size.Unspecified
        layoutDirection = LayoutDirection.Ltr
        padding = 0f
        renderEffect = null
        runtimeShaderCache.clear()
    }
}

/** W166：`update` 位掩码——尺寸变（流式换行等布局驱动）/ 效果输入（density·fontScale·layoutDirection）变。 */
internal const val SCOPE_SYNC_SIZE = 1
internal const val SCOPE_SYNC_EFFECT = 2
internal const val SCOPE_SYNC_NONE = 0

/**
 * W166 纯函数：把「效果输入变」与「仅尺寸变」分开——尺寸变要重建 RenderEffect（lens 的 size uniform
 * 烧在效果里），但冻结帧里**不得**把合成缓存置脏（否则流式每换一行都全量重合成，W160 冻结白做）。
 */
internal fun scopeSyncMask(effectInputChanged: Boolean, sizeChanged: Boolean): Int =
    (if (effectInputChanged) SCOPE_SYNC_EFFECT else SCOPE_SYNC_NONE) or
        (if (sizeChanged) SCOPE_SYNC_SIZE else SCOPE_SYNC_NONE)
