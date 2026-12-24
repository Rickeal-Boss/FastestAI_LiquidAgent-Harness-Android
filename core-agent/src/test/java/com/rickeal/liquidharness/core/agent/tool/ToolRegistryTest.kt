package com.rickeal.liquidharness.core.agent.tool

import com.rickeal.liquidharness.core.model.ToolResult
import com.rickeal.liquidharness.core.model.ToolSourceKind
import com.rickeal.liquidharness.core.model.ToolSpec
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 工具注册中心单测。纯 JVM，不触 Android API。
 *
 * 重点覆盖 [ToolRegistry.registerContributed] 的**同名拒绝**：这条是 MCP 接入后
 * 防「名字抢注」的唯一机械防线（旧仓是 warn + 覆盖，等于没有防线）。
 */
class ToolRegistryTest {

    private fun tool(name: String, source: ToolSourceKind = ToolSourceKind.BUILTIN): Tool =
        FakeTool(ToolSpec(name = name, description = "test tool", source = source))

    @Test
    fun registerExposesSpecAndResolvesByName() {
        val registry = ToolRegistry()
        val result = registry.register(tool("file_read"))

        assertTrue(result is ToolRegistry.RegisterResult.Ok)
        assertEquals("file_read", registry.specs().single().name)
        assertEquals("file_read", registry.get("file_read")?.spec?.name)
    }

    @Test
    fun registerContributedRejectsDuplicateName() {
        val registry = ToolRegistry()
        val builtin = tool("file_read")
        registry.register(builtin)

        val result = registry.registerContributed(tool("file_read", ToolSourceKind.MCP))

        assertTrue(result is ToolRegistry.RegisterResult.RejectedDuplicate)
        assertEquals("file_read", result.name)
        // 关键：内置实现**没被顶掉**（旧仓会覆盖，那正是抢注面）。
        assertTrue(registry.get("file_read") === builtin)
        assertEquals(1, registry.size())
        val rel = "src/main/java/com/rickeal/liquidharness/core/agent/tool/ToolRegistry.kt"
        val src = listOf(File(rel), File("core-agent/$rel")).firstOrNull { it.isFile }?.readText()
        assertTrue(src!!.contains("tools.putIfAbsent(name, wrapper)"), "同名检查与写入必须原子 putIfAbsent")
        assertFalse(src.contains("val existing = tools[name]"), "不得回退非原子 check-then-put")
    }

    @Test
    fun registerContributedForcesConfirmationGate() {
        val registry = ToolRegistry()
        registry.registerContributed(tool("mcp_echo", ToolSourceKind.MCP))

        val spec = registry.get("mcp_echo")?.spec
        assertEquals(true, spec?.requiresConfirmation)
        assertEquals(ToolSourceKind.MCP, spec?.source)
    }

    @Test
    fun unregisterAlsoClearsDisabledFlag() {
        val registry = ToolRegistry()
        registry.register(tool("calculator"))
        registry.setEnabled("calculator", false)
        assertNull(registry.get("calculator"))

        registry.unregister("calculator")
        registry.register(tool("calculator"))

        // 同名工具重新注册后不得「继承」上一次的禁用状态。
        assertTrue(registry.isEnabled("calculator"))
        assertEquals(1, registry.specs().size)
    }

    @Test
    fun setEnabledHidesToolFromSpecs() {
        val registry = ToolRegistry()
        registry.register(tool("calculator"))
        registry.setEnabled("calculator", false)

        assertFalse(registry.isEnabled("calculator"))
        assertTrue(registry.specs().isEmpty())
        // 禁用只是不可见，不等于注销 —— 诊断页要能列出它。
        assertEquals(1, registry.all().size)
    }

    @Test
    fun unknownNameIsNotEnabled() {
        val registry = ToolRegistry()
        // fail-closed：没注册过的名字按「未启用」处理，不可能被调用。
        assertFalse(registry.isEnabled("not_registered"))
        assertNull(registry.get("not_registered"))
    }

    /**
     * W114·D4 判据：四个变更入口（register / registerContributed / unregister / setEnabled）
     * 每次调用都使 [ToolRegistry.revision] 前进，初始 0。
     * 注入「某入口忘记递增」⇒ 本用例 RED。
     */
    @Test
    fun mutatingCallsAdvanceRevision() {
        val registry = ToolRegistry()
        assertEquals(0, registry.revision, "初始 revision 必须是 0")

        registry.register(tool("a"))
        val afterRegister = registry.revision
        assertTrue(afterRegister > 0, "register 必须递增 revision")

        registry.setEnabled("a", false)
        val afterDisable = registry.revision
        assertTrue(afterDisable > afterRegister, "setEnabled 必须递增 revision")

        registry.unregister("a")
        val afterUnregister = registry.revision
        assertTrue(afterUnregister > afterDisable, "unregister 必须递增 revision")

        registry.registerContributed(tool("mcp_echo", ToolSourceKind.MCP))
        assertTrue(registry.revision > afterUnregister, "registerContributed 必须递增 revision")
    }

    private class FakeTool(override val spec: ToolSpec) : Tool {
        override suspend fun invoke(argumentsJson: String): ToolResult =
            ToolResult(callId = "call", name = spec.name, ok = true, output = "ok")
    }
}
