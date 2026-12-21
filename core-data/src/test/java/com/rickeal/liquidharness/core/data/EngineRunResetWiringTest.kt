package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.agent.AgentRequest
import com.rickeal.liquidharness.core.agent.AgentRunner
import com.rickeal.liquidharness.core.agent.engine.LlmEngine
import com.rickeal.liquidharness.core.engine.RemoteLlmEngine
import com.rickeal.liquidharness.core.engine.RetryPolicy
import com.rickeal.liquidharness.core.engine.provider.OpenAiCompatibleAdapter
import com.rickeal.liquidharness.core.model.EngineCapabilities
import com.rickeal.liquidharness.core.model.EngineErrorKind
import com.rickeal.liquidharness.core.model.FinishReason
import com.rickeal.liquidharness.core.model.GenerationEvent
import com.rickeal.liquidharness.core.model.GenerationRequest
import com.rickeal.liquidharness.core.model.RemoteEndpoint
import com.rickeal.liquidharness.core.net.HttpTransport
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * `beginRun` 的**三处接线**端到端判据（W78 外审 P1-1）。
 *
 * ## 为什么必须有这一条
 *
 * 复位逻辑本身由 `RemoteLlmEnginePreHeaderCancelTest`（直接调引擎方法）覆盖，但
 * 「`AgentRunner` 在 run 起点真的调了它」与「`RemoteEngineBridge` 真的转给了引擎」
 * 此前**零判据** —— 删掉任一处，全仓测试仍然全绿。
 *
 * ## 三阶段各自钉什么（缺一不可）
 *
 * | 阶段 | 服务端 | 期望 | 单钉的变异 |
 * |---|---|---|---|
 * | 1 | 活（一帧 + `[DONE]`） | `Finished`，非 CANCELLED | 基线（证明夹具自身可用） |
 * | 2 | 活（同一条脚本） | 必须 `Finished`，且请求数递增 | 删 `AgentRunner.beginRun()` / 删 Bridge 委托 / **只删 `resetForNewRun()`**（闸没复位 ⇒ register 立即 cancel ⇒ 见不到 Finished） |
 * | 3 | 死端口（`ServerSocket(0)` 取到即关） | 不得 `Finished(CANCELLED)` | **只删 `stopRequested = false`**（闸被清了、请求照发，但 `ConnectException` 被误判成用户停止） |
 *
 * 阶段 2 不能替阶段 3：活服务端下 `stopRequested` 从未被读取，只删那一行会绿。
 * 阶段 3 不能替阶段 2：死端口下「闸没复位」与「正常连接拒绝」都收敛成 `Failed(NETWORK)`。
 *
 * ## 断言取引擎事件而非 `AgentEvent`
 *
 * 内核把 `Finished(CANCELLED)` 与「零输出」一起归成 empty-output 重试/放弃
 * （`GenerationRound`），两层在 `AgentEvent` 上不可区分。
 */
class EngineRunResetWiringTest {

    private val oneFrame = "data: {\"choices\":[{\"delta\":{\"content\":\"ok\"}}]}\n\ndata: [DONE]\n\n"

    @Test
    fun stopBeforeSecondRunDoesNotPoisonItAcrossTheRealWiring() = runBlocking {
        // 实例端点只是占位：每次 run 的端点由 AgentRequest 携带（baseUrl 非空 ⇒ 覆盖实例端点）。
        val recording = RecordingEngine(RemoteEngineBridge(engineFor(endpointFor(1))))
        val runner = AgentRunner(engine = recording)

        withScriptedSseServer(listOf(oneFrame, oneFrame)) { port, hits ->
            // 阶段 1：基线正常收尾。
            val first = runner.run(AgentRequest(userInput = "hi", endpoint = endpointFor(port))).toList()
            assertTrue(first.isNotEmpty(), "run1 必须真的跑过一轮：$first")
            assertTrue(recording.events.any { it.isFinished() }, "run1 必须正常收尾：${recording.events}")
            assertTrue(recording.events.none { it.isCancelledFinish() }, "run1 不得被判成取消：${recording.events}")
            assertEquals(1, hits.get(), "run1 恰好一次请求")

            // 模拟「上一次 run 被停止」：AgentRunner.cancel() 末尾调的就是这一个方法。
            recording.events.clear()
            recording.stop()

            // 阶段 2：起点若没复位（两行任一），run2 要么被闸拦住、要么把成功流当取消。
            val second = runner.run(AgentRequest(userInput = "hi", endpoint = endpointFor(port))).toList()
            assertTrue(second.isNotEmpty(), "run2 必须真的跑过一轮：$second")
            assertTrue(
                recording.events.any { it.isFinished() },
                "run 起点必须复位取消态（AgentRunner.beginRun → Bridge 委托 → 引擎复位）；" +
                    "缺任一处，活服务端下 run2 也拿不到 Finished：${recording.events}",
            )
            assertTrue(recording.events.none { it.isCancelledFinish() }, "run2 不得被判成取消：${recording.events}")
            assertEquals(2, hits.get(), "run2 必须真的发出请求")
        }

        // 阶段 3：死端口 —— 专门行使 `catch (IOException)` 里对 `stopRequested` 的读取。
        val deadPort = ServerSocket(0).use { it.localPort }
        val deadEndpoint = endpointFor(deadPort)
        runner.run(AgentRequest(userInput = "hi", endpoint = deadEndpoint)).toList()

        recording.events.clear()
        recording.stop()

        runner.run(AgentRequest(userInput = "hi", endpoint = deadEndpoint)).toList()
        // W79：防假绿 —— 若第二次 run 根本没跑（job 未启动 / 请求未发出），
        // “无 CANCELLED” 会平凡成立。先钉“确实有引擎事件”，再判“没有被误判为取消”。
        assertTrue(
            recording.events.isNotEmpty(),
            "阶段 3 必须真的发出请求并产生引擎事件，空事件下的 none{CANCELLED} 是假绿",
        )
        // W80：把「有事件」升级成「失败种类必须是 NETWORK」。若引擎在更早的配置层失败
        // （`Failed(CONFIG)`，如 URL 被 UrlGuard 拒绝 / 缺 key），事件同样非空、同样没有
        // CANCELLED ⇒ 旧断言仍假绿，而 catch(IOException)+stopRequested 这条路径根本没走到。
        assertTrue(
            recording.events.any { it is GenerationEvent.Failed && it.kind == EngineErrorKind.NETWORK },
            "阶段 3 必须坐实失败种类是 NETWORK（死端口连接被拒）；只有 isNotEmpty 时 CONFIG 失败也能平凡通过：${recording.events}",
        )
        assertTrue(
            recording.events.none { it.isCancelledFinish() },
            "只清闸不清 stopRequested 时，死端口的 ConnectException 会被判成用户停止：${recording.events}",
        )
    }

    private fun GenerationEvent.isCancelledFinish(): Boolean =
        this is GenerationEvent.Finished && reason == FinishReason.CANCELLED

    private fun GenerationEvent.isFinished(): Boolean = this is GenerationEvent.Finished

    private fun engineFor(endpoint: RemoteEndpoint): RemoteLlmEngine = RemoteLlmEngine(
        endpoint = endpoint,
        adapter = OpenAiCompatibleAdapter(),
        transport = HttpTransport(),
        // 0 重试（maxAttempts=1）：死端口只发一次，判据只关心「有没有被当成取消」。
        retryPolicy = RetryPolicy(maxAttempts = 1, jitterRatio = 0.0),
    )

    private fun endpointFor(port: Int): RemoteEndpoint = RemoteEndpoint(
        id = "ep-run-reset",
        name = "run-reset",
        baseUrl = "http://127.0.0.1:$port/v1",
        modelId = "test-model",
        contextLength = 32_768,
        maxOutputTokens = 1_024,
        allowPrivateNetwork = true,
        // requiresApiKey 是派生属性：loopback baseUrl ⇒ false。
    )

    /** 记录**引擎层**事件：内核会把取消归一成 empty-output，判据必须取在引擎这一层。 */
    private class RecordingEngine(private val delegate: LlmEngine) : LlmEngine {
        val events = ArrayList<GenerationEvent>()

        override val endpointId: String get() = delegate.endpointId

        override suspend fun capabilities(): EngineCapabilities = delegate.capabilities()

        override fun beginRun() = delegate.beginRun()

        override fun generate(request: GenerationRequest): Flow<GenerationEvent> =
            delegate.generate(request).onEach { events += it }

        override suspend fun stop() = delegate.stop()
    }

    /** 每次请求回一条完整 SSE（一帧 + `[DONE]`）后关流；脚本用尽后重复最后一条。 */
    private suspend fun <T> withScriptedSseServer(
        scripts: List<String>,
        block: suspend (port: Int, hits: AtomicInteger) -> T,
    ): T {
        val hits = AtomicInteger(0)
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange: HttpExchange ->
            val index = hits.getAndIncrement().coerceAtMost(scripts.lastIndex)
            val payload = scripts[index].toByteArray(Charsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "text/event-stream; charset=utf-8")
            exchange.sendResponseHeaders(200, 0)
            exchange.responseBody.use { out ->
                out.write(payload)
                out.flush()
            }
            exchange.close()
        }
        server.start()
        return try {
            block(server.address.port, hits)
        } finally {
            server.stop(0)
        }
    }
}
