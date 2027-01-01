package com.rickeal.liquidharness.core.design.liquid

import androidx.compose.ui.unit.IntSize
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * W159 滚动冻结 + W160 流式生长冻结判据（真机 gfxinfo 驱动）：滚动中每帧位置变化、
 * 流式中每次换行长高都会 bump backdropStamp，若每帧全量「重录 backdrop + RenderEffect
 * 合成」，GPU 侧 p90 ≈ 40ms（UI 线程 <1ms）。冻结窗口内贴旧层（滚动贴原图、小增量
 * 拉伸贴图）、超时帧解冻重录——真值表钉 [shouldFreezeBackdropRecord] 与
 * [withinFreezeSizeTolerance] 的语义边界，源码钉 draw 路径的「frozen 不录不合、
 * 解冻必录」结构与布局回调的调度接线。W160 修订：窗口 90→600ms（必须大于流式换行
 * 节奏 ≈500ms，真机复测 90ms 时每次换行后必然超时解冻重录、p90 仍 40ms）。
 */
class DrawBackdropFreezeTest {

    private fun readSource(): String {
        val candidates = listOf(
            "src/main/java/com/rickeal/liquidharness/core/design/liquid/DrawBackdropModifier.kt",
            "../core-design-liquid/src/main/java/com/rickeal/liquidharness/core/design/liquid/DrawBackdropModifier.kt",
        )
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "源码不可达（已试 $candidates）—— 本钉子不得静默跳过")
        return source!!
    }

    @Test
    fun freezeTruthTable() {
        // 窗口内 + 有旧层 + 增量在容差内 ⇒ 冻结（贴旧层，滚动/流式中 GPU 零重录）。
        assertTrue(
            shouldFreezeBackdropRecord(
                hasRecordedLayer = true, sizeDeltaWithinTolerance = true,
                msSinceLastLayoutChange = 16, freezeWindowMs = 600,
            ),
            "滚动/流式中（16ms < 600ms）必须冻结——否则每帧全量重录+合成，GPU p90 40ms",
        )
        // 首帧无旧层 ⇒ 不冻（没有可贴的层，玻璃会空白）。
        assertFalse(
            shouldFreezeBackdropRecord(
                hasRecordedLayer = false, sizeDeltaWithinTolerance = true,
                msSinceLastLayoutChange = 16, freezeWindowMs = 600,
            ),
            "首帧（recordedStamp == -1）必须录——冻结空层 = 玻璃消失",
        )
        // 尺寸增量超容差 ⇒ 不冻（贴错尺寸旧层会拉伸错位；键盘弹起/大段长高必须立刻重录）。
        assertFalse(
            shouldFreezeBackdropRecord(
                hasRecordedLayer = true, sizeDeltaWithinTolerance = false,
                msSinceLastLayoutChange = 16, freezeWindowMs = 600,
            ),
            "布局尺寸大增量必须录——贴错尺寸旧层会拉伸错位",
        )
        // 窗口超时 ⇒ 不冻（解冻重录，玻璃内容回到与壁纸对齐）。
        assertFalse(
            shouldFreezeBackdropRecord(
                hasRecordedLayer = true, sizeDeltaWithinTolerance = true,
                msSinceLastLayoutChange = 601, freezeWindowMs = 600,
            ),
            "超窗后必须解冻重录——流式/滚动停止后玻璃内容恢复对齐",
        )
        // 窗口 ≤ 0 ⇒ 永不冻结（开关语义：0 = 关闭冻结）。
        assertFalse(
            shouldFreezeBackdropRecord(
                hasRecordedLayer = true, sizeDeltaWithinTolerance = true,
                msSinceLastLayoutChange = 0, freezeWindowMs = 0,
            ),
            "freezeWindowMs = 0 必须不冻（开关关闭语义）",
        )
    }

    /**
     * W219：逐节点开关短路真值表 —— `freezeEnabled = false` 配任何其余输入恒 false；
     * `freezeEnabled = true` 时既有冻结语义不变（默认参数，既有调用零改动）。
     * 变异自证：纯函数忽略 freezeEnabled（删短路行）⇒ 红。
     */
    @Test
    fun freezeEnabledGateShortCircuitsTruthTable() {
        for (hasRecorded in booleanArrayOf(true, false)) {
            for (withinTolerance in booleanArrayOf(true, false)) {
                for (ms in longArrayOf(0, 16, 601)) {
                    for (window in longArrayOf(0, 600)) {
                        assertFalse(
                            shouldFreezeBackdropRecord(
                                freezeEnabled = false,
                                hasRecordedLayer = hasRecorded,
                                sizeDeltaWithinTolerance = withinTolerance,
                                msSinceLastLayoutChange = ms,
                                freezeWindowMs = window,
                            ),
                            "freezeEnabled=false 必须恒不冻（hasRecorded=$hasRecorded " +
                                "withinTol=$withinTolerance ms=$ms window=$window）",
                        )
                    }
                }
            }
        }
        // 开关打开 = 既有真值表（freezeTruthTable 的代表行）。
        assertTrue(
            shouldFreezeBackdropRecord(
                freezeEnabled = true, hasRecordedLayer = true, sizeDeltaWithinTolerance = true,
                msSinceLastLayoutChange = 16, freezeWindowMs = 600,
            ),
            "开关打开时窗内冻结语义不变",
        )
        assertFalse(
            shouldFreezeBackdropRecord(
                freezeEnabled = true, hasRecordedLayer = false, sizeDeltaWithinTolerance = true,
                msSinceLastLayoutChange = 16, freezeWindowMs = 600,
            ),
            "开关打开时首帧仍必须录",
        )
    }

    @Test
    fun windowConstantMatchesCriteria() {
        assertTrue(
            BACKDROP_FREEZE_WINDOW_MS in 300..900,
            "冻结窗口须在 300~900ms：必须大于流式换行节奏（真机实测 ≈500ms/次）才能在事件" +
                "稀疏场景持续冻结——W160 实测 90ms 时每次换行后必然超时解冻重录（p90 仍 40ms）；" +
                "滚动中变化每帧到达，窗口只影响停止后恢复对齐的时延（平滑渐变背景下不可辨）",
        )
    }

    @Test
    fun sizeToleranceTruthTable() {
        // 84f = 32dp @ 2.625x（真机 PDRM00 密度）；容差按绝对 px 判（错位可见度由 blur 半径决定，与气泡尺寸无关）。
        val tol = 84f
        // 零增量（滚动，尺寸不变）⇒ 容差内，贴原图。
        assertTrue(
            withinFreezeSizeTolerance(IntSize(200, 300), IntSize(200, 300), tol),
            "零增量必须在容差内——滚动场景（W159）不得回归",
        )
        // 流式换行一次 ≈ +42px（16sp @ 2.625x）⇒ 容差内（本波目标场景：流式生长贴图）。
        assertTrue(
            withinFreezeSizeTolerance(IntSize(200, 342), IntSize(200, 300), tol),
            "流式换行的小增量必须在容差内——否则每 token 全量重录，GPU p90 40ms",
        )
        // 键盘弹起 ⇒ 高度大幅缩（≳250dp）⇒ 超容差，必须立刻重录。
        assertFalse(
            withinFreezeSizeTolerance(IntSize(200, 900), IntSize(200, 300), tol),
            "键盘级大增量必须超容差——贴错尺寸旧层会拉伸错位",
        )
        // 宽度增量同样受检（宽高任一超容差即不冻）。
        assertFalse(
            withinFreezeSizeTolerance(IntSize(290, 300), IntSize(200, 300), tol),
            "宽度大增量必须超容差",
        )
        // 边界：恰好等于容差 ⇒ 容差内（闭区间，含边界值）。
        assertTrue(
            withinFreezeSizeTolerance(IntSize(200, 384), IntSize(200, 300), tol),
            "恰好等于容差必须在容差内（闭区间语义）",
        )
    }

    @Test
    fun sizeToleranceConstantMatchesCriteria() {
        // 流式换行一次 ≈16~24dp；键盘弹起 ≳250dp。容差须覆盖换行、排除键盘。
        assertTrue(
            BACKDROP_FREEZE_SIZE_TOLERANCE_DP in 24f..64f,
            "尺寸容差须在 24~64dp：太小流式换行仍重录（白冻）、太大键盘弹起也贴图（错位）",
        )
    }

    @Test
    fun drawPathHonorsFreezeBeforeRecord() {
        val source = readSource()
        // 结构钉：draw 路径先算 mustRecord 再算 frozen，且 record 被冻结拦截（不是仅打日志）。
        // W218：frozen 判定前置 freezeBackdrop 逐节点开关（滑过静态内容的玻璃不冻结），字面随之更新；
        // 删掉 freezeBackdrop 与门 = 回到「所有节点一律冻结」⇒ 底栏胶囊拖动贴旧层（W218 真机复现）。
        val drawIdx = source.indexOf("val mustRecord = needsBackdropRecord(backdropStamp")
        assertTrue(drawIdx > 0, "draw 路径找不到 mustRecord 判定——录制缓存被移走？")
        val frozenIdx = source.indexOf("val frozen = mustRecord && shouldFreezeBackdropRecord", drawIdx)
        assertTrue(frozenIdx > drawIdx, "mustRecord 之后必须紧跟 frozen 判定（删冻结 = 变异必红）")
        assertTrue(
            source.contains("freezeEnabled = freezeBackdrop,"),
            "节点开关 freezeBackdrop 必须作为 freezeEnabled 首参并入纯函数（删接线 = 所有节点一律冻结）",
        )
        // W219（W218 深审 P3-1）：update 必须把 freezeBackdrop 传导进节点（删该行 = 开关只在首帧生效仍绿）。
        val updateIdx = source.indexOf("override fun update(node: DrawBackdropNode)")
        assertTrue(updateIdx > 0, "找不到 update(node)")
        val updateEnd = source.indexOf("override fun", updateIdx + 10)
        assertTrue(
            source.substring(updateIdx, if (updateEnd > updateIdx) updateEnd else source.length)
                .contains("node.freezeBackdrop = freezeBackdrop"),
            "update(node) 体内必须传导 freezeBackdrop —— 删掉后逐节点开关失效而测试仍绿 = 假绿",
        )
        val recordIdx = source.indexOf("if (mustRecord && !frozen) {", frozenIdx)
        assertTrue(
            recordIdx > frozenIdx,
            "录制入口必须是「mustRecord && !frozen」——冻结必须真正拦住 recordLayer 调用",
        )
        // 解冻接线：布局回调里记时刻 + 调度延迟重绘（滚动/流式停止后无人触发 draw 会卡在冻结态）。
        assertTrue(
            source.contains("lastBackdropLayoutAt = SystemClock.uptimeMillis()"),
            "布局回调必须记 uptimeMillis 时刻（单调时钟，防系统时间跳变）",
        )
        assertTrue(
            source.contains("scheduleBackdropUnfreeze"),
            "必须有解冻调度——静止后没有逐帧回调，不解冻 = 玻璃永久冻结",
        )
        // W160：冻结帧尺寸已变必须拉伸贴旧层（否则长高部分无背景 = 玻璃缺口）。
        // 每个拉伸调用点都必须以左上角为轴（默认中心轴会把贴图推离节点几十 px）——
        // 钉出现次数配平，只改一处或删一处都必红。
        val bodyStart = source.indexOf("private val drawBackdropLayer")
        val bodyEnd = source.indexOf("override fun MeasureScope.measure", bodyStart)
        assertTrue(bodyStart > 0 && bodyEnd > bodyStart, "drawBackdropLayer 主体必须存在")
        val body = source.substring(bodyStart, bodyEnd)
        val scaleCalls = Regex("scale\\(").findAll(body).count()
        val pivots = Regex("pivot = Offset.Zero").findAll(body).count()
        assertTrue(scaleCalls > 0, "冻结拉伸贴图调用必须存在")
        assertEquals(scaleCalls, pivots, "每个 scale( 都必须 pivot = Offset.Zero（缺一处 = 该场景贴图漂移必红）")
        // W160：冻结帧必须拦截纯布局驱动的重合成；W161：effectDirty 绕过冻结（按压反馈不被推迟）。
        assertTrue(
            source.contains("shouldResynthesizeEffect(outBlank, effectDirty, frozen, needsSynth)"),
            "重合成门必须走 shouldResynthesizeEffect（冻结只拦纯布局驱动，effectDirty 必绕过）",
        )
    }

    @Test
    fun frozenResynthesisStretchesStaleSourceLayer() {
        // W165 P2-1（W161 回归）：冻结帧 effectDirty 绕过冻结重合成时源层未重录（旧尺寸），
        // 直接 drawLayer(layer) 到 target 会把新长出的 ≤32dp 带留空（只有玻璃底色没 backdrop）。
        // 真值表：仅「冻结 + 尺寸已变 + 双维非零」才拉伸铺满。
        val old = IntSize(200, 300)
        val grown = IntSize(200, 342)
        assertTrue(shouldStretchFrozenSource(frozen = true, source = old, target = grown), "冻结+尺寸增长必须拉伸铺满")
        assertFalse(shouldStretchFrozenSource(frozen = false, source = old, target = grown), "非冻结帧源层已重录，不得缩放")
        assertFalse(shouldStretchFrozenSource(frozen = true, source = old, target = old), "尺寸相同不得缩放")
        assertFalse(shouldStretchFrozenSource(frozen = true, source = IntSize(0, 300), target = grown), "零宽源层不得除零")
        assertFalse(shouldStretchFrozenSource(frozen = true, source = IntSize(200, 0), target = grown), "零高源层不得除零")
        // 源码钉：重合成块必须真实消费纯函数并按左上轴拉伸（回退为裸 drawLayer(layer) 必红）。
        val source = readSource()
        val dbl = source.indexOf("private val drawBackdropLayer")
        assertTrue(dbl > 0, "drawBackdropLayer 必须存在")
        val nextVal = source.indexOf("override fun", dbl + 10)
        val body = source.substring(dbl, if (nextVal > dbl) nextVal else source.length)
        val cond = "if (out != null && shouldResynthesizeEffect(outBlank, effectDirty, frozen, needsSynth)) {"
        val condIdx = body.indexOf(cond)
        assertTrue(condIdx > 0, "重合成块必须存在")
        val blockEnd = body.indexOf("val topLeft", condIdx)
        assertTrue(blockEnd > condIdx, "重合成块必须以 topLeft 计算收尾（结构漂移）")
        val block = body.substring(condIdx, blockEnd)
        val guardIdx = block.indexOf("if (shouldStretchFrozenSource(frozen, layer.size, target)) {")
        assertTrue(guardIdx > 0, "冻结重合成必须消费 shouldStretchFrozenSource（裸 drawLayer = 新长出带缺 backdrop）")
        val elseIdx = block.indexOf("} else {", guardIdx)
        assertTrue(elseIdx > guardIdx, "拉伸分支必须有 else 直绘")
        val stretched = block.substring(guardIdx, elseIdx)
        assertTrue(
            stretched.contains(
                "scale(target.width / layer.size.width.toFloat(), target.height / layer.size.height.toFloat(), pivot = Offset.Zero) { drawLayer(layer) }",
            ),
            "拉伸必须左上轴（pivot = Offset.Zero）且铺满 target",
        )
        assertTrue(block.substring(elseIdx).contains("drawLayer(layer)"), "非冻结/同尺寸保持直绘")
    }

    @Test
    fun sizeOnlyScopeSyncDoesNotDirtyEffectCacheDuringFreeze() {
        // W166：画布尺寸变（流式换行）必须重建 RenderEffect（lens 的 size uniform 烧在效果里），
        // 但**不得**把合成缓存置脏——旧逻辑里 updateEffects() 在尺寸变的重建后 `renderEffect !== effect`
        // 置 effectDirty=true ⇒ W161 的 effectDirty 绕冻结闸门被布局驱动帧误触 ⇒ 冻结帧每换一行仍全量重合成
        // （W160 冻结的「跳过重合成」失效）。现在只有真实效果输入变更（press/effectsKey）才置脏。
        // 位掩码真值表：
        assertEquals(SCOPE_SYNC_NONE, scopeSyncMask(effectInputChanged = false, sizeChanged = false), "无变化必须 NONE")
        assertEquals(SCOPE_SYNC_SIZE, scopeSyncMask(effectInputChanged = false, sizeChanged = true), "仅尺寸变必须只带 SIZE 位")
        assertEquals(SCOPE_SYNC_EFFECT, scopeSyncMask(effectInputChanged = true, sizeChanged = false), "效果输入变必须带 EFFECT 位")
        assertEquals(
            SCOPE_SYNC_EFFECT or SCOPE_SYNC_SIZE,
            scopeSyncMask(effectInputChanged = true, sizeChanged = true),
            "双变必须两位都在（非 SIZE 单值 ⇒ 照常置脏）",
        )
        // 源码钉：draw 必须把「仅尺寸」分流为 markDirtyOnChange=false；updateEffects 的 dirty 必须受闸门；
        // observeEffects（按压等 observed 读变更）保持默认 markDirty=true（W161-F1 不被削弱）。
        val source = readSource()
        assertTrue(
            source.contains("if (sync != SCOPE_SYNC_NONE) updateEffects(markDirtyOnChange = sync != SCOPE_SYNC_SIZE)"),
            "draw 期状态同步必须把「仅尺寸」与效果变更分流（SIZE 不得置合成脏）",
        )
        val ue = source.indexOf("private fun updateEffects(")
        assertTrue(ue > 0, "updateEffects 必须存在")
        val nextFn = source.indexOf("override fun", ue + 10)
        val ueBody = source.substring(ue, if (nextFn > ue) nextFn else source.length)
        assertTrue(
            ueBody.contains("if (markDirtyOnChange && layer.renderEffect !== effect) effectDirty = true"),
            "effectDirty 必须受 markDirtyOnChange 闸门保护（无闸门 = 流式换行每行重合成，冻结白做）",
        )
        assertFalse(
            Regex("if \\(layer\\.renderEffect !== effect\\)").containsMatchIn(ueBody),
            "无闸门的 effectDirty 旧形态不得复活",
        )
        assertTrue(
            source.contains("observeReads { updateEffects() }"),
            "observeEffects 必须保持默认 markDirty=true（按压反馈绕过冻结不被削弱）",
        )
    }

    @Test
    fun dirtyBypassesFreezeForEffectResynthesis() {
        // W161 P2-1：冻结窗口内 effectDirty（按压 / renderEffect 引用变化）必须重合成；
        // 只有纯布局驱动的 needsResynthesize 才被 frozen 拦。删 effectDirty 例外必红。
        assertTrue(
            shouldResynthesizeEffect(outBlank = true, effectDirty = false, frozen = true, needsResynthesize = false),
            "空层必合成（冻结不得挡首合成）",
        )
        assertTrue(
            shouldResynthesizeEffect(outBlank = false, effectDirty = true, frozen = true, needsResynthesize = true),
            "effectDirty 必须绕过冻结——否则按压玻璃反馈被推迟到解冻（P2-1 回归）",
        )
        assertFalse(
            shouldResynthesizeEffect(outBlank = false, effectDirty = false, frozen = true, needsResynthesize = true),
            "冻结窗内纯布局变化必须跳过重合成——否则流式每帧重合成（白冻回归）",
        )
        assertTrue(
            shouldResynthesizeEffect(outBlank = false, effectDirty = false, frozen = false, needsResynthesize = true),
            "非冻结帧必须重合成",
        )
        assertFalse(
            shouldResynthesizeEffect(outBlank = false, effectDirty = false, frozen = false, needsResynthesize = false),
            "缓存命中且非脏非空必须跳过",
        )
    }
    /**
     * W195：解冻调度不得在每次布局回调（滚动/流式逐帧）都 removeCallbacks + postDelayed。
     * 可见 N 枚玻璃 × 60fps × 2 次 Handler 操作/秒 = 主线程队列无谓翻腾；改为单次挂起
     * （hasCallbacks 守卫），到期若仍在窗口内只按剩余时长重排一次，满窗才 invalidateDraw。
     * 变异（恢复 removeCallbacks / 删 hasCallbacks 守卫 / 到期不复核 remain）必红。
     */
    @Test
    fun unfreezeSchedulerIsSinglePendingReArmNotPerFrameRepost() {
        val source = readSource()
        val start = source.indexOf("private fun scheduleBackdropUnfreeze()")
        assertTrue(start >= 0, "找不到 scheduleBackdropUnfreeze（调度被改名或删除）")
        val end = source.indexOf("private fun observeEffects()", start + 10)
        val fn = source.substring(start, if (end > start) end else source.length)
        assertFalse(fn.contains("removeCallbacks"), "调度内不得 removeCallbacks（每帧清队列 = W195 要消除的开销）")
        assertTrue(
            fn.contains("if (!handler.hasCallbacks(unfreezeRunnable)) handler.postDelayed(unfreezeRunnable, BACKDROP_FREEZE_WINDOW_MS)"),
            "必须用 hasCallbacks 守卫单次挂起",
        )
        val r0 = source.indexOf("private val unfreezeRunnable: Runnable = Runnable {")
        assertTrue(r0 >= 0, "找不到 unfreezeRunnable（类型显式声明缺失会编译失败；改名须同步本钉）")
        val r1 = source.indexOf("private val recordBackdropBlock", r0)
        val runnable = source.substring(r0, if (r1 > r0) r1 else source.length)
        assertTrue(
            runnable.contains("val remain = BACKDROP_FREEZE_WINDOW_MS - (SystemClock.uptimeMillis() - lastBackdropLayoutAt)"),
            "到期必须复核剩余窗口",
        )
        assertTrue(
            runnable.contains("if (remain > 0) unfreezeHandler?.postDelayed(unfreezeRunnable, remain) else invalidateDraw()"),
            "窗口未满必须按剩余时长重排（不是整窗重排/立即解冻）",
        )
        assertTrue(
            source.substring(source.indexOf("override fun onDetach()")).contains("unfreezeHandler?.removeCallbacks(unfreezeRunnable)"),
            "detach 仍须清掉挂起回调",
        )
    }
}
