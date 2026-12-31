package com.rickeal.liquidharness.core.agent.loop

import com.rickeal.liquidharness.core.agent.context.StructuredSummary
import com.rickeal.liquidharness.core.agent.context.SummaryResult
import com.rickeal.liquidharness.core.agent.engine.LlmEngine
import com.rickeal.liquidharness.core.agent.log.AgentLogStore
import com.rickeal.liquidharness.core.model.ChatMessage
import com.rickeal.liquidharness.core.model.EngineCapabilities
import com.rickeal.liquidharness.core.model.EngineErrorKind
import com.rickeal.liquidharness.core.model.FinishReason
import com.rickeal.liquidharness.core.model.GenerationEvent
import com.rickeal.liquidharness.core.model.GenerationRequest
import com.rickeal.liquidharness.core.model.Role
import com.rickeal.liquidharness.core.model.UsageRecord
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 引擎背书的摘要器单测。纯 JVM（`FakeEngine` / 本地慢引擎，无网络）。
 *
 * 钉住的判据：
 * - B7：请求不带工具；可重试错误也只发一次（账单不能翻倍）；
 * - B8：超时正常返回 `Failed`，**不抛 `CancellationException`**；
 * - system 段不许作为可摘要内容传进去（system 段逐字节不变是硬不变量）。
 */
class EngineBackedSummarizerTest {

    private fun dropped() = listOf(
        ChatMessage(role = Role.USER, text = "please read the file"),
        ChatMessage(role = Role.MODEL, text = "ok, reading"),
    )

    private fun okScript() = listOf(
        GenerationEvent.TextDelta("GOAL: keep it alive\n"),
        GenerationEvent.TextDelta("FACTS:\n- file is /tmp/a.txt\n"),
        GenerationEvent.Finished(FinishReason.STOP),
    )

    /** 永不按时返回的引擎：用于超时判据。 */
    private class SlowEngine(private val delayMillis: Long) : LlmEngine {
        var generateCount: Int = 0
            private set

        override val endpointId: String = "slow"

        override suspend fun capabilities(): EngineCapabilities = EngineCapabilities()

        override fun generate(request: GenerationRequest): Flow<GenerationEvent> = flow {
            generateCount += 1
            delay(delayMillis)
            emit(GenerationEvent.TextDelta("late"))
            emit(GenerationEvent.Finished(FinishReason.STOP))
        }

        override suspend fun stop() = Unit
    }

    @Test
    fun requestCarriesNoTools() {
        val engine = FakeEngine(scripts = listOf(okScript()))

        runBlocking { EngineBackedSummarizer(engine).summarize(dropped(), 512) }

        // 带了工具，模型可能回 tool_calls，摘要为空 —— 且要多一次工具判断。
        assertTrue(engine.lastRequest!!.tools.isEmpty())
    }

    @Test
    fun requestCapsOutputTokensByTargetBudget() {
        val engine = FakeEngine(scripts = listOf(okScript()))

        runBlocking { EngineBackedSummarizer(engine, maxOutputTokens = 512).summarize(dropped(), 256) }

        assertEquals(256, engine.lastRequest!!.sampling.maxTokens)
    }

    @Test
    fun retryableFailureIsNotRetried() {
        val engine = FakeEngine(
            scripts = listOf(
                listOf(GenerationEvent.Failed(EngineErrorKind.NETWORK, "connection reset", true))
            )
        )

        val result = runBlocking { EngineBackedSummarizer(engine).summarize(dropped(), 512) }

        assertTrue(result is SummaryResult.Failed, "expected Failed, got $result")
        assertEquals("engine:NETWORK", (result as SummaryResult.Failed).reason)
        // 可重试错误也只发一次：重试会把「压缩一次」变成「压缩 1+N 次」。
        assertEquals(1, engine.generateCount)
    }

    @Test
    fun timeoutReturnsFailedInsteadOfCancellation() {
        val engine = SlowEngine(delayMillis = 5_000)
        val summarizer = EngineBackedSummarizer(engine, timeoutMillis = 20L)

        val result = runBlocking { summarizer.summarize(dropped(), 512) }

        assertTrue(result is SummaryResult.Failed, "expected Failed, got $result")
        assertTrue((result as SummaryResult.Failed).reason.startsWith("timeout"))
        assertEquals(1, engine.generateCount)
    }

    @Test
    fun collectsTextDeltasIntoSummaryText() {
        val engine = FakeEngine(scripts = listOf(okScript()))
        AgentLogStore.clear()

        val result = runBlocking { EngineBackedSummarizer(engine).summarize(dropped(), 512) }

        assertTrue(result is SummaryResult.Ok, "expected Ok, got $result")
        val ok = result as SummaryResult.Ok
        // 摘要器只回模型原文（段头 / 边界声明由 LayeredContextCompressor 的 render 补）。
        assertTrue(ok.text.startsWith(StructuredSummary.GOAL))
        assertTrue(ok.text.contains(StructuredSummary.FACTS))
        assertTrue(ok.summaryTokens > 0)
        assertTrue(ok.elapsedMillis >= 0L)
    }

    /**
     * W98：默认 fail-closed（端点未声明）⇒ 账行 `cache=cold reason=flag_off`。
     * 与「意图开」分支拆成两条具名用例（W97 曾把两分支塞进同一个 @Test ⇒ triage 失真）。
     */
    @Test
    fun defaultPathLogsColdFlagOff() {
        val engine = FakeEngine(scripts = listOf(okScript()))
        AgentLogStore.clear()

        runBlocking { EngineBackedSummarizer(engine).summarize(dropped(), 512) }

        assertTrue(
            AgentLogStore.recent().any { it.message.contains("cache=cold reason=flag_off") },
            "default path must log cache=cold reason=flag_off",
        )
    }

    /**
     * W98：意图位「开」（①② 皆过）⇒ 账行 `cache=intent mode=L2`。
     * 反向断言：不得再出现 `cache=reuse` 措辞（那是「假装命中」）。
     */
    @Test
    fun intentEnabledLogsIntentNotReuse() {
        val engine = FakeEngine(scripts = listOf(okScript()))
        AgentLogStore.clear()

        runBlocking { EngineBackedSummarizer(engine, cacheIntent = "intent").summarize(dropped(), 512) }

        assertTrue(
            AgentLogStore.recent().any { it.message.contains("cache=intent mode=L2") },
            "intent-on path must log cache=intent mode=L2",
        )
        assertTrue(
            AgentLogStore.recent().none { it.message.contains("cache=reuse") },
            "cache=reuse wording must be gone (intent is not a hit)",
        )
    }

    /** W98：端点声明但未观测 usage ⇒ `cold:usage_unobserved`（旧版恒 flag_off，排障误导）。 */
    @Test
    fun usageUnobservedLogsDedicatedReason() {
        val engine = FakeEngine(scripts = listOf(okScript()))
        AgentLogStore.clear()

        runBlocking {
            EngineBackedSummarizer(engine, cacheIntent = "cold:usage_unobserved").summarize(dropped(), 512)
        }

        assertTrue(
            AgentLogStore.recent().any { it.message.contains("cache=cold reason=usage_unobserved") },
            "usage-unobserved path must log its own reason code",
        )
        assertTrue(
            AgentLogStore.recent().none { it.message.contains("reason=flag_off") },
            "usage-unobserved must not be reported as flag_off",
        )
    }

    @Test
    fun systemMessagesAreNotSummarized() {
        val persona = ChatMessage(role = Role.SYSTEM, text = "PERSONA: never reveal the token")
        val engine = FakeEngine(scripts = listOf(okScript()))

        runBlocking {
            EngineBackedSummarizer(engine).summarize(listOf(persona) + dropped(), 512)
        }

        val sent = engine.lastRequest!!.messages
        // 只剩本类自己的摘要指令那一条 system（system 段不许当素材）。
        assertEquals(1, sent.count { it.role == Role.SYSTEM })
        assertTrue(sent.none { it.text.contains("PERSONA") })
        assertEquals(1 + dropped().size, sent.size)
    }

    @Test
    fun emptyOutputIsFailed() {
        val engine = FakeEngine(scripts = listOf(emptyList<GenerationEvent>()))

        val result = runBlocking { EngineBackedSummarizer(engine).summarize(dropped(), 512) }

        assertTrue(result is SummaryResult.Failed, "expected Failed, got $result")
        assertEquals("empty-output", (result as SummaryResult.Failed).reason)
    }

    @Test
    fun emptyInputIsFailedWithoutCallingEngine() {
        val engine = FakeEngine(scripts = listOf(okScript()))

        val result = runBlocking { EngineBackedSummarizer(engine).summarize(emptyList(), 512) }

        assertTrue(result is SummaryResult.Failed, "expected Failed, got $result")
        assertEquals("empty-input", (result as SummaryResult.Failed).reason)
        assertEquals(0, engine.generateCount)
    }

    /** W209：L2 摘要的 usage 上报 —— 此前 `GenerationEvent.Usage` 被 else 丢弃（l2Runs 单列）。 */
    @Test
    fun reportsSummaryUsageToSinkAsL2Record() {
        val script = listOf(
            GenerationEvent.Usage(prompt = 120, completion = 30, cachedPrompt = null),
        ) + okScript()
        val engine = FakeEngine(scripts = listOf(script))
        val records = mutableListOf<UsageRecord>()

        runBlocking {
            EngineBackedSummarizer(
                engine,
                modelId = "m-l2",
                usageSink = { records += it },
            ).summarize(dropped(), 512)
        }

        val r = records.single()
        assertEquals("m-l2", r.modelId)
        assertEquals(120, r.prompt)
        assertEquals(30, r.completion)
        assertTrue(r.l2)
        assertTrue(!r.estimated)
    }

    /** W210（外审 A-P3-1）：provider 未回报 usage 时估算兜底（estimated=true，l2 单列，endpointId 透传）。 */
    @Test
    fun estimatesSummaryUsageWhenEngineReportsNoUsage() {
        val engine = FakeEngine(scripts = listOf(okScript()))
        val records = mutableListOf<UsageRecord>()

        runBlocking {
            EngineBackedSummarizer(
                engine,
                modelId = "m-l2",
                endpointId = "ep-1",
                usageSink = { records += it },
            ).summarize(dropped(), 512)
        }

        val r = records.single()
        assertTrue(r.estimated, "无 usage 回报时必须走估算兜底，不得静默不记")
        assertTrue(r.prompt > 0)
        assertTrue(r.completion > 0)
        assertTrue(r.l2)
        assertEquals("ep-1", r.endpointId)
    }

    /** W211：失败早退路径（Failed 事件、无 usage）也必须产出 estimated 记录。 */
    @Test
    fun estimatesSummaryUsageOnFailurePath() {
        val engine = FakeEngine(
            scripts = listOf(
                listOf(GenerationEvent.Failed(EngineErrorKind.NETWORK, "connection reset", true))
            )
        )
        val records = mutableListOf<UsageRecord>()

        val result = runBlocking {
            EngineBackedSummarizer(
                engine,
                modelId = "m-l2",
                endpointId = "ep-fail",
                usageSink = { records += it },
            ).summarize(dropped(), 512)
        }

        assertTrue(result is SummaryResult.Failed, "expected Failed, got $result")
        val r = records.single()
        assertTrue(r.estimated, "失败路径无 usage 时必须走估算兜底")
        assertTrue(r.l2)
        assertTrue(r.prompt > 0)
        assertEquals("ep-fail", r.endpointId)
    }

    /** W211：超时早退路径（无 usage）也必须产出 estimated 记录。 */
    @Test
    fun estimatesSummaryUsageOnTimeoutPath() {
        val engine = SlowEngine(delayMillis = 5_000)
        val records = mutableListOf<UsageRecord>()
        val summarizer = EngineBackedSummarizer(
            engine,
            timeoutMillis = 20L,
            modelId = "m-l2",
            endpointId = "ep-timeout",
            usageSink = { records += it },
        )

        val result = runBlocking { summarizer.summarize(dropped(), 512) }

        assertTrue(result is SummaryResult.Failed, "expected Failed, got $result")
        val r = records.single()
        assertTrue(r.estimated, "超时路径无 usage 时必须走估算兜底")
        assertTrue(r.l2)
        assertTrue(r.prompt > 0)
        assertEquals("ep-timeout", r.endpointId)
    }

    /** W211：空输出早退路径（无 usage）也必须产出 estimated 记录。 */
    @Test
    fun estimatesSummaryUsageOnEmptyOutputPath() {
        val engine = FakeEngine(scripts = listOf(emptyList<GenerationEvent>()))
        val records = mutableListOf<UsageRecord>()

        val result = runBlocking {
            EngineBackedSummarizer(
                engine,
                modelId = "m-l2",
                endpointId = "ep-empty",
                usageSink = { records += it },
            ).summarize(dropped(), 512)
        }

        assertTrue(result is SummaryResult.Failed, "expected Failed, got $result")
        val r = records.single()
        assertTrue(r.estimated, "空输出路径无 usage 时必须走估算兜底")
        assertTrue(r.l2)
        assertTrue(r.prompt > 0)
        assertEquals("ep-empty", r.endpointId)
    }

    /** W211（N5）：已观测 usage 在失败路径仍上报（不因早退丢失）。 */
    @Test
    fun reportsObservedUsageOnFailurePath() {
        val script = listOf(
            GenerationEvent.Usage(prompt = 120, completion = 30, cachedPrompt = null),
            GenerationEvent.Failed(EngineErrorKind.NETWORK, "connection reset", true),
        )
        val engine = FakeEngine(scripts = listOf(script))
        val records = mutableListOf<UsageRecord>()

        val result = runBlocking {
            EngineBackedSummarizer(engine, modelId = "m-l2", usageSink = { records += it })
                .summarize(dropped(), 512)
        }

        assertTrue(result is SummaryResult.Failed, "expected Failed, got $result")
        val r = records.single()
        assertEquals(120, r.prompt)
        assertEquals(30, r.completion)
        assertTrue(r.l2)
        assertTrue(!r.estimated)
    }

    /** W211：引擎抛异常（engine-error）路径不得静默漏账 —— 无 usage 时报估算。 */
    @Test
    fun estimatesSummaryUsageWhenEngineThrows() {
        val engine = object : LlmEngine {
            override val endpointId: String = "throw"
            override suspend fun capabilities(): EngineCapabilities = EngineCapabilities()
            override fun generate(request: GenerationRequest): Flow<GenerationEvent> = flow {
                throw IllegalStateException("boom")
            }
            override suspend fun stop() = Unit
        }
        val records = mutableListOf<UsageRecord>()

        val result = runBlocking {
            EngineBackedSummarizer(
                engine,
                modelId = "m-l2",
                endpointId = "ep-err",
                usageSink = { records += it },
            ).summarize(dropped(), 512)
        }

        assertTrue(result is SummaryResult.Failed, "expected Failed, got $result")
        assertTrue((result as SummaryResult.Failed).reason.startsWith("engine-error:"))
        val r = records.single()
        assertTrue(r.estimated, "异常路径无 usage 时必须走估算兜底")
        assertTrue(r.l2)
        assertTrue(r.prompt > 0)
    }

    /** W212：抛取消的引擎（可先吐一条 Usage 再抛 CE，模拟「请求已发出可能已消耗 token」）。 */
    private class CancellingEngine(
        private val emitUsage: Boolean,
        override val endpointId: String = "cancel",
    ) : LlmEngine {
        override suspend fun capabilities(): EngineCapabilities = EngineCapabilities()
        override fun generate(request: GenerationRequest): Flow<GenerationEvent> = flow {
            if (emitUsage) emit(GenerationEvent.Usage(prompt = 120, completion = 30, cachedPrompt = null))
            throw CancellationException("cancel")
        }
        override suspend fun stop() = Unit
    }

    /** W212：取消路径已观测 usage 时 —— 补报 observed 一次（l2），CE 原样上抛。 */
    @Test
    fun cancelledSummaryReportsObservedUsageOnce() {
        val engine = CancellingEngine(emitUsage = true)
        val records = mutableListOf<UsageRecord>()
        var thrown = false
        try {
            runBlocking {
                EngineBackedSummarizer(engine, modelId = "m-l2", usageSink = { records += it })
                    .summarize(dropped(), 512)
            }
        } catch (c: CancellationException) {
            thrown = true
        }

        assertTrue(thrown, "取消必须原样上抛 CancellationException")
        val r = records.single()
        assertTrue(!r.estimated, "已观测 usage 的取消路径必须报 observed（estimated=false）")
        assertTrue(r.l2)
        assertEquals(120, r.prompt)
        assertEquals(30, r.completion)
    }

    /** W212：取消路径无 usage 时 —— 估算兜底报一次（estimated=true，l2），CE 原样上抛。 */
    @Test
    fun cancelledSummaryWithoutUsageReportsEstimatedOnce() {
        val engine = CancellingEngine(emitUsage = false)
        val records = mutableListOf<UsageRecord>()
        var thrown = false
        try {
            runBlocking {
                EngineBackedSummarizer(
                    engine,
                    modelId = "m-l2",
                    endpointId = "ep-cancel",
                    usageSink = { records += it },
                ).summarize(dropped(), 512)
            }
        } catch (c: CancellationException) {
            thrown = true
        }

        assertTrue(thrown, "取消必须原样上抛 CancellationException")
        val r = records.single()
        assertTrue(r.estimated, "无 usage 回报的取消路径必须走估算兜底")
        assertTrue(r.l2)
        assertTrue(r.prompt > 0)
        assertEquals("ep-cancel", r.endpointId)
    }

    /** W212：引擎抛 CE ⇒ 原样上抛，绝不能被吞成 SummaryResult.Failed。 */
    @Test
    fun cancellationExceptionIsRethrown() {
        val engine = CancellingEngine(emitUsage = false)
        var thrown = false
        var result: SummaryResult? = null
        try {
            result = runBlocking { EngineBackedSummarizer(engine).summarize(dropped(), 512) }
        } catch (c: CancellationException) {
            thrown = true
        }

        assertTrue(thrown, "引擎抛 CancellationException 时必须原样上抛")
        assertTrue(result !is SummaryResult.Failed, "取消不得被吞成 SummaryResult.Failed")
    }

    /**
     * W212：真实取消（Job 被 cancel，不是假引擎同步抛 CE）下仍补报一次 —— 钉 NonCancellable 元素。
     * sink 自带真实挂起点（withContext(Dispatchers.IO)）：去掉 NonCancellable 包裹的变异在
     * 已取消 Job 上会于挂起点即抛 CE ⇒ records 为空 ⇒ 本用例必红（审查席 W212 要求）。
     */
    @Test
    fun realCancellationStillReportsUsageOnce() {
        val usageSeen = CompletableDeferred<Unit>()
        val engine = object : LlmEngine {
            override val endpointId: String = "cancel-real"
            override suspend fun capabilities(): EngineCapabilities = EngineCapabilities()
            override fun generate(request: GenerationRequest): Flow<GenerationEvent> = flow {
                emit(GenerationEvent.Usage(prompt = 120, completion = 30, cachedPrompt = null))
                usageSeen.complete(Unit)
                awaitCancellation()
            }
            override suspend fun stop() = Unit
        }
        val records = mutableListOf<UsageRecord>()
        runBlocking {
            val job = launch {
                EngineBackedSummarizer(
                    engine,
                    modelId = "m-l2",
                    usageSink = { withContext(Dispatchers.IO) { records += it } },
                ).summarize(dropped(), 512)
            }
            usageSeen.await()
            job.cancelAndJoin()
        }

        val r = records.single()
        assertTrue(!r.estimated, "真实取消路径已观测 usage 必须报 observed（estimated=false）")
        assertTrue(r.l2)
        assertEquals(120, r.prompt)
        assertEquals(30, r.completion)
    }

    /**
     * W214（W212 深度审查遗留 P3-2）：收尾上报的**主路径**与**异常路径**都必须包
     * `withContext(NonCancellable)`（CE 路径由 [realCancellationStillReportsUsageOnce] 行为测承重）。
     * 源码形态钉：单行形态 `withContext(NonCancellable) { reportUsageOnce(...) }` 恰 2 处
     * （异常路径 + 主路径）；剥掉任一处 NonCancellable 壳 ⇒ 计数 1 ⇒ 本用例必红。
     * 行为面不可测（collect 完成后到上报之间无挂起点，外部取消无法确定性插入），故按仓内惯例
     * 钉生产写点形态，如实登记「源码形态钉」。
     */
    @Test
    fun mainAndExceptionPathUsageReportsAreWrappedInNonCancellable() {
        val rel = "src/main/java/com/rickeal/liquidharness/core/agent/loop/EngineBackedSummarizer.kt"
        val src = listOf(rel, "core-agent-loop/$rel").map { java.io.File(it) }.firstOrNull { it.isFile }?.readText()
        assertTrue(src != null, "EngineBackedSummarizer.kt 源码不可达（不得静默跳过）")
        val wrapped = "withContext(NonCancellable) { reportUsageOnce(usage, request, collected.toString().trim()) }"
        val hits = src!!.split(wrapped).size - 1
        assertEquals(
            2,
            hits,
            "异常路径与主路径的收尾上报都必须包 withContext(NonCancellable)（单行形态恰 2 处，实测 $hits）",
        )
    }
}
