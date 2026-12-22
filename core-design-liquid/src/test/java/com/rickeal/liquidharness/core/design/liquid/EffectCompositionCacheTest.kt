package com.rickeal.liquidharness.core.design.liquid

import androidx.compose.ui.unit.IntSize
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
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

    /** W153：平衡花括号取块（替代 `indexOf("}", idx)`——块内含嵌套作用域 / lambda 时不再提前截断）。 */
    private fun balancedBlockAfter(source: String, anchor: String): String {
        val start = source.indexOf(anchor)
        assertTrue(start >= 0, "锚点不存在：$anchor")
        val open = source.indexOf('{', start)
        assertTrue(open > start, "锚点后缺少 {：$anchor")
        var depth = 0
        for (i in open until source.length) {
            when (source[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return source.substring(open + 1, i)
                }
            }
        }
        throw AssertionError("花括号未闭合：$anchor")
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
        assertTrue(
            body.contains("if (effectOutput == null && layer.renderEffect != null && effectCacheWithinBudget(target))"),
            "懒创建必须过缓存层预算纯函数（删 = 大节点建第二层）",
        )
        assertTrue(body.contains("drawLayer(out)"), "缓存命中必须 drawLayer(out) 纯贴图")
        assertTrue(body.contains("drawLayer(layer)"), "无缓存层时保留原路径 drawLayer(layer)")
    }

    @Test
    fun resynthesisTruthTable() {
        // W152-F1（P2-1）：逻辑判据抽纯函数 —— 真值表四态，防「只钉字面不钉逻辑」。
        // dirty=true 无条件是重录（m12 删 effectDirty || 必红）；戳/尺寸任一变化重录；全等跳过。
        val size = IntSize(340, 200)
        assertTrue(needsEffectResynthesize(true, 3, size, 3, size), "dirty=true 必须重合成（effectsKey 变/链变化）")
        assertTrue(needsEffectResynthesize(false, 4, size, 3, size), "源戳变必须重合成")
        assertTrue(needsEffectResynthesize(false, 3, IntSize(340, 240), 3, size), "尺寸变必须重合成")
        assertFalse(needsEffectResynthesize(false, 3, size, 3, size), "全等必须跳过（缓存命中）")
        // 与手算布尔式逐值对齐（防判据与实现双写漂移）。
        for (dirty in listOf(false, true)) for (stamp in listOf(2, 3)) for (h in listOf(200, 240)) {
            val t = IntSize(340, h)
            assertEquals(
                dirty || stamp != 3 || t != size,
                needsEffectResynthesize(dirty, stamp, t, 3, size),
                "truth mismatch dirty=$dirty stamp=$stamp h=$h",
            )
        }
    }

    @Test
    fun effectBudgetGateTruthTable() {
        // W152-F2：预算判据（创建与越界释放共用）—— 2.2M px² 超 EFFECT_CACHE_MAX_AREA_PX 必须拒；
        // 非正尺寸拒（否则建 0 尺寸层）；预算内允许。
        assertTrue(effectCacheWithinBudget(IntSize(1000, 300)))
        assertTrue(effectCacheWithinBudget(IntSize(1000, 1000)), "边界 1M px² 恰好允许")
        assertFalse(effectCacheWithinBudget(IntSize(1000, 1100)), ">1M px² 必须拒（越界）")
        assertFalse(effectCacheWithinBudget(IntSize(2000, 600)), "1.2M px² 必须拒")
        assertFalse(effectCacheWithinBudget(IntSize(0, 300)), "0 宽必须拒")
        assertFalse(effectCacheWithinBudget(IntSize(300, 0)), "0 高必须拒")
        assertFalse(effectCacheWithinBudget(IntSize(5000, 100)), "单边超 4096 预算必须拒")
    }

    @Test
    fun effectOutputCacheHitSkipsResynthesis() {
        // W145 P1 修复 + W152-F1：条件必须调用纯函数 needsEffectResynthesize（dirty || 自身戳/尺寸），
        // 块内必须同步记录指纹并清 dirty；原 -1 哨兵恒真 / 删清位 / 短路条件全被钉死。
        // W160：冻结帧拦截纯布局驱动重合成；W161：outBlank（stamp=-1 或零尺寸）与 effectDirty 例外走纯函数合成门。
        val source = readSource()
        val dbl = source.indexOf("private val drawBackdropLayer")
        assertTrue(dbl > 0, "drawBackdropLayer 必须存在")
        val nextVal = source.indexOf("override fun", dbl + 10)
        val body = source.substring(dbl, if (nextVal > dbl) nextVal else source.length)
        val cond = "if (out != null && shouldResynthesizeEffect(outBlank, effectDirty, frozen, needsSynth)) {"
        val condIdx = body.indexOf(cond)
        assertTrue(condIdx > 0, "重合成条件必须走 shouldResynthesizeEffect 纯函数门（短路/字面恒真回退必红）")
        assertTrue(
            body.contains("val needsSynth = needsEffectResynthesize(") &&
                body.contains("effectDirty, backdropStamp, target, effectOutputStamp, effectOutputSize"),
            "重合成必须仍调用纯函数 needsEffectResynthesize（删 = 命中也被迫重合成）",
        )
        assertFalse(body.contains("-1, out.size"), "-1 哨兵恒真（backdropStamp ≥ 0）不得复活")
        // 合成块必须包含三个动作（漏任一必红）：记录指纹 / 清 dirty / 归零 topLeft。
        val blockEnd = body.indexOf("val topLeft", condIdx)
        assertTrue(blockEnd > condIdx, "重合成块必须以 topLeft 计算收尾（结构漂移）")
        val block = body.substring(condIdx, blockEnd)
        assertTrue(block.contains("effectOutputStamp = backdropStamp"), "合成后必须记录 stamp")
        assertTrue(block.contains("effectOutputSize = target"), "合成后必须记录 size")
        assertTrue(block.contains("effectDirty = false"), "合成后必须清 effectDirty（删 = 每帧重合成 P1 回归）")
        val zeroIdx = block.indexOf("layer.topLeft = IntOffset.Zero")
        val outRecordIdx = block.indexOf("layer = out")
        assertTrue(zeroIdx > 0 && outRecordIdx > zeroIdx, "合成 out 前必须把源层 topLeft 归零（防双重 -padding 偏移）")
        // 负控：清 dirty 只许在重合成块内出现一次（块外清位 = 未合成即认缓存）。
        assertEquals(1, Regex("effectDirty = false").findAll(body).count(), "effectDirty = false 只许重合成块内一处")
    }

    @Test
    fun mustRecordConsumptionPinned() {
        // W152-F1（P2-1 上轮 P2-1）：mustRecord 必须来自 needsBackdropRecord 并真正消费在 if 块内
        // （m1 `val mustRecord = true` 恒重录回退必红）；块内置 dirty + 记录戳。
        // W159：录制入口收窄为「mustRecord && !frozen」（滚动冻结窗口内贴旧层不重录），
        // 原三断言（recordLayer / 记录戳 / 置 dirty）不变；冻结拦截本身由
        // DrawBackdropFreezeTest.drawPathHonorsFreezeBeforeRecord 钉住。
        val source = readSource()
        val dbl = source.indexOf("private val drawBackdropLayer")
        assertTrue(dbl > 0, "drawBackdropLayer 必须存在")
        val nextVal = source.indexOf("override fun", dbl + 10)
        val body = source.substring(dbl, if (nextVal > dbl) nextVal else source.length)
        assertTrue(
            body.contains("val mustRecord = needsBackdropRecord(backdropStamp, target, recordedStamp, layer.size)"),
            "mustRecord 必须来自 needsBackdropRecord（赋恒真 = 每帧重录源层必红）",
        )
        val ifIdx = body.indexOf("if (mustRecord && !frozen) {")
        assertTrue(ifIdx > 0, "mustRecord 必须被 if 消费（不消费 = 判据空转；W159 起入口含 frozen 拦截）")
        val block = balancedBlockAfter(body, "if (mustRecord && !frozen) {")
        assertTrue(block.contains("recordLayer("), "mustRecord 块内必须调用 recordLayer")
        assertTrue(block.contains("recordedStamp = backdropStamp"), "mustRecord 块内必须记录戳")
        assertTrue(block.contains("effectDirty = true"), "背景重录必须置 effectDirty（防陈旧贴图）")
    }

    @Test
    fun oversizedTargetReleasesEffectOutput() {
        // W152-F2（P2-2）：每次 draw 对已有缓存层复核预算 —— 气泡流式长大越界后必须释放第二层并回退。
        val source = readSource()
        val dbl = source.indexOf("private val drawBackdropLayer")
        assertTrue(dbl > 0, "drawBackdropLayer 必须存在")
        val nextVal = source.indexOf("override fun", dbl + 10)
        val body = source.substring(dbl, if (nextVal > dbl) nextVal else source.length)
        val rel = "if (staleOut != null && !effectCacheWithinBudget(target)) {"
        val idx = body.indexOf(rel)
        assertTrue(idx > 0, "越界释放判据必须存在（只在创建时检查 = 长大越界后仍常驻/重录必红）")
        val block = balancedBlockAfter(body, rel)
        assertTrue(block.contains("releaseGraphicsLayer(staleOut)"), "越界必须释放已有合成层")
        assertTrue(block.contains("effectOutput = null"), "越界必须清引用（回退 drawLayer(layer)）")
        assertTrue(
            block.contains("effectOutputStamp = -1") && block.contains("effectOutputSize = IntSize.Zero"),
            "W161：越界释放必须同时作废合成指纹——否则回预算重建空层被冻结判为已合成（零尺寸/Infinity）",
        )
        // 释放必须在重合成前（否则本帧还会重录越界层）。
        val condIdx = body.indexOf("val needsSynth = needsEffectResynthesize(")
        assertTrue(condIdx > idx, "越界释放必须比重合成条件先执行")
    }

    @Test
    fun releasedOutputIsNotReusedAsOut() {
        // W153 命名订正：原 effectOutputStampZeroGuardsReleasePath 实际钉的是「释放后重新读取 out」，
        // 与 stamp 无关。负控：release 后不得再引用 staleOut 作为 out（否则释放后仍 drawLayer 已释放层）。
        val source = readSource()
        val dbl = source.indexOf("private val drawBackdropLayer")
        val nextVal = source.indexOf("override fun", dbl + 10)
        val body = source.substring(dbl, if (nextVal > dbl) nextVal else source.length)
        val releaseIdx = body.indexOf("releaseGraphicsLayer(staleOut)")
        assertTrue(releaseIdx > 0, "释放块必须存在")
        assertTrue(body.indexOf("val out = effectOutput") > releaseIdx, "out 必须在释放块之后重新读取")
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
        // W161：摘除后作废录制/合成/布局指纹，重挂不得贴零尺寸旧层或沿用冻结时刻。
        for (reset in listOf(
            "effectOutputStamp = -1", "effectOutputSize = IntSize.Zero",
            "recordedStamp = -1", "lastLayout = null", "lastBackdropLayoutAt = 0L", "effectDirty = true",
        )) {
            assertTrue(body.contains(reset), "onDetach 必须重置 $reset（重挂贴零尺寸旧层 / 误冻结必红）")
        }
    }

    @Test
    fun releaseResetsFingerprintAndGuardsZeroSizeScale() {
        // W161 P3-1：释放后重新建层必须被 outBlank 认作空层（stamp=-1 或零尺寸）；
        // 两处冻结拉伸都必须有 >0 尺寸守卫，防 target/0 = Infinity 绘制。
        val source = readSource()
        assertTrue(
            source.contains("val outBlank = out != null && (effectOutputStamp == -1 || out.size == IntSize.Zero)"),
            "outBlank 必须同时识别释放未重置与零尺寸重建（旧 stamp 误判已合成必红）",
        )
        val dbl = source.indexOf("private val drawBackdropLayer")
        val nextVal = source.indexOf("override fun", dbl + 10)
        val body = source.substring(dbl, if (nextVal > dbl) nextVal else source.length)
        val guarded = Regex("size\\.width > 0 && .*size\\.height > 0").findAll(body).count()
        assertEquals(2, guarded, "两处冻结拉伸（out / layer）都必须有非零分母守卫")
        val ue = source.indexOf("private fun updateEffects()")
        val ueNext = source.indexOf("override fun", ue + 10)
        val ueBody = source.substring(ue, if (ueNext > ue) ueNext else source.length)
        assertTrue(
            ueBody.contains("effectOutputStamp = -1") && ueBody.contains("effectOutputSize = IntSize.Zero"),
            "效果链关闭释放 effectOutput 时必须作废合成指纹",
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
            cacheBody.contains("cachedPoints === points && cachedSize == size"),
            "Path 缓存必须按点集+尺寸命中复用（无条件重建 = 退化为每帧分配）",
        )
    }
}
