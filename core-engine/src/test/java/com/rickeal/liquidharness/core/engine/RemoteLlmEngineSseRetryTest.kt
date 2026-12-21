package com.rickeal.liquidharness.core.engine

import com.rickeal.liquidharness.core.engine.provider.OpenAiCompatibleAdapter
import com.rickeal.liquidharness.core.model.ChatMessage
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
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking

/**
 * W86：SSE `retry:` 帧的 retryMillis 被引擎退避循环消费的判据（A-9）。
 *
 * ## 钉的是什么
 *
 * `SseEventParser` 早已解析 `retry:` 字段到 [com.rickeal.liquidharness.core.net.SseEvent.retryMillis]，
 * 但 `RemoteLlmEngine` 的四处 `Retryable` 分支此前一律传 null —— 服务端下发的退避建议
 * 从未进入 `RetryPolicy.backoffMillis`。本组用真 HTTP（JDK `HttpServer`）验证：
 * 1. SSE 帧值能驱动引擎级退避（约 3s 后重发）；
 * 2. HTTP 响应头 `Retry-After` 优先于 SSE 帧值（1s 而非 3s）；
 * 3. 合并函数 `mergeRetryMillis` 的三种组合（纯函数）。
 *
 * ## 为什么正控 1 用「零产出限流帧」而不是「有内容的截断」
 *
 * 派单原文建议用「`retry: 3000` + data delta 后掐断无 finish_reason」（`:319` 截断分支）。
 * 但该构型**不可能**被引擎级退避消费：`generate()` 的
 * `emittedContent = emittedContent || outcome.state.hasEmittedAny` 叠加
 * `RetryPolicy.shouldRetry` 的 `!emittedText` ⇒ 已吐内容的截断必判「不可重试」，引擎
 * emit Failed 后直接返回（`hits == 1`）。W24-02 的既有判据
 * `RemoteLlmEngineStreamFailureTest.truncatedStreamAfterContentIsRetryableAndCarriesNoFinished`
 * 正钉住这一点：已吐内容的回滚重试归内核，引擎不重发。`:359`（首字节后 IOException）
 * 同理。
 *
 * 真正会消费 `retryAfterMillis` 的引擎级分支只有 **零产出** 的两条：
 * `:276`（零产出限流错误帧）与 `:371`（零产出网络错误），外加既有的 `:250`（HTTP 头）。
 * 故正控 1 走 `:276`：`retry: 3000` 与零产出限流错误帧同帧下发 ⇒ 引擎退避约 3s 后重发。
 *
 * ## 必红变异清单（均已实跑：红 → 还原 → 绿，还原后 sha256 逐字节一致）
 *
 * 1. 删掉 SSE 循环里的 `event.retryMillis?.let { streamRetryMillis = it }` ⇒ [正控 1] 红
 *    （退避跌回 `firstBackoffMillis = 500ms`，两次请求间隔远小于 2s）。
 * 2. 把 `mergeRetryMillis` 改成 `sseRetryMillis ?: httpRetryAfterMillis` ⇒ [正控 2] 红
 *    （间隔从约 1s 涨到约 3s）。
 * 3. 把 `:276` 分支的合并结果改回 `null` ⇒ [正控 1] 红
 *    （退避跌回 500ms）。派单原文把第 3 条写作「把 `:319` 分支改回 null」——已实跑确认
 *    那是 **VACUOUS 变异**：`:319` 的进入条件已保证 `hasEmittedAny == true`，引擎按
 *    W24-02 不重发，该字段从不进入 `backoffMillis`，改不改都绿；如实登记，不伪报。
 * 4. 把 `awaitStopDuringBackoff` 退回 `delay` ⇒ 既有 `RemoteLlmEngineBackoffStopTest`
 *    红（`TimeoutCancellationException: Timed out waiting for 2000 ms`，stop 等满 60s）。
 *    该变异打在 stop 链（本波不碰），只用于证明「退避可打断」这条 W80 防线仍在。
 *
 * 上述 4 条每条均单独跑红 → `cp` 还原 → 绿，还原后 sha256 与变更/备份逐字节一致。
 *
 * ## 已知边界（本波不改解析器，如实登记）
 *
 * 纯 `retry:` 帧（如 `retry: 3000\n\n`，无 data 行）会被
 * `SseEventParser.decodeFrame():204` 的 `if (!hasData) return null` 整帧丢弃，其 retryMillis
 * 到不了引擎。本波按裁决不动解析器（避免扰动 `SseEventParserTest.frameWithoutDataProducesNothing`
 * 等既定判据），正控 1 采用解析器实际支持的「retry 与 data 同帧」合法形态。
 *
 * 题面与变量名一律 ASCII；断言留 CI 抖动余量，只卡量级不卡精确值。
 */
class RemoteLlmEngineSseRetryTest {

    /** 正控 1：SSE `retry: 3000` 帧 ⇒ 引擎退避约 3s 后重发（第二次正常完成）。 */
    @Test
    fun sseRetryFrameDrivesBackoffOnZeroOutputRateLimit() {
        val result = runTwoAttemptCase(
            first = ScriptedResponse(body = RETRY_RATE_LIMIT_FRAME),
            second = ScriptedResponse(body = COMPLETION_BODY),
        )

        assertEquals(
            2,
            result.hits,
            "零产出限流帧 + retry:3000 必须触发一次引擎内重发：events=${result.events}",
        )
        val gap = result.gapMillis()
        assertTrue(
            gap in 2_000L..6_000L,
            "退避应在 3s 量级（CI 留抖动余量），实测 ${gap}ms；events=${result.events}",
        )
        assertTrue(
            result.events.any { it is GenerationEvent.TextDelta && it.text == "ok" },
            "第二次请求必须拿到正常完成：events=${result.events}",
        )
    }

    /** 正控 2（优先级）：HTTP `Retry-After: 1` + SSE `retry: 3000` ⇒ 取 HTTP 头，约 1s 重发。 */
    @Test
    fun httpRetryAfterHeaderWinsOverSseRetryFrame() {
        val result = runTwoAttemptCase(
            first = ScriptedResponse(
                headers = mapOf("Retry-After" to "1"),
                body = RETRY_RATE_LIMIT_FRAME,
            ),
            second = ScriptedResponse(body = COMPLETION_BODY),
        )

        assertEquals(
            2,
            result.hits,
            "HTTP 头优先也必须完成一次重发：events=${result.events}",
        )
        val gap = result.gapMillis()
        assertTrue(
            gap < 2_200L,
            "HTTP Retry-After:1 必须优先于 SSE retry:3000（否则约 3s），实测 ${gap}ms；events=${result.events}",
        )
    }

    /** 合并函数的三种组合：都非空取 HTTP / HTTP 空取 SSE / 都空取 null。 */
    @Test
    fun mergeRetryMillisPrefersHttpThenSseThenNull() {
        assertEquals(1_000L, mergeRetryMillis(1_000L, 3_000L))
        assertEquals(3_000L, mergeRetryMillis(null, 3_000L))
        assertNull(mergeRetryMillis(null, null))
    }

    // ------------------------------------------------------------------ 夹具

    private data class ScriptedResponse(
        val headers: Map<String, String> = emptyMap(),
        val body: String,
    )

    private class RunResult(
        val events: List<GenerationEvent>,
        val hits: Int,
        val hitAtMs: List<Long>,
    ) {
        fun gapMillis(): Long = hitAtMs[1] - hitAtMs[0]
    }

    /**
     * 起一个按 hit 序号脚本化应答的回环服务器，跑一次引擎，返回事件与两次请求的到达时刻。
     *
     * `maxAttempts = 2` ⇒ 只允许一次重试，退避区间单一（第一档 500ms / SSE 3000ms /
     * HTTP 1000ms 三者互不重叠）；`jitterRatio = 0.0` 关抖动，判据才有意义。
     */
    private fun runTwoAttemptCase(first: ScriptedResponse, second: ScriptedResponse): RunResult {
        val hits = AtomicInteger(0)
        val hitAtMs = CopyOnWriteArrayList<Long>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange: HttpExchange ->
            val hit = hits.incrementAndGet()
            hitAtMs.add(System.currentTimeMillis())
            val scripted = if (hit == 1) first else second
            for ((name, value) in scripted.headers) exchange.responseHeaders.add(name, value)
            exchange.responseHeaders.add("Content-Type", "text/event-stream; charset=utf-8")
            val payload = scripted.body.toByteArray(Charsets.UTF_8)
            exchange.sendResponseHeaders(200, 0)
            exchange.responseBody.use { it.write(payload) }
            exchange.close()
        }
        server.start()
        return try {
            val port = server.address.port
            val endpoint = endpointFor(port)
            val engine = RemoteLlmEngine(
                endpoint = endpoint,
                adapter = OpenAiCompatibleAdapter(),
                transport = HttpTransport(),
                retryPolicy = RetryPolicy(maxAttempts = 2, jitterRatio = 0.0),
            )
            val events = runBlocking {
                engine.generate(
                    GenerationRequest(
                        messages = listOf(ChatMessage(role = Role.USER, text = "hi")),
                        endpoint = endpoint,
                    )
                ).toList()
            }
            RunResult(events = events, hits = hits.get(), hitAtMs = hitAtMs.toList())
        } finally {
            server.stop(0)
        }
    }

    private fun endpointFor(port: Int): RemoteEndpoint = RemoteEndpoint(
        id = "ep-sse-retry",
        name = "sse-retry",
        baseUrl = "http://127.0.0.1:$port/v1",
        modelId = "test-model",
        contextLength = 32_768,
        maxOutputTokens = 1_024,
        allowPrivateNetwork = true,
    )

    private companion object {
        /** `retry:` 与零产出限流错误帧同帧 —— 解析器只透出这一种形态（纯 retry 帧被丢弃）。 */
        val RETRY_RATE_LIMIT_FRAME =
            "retry: 3000\n" +
                """data: {"error":{"type":"rate_limit_exceeded","message":"slow down"}}""" + "\n\n"

        val COMPLETION_BODY =
            """data: {"choices":[{"delta":{"content":"ok"}}]}""" + "\n\n" +
                "data: [DONE]\n\n"
    }
}
