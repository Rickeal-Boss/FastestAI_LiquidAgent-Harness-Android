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
}
