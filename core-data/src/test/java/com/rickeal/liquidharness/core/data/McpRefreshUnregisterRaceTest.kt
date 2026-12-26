package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.agent.tool.ToolRegistry
import com.rickeal.liquidharness.core.mcp.McpServerConfig
import com.rickeal.liquidharness.core.mcp.McpTransport
import com.rickeal.liquidharness.core.mcp.TransportResponse
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

/**
 * W173：`refresh` 与 `unregister` 竞态 → 僵尸 MCP 工具的 JVM 行为判据。
 *
 * 旧实现里 `refresh` 先清 `registered` 再 `client.load()`；load 在途期间用户删除 / 禁用
 * server 调 `unregister` 时 `registered` 已空，于是无效果；refresh 恢复后把已删 server
 * 的工具重新注册且写回 `registered`，永久驻留直到重启。
 *
 * 本用例用可控 [GatedTransport] 在 `tools/list` 处挂起，断言 unregister / store 删除或
 * 禁用后 refresh 完成不留下任何工具与记账记录；并含正控（正常 refresh → unregister）。
 */
class McpRefreshUnregisterRaceTest {

    private fun config(enabled: Boolean = true) = McpServerConfig(
        id = "srv-race",
        alias = "race",
        url = "https://mcp.example.test/rpc",
        enabled = enabled,
    )

    private fun newStore(): McpServerStore = McpServerStore(JsonFileStore(Files.createTempDirectory("w173-mcp").toFile()))

    @Test
    fun unregisterDuringLoadLeavesNoZombieTools() = runBlocking {
        val store = newStore()
        val config = config()
        store.upsert(config)
        val registry = ToolRegistry()

        // 正控：正常刷新注册工具，unregister 精确下线。
        val controlTransport = GatedTransport()
        val control = McpToolSources(controlTransport, store)
        assertEquals(McpRefreshOutcome.Ok(1), control.refresh(config, registry))
        assertEquals(1, registry.all().size)
        control.unregister(config.id, registry)
        assertTrue(registry.all().isEmpty())

        // 竞态 1：load 在途期间删除 server + unregister ⇒ 提交时不得复活工具。
        val gate = GatedTransport(gateToolsList = true)
        val sources = McpToolSources(gate, store)
        val job = async(Dispatchers.Default) { sources.refresh(config, registry) }
        gate.toolsListReached.await()
        sources.unregister(config.id, registry)
        store.remove(config.id)
        gate.release.complete(Unit)
        assertTrue("load 期间 unregister 未提交必须返回 Skipped（实测见上）", job.await() is McpRefreshOutcome.Skipped)
        assertTrue("zombie tool survived in-flight unregister", registry.all().isEmpty())
        assertNull(sources.lastMessage)

        // 竞态 2：仅 store 删除（无 unregister 调用）⇒ 提交前重读配置真值也必须拦住。
        store.upsert(config)
        val gate2 = GatedTransport(gateToolsList = true)
        val sources2 = McpToolSources(gate2, store)
        val job2 = async(Dispatchers.Default) { sources2.refresh(config, registry) }
        gate2.toolsListReached.await()
        store.remove(config.id)
        gate2.release.complete(Unit)
        assertTrue("仅 store 删除未提交必须返回 Skipped", job2.await() is McpRefreshOutcome.Skipped)
        assertTrue("deleted server resurrected by in-flight refresh", registry.all().isEmpty())

        // 竞态 3：仅禁用 server ⇒ 同样不得注册。
        store.upsert(config)
        val gate3 = GatedTransport(gateToolsList = true)
        val sources3 = McpToolSources(gate3, store)
        val job3 = async(Dispatchers.Default) { sources3.refresh(config, registry) }
        gate3.toolsListReached.await()
        store.upsert(config.copy(enabled = false))
        gate3.release.complete(Unit)
        assertTrue("仅禁用未提交必须返回 Skipped", job3.await() is McpRefreshOutcome.Skipped)
        assertTrue("disabled server resurrected by in-flight refresh", registry.all().isEmpty())
    }

    /** 可控传输：[server/discover] 立即成功，[tools/list] 可停在门闩上模拟网络挂起。 */
    private class GatedTransport(
        private val gateToolsList: Boolean = false,
    ) : McpTransport {
        val toolsListReached = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()

        override suspend fun post(
            url: String,
            headers: Map<String, String>,
            body: String,
            sessionId: String?,
            allowPrivateNetwork: Boolean,
        ): TransportResponse {
            val method = runCatching {
                Json.parseToJsonElement(body).jsonObject["method"]?.jsonPrimitive?.contentOrNull
            }.getOrNull()
            val id = runCatching {
                Json.parseToJsonElement(body).jsonObject["id"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
            }.getOrNull() ?: 0L
            val result = when (method) {
                "server/discover" -> """{"protocolVersion":"2026-07-28"}"""
                "tools/list" -> {
                    if (gateToolsList) {
                        toolsListReached.complete(Unit)
                        release.await()
                    }
                    """{"tools":[{"name":"echo","description":"echo","inputSchema":{"type":"object","properties":{}}}]}"""
                }
                else -> return TransportResponse(202, "", "", null)
            }
            return TransportResponse(
                status = 200,
                body = """{"jsonrpc":"2.0","id":$id,"result":$result}""",
                contentType = "application/json",
                sessionId = "sess-1",
            )
        }
    }
}
