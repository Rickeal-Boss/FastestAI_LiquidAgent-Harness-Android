package com.rickeal.liquidharness.core.engine

import com.rickeal.liquidharness.core.engine.provider.AdapterStreamState
import com.rickeal.liquidharness.core.engine.provider.ProviderAdapter
import com.rickeal.liquidharness.core.model.AgentJson
import com.rickeal.liquidharness.core.model.EngineCapabilities
import com.rickeal.liquidharness.core.model.EngineErrorKind
import com.rickeal.liquidharness.core.model.FinishReason
import com.rickeal.liquidharness.core.model.GenerationEvent
import com.rickeal.liquidharness.core.model.GenerationRequest
import com.rickeal.liquidharness.core.model.RemoteEndpoint
import com.rickeal.liquidharness.core.model.SecretRedactor
import com.rickeal.liquidharness.core.model.TokenUsage
import com.rickeal.liquidharness.core.net.HttpTransport
import com.rickeal.liquidharness.core.net.SseEventParser
import com.rickeal.liquidharness.core.net.SseStream
import com.rickeal.liquidharness.core.net.UrlGuard
import com.rickeal.liquidharness.core.net.UrlVerdict
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.cancellable
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.json.JsonObject
import java.io.IOException

/**
 * W86：合并两条退避来源 —— HTTP 响应头优先，SSE `retry:` 帧兜底。
 *
 * HTTP 头是「整个响应」级的权威节奏（服务端在握手阶段就定下）；SSE `retry:` 是流内
 * 建议，语义更弱，只在 HTTP 头缺失时生效。上限（60s）由 [RetryPolicy.backoffMillis]
 * 的 `coerceIn` 统一裁，本函数只做来源选择，保持纯函数以便单测穷举三种组合。
 */
internal fun mergeRetryMillis(httpRetryAfterMillis: Long?, sseRetryMillis: Long?): Long? =
    httpRetryAfterMillis ?: sseRetryMillis

/**
 * 远程 LLM 引擎。
 *
 * ## 与内核端口的关系
 *
 * `LlmEngine` 接口由 `core-agent` 定义，依赖方向 `core-agent ← core-engine`（00-brief A2），
 * 本模块**不能** import 它（反向依赖）。签名与 `docs/01-architecture.md` §3.1 对齐；
 * W78 增 `beginRun()`（默认空实现）；端口接线由 `RemoteEngineBridge` 委托（`core-data`）。
 *
 * ## 取消语义（硬契约，§3.1 四条）
 *
 * 1. 取消 collect ⇒ `finally` 关流 ⇒ 底层 `call.cancel()`（不依赖协程恢复）；
 * 2. 已 emit 的 TextDelta 由调用方保留（用于 `Cancelled(partialText)`）；
 * 3. 已完整收到但未执行的 ToolCall **不得**被执行 —— 这是内核的责任，但引擎
 *    保证取消后不再 emit 任何 `ToolCallDelta`；
 * 4. 取消幂等：对已结束的流再 `stop()` 是 no-op（`SseStream.close()` 用 CAS 挡重复）。
 *
 * ## 重试的边界（W24-02 修订，取代「首字节后一律不重试」）
 *
 * - **引擎内**只在尚未 emit 任何内容时重试（否则用户会看到两段拼接的回答）；
 * - **首字节后截断**不再落成「带 LENGTH 的完整回答」：转成
 *   `Failed(retryable=true, truncatedStream=true)`，由**内核**整段回滚
 *   （`RunState.truncateText` + `AgentEvent.StreamReset`）后重试一次，引擎不做第二套拼接 / 回滚；
 * - `Retry-After` 优先于本地退避，上限 60s；退避等待可被 `stop()` 打断（W80）；
 * - `CONTEXT_OVERFLOW` 不在这里重试 —— 正确动作是内核压缩后重发，引擎重发同样长度必然再溢出。
 */
class RemoteLlmEngine(
    private val endpoint: RemoteEndpoint,
    private val adapter: ProviderAdapter,
    private val transport: HttpTransport,
    private val secrets: SecretProvider = SecretProvider.None,
    private val retryPolicy: RetryPolicy = RetryPolicy(),
) {

    /** 端点标识（= `RemoteEndpoint.id`）。用于日志与 UI 归属，不参与路由。 */
    val endpointId: String get() = endpoint.id

    /**
     * 当前在途流。`@Volatile`：请求跑在 IO 线程，`stop()` 可能来自主线程。
     * 持 `SseStream` 而非 `Call`：关流要同时关响应体与取消 call，缺一个留僵尸连接。
     */
    @Volatile
    private var activeStream: SseStream? = null

    /** `stop()` 置位，用于把「用户主动停止」与「网络真断了」区分开（两者都是 IOException）。 */
    @Volatile
    private var stopRequested: Boolean = false

    /** W77：响应头到达前也可取消的 Call 句柄（见 [AttemptCancellation]）。 */
    private val attemptCancel = AttemptCancellation()

    /**
     * 一次 run 开始时复位取消态。**只在这里复位**：retry 不复位，stop 才能跨重试生效。
     *
     * 调用点在 `AgentRunner.run` 登记在途 run **之前**。若把这两行放回 [generate] 的
     * flow 体，「run 已登记、flow 尚未 collect」之间到达的 stop 会被抹掉（W78 P1-3）。
     */
    fun beginRun() {
        stopRequested = false
        attemptCancel.resetForNewRun()
    }

    /** 能力声明。**不发网络请求**：由端点配置派生，设置页可以随时调。 */
    suspend fun capabilities(): EngineCapabilities = EngineCapabilities(
        supportsTools = endpoint.supportsTools,
        supportsReasoning = endpoint.supportsReasoning,
        // W8：不再硬编码 false（那是「实现已发图、声明却说不支持」的能力声明打架，台账 W3-07）。
        // 真实闸门在 AppNavHost 的图片入口（`supportsVision` 为 false 时保留禁用态入口 + 原因提示）。
        supportsVision = endpoint.supportsVision,
        nativeToolChannel = endpoint.supportsTools,
        maxContextTokens = endpoint.contextLength,
        maxOutputTokens = endpoint.maxOutputTokens,
        label = endpoint.name,
    )

    /**
     * 冷流：collect 才开始发请求。
     *
     * 阻塞 IO 跑在 [Dispatchers.IO]（OkHttp `execute()` 是阻塞的），
     * 所以 `flowOn` 放在最后 —— 它只影响上游，不影响 collector 的上下文。
     */
    fun generate(request: GenerationRequest): Flow<GenerationEvent> = flow {
        // 取消态**不在这里复位**：复位点在 `beginRun()`（run 登记之前）。写在 flow 体内
        // 会让「run 已登记、flow 尚未 collect」之间到达的 stop 被抹掉（W78 P1-3）。
        // 请求自带的 endpoint 可能来自上层拼装（baseUrl 未填）；以实例端点为权威。
        val effective = if (request.endpoint.baseUrl.isBlank()) request.copy(endpoint = endpoint) else request
        val target = effective.endpoint

        val url = adapter.endpointUrl(target)
        if (url.isBlank()) {
            emit(HttpFailureClassifier.configFailure("endpoint base URL is empty"))
            return@flow
        }
        when (val verdict = UrlGuard.check(url, target.allowPrivateNetwork)) {
            is UrlVerdict.Rejected -> {
                emit(HttpFailureClassifier.configFailure("endpoint URL rejected: ${verdict.reason}"))
                return@flow
            }
            is UrlVerdict.Allowed -> Unit
        }

        val secret = secrets.secretFor(target.id)
        if (target.requiresApiKey && secret.isNullOrBlank()) {
            emit(
                GenerationEvent.Failed(
                    EngineErrorKind.AUTH, "missing API key for endpoint", false, evidenceTag = "engine:config",
                ),
            )
            return@flow
        }

        val body = AgentJson.json.encodeToString(JsonObject.serializer(), adapter.buildBody(effective))
        val headers = adapter.headers(target, secret)

        var attempt = 0
        var emittedContent = false
        while (true) {
            val outcome = runAttempt(url, headers, body, target.allowPrivateNetwork)
            // 「已 emit 过内容」的判据必须含工具碎片：工具优先的模型只吐 tool_calls 时
            // textChars 恒 0，只看它就会把「已吐过碎片的流」判成可重试（外审 P0-3）。
            emittedContent = emittedContent || outcome.state.hasEmittedAny
            when (outcome) {
                is AttemptOutcome.Completed -> return@flow
                is AttemptOutcome.Fatal -> {
                    emit(outcome.failure.redacted(secret))
                    return@flow
                }
                is AttemptOutcome.Retryable -> {
                    if (!retryPolicy.shouldRetry(attempt, outcome.failure.kind, emittedContent)) {
                        emit(outcome.failure.copy(retryAfterMillis = outcome.retryAfterMillis).redacted(secret))
                        return@flow
                    }
                    val waitMillis = retryPolicy.backoffMillis(attempt, outcome.retryAfterMillis)
                    // W80：退避可被 stop() 打断 —— 否则 429 + `Retry-After: 60` 时「停止」要等满 60s。
                    if (attemptCancel.awaitStopDuringBackoff(waitMillis)) {
                        emit(GenerationEvent.Finished(FinishReason.CANCELLED))
                        return@flow
                    }
                    attempt++
                }
            }
        }
    }.flowOn(Dispatchers.IO).cancellable()

    /**
     * 主动停止。对已结束的 run 无即时效果，取消态**留到下一次 `beginRun()` 复位**（粘滞，W78）。
     *
     * **必须**主动 `cancel()`：只关响应体时阻塞中的 `read()` 会等到 60s readTimeout 才返回，
     * 用户点「停止」表现为毫无反应（AGENTS.md §五.5）。
     */
    suspend fun stop() {
        stopRequested = true
        // 先取消「连响应头都还没到」的 Call，再关流；两者幂等，cancel() 同时完成退避信号（W80）。
        attemptCancel.cancel()
        activeStream?.close()
    }

    // ------------------------------------------------------------------ 单次尝试

    /** 一次尝试的结果。带 [AdapterStreamState] 是为了让上层判断「这次到底产出了什么」。 */
    private sealed interface AttemptOutcome {
        val state: AdapterStreamState

        data class Completed(override val state: AdapterStreamState) : AttemptOutcome

        data class Retryable(
            override val state: AdapterStreamState,
            val failure: GenerationEvent.Failed,
            val retryAfterMillis: Long?,
        ) : AttemptOutcome

        data class Fatal(
            override val state: AdapterStreamState,
            val failure: GenerationEvent.Failed,
        ) : AttemptOutcome
    }

    private suspend fun FlowCollector<GenerationEvent>.runAttempt(
        url: String,
        headers: Map<String, String>,
        body: String,
        allowPrivateNetwork: Boolean,
    ): AttemptOutcome {
        val state = AdapterStreamState()
        var stream: SseStream? = null
        // W86：最近一次非空的 SSE `retry:` 帧值。声明在 try 之前 ⇒ catch 分支也能消费；
        // 只记录非 null，不因后续无 retry 的帧复位（见 SseEventParser 的同帧形态约束）。
        var streamRetryMillis: Long? = null
        // W86：HTTP 头退避建议；同样声明在 try 之前，catch 分支（零产出网络错误）也要读。
        var headerRetryMillis: Long? = null
        // collect 取消也要打断「响应头还没到」的阻塞 execute；只在 post 期间登记，
        // 拿到响应头后由 activeStream.close() 接管。用父 Job 的子 watcher 而非
        // Job.invokeOnCompletion（后者是 InternalCoroutinesApi）。
        // W196：只取消在途 Call、不置粘滞停止态 —— 摘要超时等「collect 取消而 run 继续」不得毒化后续请求。
        val parent = currentCoroutineContext()[Job]
        val cancelOnCompletion = parent?.let { owner ->
            CoroutineScope(owner).launch(start = CoroutineStart.UNDISPATCHED) {
                try {
                    awaitCancellation()
                } finally {
                    if (owner.isCancelled) attemptCancel.cancelInFlight()
                }
            }
        }
        try {
            // 把端点的内网许可透传给传输层：`GuardedDns` 用它决定解析出的私网 IP 是否放行
            // （DNS rebinding 的第二道闸；第一道是 generate() 里的 UrlGuard.check）。
            stream = transport.post(
                url = url,
                headers = headers,
                body = body,
                allowPrivateNetwork = allowPrivateNetwork,
                onCallCreated = attemptCancel::register,
            )
            activeStream = stream
            // W86：响应头已到即固定 HTTP 退避建议，供本尝试所有 Retryable 分支共用。
            headerRetryMillis = stream.retryAfterMillis

            if (!stream.isSuccessful) {
                // 错误体先脱敏再截断：它会被写进日志与诊断卡（AGENTS.md §六「先脱敏再判 400」）。
                val detail = SecretRedactor.redact(stream.errorBodyText())
                val failure = HttpFailureClassifier.classifyHttpFailure(stream.statusCode, detail, adapter::contextLimitHint)
                return if (retryPolicy.isRetryable(failure.kind)) {
                    // W86：HTTP 头优先；此处 SSE 尚未解析，帧值恒 null（与改动前等价）。
                    AttemptOutcome.Retryable(
                        state,
                        failure,
                        mergeRetryMillis(headerRetryMillis, streamRetryMillis),
                    )
                } else {
                    AttemptOutcome.Fatal(state, failure)
                }
            }

            // byteStream() 而不是 charStream()：字符流会在 chunk 边界上解码，中文必坏。
            stream.byteStream().use { input ->
                for (event in SseEventParser.parse(input, closeOnDone = true)) {
                    // W86：捕获最近一次非空的 retry: 帧（解析器只透出「retry 与 data 同帧」形态）。
                    event.retryMillis?.let { streamRetryMillis = it }
                    if (adapter.isTerminal(event)) {
                        state.sawTerminalMarker = true
                        break
                    }
                    // W24-02：错误帧先于 decodeEvent 判定。命中即收尾，**不经过 adapter.finish**
                    // （它会在下面再补一个 Finished ⇒ 双终态）。`finishReason != null` 时忽略：
                    // 供应商在正常收尾后追打的错误帧不得改判已定的结论（E6）。
                    // W40（P0-3）：已吐内容后供应商掐流发 error 帧（限流 / 拥堵）与网络截断
                    // **同构** —— 已产出半截、重发都会从头再答 ⇒ 整段回滚后重试一次是正确处置。
                    // 置 truncatedStream 让内核 prepareRetry 走回滚分支；零产出不置
                    // （无内容可回滚，走原有「零产出可重试」通路，语义不变）。
                    if (state.finishReason == null) {
                        val failure = adapter.decodeFailure(event)
                        if (failure != null) {
                            emitFlushed(state)
                            val truncated = state.hasEmittedAny && failure.retryable
                            return if (failure.retryable) {
                                AttemptOutcome.Retryable(
                                    state,
                                    failure.copy(truncatedStream = truncated),
                                    mergeRetryMillis(headerRetryMillis, streamRetryMillis),
                                )
                            } else {
                                AttemptOutcome.Fatal(state, failure)
                            }
                        }
                    }
                    for (generationEvent in adapter.decodeEvent(event)) {
                        // 先归一化再 emit：累积式 provider 的重复帧在这里被吸收，
                        // 下游（内核 / UI）只会看到真实增量（R19 的接线点）。
                        val normalized = state.normalize(generationEvent) ?: continue
                        track(state, normalized)
                        emit(normalized)
                    }
                }
            }

            // 两击确认会延迟一帧：流结束前必须补出待决帧，否则末帧永久丢失。
            // 位置在 adapter.finish() **之前** —— 终帧裁决要看补发后的 hasEmittedAny
            //（正文与思考都进 textChars、工具碎片走 toolCallFragments，W69 起终帧裁决看 hasEmittedAny）。
            emitFlushed(state)

            // ① 零事件（HTTP 200 但一帧 SSE 都没解析出来）= 端点不是 SSE（HTML 错误页 /
            //    网关改写的 JSON）。保持 PROTOCOL 且**不可重试**：重发只会再拿一份 HTML，
            //    而探针（`EndpointProbeTest.htmlPageReturnedWith200FailsTheProbe`）靠这条判红。
            if (state.eventCount == 0 && !state.hasEmittedAny) {
                return AttemptOutcome.Fatal(
                    state,
                    GenerationEvent.Failed(
                        EngineErrorKind.PROTOCOL,
                        "stream ended without any event (endpoint is not SSE?)",
                        retryable = false,
                        evidenceTag = "engine:no-events",
                    ),
                )
            }

            // 供应商没给 finish_reason ⇒ 补终帧。这条 if 是「半截回答不被当完整回答落库」
            // 的唯一防线（AGENTS.md §五.6）。
            if (state.finishReason == null) {
                // ② 有产出、却既没 finish_reason 也没结束标记 ⇒ 连接被掐断（W24-02）：
                //    **不补 Finished(LENGTH)**，改成可重试的截断失败，交内核整段回滚后重试一次。
                //    判据用 hasEmittedAny（含工具碎片）：只吐 tool_calls 的流同样不许叠加。
                if (state.hasEmittedAny && !state.sawTerminalMarker) {
                    return AttemptOutcome.Retryable(
                        state = state,
                        failure = GenerationEvent.Failed(
                            kind = EngineErrorKind.NETWORK,
                            message = "stream truncated before completion",
                            retryable = true,
                            truncatedStream = true,
                            evidenceTag = "engine:truncated",
                        ),
                        retryAfterMillis = mergeRetryMillis(headerRetryMillis, streamRetryMillis),
                    )
                }
                val terminal = adapter.finish(state)
                state.finishReason = terminal.reason
                emit(terminal)
            }
            return AttemptOutcome.Completed(state)
        } catch (c: CancellationException) {
            // 协程取消必须原样上抛，否则 Job 会从 cancelled 变 completed（AGENTS.md §五.4）。
            throw c
        } catch (io: IOException) {
            // collect 取消（不是 stop）也会让阻塞 execute 抛 IOException；先判 Job 状态，避免把取消翻成 Completed。
            if (currentCoroutineContext()[Job]?.isActive == false) {
                throw CancellationException("collect cancelled")
            }
            if (stopRequested || state.finishReason != null) {
                // 用户停止或已收 finish_reason：不能当成截断错误上报，否则完整回答会被回滚重发。
                emitFlushed(state)
                if (state.finishReason == null) emit(GenerationEvent.Finished(FinishReason.CANCELLED))
                return AttemptOutcome.Completed(state)
            }
            // 先补出待决帧再判「有没有产出」：两击确认会把第二帧暂存，
            // 只收一帧就被掐断时 `hasEmittedAny` 仍为 true（首帧已 emit），但
            // 「只收到一帧 + 砍在第二帧」的形态必须先把待决帧补出来，否则它永久丢失。
            emitFlushed(state)
            if (state.hasEmittedAny) {
                // 首字节后中断（Content-Length 提前断 / RST）：**引擎不重发**（会重复输出），
                // 但也不许当完整回答（W24-02）：报 truncatedStream，由内核整段回滚后重试一次。
                // 判据含工具碎片：只有 tool_calls 碎片、没有正文的流同样不许叠加。
                return AttemptOutcome.Retryable(
                    state = state,
                    failure = GenerationEvent.Failed(
                        kind = EngineErrorKind.NETWORK,
                        message = "network error after partial output: " + io.javaClass.simpleName,
                        retryable = true,
                        truncatedStream = true,
                        evidenceTag = "engine:truncated",
                    ),
                    retryAfterMillis = mergeRetryMillis(headerRetryMillis, streamRetryMillis),
                )
            }
            return AttemptOutcome.Retryable(
                state = state,
                failure = GenerationEvent.Failed(
                    kind = EngineErrorKind.NETWORK,
                    message = "network error: " + io.javaClass.simpleName,
                    retryable = true,
                    evidenceTag = "engine:network",
                ),
                retryAfterMillis = mergeRetryMillis(headerRetryMillis, streamRetryMillis),
            )
        } finally {
            // watcher 覆盖「建连 + 整段读流」；正常返回时父 Job 未被取消 ⇒ 不会误取消，
            // 只清理监听。collect 取消时由 watcher 取消在途 Call（不置粘滞停止态，见登记处注释）。
            cancelOnCompletion?.cancel()
            // 只清理自己这一个句柄：避免并发两条流时误清新流的引用。
            if (activeStream === stream) activeStream = null
            stream?.close()
        }
    }

    /**
     * 补出因「两击确认」而暂缓的帧（[AdapterStreamState.flushPending]）。
     *
     * 必须先 [track] 再 emit：`track` 累计 `textChars`（正文与思考都进 `textChars`、
     * 工具碎片走 `toolCallFragments`），而终帧裁决（`terminationReason`）看
     * `hasEmittedAny` 判「有没有内容」（W69：不能退回 `textChars` 口径）—— 漏记会把
     * 「第二帧后就被掐断」的流判成 `STOP`（半截回答被当完整回答落库）。
     */
    private suspend fun FlowCollector<GenerationEvent>.emitFlushed(state: AdapterStreamState) {
        for (event in state.flushPending()) {
            track(state, event)
            emit(event)
        }
    }

    /** W196：失败文案进 UI 前按**本次实际发出的密钥**精确脱敏（形态表认不出无前缀 / 小众前缀的 key）。 */
    private fun GenerationEvent.Failed.redacted(secret: String?): GenerationEvent.Failed =
        copy(message = SecretRedactor.redact(message, listOfNotNull(secret)))

    /**
     * 把事件回填进流状态。
     *
     * `textChars` 同时累计正文与思考通道：截断判定关心的是「模型有没有产出过东西」，
     * 只思考不正文的流被掐断同样不该被当成正常结束。（终帧裁决本身看 `hasEmittedAny`，
     * 见 `ProviderAdapter.terminationReason` —— 不要把本句读成「用 textChars 判终态」。）
     */
    private fun track(state: AdapterStreamState, event: GenerationEvent) {
        state.eventCount++
        when (event) {
            is GenerationEvent.TextDelta -> state.textChars += event.text.length
            is GenerationEvent.ReasoningDelta -> state.textChars += event.text.length
            is GenerationEvent.Finished -> state.finishReason = event.reason
            is GenerationEvent.Usage -> state.usage = TokenUsage(
                prompt = event.prompt,
                completion = event.completion,
                total = event.prompt + event.completion,
                cachedPromptTokens = event.cachedPrompt,
                cacheWriteTokens = event.cacheWrite,
            )
            is GenerationEvent.ToolCallDelta -> Unit
            is GenerationEvent.Failed -> Unit
        }
    }
}
