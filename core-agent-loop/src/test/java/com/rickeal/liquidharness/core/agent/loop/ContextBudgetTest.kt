package com.rickeal.liquidharness.core.agent.loop

import com.rickeal.liquidharness.core.agent.AgentRequest
import com.rickeal.liquidharness.core.agent.context.ContextSummarizer
import com.rickeal.liquidharness.core.agent.context.LayeredContextCompressor
import com.rickeal.liquidharness.core.agent.context.PrefixSegmentKind
import com.rickeal.liquidharness.core.agent.context.SummaryResult
import com.rickeal.liquidharness.core.agent.context.contextBudgetTokens
import com.rickeal.liquidharness.core.agent.log.AgentLogStore
import com.rickeal.liquidharness.core.agent.policy.AgentPolicy
import com.rickeal.liquidharness.core.model.AgentEvent
import com.rickeal.liquidharness.core.model.ChatMessage
import com.rickeal.liquidharness.core.model.FinishReason
import com.rickeal.liquidharness.core.model.GenerationEvent
import com.rickeal.liquidharness.core.model.RemoteEndpoint
import com.rickeal.liquidharness.core.model.Role
import com.rickeal.liquidharness.core.model.TokenEstimator
import com.rickeal.liquidharness.core.model.ToolCall
import com.rickeal.liquidharness.core.model.ToolParamType
import com.rickeal.liquidharness.core.model.ToolParameter
import com.rickeal.liquidharness.core.model.ToolResult
import com.rickeal.liquidharness.core.model.UsageRecord
import java.security.MessageDigest
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * 上下文预算单测：**system 必须计入预算**（外审点名的系统性低估）+
 * **压缩后 system 逐字节不变**（prompt cache 的硬前提）。
 *
 * 场景是按数字搭出来的，改阈值前先算一遍：
 * window = min(16_000, 32_000) = 16_000；usable = 16_000 - 2_000 = 14_000；
 * budget = 14_000 × 0.75 = **10_500** token。
 * system 32_000 个 ASCII 字符 ≈ 8_000 token；4 条历史各 4_000 字符 ≈ 4_000 token。
 */
class ContextBudgetTest {

    @Test
    fun toolSpecsAreSnapshottedForTheWholeRun() {
        val ctx = testContext(mutableListOf(), registered = listOf(FakeTool(fakeSpec(name = "first"))))
        val budget = ContextBudget()

        val before = budget.toolSpecsFor(ctx)
        ctx.tools.register(FakeTool(fakeSpec(name = "second")))
        val after = budget.toolSpecsFor(ctx)

        assertEquals(listOf("first"), before.map { it.name })
        assertEquals(listOf("first"), after.map { it.name })
    }

    private val endpoint = RemoteEndpoint(id = "ep-budget", name = "budget", contextLength = 16_000, maxOutputTokens = 2_000)
    private val policy = AgentPolicy()

    /** 交替角色：相邻同角色会被 `sanitizeForProvider` 合并，那样就数不清「丢了几条」。 */
    private fun body(): List<ChatMessage> = listOf(
        ChatMessage(id = "m1", role = Role.USER, text = "a".repeat(4_000)),
        ChatMessage(id = "m2", role = Role.MODEL, text = "b".repeat(4_000)),
        ChatMessage(id = "m3", role = Role.USER, text = "c".repeat(4_000)),
        ChatMessage(id = "m4", role = Role.MODEL, text = "d".repeat(4_000)),
    )

    private fun context(messages: List<ChatMessage>): TurnContext = testContext(
        events = mutableListOf<AgentEvent>(),
        request = AgentRequest(endpoint = endpoint),
        state = RunState(messages),
    )

    @Test
    fun systemTokensAreCountedInTheBudget() {
        val messages = body()
        val systemText = "s".repeat(32_000)
        val budget = contextBudgetTokens(endpoint, policy)
        // 只算 working 时**不超预算** —— 这正是被外审点名的低估形态：
        // 不含 system 的判断会直接放行，而真实请求（system + working）已经超窗。
        assertTrue(TokenEstimator.estimateMessages(messages) <= budget)
        assertTrue(TokenEstimator.estimateMessages(messages) + TokenEstimator.estimate(systemText) > budget)

        val ctx = context(messages)
        val prepared = runBlocking { ContextBudget().prepare(ctx, systemText) }

        // 含 system 的判断触发了压缩：历史真的被改写了，且不是全丢（保留最近若干条）。
        assertTrue(ctx.state.working().size < messages.size)
        assertTrue(ctx.state.working().isNotEmpty())
        assertTrue(prepared.count { it.role != Role.SYSTEM } < messages.size)
    }

    @Test
    fun compressionLeavesSystemBytesUntouched() {
        val systemText = "s".repeat(32_000)
        val ctx = context(body())

        val prepared = runBlocking { ContextBudget().prepare(ctx, systemText) }

        val system = prepared.first { it.role == Role.SYSTEM }
        assertEquals(sha256(systemText), sha256(system.text))
        assertEquals("sys:" + ctx.state.runId, system.id)
        // 压缩只动历史：system 仍在最前。
        assertEquals(Role.SYSTEM, prepared.first().role)
    }

    @Test
    fun withinBudgetKeepsEveryMessage() {
        val messages = body()
        val ctx = context(messages)

        val prepared = runBlocking { ContextBudget().prepare(ctx, "short system") }

        assertEquals(messages.size, ctx.state.working().size)
        assertEquals(messages.size + 1, prepared.size)
    }

    private fun sha256(text: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    // ── W4：分段前缀指纹 ────────────────────────────────────────────────────

    /**
     * 200 个 ASCII 字符 = 50 token，+4 协议开销 = 54 token/条。
     *
     * W11：正文**尾部带 id**，长度仍恒为 200 ⇒ token 预算不变，但每条内容真的不同。
     * 原来所有行都是 `"x".repeat(200)`，`compressionInvalidatesThePrefixOnlyOnce`
     * 断言「压缩后前缀变了」其实只靠 `message.id` 抖动通过；`renderHistoryHead` 去掉
     * 不进 wire 的 `message.id` 后该断言立刻恒假（⛔vacuous）。判据必须靠**真正进
     * 请求体的字节**变化来行使，不能靠 id 假漂移。
     */
    private fun line(id: String, role: Role): ChatMessage =
        ChatMessage(id = id, role = role, text = "x".repeat(200 - id.length) + id)

    /** 交替角色：相邻同角色会被 `sanitizeForProvider` 合并，那样就数不清「丢了几条」。 */
    private fun history(count: Int): List<ChatMessage> =
        (0 until count).map { line("m$it", if (it % 2 == 0) Role.USER else Role.MODEL) }

    /** 判据 A3：同 run 内追加一条工具结果后，前缀指纹逐字节不变。 */
    @Test
    fun fingerprintIsStableWhenOnlyTheTailGrows() {
        val ctx = context(history(6))
        val budget = ContextBudget()

        val first = runBlocking { budget.prepare(ctx, "sys") }
        assertTrue(first.isNotEmpty())
        val before = budget.lastPrefixFingerprint
        assertTrue(before != null, "fingerprint must be computed, not null (vacuous)")

        ctx.state.appendMessage(
            ChatMessage(id = "call", role = Role.MODEL, toolCalls = listOf(ToolCall(id = "c1", name = "file_read", argumentsJson = "{}")))
        )
        ctx.state.appendMessage(
            ChatMessage(id = "result", role = Role.TOOL, toolResults = listOf(ToolResult(callId = "c1", name = "file_read", output = "ok")))
        )
        runBlocking { budget.prepare(ctx, "sys") }

        val after = budget.lastPrefixFingerprint
        assertEquals(before.combined, after?.combined)
    }

    /** 判据 A4：run 内工具面变化**不可见**（快照语义）。 */
    @Test
    fun toolSchemaSegmentIgnoresRegistryChangesWithinRun() {
        val tool = FakeTool(spec = fakeSpec(name = "calculator"))
        val ctx = testContext(
            events = mutableListOf<AgentEvent>(),
            registered = listOf(tool),
            request = AgentRequest(endpoint = endpoint),
            state = RunState(history(4)),
        )
        val budget = ContextBudget()

        runBlocking { budget.prepare(ctx, "sys") }
        val before = budget.lastPrefixFingerprint?.perSegment?.get(PrefixSegmentKind.TOOLS_SCHEMA)
        assertTrue(before != null, "TOOLS_SCHEMA segment must be present")

        ctx.tools.unregister("calculator")
        runBlocking { budget.prepare(ctx, "sys") }
        val after = budget.lastPrefixFingerprint?.perSegment?.get(PrefixSegmentKind.TOOLS_SCHEMA)

        assertEquals(before, after)
    }

    /**
     * W114·D2 必红判据：run 内**非 HISTORY** 前缀段（SYSTEM / SKILLS / TOOLS_SCHEMA）一旦变化，
     * `prepare` 必须以 [PrefixDriftException] 显式失败，不再只打 WARN。
     * 构造：同 run 内换 systemText（生产侧 `TurnLoop.systemTextFor` 每 run 缓存 + 工具面快照 +
     * request 不可变 ⇒ 正常路径不可能发生，发生即不变量已被破坏）。
     * 注入「改回只打日志不抛」⇒ 本用例 RED。
     */
    @Test
    fun prefixDriftWithinRunFailsLoudly() {
        val ctx = context(history(4))
        val budget = ContextBudget()
        AgentLogStore.clear()

        val error = runBlocking {
            budget.prepare(ctx, "first system")
            try {
                budget.prepare(ctx, "second system")
                null
            } catch (e: PrefixDriftException) {
                e
            }
        }

        assertTrue(error != null, "prefix drift must fail loudly, not just warn")
        assertTrue(
            error.message.orEmpty().contains("SYSTEM"),
            "exception must name the drifted segment: " + error.message,
        )
    }

    /**
     * W114·D2 判据的另一面：**只有 HISTORY 段变化**（正常追加 / 压缩改写头部）必须照常放行，
     * 且仍走 WARN 账行 —— 断言不得误伤合法的尾部增长（判据 A3/A5 的反向保护）。
     */
    @Test
    fun historyOnlyChangeStillWarnsAndDoesNotFail() {
        val ctx = context(history(6))
        val budget = ContextBudget()
        AgentLogStore.clear()

        runBlocking { budget.prepare(ctx, "sys") }
        // 条数不变、改写首条内容 ⇒ HISTORY 段变，非 HISTORY 段逐字节不变。
        ctx.state.replaceWorking(
            listOf(ChatMessage(id = "m0", role = Role.USER, text = "changed head")) + history(6).drop(1)
        )
        runBlocking { budget.prepare(ctx, "sys") }

        val warns = AgentLogStore.recent().filter { it.level == AgentLogStore.Level.WARN }
        assertTrue(
            warns.any { it.message.contains("prefix changed") && it.message.contains("HISTORY") },
            AgentLogStore.recent().joinToString("\n") { it.level.name + " " + it.message },
        )
    }

    /** 判据 A5：压缩一次只失效一次（压缩轮与下一轮的指纹相同，且与压缩前不同）。 */
    @Test
    fun compressionInvalidatesThePrefixOnlyOnce() {
        val narrow = RemoteEndpoint(id = "ep-narrow", name = "narrow", contextLength = 8_000, maxOutputTokens = 2_000)
        val ctx = testContext(
            events = mutableListOf<AgentEvent>(),
            request = AgentRequest(endpoint = narrow),
            state = RunState(history(20)),
        )
        val budget = ContextBudget()
        val system = "s".repeat(400)

        // 第 1 轮：20 条 × 54 = 1080 ≤ 4500，不压缩。
        runBlocking { budget.prepare(ctx, system) }
        val round1 = budget.lastPrefixFingerprint?.combined

        // 第 2 轮：追加 90 条 ⇒ 5940 > 4500，触发压缩（保留区头部换人）。
        for (index in 20 until 110) ctx.state.appendMessage(line("m$index", if (index % 2 == 0) Role.USER else Role.MODEL))
        runBlocking { budget.prepare(ctx, system) }
        val round2 = budget.lastPrefixFingerprint?.combined
        assertTrue(ctx.state.working().size < 110, "compression must have happened")

        // 第 3 轮：再追加一条 ⇒ 2754 ≤ 4500，不压缩，指纹必须与第 2 轮相同。
        ctx.state.appendMessage(line("m110", Role.USER))
        runBlocking { budget.prepare(ctx, system) }
        val round3 = budget.lastPrefixFingerprint?.combined

        assertNotEquals(round1, round2)
        assertEquals(round2, round3)
    }

    /** 判据 A6②：工具声明计入预算 —— 历史没超、加上工具就超 ⇒ 必须压缩。 */
    @Test
    fun toolSpecsCountTowardsTheBudget() {
        val hugeTool = FakeTool(spec = fakeSpec(name = "bulk").copy(description = "d".repeat(40_000)))
        val ctx = testContext(
            events = mutableListOf<AgentEvent>(),
            registered = listOf(hugeTool),
            request = AgentRequest(endpoint = endpoint),
            state = RunState(listOf(
                ChatMessage(id = "a", role = Role.USER, text = "x".repeat(4_000)),
                ChatMessage(id = "b", role = Role.MODEL, text = "y".repeat(4_000)),
                ChatMessage(id = "c", role = Role.USER, text = "z".repeat(4_000)),
            )),
        )
        val budgetTokens = contextBudgetTokens(endpoint, policy)
        // 只有历史时不超预算（现役实现会直接放行）；加上工具声明后必须超。
        assertTrue(TokenEstimator.estimateMessages(ctx.state.working()) <= budgetTokens)
        assertTrue(TokenEstimator.estimateToolSpecs(ctx.tools.specs()) > budgetTokens - TokenEstimator.estimateMessages(ctx.state.working()))

        runBlocking { ContextBudget().prepare(ctx, "sys") }

        assertTrue(ctx.state.working().size < 3, "tool tokens must push the history over the budget")
    }

    /** 判据 A6③（回归钉）：工具面为空时估算值与改动前**逐值相同**。 */
    @Test
    fun emptyToolSpecsKeepTheEstimateIdentical() {
        val ctx = context(history(4))
        AgentLogStore.clear()

        val prepared = runBlocking { ContextBudget().prepare(ctx, "sys") }
        val expected = TokenEstimator.estimateMessages(prepared)

        assertTrue(
            AgentLogStore.recent().any { it.message.contains("prompt=" + expected) },
            AgentLogStore.recent().joinToString("\n") { it.message },
        )
    }

    /**
     * 判据 B（接线证明）：装了摘要器时，被 L1 丢掉的那段必须变成**一条摘要消息**，而不是凭空消失。
     *
     * ## 为什么这条必须存在
     *
     * `LayeredContextCompressor` 有自己的 9 条单测，但它们全部直接构造它 ——
     * 即使 `ContextBudget` 根本没把摘要器接进去，那 9 条也照样全绿。
     * 「组件有测试」与「组件被使用」是两件事，这条钉的是后者。
     *
     * 场景：system 8 000 token + 6 条历史 ≈ 6 000 token = 14 000 > budget 10 500
     * ⇒ 必须丢掉约 3 500 token，超过 `DEFAULT_SUMMARIZE_MIN_TOKENS`(2 000) ⇒ 触发 L2。
     */
    @Test
    fun layeredCompressionInsertsSummaryWhenSummarizerConfigured() {
        val messages = (1..6).map { index ->
            ChatMessage(
                id = "h$index",
                role = if (index % 2 == 1) Role.USER else Role.MODEL,
                text = "x".repeat(4_000),
            )
        }
        val systemText = "s".repeat(32_000)
        val ctx = context(messages)
        val budget = ContextBudget(summarizerFactory = { _, _, _ -> FixedSummarizer(SAMPLE_SUMMARY) })

        val prepared = runBlocking { budget.prepare(ctx, systemText) }

        assertTrue(
            prepared.any { LayeredContextCompressor.isSummaryMessage(it) },
            "summary message missing: " + prepared.map { it.id },
        )
        // 摘要进的是 body 首位，system 段必须逐字节不变（判据 B3）。
        assertEquals(systemText, prepared.first { it.role == Role.SYSTEM }.text)
        // 摘要消息不得被相邻同角色合并吞掉（判据 B10）。
        assertEquals(1, prepared.count { LayeredContextCompressor.isSummaryMessage(it) })
    }

    /** W192 探针 A：手动压缩摘要（尾部 SYSTEM）在自动压缩后必须保留且不被搬到前缀。 */
    @Test
    fun manualTailSummarySurvivesAutoCompression() {
        val summaryText = "[context summary] 12 earlier bubbles compressed. Conversation continues below."
        val summary = ChatMessage(id = "manual-summary", role = Role.SYSTEM, text = summaryText)
        val messages = body() + summary
        val ctx = context(messages)

        val prepared = runBlocking { ContextBudget().prepare(ctx, "s".repeat(32_000)) }

        assertEquals(summaryText, prepared.last().text, "tail manual summary must stay at the end")
        assertEquals(summaryText, ctx.state.working().last().text, "working copy keeps the summary")
        assertTrue(prepared.count { it.text == summaryText } == 1, "summary must not be duplicated or hoisted")
    }

    /** W192 探针 B：L1 恰丢 1 条 + L2 摘要 1 条（条数不变）时不得被旧 size 判据误杀。 */
    @Test
    fun l2SummarySurvivesWhenMessageCountIsUnchanged() {
        // 切点本身必须是 turn 边界（rest[1]=USER，TURN_ALIGNED 不再回溯到 0 ⇒ L1 恰丢 1 条）。
        val messages = listOf(
            ChatMessage(id = "m0", role = Role.MODEL, text = "x".repeat(8_800)),
            ChatMessage(id = "u1", role = Role.USER, text = "ok"),
        )
        val ctx = context(messages)
        val budget = ContextBudget(summarizerFactory = { _, _, _ -> FixedSummarizer(SAMPLE_SUMMARY) })

        val prepared = runBlocking { budget.prepare(ctx, "s".repeat(34_000)) }

        assertTrue(
            prepared.any { LayeredContextCompressor.isSummaryMessage(it) },
            "L2 summary missing (old size>= check kills it): " + prepared.map { it.id },
        )
        assertTrue(ctx.state.working().first().id.startsWith(LayeredContextCompressor.SUMMARY_ID_PREFIX))
        assertEquals("u1", ctx.state.working().last().id)
    }

    /** 固定返回一段合法结构化摘要的假实现：本测试只验证接线，不验证摘要质量。 */
    private class FixedSummarizer(private val text: String) : ContextSummarizer {
        override suspend fun summarize(messages: List<ChatMessage>, targetTokens: Int): SummaryResult =
            SummaryResult.Ok(text, TokenEstimator.estimate(text), 1L)
    }

    // ── W6：估算锚点 / 可机读计数 / 零消费开关 ──────────────────────────────

    /** 账本里最后一条 `prompt=` 估算值（这是「估算器看到了多少」的唯一可观测出口）。 */
    private fun lastPromptEstimate(): Int? {
        val line = AgentLogStore.recent().lastOrNull { it.message.contains("prompt=") }?.message
            ?: return null
        return Regex("""prompt=(\d+)""").find(line)?.groupValues?.get(1)?.toIntOrNull()
    }

    /**
     * T5：第 1 轮 provider 回报 `prompt_tokens = 33 800` ⇒ 第 2 轮的估算值必须 **≥ 33 800**。
     *
     * ## 为什么这条断言能证明锚点生效
     *
     * 第 2 轮的真实内容只有几百个字符（约 100 token）。**不用锚点**时估算必然是个三位数，
     * 与 33 800 差两个数量级；所以 `>= 33 800` 只可能来自「上次真值 + 其后增量」。
     *
     * ## 它**不能**证明什么（必须写清，否则下一个 agent 会以为 M1 已修）
     *
     * 锚点只修**静态部分**。W5-01 事故里被低估的那段增量（工具结果正文）仍然被低估，
     * 所以本用例绿不代表「32K 档不会再发出 33 800 token」—— 那条由
     * `PreStepBudgetTest` 的字符判据兜。两件事，别合并。
     */
    @Test
    fun promptEstimateUsesProviderTruthAsAnchor() {
        AgentLogStore.clear()
        val events = mutableListOf<AgentEvent>()
        val probe = FakeTool(
            spec = fakeSpec(
                name = "probe",
                parameters = listOf(ToolParameter("path", ToolParamType.STRING, "path", required = true)),
            ),
            behavior = { ToolResult(name = "probe", ok = true, output = "ok") },
        )
        val engine = FakeEngine(
            scripts = listOf(
                listOf(
                    GenerationEvent.ToolCallDelta(0, "c1", "probe", """{"path":"/a"}"""),
                    GenerationEvent.Finished(FinishReason.TOOL_CALLS),
                    // usage 在末帧单独到达，顺序与真实 adapter 一致。
                    GenerationEvent.Usage(prompt = 33_800, completion = 12, cachedPrompt = null),
                ),
                FakeEngine.textOnly("done"),
            ),
        )
        val request = AgentRequest(endpoint = endpoint)
        val ctx = testContext(
            events = events,
            registered = listOf(probe),
            engine = engine,
            request = request,
            state = RunState.forRequest(request),
        )

        val step = runBlocking { TurnLoop(generation = GenerationRound(backoff = {})).run(ctx) }

        assertEquals(Step.Done, step)
        assertEquals(2, engine.generateCount)
        val estimate = lastPromptEstimate()
        assertTrue(estimate != null, "estimate must be logged: " + AgentLogStore.recent().size)
        assertTrue(
            estimate!! >= 33_800,
            "estimate=" + estimate + " must be anchored on the provider truth 33800",
        )
    }

    /**
     * W196（F-B1）：锚点判超、启发式判没超 ⇒ **必须压缩**。
     *
     * 密实内容（代码 / JSON，实测 ≈2 字符/token）下 `TokenEstimator` 的 4 字符/token 低估一半：
     * 外层按「provider 真值 + 增量」判超软预算（10 500），内层 `WindowContextCompressor` /
     * `LayeredContextCompressor` 却按启发式判没超而提前返回 NONE ⇒ run 内软压缩对这类内容
     * 结构性不可达，只剩 L3 字符熔断。修法 = 把 L1 预算钳到内层自身读数之下。
     *
     * 场景：provider 回报 prompt = 25 000（> 软预算），锚点条数 = 本次请求条数（增量为 0）；
     * 历史 12 × 200 字符 ≈ 655 token（启发式远低于预算）。字符维不触发：`measured = 0`
     * ⇒ charCap = 14 000 × 1.8 = 25 200 ≫ 2 400。
     *
     * 必红变异：`softBudget` 改回 `messageBudget` ⇒ 内层提前返回 NONE ⇒ 历史一条不少、本用例红。
     */
    @Test
    fun anchorOverBudgetCompressesEvenWhenHeuristicDisagrees() {
        AgentLogStore.clear()
        val messages = history(12)
        val ctx = context(messages)
        ctx.state.recordReportedPrompt(prompt = 25_000, messageCount = messages.size + 1)

        runBlocking { ContextBudget().prepare(ctx, "short system") }

        assertTrue(
            ctx.state.working().size < messages.size,
            "history must shrink, kept=" + ctx.state.working().size,
        )
        assertTrue(ctx.state.working().isNotEmpty())
        assertTrue(
            AgentLogStore.recent().none { it.message.contains("compress_skipped=not_compressible") },
            AgentLogStore.recent().joinToString("\n") { it.message },
        )
    }

    /**
     * M2 可观测性：压缩器「无损放弃」必须留下**可机读**的计数。
     *
     * 旧文案 `context over budget but not compressible` 在 W5 排障时被误读成
     * 「没有压缩逻辑」，而它其实正是「压缩跑了、但没有可丢的东西」这条结论本身。
     * 判据是可 grep 的 token：`compress_skipped=not_compressible`。
     */
    @Test
    fun notCompressibleIsReportedAsAMachineReadableCounter() {
        AgentLogStore.clear()
        val narrow = RemoteEndpoint(id = "ep-narrow", contextLength = 8_000, maxOutputTokens = 2_000)
        // 单轮形态 [USER, MODEL(calls), TOOL]：安全切点只能落在 USER@0 ⇒ 保留区 = 全部。
        val singleTurn = listOf(
            ChatMessage(id = "u", role = Role.USER, text = "x".repeat(4_000)),
            ChatMessage(
                id = "m",
                role = Role.MODEL,
                toolCalls = listOf(ToolCall(id = "c1", name = "f", argumentsJson = "{}")),
            ),
            ChatMessage(
                id = "t",
                role = Role.TOOL,
                toolResults = listOf(ToolResult(callId = "c1", name = "f", output = "y".repeat(16_000))),
            ),
        )
        val ctx = testContext(
            events = mutableListOf<AgentEvent>(),
            request = AgentRequest(endpoint = narrow),
            state = RunState(singleTurn),
        )

        runBlocking { ContextBudget().prepare(ctx, "s".repeat(2_000)) }

        assertTrue(
            AgentLogStore.recent().any { it.message.contains("compress_skipped=not_compressible") },
            AgentLogStore.recent().joinToString("\n") { it.message },
        )
        // 无损放弃 ⇒ 历史一条都不许被改写（这是它「无损」的含义）。
        assertEquals(singleTurn.size, ctx.state.working().size)
    }

    /**
     * M4：压缩总开关被关时必须留一行证据，**而且每次 prepare 都要留**。
     *
     * `compressContext` W6 已全链接线（设置页 → SettingsRepository → AppContainer →
     * AgentPolicy，台账 W6-01 已 CLOSED），不再是「声明了没消费者」。关掉后压缩会
     * 静默跳过，这行日志仍是排障时唯一的可见证据。
     *
     * 「每次」是主理人补的口径：只打一次的日志会让用户「关了开关又打开」或
     * 「长会话跑到第 8 轮」时看不出这一轮到底压没压。这里连续 prepare 两次断言两行。
     */
    @Test
    fun disabledCompressionLeavesATraceOnEveryPrepare() {
        AgentLogStore.clear()
        val ctx = testContext(
            events = mutableListOf<AgentEvent>(),
            request = AgentRequest(endpoint = endpoint),
            policy = AgentPolicy(compressContext = false),
            state = RunState(history(4)),
        )
        val budget = ContextBudget()

        runBlocking { budget.prepare(ctx, "sys") }
        runBlocking { budget.prepare(ctx, "sys") }

        val lines = AgentLogStore.recent().count { it.message.contains("compress=disabled_by_policy") }
        assertTrue(
            lines >= 2,
            "expected one line per prepare, got " + lines + ":\n" +
                AgentLogStore.recent().joinToString("\n") { it.message },
        )
    }

    // ── W41：cachedLabel 的 usage 观测口径（估算不得写成「没命中」） ──────────

    private fun lastCachedLabel(): String? {
        val line = AgentLogStore.recent().lastOrNull { it.message.contains(" cached=") }?.message
            ?: return null
        return Regex("""cached=(\S+)""").find(line)?.groupValues?.get(1)
    }

    /**
     * W41 P0-3 必红样本：估算兜底把 token 累加进 `promptTokens`，但 provider 从未回报 usage
     * ⇒ 发送前标签必须是 `n/a-usage`，不能输出 `0`（那等于把「没测」写成「MISS」）。
     * 注入「改回 `promptTokens > 0` 反推」⇒ 本用例立即 RED。
     */
    @Test
    fun estimatedUsageIsNeverReportedAsObserved() {
        val state = RunState(body())
        state.recordEstimatedPrompt(100)
        val ctx = testContext(
            events = mutableListOf<AgentEvent>(),
            request = AgentRequest(endpoint = endpoint),
            state = state,
        )
        AgentLogStore.clear()
        runBlocking { ContextBudget().prepare(ctx, "sys") }

        assertEquals(
            "n/a-usage",
            lastCachedLabel(),
            "估算值不得反推 usageObserved；日志=" +
                AgentLogStore.recent().joinToString("\n") { it.message },
        )
    }

    // ── W42（P0-2 订正）：cachedLabel 按 TurnLoop 真实顺序的链上必红 ──────────

    /**
     * W42 P0-2 主用例：**按 TurnLoop 生产顺序**（beginRound → prepare → recordUsage →
     * beginRound → prepare）断言四态可达性。
     *
     * W41 版本断言 `beginRound` 之后是 `n/a-usage`、并据此判「重置正确」—— 那正是
     * 生产链恒 `n/a-usage` 的缺陷本身（`TurnLoop.kt` 每轮先 `beginRound` 再
     * `generation.run`，发送前的 `cachedLabel` 读到的永远是刚清零的标志）。
     * 注入「把持久标志改回每轮重置」⇒ 第二轮断言立即 RED。
     */
    @Test
    fun cachedLabelFollowsRealUsagePerRound() {
        val state = RunState(body())
        val ctx = testContext(
            events = mutableListOf<AgentEvent>(),
            request = AgentRequest(endpoint = endpoint),
            state = state,
        )
        // 第一轮：beginRound → 发送（prepare）→ usage 到账。首条请求前没有任何观测 ⇒ n/a-usage。
        state.beginRound()
        AgentLogStore.clear()
        runBlocking { ContextBudget().prepare(ctx, "sys") }
        assertEquals(
            "n/a-usage",
            lastCachedLabel(),
            "首条请求前不得有观测态：" + AgentLogStore.recent().joinToString("\n") { it.message },
        )

        state.recordUsage(100, 20, 50)

        // 第二轮：beginRound → 发送。读到的是本 run 至今的累计观测态（HIT/MISS 四态可达）。
        // W43 口径订正：非「上一条请求」快照——标志与命中量都是 run 级累计，值带 (cumulative)。
        state.beginRound()
        AgentLogStore.clear()
        runBlocking { ContextBudget().prepare(ctx, "sys") }
        assertEquals(
            "50(cumulative)",
            lastCachedLabel(),
            "beginRound 之后发送前必须读到本 run 累计观测态（W41 版本在此恒 n/a-usage）：" +
                AgentLogStore.recent().joinToString("\n") { it.message },
        )

        // 第三轮同序复证：观测态跨轮保持，不因 beginRound 丢失。
        state.beginRound()
        AgentLogStore.clear()
        runBlocking { ContextBudget().prepare(ctx, "sys") }
        assertEquals("50(cumulative)", lastCachedLabel())
    }

    /** W42 P0-2 附带：估算兜底**不**置位持久标志——usage 到账前的估算轮仍 n/a-usage。 */
    @Test
    fun estimatedPromptDoesNotPoluteEverObservedAcrossRounds() {
        val state = RunState(body())
        state.beginRound()
        state.recordEstimatedPrompt(100)
        val ctx = testContext(
            events = mutableListOf<AgentEvent>(),
            request = AgentRequest(endpoint = endpoint),
            state = state,
        )
        state.beginRound()
        AgentLogStore.clear()
        runBlocking { ContextBudget().prepare(ctx, "sys") }
        assertEquals(
            "n/a-usage",
            lastCachedLabel(),
            "估算兜底跨轮不得置位观测标志：" + AgentLogStore.recent().joinToString("\n") { it.message },
        )
    }

    /** W42 P0-2 附带：报了 usage 但没报缓存字段 ⇒ `n/a-fields` 态在生产顺序可达。 */
    @Test
    fun usageWithoutCacheFieldsReachesNaFieldsInProductionOrder() {
        val state = RunState(body())
        state.beginRound()
        state.recordUsage(100, 20, null)
        val ctx = testContext(
            events = mutableListOf<AgentEvent>(),
            request = AgentRequest(endpoint = endpoint),
            state = state,
        )
        state.beginRound()
        AgentLogStore.clear()
        runBlocking { ContextBudget().prepare(ctx, "sys") }
        assertEquals(
            "n/a-fields",
            lastCachedLabel(),
            "报 usage 没报缓存字段必须是 n/a-fields：" + AgentLogStore.recent().joinToString("\n") { it.message },
        )
    }

    /**
     * W43（P1-3 口径收口）：先命中、后一轮报了 usage 但没报缓存字段 ⇒ 仍显示**累计**
     * 命中量，不退成 `n/a-fields`。
     *
     * 这是 run 级累计口径的直接后果：`cachedPromptTokens` 只在非 null 时累加、从不清零，
     * `usageEverObserved` 也是 run 级持久。审查草案假设 per-request 快照口径，要求此形态
     * 判 `n/a-fields`；W43 裁决不采纳——W42 刚建立累计口径且值带 `(cumulative)` 明示，
     * 改成快照会让四态语义反复横跳。本用例钉住累计口径：删 `(cumulative)` 后缀或把标志
     * 改成每轮重置 ⇒ RED。
     */
    @Test
    fun cachedLabelKeepsCumulativeWhenLaterRoundOmitsCacheFields() {
        val state = RunState(body())
        state.beginRound()
        state.recordUsage(100, 20, 50) // 首轮命中 50
        val ctx = testContext(
            events = mutableListOf<AgentEvent>(),
            request = AgentRequest(endpoint = endpoint),
            state = state,
        )
        state.beginRound()
        state.recordUsage(100, 20, null) // 次轮报 usage、缓存字段缺失 ⇒ 累计值不被覆盖
        AgentLogStore.clear()
        runBlocking { ContextBudget().prepare(ctx, "sys") }
        assertEquals(
            "50(cumulative)",
            lastCachedLabel(),
            "run 级累计口径下先命中后缺字段仍显示累计量，不退 n/a-fields：" +
                AgentLogStore.recent().joinToString("\n") { it.message },
        )
    }

    /**
     * W98 接线级用例（**补 W97 的空白**：旧版只测 `EngineBackedSummarizer` 构造参，
     * 绕过 `ContextBudget` 里真正的与运算点 ⇒ 把 `&&` 改成 `||` 时 998 条全绿 = 空转）。
     *
     * 构造：端点声明 true + 本 run **未**观测 usage ⇒ 必须恒冷且 `reason=usage_unobserved`。
     * 判别：把 `:112` 的 `&&` 改成 `||`、或删掉 `usageEverObserved` 判断 ⇒ 本用例必红。
     */
    @Test
    fun endpointDeclaredButUsageUnobservedStaysCold() {
        val endpointOn = RemoteEndpoint(
            id = "ep-cache",
            name = "cache",
            contextLength = 16_000,
            maxOutputTokens = 2_000,
            supportsImplicitPrefixCache = true,
        )
        val engine = FakeEngine(scripts = listOf(okSummaryScript()))
        val ctx = testContext(
            events = mutableListOf(),
            request = AgentRequest(endpoint = endpointOn),
            state = RunState(body()),
        )
        // 关键：不调用 state.recordUsage(...) ⇒ usageEverObserved 保持 false。
        // 捕获 ContextBudget 真正传出的 intent 码（不是测试自己写死），
        // 再交给真摘要器渲染账行 ⇒ 判据钉在 ContextBudget 的与运算点上。
        var captured: String? = null
        val budget = ContextBudget(summarizerFactory = { e, intent, _ ->
            captured = intent
            EngineBackedSummarizer(e, cacheIntent = intent)
        })
        AgentLogStore.clear()

        runBlocking { budget.prepare(ctx, "s".repeat(32_000)) }

        assertEquals(
            "cold:usage_unobserved",
            captured,
            "endpoint declared but usage unobserved must yield cold:usage_unobserved (got $captured)",
        )
        assertTrue(
            AgentLogStore.recent().any { it.message.contains("reason=usage_unobserved") },
            "usage-unobserved intent must render its own reason code: " +
                AgentLogStore.recent().joinToString("\n") { it.message },
        )
    }

    /**
     * W210（外审 B-P3-1）：**默认** summarizerFactory 的端到端接线判据 ——
     * 它必须把 `ctx.request.endpoint.modelId` / `.id` 与 `ctx.usageSink` 传给摘要器；
     * 删掉 `modelId=` / `endpointId=` / `usageSink=` 任一行本用例必红。
     */
    @Test
    fun defaultSummarizerFactoryBindsEndpointModelAndSink() {
        val ep = RemoteEndpoint(
            id = "ep-usage",
            name = "usage budget",
            modelId = "m-usage",
            contextLength = 16_000,
            maxOutputTokens = 2_000,
        )
        val script = listOf(
            GenerationEvent.Usage(prompt = 130, completion = 20, cachedPrompt = null),
        ) + okSummaryScript()
        val engine = FakeEngine(scripts = listOf(script))
        val records = mutableListOf<UsageRecord>()
        val ctx = testContext(
            events = mutableListOf(),
            engine = engine,
            request = AgentRequest(endpoint = ep),
            state = RunState(body()),
            usageSink = { records += it },
        )

        runBlocking { ContextBudget().prepare(ctx, "s".repeat(32_000)) }

        val r = records.single()
        assertEquals("m-usage", r.modelId, "默认工厂必须透传 endpoint.modelId")
        assertEquals("ep-usage", r.endpointId, "默认工厂必须透传 endpoint.id")
        assertTrue(r.l2)
    }

    /** 摘要成功脚本（与 EngineBackedSummarizerTest 同形，本类不共享其私有夹具）。 */
    private fun okSummaryScript(): List<GenerationEvent> = listOf(
        GenerationEvent.TextDelta("[CONTEXT SUMMARY]\n"),
        GenerationEvent.TextDelta("GOAL: keep it\n"),
        GenerationEvent.Finished(FinishReason.STOP),
    )

    private companion object {
        /**
         * 首行必须是段头 `[CONTEXT SUMMARY]`，否则 `parseStructuredSummary` 直接 `Rejected("no-header")`。
         * 这条不是测试的怪癖：它保证「模型自由发挥的散文」不会被当成摘要塞进历史。
         */
        const val SAMPLE_SUMMARY: String =
            "[CONTEXT SUMMARY]\n" +
                "GOAL: keep the conversation context\n" +
                "FACTS: the user asked about budget accounting\n" +
                "DECISIONS: compression drops the oldest turns\n" +
                "DONE: counted system tokens in the budget"
    }
}

