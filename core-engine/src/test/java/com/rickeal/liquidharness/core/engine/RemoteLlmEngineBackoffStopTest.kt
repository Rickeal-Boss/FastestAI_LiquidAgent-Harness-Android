package com.rickeal.liquidharness.core.engine

import com.rickeal.liquidharness.core.engine.provider.OpenAiCompatibleAdapter
import com.rickeal.liquidharness.core.model.ChatMessage
import com.rickeal.liquidharness.core.model.FinishReason
import com.rickeal.liquidharness.core.model.GenerationEvent
import com.rickeal.liquidharness.core.model.GenerationRequest
import com.rickeal.liquidharness.core.model.RemoteEndpoint
import com.rickeal.liquidharness.core.model.Role
import com.rickeal.liquidharness.core.net.HttpTransport
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

/**
 * W80：**引擎级**跨重试 stop 判据 —— 退避窗口内停止必须立刻收敛，且不得重发请求。
 *
 * ## 为什么必须是引擎级
 *
 * `AttemptCancellationTest.stopDuringAnAttemptCancelsEveryLaterRegistrationUntilRunStart`
 * 直接调取消闸，不走 `RemoteLlmEngine` 的 `while(true)` 重试循环：若有人在 retry 路径加一行
 * `resetForNewRun()`，或把退避改回 `delay(...)`，那条用例仍然全绿。本用例走生产循环，
 * 且服务端脚本可数（`hits`）。
 *
 * ## 两条必红变异
 *
 * 1. 把 `awaitStopDuringBackoff(waitMillis)` 退回 `delay(waitMillis)`
 *    ⇒ 请求确实不重发，但 `stop()` 后要等满 `Retry-After: 60` ⇒ `withTimeout(2_000)` 判红。
 * 2. 删掉 `AttemptCancellation.cancel()` 里的 `stopSignal.complete(Unit)` ⇒ 同上判红。
 *
 * 反过来，「只删 `AttemptCancellation` 的登记」不会让本用例红（首个 attempt 已拿到响应头），
 * 那一面由 `RemoteLlmEnginePreHeaderCancelTest` 负责 —— 两条判据互补，不互相替代。
 */
class RemoteLlmEngineBackoffStopTest {

    @Test
    fun stopDuringRetryBackoffDoesNotWaitForRetryAfter() = runBlocking {
        val hits = AtomicInteger(0)
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange: HttpExchange -> handle(exchange, hits.incrementAndGet()) }
        server.start()
        val port = server.address.port

        val engine = RemoteLlmEngine(
            endpoint = endpointFor(port),
            adapter = OpenAiCompatibleAdapter(),
            transport = HttpTransport(),
            // 退避确定是 60_000ms（Retry-After 优先且不加抖动），判据才有意义。
            retryPolicy = RetryPolicy(maxAttempts = 3, jitterRatio = 0.0),
        )
        val events = CopyOnWriteArrayList<GenerationEvent>()
        var job: kotlinx.coroutines.Job? = null
        try {
            engine.beginRun()
            job = launch(Dispatchers.IO) {
                engine.generate(requestFor(port)).collect { events += it }
            }

            // 等到第一次请求真的落地，再留一段稳定窗口让它读完 429 并进入退避。
            // W82（外审 A-18）：原 300ms 在慢 CI 上偶发不足（HTTP 栈读错误体 + 解析 + 状态切换）；
            // 退避窗口本身是 60s，多等 200ms 不影响判据（断言是「2s 内收敛」+「只发 1 次」）。
            withTimeout(5_000) {
                while (hits.get() == 0) delay(20)
            }
            delay(500)
            val stopAt = System.nanoTime()
            engine.stop()
            withTimeout(2_000) { job.join() }
            val stopMillis = (System.nanoTime() - stopAt) / 1_000_000

            assertEquals(1, hits.get(), "stop 之后不得再发第二次请求：events=$events")
            val finished = events.filterIsInstance<GenerationEvent.Finished>().single()
            assertEquals(FinishReason.CANCELLED, finished.reason, "events=$events")
            assertTrue(
                events.none { it is GenerationEvent.Failed },
                "stop 不是错误，不得 emit Failed：events=$events",
            )
            assertTrue(stopMillis < 2_000, "stop 必须在退避窗口内收敛，实测 ${stopMillis}ms")
        } finally {
            job?.cancelAndJoin()
            server.stop(0)
        }
    }

    /** 首次 429 且带 `Retry-After: 60`；若真的被重发，第二次回一条正常 SSE（用于暴露重发）。 */
    private fun handle(exchange: HttpExchange, hit: Int) {
        if (hit == 1) {
            val body = """{"error":{"message":"rate limited"}}""".toByteArray(Charsets.UTF_8)
            exchange.responseHeaders.add("Retry-After", "60")
            exchange.sendResponseHeaders(429, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        } else {
            val payload =
                "data: {\"choices\":[{\"delta\":{\"content\":\"ok\"}}]}\n\ndata: [DONE]\n\n"
                    .toByteArray(Charsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "text/event-stream; charset=utf-8")
            exchange.sendResponseHeaders(200, 0)
            exchange.responseBody.use { it.write(payload) }
        }
        exchange.close()
    }

    private fun endpointFor(port: Int): RemoteEndpoint = RemoteEndpoint(
        id = "ep-backoff-stop",
        name = "backoff-stop",
        baseUrl = "http://127.0.0.1:$port/v1",
        modelId = "test-model",
        contextLength = 32_768,
        maxOutputTokens = 1_024,
        allowPrivateNetwork = true,
        // requiresApiKey 是派生属性：loopback baseUrl ⇒ false。
    )

    private fun requestFor(port: Int): GenerationRequest = GenerationRequest(
        messages = listOf(ChatMessage(role = Role.USER, text = "hi")),
        endpoint = endpointFor(port),
    )
}
