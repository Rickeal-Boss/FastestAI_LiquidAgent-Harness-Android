package com.rickeal.liquidharness.core.agent.loop

import com.rickeal.liquidharness.core.agent.policy.AgentPolicy
import com.rickeal.liquidharness.core.agent.tool.ToolRegistry
import com.rickeal.liquidharness.core.model.AgentEvent
import com.rickeal.liquidharness.core.model.FinishReason
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 收尾与轮头闸门单测。
 *
 * 取消语义第 2 条硬契约（`01-architecture.md` §6.2）：取消后必须**保留已收到的正文**，
 * 否则用户点停止看到的是空白 —— 那会被当成「内容丢了」。
 */
class RunTerminationTest {

    private fun context(
        events: MutableList<AgentEvent>,
        policy: AgentPolicy = AgentPolicy(),
        state: RunState = RunState.forRequest(testRequest()),
    ): TurnContext = TurnContext(
        request = testRequest(),
        policy = policy,
        engine = FakeEngine(scripts = emptyList()),
        tools = ToolRegistry(),
        state = state,
        emit = { events += it },
    )

    @Test
    fun cancelledKeepsPartialText() {
        val events = mutableListOf<AgentEvent>()
        val ctx = context(events)
        ctx.state.appendText("first half ")
        ctx.state.appendText("of the answer")

        runBlocking { RunTermination().emitCancelled(ctx) }

        val cancelled = events.filterIsInstance<AgentEvent.Cancelled>().single()
        assertEquals("first half of the answer", cancelled.partialText)
    }

    @Test
    fun finishedReportsAccumulatedTextAndUsage() {
        val events = mutableListOf<AgentEvent>()
        val ctx = context(events)
        ctx.state.beginRound()
        ctx.state.appendText("answer")
        ctx.state.recordUsage(prompt = 100, completion = 20, cachedPrompt = 64)

        runBlocking { RunTermination().emitFinished(ctx, FinishReason.STOP) }

        val finished = events.filterIsInstance<AgentEvent.Finished>().single()
        assertEquals("answer", finished.text)
        assertEquals(100, finished.usage?.prompt)
        assertEquals(20, finished.usage?.completion)
        assertEquals(64, finished.usage?.cachedPromptTokens)
        assertEquals(null, finished.report)
    }

    /** W175：`RunState.contextLimitHint`（400 学到的真实窗口）必须透传进单向 `Failed` 事件。 */
    @Test
    fun failedEventCarriesContextLimitHint() {
        val events = mutableListOf<AgentEvent>()
        val ctx = context(events)
        ctx.state.recordContextLimitHint(1_000_000)

        runBlocking { RunTermination().emitFailed(ctx, "boom") }

        val failed = events.filterIsInstance<AgentEvent.Failed>().single()
        assertEquals("boom", failed.message)
        assertEquals(1_000_000, failed.contextLimitHint)
    }

    /** W192 · H-14：FILTER 必须带诊断卡；CANCELLED 不得当正常 Finished。 */
    @Test
    fun filterAndCancelledFinishReasonsAreNotNormalStop() = runBlocking {
        val filtered = mutableListOf<AgentEvent>()
        RunTermination().emitFinished(context(filtered), FinishReason.FILTER)
        assertEquals("ContentFiltered", filtered.filterIsInstance<AgentEvent.Finished>().single().report?.kind)

        val cancelled = mutableListOf<AgentEvent>()
        RunTermination().emitFinished(context(cancelled), FinishReason.CANCELLED)
        assertTrue(cancelled.filterIsInstance<AgentEvent.Finished>().isEmpty())
        assertEquals(1, cancelled.filterIsInstance<AgentEvent.Cancelled>().size)
    }

    @Test
    fun breakerEmitsFailedWithDiagnosticReport() {
        val events = mutableListOf<AgentEvent>()
        val ctx = context(events)

        runBlocking { RunTermination().emitBreaker(ctx, "token budget exceeded") }

        val failed = events.filterIsInstance<AgentEvent.Failed>().single()
        assertEquals("BreakerTripped", failed.report?.kind)
        assertEquals("token budget exceeded", failed.message)
    }

    /** emit 抛非 CE 异常的上下文（回滚判据注入点）。 */
    private fun failingContext(state: RunState): TurnContext = TurnContext(
        request = testRequest(),
        policy = AgentPolicy(),
        engine = FakeEngine(scripts = emptyList()),
        tools = ToolRegistry(),
        state = state,
        emit = { throw IllegalStateException("emit broke") },
    )

    /**
     * W176 P3-1：五个终态入口共用 [RunTermination.emitTerminalEvent]——投递失败（非 CE）
     * 必须回滚 CAS 并重抛，让 catch 兜底仍能补发 Failed。任一入口绕过 helper 直接 `ctx.emit`
     * 则该入口的回滚缺失 ⇒ 本测必红（此前只有 emitFinished 有覆盖，其余四入口全绿）。
     */
    @Test
    fun terminalEmissionFailureRollsBackCasForAllFiveEntries() {
        runBlocking {
            val entries: List<Pair<String, suspend (RunTermination, TurnContext) -> Unit>> = listOf(
                "emitFinished" to { t: RunTermination, ctx: TurnContext -> t.emitFinished(ctx, FinishReason.STOP) },
                "emitMaxRounds" to { t: RunTermination, ctx: TurnContext -> t.emitMaxRounds(ctx) },
                "emitBreaker" to { t: RunTermination, ctx: TurnContext -> t.emitBreaker(ctx, "boom") },
                "emitFailed" to { t: RunTermination, ctx: TurnContext -> t.emitFailed(ctx, "boom") },
                "emitCancelled" to { t: RunTermination, ctx: TurnContext -> t.emitCancelled(ctx) },
            )
            for ((name, entry) in entries) {
                val state = RunState.forRequest(testRequest())
                state.beginRound()
                try {
                    entry(RunTermination(), failingContext(state))
                    error("$name: expected emit failure to propagate")
                } catch (expected: IllegalStateException) {
                    assertEquals("emit broke", expected.message)
                    assertTrue(
                        state.tryMarkTerminalEmitted(),
                        "$name 投递失败必须回滚 CAS（兜底补发 Failed 的前提）",
                    )
                }
            }
        }
    }

    /** CE 必须原样透传且**不**回滚：取消语义下终态未发出也不允许补发（AGENTS.md §五.4）。 */
    @Test
    fun cancellationExceptionPropagatesWithoutRollback() {
        runBlocking {
            val state = RunState.forRequest(testRequest())
            val ctx = TurnContext(
                request = testRequest(),
                policy = AgentPolicy(),
                engine = FakeEngine(scripts = emptyList()),
                tools = ToolRegistry(),
                state = state,
                emit = { throw kotlinx.coroutines.CancellationException("stopped") },
            )
            try {
                RunTermination().emitCancelled(ctx)
                error("expected cancellation to propagate")
            } catch (_: kotlinx.coroutines.CancellationException) {
                // 透传即正确。
            }
            assertFalse(state.tryMarkTerminalEmitted(), "CE 不回滚（已标记终态，补发会被 CAS 挡住）")
        }
    }
}
