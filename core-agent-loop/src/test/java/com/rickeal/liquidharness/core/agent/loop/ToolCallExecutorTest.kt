package com.rickeal.liquidharness.core.agent.loop

import com.rickeal.liquidharness.core.agent.approval.ToolApprovalDecision
import com.rickeal.liquidharness.core.agent.policy.AgentPolicy
import com.rickeal.liquidharness.core.model.AgentEvent
import com.rickeal.liquidharness.core.model.AgentMode
import com.rickeal.liquidharness.core.model.FinishReason
import com.rickeal.liquidharness.core.model.GenerationEvent
import com.rickeal.liquidharness.core.model.Role
import com.rickeal.liquidharness.core.model.SecretRedactor
import com.rickeal.liquidharness.core.model.TerminationReason
import com.rickeal.liquidharness.core.model.ToolCall
import com.rickeal.liquidharness.core.model.ToolEffect
import com.rickeal.liquidharness.core.model.ToolParamType
import com.rickeal.liquidharness.core.model.ToolParameter
import com.rickeal.liquidharness.core.model.ToolResult
import java.util.concurrent.Executors
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * 执行流水线单测：未知工具、坏参数、拒绝节流、失败连击熔断、工具往返落库。
 *
 * 事件序列纪律（`AGENTS.md` §五.3）在这里有两条钉子：
 * - 未知工具**只能**发 `ToolSkipped`（没有 spec 就没有轨迹创建点）；
 * - 任何走到了执行的调用，`ToolCallStarted` 必须早于 `ToolResultReceived`。
 */
class ToolCallExecutorTest {

    @Test
    fun unknownToolIsSkippedWithoutResultEvent() {
        val events = mutableListOf<AgentEvent>()
        val ctx = testContext(events)
        val call = ToolCall(id = "c1", name = "nope", argumentsJson = "{}")

        val outcome = runBlocking { ToolCallExecutor().execute(ctx, listOf(call)) }

        assertEquals(ToolCallExecutor.Outcome.Continue, outcome)
        assertEquals("unknown tool", events.filterIsInstance<AgentEvent.ToolSkipped>().single().reason)
        assertTrue(events.none { it is AgentEvent.ToolResultReceived })
    }

    @Test
    fun invalidArgumentsAreNotExecutedButStillReported() {
        val events = mutableListOf<AgentEvent>()
        val spec = fakeSpec(
            name = "needs_path",
            parameters = listOf(ToolParameter("path", ToolParamType.STRING, "required path")),
        )
        val tool = FakeTool(spec)
        val ctx = testContext(events, registered = listOf(tool))
        val call = ToolCall(id = "c1", name = "needs_path", argumentsJson = "{}")

        runBlocking { ToolCallExecutor().execute(ctx, listOf(call)) }

        assertEquals(0, tool.invocations)
        val result = events.filterIsInstance<AgentEvent.ToolResultReceived>().single().result
        assertFalse(result.ok)
        assertTrue(result.errorMessage.orEmpty().contains("path"))
        // 轨迹创建点必须在结果之前（UI 只更新不新建）。
        assertTrue(events.indexOfFirst { it is AgentEvent.ToolCallStarted } <
            events.indexOfFirst { it is AgentEvent.ToolResultReceived })
    }

    @Test
    fun twoDenialsSuppressTheThirdApprovalCard() {
        val events = mutableListOf<AgentEvent>()
        val tool = FakeTool(fakeSpec(name = "gated", requiresConfirmation = true))
        val executor = ToolCallExecutor()
        val ctx = testContext(events, registered = listOf(tool), approval = { _, _ -> ToolApprovalDecision.Deny })

        // 同一个执行器 = 同一次 run（TurnLoop 每 run 建一个），计数必须跨调用累积。
        runBlocking {
            repeat(3) { round ->
                executor.execute(ctx, listOf(ToolCall(id = "c" + round, name = "gated", argumentsJson = "{}")))
            }
        }

        assertEquals(2, events.count { it is AgentEvent.ApprovalRequested })
        assertEquals(3, events.count { it is AgentEvent.ToolResultReceived })
        assertEquals(0, tool.invocations)
    }

    @Test
    fun fourConsecutiveFailuresTripTheBreaker() {
        val events = mutableListOf<AgentEvent>()
        val tool = FakeTool(fakeSpec(name = "boom")) { _ ->
            ToolResult(name = "boom", ok = false, errorMessage = "nope")
        }
        // 每轮换参数：否则第 3 次会先被同参护栏拦下，失败连击永远到不了 4。
        val scripts = (1..4).map { n ->
            listOf(
                GenerationEvent.ToolCallDelta(0, "c" + n, "boom", "{\"n\":" + n + "}"),
                GenerationEvent.Finished(FinishReason.TOOL_CALLS),
            )
        }
        val ctx = testContext(
            events = events,
            registered = listOf(tool),
            engine = FakeEngine(scripts = scripts),
        )

        val step = runBlocking { TurnLoop(generation = GenerationRound(backoff = {})).run(ctx) }

        assertEquals(Step.Terminated, step)
        assertEquals(4, tool.invocations)
        val failed = events.filterIsInstance<AgentEvent.Failed>().single()
        assertEquals(TerminationReason.BreakerTripped, failed.terminatedBy)
    }

    @Test
    fun toolRoundIsCommittedAsPairedModelAndToolMessages() {
        val events = mutableListOf<AgentEvent>()
        val tool = FakeTool(fakeSpec(name = "echo"))
        val ctx = testContext(events, registered = listOf(tool))
        val call = ToolCall(id = "call-1", name = "echo", argumentsJson = "{}")

        runBlocking { ToolCallExecutor().execute(ctx, listOf(call)) }

        val working = ctx.state.working()
        val model = working[working.size - 2]
        val toolMessage = working[working.size - 1]
        assertEquals(Role.MODEL, model.role)
        assertEquals("call-1", model.toolCalls.single().id)
        assertEquals(Role.TOOL, toolMessage.role)
        assertEquals("call-1", toolMessage.toolResults.single().callId)
        assertEquals(2, events.count { it is AgentEvent.MessageCommitted })
        assertEquals(1, ctx.state.executedToolCount)
    }

    /**
     * T-1：工具体必须跑在注入的 IO 调度器上，**不能**留在调用方线程。
     *
     * 判据用「线程名」而不是协程上下文：上下文可以继承成同一条线程而断言照样通过，
     * 线程名骗不了人。`Dispatchers.Unconfined` 也不行 —— 它会让 `runBlocking` 原地跑完，
     * 用例看起来绿、真机上照样在主线程做磁盘 IO。
     */
    @Test
    fun toolRunsOnTheInjectedIoDispatcherNotOnTheCallerThread() {
        val events = mutableListOf<AgentEvent>()
        var observedThread = ""
        val tool = FakeTool(fakeSpec(name = "io")) { _ ->
            observedThread = Thread.currentThread().name
            ToolResult(name = "io", ok = true, output = "ok")
        }
        val ctx = testContext(events, registered = listOf(tool))
        val executor = Executors.newSingleThreadExecutor { runnable -> Thread(runnable, IO_THREAD_NAME) }
            .asCoroutineDispatcher()

        try {
            runBlocking { ToolCallExecutor(ioDispatcher = executor).execute(ctx, listOf(IO_CALL)) }
        } finally {
            executor.close()
        }

        assertEquals(1, tool.invocations)
        // 名字带 `@coroutine#N` 后缀是 `asCoroutineDispatcher` 的正常行为，用前缀判。
        assertTrue(observedThread.startsWith(IO_THREAD_NAME), "ran on: $observedThread")
        assertNotEquals(Thread.currentThread().name, observedThread)
        assertTrue(events.filterIsInstance<AgentEvent.ToolResultReceived>().single().result.ok)
    }

    /** T-2：策略拦下的工具**一次都不许被调用**，且失败原因就是策略给的原因码。 */
    @Test
    fun policyBlockedToolIsNotInvokedAndReportsTheReasonCode() {
        val events = mutableListOf<AgentEvent>()
        val tool = FakePolicyGatedTool(fakeSpec(name = "clip")) { policy ->
            if (policy.allowClipboardRead) null else "clipboard read disabled by policy"
        }
        val ctx = testContext(
            events = events,
            registered = listOf(tool),
            policy = AgentPolicy(allowClipboardRead = false),
        )
        val call = ToolCall(id = "c1", name = "clip", argumentsJson = "{}")

        val outcome = runBlocking { ToolCallExecutor().execute(ctx, listOf(call)) }

        assertEquals(ToolCallExecutor.Outcome.Continue, outcome)
        assertEquals(0, tool.invocations)
        val result = events.filterIsInstance<AgentEvent.ToolResultReceived>().single().result
        assertFalse(result.ok)
        assertEquals("clipboard read disabled by policy", result.errorMessage)
    }

    /**
     * W176 F1 射程：denied / 校验失败两条路径不经过 `truncate`，事件里的结果此前
     * `displayOutput` 为空——若失败原因含敏感参数片段就是展示盲区。事件出口统一补
     * `displayOutput = redact(errorMessage)`；回灌仍用原 errorMessage（工作副本不脱敏）。
     * 变异：删掉 `withDisplayOutput` 包装 ⇒ displayOutput 为 null，本测必红。
     */
    @Test
    fun failedToolResultsCarryRedactedDisplayOutputOnTheEventPath() {
        val events = mutableListOf<AgentEvent>()
        val spec = fakeSpec(
            name = "needs_path",
            parameters = listOf(ToolParameter("path", ToolParamType.STRING, "required path")),
        )
        val tool = FakeTool(spec)
        val ctx = testContext(events, registered = listOf(tool))
        val call = ToolCall(id = "c1", name = "needs_path", argumentsJson = "{}")

        runBlocking { ToolCallExecutor().execute(ctx, listOf(call)) }

        val result = events.filterIsInstance<AgentEvent.ToolResultReceived>().single().result
        assertFalse(result.ok)
        assertEquals(
            SecretRedactor.redact(result.errorMessage.orEmpty()),
            result.displayOutput,
            "校验失败路径的事件必须带脱敏展示文本",
        )
        // 回灌面不受影响：工作副本里的 toolMessage 仍携带原文 errorMessage。
        val working = ctx.state.working()
        val toolMessage = working.last()
        assertEquals(
            result.errorMessage,
            toolMessage.toolResults.single().errorMessage,
            "回灌必须用原文（工具链数据完整性）",
        )
    }

    /** 同上，denied 路径：审批拒绝的结果同样必须带脱敏展示文本。 */
    @Test
    fun deniedToolResultAlsoCarriesRedactedDisplayOutput() {
        val events = mutableListOf<AgentEvent>()
        val tool = FakeTool(fakeSpec(name = "gated", requiresConfirmation = true))
        val ctx = testContext(events, registered = listOf(tool), approval = { _, _ -> ToolApprovalDecision.Deny })
        val call = ToolCall(id = "c1", name = "gated", argumentsJson = "{}")

        runBlocking { ToolCallExecutor().execute(ctx, listOf(call)) }

        val result = events.filterIsInstance<AgentEvent.ToolResultReceived>().single().result
        assertFalse(result.ok)
        assertEquals(
            SecretRedactor.redact(result.errorMessage.orEmpty()),
            result.displayOutput,
            "拒绝路径的事件必须带脱敏展示文本",
        )
    }

    private companion object {
        const val IO_THREAD_NAME = "tool-io-test"

        val IO_CALL = ToolCall(id = "io-1", name = "io", argumentsJson = "{}")
    }

    /**
     * W99 模式闸门：Ask 模式下列表里的写工具**不执行、不建轨迹**。
     *
     * 触发面是真实的：历史里上一轮的 `file_write` 调用会随 history 重放，
     * 切到 Ask 后若只在「下发工具面」处收窄，那条调用仍会照原样执行。
     *
     * 四条断言各自钉一件事：调用计数 0（没执行）、有 `ToolSkipped`（失败可见）、
     * 无 `ToolCallStarted`（没建轨迹 —— UI 靠这条不伪造空轨迹）、
     * 无 `ToolResultReceived`（跳过不是拒绝，不该回一条结果）。
     *
     * 变异：删掉执行层 `mode.allows` 分支 ⇒ 调用计数变 1、本用例必红。
     */
    @Test
    fun askModeSkipsWriteToolFromHistoryWithoutCreatingTrace() {
        val events = mutableListOf<AgentEvent>()
        val tool = FakeTool(fakeSpec(name = "file_write", effect = ToolEffect.WRITE))
        val ctx = testContext(
            events = events,
            registered = listOf(tool),
            request = testRequest(mode = AgentMode.ASK),
        )
        val call = ToolCall(id = "w1", name = "file_write", argumentsJson = "{}")

        val outcome = runBlocking { ToolCallExecutor().execute(ctx, listOf(call)) }

        assertEquals(ToolCallExecutor.Outcome.Continue, outcome)
        assertEquals(0, tool.invocations)
        assertEquals(1, events.count { it is AgentEvent.ToolSkipped })
        assertTrue(events.none { it is AgentEvent.ToolCallStarted })
        assertTrue(events.none { it is AgentEvent.ToolResultReceived })
    }

    /** AGENT 模式（默认）对同一调用必须放行 —— 与上一条构成方向对照，防止「一律跳过」式假绿。 */
    @Test
    fun agentModeExecutesTheSameWriteTool() {
        val events = mutableListOf<AgentEvent>()
        val tool = FakeTool(fakeSpec(name = "file_write", effect = ToolEffect.WRITE))
        val ctx = testContext(events = events, registered = listOf(tool))
        val call = ToolCall(id = "w1", name = "file_write", argumentsJson = "{}")

        val outcome = runBlocking { ToolCallExecutor().execute(ctx, listOf(call)) }

        assertEquals(ToolCallExecutor.Outcome.Continue, outcome)
        assertEquals(1, tool.invocations)
        assertEquals(1, events.count { it is AgentEvent.ToolCallStarted })
    }

    /**
     * W196（F-B3）：被模式拦截的调用**不回结果**，模型原样重发时此前既不计同参也不进振荡历史 ——
     * 每轮各烧一次满上下文请求，唯一上界是 `maxRounds`。现在第 3 次同参未执行即熔断。
     *
     * 必红变异：删掉模式拦截分支里的 `skippedEvidence` 两行 ⇒ 三次都 Continue、本用例红。
     */
    @Test
    fun thirdIdenticalModeBlockedCallTripsTheBreaker() {
        val events = mutableListOf<AgentEvent>()
        val tool = FakeTool(fakeSpec(name = "file_write", effect = ToolEffect.WRITE))
        val ctx = testContext(
            events = events,
            registered = listOf(tool),
            request = testRequest(mode = AgentMode.ASK),
        )
        val executor = ToolCallExecutor()
        val call = ToolCall(id = "w1", name = "file_write", argumentsJson = "{}")

        val outcomes = runBlocking { (1..3).map { executor.execute(ctx, listOf(call)) } }

        assertEquals(ToolCallExecutor.Outcome.Continue, outcomes[0])
        assertEquals(ToolCallExecutor.Outcome.Continue, outcomes[1])
        assertTrue(outcomes[2] is ToolCallExecutor.Outcome.Tripped, "outcomes=$outcomes")
        assertEquals(0, tool.invocations)
        // 三次都是「跳过」而不是「拒绝」：不建轨迹、不回结果。
        assertEquals(3, events.count { it is AgentEvent.ToolSkipped })
        assertTrue(events.none { it is AgentEvent.ToolCallStarted })
    }

    /** F-B3 的第二条出口：未知工具同样计数；换参即清零（同参计数不跨参数连坐）。 */
    @Test
    fun thirdIdenticalUnknownToolCallTripsButDifferentArgsReset() {
        val events = mutableListOf<AgentEvent>()
        val ctx = testContext(events)
        val executor = ToolCallExecutor()
        val same = ToolCall(id = "u1", name = "ghost", argumentsJson = "{}")
        val other = ToolCall(id = "u2", name = "ghost", argumentsJson = "{\"n\":1}")

        val outcomes = runBlocking {
            listOf(same, same, other, other, other).map { executor.execute(ctx, listOf(it)) }
        }

        // 第 3 次换参仍放行：同参计数不跨参数连坐；换参后的第 3 次才熔断。
        assertEquals(ToolCallExecutor.Outcome.Continue, outcomes[0])
        assertEquals(ToolCallExecutor.Outcome.Continue, outcomes[1])
        assertEquals(ToolCallExecutor.Outcome.Continue, outcomes[2])
        assertEquals(ToolCallExecutor.Outcome.Continue, outcomes[3])
        assertTrue(outcomes[4] is ToolCallExecutor.Outcome.Tripped, "outcomes=$outcomes")
    }
}
