package com.rickeal.liquidharness.core.agent.loop

import com.rickeal.liquidharness.core.agent.AgentRequest
import com.rickeal.liquidharness.core.agent.context.HardBudgetShrinker
import com.rickeal.liquidharness.core.agent.context.contextBudgetTokens
import com.rickeal.liquidharness.core.agent.engine.LlmEngine
import com.rickeal.liquidharness.core.agent.log.AgentLogStore
import com.rickeal.liquidharness.core.agent.policy.AgentPolicy
import com.rickeal.liquidharness.core.agent.tool.ToolRegistry
import com.rickeal.liquidharness.core.model.AgentEvent
import com.rickeal.liquidharness.core.model.Attachment
import com.rickeal.liquidharness.core.model.AttachmentKind
import com.rickeal.liquidharness.core.model.ChatMessage
import com.rickeal.liquidharness.core.model.EngineCapabilities
import com.rickeal.liquidharness.core.model.EngineErrorKind
import com.rickeal.liquidharness.core.model.FinishReason
import com.rickeal.liquidharness.core.model.GenerationEvent
import com.rickeal.liquidharness.core.model.GenerationRequest
import com.rickeal.liquidharness.core.model.RemoteEndpoint
import com.rickeal.liquidharness.core.model.Role
import com.rickeal.liquidharness.core.model.TokenEstimator
import com.rickeal.liquidharness.core.model.ToolCall
import com.rickeal.liquidharness.core.model.ToolResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W9-08：内核级 400 `CONTEXT_OVERFLOW` 自愈。
 *
 * 四条判据各钉一条边界：
 *  - A1 未吐正文 + 可压缩 ⇒ 强制压缩一次后重发，成功即正常返回（用户看不到失败）；
 *  - A2 压缩一条都丢不掉 ⇒ **不重发**（无意义重发必再 400），直接失败；
 *  - A3 已吐正文 ⇒ 叠加禁令优先，不重发；
 *  - A4 连续两次 400 ⇒ 自愈每 run 只许一次，第二次落成失败（不许无限重发）。
 *
 * 用 `FakeEngine` 脚本化事件序列；`ContextBudget(summarizerFactory = null)` 关掉 L2 摘要
 * —— 摘要会额外调一次引擎，把 `generateCount` 与「请求条数」的判据污染成两件事。
 */
class GenerationRoundOverflowRecoveryTest {

    /** 记录每次请求的引擎（`FakeEngine` 只留最后一次，A1 要比两次的字符量）。 */
    private class RecordingEngine(scripts: List<List<GenerationEvent>>) : LlmEngine {
        private val delegate = FakeEngine(scripts = scripts)

        val requests = mutableListOf<GenerationRequest>()
        val generateCount: Int get() = delegate.generateCount

        override val endpointId: String get() = delegate.endpointId

        override suspend fun capabilities(): EngineCapabilities = delegate.capabilities()

        override fun generate(request: GenerationRequest): Flow<GenerationEvent> {
            requests += request
            return delegate.generate(request)
        }

        override suspend fun stop() = delegate.stop()
    }

    /** provider 判定的语义超窗：`retryable = false`（引擎侧已明写不重试）。 */
    private fun overflow() = GenerationEvent.Failed(
        kind = EngineErrorKind.CONTEXT_OVERFLOW,
        message = "maximum context length exceeded",
        retryable = false,
        evidenceTag = "frame:context_length_exceeded",
    )

    /** 12 条 × 5k 字符 ≈ 15k token：低于软预算 20 928（首轮不预压缩），高于强制目标。 */
    private fun longHistory(): List<ChatMessage> = (0 until 12).map { index ->
        ChatMessage(
            role = if (index % 2 == 0) Role.USER else Role.MODEL,
            text = "m" + index + " " + "x".repeat(5_000),
        )
    }

    /** 6 条 × 4k 字符 ≈ 6k token：**远低于**软预算 20 928（W5-02 形态：估算不超、实际超）。 */
    private fun shortHistory(): List<ChatMessage> = (0 until 6).map { index ->
        ChatMessage(
            role = if (index % 2 == 0) Role.USER else Role.MODEL,
            text = "s" + index + " " + "x".repeat(4_000),
        )
    }

    /**
     * 单轮 + 3 个大工具结果（`[MODEL(calls), TOOL(results)]`）：压缩器的安全切点会一路回溯到
     * 下标 0（首条不是 TOOL ⇒ 返回 0）⇒ 保留区 = 全部 ⇒ **无损放弃**。
     * 这正是 400 超窗最常见的形态，也是缺口 B 的触发条件（换维度原地收缩）。
     */
    private fun toolHeavyHistory(): List<ChatMessage> = listOf(
        ChatMessage(
            role = Role.MODEL,
            toolCalls = listOf(
                ToolCall(id = "c1", name = "file_read", argumentsJson = "{}"),
                ToolCall(id = "c2", name = "file_read", argumentsJson = "{}"),
                ToolCall(id = "c3", name = "file_read", argumentsJson = "{}"),
            ),
        ),
        ChatMessage(
            role = Role.TOOL,
            toolResults = listOf(
                ToolResult(callId = "c1", name = "file_read", output = "a".repeat(8_000)),
                ToolResult(callId = "c2", name = "file_read", output = "b".repeat(8_000)),
                ToolResult(callId = "c3", name = "file_read", output = "c".repeat(8_000)),
            ),
        ),
    )

    private val endpoint = RemoteEndpoint(id = "ep-1", name = "fake")

    private fun context(
        engine: LlmEngine,
        events: MutableList<AgentEvent>,
        history: List<ChatMessage> = emptyList(),
        userInput: String = "hello",
    ): TurnContext {
        val request = AgentRequest(
            endpoint = endpoint,
            history = history,
            userInput = userInput,
        )
        return TurnContext(
            request = request,
            policy = AgentPolicy(),
            engine = engine,
            tools = ToolRegistry(),
            state = RunState.forRequest(request),
            emit = { events += it },
        )
    }

    private fun round(): GenerationRound =
        GenerationRound(backoff = {}, budget = ContextBudget(summarizerFactory = null))

    /** 请求字符量：与生产进度判据同源（promptChars = 文本+工具正文+图片当量，不只 `text`）。 */
    private fun requestChars(request: GenerationRequest): Int =
        HardBudgetShrinker.promptChars(request.messages)

    @Test
    fun overflowWithoutOutputCompressesAndResendsOnce() {
        AgentLogStore.clear()
        val events = mutableListOf<AgentEvent>()
        val engine = RecordingEngine(
            listOf(listOf(overflow()), FakeEngine.textOnly("ok"))
        )
        val ctx = context(engine, events, history = longHistory())

        val outcome = runBlocking { round().run(ctx, "sys") }

        assertEquals(RoundOutcome.TextOnly(FinishReason.STOP), outcome)
        assertEquals("自愈必须恰好重发一次", 2, engine.generateCount)
        assertEquals(2, engine.requests.size)
        val first = requestChars(engine.requests[0])
        val second = requestChars(engine.requests[1])
        assertTrue("第二次请求必须明显更小: $first -> $second", second < first * 3 / 4)
        assertTrue(
            "重发前必须 emit Retrying: $events",
            events.any { it is AgentEvent.Retrying && it.reason == "context overflow: compressed" },
        )
        assertTrue("自愈成功不得对用户可见失败", events.none { it is AgentEvent.Failed })
        assertTrue(
            "强制压缩必须留下可机读账行",
            AgentLogStore.recent().any {
                it.level == AgentLogStore.Level.WARN && it.message.contains("overflow_forced_compress")
            },
        )
    }

    @Test
    fun uncompressibleHistoryIsNotResent() {
        AgentLogStore.clear()
        val events = mutableListOf<AgentEvent>()
        val engine = RecordingEngine(
            listOf(listOf(overflow()), FakeEngine.textOnly("must not be used"))
        )
        // 单条不可切的 USER 消息：压缩器连「保留最新一条」都装不下 ⇒ 无损放弃。
        val ctx = context(
            engine,
            events,
            history = listOf(ChatMessage(role = Role.USER, text = "y".repeat(70_000))),
            userInput = "",
        )

        val outcome = runBlocking { round().run(ctx, "sys") }

        assertEquals(RoundOutcome.Terminated, outcome)
        assertEquals("压缩无收益时不许重发", 1, engine.generateCount)
        assertEquals(1, events.filterIsInstance<AgentEvent.Failed>().size)
        assertTrue("不重发就不得有 Retrying", events.none { it is AgentEvent.Retrying })
        assertTrue(
            "独立摘要必须可机读（不与 engine:give-up 混淆）",
            AgentLogStore.recent().any {
                it.message.contains("run failed: context overflow not compressible")
            },
        )
    }

    @Test
    fun overflowAfterPartialOutputIsNotRetried() {
        AgentLogStore.clear()
        val events = mutableListOf<AgentEvent>()
        val engine = RecordingEngine(
            listOf(
                listOf(GenerationEvent.TextDelta("partial"), overflow()),
                FakeEngine.textOnly("must not be used"),
            )
        )
        val ctx = context(engine, events, history = longHistory())

        val outcome = runBlocking { round().run(ctx, "sys") }

        assertEquals(RoundOutcome.Terminated, outcome)
        assertEquals("已吐正文 ⇒ 叠加禁令优先，不重发", 1, engine.generateCount)
        assertEquals(1, events.filterIsInstance<AgentEvent.Failed>().size)
        assertTrue(events.none { it is AgentEvent.Retrying })
    }

    @Test
    fun overflowFarBelowBudgetStillCompressesAndResends() {
        AgentLogStore.clear()
        val events = mutableListOf<AgentEvent>()
        val engine = RecordingEngine(
            listOf(listOf(overflow()), FakeEngine.textOnly("ok"))
        )
        val ctx = context(engine, events, history = shortHistory())

        val outcome = runBlocking { round().run(ctx, "sys") }

        assertEquals(RoundOutcome.TextOnly(FinishReason.STOP), outcome)
        assertEquals(2, engine.generateCount)
        val first = requestChars(engine.requests[0])
        val second = requestChars(engine.requests[1])
        assertTrue("估算远低于软预算时也必须丢得掉: $first -> $second", second < first)
        assertTrue(events.none { it is AgentEvent.Failed })
    }

    @Test
    fun secondOverflowFailsInsteadOfLooping() {
        AgentLogStore.clear()
        val events = mutableListOf<AgentEvent>()
        val engine = RecordingEngine(
            listOf(listOf(overflow()), listOf(overflow()), FakeEngine.textOnly("must not be used"))
        )
        val ctx = context(engine, events, history = longHistory())

        val outcome = runBlocking { round().run(ctx, "sys") }

        assertEquals(RoundOutcome.Terminated, outcome)
        assertEquals("自愈只许一次：第二次 400 必须落成失败", 2, engine.generateCount)
        assertEquals(1, events.filterIsInstance<AgentEvent.Failed>().size)
        assertEquals(1, events.filterIsInstance<AgentEvent.Retrying>().size)
    }

    /**
     * 缺口 A：`overflow_forced_compress` 账行的 `target=` 必须是**真正传给压缩器**的
     * `forcedBudget`（`min(messageBudget, estimated) × 0.6`），不是软预算 `messageBudget`。
     * 打错字段的后果是排障时按「压到 20928 却没压够」误判，而实际目标是 9k 量级。
     */
    @Test
    fun forcedCompressLogTargetIsTheForcedBudgetNotTheSoftBudget() {
        AgentLogStore.clear()
        val events = mutableListOf<AgentEvent>()
        val engine = RecordingEngine(listOf(listOf(overflow()), FakeEngine.textOnly("ok")))
        val ctx = context(engine, events, history = longHistory())

        val outcome = runBlocking { round().run(ctx, "sys") }

        assertEquals(RoundOutcome.TextOnly(FinishReason.STOP), outcome)
        val line = AgentLogStore.recent().firstOrNull {
            it.level == AgentLogStore.Level.WARN && it.message.contains("overflow_forced_compress")
        }
        assertTrue("强制压缩必须留下账行（vacuous 自检）", line != null)
        val target = Regex("target=(\\d+)").find(line!!.message)?.groupValues?.get(1)?.toInt()
        assertTrue("账行必须带 target= 数值", target != null)
        // 首轮未压缩 ⇒ 请求 0 就是估算所依据的那份 `full`（锚点为 0，工具面为空）。
        val messageBudget = contextBudgetTokens(endpoint, AgentPolicy())
        val estimated = TokenEstimator.estimateMessages(engine.requests[0].messages)
        val forced = (minOf(messageBudget, estimated) * 0.6f).toInt().coerceAtLeast(1)
        assertEquals("target 必须是 forcedBudget", forced, target)
        assertTrue("target 不得等于软预算: $target vs $messageBudget", target != messageBudget)
    }

    /**
     * 缺口 B + W95（外审 P1-2）：单轮 + 一大批工具 ⇒ 压缩器无损放弃后，**必须换维度原地收缩并重发**。
     * 只断言「没超字符」无法区分「没超」与「没检查」，所以同时钉住 `shrunk=` 账行与
     * 「第二次请求字符量真的变小了」。
     *
     * system 取 40k 字符（大于 24k 的工作副本）——这是 `forcedCap` 量纲错误的判别形态：
     * 旧式 `0.6 × (system + body)` 会大于 body 本身 ⇒ `shrinkToCharCap` 直接 no-op ⇒
     * `shrunk=0` ⇒ 不重发（本用例会红）。W95 减去 system 份额后才砍得动；断言仍是行为级
     * （两次请求 + shrunk 账行），不新增 @Test（998 对账）。
     */
    @Test
    fun inPlaceShrinkResendsWhenNoMessageCanBeDropped() {
        AgentLogStore.clear()
        val events = mutableListOf<AgentEvent>()
        val engine = RecordingEngine(listOf(listOf(overflow()), FakeEngine.textOnly("ok")))
        val ctx = context(engine, events, history = toolHeavyHistory(), userInput = "")
        val largeSystem = "s".repeat(40_000)

        val outcome = runBlocking { round().run(ctx, largeSystem) }

        assertEquals(RoundOutcome.TextOnly(FinishReason.STOP), outcome)
        assertEquals("原地收缩也是真动作 ⇒ 必须重发一次", 2, engine.generateCount)
        val first = requestChars(engine.requests[0])
        val second = requestChars(engine.requests[1])
        assertTrue("第二次请求必须明显更小: $first -> $second", second < first)
        assertTrue(
            "原地收缩必须留下可机读账行（含 shrunk= 与 chars=）",
            AgentLogStore.recent().any {
                it.level == AgentLogStore.Level.WARN &&
                    it.message.contains("overflow_shrink_inplace") &&
                    it.message.contains("shrunk=") &&
                    it.message.contains("chars=")
            },
        )
        assertTrue("自愈成功不得对用户可见失败", events.none { it is AgentEvent.Failed })

        // W96（报告①P1-1）：compress 侧 char_budget 必须是整请求口径（0.6×含 system 的 full），
        // 不能与 shrinker 共用减掉 system 的 forcedCap——system=40k 时后者塌成 1，本断言必红。
        // 与上面「重发一次」的 shrinker 行为断言互补，各钉一条消费者路径。
        val compressLine = AgentLogStore.recent().firstOrNull {
            it.message.contains("context compressed:") && it.message.contains("char_budget=")
        }
        assertTrue("compress 侧必须留下 char_budget 账行（vacuous 自检）", compressLine != null)
        val charBudget = Regex("char_budget=(\\d+)").find(compressLine!!.message)?.groupValues?.get(1)?.toInt()
        assertTrue("账行必须带 char_budget= 数值", charBudget != null)
        assertTrue(
            "char_budget 必须是整请求口径（≈0.6×含 40k system 的 full，>30000），不是 body 口径的 1: $charBudget",
            charBudget!! > 30_000,
        )

        // W96（报告③P2-4）：纯图片消息被压缩丢弃后仍须重发。压缩只丢最老那条纯图片 USER 消息
        // （text 空 ⇒ calibrationChars 不变；图片当量 4096 ⇒ promptChars 变小）。旧判据
        // calibrationChars 会判「无进展」不重发 ⇒ 本子场景必红；不新增 @Test（保 998）。
        val image = Attachment(kind = AttachmentKind.IMAGE, mimeType = "image/png", base64 = "aGk")
        val imageHistory = listOf(
            ChatMessage(role = Role.USER, text = "", attachments = listOf(image)),
            ChatMessage(role = Role.MODEL, text = "x".repeat(20_000)),
        )
        val imageEvents = mutableListOf<AgentEvent>()
        val imageEngine = RecordingEngine(listOf(listOf(overflow()), FakeEngine.textOnly("ok")))
        val imageCtx = context(imageEngine, imageEvents, history = imageHistory, userInput = "")
        val imageOutcome = runBlocking { round().run(imageCtx, "sys") }
        assertEquals("纯图片被压缩丢弃后仍须重发", RoundOutcome.TextOnly(FinishReason.STOP), imageOutcome)
        assertEquals("图片场景必须恰好重发一次", 2, imageEngine.generateCount)
        assertTrue("图片场景重发前必须 emit Retrying", imageEvents.any { it is AgentEvent.Retrying })
        assertTrue(
            "第二次请求必须丢掉图片当量: ${requestChars(imageEngine.requests[0])} -> ${requestChars(imageEngine.requests[1])}",
            requestChars(imageEngine.requests[1]) < requestChars(imageEngine.requests[0]),
        )
    }

    /**
     * 缺口 C：连续两次 400 ⇒ 第二次必须落**第三态**摘要
     * （`context overflow persisted after forced compress`），不许落回 `result.digest`（通常 null）
     * 而让用户看到一次「普通失败」、日志里没有任何「自愈已试过」的痕迹。
     */
    @Test
    fun secondOverflowReportsPersistedDigest() {
        AgentLogStore.clear()
        val events = mutableListOf<AgentEvent>()
        val engine = RecordingEngine(
            listOf(listOf(overflow()), listOf(overflow()), FakeEngine.textOnly("must not be used"))
        )
        val ctx = context(engine, events, history = longHistory())

        val outcome = runBlocking { round().run(ctx, "sys") }

        assertEquals(RoundOutcome.Terminated, outcome)
        assertEquals("自愈只许一次", 2, engine.generateCount)
        assertTrue(
            "第二次 400 必须落第三态摘要",
            AgentLogStore.recent().any {
                it.message.contains("context overflow persisted after forced compress")
            },
        )
        assertTrue(
            "三态互斥：本 run 已自愈过 ⇒ 不得再报 not compressible",
            AgentLogStore.recent().none {
                it.message.contains("run failed: context overflow not compressible")
            },
        )
    }
}
