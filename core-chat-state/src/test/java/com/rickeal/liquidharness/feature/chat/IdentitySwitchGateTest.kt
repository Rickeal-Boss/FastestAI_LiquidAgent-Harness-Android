package com.rickeal.liquidharness.feature.chat

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** W174：身份切换串行门真实协程行为判据（非纯文本钉）。 */
class IdentitySwitchGateTest {

    @Test
    fun serializesInFlightRotationsAndSkipsSupersededIntents() {
        runBlocking {
            val gate = IdentitySwitchGate()
            var committed = ""
            val firstEntered = CompletableDeferred<Unit>()
            val releaseFirst = CompletableDeferred<Unit>()

            val t1 = gate.begin()
            val job1 = async(Dispatchers.Default) {
                gate.run<Unit>(t1) {
                    firstEntered.complete(Unit)
                    releaseFirst.await()
                    committed = "id1"
                }
            }
            firstEntered.await()
            // 第一次切换挂起落盘中，用户点第二次新对话：begin 立即取代 latest，job2 等 mutex。
            val t2 = gate.begin()
            val job2 = async(Dispatchers.Default) { gate.run<Unit>(t2) { committed = "id2" } }
            releaseFirst.complete(Unit)
            job1.await()
            job2.await()

            assertEquals("后发起的用户意图必须最后落位，不能由先发起慢任务覆盖", "id2", committed)
            assertTrue(t1.done.isCompleted && t2.done.isCompleted)

            // 尚未执行就被取代的排队意图直接跳过，不执行过期写盘。
            val t3 = gate.begin()
            val t4 = gate.begin()
            val ran3 = gate.run(t3) { committed = "stale" }
            val ran4 = gate.run(t4) { committed = "fresh"; "done" }
            assertTrue("过期意图跳过且不执行 action", ran3 == null)
            assertEquals("done", ran4)
            assertEquals("fresh", committed)
            assertTrue(t3.done.isCompleted)
            assertEquals(false, gate.run(t4) { false })
        }
    }

    @Test
    fun doneReleasesOnCommitNotOnPostSyncAndSupersedeWakesWaiters() {
        runBlocking {
            val gate = IdentitySwitchGate()
            val t1 = gate.begin()
            val caller = launch(Dispatchers.Default) {
                gate.run(t1) { }
                // 模拟动作提交后的慢网络同步：done 必须在此之前已完成。
                delay(60_000)
            }
            try {
                withTimeout(2_000) { gate.currentDone().await() }
            } finally {
                caller.cancel()
            }

            // 等待中的旧 token 被新 begin 取代时立即放行，不等慢任务或永远挂起。
            val tOld = gate.begin()
            val waiter = async { withTimeout(2_000) { tOld.done.await() } }
            gate.begin()
            waiter.await()
            assertTrue(tOld.done.isCompleted)
            assertFalse(gate.currentDone().isCompleted)
        }
    }

    /**
     * W176：发送侧等待函数的两态行为判据（已收口 true / 超时 false）。
     * 「被新意图取代立即放行」由 currentDone 的既有判据覆盖（见
     * `doneReleasesOnCommitNotOnPostSyncAndSupersedeWakesWaiters`）——awaitCurrent 只是
     * `withTimeoutOrNull(currentDone().await())` 的包装，此处不再重复构造调度竞态场景。
     */
    @Test
    fun awaitCurrentReturnsTrueWhenSettledAndFalseOnTimeout() {
        runBlocking {
            val gate = IdentitySwitchGate()
            // 无切换在途（初始令牌已完成）⇒ 立即 true，不挂起。
            assertTrue("无在途切换必须立即返回 true", gate.awaitCurrent(1_000))

            // 在途切换在超时窗口内不收口 ⇒ false（不无限挂起；真实调用方据此置可见错误）。
            val t = gate.begin()
            val slow = launch(Dispatchers.Default) { gate.run<Unit>(t) { delay(60_000) } }
            val startedAt = System.currentTimeMillis()
            assertFalse("超时必须返回 false", gate.awaitCurrent(200))
            val elapsed = System.currentTimeMillis() - startedAt
            assertTrue("超时窗口必须生效（实际 ${elapsed}ms）", elapsed in 100..5_000)
            slow.cancel()
        }
    }

    /**
     * W180：`isSwitching` 是同步态（send 入口据此拒绝）——begin 起为真，最新令牌收口才为假；
     * 被新意图取代时旧令牌立即完成但新令牌未收口 ⇒ 仍为真（不得被旧令牌提前放行）。
     */
    @Test
    fun isSwitchingTracksLatestPendingTokenUntilCommit() {
        runBlocking {
            val gate = IdentitySwitchGate()
            assertFalse("初始无在途切换必须为 false（否则首条消息永远发不出）", gate.isSwitching())
            val t1 = gate.begin()
            assertTrue("begin 后即进入切换在途（落盘窗口内 send 必须拒绝）", gate.isSwitching())
            val job1 = async(Dispatchers.Default) {
                gate.run<Unit>(t1) { delay(10_000) }
            }
            val t2 = gate.begin()
            assertTrue("旧令牌被取代已完成，但新令牌未收口 ⇒ 仍在途", gate.isSwitching())
            assertTrue("被取代的旧令牌必须立即收口（等待者放行）", t1.done.isCompleted)
            job1.cancel()
            // 新令牌真正执行并收口（action 为空，立即完成）⇒ 放行发送。
            val ran = async(Dispatchers.Default) { gate.run(t2) { "ok" } }
            assertEquals("ok", ran.await())
            assertFalse("最新令牌收口后必须放行发送", gate.isSwitching())
        }
    }
}
