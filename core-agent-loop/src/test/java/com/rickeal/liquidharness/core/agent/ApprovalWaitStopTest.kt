package com.rickeal.liquidharness.core.agent

import com.rickeal.liquidharness.core.agent.approval.ToolApprovalDecision
import com.rickeal.liquidharness.core.agent.approval.ToolApprovalHandler
import com.rickeal.liquidharness.core.agent.loop.FakeEngine
import com.rickeal.liquidharness.core.agent.loop.FakeTool
import com.rickeal.liquidharness.core.agent.loop.fakeSpec
import com.rickeal.liquidharness.core.agent.loop.testRequest
import com.rickeal.liquidharness.core.agent.tool.ToolRegistry
import com.rickeal.liquidharness.core.model.AgentEvent
import com.rickeal.liquidharness.core.model.FinishReason
import com.rickeal.liquidharness.core.model.GenerationEvent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * B10 第三窗口：**审批卡等待期间用户点停止**（「门闩 stop 静默吞消息」）。
 *
 * 三窗口的另外两个（冷启首帧复位 / 退避等待内 stop）由 core-engine 的
 * `RemoteLlmEnginePreHeaderCancelTest` 与 `RemoteLlmEngineBackoffStopTest` 钉住；
 * 本类钉第三个：审批 handler 挂在裁决上（卡已弹、run 在途）时 `cancel()` 必须
 * ① 让在途 run 以 `Cancelled` 收尾 —— 停止消息不被吞；
 * ② 取消**之后**才到达的裁决（迟到 AllowOnce）不得让工具执行 —— 挂起的审批不迟到生效。
 *
 * 时序用 latch 排死，不靠 sleep：卡已弹（handler 已挂起）→ stop → 观察到
 * `Cancelled`（run 已真正终止、handler 协程已拆除）→ 才放行迟到裁决。
 * 两处 `withTimeout(5_000)` 是防挂死的护栏，不是时序依据。
 *
 * ## 必红变异
 *
 * - 删 `AgentRunnerCancel.cancel()` 的 `active.job?.cancel(...)`（只留 markCancelled +
 *   `engine.stop()`）⇒ handler 仍挂在裁决上、`Cancelled` 永不发出 ⇒ 第一处
 *   `withTimeout(5_000)` 判红（stop 被吞）。
 * - 把 `ToolApprovalFlow.awaitDecision` 的 `catch (c: CancellationException) { throw c }`
 *   改成吞掉取消（继续等裁决或直接放行）⇒ 迟到 AllowOnce 让工具执行 ⇒
 *   `tool.invocations == 1` 判红（迟到生效）。
 *
 * 「裁决已送达、stop 毫秒级后到」的更窄竞态 JVM 不可稳定构造 ⇒ 仅正控（真机）。
 */
class ApprovalWaitStopTest {

    @Test
    fun stopWhileApprovalWaitsCancelsRunAndLateDecisionDoesNotExecute() = runBlocking {
        val cardUp = CompletableDeferred<Unit>()
        val lateDecision = CompletableDeferred<ToolApprovalDecision>()
        val handler: ToolApprovalHandler = { _, _ ->
            cardUp.complete(Unit)
            lateDecision.await()
        }
        val tool = FakeTool(fakeSpec(name = "gated", requiresConfirmation = true))
        val engine = FakeEngine(
            scripts = listOf(
                listOf(
                    GenerationEvent.ToolCallDelta(0, "c1", "gated", "{}"),
                    GenerationEvent.Finished(FinishReason.TOOL_CALLS),
                ),
            ),
        )
        val runner = AgentRunner(engine = engine, tools = ToolRegistry().apply { register(tool) })
        val events = mutableListOf<AgentEvent>()
        val cancelledSeen = CompletableDeferred<Unit>()

        val collector = launch {
            runner.run(testRequest(), approval = handler).collect { event ->
                events += event
                if (event is AgentEvent.Cancelled) cancelledSeen.complete(Unit)
            }
        }

        // 卡已弹、handler 挂在裁决上 = 门闩窗口；此时用户点停止。
        cardUp.await()
        runner.cancel()
        // run 必须真正终止（Cancelled 已发出）——「停止」没有被静默吞掉。
        withTimeout(5_000) { cancelledSeen.await() }
        // 取消之后才到达的裁决：不得迟到生效。
        lateDecision.complete(ToolApprovalDecision.AllowOnce)
        withTimeout(5_000) { collector.join() }

        assertEquals(0, tool.invocations, "取消后迟到的 AllowOnce 不得让工具执行")
        assertTrue(events.none { it is AgentEvent.ToolResultReceived }, "工具未执行就不该有结果事件")
        assertTrue(events.none { it is AgentEvent.Finished }, "取消的 run 不得以 Finished 收尾")
        assertFalse(runner.isBusy, "run 结束后忙碌态必须复位")
    }
}
