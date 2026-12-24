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
}
