package com.rickeal.liquidharness.core.agent.loop

import com.rickeal.liquidharness.core.agent.context.HardBudgetShrinker
import com.rickeal.liquidharness.core.agent.log.AgentLogStore
import com.rickeal.liquidharness.core.model.AgentEvent
import com.rickeal.liquidharness.core.model.ChatMessage
import com.rickeal.liquidharness.core.model.EngineErrorKind
import com.rickeal.liquidharness.core.model.FinishReason
import com.rickeal.liquidharness.core.model.GenerationEvent
import com.rickeal.liquidharness.core.model.GenerationRequest
import com.rickeal.liquidharness.core.model.TokenEstimator
import com.rickeal.liquidharness.core.model.ToolCall
import com.rickeal.liquidharness.core.model.ToolCallFragmentTracker
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** 400 自愈压缩目标比：0.6 比软预算 0.75 更狠 —— 这里已证明估算偏乐观。 */
internal const val FORCED_COMPRESS_TARGET_RATIO = 0.6f

/**
 * 单轮生成：组装请求 → 收流 → 转发事件 → 失败重试一次 → 给出本轮结论。
 *
 * ## 与旧仓 `runGenerationRound`（`AgentRunner.kt:1425-1694`，270 行）的关系
 *
 * 引擎交互换成 `LlmEngine.generate` + `GenerationEvent`；旧仓的
 * 「生成失败 → **重建引擎** + 重试」整段删除 —— 远程没有引擎可重建
 * （`00-brief.md` A4：远程实现只能把重建写成 no-op，那就是空转判据）。
 * 取而代之的是「可重试错误 → 指数退避重试」。
 *
 * ## 重试判据（三条同时成立才重试）
 *
 * 1. `Failed.retryable == true`（协议属性，由 adapter 判定）；
 * 2. **本轮尚未向用户吐出任何正文** —— 已吐过正文还重试，用户会看到重复输出
 *    （`01-architecture.md` §六.1「超时（首字节后）不重试」的同一理由）；
 * 3. 重试次数未超 [maxRetries]。
 *
 * ## W24-02 的唯一例外：首字节后**截断**（`Failed.truncatedStream == true`）
 *
 * 第 2 条的真实目的是「不许**叠加**文本」，不是「不许恢复」。流被掐断时已吐出的那段
 * 是**残缺前缀**，丢掉它再重试不会让用户看到两段拼接。所以对 `truncatedStream`
 * 走「整段回滚 + 重试一次」：`RunState.truncateText(textBefore)` →
 * `AgentEvent.StreamReset`（UI 清缓冲）→ `AgentEvent.Retrying` → 退避。
 * 依据（用户裁决 W24-02 方案 B）：答案完整性优先于「一次成功」的假象；
 * 回滚权只在内核 —— 引擎没有跨 attempt 的文本缓冲，它只报事实。
 *
 * 两条边界不许越：① **预算判断在前**，放弃路径（次数用尽）**绝不回滚** ——
 * 用户至少还能看到已收到的半截回答 + 一条失败；② `truncatedStream == false` 时
 * 旧闸门原样生效（A3 用例钉住：已吐正文 + 普通可重试错误仍然不重试）。
 *
 * 另外「空输出」也走重试：模型既不调工具也不吐字，通常是一次抖动（旧仓实测：
 * 端侧偶发空流，重试一次就好）。两次都空 ⇒ 判失败，不许静默当成正常结束。
 *
 * **首字节超时是这条规则的反例**（见 [attemptOnce] 的看门狗）：它虽然满足条件 2
 * （一个字都没吐），但**不重试** —— 用户已经等满一个超时窗口，再等一个只是把等待翻倍。
 * 判 `Attempt.Fatal` + `EngineErrorKind.TIMEOUT`。
 *
 * @param maxRetries 重试次数上限。默认 1（任务口径：重试一次）。
 * @param backoff 退避注入点 —— 单测传 `{}` 即零等待，不必用虚拟时钟。
 */
class GenerationRound(
    private val maxRetries: Int = 1,
    private val backoff: suspend (attempt: Int) -> Unit = { attempt -> delay(500L * attempt) },
    private val termination: RunTermination = RunTermination(),
    private val budget: ContextBudget = ContextBudget(),
) {

    /** 本 run 已用过 400 自愈的 runId（`AgentRunner` 按端点缓存 ⇒ 按 runId 划界）。 */
    private var overflowHealedRunId: String? = null

    /** 跑完一轮。**保证返回时已 emit 终态事件**（`Terminated` 分支内已 emit `Failed`）。 */
    suspend fun run(ctx: TurnContext, systemText: String): RoundOutcome {
        var attempt = 0
        while (true) {
            val outcome = runAttempt(ctx, systemText, attempt)
            if (outcome != null) return outcome
            attempt += 1
        }
    }

    /** 一次尝试；返回 null 表示「已安排好重试，请再来一次」。 */
    private suspend fun runAttempt(ctx: TurnContext, systemText: String, attempt: Int): RoundOutcome? {
        ctx.checkActive()
        val textBefore = ctx.state.textLength()
        val reasoningBefore = ctx.state.reasoningLength()
        var messages = buildMessages(ctx, systemText)
        while (true) {
            when (val result = attemptOnce(ctx, messages, attempt)) {
                is Attempt.Completed -> {
                    // 「空输出」必须把思考通道算进去：只吐 thinking 的流不是空输出
                    // （外审 P0-2：引擎侧已判「有内容」，内核侧不能判「空」）。
                    val produced = (ctx.state.textLength() - textBefore) +
                        (ctx.state.reasoningLength() - reasoningBefore)
                    return when {
                        produced == 0 && result.calls.isEmpty() ->
                            if (prepareRetry(ctx, attempt, textBefore, reasoningBefore, EMPTY_OUTPUT)) null
                            else RoundOutcome.Terminated

                        result.calls.isEmpty() -> RoundOutcome.TextOnly(result.finishReason)
                        else -> RoundOutcome.ToolCalls(result.calls, result.finishReason)
                    }
                }

                is Attempt.Retryable ->
                    return if (prepareRetry(ctx, attempt, textBefore, reasoningBefore, result.message, result.truncatedStream, result.retryAfterMillis)) null
                    else RoundOutcome.Terminated

                is Attempt.Fatal -> {
                    // W93：400 超窗且本轮未吐任何内容 ⇒ 强制压缩一次后重发（每 run 只许一次）。
                    val healable = result.overflow && ctx.state.runId != overflowHealedRunId &&
                        ctx.state.textLength() == textBefore && ctx.state.reasoningLength() == reasoningBefore
                    if (healable) {
                        // 进度判据用**字符量**而不是条数：缺口 B 的原地收缩一条都不删（只换占位）。
                        // W96（③P2-4）：必须用 promptChars（含图片当量）——纯图片被丢时 calibrationChars（只算文本）不变会误判「无进展」；cpt 标定的 calibrationCharsForRound 职责不同，不动。
                        val before = HardBudgetShrinker.promptChars(ctx.state.working())
                        messages = budget.prepare(ctx, systemText, force = true)
                        if (HardBudgetShrinker.promptChars(ctx.state.working()) < before) {
                            overflowHealedRunId = ctx.state.runId
                            ctx.emit(AgentEvent.Retrying(OVERFLOW_COMPRESSED))
                            continue
                        }
                    }
                    val digest = when {
                        healable -> OVERFLOW_NOT_COMPRESSIBLE
                        result.overflow && ctx.state.runId == overflowHealedRunId -> OVERFLOW_PERSISTED
                        else -> result.digest
                    }
                    termination.emitFailed(ctx, result.message, result.cause, result.evidenceTag, digest)
                    return RoundOutcome.Terminated
                }
            }
        }
    }

    /**
     * 组装本轮的请求消息：**委托 [ContextBudget.prepare]**。
     *
     * 为什么不在这里自己拼：预算判断必须看**全量**（`system + working`），而 system 是
     * 每轮临时拼在最前的、不在工作副本里。散落在两处拼装就会出现「预算只算 working」
     * 的系统性低估（外审点名的缺陷）。system 的稳定派生 id、空消息过滤、sanitize 的时机
     * 也都在那边一处收口。
     */
    private suspend fun buildMessages(ctx: TurnContext, systemText: String): List<ChatMessage> =
        budget.prepare(ctx, systemText)
    /** W192 · H-7：硬预算与 wire/指纹共用同一份 run 内工具快照（不读活注册表）。 */
    fun toolSpecsFor(ctx: TurnContext) = budget.toolSpecsFor(ctx)

    /**
     * 单次尝试。**所有流式事件在这里转发**，事件顺序即 provider 的到达顺序。
     *
     * ## 首字节看门狗（`AgentPolicy.generationTimeoutMillis` 的唯一消费点）
     *
     * 计时窗口是「开始 collect」到「收到第一个事件」之间。到点还没事件 ⇒ 取消 collect
     * 并判 [Attempt.Fatal]（`EngineErrorKind.TIMEOUT`）：用户已经干等了整整一个窗口，
     * 再重试一次只是把「卡住」变成「卡住两倍」。首个事件到达即解除，后续慢流不受影响 ——
     * 那一段是 `readTimeout` 与墙钟 HARD 的辖区。
     *
     * 用**墙钟**计时，刻意不接冻结感知时钟：看门狗保护的是「远端不响应」，
     * 不是「设备冻结后误判」。设备被 cgroup 冻结时协程整体停摆，`delay` 与被监视的
     * 流**一起**暂停，冻结多久都不会让本看门狗提前开火；反过来，用冻结感知时钟去
     * 「扣除」冻结时长会让「对端真的 120s 不吐字节」这个唯一要抓的形态漏掉。
     *
     * 冻结感知时钟（`FreezeClock`，W61 落地）已在 `RunState.elapsedMillis` 接入：
     * 墙钟 SOFT/HARD 扣除设备冻结时长，不再把 cgroup 冻结误判成「模型超时」。
     * 本看门狗**刻意不接**它 —— 它防的是「远端真的不响应」，扣冻结反而会漏判
     * provider 长时间不吐字节（同一理由见 `RunState.elapsedMillis` KDoc）。
     *
     * ## 取消的生效时延（如实记录，别当 bug 修）
     *
     * 到点只取消协程，**不调 `engine.stop()`**：`stop()` 会把取消翻成
     * `Completed(CANCELLED)`（引擎的 `stopRequested` 分支），超时判据反而被它吞掉，
     * 下游会把「没响应」当成「用户停止」。代价是：若对端正卡在一次阻塞读里，
     * `coroutineScope` 要等它返回（≤ `readTimeout`，60s）才真正收尾。
     * 方向站在安全侧 —— 用户看到的是「超时失败」，不是「静默重试」。
     */
    private suspend fun attemptOnce(
        ctx: TurnContext,
        messages: List<ChatMessage>,
        attempt: Int,
    ): Attempt {
        val fragments = ToolCallFragmentTracker()
        var finished: FinishReason? = null
        var failure: GenerationEvent.Failed? = null
        val request = GenerationRequest(
            messages = messages,
            // W77（外审 F-03）：请求体必须用与预算/指纹同一份 run 内快照；
            // 直接读活注册表会让 run 中途 MCP refresh / 工具开关改变 wire 工具面。
            tools = budget.toolSpecsFor(ctx),
            sampling = ctx.request.sampling,
            endpoint = ctx.request.endpoint,
            // 同一 run 同一轮的重试共用一个值（attempt 不进 key），便于服务端日志关联。
            idempotencyKey = ctx.request.endpoint.id + "#" + ctx.state.runId + "#" + ctx.state.round,
        )
        val promptBefore = ctx.state.promptTokens
        // 「这次尝试确实发过请求」的判据：收到过事件，或首字节看门狗已到点（请求发出去了、
        // 对端一个字节都没回）。为 false 时连请求都没发出去，记账会把「连接都没建起来」
        // 算成一次真实请求（那是另一种失真）。
        //
        // `AtomicBoolean` 而不是普通 `var`：看门狗协程与 collect 协程**并发读写**它，
        // 且两者之间没有 join 关系（join 只发生在收尾时）。普通 var 在跨线程调度下
        // 可能读到旧值 ⇒ 看门狗把「已经响应了」判成「没响应」，砍掉一条正常的 run。
        val requestSent = AtomicBoolean(false)
        // 只由看门狗写、只在 `coroutineScope` 结束后读：join 已建立可见性，不需要原子。
        var firstByteTimedOut = false
        // 只在 collect 这一个收集器里读写 ⇒ 不需要原子。
        var firstByteSeen = false
        try {
            coroutineScope {
                val scope = this
                val timeoutMillis = ctx.policy.generationTimeoutMillis
                // `<= 0` = 关闭看门狗。policy 默认 120s；关掉的口子只给「明确不要它」的调用方。
                val watchdog = if (timeoutMillis > 0) launch {
                    delay(timeoutMillis)
                    // 事件刚到、取消还没生效的窗口：再看一眼，别把「已响应」判成「没响应」。
                    if (requestSent.get()) return@launch
                    firstByteTimedOut = true
                    AgentLogStore.warn(
                        "first byte timeout: no event within " + timeoutMillis + "ms (attempt=" + attempt + ")"
                    )
                    scope.cancel()
                } else null
                try {
                    ctx.engine.generate(request).collect { event ->
                        // 只在**第一个**事件上解除：放在 checkActive() 之前，取消检查抛异常时
                        // 看门狗也必须已经解除，否则 finally 之前还会多跑一次到点判定。
                        if (!firstByteSeen) {
                            firstByteSeen = true
                            requestSent.set(true)
                            watchdog?.cancel()
                        }
                        ctx.checkActive()
                        when (event) {
                            is GenerationEvent.TextDelta -> {
                                ctx.state.appendText(event.text)
                                ctx.emit(AgentEvent.TextDelta(event.text))
                            }

                            is GenerationEvent.ReasoningDelta -> {
                                // 思考也计入「已产出」：只计数不落历史（见 RunState.appendReasoning）。
                                ctx.state.appendReasoning(event.text)
                                ctx.emit(AgentEvent.ReasoningDelta(event.text))
                            }

                            is GenerationEvent.ToolCallDelta ->
                                fragments.onDelta(event.index, event.id, event.name, event.argumentsFragment)

                            is GenerationEvent.Usage -> {
                                ctx.state.recordUsage(event.prompt, event.completion, event.cachedPrompt, event.cacheWrite)
                                // 估算锚点 + chars/token 标定：真值 + 本次请求条数 + 本次请求字符数。
                                // 下一轮只用它 + 新增部分的估算，不再对整条历史重跑启发式
                                // （W6 / T5；标定见 RunState.measuredCharsPerToken）。
                                ctx.state.recordReportedPrompt(
                                    prompt = event.prompt,
                                    messageCount = messages.size,
                                    charsSent = calibrationCharsForRound(messages),
                                )
                                ctx.emit(AgentEvent.UsageUpdated(event.prompt, event.completion, event.cachedPrompt, event.cacheWrite))
                            }

                            is GenerationEvent.Finished -> finished = event.reason

                            is GenerationEvent.Failed -> {
                                // 400 带回的真实窗口，经 RunState 传到 AgentEvent.Failed，
                                // 由宿主写回端点（AppContainer.recordContextLimit）。
                                ctx.state.recordContextLimitHint(event.contextLimitHint)
                                // W49：**无条件覆盖**（含空串）——旧版只在非空时写，会留下陈旧标签。
                                ctx.state.evidenceTag = event.evidenceTag
                                failure = event
                            }
                        }
                    }
                } finally {
                    watchdog?.cancel()
                }
            }
        } catch (c: CancellationException) {
            // 看门狗取消的是**内层 coroutineScope**（collect 那一段），不是 run 的 Job ——
            // 所以这里能把「远端不响应」翻成失败。用户取消走下面的 rethrow：
            // 吞掉 CancellationException 会让 Job 从 cancelled 变 completed（AGENTS.md §五.4）。
            if (!firstByteTimedOut) throw c
            // ⚠️ 看门狗到点与用户取消**可能并发**：看门狗先 cancel 了内层 scope，而用户在同一
            // 时刻点了停止（`AgentRunner.cancel` 置标记 + 取消子 job）。此时 `firstByteTimedOut`
            // 已经是 true，只看它就会把「用户取消」记成 `TIMEOUT` —— 用户看到的是「对端超时」，
            // 排查方向完全错。转 Fatal 之前**再查一次取消标记**：外层 Job 的 isActive 覆盖
            // 「子 job 被取消」，`state.cancelled` 覆盖「标记已置、job 还没轮到」。
            if (!currentCoroutineContext().isActive || ctx.state.cancelled) throw c
            requestSent.set(true)
            // 归类成 `EngineErrorKind.TIMEOUT` 后走**与 provider 失败同一条收尾路径**：
            // 多一条 `return Attempt.Fatal(...)` 就是第二个出口，将来改收尾逻辑时必漏一处。
            // `retryable = false` 是看门狗的判定本身（不重试），不是协议属性。
            failure = GenerationEvent.Failed(
                EngineErrorKind.TIMEOUT,
                firstByteTimeoutMessage(ctx.policy.generationTimeoutMillis),
                retryable = false,
                evidenceTag = "engine:watchdog",
            )
        } catch (t: Throwable) {
            val message = "stream failed: " + (t.message ?: t::class.simpleName ?: "unknown")
            AgentLogStore.error(message + " (attempt=" + attempt + ")")
            return Attempt.Fatal(message, t, "engine:stream-failed", "stream failed")
        } finally {
            // 放在 finally 而不是正常收尾之后：中途 IOException 直接跳 catch，那一轮的
            // prompt 就永远进不了账本 —— `maxRunPromptTokens` 门控会系统性低估，熔断迟到。
            if (requestSent.get()) recordEstimatedUsage(ctx, messages, promptBefore, attempt)
        }

        failure?.let { failed ->
            return if (failed.retryable) Attempt.Retryable(failed.message, failed.truncatedStream, failed.retryAfterMillis)
            else Attempt.Fatal(failed.message, null, failed.evidenceTag,
                if (failed.evidenceTag.startsWith("frame:")) "provider error" else if (failed.evidenceTag == "engine:config" || failed.evidenceTag == "engine:no-events") "engine failure" else null,
                failed.kind == EngineErrorKind.CONTEXT_OVERFLOW)
        }

        val produced = fragments.snapshot()
        val reason = finished ?: truncationFallback(ctx, produced.isNotEmpty())
        return Attempt.Completed(reason, produced)
    }

    /**
     * 决定「重试还是放弃」。返回 true = 已 emit 重试提示并退避，调用方可以再试一次。
     *
     * 放弃的三条路径都会 emit `Failed`（**不许静默**）：次数用尽 / 已吐过正文 / 非可重试错误。
     *
     * @param truncatedStream 本次失败是「首字节后流被掐断」（W24-02）。true 时允许越过
     *   「已吐正文」闸门，但**先整段回滚**再重试；false 时旧闸门原样生效。
     */
    private suspend fun prepareRetry(
        ctx: TurnContext,
        attempt: Int,
        textBefore: Int,
        reasoningBefore: Int,
        reason: String,
        truncatedStream: Boolean = false, retryAfterMillis: Long? = null,
    ): Boolean {
        // ① 预算判断在前：放弃路径**绝不回滚** —— 次数用尽时用户至少要看到已收到的半截回答。
        if (attempt >= maxRetries) {
            val digest = "giving up after " + attempt + " retries"
            termination.emitFailed(ctx, digest + ": " + reason, digest = digest, evidenceTag = "engine:give-up")
            return false
        }
        // ② 已吐过正文**或思考**都不许叠加：重发会让模型从头再答一遍，
        // 用户看到两段思考 / 两段正文拼接（旧仓 P1 级缺陷的同一形态）。
        // 截断是唯一例外：残缺前缀先被丢掉，不存在叠加。
        val wroteOutput = ctx.state.textLength() != textBefore ||
            ctx.state.reasoningLength() != reasoningBefore
        if (wroteOutput && !truncatedStream) {
            val digest = "cannot retry after partial output"
            termination.emitFailed(ctx, digest + ": " + reason, digest = digest, evidenceTag = "engine:partial-output")
            return false
        }
        // ③ 截断的整段回滚：先改真值源（RunState 文本缓冲），再通知 UI 清流式缓冲。
        // 顺序不能反 —— 反了会出现「UI 已清空、Finished(text) 又带上旧前缀」的撕裂窗口。
        // 正文与思考计数一起回滚（W40 补完 W24-02 已知边界：`wroteOutput` 判据含
        // reasoningLength，残留旧值会让第二次尝试的增长被误判）。
        if (truncatedStream && wroteOutput) {
            ctx.state.truncateText(textBefore)
            ctx.state.truncateReasoning(reasoningBefore)
            ctx.emit(AgentEvent.StreamReset(reason))
        }
        ctx.emit(AgentEvent.Retrying(reason))
        if (retryAfterMillis != null) delay(retryAfterMillis.coerceIn(0L, 60_000L)) else backoff(attempt + 1)
        return true
    }

    private sealed interface Attempt {
        /** 流正常结束（含「无 finish_reason 但有内容」的截断兜底）。 */
        data class Completed(val finishReason: FinishReason?, val calls: List<ToolCall>) : Attempt

        /** 可重试失败（由 adapter 判定 retryable）。[truncatedStream] = 首字节后被掐断。 */
        data class Retryable(val message: String, val truncatedStream: Boolean = false, val retryAfterMillis: Long? = null) : Attempt

        /**
         * 不可重试失败 / 本地异常。[evidenceTag]（W49）：不经 `GenerationEvent.Failed` 的路径
         * （看门狗 / 流异常）必须在这里带上标签；[digest] 是落盘固定摘要，动态正文只进 ring。
         */
        data class Fatal(
            val message: String,
            val cause: Throwable?,
            val evidenceTag: String = "",
            val digest: String? = null,
            /** `CONTEXT_OVERFLOW`：唯一允许「压缩后重发」的入口。 */
            val overflow: Boolean = false,
        ) : Attempt
    }

    private companion object {
        const val EMPTY_OUTPUT = "empty output"
        /** 自愈重发前的提示（沿用 `AgentEvent.Retrying`，不新增事件类型）。 */
        const val OVERFLOW_COMPRESSED = "context overflow: compressed"
        /** 400 但一条历史都丢不掉 ⇒ 重发必再 400，不重发。 */
        const val OVERFLOW_NOT_COMPRESSIBLE = "context overflow not compressible"
        /** 自愈已试过、重发仍 400 ⇒ 第三态，与前两态互斥（别落回 `result.digest` 的 null）。 */
        const val OVERFLOW_PERSISTED = "context overflow persisted after forced compress"
    }
}
