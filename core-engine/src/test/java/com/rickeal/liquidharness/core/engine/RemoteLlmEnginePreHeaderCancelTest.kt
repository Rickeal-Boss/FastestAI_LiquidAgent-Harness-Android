package com.rickeal.liquidharness.core.engine

import com.rickeal.liquidharness.core.engine.provider.OpenAiCompatibleAdapter
import com.rickeal.liquidharness.core.model.ChatMessage
import com.rickeal.liquidharness.core.model.FinishReason
import com.rickeal.liquidharness.core.model.GenerationEvent
import com.rickeal.liquidharness.core.model.GenerationRequest
import com.rickeal.liquidharness.core.model.RemoteEndpoint
import com.rickeal.liquidharness.core.model.Role
import com.rickeal.liquidharness.core.net.HttpTransport
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

/**
 * 响应头到达前的取消：**显式 stop** 与 **collect 取消**两条路径都必须立刻断开
 * 阻塞中的 `Call.execute()`，不能等 OkHttp 的 60s readTimeout。
 *
 * ## 为什么用裸 ServerSocket
 *
 * 服务端 accept 后读完请求头就挂住，不回响应头 —— 这正是 `activeStream == null`
 * 的窗口。JDK `HttpServer` 会在 `sendResponseHeaders` 前也可能先发 100/头部，
 * 裸 socket 的时序更确定；且不需要 MockWebServer。
 *
 * ## 三条用例各自钉什么
 *
 * 1. `stopBeforeResponseHeadersFinishesAsCancelled`：删 `stop()` 里的
 *    `attemptCancel.cancel()` ⇒ 请求挂到 readTimeout，`withTimeout(2000)` 判红。
 * 2. `collectCancellationBeforeResponseHeadersIsNotFailure`：删 runAttempt 的
 *    `invokeOnCompletion` ⇒ `cancelAndJoin` 挂到 readTimeout 判红；保留登记但删
 *    `Job.isActive` 判断 ⇒ 取消被 IOException 分支当网络失败，事件里出现 `Failed` 判红。
 * 3. `stopBeforeCollectionIsNotErasedByRunStart`：把取消态复位写回 `generate()` 的
 *    flow 体 ⇒ stop 被 collect 抹掉，请求照常发出后挂到 readTimeout 判红（W78 P1-3）。
 */
class RemoteLlmEnginePreHeaderCancelTest {

    @Test
    fun stopBeforeResponseHeadersFinishesAsCancelled() = runBlocking {
        withHangingServer { port, accepted ->
            val engine = engineFor(port)
            val events = CopyOnWriteArrayList<GenerationEvent>()
            val job = launch(Dispatchers.IO) {
                engine.generate(requestFor(port)).collect { events += it }
            }

            assertTrue(accepted.await(2, TimeUnit.SECONDS), "server did not accept the connection")
            engine.stop()
            withTimeout(2_000) { job.join() }

            val finished = events.filterIsInstance<GenerationEvent.Finished>().single()
            assertEquals(FinishReason.CANCELLED, finished.reason, "events=$events")
            assertTrue(events.none { it is GenerationEvent.Failed }, "stop 不是错误：events=$events")
        }
    }

    /**
     * 第三窗口（W78 外审 P1-3）：stop 发生在「run 已登记、flow 尚未开始 collect」之间。
     *
     * 时序刻意排成 `beginRun()` → `stop()` → 再 collect：复位只能发生在 run 起点，
     * 若复位被写回 `generate()` 的 flow 体，collect 会先把它抹掉，请求照常发到
     * 挂起的服务端 ⇒ 本用例挂在 60s readTimeout 上，`withTimeout(2_000)` 判红。
     *
     * 不需要等 `accepted`：取消闸在登记时就已 stopped，`Call` 在 execute 之前被 cancel，
     * 服务端可能永远看不到这次连接 —— 这正是「请求没发出去」的正确形态。
     */
    @Test
    fun stopBeforeCollectionIsNotErasedByRunStart() = runBlocking {
        withHangingServer { port, _ ->
            val engine = engineFor(port)
            val stream = engine.generate(requestFor(port))
            val events = CopyOnWriteArrayList<GenerationEvent>()

            engine.beginRun()
            engine.stop()

            val job = launch(Dispatchers.IO) { stream.collect { events += it } }
            withTimeout(2_000) { job.join() }

            val finished = events.filterIsInstance<GenerationEvent.Finished>().single()
            assertEquals(FinishReason.CANCELLED, finished.reason, "events=$events")
            assertTrue(events.none { it is GenerationEvent.Failed }, "stop 不是错误：events=$events")
        }
    }

    @Test
    fun collectCancellationBeforeResponseHeadersIsNotFailure() = runBlocking {
        withHangingServer { port, accepted ->
            val engine = engineFor(port)
            val events = CopyOnWriteArrayList<GenerationEvent>()
            val job = launch(Dispatchers.IO) {
                engine.generate(requestFor(port)).collect { events += it }
            }

            assertTrue(accepted.await(2, TimeUnit.SECONDS), "server did not accept the connection")
            withTimeout(2_000) {
                job.cancel()
                job.join()
            }

            assertTrue(
                events.none { it is GenerationEvent.Failed },
                "collect 取消不得被当成网络失败（会触发重试）：events=$events",
            )
        }
    }

    @Test
    fun collectCancellationAfterHeadersClosesTheBlockingRead() = runBlocking {
        withHangingServer(sendHeaders = true) { port, headersSent ->
            val engine = engineFor(port)
            val events = CopyOnWriteArrayList<GenerationEvent>()
            val job = launch(Dispatchers.IO) {
                engine.generate(requestFor(port)).collect { events += it }
            }

            assertTrue(headersSent.await(2, TimeUnit.SECONDS), "server did not send response headers")
            withTimeout(2_000) {
                job.cancel()
                job.join()
            }
            assertTrue(events.none { it is GenerationEvent.Failed }, "events=$events")
        }
    }

    /**
     * W196（F-A1）：collect 取消**不得污染同一引擎的下一次请求**。
     *
     * 摘要器与本 run 主生成共用同一个 `RemoteLlmEngine`；摘要 `withTimeoutOrNull` 超时取消的是 collect，
     * watcher 此前据此走粘滞的 `attemptCancel.cancel()` ⇒ 本 run 后续请求在 `register` 时即被取消，
     * 误报 `network error`（`beginRun()` 每 run 只调一次，粘滞态无人复位）。
     *
     * 服务端脚本：第 1 条连接只读请求头、不回响应头（直到客户端取消），第 2 条连接回一段正常 SSE。
     *
     * 必红变异：watcher 的 `cancelInFlight()` 改回 `cancel()` ⇒ 第 2 段收到 `Failed(NETWORK)`、本用例红。
     */
    @Test
    fun collectCancellationDoesNotPoisonTheNextRequestOnTheSameEngine() = runBlocking {
        withHangThenSseServer { port, accepted ->
            val engine = engineFor(port)
            val first = launch(Dispatchers.IO) { engine.generate(requestFor(port)).collect() }

            assertTrue(accepted.await(2, TimeUnit.SECONDS), "server did not accept the first connection")
            withTimeout(2_000) {
                first.cancel()
                first.join()
            }

            val events = CopyOnWriteArrayList<GenerationEvent>()
            engine.generate(requestFor(port)).collect { events += it }

            assertTrue(events.any { it is GenerationEvent.Finished }, "second request must complete: events=$events")
            assertTrue(
                events.none { it is GenerationEvent.Failed },
                "collect 取消不得污染下一次请求：events=$events",
            )
            // W196：必须真以 STOP 收尾且收到正文 —— 粘滞的 cancel() 会让第二次请求以 CANCELLED 收尾
            // （stopSignal 完成 ⇒ 退避立即返回），只判「有 Finished、无 Failed」会把该回归放过去（m08 实证）。
            assertEquals(
                FinishReason.STOP,
                events.filterIsInstance<GenerationEvent.Finished>().single().reason,
                "第二次请求必须正常完成而不是被粘滞取消：events=$events",
            )
            assertTrue(
                events.any { it is GenerationEvent.TextDelta && it.text == "hi" },
                "第二次请求必须收到正文：events=$events",
            )
        }
    }

    private fun engineFor(port: Int): RemoteLlmEngine = RemoteLlmEngine(
        endpoint = endpointFor(port),
        adapter = OpenAiCompatibleAdapter(),
        transport = HttpTransport(),
    )

    private fun endpointFor(port: Int): RemoteEndpoint = RemoteEndpoint(
        id = "ep-pre-header",
        name = "pre-header",
        baseUrl = "http://127.0.0.1:$port/v1",
        modelId = "test-model",
        contextLength = 32_768,
        maxOutputTokens = 1_024,
        allowPrivateNetwork = true,
    )

    private fun requestFor(port: Int): GenerationRequest = GenerationRequest(
        messages = listOf(ChatMessage(role = Role.USER, text = "hi")),
        endpoint = endpointFor(port),
    )

    /**
     * 起一个「只 accept、只读请求头、永不回响应头」的服务端。
     *
     * @param block 收到端口与 accept latch 后执行测试体。
     */
    private suspend fun withHangingServer(
        sendHeaders: Boolean = false,
        block: suspend (port: Int, accepted: CountDownLatch) -> Unit,
    ) {
        val server = ServerSocket(0)
        val accepted = CountDownLatch(1)
        val release = CountDownLatch(1)
        val worker = thread(isDaemon = true, name = "pre-header-server") {
            runCatching {
                server.accept().use { socket ->
                    if (!sendHeaders) accepted.countDown()
                    val reader = socket.getInputStream().bufferedReader()
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                    }
                    if (sendHeaders) {
                        socket.getOutputStream().apply {
                            write("HTTP/1.1 200 OK\r\nContent-Type: text/event-stream\r\n\r\n".toByteArray())
                            flush()
                        }
                        accepted.countDown()
                    }
                    // 保持连接打开：没有帧、也没有结束符，只能靠 call.cancel() 打断客户端。
                    release.await(10, TimeUnit.SECONDS)
                }
            }
        }
        try {
            block(server.localPort, accepted)
        } finally {
            release.countDown()
            runCatching { server.close() }
            worker.join(2_000)
        }
    }

    private companion object {
        /** 一段完整的最小 SSE：正文增量 → `finish_reason: stop` → `[DONE]`。 */
        val SSE_BODY: String = "HTTP/1.1 200 OK\r\nContent-Type: text/event-stream\r\nConnection: close\r\n\r\n" +
            "data: {\"choices\":[{\"delta\":{\"content\":\"hi\"},\"index\":0}]}\n\n" +
            "data: {\"choices\":[{\"delta\":{},\"finish_reason\":\"stop\"},\"index\":0}]}\n\n" +
            "data: [DONE]\n\n"
    }

    /**
     * 脚本服务端：第 1 条连接挂住（只读请求头、不回响应头，直到客户端取消），第 2 条连接回 [SSE_BODY]。
     *
     * @param block 收到端口与「第 1 条连接已 accept」latch 后执行测试体。
     */
    private suspend fun withHangThenSseServer(block: suspend (port: Int, accepted: CountDownLatch) -> Unit) {
        val server = ServerSocket(0)
        val accepted = CountDownLatch(1)
        val worker = thread(isDaemon = true, name = "hang-then-sse-server") {
            runCatching {
                server.accept().use { hanging ->
                    drainHeaders(hanging)
                    accepted.countDown()
                    // 等客户端取消（`call.cancel()` 关闭 socket ⇒ read 返回 -1）；10s 兜底防挂死。
                    runCatching { hanging.getInputStream().read() }
                }
                server.accept().use { second ->
                    drainHeaders(second)
                    second.getOutputStream().apply {
                        write(SSE_BODY.toByteArray(Charsets.US_ASCII))
                        flush()
                    }
                }
            }
        }
        try {
            block(server.localPort, accepted)
        } finally {
            runCatching { server.close() }
            worker.join(2_000)
        }
    }

    /** 读完请求头（到空行为止）；其后的 body 留在连接里不读。 */
    private fun drainHeaders(socket: java.net.Socket) {
        val reader = socket.getInputStream().bufferedReader()
        while (true) {
            val line = reader.readLine() ?: break
            if (line.isEmpty()) break
        }
    }
}
