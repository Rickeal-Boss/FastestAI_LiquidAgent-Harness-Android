package com.rickeal.liquidharness.core.design.liquid

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * W144-F1 打字性能判据：effectOutput（效果合成缓存层）。
 *
 * 根因链：每键 draft 变 → DrawBackdropNode.draw() 全链重跑 → ①重组 update 无条件
 * invalidateDrawCache ⇒ RenderEffect 链重建 + 重设 ⇒ GPU blur/lens pass 每键重跑；
 * ②onDrawSurface/onDrawFront 每帧新建 Brush（native LinearGradientShader）。
 * 修复 = effectsKey 结构比较（跳过重算）+ effectOutput 合成缓存（纯 content 重绘时
 * drawLayer(effectOutput) 纯贴图）+ Brush 组合期 remember（core-design 侧）。
 *
 * 本件钉：allowsEffectCache 纯函数边界 + DrawBackdropModifier 源码形态
 * （effectsKey 条件 / effectOutput 懒创建 / effectDirty / 复用贴图 / onDetach 释放）。
 */
class EffectCompositionCacheTest {

    private fun readSource(): String {
        val candidates = listOf(
            "src/main/java/com/rickeal/liquidharness/core/design/liquid/DrawBackdropModifier.kt",
            "../core-design-liquid/src/main/java/com/rickeal/liquidharness/core/design/liquid/DrawBackdropModifier.kt",
        )
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "源码不可达（已试 $candidates）—— 本钉子不得静默跳过")
        return source
    }

    @Test
    fun effectCacheAllowsSmallNodes() {
        // 输入框 ~1000×300 = 0.3M px²：允许（正控：判据非「永远拒绝」）。
        assertTrue(GlassLayerBudget.allowsEffectCache(1000f, 300f))
        // 边界：1_000_000 px² 恰好允许。
        assertTrue(GlassLayerBudget.allowsEffectCache(1000f, 1000f))
    }

    @Test
    fun effectCacheRejectsLargeNodes() {
        // 1.2M px²：超缓存层上限（显存守恒，大节点不建第二层）。
        assertFalse(GlassLayerBudget.allowsEffectCache(2000f, 600f))
        // 4M px² 预算内但超缓存层上限。
        assertFalse(GlassLayerBudget.allowsEffectCache(2000f, 2000f))
    }

    @Test
    fun effectCacheStillRespectsBudget() {
        // 超总预算（单边 >4096）即使面积小也拒：allows 是前置条件。
        assertFalse(GlassLayerBudget.allowsEffectCache(5000f, 100f))
    }

    @Test
    fun updateSkipsInvalidateWhenEffectsKeyUnchanged() {
        // 核心行为：update 里 effectsKey 非空且不变 ⇒ 跳过 invalidateDrawCache
        // （RenderEffect 不重建）；null 保持旧行为；key 变化才重算。
        val source = readSource()
        val upd = source.indexOf("override fun update(node: DrawBackdropNode)")
        assertTrue(upd > 0, "DrawBackdropNode.update 必须存在")
        val nextFn = source.indexOf("override fun", upd + 10)
        val body = source.substring(upd, if (nextFn > upd) nextFn else source.length)
        assertTrue(
            body.contains("if (effectsKey == null || node.effectsKey != effectsKey) {"),
            "update 必须含 effectsKey 条件（删条件 = 每次重组重算 RenderEffect = 打字回退）",
        )
        val condIdx = body.indexOf("if (effectsKey == null ||")
        val invIdx = body.indexOf("node.invalidateDrawCache()", condIdx)
        assertTrue(invIdx > condIdx, "invalidateDrawCache 必须在条件内（无条件调用必红）")
        val closeIdx = body.indexOf("}", invIdx)
        assertTrue(closeIdx > invIdx, "invalidateDrawCache 必须在 if 块内（结构漂移）")
        assertTrue(
            body.indexOf("node.invalidateDrawCache()") == invIdx,
            "update 内只允许一次 invalidateDrawCache（条件外不得有无条件副本）",
        )
    }

    @Test
    fun drawReusesEffectOutputLayer() {
        // drawBackdropLayer 必须懒建 effectOutput 并在缓存命中时 drawLayer(out) 纯贴图。
        val source = readSource()
        val dbl = source.indexOf("private val drawBackdropLayer")
        assertTrue(dbl > 0, "drawBackdropLayer 必须存在")
        val nextVal = source.indexOf("override fun", dbl + 10)
        val body = source.substring(dbl, if (nextVal > dbl) nextVal else source.length)
        assertTrue(body.contains("allowsEffectCache"), "懒创建必须过缓存层预算（allowsEffectCache）")
        assertTrue(body.contains("effectDirty"), "重合成必须由 effectDirty 驱动（删 = 每键重跑 GPU pass）")
        assertTrue(body.contains("drawLayer(out)"), "缓存命中必须 drawLayer(out) 纯贴图")
        assertTrue(body.contains("drawLayer(layer)"), "无缓存层时保留原路径 drawLayer(layer)")
    }

    @Test
    fun effectOutputCacheHitSkipsResynthesis() {
        // W145 P1 修复：重合成条件必须由 effectDirty || 合成层自身戳/尺寸驱动；
        // 原 `needsBackdropRecord(..., -1, out.size)` 恒真 ⇒ 每帧重录 out（缓存失效）。
        val source = readSource()
        val dbl = source.indexOf("private val drawBackdropLayer")
        assertTrue(dbl > 0, "drawBackdropLayer 必须存在")
        val nextVal = source.indexOf("override fun", dbl + 10)
        val body = source.substring(dbl, if (nextVal > dbl) nextVal else source.length)
        assertTrue(
            body.contains("needsBackdropRecord(backdropStamp, target, effectOutputStamp, effectOutputSize)"),
            "重合成条件必须比较合成层自身戳/尺寸（否则缓存命中仍每帧重录）",
        )
        assertFalse(
            body.contains("-1, out.size"),
            "-1 哨兵恒真（backdropStamp ≥ 0）不得复活",
        )
        assertTrue(
            body.contains("effectOutputStamp = backdropStamp") &&
                body.contains("effectOutputSize = target"),
            "合成后必须记录 stamp/size（漏记 = 下一帧重合成或陈旧）",
        )
        assertTrue(
            body.contains("effectDirty = true"),
            "背景重录必须置 effectDirty（漏置 = 尺寸不变时画旧背景贴图）",
        )
        val zeroIdx = body.indexOf("layer.topLeft = IntOffset.Zero")
        val outRecordIdx = body.indexOf("layer = out")
        assertTrue(
            zeroIdx > 0 && outRecordIdx > zeroIdx,
            "合成 out 前必须把源层 topLeft 归零（否则叠加双重 -padding 偏移）",
        )
    }

    @Test
    fun updateEffectsMarksDirtyOnEffectChange() {
        // updateEffects 必须比较 renderEffect 引用并置 effectDirty；effect == null 时释放缓存层。
        val source = readSource()
        val ue = source.indexOf("private fun updateEffects()")
        assertTrue(ue > 0, "updateEffects 必须存在")
        val nextFn = source.indexOf("override fun", ue + 10)
        val body = source.substring(ue, if (nextFn > ue) nextFn else source.length)
        assertTrue(
            body.contains("layer.renderEffect !== effect"),
            "必须按引用比较 renderEffect（effectsKey 拦住重算时引用不变 ⇒ 不置 dirty）",
        )
        assertTrue(body.contains("effectDirty = true"), "引用变化必须置 effectDirty")
        assertTrue(
            body.contains("releaseGraphicsLayer"),
            "效果链关闭（effect == null）必须释放缓存层（防旧合成残留）",
        )
    }

    @Test
    fun onDetachReleasesEffectOutput() {
        val source = readSource()
        val od = source.indexOf("override fun onDetach()")
        assertTrue(od > 0, "onDetach 必须存在")
        val nextFn = source.indexOf("override fun", od + 10)
        val body = source.substring(od, if (nextFn > od) nextFn else source.length)
        assertTrue(
            body.contains("effectOutput"),
            "onDetach 必须释放 effectOutput（图层泄漏必红）",
        )
    }

    @Test
    fun brushIsRememberedInLiquidGlass() {
        // core-design 侧：surfaceFill / borderBrush 必须 remember 缓存（draw 期零 Brush 新建）。
        // 修复批拆分后 remember 体在 GlassRenderCache.kt（G10/G11 拆分），liquidGlass 只留接线。
        val cacheCandidates = listOf(
            "../core-design/src/main/java/com/rickeal/liquidharness/core/design/GlassRenderCache.kt",
            "core-design/src/main/java/com/rickeal/liquidharness/core/design/GlassRenderCache.kt",
        )
        val cache = cacheCandidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(cache, "GlassRenderCache.kt 源码不可达——本钉子不得静默跳过")
        assertTrue(
            cache.contains("internal fun rememberGlassBrushes("),
            "Brush remember 必须收敛在 rememberGlassBrushes（拆分后唯一实现点）",
        )
        assertTrue(
            cache.contains("= remember(colors, material, safeIntensity, tint, overlayPanel) {"),
            "玻璃底色/内描边 Brush 必须 remember（组合期缓存，draw 期零新建）",
        )
        val candidates = listOf(
            "../core-design/src/main/java/com/rickeal/liquidharness/core/design/LiquidGlassModifier.kt",
            "core-design/src/main/java/com/rickeal/liquidharness/core/design/LiquidGlassModifier.kt",
        )
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "LiquidGlassModifier.kt 源码不可达——本钉子不得静默跳过")
        assertTrue(
            source.contains("rememberGlassBrushes(spec, colors,"),
            "liquidGlass 必须接线 rememberGlassBrushes（绕过直建 = 每帧 native 分配回退）",
        )
        // 负控：drawGlassSurface 函数体内不得内联构建 Brush（remember 块内的构建是正控实现，
        // 不能用全文 contains 判——那会误伤）。钉函数体区间。
        val surfaceFn = source.indexOf("private fun DrawScope.drawGlassSurface(")
        assertTrue(surfaceFn > 0, "drawGlassSurface 必须存在")
        val nextFn = source.indexOf("private fun", surfaceFn + 10)
        val surfaceBody = source.substring(surfaceFn, if (nextFn > surfaceFn) nextFn else source.length)
        assertFalse(
            surfaceBody.contains("Brush.verticalGradient"),
            "drawGlassSurface 内联 Brush 构建不得复活（每帧 native 分配回退）",
        )
    }

    @Test
    fun noiseDrawIsAllocationFree() {
        // W145-F2：噪点必须走复用的 Path 缓存 + drawPath（draw 期零分配；
        // 原 noisePoints.map 每帧 151 分配 = List + 150 装箱 Offset，玻璃面每次重绘都付）。
        val candidates = listOf(
            "../core-design/src/main/java/com/rickeal/liquidharness/core/design/LiquidGlassModifier.kt",
            "core-design/src/main/java/com/rickeal/liquidharness/core/design/LiquidGlassModifier.kt",
        )
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "LiquidGlassModifier.kt 源码不可达——本钉子不得静默跳过")
        // 正控①：drawGlassSurface 函数体内必须 drawPath(noisePathCache.path(...))。
        val surfaceFn = source.indexOf("private fun DrawScope.drawGlassSurface(")
        assertTrue(surfaceFn > 0, "drawGlassSurface 必须存在")
        val nextFn = source.indexOf("private fun", surfaceFn + 10)
        val surfaceBody = source.substring(surfaceFn, if (nextFn > surfaceFn) nextFn else source.length)
        assertTrue(
            surfaceBody.contains("noisePathCache.path(noisePoints, size)") && surfaceBody.contains("drawPath("),
            "噪点必须走复用 Path 缓存 + drawPath（map+drawPoints = 每帧 151 分配必红）",
        )
        // 负控：函数体内不得用 map / drawPoints 构建点集（每帧分配回退）。
        assertFalse(surfaceBody.contains(".map {"), "drawGlassSurface 内 map 构建点集不得复活")
        assertFalse(surfaceBody.contains("drawPoints("), "drawGlassSurface 内 drawPoints 不得复活（List 分配回退）")
        // 正控②：缓存必须在 liquidGlass 组合期 remember（draw 期新建 Path = 分配回退）。
        val lgIdx = source.indexOf("fun Modifier.liquidGlass(")
        assertTrue(lgIdx > 0, "liquidGlass 必须存在")
        val lgEnd = source.indexOf("private fun", lgIdx + 10)
        val lg = source.substring(lgIdx, if (lgEnd > lgIdx) lgEnd else source.length)
        assertTrue(
            lg.contains("val noisePathCache = remember { NoisePathCache() }"),
            "NoisePathCache 必须在 liquidGlass 组合期 remember（draw 期新建 = 分配回退）",
        )
        // 正控③：缓存实现必须按尺寸+点集做键（每次 draw 重建 Path 同样退回分配）。
        val cacheIdx = source.indexOf("internal class NoisePathCache")
        assertTrue(cacheIdx > 0, "NoisePathCache 必须存在")
        val cacheBody = source.substring(cacheIdx, source.length)
        assertTrue(
            cacheBody.contains("cachedPoints === points && cachedSize == intSize"),
            "Path 缓存必须按点集+尺寸命中复用（无条件重建 = 退化为每帧分配）",
        )
    }
}
