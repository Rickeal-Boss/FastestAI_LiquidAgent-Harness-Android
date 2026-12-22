package com.rickeal.liquidharness.core.design.liquid

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * W159 滚动冻结判据（真机 gfxinfo 驱动）：滚动中每帧位置变化会 bump backdropStamp，
 * 若每帧全量「重录 backdrop + RenderEffect 合成」，GPU 侧 p90 ≈ 40ms（UI 线程 <1ms）。
 * 冻结窗口内贴旧层、超时帧解冻重录——真值表钉 [shouldFreezeBackdropRecord] 的语义边界，
 * 源码钉 draw 路径的「frozen 不录、解冻必录」结构与位移回调的调度接线。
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
        // 窗口内 + 有旧层 + 尺寸未变 ⇒ 冻结（贴旧层，滚动中 GPU 零重录）。
        assertTrue(
            shouldFreezeBackdropRecord(
                hasRecordedLayer = true, sizeUnchanged = true,
                msSinceLastMove = 16, freezeWindowMs = 90,
            ),
            "滚动中（16ms < 90ms）必须冻结——否则每帧全量重录+合成，GPU p90 40ms",
        )
        // 首帧无旧层 ⇒ 不冻（没有可贴的层，玻璃会空白）。
        assertFalse(
            shouldFreezeBackdropRecord(
                hasRecordedLayer = false, sizeUnchanged = true,
                msSinceLastMove = 16, freezeWindowMs = 90,
            ),
            "首帧（recordedStamp == -1）必须录——冻结空层 = 玻璃消失",
        )
        // 尺寸变化 ⇒ 不冻（旧层拉伸错位；键盘弹起/气泡长高必须立刻重录）。
        assertFalse(
            shouldFreezeBackdropRecord(
                hasRecordedLayer = true, sizeUnchanged = false,
                msSinceLastMove = 16, freezeWindowMs = 90,
            ),
            "布局尺寸变化必须录——贴错尺寸旧层会拉伸错位",
        )
        // 窗口超时 ⇒ 不冻（解冻重录，玻璃内容回到与壁纸对齐）。
        assertFalse(
            shouldFreezeBackdropRecord(
                hasRecordedLayer = true, sizeUnchanged = true,
                msSinceLastMove = 91, freezeWindowMs = 90,
            ),
            "超窗后必须解冻重录——滚动停止 90ms 内玻璃内容恢复对齐",
        )
        // 窗口 ≤ 0 ⇒ 永不冻结（开关语义：0 = 关闭冻结）。
        assertFalse(
            shouldFreezeBackdropRecord(
                hasRecordedLayer = true, sizeUnchanged = true,
                msSinceLastMove = 0, freezeWindowMs = 0,
            ),
            "freezeWindowMs = 0 必须不冻（开关关闭语义）",
        )
    }

    @Test
    fun windowConstantMatchesCriteria() {
        assertTrue(
            BACKDROP_FREEZE_WINDOW_MS in 50..200,
            "冻结窗口须在 50~200ms：太短滚动一抖就重录（白冻）、太长停止后玻璃迟迟不对齐",
        )
    }

    @Test
    fun drawPathHonorsFreezeBeforeRecord() {
        val source = readSource()
        // 结构钉：draw 路径先算 mustRecord 再算 frozen，且 record 被冻结拦截（不是仅打日志）。
        val drawIdx = source.indexOf("val mustRecord = needsBackdropRecord(backdropStamp")
        assertTrue(drawIdx > 0, "draw 路径找不到 mustRecord 判定——录制缓存被移走？")
        val frozenIdx = source.indexOf("val frozen = mustRecord && shouldFreezeBackdropRecord", drawIdx)
        assertTrue(frozenIdx > drawIdx, "mustRecord 之后必须紧跟 frozen 判定（删冻结 = 变异必红）")
        val recordIdx = source.indexOf("if (mustRecord && !frozen) {", frozenIdx)
        assertTrue(
            recordIdx > frozenIdx,
            "录制入口必须是「mustRecord && !frozen」——冻结必须真正拦住 recordLayer 调用",
        )
        // 解冻接线：位移回调里记时刻 + 调度延迟重绘（滚动停止后无人触发 draw 会卡在冻结态）。
        assertTrue(
            source.contains("lastBackdropMoveAt = SystemClock.uptimeMillis()"),
            "位移回调必须记 uptimeMillis 时刻（单调时钟，防系统时间跳变）",
        )
        assertTrue(
            source.contains("scheduleBackdropUnfreeze"),
            "必须有解冻调度——滚动停止后没有逐帧回调，不解冻 = 玻璃永久冻结",
        )
    }
}
