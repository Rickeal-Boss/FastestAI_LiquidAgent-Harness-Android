package com.rickeal.liquidharness.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * W99 模式轴的**纯判据**：`allows()` 决定工具面，任何越界都会直接变成「只读模式里出现写工具」。
 *
 * 三条方向必须同时成立，否则单条断言可以被「全放行」或「全拒绝」骗过：
 * ① ASK 放读、拒写；② PLAN 放读 + 计划工具、拒其它写；③ AGENT 全放。
 */
class AgentModeTest {

    private fun read(name: String): ToolSpec = ToolSpec(name = name, description = "d", effect = ToolEffect.READ)

    private fun write(name: String): ToolSpec = ToolSpec(name = name, description = "d", effect = ToolEffect.WRITE)

    @Test
    fun askAllowsReadsAndRejectsWrites() {
        assertTrue(AgentMode.ASK.allows(read("file_read")))
        assertTrue(AgentMode.ASK.allows(read("file_list")))
        assertTrue(AgentMode.ASK.allows(read("memory_search")))
        assertFalse(AgentMode.ASK.allows(write("file_write")))
        assertFalse(AgentMode.ASK.allows(write("memory_write")))
        assertFalse(AgentMode.ASK.allows(write("memory_delete")))
        // clipboard 声明 WRITE（参数级再细分）⇒ 只读模式不下发，避免「读剪贴板」这条外带通道。
        assertFalse(AgentMode.ASK.allows(write("clipboard")))
        // 计划工具是 WRITE effect，但 Ask 不该拿到它们 —— 计划是 Plan 模式的事。
        assertFalse(AgentMode.ASK.allows(write("plan_set")))
    }

    @Test
    fun planAllowsReadsPlusPlanToolsOnly() {
        assertTrue(AgentMode.PLAN.allows(read("file_read")))
        assertTrue(AgentMode.PLAN.allows(write("plan_set")))
        assertTrue(AgentMode.PLAN.allows(write("plan_update")))
        assertFalse(AgentMode.PLAN.allows(write("file_write")))
        assertFalse(AgentMode.PLAN.allows(write("memory_write")))
    }

    @Test
    fun agentAllowsEverything() {
        assertTrue(AgentMode.AGENT.allows(read("file_read")))
        assertTrue(AgentMode.AGENT.allows(write("file_write")))
        assertTrue(AgentMode.AGENT.allows(write("memory_delete")))
    }

    @Test
    fun planToolsAreExactlyTheTwoPlanners() {
        assertEquals(setOf("plan_set", "plan_update"), AgentMode.PLAN_TOOLS)
    }

    @Test
    fun fromStorageIsFailClosedToAgent() {
        assertEquals(AgentMode.AGENT, AgentMode.fromStorage(null))
        assertEquals(AgentMode.AGENT, AgentMode.fromStorage(""))
        assertEquals(AgentMode.AGENT, AgentMode.fromStorage("ask"))
        assertEquals(AgentMode.AGENT, AgentMode.fromStorage("TURBO"))
        assertEquals(AgentMode.PLAN, AgentMode.fromStorage("PLAN"))
    }
}
