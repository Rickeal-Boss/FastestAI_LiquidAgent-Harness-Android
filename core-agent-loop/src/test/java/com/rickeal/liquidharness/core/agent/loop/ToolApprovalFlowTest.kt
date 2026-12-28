package com.rickeal.liquidharness.core.agent.loop

import com.rickeal.liquidharness.core.agent.approval.ToolApprovalDecision
import com.rickeal.liquidharness.core.agent.approval.ToolApprovalHandler
import com.rickeal.liquidharness.core.agent.policy.AgentPolicy
import com.rickeal.liquidharness.core.agent.tool.tools.ClipboardTool
import com.rickeal.liquidharness.core.model.AgentEvent
import com.rickeal.liquidharness.core.model.AgentMode
import com.rickeal.liquidharness.core.model.ToolCall
import com.rickeal.liquidharness.core.model.ToolEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 审批闸门单测：无通道 fail-closed、参数级闸门（`clipboard` 的 get/set/坏 JSON）、
 * 投递超时。
 *
 * 判据都是「**该弹卡的弹了 / 不该弹的没弹**」+「工具没被执行」——
 * 只看返回值不够：一个先执行后判审批的实现能返回同样的 Decision。
 */
class ToolApprovalFlowTest {

    @Test
    fun dangerousToolWithoutChannelIsSkippedAndNotExecuted() {
        val events = mutableListOf<AgentEvent>()
        val tool = FakeTool(fakeSpec(name = "danger", dangerous = true))
        val ctx = testContext(events, registered = listOf(tool))
        val call = ToolCall(id = "c1", name = "danger", argumentsJson = "{}")

        val outcome = runBlocking { ToolCallExecutor().execute(ctx, listOf(call)) }

        assertEquals(ToolCallExecutor.Outcome.Continue, outcome)
        assertEquals(0, tool.invocations)
        assertEquals(1, events.count { it is AgentEvent.ToolSkipped })
        assertTrue(events.none { it is AgentEvent.ToolResultReceived })
        assertTrue(events.none { it is AgentEvent.ApprovalRequested })
    }

    @Test
    fun paramGateAsksOnlyForWriteActionsAndFailsClosedOnBadJson() {
        val events = mutableListOf<AgentEvent>()
        var asked = 0
        val handler = ToolApprovalHandler { _, _ ->
            asked += 1
            ToolApprovalDecision.Deny
        }
        val ctx = testContext(events, approval = handler)
        val flow = ToolApprovalFlow()
        val tool = ClipboardTool(null)

        val get = ToolCall(id = "g1", name = "clipboard", argumentsJson = "{\"action\":\"get\"}")
        assertEquals(ToolApprovalFlow.Decision.Allowed, runBlocking { flow.decide(ctx, get, tool) })
        assertEquals(0, asked)

        val set = ToolCall(id = "s1", name = "clipboard", argumentsJson = "{\"action\":\"set\",\"text\":\"x\"}")
        val setDecision = runBlocking { flow.decide(ctx, set, tool) }
        assertEquals(ToolApprovalFlow.Decision.Denied("denied by user"), setDecision)
        assertEquals(1, asked)

        // 坏 JSON：参数级闸门必须 fail-closed 弹卡（W2 判据 #4）。
        val bad = ToolCall(id = "b1", name = "clipboard", argumentsJson = "{not json")
        runBlocking { flow.decide(ctx, bad, tool) }
        assertEquals(2, asked)
        assertEquals(2, events.count { it is AgentEvent.ApprovalRequested })
    }

    @Test
    fun undeliverableApprovalCardIsDeniedInsteadOfHanging() {
        val events = mutableListOf<AgentEvent>()
        val policy = AgentPolicy(approvalEmitTimeoutMillis = 10L)
        val tool = FakeTool(fakeSpec(name = "gated", requiresConfirmation = true))
        val ctx = testContext(
            events = events,
            registered = listOf(tool),
            approval = { _, _ -> ToolApprovalDecision.AllowOnce },
            policy = policy,
            emitOverride = { event ->
                // 只让审批卡挂住：模拟「用户切后台，收集方停止」⇒ channelFlow.send 挂起。
                if (event is AgentEvent.ApprovalRequested) delay(1_000)
                events += event
            },
        )
        val call = ToolCall(id = "c1", name = "gated", argumentsJson = "{}")

        val outcome = runBlocking { ToolCallExecutor().execute(ctx, listOf(call)) }

        assertEquals(ToolCallExecutor.Outcome.Continue, outcome)
        assertEquals(0, tool.invocations)
        val result = events.filterIsInstance<AgentEvent.ToolResultReceived>().single().result
        assertFalse(result.ok)
        assertEquals("approval request could not be delivered", result.errorMessage)
    }

    /**
     * W99 工作区完全读写：**只**免三件工作区工具的卡（W201 起 memory_write 移出 ——
     * 记忆是跨会话持久化影响面，不是工作区文件；工作区里的不可信文本诱导模型写记忆
     * 等于无确认地持久化到未来所有对话，且「写免审 / 删逐次确认」处置不对称）。
     *
     * 判据是双向的：白名单内免卡（`asked` 不增、Decision=Allowed），白名单外
     * （`memory_write` / `memory_delete`）仍走审批。变异：把 `call.name in WORKSPACE_FULL_ALLOW`
     * 删掉 ⇒ 第二段断言必红；把 memory_write 加回集合 ⇒ memory_write 段必红。
     */
    @Test
    fun workspaceFullAccessSkipsCardOnlyForTheThreeWorkspaceTools() {
        val events = mutableListOf<AgentEvent>()
        var asked = 0
        val handler = ToolApprovalHandler { _, _ ->
            asked += 1
            ToolApprovalDecision.Deny
        }
        val fileWrite = FakeTool(
            fakeSpec(name = "file_write", dangerous = true, requiresConfirmation = true, effect = ToolEffect.WRITE),
        )
        val memoryWrite = FakeTool(
            fakeSpec(name = "memory_write", dangerous = false, requiresConfirmation = true, effect = ToolEffect.WRITE),
        )
        val memoryDelete = FakeTool(
            fakeSpec(name = "memory_delete", dangerous = true, requiresConfirmation = true, effect = ToolEffect.WRITE),
        )
        val ctx = testContext(
            events = events,
            registered = listOf(fileWrite, memoryWrite, memoryDelete),
            approval = handler,
            request = testRequest(mode = AgentMode.AGENT, workspaceFullAccess = true),
        )
        val flow = ToolApprovalFlow()

        val write = ToolCall(id = "w1", name = "file_write", argumentsJson = "{}")
        assertEquals(ToolApprovalFlow.Decision.Allowed, runBlocking { flow.decide(ctx, write, fileWrite) })
        assertEquals(0, asked)

        // W201：memory_write 不在免审集合 —— 开关开启也必须弹卡。
        val memWrite = ToolCall(id = "mw1", name = "memory_write", argumentsJson = "{}")
        assertEquals(
            ToolApprovalFlow.Decision.Denied("denied by user"),
            runBlocking { flow.decide(ctx, memWrite, memoryWrite) },
        )
        assertEquals(1, asked)

        val del = ToolCall(id = "d1", name = "memory_delete", argumentsJson = "{}")
        assertEquals(
            ToolApprovalFlow.Decision.Denied("denied by user"),
            runBlocking { flow.decide(ctx, del, memoryDelete) },
        )
        assertEquals(2, asked)
        assertTrue(events.none { it is AgentEvent.ToolSkipped }, "放行不是 skip：它必须走到执行")
    }

    /** W192 · H-8：弹卡节流按参数指纹 —— 同参被拒两次后静默，换参仍须弹卡。 */
    @Test
    fun denialThrottleIsPerArgumentFingerprint() = runBlocking {
        val events = mutableListOf<AgentEvent>()
        var asked = 0
        val handler = ToolApprovalHandler { _, _ ->
            asked += 1
            ToolApprovalDecision.Deny
        }
        val tool = FakeTool(fakeSpec(name = "danger", dangerous = true))
        val ctx = testContext(events, approval = handler, registered = listOf(tool))
        val flow = ToolApprovalFlow()
        val a1 = ToolCall(id = "c1", name = "danger", argumentsJson = "{\"a\":1}")
        val a2 = ToolCall(id = "c2", name = "danger", argumentsJson = "{\"a\":2}")

        flow.decide(ctx, a1, tool)
        flow.decide(ctx, a1.copy(id = "c1b"), tool)
        assertEquals(2, asked)
        val third = flow.decide(ctx, a1.copy(id = "c1c"), tool) as ToolApprovalFlow.Decision.Denied
        assertEquals("denied by user (repeated)", third.reason)

        val other = flow.decide(ctx, a2, tool) as ToolApprovalFlow.Decision.Denied
        assertEquals(3, asked)
        assertEquals("denied by user", other.reason)
    }

    /**
     * W99 叠加序：**模式压过放行**。
     *
     * Ask 模式下 `file_write` 不在工具面上（`AgentMode.allows` 为 false）⇒ 放行不成立，
     * 仍然要审批；执行层另有一道模式闸门（`ToolCallExecutor`）把它整条跳过。
     * 变异：把 `ctx.request.mode.allows(tool.spec)` 从 `workspaceFullAllowed` 里删掉 ⇒ 本用例必红。
     */
    @Test
    fun askModeOverridesWorkspaceFullAccess() {
        val events = mutableListOf<AgentEvent>()
        var asked = 0
        val handler = ToolApprovalHandler { _, _ ->
            asked += 1
            ToolApprovalDecision.Deny
        }
        val fileWrite = FakeTool(
            fakeSpec(name = "file_write", dangerous = true, requiresConfirmation = true, effect = ToolEffect.WRITE),
        )
        val ctx = testContext(
            events = events,
            registered = listOf(fileWrite),
            approval = handler,
            request = testRequest(mode = AgentMode.ASK, workspaceFullAccess = true),
        )
        val flow = ToolApprovalFlow()
        val write = ToolCall(id = "w1", name = "file_write", argumentsJson = "{}")

        assertEquals(
            ToolApprovalFlow.Decision.Denied("denied by user"),
            runBlocking { flow.decide(ctx, write, fileWrite) },
        )
        assertEquals(1, asked)
    }
}
