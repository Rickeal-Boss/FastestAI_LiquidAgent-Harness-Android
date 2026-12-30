package com.rickeal.liquidharness.core.agent

import com.rickeal.liquidharness.core.agent.engine.LlmEngine
import com.rickeal.liquidharness.core.agent.loop.FakeEngine
import com.rickeal.liquidharness.core.agent.loop.testRequest
import com.rickeal.liquidharness.core.model.EngineCapabilities
import com.rickeal.liquidharness.core.model.EngineErrorKind
import com.rickeal.liquidharness.core.model.FinishReason
import com.rickeal.liquidharness.core.model.GenerationEvent
import com.rickeal.liquidharness.core.model.GenerationRequest
import com.rickeal.liquidharness.core.model.UsageRecord
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** W206：AgentRunner 唯一出口的用量 sink（finished / 估算兜底 / 取消三条路径）。 */
class UsageSinkTest {

    @Test
    fun usageSinkReceivesAggregatedUsageOnFinished() = runBlocking {
        val records = mutableListOf<UsageRecord>()
        val script = listOf(
            GenerationEvent.TextDelta("done"),
            GenerationEvent.Usage(prompt = 12, completion = 3, cachedPrompt = 5, cacheWrite = 1),
            GenerationEvent.Finished(FinishReason.STOP),
        )
        val runner = AgentRunner(
            engine = FakeEngine(scripts = listOf(script)),
            usageSink = { records += it },
        )

        runner.run(testRequest()).collect { }

        val r = records.single()
        assertEquals(12, r.prompt)
        assertEquals(3, r.completion)
        assertEquals(5, r.cachedPrompt)
        assertEquals(1, r.cacheWrite)
        assertEquals(false, r.estimated)
    }

    @Test
    fun usageSinkReceivesEstimatedUsageWhenProviderReportsNone() = runBlocking {
        val records = mutableListOf<UsageRecord>()
        val runner = AgentRunner(
            engine = FakeEngine(scripts = listOf(FakeEngine.textOnly("hi"))),
            usageSink = { records += it },
        )

        runner.run(testRequest()).collect { }

        val r = records.single()
        assertTrue(r.estimated, "provider 未回报时走估算兜底并在账本标记 estimated")
        assertTrue(r.prompt > 0, "估算的 prompt 用量必须入账（不伪造 0）")
        assertEquals(0, r.completion)
    }

    /** 取消路径：finally 的 NonCancellable 块必须把已累计用量上报（移出 NonCancellable 即红）。 */
    @Test
    fun usageSinkReceivesUsageOnCancelledRun() = runBlocking {
        val records = mutableListOf<UsageRecord>()
        val engine = HangingUsageEngine()
        val runner = AgentRunner(engine = engine, usageSink = { records += it })
        val job = launch { runner.run(testRequest()).collect { } }
        while (!runner.isBusy) yield()
        while (!engine.usageSent) yield()

        runner.cancel()
        job.join()

        val r = records.single()
        assertEquals(7, r.prompt)
        assertEquals(2, r.completion)
    }

    /** failed 终止路径：usage 已观测则 finally 的 sink 仍须收到（W209 复检 P2-4）。 */
    @Test
    fun usageSinkReceivesUsageOnFailedRun() = runBlocking {
        val records = mutableListOf<UsageRecord>()
        val script = listOf(
            GenerationEvent.Usage(prompt = 9, completion = 1, cachedPrompt = null),
            GenerationEvent.Failed(kind = EngineErrorKind.AUTH, message = "auth failed", retryable = false),
        )
        val runner = AgentRunner(
            engine = FakeEngine(scripts = listOf(script)),
            usageSink = { records += it },
        )

        runner.run(testRequest()).collect { }

        val r = records.single()
        assertEquals(9, r.prompt)
        assertEquals(1, r.completion)
    }

    /** 吐一条 Usage 后挂住，等外部取消。 */
    private class HangingUsageEngine : LlmEngine {
        private val gate = CompletableDeferred<Unit>()

        @Volatile
        var usageSent: Boolean = false
            private set

        override val endpointId: String = "hanging-usage"

        override suspend fun capabilities(): EngineCapabilities = EngineCapabilities(
            supportsTools = false,
            supportsReasoning = false,
            supportsVision = false,
            maxContextTokens = 8_192,
            maxOutputTokens = 1_024,
            label = "fake",
        )

        override fun generate(request: GenerationRequest): Flow<GenerationEvent> = flow {
            emit(GenerationEvent.TextDelta("partial"))
            emit(GenerationEvent.Usage(prompt = 7, completion = 2, cachedPrompt = 1))
            usageSent = true
            gate.await()
            emit(GenerationEvent.Finished(FinishReason.STOP))
        }

        override suspend fun stop() {
            gate.complete(Unit)
        }
    }
}
