package com.rickeal.liquidharness.core.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking

/**
 * 响应头到达前的取消闸：三个窗口各一条行为判据。
 * 第三条钉的是「复位只发生在 run 起点」—— 它是第三窗口（stop 早于 collect）的前提。
 */
class AttemptCancellationTest {

    @Test
    fun cancelAfterRegistrationInvokesTheCallCanceller() {
        val gate = AttemptCancellation()
        var cancels = 0
        gate.register { cancels += 1 }

        gate.cancel()

        assertEquals(1, cancels)
    }

    @Test
    fun registrationAfterStopCancelsImmediately() {
        val gate = AttemptCancellation()
        gate.cancel()
        var cancels = 0

        gate.register { cancels += 1 }

        assertEquals(1, cancels)
    }

    @Test
    fun resetAtRunStartStopsAnOldCancelFromAffectingTheNextRun() {
        val gate = AttemptCancellation()
        var oldCancels = 0
        var newCancels = 0
        gate.register { oldCancels += 1 }
        gate.cancel()

        gate.resetForNewRun()
        gate.register { newCancels += 1 }
        gate.cancel()

        assertEquals(1, oldCancels)
        assertEquals(1, newCancels)
    }

    /**
     * W79：stop 跨重试生效的**独立行为判据**（此前只有 KDoc 自述，无用例）。
     *
     * 一次 run 内 retry **不**调用 [AttemptCancellation.resetForNewRun]：第一次 attempt 的
     * Call 被 cancel 后，第二次 attempt 的 `onCallCreated` 再次 register 时必须**立即**
     * 拿到「已停止」并 cancel，否则被掐断的请求会被重发一次。
     *
     * 必红变异：把 `register` 的 `if (stopped) true` 改成无条件 `false`（即重试注册不生效）
     * ⇒ retryCancels 保持 0 ⇒ 本用例红；把 `cancel` 里 `stopped = true` 改成 `stopped = false`
     * ⇒ 同样红。两种变异都独立命中，非空转。
     */
    @Test
    fun stopDuringAnAttemptCancelsEveryLaterRegistrationUntilRunStart() {
        val gate = AttemptCancellation()
        var firstAttemptCancels = 0
        var retryCancels = 0

        gate.register { firstAttemptCancels += 1 }
        gate.cancel() // 用户在第一次 attempt 的读流中停止
        gate.register { retryCancels += 1 } // 重试路径重新登记 Call

        assertEquals(1, firstAttemptCancels)
        assertEquals(1, retryCancels, "stop 必须跨重试粘滞，重试登记应被立即取消")

        // 只有 run 起点才允许复位：复位后新 run 的第一次登记不再被历史 stop 影响。
        gate.resetForNewRun()
        var nextRunCancels = 0
        gate.register { nextRunCancels += 1 }
        assertEquals(0, nextRunCancels, "beginRun 复位后新 run 不得继承上一 run 的停止态")
    }

    /**
     * W196（F-A1）：`cancelInFlight` 只取消在途 Call，**不置粘滞停止态**。collect 被取消而 run 仍在
     * 继续时（摘要超时回落 L1、首字节看门狗后的内核级重试）走这里 —— 此前 watcher 走 `cancel()`，
     * 粘滞的停止态让本 run 后续请求在登记时即被取消，误报 `network error`。
     *
     * 必红变异：`cancelInFlight` 里补回 `stopped = true` ⇒ 后续登记被立即取消、本用例红；
     * 删掉 `action?.invoke()` ⇒ 在途 Call 没被取消、第一条断言红。
     */
    @Test
    fun cancelInFlightCancelsTheCurrentCallWithoutStickyStop() {
        val gate = AttemptCancellation()
        var firstCancels = 0
        var laterCancels = 0
        gate.register { firstCancels += 1 }

        gate.cancelInFlight()

        assertEquals(1, firstCancels)
        gate.register { laterCancels += 1 }
        assertEquals(0, laterCancels, "cancelInFlight 不得粘滞：后续登记必须照常放行")
        // 停止信号同样不被触发：退避等待不会把它当成「用户已停止」。
        assertEquals(false, runBlocking { gate.awaitStopDuringBackoff(0) })
    }
}
