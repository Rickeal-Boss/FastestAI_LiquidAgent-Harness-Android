package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.engine.RemoteLlmEngine
import com.rickeal.liquidharness.core.engine.RetryPolicy
import com.rickeal.liquidharness.core.engine.provider.OpenAiCompatibleAdapter
import com.rickeal.liquidharness.core.model.ChatMessage
import com.rickeal.liquidharness.core.model.GenerationEvent
import com.rickeal.liquidharness.core.model.GenerationRequest
import com.rickeal.liquidharness.core.model.RemoteEndpoint
import com.rickeal.liquidharness.core.model.Role
import com.rickeal.liquidharness.core.net.HttpTransport
import com.sun.net.httpserver.HttpServer
import java.io.File
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W191 装配级契约：① 单一重试权威（生产 AppContainer 引擎 `maxAttempts = 1`，内核 GenerationRound 负责那一次重试）；
 * ② `EndpointSecretStore.hasFile` 不抢解密锁（UI 组合期弱判据）。
 */
class W191AssemblyContractTest {

    @Test
    fun maxAttemptsOneEngineSendsSingleHttpOnRetryable429() {
        val hits = AtomicInteger(0)
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            hits.incrementAndGet()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.responseHeaders.add("Retry-After", "0")
            val payload = """{"error":{"type":"rate_limit_exceeded","message":"slow down"}}""".toByteArray(Charsets.UTF_8)
            exchange.sendResponseHeaders(429, payload.size.toLong())
            exchange.responseBody.use { it.write(payload) }
            exchange.close()
        }
        server.start()
        try {
            val ep = RemoteEndpoint(
                id = "ep-w191-retry",
                name = "w191-retry",
                baseUrl = "http://127.0.0.1:${server.address.port}/v1",
                modelId = "test-model",
                contextLength = 32_768,
                maxOutputTokens = 1_024,
                allowPrivateNetwork = true,
            )
            fun collectWith(policy: RetryPolicy) = runBlocking {
                val engine = RemoteLlmEngine(
                    endpoint = ep,
                    adapter = OpenAiCompatibleAdapter(),
                    transport = HttpTransport(),
                    retryPolicy = policy,
                )
                engine.generate(GenerationRequest(messages = listOf(ChatMessage(role = Role.USER, text = "hi")), endpoint = ep)).toList()
            }

            // 灵敏度正控：默认 maxAttempts=3 在同一 429 + Retry-After:0 下确实会打满 3 次 HTTP（证明夹具处于可重试分支）。
            val events3 = collectWith(RetryPolicy(jitterRatio = 0.0))
            assertEquals("正控：429 零产出在默认策略下触发 3 次引擎尝试（证明夹具有效）", 3, hits.get())
            assertTrue(events3.filterIsInstance<GenerationEvent.Failed>().isNotEmpty())

            hits.set(0)
            val events1 = collectWith(RetryPolicy(maxAttempts = 1, jitterRatio = 0.0))
            assertEquals("maxAttempts=1 时引擎层对同一 429 只发 1 次 HTTP（剩余一次重试交内核 GenerationRound）", 1, hits.get())
            assertTrue("耗尽尝试后仍发出 Failed 终态（内核据 retryable 决定那一次重试）", events1.filterIsInstance<GenerationEvent.Failed>().isNotEmpty())
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun appContainerAndSecretHasFileSourcePins() {
        val appSrc = readSource("core-data/src/main/java/com/rickeal/liquidharness/core/data/AppContainer.kt")
        val eIdx = appSrc.indexOf("fun engineFor(endpoint: RemoteEndpoint): RemoteLlmEngine")
        assertTrue("必须找到 AppContainer.engineFor", eIdx >= 0)
        val callIdx = appSrc.indexOf("return RemoteLlmEngine(", eIdx)
        val endIdx = appSrc.indexOf("\n        )", callIdx)
        assertTrue("engineFor 的 RemoteLlmEngine 装配段可达 [$callIdx,$endIdx]", callIdx > eIdx && endIdx > callIdx)
        assertTrue(
            "AppContainer.engineFor 必须显式 RetryPolicy(maxAttempts = 1)（防引擎×内核双层叠加成 6 连发）",
            appSrc.substring(callIdx, endIdx).contains("retryPolicy = RetryPolicy(maxAttempts = 1)"),
        )

        val secSrc = readSource("core-data/src/main/java/com/rickeal/liquidharness/core/data/EndpointSecretStore.kt")
        val hIdx = secSrc.indexOf("fun hasFile(endpointId: String): Boolean")
        assertTrue("必须找到 hasFile", hIdx >= 0)
        val hEnd = secSrc.indexOf("\n\n", hIdx)
        assertTrue("hasFile 段收尾可达", hEnd > hIdx)
        val hSeg = secSrc.substring(hIdx, hEnd)
        assertTrue("正控：hasFile 确实检查密文文件 exists", hSeg.contains("fileFor(endpointId).exists()"))
        assertFalse("hasFile 只读原子 exists()，不得再 synchronized(lock) 与 Keystore 解密争锁卡组合", hSeg.contains("synchronized"))
    }

    private fun readSource(rel: String): String {
        val candidates = listOf(File(rel), File("../$rel"))
        val f = candidates.firstOrNull { it.isFile } ?: throw AssertionError("源码不可达：$rel")
        return f.readText()
    }
}
