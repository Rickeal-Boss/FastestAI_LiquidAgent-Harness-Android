package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.agent.tool.ToolRegistry
import com.rickeal.liquidharness.core.mcp.McpServerConfig
import com.rickeal.liquidharness.core.mcp.McpTransport
import com.rickeal.liquidharness.core.mcp.TransportResponse
import java.io.File
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** W174：禁用 server 入口下线（跨所有已同步注册表）+ 生产 store 注入 + MCP 远端输出代理对安全截断。 */
class McpToolSourcesDisableAndRegistryTest {

    private fun config(enabled: Boolean) = McpServerConfig(
        id = "srv-dis",
        alias = "dis",
        url = "https://mcp.example.test/rpc",
        enabled = enabled,
    )

    @Test
    fun disabledRefreshUnregistersAcrossRegistriesWithoutNetworkLoad() {
        val transport = FakeRpcTransport()
        // 故意用单参构造（未注入 store）：入口 enabled 闸本身也必须成立，不能依赖 store。
        val sources = McpToolSources(transport)
        val r1 = ToolRegistry()
        val r2 = ToolRegistry()

        runBlocking {
            assertEquals(McpRefreshOutcome.Ok(1), sources.refresh(config(enabled = true), r1))
            assertEquals(McpRefreshOutcome.Ok(1), sources.refresh(config(enabled = true), r2))
        }
        assertEquals(2, transport.toolsListCalls)
        assertEquals(1, r1.all().size)
        assertEquals(1, r2.all().size)

        val removed = runBlocking { sources.refresh(config(enabled = false), r1) }
        assertTrue("禁用分支未注册新工具必须返回 Skipped（实测 $removed）", removed is McpRefreshOutcome.Skipped)
        assertEquals("禁用保存不得发起 tools/list 网络加载", 2, transport.toolsListCalls)
        assertTrue("当前会话表工具未下线", r1.all().isEmpty())
        assertTrue("其它会话表残留可调用工具（跨会话禁用未闭环）", r2.all().isEmpty())

        // 重新启用同步到 r1 后，全局 unregister 仍能同时清空多表。
        assertEquals(McpRefreshOutcome.Ok(1), runBlocking { sources.refresh(config(enabled = true), r1) })
        sources.unregister(config(true).id, r2)
        assertTrue(r1.all().isEmpty())
        assertTrue(r2.all().isEmpty())
    }

    @Test
    fun productionStoreWiredAndMcpOutputCutAvoidsOrphanHighSurrogate() {
        val containerRel = "src/main/java/com/rickeal/liquidharness/core/data/AppContainer.kt"
        val container = listOf(File(containerRel), File("core-data/$containerRel")).firstOrNull { it.isFile }?.readText()
        assertNotNull("AppContainer.kt 不可达", container)
        assertTrue(
            "生产 AppContainer 必须注入 mcpServers（否则保存并发/禁用竞态缺真值源）",
            container!!.contains("McpToolSources(NetMcpTransport(transport), mcpServers)"),
        )
        val sourcesRel = "src/main/java/com/rickeal/liquidharness/core/data/McpToolSources.kt"
        val sourcesText = listOf(File(sourcesRel), File("core-data/$sourcesRel")).firstOrNull { it.isFile }?.readText()
        assertTrue(sourcesText!!.contains("if (!config.enabled)"))
        assertTrue(sourcesText.contains("WeakHashMap"))
        assertFalse("不得强引用持表破坏 SessionRegistry LRU", sourcesText.contains("IdentityHashMap"))

        val transport = FakeRpcTransport()
        val sources = McpToolSources(transport)
        val registry = ToolRegistry()
        assertEquals(McpRefreshOutcome.Ok(1), runBlocking { sources.refresh(config(enabled = true), registry) })
        val tool = registry.all().single()
        val result = runBlocking { tool.invoke("{}") }
        assertTrue(result.ok)
        val suffix = "\n[truncated]"
        assertTrue(result.output.endsWith(suffix))
        val body = result.output.removeSuffix(suffix)
        assertEquals("切点落在 emoji 高代理上必须退一格到 15999", 15999, body.length)
        assertFalse("远端输出截断不得残留孤立高代理", body.last().isHighSurrogate())
        assertTrue(result.output.none { it == Char(0xD83D) })
    }

    /** 最小 JSON-RPC 传输：1 个 echo 工具，tools/call 返回 15999 个 'a' + 跨 16000 边界的 😀。 */
    private class FakeRpcTransport : McpTransport {
        var toolsListCalls: Int = 0
            private set

        override suspend fun post(
            url: String,
            headers: Map<String, String>,
            body: String,
            sessionId: String?,
            allowPrivateNetwork: Boolean,
        ): TransportResponse {
            val json = Json.parseToJsonElement(body).jsonObject
            val method = json["method"]?.jsonPrimitive?.content
            val id = json["id"]?.jsonPrimitive?.content ?: "0"
            val result = when (method) {
                "server/discover" -> """{"protocolVersion":"2026-07-28"}"""
                "tools/list" -> {
                    toolsListCalls++
                    """{"tools":[{"name":"echo","description":"echo","inputSchema":{"type":"object","properties":{}}}]}"""
                }
                "tools/call" -> {
                    val text = "a".repeat(15999) + "😀tail"
                    """{"content":[{"type":"text","text":"$text"}]}"""
                }
                else -> return TransportResponse(202, "", "", null)
            }
            return TransportResponse(
                status = 200,
                body = """{"jsonrpc":"2.0","id":$id,"result":$result}""",
                contentType = "application/json",
                sessionId = "sess-dis",
            )
        }
    }
}
