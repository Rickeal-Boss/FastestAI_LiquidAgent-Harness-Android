package com.rickeal.liquidharness.feature.chat

import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [veilBudgetAllows] 边界判据（W126 批E / W125 外审 P3-1/P3-5）。
 *
 * 五态全覆盖：零 / 未知（同零态）、单边 4096 恰好通过、单边 4097 拦、面积恰好 400 万
 * 通过、400 万零面积余量外拦。**同源说明**：4096 / 4_000_000L 镜像自
 * `core-design-liquid` 的 `GlassLayerBudget`（internal 不可跨模块，W125 已登记手工
 * 同源）—— 本判据钉住镜像侧的边界行为，改 `GlassLayerBudget` 常量时必须同步改这里
 * 与生产函数（三处同源）。
 */
class VeilBudgetAllowsTest {

    @Test
    fun zeroAndUnknownSizesReturnFalse() {
        // 首帧 onSizeChanged 未回调 = IntSize.Zero ⇒ 宁可不画（与 GlassLayerBudget 的
        // 唯一刻意偏离：allows 对零尺寸返回 true）。
        assertFalse(veilBudgetAllows(IntSize.Zero))
        assertFalse(veilBudgetAllows(IntSize(0, 100)))
        assertFalse(veilBudgetAllows(IntSize(100, 0)))
    }

    @Test
    fun maxDimensionBoundaryPasses() {
        // 单边恰好 4096（含）：1080×4096 面积 442 万 > 400 万会被面积拦，
        // 这里用小边配对保证只测单边维度边界。
        assertTrue(veilBudgetAllows(IntSize(4096, 900)))
        assertTrue(veilBudgetAllows(IntSize(900, 4096)))
    }

    @Test
    fun overMaxDimensionIsBlocked() {
        assertFalse(veilBudgetAllows(IntSize(4097, 900)))
        assertFalse(veilBudgetAllows(IntSize(900, 4097)))
    }

    @Test
    fun maxAreaBoundaryPasses() {
        // 恰好 4_000_000 px²（含）：2000×2000 = 400 万整。
        assertTrue(veilBudgetAllows(IntSize(2000, 2000)))
    }

    @Test
    fun overMaxAreaIsBlocked() {
        // 平板视口 2560×1600 = 409.6 万 > 400 万 ⇒ 拦（W125 登记的拦截场景）。
        assertFalse(veilBudgetAllows(IntSize(2560, 1600)))
        // 单边在限内但面积超：4096×1000 = 409.6 万。
        assertFalse(veilBudgetAllows(IntSize(4096, 1000)))
    }

    @Test
    fun typicalPhoneViewportPasses() {
        // 1080×1800 ≈ 194 万 px²（W125 KDoc 记载的典型手机视口）⇒ 通过。
        assertTrue(veilBudgetAllows(IntSize(1080, 1800)))
    }
}
