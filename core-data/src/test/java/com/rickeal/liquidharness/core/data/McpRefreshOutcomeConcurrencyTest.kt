package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.agent.tool.ToolRegistry
import com.rickeal.liquidharness.core.mcp.McpServerConfig
import com.rickeal.liquidharness.core.mcp.McpTransport
import com.rickeal.liquidharness.core.mcp.TransportResponse
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W190：`refresh` 的成败从全局 `@Volatile lastMessage` 迁入返回值 [McpRefreshOutcome]。
 *
 * 旧实现判失败靠 `count == 0 && lastMessage != null`：
 * - 并发刷新 A（失败）/ B（成功）时，B 的最后一步把 `lastMessage` 清成 null ⇒ UI 侧
 *   若在 A 之后读取会误判 A 也成功，把 `{"count":0}` 记成「已缓存」；
 * - 语义耦合（0 工具也可能是合法的空清单，reason 与 count 分离才可判）。
 *
 * 判据：失败返回值自带非空原因码且与诊断字段一致；正控成功清空诊断字段；
 * 并发场景下 B 清掉全局诊断后 A 的本次返回值仍是 `Failed(reason)`。
 */
class McpRefreshOutcomeConcurrencyTest {

    private fun config(id: String) = McpServerConfig(
        id = id,
        alias = id,
        url = "https://mcp-$id.example.test/rpc",
        enabled = true,
    )

    @Test
    fun failedOutcomeCarriesReason() = runBlocking {
        val failingSources = McpToolSources(ScriptedTransport(failToolsList = true))
        val failed = failingSources.refresh(config("srv-fail"), ToolRegistry())
        assertTrue("tools/list 返回 HTTP 500 必须是 Failed（实测 $failed）", failed is McpRefreshOutcome.Failed)
        val reason = (failed as McpRefreshOutcome.Failed).reason
        assertTrue("Failed 必须携带非空原因码（实测 \"$reason\"）", reason.isNotEmpty())
        assertEquals("诊断字段必须与本次返回值一致", reason, failingSources.lastMessage)

        // 正控：健康 transport 返回 Ok(1) 且清空诊断字段（旧语义 lastMessage = null）。
        val healthySources = McpToolSources(ScriptedTransport(failToolsList = false))
        assertEquals(McpRefreshOutcome.Ok(1), healthySources.refresh(config("srv-ok"), ToolRegistry()))
        assertNull("成功 refresh 必须清空诊断字段", healthySources.lastMessage)
    }

    @Test
    fun concurrentIdFailureNotMaskedByOtherSuccess() = runBlocking {
        withTimeout(10_000) {
            val transport = GatedOutcomeTransport()
            val sources = McpToolSources(transport)
            // 不同 id ⇒ 各自 Mutex 不互斥，两次 refresh 的 tools/list 同时在途。
            val a = async(Dispatchers.IO) { sources.refresh(config("srv-a"), ToolRegistry()) }
            val b = async(Dispatchers.IO) { sources.refresh(config("srv-b"), ToolRegistry()) }
            transport.aReached.await()
            transport.bReached.await()

            // 先放 A（HTTP 500）：此刻全局诊断记录 A 的失败。
            transport.gateA.complete(Unit)
            val failedA = a.await() as? McpRefreshOutcome.Failed
            assertNotNull("A 的 tools/list 500 必须是 Failed", failedA)
            val reasonA = requireNotNull(failedA).reason
            assertTrue("A 的 Failed 必须带非空原因码", reasonA.isNotEmpty())
            assertNotNull("A 完成时诊断字段必须记录 A 的失败", sources.lastMessage)
            assertEquals(reasonA, sources.lastMessage)

            // 再放 B（成功）：全局诊断被 B 清空。
            transport.gateB.complete(Unit)
            assertEquals(McpRefreshOutcome.Ok(1), b.await())
            assertNull("B 成功后诊断字段被清空", sources.lastMessage)

            // 关键判据：全局诊断被 B 清掉后，A 的本次返回值仍是 Failed（不依赖全局字段）。
            assertEquals("A 的本次结果必须保持 Failed(reason=$reasonA)", reasonA, failedA.reason)
        }
    }

    /** 固定脚本传输：[server/discover] 成功；[tools/list] 按开关返回 HTTP 500 或 1 个 echo 工具。 */
    private class ScriptedTransport(private val failToolsList: Boolean) : McpTransport {
        override suspend fun post(
            url: String,
            headers: Map<String, String>,
            body: String,
            sessionId: String?,
            allowPrivateNetwork: Boolean,
        ): TransportResponse {
            val json = Json.parseToJsonElement(body).jsonObject
            val method = json["method"]?.jsonPrimitive?.contentOrNull
            val id = json["id"]?.jsonPrimitive?.contentOrNull ?: "0"
            return when (method) {
                "server/discover" -> ok(id, """{"protocolVersion":"2026-07-28"}""")
                "tools/list" -> if (failToolsList) {
                    TransportResponse(500, "boom", "text/plain", null)
                } else {
                    ok(id, ECHO_TOOLS)
                }
                else -> TransportResponse(202, "", "", null)
            }
        }

        private fun ok(id: String, result: String) = TransportResponse(
            status = 200,
            body = """{"jsonrpc":"2.0","id":$id,"result":$result}""",
            contentType = "application/json",
            sessionId = "sess-script",
        )
    }

    /** 可控传输：A（url 含 srv-a）的 tools/list 挂起后返回 HTTP 500，B（srv-b）挂起后返回 1 工具。 */
    private class GatedOutcomeTransport : McpTransport {
        val aReached = CompletableDeferred<Unit>()
        val bReached = CompletableDeferred<Unit>()
        val gateA = CompletableDeferred<Unit>()
        val gateB = CompletableDeferred<Unit>()

        override suspend fun post(
            url: String,
            headers: Map<String, String>,
            body: String,
            sessionId: String?,
            allowPrivateNetwork: Boolean,
        ): TransportResponse {
            val json = Json.parseToJsonElement(body).jsonObject
            val method = json["method"]?.jsonPrimitive?.contentOrNull
            val id = json["id"]?.jsonPrimitive?.contentOrNull ?: "0"
            if (method == "server/discover") {
                return ok(id, """{"protocolVersion":"2026-07-28"}""")
            }
            if (method == "tools/list") {
                if (url.contains("srv-a")) {
                    aReached.complete(Unit)
                    gateA.await()
                    return TransportResponse(500, "boom", "text/plain", null)
                }
                if (url.contains("srv-b")) {
                    bReached.complete(Unit)
                    gateB.await()
                    return ok(id, ECHO_TOOLS)
                }
            }
            return TransportResponse(202, "", "", null)
        }

        private fun ok(id: String, result: String) = TransportResponse(
            status = 200,
            body = """{"jsonrpc":"2.0","id":$id,"result":$result}""",
            contentType = "application/json",
            sessionId = "sess-gated",
        )
    }

    private companion object {
        /** 1 个工具的最小 tools/list 结果（与 McpRefreshUnregisterRaceTest 同形）。 */
        const val ECHO_TOOLS =
            """{"tools":[{"name":"echo","description":"echo","inputSchema":{"type":"object","properties":{}}}]}"""
    }
}
