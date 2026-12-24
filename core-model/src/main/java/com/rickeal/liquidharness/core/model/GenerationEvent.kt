package com.rickeal.liquidharness.core.model

import kotlinx.serialization.Serializable

/**
 * 引擎层事件。
 *
 * 与 UI 层的 [AgentEvent] 是**两套**：这一层只说「模型吐了什么」，
 * 不知道轮次、审批、工具执行的存在。旧仓只有一套（`GenerationChunk` 直接进
 * `AgentRunner`），导致引擎细节泄漏到 UI —— 拆开是为了让内核纯 JVM 可测。
 *
 * 消费者：`core-engine`（生产）、`core-agent`（消费）、`FakeEngine`（单测）。
 */
sealed interface GenerationEvent {
    data class TextDelta(val text: String) : GenerationEvent

    /** 思考通道。**与正文分道**，UI 渲染为独立折叠块。 */
    data class ReasoningDelta(val text: String) : GenerationEvent

    /**
     * 工具调用**碎片**。
     *
     * 契约是「增量」：`argumentsFragment` 是新增的一段，不是累积值。
     * [id] 通常只在首片出现，[name] 可能分片到达；装配由
     * `ToolCallFragmentTracker` 负责（`GenerationRound` 直接构造；`StreamAccumulator`
     * 为参考装配 / 仅单测）。
     */
    data class ToolCallDelta(
        val index: Int,
        val id: String?,
        val name: String?,
        val argumentsFragment: String,
    ) : GenerationEvent

    /**
     * 用量。[cachedPrompt] 是**三态**（与 [TokenUsage.cachedPromptTokens] 同源）：
     * `null` = provider 没上报缓存字段，`0` = 上报了且没命中，`>0` = 命中。
     * adapter 不许把缺失压成 0 —— 那会让「端点不支持该字段」与「前缀没命中」在界面上同形。
     *
     * 「整个 usage 未到达」不由本事件表达（本事件存在即 usage 到达）：由下游
     * `promptCacheStatus(cached, usageObserved = false)` 补第四态（W9-04）。
     *
     * [cacheWrite]：缓存写入量，默认 `null` 保证既有构造点零改动；三套厂商字段
     * 由 adapter 归一后填这里。
     */
    data class Usage(
        val prompt: Int,
        val completion: Int,
        val cachedPrompt: Int?,
        val cacheWrite: Int? = null,
    ) : GenerationEvent

    data class Finished(val reason: FinishReason) : GenerationEvent

    /**
     * [retryable] 是 adapter / engine 的判定，**不是**内核的重试判据：
     * 内核还要叠「是否已 emit 过 TextDelta」与重试次数。
     * 两者分开是因为「可重试」是协议属性，「该不该重试」是运行状态属性。
     *
     * [contextLimitHint]：服务端在 400 里回报的**真实窗口**（`maximum context length is N`
     * 里的 N）。`null` = 本次失败没有携带这个信息（非 400 / 文案不匹配 / 非本族格式）。
     * 它与 [EngineErrorKind.CONTEXT_OVERFLOW] 是两个判据：那个说「为什么失败」，
     * 这个说「真实上限是多少」。默认 `null` ⇒ 既有构造点无需改动。
     *
     * [truncatedStream]（W24-02；W40 扩义）：本次失败是**首字节之后**的流被掐断（干净 EOF 无终帧 /
     * 脏断 IOException / **供应商已吐内容后发来的可重试 error 帧**——W40 P0-3 把「限流/拥堵
     * 掐流」与「网络截断」并轨：两者都已产出半截、重发都会从头再答），且已经 emit 过内容。
     * 它把「已吐正文 ⇒ 永不重试」的旧闸门收窄成「已吐正文 ⇒ 不许**叠加**重试」：内核收到 true
     * 时先整段回滚（`RunState.truncateText` + `AgentEvent.StreamReset`）再重试一次，用户不会
     * 看到两段拼接。默认 `false` ⇒ 既有构造点与既有引擎行为零改动（先例 `contextLimitHint`）。
     * **不是** `@Serializable` 字段，不进线格式；引擎不得把它当「引擎内重试」的许可 ——
     * 引擎侧仍按「已 emit 内容不重发」执行，回滚重试只发生在内核层。
     *
     * [evidenceTag]（W48 判序范式）：本次失败**命中哪条判据**的证据标签（如
     * `http:rate` / `frame:structured-rate` / `frame:overflow-wording`），供真机诊断
     * 直接读出分类依据，不用回放词表推理。取值为固定诊断码词表（见
     * `OpenAiErrorFrame` 的 W48 段），不含用户内容。默认 `""` ⇒ 既有构造点零改动
     * （先例 `contextLimitHint`）；**不是** `@Serializable` 字段，不进线格式。
     */
    data class Failed(
        val kind: EngineErrorKind,
        val message: String,
        val retryable: Boolean,
        val contextLimitHint: Int? = null,
        val truncatedStream: Boolean = false,
        val evidenceTag: String = "",
        val retryAfterMillis: Long? = null,
    ) : GenerationEvent
}

/**
 * 引擎错误分类。分类的唯一目的：决定「重试 / 改配置 / 压缩后重发 / 直接报错」。
 *
 * 文案纪律（沿用旧仓）：`message` 只陈述「发生了什么」，不提内部词（引擎 / 会话 / native / SSE）。
 * 所有 message 都是英文常量，由 UI 层映射为本地化文案（守卫 N3 基线 0）。
 */
enum class EngineErrorKind {
    /** 401/403 —— 不可重试，需用户改配置。 */
    AUTH,

    /** 429 —— 可重试（遵守 `Retry-After`）。 */
    RATE_LIMIT,

    /** 5xx —— 可重试。 */
    SERVER,

    /** 连接失败 / 首字节前超时 —— 可重试。 */
    NETWORK,

    /**
     * 首字节看门狗到点：请求发出去了，但**一个事件都没回来**。
     *
     * 为什么不复用 [NETWORK]：两者的处置不同。NETWORK 是「连接没建起来」，可以立刻重发；
     * 本类意味着对端接了连接却一直不吐字节，用户已经干等了整整一个
     * `generationTimeoutMillis`（120s）—— 内核把它判 `Fatal`，不再重试
     * （再等一个 120s 只是把「卡住」变成「卡住两倍」）。
     * 分类分开，排查时才能一眼看出是「连不上」还是「连上了不说话」。
     *
     * 消费点：`core-agent` 的 `GenerationRound`（首字节看门狗）。
     */
    TIMEOUT,

    /** SSE 畸形 / JSON 解析失败 —— 不可重试。 */
    PROTOCOL,

    /** 400 且文案命中窗口超限 —— 不可重试，触发压缩后重发一次。 */
    CONTEXT_OVERFLOW,

    /**
     * 本地配置问题（URL 被 `UrlGuard` 拒绝 / 缺 API Key / baseUrl 为空）。
     *
     * ⚠️ 相对 `docs/01-architecture.md` §3.1 的枚举**新增**。原枚举七个值里没有
     * 「发请求之前就被本地拦下」这一类，最接近的 `PROTOCOL`（SSE 畸形）语义相反：
     * PROTOCOL 是「服务端回了看不懂的东西」，CONFIG 是「我们根本没发出去」。
     * 混用会让排查时把配置错误当成服务端故障。
     */
    CONFIG,

    UNKNOWN,
}

/**
 * 一次生成请求。
 *
 * [endpoint] 里**没有密钥**：密钥由 `SecretProvider` 在发请求那一刻现取
 * （00-brief A7）。这不是洁癖 —— 请求对象会进 journal、进日志、进内存 dump，
 * 带着密钥就等于多三处泄漏面。
 */
@Serializable
data class GenerationRequest(
    val messages: List<ChatMessage> = emptyList(),
    val tools: List<ToolSpec> = emptyList(),
    val sampling: SamplingParams = SamplingParams(),
    val endpoint: RemoteEndpoint = RemoteEndpoint(),
    /**
     * 幂等键：同一 run 同一轮的重试共用一个值，便于服务端日志关联。
     * 不复用为缓存键 —— 远程端点没有「同键返回缓存」的契约。
     */
    val idempotencyKey: String = "",
)

/**
 * 引擎能力声明。由 adapter 的静态声明 + 端点配置派生，**不发网络请求**。
 *
 * 为什么不是旧仓的 `EngineCapabilities`：旧仓那份带
 * `supportedBackends` / `supportsSpeculativeDecoding` / `isConcurrentGenerationBusy`，
 * 全是进程内 native 引擎语义，远程实现只能写 no-op ⇒ 空转判据（00-brief A4 理由 1）。
 */
data class EngineCapabilities(
    val supportsTools: Boolean = false,
    val supportsReasoning: Boolean = false,
    val supportsVision: Boolean = false,
    /** 远程恒 true（无原生通道就不支持工具）。 */
    val nativeToolChannel: Boolean = true,
    val maxContextTokens: Int = 32_768,
    val maxOutputTokens: Int = 4_096,
    val label: String = "",
)
