package com.rickeal.liquidharness.core.design.liquid

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import androidx.compose.ui.unit.IntSize

/**
 * W142 性能判据：backdrop 录制缓存裁决点 [needsBackdropRecord]。
 * 四态：首录（正控）/ 纯 content 重绘跳过（核心负控）/ 尺寸变重录 / 戳变重录。
 */
class NeedsBackdropRecordTest {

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
    fun firstRecordAlwaysRecords() {
        // 首次（recordedStamp = -1 哨兵）：任何 stamp/size 都必须录，否则玻璃永远空白。
        assertTrue(needsBackdropRecord(0, IntSize(100, 80), -1, IntSize(0, 0)))
        assertTrue(needsBackdropRecord(7, IntSize(100, 80), -1, IntSize(100, 80)))
    }

    @Test
    fun contentOnlyRedrawSkipsRecord() {
        // 核心行为：同戳同尺寸（流式吐字 / 指示器动画 / 打字的纯 content 重绘）⇒ 跳过重录。
        assertFalse(needsBackdropRecord(3, IntSize(340, 200), 3, IntSize(340, 200)))
    }

    @Test
    fun sizeChangeForcesRecord() {
        // 气泡长高（换行）/ padding 变 ⇒ 玻璃面积变 ⇒ 必须重录。
        assertTrue(needsBackdropRecord(3, IntSize(340, 240), 3, IntSize(340, 200)))
        assertTrue(needsBackdropRecord(3, IntSize(340, 200), 3, IntSize(0, 0)))
    }

    @Test
    fun stampChangeForcesRecord() {
        // 滚动 / 按压 / 壁纸 state 变（onGloballyPositioned / onObservedReadsChanged bump）⇒ 重录。
        assertTrue(needsBackdropRecord(4, IntSize(340, 200), 3, IntSize(340, 200)))
    }

    /**
     * W143（ⓒ-1 销账）：onGloballyPositioned 坐标去重 —— bump 戳必须包在
     * `lastLayout` 比较条件内；兄弟重组（流式文本变高）回调但坐标未变时不得重录。
     * 删字段 / 恢复无条件 bump 必红。
     */
    @Test
    fun positionCallbackDedupesUnchangedCoordinates() {
        val source = readSource()
        val gp = source.indexOf("override fun onGloballyPositioned")
        assertTrue(gp > 0, "onGloballyPositioned 必须存在")
        val nextFn = source.indexOf("override fun", gp + 10)
        val body = source.substring(gp, if (nextFn > gp) nextFn else source.length)
        assertTrue(body.contains("lastLayout"), "必须用 lastLayout 记录上次布局（删字段必红）")
        assertTrue(
            body.contains("last.first != position || last.second != coordinates.size"),
            "必须同时比较位置与尺寸（只比其一 ⇒ 该重录时不录/不该录时录）",
        )
        val condIdx = body.indexOf("if (last == null ||")
        assertTrue(condIdx > 0, "bump 必须包在去重条件内")
        val bumpIdx = body.indexOf("backdropStamp++", condIdx)
        assertTrue(bumpIdx > condIdx, "backdropStamp++ 必须在条件之后（无条件 bump 必红）")
        val closeIdx = body.indexOf("}", bumpIdx)
        assertTrue(closeIdx > bumpIdx, "bump 必须在 if 块内（块未闭合 = 结构漂移）")
        assertTrue(body.indexOf("backdropStamp++") == bumpIdx, "函数体内只允许一次 bump（去重后不应有无条件副本）")
    }

    @Test
    fun predicateIsPureTotalFunction() {
        // 全量对齐：与手算布尔式逐值相等（防判据与实现脱钩的双写漂移）。
        assertEquals(
            (3 != 3) || (IntSize(1, 1) != IntSize(1, 1)),
            needsBackdropRecord(3, IntSize(1, 1), 3, IntSize(1, 1)),
        )
        assertEquals(
            (4 != 3) || (IntSize(1, 1) != IntSize(1, 1)),
            needsBackdropRecord(4, IntSize(1, 1), 3, IntSize(1, 1)),
        )
    }
}
