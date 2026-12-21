package com.rickeal.liquidharness.core.design

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.MonotonicFrameClock
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [SizeSpring] 三档规格 + [SpringSizeState] settle 契约 + [SizeBudgetHysteresis] 纯函数
 * 判据（W127 A 线 / D1 基建批）。
 *
 * 钉的是纯数据与状态层契约。`springWidth` / `springHeight` 的 measure 期行为（布局宽 ==
 * 动画值取整、内容随宽重排）属 Compose 布局期，JVM 单测不冒充 —— 由 ④/⑥ 接线波 +
 * 真机行使（如实登记，不写成「已验证」）。
 */
class SpringSizeTest {

    /**
     * 虚拟帧时钟：每帧固定推进 16ms（无真实等待）。`Animatable.animateTo` 的弹簧/tween
     * 在此钟下毫秒级真实时间内逐帧收敛，settle 契约可确定性行使。
     */
    private class VirtualFrameClock : MonotonicFrameClock {
        private var now = 0L
        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            now += 16_000_000L
            return onFrame(now)
        }
    }

    @Test
    fun gestureSpecMatchesFollowValueContract() {
        // 逐字同 DampedDragAnimation.followValue：临界阻尼（零过冲）+ 高刚度 + 细阈值。
        assertEquals(1f, SizeSpring.Gesture.dampingRatio, 1e-6f)
        assertEquals(1000f, SizeSpring.Gesture.stiffness, 1e-6f)
        // visibilityThreshold 是泛型 T?（本档显式传 0.001f，非空断言安全）。
        assertEquals(0.001f, SizeSpring.Gesture.visibilityThreshold!!, 1e-6f)
    }

    @Test
    fun expandSpecsAreUnderdampedAndDistinct() {
        // 两套展开档并存待真机 A/B（不预裁）：都欠阻尼（液体过冲），但参数可分辨。
        assertTrue(SizeSpring.Expand.dampingRatio < 1f)
        assertTrue(SizeSpring.ExpandAlt.dampingRatio < 1f)
        assertTrue(
            SizeSpring.Expand.dampingRatio != SizeSpring.ExpandAlt.dampingRatio ||
                SizeSpring.Expand.stiffness != SizeSpring.ExpandAlt.stiffness,
        )
        assertEquals(0.72f, SizeSpring.Expand.dampingRatio, 1e-6f)
        assertEquals(380f, SizeSpring.Expand.stiffness, 1e-6f)
        assertEquals(0.7f, SizeSpring.ExpandAlt.dampingRatio, 1e-6f)
        assertEquals(400f, SizeSpring.ExpandAlt.stiffness, 1e-6f)
    }

    @Test
    fun collapseIsFixedDurationPredictableTween() {
        // 收起/转场要可预测（CircularReveal 铁律：转场不用欠阻尼弹簧）：
        // 固定时长 180ms + FastOutSlowIn，与 LiquidPopupProgress.dismissSpec() 同源。
        assertEquals(180, SizeSpring.Collapse.durationMillis)
        assertEquals(FastOutSlowInEasing, SizeSpring.Collapse.easing)
    }

    @Test
    fun budgetHysteresisEnterAndExitBoundaries() {
        val max = 1_000_000L
        // 临界值本身不触发进入（严格 > 才进入降级）。
        assertFalse(SizeBudgetHysteresis.enterDegraded(1000, 1000, max))
        assertTrue(SizeBudgetHysteresis.enterDegraded(1001, 1000, max))
        // 滞后窗：退出要求面积 ≤ 上限 × (1 − 10%)。
        assertFalse(SizeBudgetHysteresis.exitDegraded(1000, 1000, max))
        assertFalse(SizeBudgetHysteresis.exitDegraded(950, 950, max))
        assertTrue(SizeBudgetHysteresis.exitDegraded(900, 1000, max))
        assertTrue(SizeBudgetHysteresis.exitDegraded(899, 1000, max))
    }

    @Test
    fun expandToSettlesAtTarget() {
        val clock = VirtualFrameClock()
        runBlocking(clock) {
            val state = SpringSizeState(this, 100f)
            val job = state.expandTo(300f)
            // settle 判据（用户字面「动画结束即 commit」）：弹簧收敛（isRunning == false）
            // 时值 == 目标。不引入 velocity 阈值等中间判据。
            job.join()
            assertEquals(300f, state.animatable.value, 0.5f)
            assertFalse(state.animatable.isRunning)
        }
    }

    @Test
    fun expandToAltSpecAlsoSettles() {
        // A/B 备选档（W126 LiquidPopup 实参 ζ=0.7/400）同样收敛到目标。
        val clock = VirtualFrameClock()
        runBlocking(clock) {
            val state = SpringSizeState(this, 0f)
            val job = state.expandTo(240f, SizeSpring.ExpandAlt)
            job.join()
            assertEquals(240f, state.animatable.value, 0.5f)
            assertFalse(state.animatable.isRunning)
        }
    }

    @Test
    fun followConvergesUnderGestureSpec() {
        // 跟手档：UNDISPATCHED 启动（首帧即生效）+ 临界阻尼弹簧 → 收敛到目标、零过冲后
        // 终止。job.join() 在虚拟时钟下逐帧推进直到收敛。
        val clock = VirtualFrameClock()
        runBlocking(clock) {
            val state = SpringSizeState(this, 0f)
            val job = state.follow(50f)
            job.join()
            assertEquals(50f, state.animatable.value, 0.5f)
            assertFalse(state.animatable.isRunning)
        }
    }

    @Test
    fun collapseToSettlesAtTarget() {
        // 收起档：tween 180ms 固定时长，虚拟时钟下 ~12 帧收敛。
        val clock = VirtualFrameClock()
        runBlocking(clock) {
            val state = SpringSizeState(this, 300f)
            val job = state.collapseTo(0f)
            job.join()
            assertEquals(0f, state.animatable.value, 0.5f)
            assertFalse(state.animatable.isRunning)
        }
    }
}
