package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.model.EngineErrorKind
import com.rickeal.liquidharness.core.model.FinishReason
import com.rickeal.liquidharness.core.model.GenerationEvent
import com.rickeal.liquidharness.core.model.ProviderKind
import com.rickeal.liquidharness.core.model.RemoteEndpoint
import com.rickeal.liquidharness.core.net.HttpTransport
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import java.io.File
import java.net.InetSocketAddress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 「测试连接」判据的单测。
 *
 * 事故背景：把「收到 `Finished`」当通过 ⇒ 一个用 HTTP 200 返回 HTML 错误页的网关
 * 会让 probe 报绿（零事件 → 引擎补 `Finished(STOP)`），用户带着坏配置进对话页。
 *
 * 两层判据都测：
 * 1. [judgeProbe] 纯函数（确定性，不依赖网络）；
 * 2. 真 HTTP（JDK 自带 `HttpServer`，绑 127.0.0.1:0）：200 + 非 SSE 体必须判失败，
 *    200 + 合法 SSE 帧必须判通过（防「收紧过头，所有端点都报红」）。
 */
class EndpointProbeTest {

    // ---------------------------------------------------------------- 纯函数判据

    /** 只有 Finished、零内容 = 空流，必须判失败。 */
    @Test
    fun finishedWithoutAnyContentIsFailure() {
        val detail = judgeProbe(GenerationEvent.Finished(FinishReason.STOP), sawContent = false)
        assertEquals(EMPTY_STREAM_DETAIL, detail)
    }

    /** 见过内容再收到 Finished：通过。 */
    @Test
    fun finishedAfterContentPasses() {
        assertNull(judgeProbe(GenerationEvent.Finished(FinishReason.STOP), sawContent = true))
    }

    /** 失败事件：保留错误类，不受内容判据影响。 */
    @Test
    fun failedTerminalKeepsItsKind() {
        val failed = GenerationEvent.Failed(EngineErrorKind.PROTOCOL, "boom", retryable = false)
        assertEquals("PROTOCOL: boom", judgeProbe(failed, sawContent = true))
    }

    // ---------------------------------------------------------------- W9-00 P1-5 事件序列

    /** 关思考序列：只有 ReasoningDelta + Finished ⇒ 零内容证据，必须失败。 */
    @Test
    fun reasoningOnlySequenceFailsProbe() {
        val events = listOf(
            GenerationEvent.ReasoningDelta("thinking"),
            GenerationEvent.Finished(FinishReason.STOP),
        )
        assertEquals(EMPTY_STREAM_DETAIL, judgeProbeSequence(events))
    }

    /** 开思考序列：有 TextDelta ⇒ 通过；且 Finished 之后同帧的 Usage 也算证据。 */
    @Test
    fun contentSequencePassesProbeIncludingTrailingUsage() {
        assertNull(judgeProbeSequence(listOf(GenerationEvent.TextDelta("p"))))
        // 关键反例：decodeEvent 同帧先 Finished 后 Usage，Usage 不得被 firstOrNull 吞掉。
        assertNull(
            judgeProbeSequence(
                listOf(
                    GenerationEvent.Finished(FinishReason.STOP),
                    GenerationEvent.Usage(10, 5, 0),
                ),
            ),
        )
    }

    // ---------------------------------------------------------------- W9-01 P1-2 收束

    /**
     * 终帧之后泛滥的 `TextDelta` 必须被丢弃：旧实现 `takeWhile` 收至终帧且终帧后仍放行
     * `TextDelta` ⇒ 全收；异常 / 重放流会拖垮探针（token / 延迟回归）。
     *
     * **红态自证**：把 `collectProbeEvents` 改回「收至终帧 + 终帧后放行 TextDelta」的
     * `takeWhile`，本条必红（最后一帧不再是 `Finished`，且 size 远超上限）。
     */
    @Test
    fun probeStopsCollectingAfterTerminalFrame() {
        val stream = flowOf(
            *Array(8) { GenerationEvent.TextDelta("a") },
            GenerationEvent.Finished(FinishReason.STOP),
            *Array(200) { GenerationEvent.TextDelta("b") },
        )
        val events = runBlocking { collectProbeEvents(stream) }

        // 终帧必须被收到，且是序列的最后一帧（其后泛滥的 delta 被丢弃）。
        assertTrue(events.any { it is GenerationEvent.Finished })
        assertTrue(events.last() is GenerationEvent.Finished, "events.last()=" + events.last())
        // 终帧之后只应留极少事件（最多一格 Usage），绝不应把后续 200 个 delta 收进来。
        assertTrue(events.size <= 32, "终帧后只应留极少事件，events=" + events.size)
    }

    /** 终帧同帧的 Usage 仍然被接纳（判据不因收紧而假红）。 */
    @Test
    fun probeStillCollectsTrailingUsageAfterTerminal() {
        val stream = flowOf(
            GenerationEvent.TextDelta("p"),
            GenerationEvent.Finished(FinishReason.STOP),
            GenerationEvent.Usage(10, 5, 0),
        )
        val events = runBlocking { collectProbeEvents(stream) }

        assertTrue(events.any { it is GenerationEvent.Usage }, "终帧后的 Usage 必须被接纳")
        assertEquals(FinishReason.STOP, (events.single { it is GenerationEvent.Finished } as GenerationEvent.Finished).reason)
    }

    // ---------------------------------------------------------------- 真 HTTP

    /** 200 + text/html：零 SSE 事件 ⇒ ok=false，detail 指向空流。 */
    @Test
    fun htmlPageReturnedWith200FailsTheProbe() {
        val body = "<html><body>gateway error</body></html>"
        withServer("text/html; charset=utf-8", body) { port ->
            val outcome = runBlocking { EndpointProbe(HttpTransport()).test(endpointFor(port), null) }
            assertFalse(outcome.ok, "HTML 200 必须判失败，detail=" + outcome.detail)
            assertTrue(outcome.detail.contains("PROTOCOL"), "detail=" + outcome.detail)
        }
    }

    /** 200 + text/event-stream 且带一条正文增量：必须判通过（防止收紧成假红）。 */
    @Test
    fun validSseStreamPasses() {
        val body = "data: {\"choices\":[{\"delta\":{\"content\":\"p\"}}]}\n\n" +
            "data: [DONE]\n\n"
        withServer("text/event-stream; charset=utf-8", body) { port ->
            val outcome = runBlocking { EndpointProbe(HttpTransport()).test(endpointFor(port), null) }
            assertTrue(outcome.ok, "合法 SSE 必须判通过，detail=" + outcome.detail)
        }
    }

    /**
     * W9-00 P1-5 运行时反例：finish_reason 与 usage **同一帧**、无正文。
     * 旧实现 `firstOrNull` 在 Finished 处就取消上游 ⇒ Usage 不可达 ⇒ 假红。
     */
    @Test
    fun usageInSameFrameAsFinishReasonPassesTheProbe() {
        val body = "data: {\"choices\":[{\"finish_reason\":\"stop\"}]," +
            "\"usage\":{\"prompt_tokens\":10,\"completion_tokens\":5}}\n\n" +
            "data: [DONE]\n\n"
        withServer("text/event-stream; charset=utf-8", body) { port ->
            val outcome = runBlocking { EndpointProbe(HttpTransport()).test(endpointFor(port), null) }
            assertTrue(outcome.ok, "同帧 Usage 必须可达，detail=" + outcome.detail)
        }
    }

    /**
     * W196（F-C6）：探针必须有**总时限**。慢滴流（每 30–59s 一帧、永不收敛）下 readTimeout 永不触发，
     * 此前只能等 256 帧攒满（可达数小时），UI 一直「测试中」。这里用挂起流的极限形态 + 可注入短时限。
     * 必红变异：去掉 `withTimeoutOrNull(deadlineMillis)` 包裹 ⇒ 本用例挂到 readTimeout、远超 5s 判红。
     */
    @Test
    fun hangingStreamIsCutByTheProbeDeadline() {
        withHangingServer { port ->
            val outcome = runBlocking { EndpointProbe(HttpTransport(), deadlineMillis = 400).test(endpointFor(port), null) }

            assertFalse(outcome.ok)
            assertTrue(outcome.detail.startsWith("timeout:"), "detail=" + outcome.detail)
            assertTrue(outcome.latencyMillis < 5_000, "必须在时限附近返回，latency=" + outcome.latencyMillis)
        }
    }

    /**
     * W197（W196 外审 P3-1 收口）：生产默认总时限必须钉在 120s（源码钉）。
     * F-C6 的既有用例只测注入值（400ms），把构造器默认参数改成 `Long.MAX_VALUE` 全测仍绿
     * —— 生产修复可被静默回退。钉两处：默认参数必须引用常量、常量本体必须是 120_000。
     * 必红变异：默认参数改字面量（如 Long.MAX_VALUE）/ 常量改值 ⇒ 对应断言红。
     */
    @Test
    fun probeDeadlineDefaultsTo120Seconds() {
        val source = listOf(
            File("src/main/java/com/rickeal/liquidharness/core/data/EndpointProbe.kt"),
            File("../core-data/src/main/java/com/rickeal/liquidharness/core/data/EndpointProbe.kt"),
        ).firstOrNull { it.isFile }?.readText()
            ?: throw AssertionError("EndpointProbe.kt 不可达（源码钉不得静默跳过）")

        val ctor = source.lines().firstOrNull { it.contains("deadlineMillis: Long =") }
        assertNotNull(ctor, "构造器默认参数行不可达（被改名/挪走）")
        assertTrue(
            ctor.contains("deadlineMillis: Long = PROBE_DEADLINE_MS"),
            "默认参数必须引用 PROBE_DEADLINE_MS，实际：$ctor",
        )
        val const = source.lines().firstOrNull { it.contains("const val PROBE_DEADLINE_MS") }
        assertNotNull(const, "PROBE_DEADLINE_MS 常量行不可达（被改名/挪走）")
        assertTrue(const.contains("120_000L"), "生产默认时限必须保持 120s，实际：$const")
    }

    /** 起一个「只回 SSE 响应头、正文永不结束」的本地服务（慢滴流的极限形态），用完即停。 */
    private fun withHangingServer(block: (Int) -> Unit) {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val release = java.util.concurrent.CountDownLatch(1)
        server.createContext("/") { exchange ->
            exchange.responseHeaders.add("Content-Type", "text/event-stream; charset=utf-8")
            // 长度 0 = chunked：响应头已到（readTimeout 计时被重置），正文一直不收尾，直到客户端 cancel。
            exchange.sendResponseHeaders(200, 0)
            exchange.responseBody.flush()
            runCatching { release.await(10, java.util.concurrent.TimeUnit.SECONDS) }
            runCatching { exchange.close() }
        }
        server.start()
        try {
            block(server.address.port)
        } finally {
            release.countDown()
            server.stop(0)
        }
    }

    private fun endpointFor(port: Int): RemoteEndpoint = RemoteEndpoint(
        id = "probe-test",
        name = "probe",
        kind = ProviderKind.OPENAI_COMPATIBLE,
        baseUrl = "http://127.0.0.1:$port/v1",
        modelId = "test-model",
        supportsTools = false,
    )

    /** 起一个只回一条固定响应的本地服务（绑 127.0.0.1 的随机端口），用完即停。 */
    private fun <T> withServer(contentType: String, body: String, block: (Int) -> T): T {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            val bytes = body.toByteArray(Charsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", contentType)
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        return try {
            block(server.address.port)
        } finally {
            server.stop(0)
        }
    }
}
