package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.agent.tool.ToolRegistry
import com.rickeal.liquidharness.core.mcp.McpServerConfig
import com.rickeal.liquidharness.core.mcp.McpTransport
import com.rickeal.liquidharness.core.mcp.TransportResponse
import java.nio.file.Files
import java.util.Collections
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W191：MCP 落盘占位符（`***`）治理与 `Skipped` 语义的行为判据。
 *
 * 背景：盘上 `headers` 的敏感头恒为 `***`（[McpServerStore.redactHeaders]），
 * `refreshMcp` / `syncMcpTools` 从 store 重读 config 直接 refresh 会把 `Authorization: ***` 发上 wire
 * 并因 401 清空可用工具。修复 = `McpToolSources` 会话内内存令牌回填 + 无缓存剥占位符 + `Skipped` 与 `Ok` 分家。
 */
class McpPlaceholderAndTokenCacheTest {

    @Test
    fun redactedConstantValueAndSensitiveOnlyStrip() {
        assertEquals("旧盘占位符契约值固定为 ***（变 **** 会漏剥旧配置）", "***", McpServerStore.REDACTED)
        val input = linkedMapOf(
            "Authorization" to "***",
            "authorization" to "***",
            "Cookie" to "***",
            "X-Auth-Token" to "***",
            "X-Api-Key" to "***",
            "monkey" to "***",
            "X-Custom-Tag" to "***",
            "Accept" to "application/json",
        )
        val out = McpServerStore.stripRedactedPlaceholders(input)
        for (key in listOf("Authorization", "authorization", "Cookie", "X-Auth-Token", "X-Api-Key", "monkey")) {
            assertTrue("敏感头 $key 的占位符必须剥除（实测结果 $out）", key !in out)
        }
        assertEquals("非敏感自定义头的 *** 值不得被误删", "***", out["X-Custom-Tag"])
        assertEquals("非占位普通头原样保留", "application/json", out["Accept"])
    }

    @Test
    fun stripRuleMatchesStoreRedactionExactly() {
        runBlocking {
            val store = McpServerStore(JsonFileStore(Files.createTempDirectory("w191-strip").toFile()))
            val names = listOf(
                "Authorization", "cookie", "Set-Cookie", "X-Auth-Token", "X-Api-Key", "monkey",
                "Api-Key-Id", "MY-TOKEN", "Client-Secret", "Accept", "Content-Type", "X-Trace-Id",
            )
            val raw = names.associateWith { "plain-value-42" }
            store.upsert(config(id = "cross-check", headers = raw))
            val redactedOnDisk = store.get("cross-check")!!.headers
            assertEquals("全部写入键都在盘上", names.toSet(), redactedOnDisk.keys)
            val redactedKeys = redactedOnDisk.filterValues { it == McpServerStore.REDACTED }.keys
            val strippedKeys = McpServerStore.stripRedactedPlaceholders(names.associateWith { McpServerStore.REDACTED })
                .let { out -> names.toSet() - out.keys }
            assertEquals("剥离助手敏感名规则必须与 redactHeaders 落盘脱敏键集完全一致（防双规则漂移）", redactedKeys, strippedKeys)
            assertTrue("交叉正控：确实覆盖到具名敏感头", "Authorization" in redactedKeys)
        }
    }

    @Test
    fun storedPlaceholderUsesSessionTokenAndNeverSendsPlaceholder() {
        runBlocking {
            val store = McpServerStore(JsonFileStore(Files.createTempDirectory("w191-mcp-live").toFile()))
            val realCfg = config("srv-tok", mapOf("Authorization" to "Bearer tok-live-9", "X-Tag" to "keep"))
            store.upsert(realCfg)
            val fromDisk = store.get("srv-tok")!!
            assertEquals("前置条件：盘上敏感头确为 *** 占位符", "***", fromDisk.headers["Authorization"])
            assertEquals("非敏感头原样落盘", "keep", fromDisk.headers["X-Tag"])

            val transport = RecordingAuthTransport(toolCount = 1, requireAuth = true)
            val sources = McpToolSources(transport, store)
            val registry = ToolRegistry()
            assertEquals("带真 token 首次保存刷新成功（正控）", McpRefreshOutcome.Ok(1), sources.refresh(realCfg, registry))
            transport.seenHeaders.clear()
            transport.methods.clear()

            // 模拟 refreshMcp / syncMcpTools 从磁盘 store.get 读出占位符 config 再刷新。
            val diskOutcome = sources.refresh(fromDisk, registry)
            assertEquals("同会话内从盘刷新须用内存真令牌成功，不被 *** 401 清空工具（实测 $diskOutcome）", McpRefreshOutcome.Ok(1), diskOutcome)
            assertEquals(1, registry.all().size)
            assertTrue("出站请求非空（判据非空自证）", transport.seenHeaders.isNotEmpty())
            for (h in transport.seenHeaders) {
                assertEquals("所有出站头 Authorization 必须回填会话真令牌，绝不发 ***", "Bearer tok-live-9", h["Authorization"])
            }

            val toolCall = registry.all().single().invoke("{}")
            assertTrue("用真令牌注册的适配器 tools/call 必须成功（实测 ${toolCall.ok}）", toolCall.ok)
            assertTrue("适配器 tools/call 也走会话真令牌", transport.seenHeaders.last()["Authorization"] == "Bearer tok-live-9")

            // 冷进程（新 McpToolSources 实例、无内存缓存）：宁可鉴权失败也不把 *** 发上 wire。
            val coldTransport = RecordingAuthTransport(toolCount = 1, requireAuth = true)
            val coldSources = McpToolSources(coldTransport, store)
            val coldResult = coldSources.refresh(fromDisk, ToolRegistry())
            assertTrue("无真令牌时 server 401 必须返回 Failed（正控 server 拒绝未认证）", coldResult is McpRefreshOutcome.Failed)
            assertTrue(coldTransport.seenHeaders.isNotEmpty())
            for (h in coldTransport.seenHeaders) {
                for ((_, v) in h) {
                    assertTrue("任何出站头值都不得含 *** 占位符（实测 $h）", !v.contains("***"))
                }
            }
        }
    }

    @Test
    fun emptyToolsListCommitsOkZeroWhileDisabledSkips() {
        runBlocking {
            val emptySources = McpToolSources(RecordingAuthTransport(toolCount = 0, requireAuth = false))
            assertEquals(
                "server 真返回 0 个工具是合法提交 Ok(0)，不是 Skipped",
                McpRefreshOutcome.Ok(0),
                emptySources.refresh(config("srv-empty", emptyMap()), ToolRegistry()),
            )
            val disabled = emptySources.refresh(config("srv-empty", emptyMap()).copy(enabled = false), ToolRegistry())
            assertTrue("禁用分支未提交必须返回 Skipped（实测 $disabled）", disabled is McpRefreshOutcome.Skipped)
        }
    }

    @Test
    fun urlChangeNeverLeaksCachedTokenToNewOrigin() {
        runBlocking {
            val store = McpServerStore(JsonFileStore(Files.createTempDirectory("w191-mcp-url").toFile()))
            val urlA = "https://host-a.example.test/rpc"
            val urlB = "https://host-b.example.test/rpc"
            val cfgA = McpServerConfig(id = "srv-url", alias = "srv-url", url = urlA, headers = mapOf("Authorization" to "Bearer tok-live-9"))
            store.upsert(cfgA)
            val tr = RecordingAuthTransport(toolCount = 1, requireAuth = false)
            val sources = McpToolSources(tr, store)
            assertEquals(McpRefreshOutcome.Ok(1), sources.refresh(cfgA, ToolRegistry()))

            // 同源正控：从盘读出的 *** 仍能用 urlA 绑定的缓存真令牌成功刷新。
            val fromDiskA = store.get("srv-url")!!
            assertEquals(McpRefreshOutcome.Ok(1), sources.refresh(fromDiskA, ToolRegistry()))
            assertEquals("同源刷新必须仍用真令牌", "Bearer tok-live-9", tr.seenHeaders.last()["Authorization"])

            // 跨源场景：改 URL 到 hostB，令牌留空（headers 无 Authorization 或盘上占位 ***）⇒ 绝不把 hostA token 带去 hostB。
            tr.seenHeaders.clear()
            tr.urlAuths.clear()
            sources.refresh(cfgA.copy(url = urlB, headers = emptyMap()), ToolRegistry())
            sources.refresh(cfgA.copy(url = urlB, headers = mapOf("Authorization" to McpServerStore.REDACTED)), ToolRegistry())
            val toB = tr.urlAuths.filter { it.first == urlB }
            assertTrue("跨源请求确实发出（正控非空）", toB.size >= 2)
            for ((u, auth) in toB) {
                assertTrue("改 URL 后不得把旧源真 token 发往新源 $u（实测 auth 非空即泄露）", auth.isEmpty())
            }
        }
    }

    @Test
    fun failedProbeDoesNotPoisonCacheAndNonSensitiveRemovalSticks() {
        runBlocking {
            val store = McpServerStore(JsonFileStore(Files.createTempDirectory("w191-mcp-probe").toFile()))
            val realCfg = config("srv-probe", mapOf("Authorization" to "Bearer tok-live-9", "X-Extra" to "v1"))
            store.upsert(realCfg)
            val tr = RecordingAuthTransport(toolCount = 1, requireAuth = true)
            val sources = McpToolSources(tr, store)
            assertEquals(McpRefreshOutcome.Ok(1), sources.refresh(realCfg, ToolRegistry()))

            // 用户输错 token 点测试连接（401），且留空 token 测试连接（也不应从缓存偷偷取 token 伪造测试成功）。
            val badProbe = sources.probe(realCfg.copy(headers = mapOf("Authorization" to "Bearer WRONG-TOKEN")))
            assertTrue("正控：错 token 探测必须被假服务 401 拒绝（实测 ${badProbe.ok}）", !badProbe.ok)
            val blankProbe = sources.probe(realCfg.copy(headers = emptyMap()))
            assertTrue("留空 token 探测应按用户输入裸测（401），不得用缓存令牌冒充通过", !blankProbe.ok)

            // 失败探测后正常从盘刷新：仍须用已提交真令牌 Ok(1)，不被错误探测毒化。
            val afterProbe = sources.refresh(store.get("srv-probe")!!, ToolRegistry())
            assertEquals("失败探测不得毒化后续正常刷新所用的已提交令牌（实测 $afterProbe）", McpRefreshOutcome.Ok(1), afterProbe)
            assertEquals("正常刷新出站仍是已提交真令牌", "Bearer tok-live-9", tr.seenHeaders.last()["Authorization"])

            // 非敏感头被从 config 移除后不得从缓存复活（敏感头外一律不入缓存）。
            sources.refresh(realCfg.copy(headers = mapOf("Authorization" to McpServerStore.REDACTED)), ToolRegistry())
            assertTrue("被移除的非敏感自定义头不得从缓存复活（实测键集 ${tr.seenHeaders.last().keys}）", "X-Extra" !in tr.seenHeaders.last())
        }
    }

    private fun config(id: String, headers: Map<String, String>) = McpServerConfig(
        id = id,
        alias = id,
        url = "https://$id.example.test/rpc",
        headers = headers,
        enabled = true,
    )

    private class RecordingAuthTransport(
        private val toolCount: Int,
        private val requireAuth: Boolean,
    ) : McpTransport {
        val seenHeaders = Collections.synchronizedList(mutableListOf<Map<String, String>>())
        val methods = Collections.synchronizedList(mutableListOf<String>())
        val urlAuths = Collections.synchronizedList(mutableListOf<Pair<String, String>>())

        override suspend fun post(
            url: String,
            headers: Map<String, String>,
            body: String,
            sessionId: String?,
            allowPrivateNetwork: Boolean,
        ): TransportResponse {
            val json = Json.parseToJsonElement(body).jsonObject
            val method = json["method"]?.jsonPrimitive?.contentOrNull ?: "unknown"
            val id = json["id"]?.jsonPrimitive?.contentOrNull ?: "0"
            seenHeaders.add(headers.toMap())
            methods.add(method)
            urlAuths.add(url to (headers["Authorization"] ?: ""))
            if (requireAuth && headers["Authorization"] != "Bearer tok-live-9") {
                return TransportResponse(401, """{"error":"unauthorized"}""", "application/json", null)
            }
            return when (method) {
                "server/discover" -> ok(id, """{"protocolVersion":"2026-07-28"}""")
                "tools/list" -> ok(id, if (toolCount == 0) """{"tools":[]}""" else ECHO_TOOLS)
                "tools/call" -> ok(id, """{"content":[{"type":"text","text":"ok"}],"isError":false}""")
                else -> TransportResponse(202, "", "", null)
            }
        }

        private fun ok(id: String, result: String) = TransportResponse(
            status = 200,
            body = """{"jsonrpc":"2.0","id":$id,"result":$result}""",
            contentType = "application/json",
            sessionId = "sess-w191",
        )
    }

    private companion object {
        const val ECHO_TOOLS =
            """{"tools":[{"name":"echo","description":"echo","inputSchema":{"type":"object","properties":{}}}]}"""
    }
}
