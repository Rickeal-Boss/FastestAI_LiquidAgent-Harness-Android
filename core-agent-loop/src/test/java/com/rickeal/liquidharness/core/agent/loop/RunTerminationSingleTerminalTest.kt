package com.rickeal.liquidharness.core.agent.loop

import com.rickeal.liquidharness.core.agent.policy.AgentPolicy
import com.rickeal.liquidharness.core.agent.tool.ToolRegistry
import com.rickeal.liquidharness.core.model.AgentEvent
import com.rickeal.liquidharness.core.model.FinishReason
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 终态唯一性判据（W173 F1）。
 *
 * 正常终态之后用户迟到点停止：`AgentRunnerCancel.cancel()` 置 `state.cancelled`，
 * `AgentRunner.run` 原本仅凭它补发 `AgentEvent.Cancelled`，造成双终态。
 * 修复后 `RunState.terminalEmitted` 是唯一真值，5 个 `RunTermination.emit*` 全部走 CAS 闸。
 */
class RunTerminationSingleTerminalTest {

    private fun context(
        events: MutableList<AgentEvent>,
        state: RunState = RunState.forRequest(testRequest()),
    ): TurnContext = TurnContext(
        request = testRequest(),
        policy = AgentPolicy(),
        engine = FakeEngine(scripts = emptyList()),
        tools = ToolRegistry(),
        state = state,
        emit = { events += it },
    )

    @Test
    fun emitFinishedThenLateCancelProducesExactlyOneTerminalEvent() {
        val events = mutableListOf<AgentEvent>()
        val ctx = context(events)
        val termination = RunTermination()

        runBlocking {
            termination.emitFinished(ctx, FinishReason.STOP)
            ctx.state.markCancelled()
            termination.emitCancelled(ctx)
            termination.emitFailed(ctx, "late failure")
            termination.emitBreaker(ctx, "late breaker")
            termination.emitMaxRounds(ctx)
        }

        assertEquals(1, events.size, "all five emit entries must share one terminal CAS gate")
        assertTrue(events.single() is AgentEvent.Finished)
        assertTrue(ctx.state.cancelled)
        assertTrue(ctx.state.terminalEmitted)
        assertFalse(ctx.state.tryMarkTerminalEmitted(), "CAS must reject a second terminal claim")
    }

    @Test
    fun markCancelledDoesNotClaimTerminalUntilAnEmitRuns() {
        val state = RunState.forRequest(testRequest())
        assertFalse(state.terminalEmitted)

        state.markCancelled()
        assertFalse(state.terminalEmitted, "cancel flag alone must not block the unique terminal emit")
        assertTrue(state.tryMarkTerminalEmitted())
        assertTrue(state.terminalEmitted)
        assertFalse(state.tryMarkTerminalEmitted())
    }

    @Test
    fun nonCancellationEmitFailureRollsBackClaimForFallbackFailed() {
        val events = mutableListOf<AgentEvent>()
        var failFirst = true
        val req = testRequest()
        val state = RunState.forRequest(req)
        val ctx = TurnContext(
            request = req,
            policy = AgentPolicy(),
            engine = FakeEngine(scripts = emptyList()),
            tools = ToolRegistry(),
            state = state,
            emit = { e ->
                if (failFirst && e is AgentEvent.Finished) {
                    failFirst = false
                    throw IllegalStateException("injected channel send failure")
                }
                events += e
            },
        )
        val termination = RunTermination()

        var threw = false
        runBlocking {
            try {
                termination.emitFinished(ctx, FinishReason.STOP)
            } catch (expected: IllegalStateException) {
                threw = true
            }
        }
        assertTrue(threw)
        assertFalse(state.terminalEmitted, "非取消异常投递失败后 CAS 资格必须回滚（该事件未入队）")
        assertTrue(events.isEmpty())

        runBlocking { termination.emitFailed(ctx, "fallback after emit failure") }
        assertEquals(1, events.size, "兜底 emitFailed 不得被已抢位的 CAS 吞掉")
        assertTrue(events.single() is AgentEvent.Failed)
        assertTrue(state.terminalEmitted)

        val ceState = RunState.forRequest(testRequest())
        val ceCtx = TurnContext(request = req, policy = AgentPolicy(), engine = FakeEngine(scripts = emptyList()), tools = ToolRegistry(), state = ceState, emit = { throw CancellationException("cancelled send") })
        var ceCaught = false
        runBlocking {
            try {
                termination.emitFinished(ceCtx, FinishReason.STOP)
            } catch (expected: CancellationException) {
                ceCaught = true
            }
        }
        assertTrue(ceCaught)
        assertTrue(ceState.terminalEmitted, "CancellationException 不得回滚 CAS（防外层重复补发终态）")
    }
}
