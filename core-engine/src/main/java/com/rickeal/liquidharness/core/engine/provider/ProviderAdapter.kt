package com.rickeal.liquidharness.core.engine.provider

import com.rickeal.liquidharness.core.model.DeltaTracker
import com.rickeal.liquidharness.core.model.FinishReason
import com.rickeal.liquidharness.core.model.GenerationEvent
import com.rickeal.liquidharness.core.model.GenerationRequest
import com.rickeal.liquidharness.core.model.ProviderKind
import com.rickeal.liquidharness.core.model.RemoteEndpoint
import com.rickeal.liquidharness.core.model.TokenUsage
import com.rickeal.liquidharness.core.net.SseEvent
import kotlinx.serialization.json.JsonObject

/**
 * 一条流的解码侧状态。
 *
 * 为什么由引擎持有、而不是 adapter 内部持有：adapter 必须是**无状态**的
 * （按 `endpointId` 缓存复用，见 01-architecture §6.3）。状态放在这里，
 * 一个 adapter 实例就能同时服务多条并发流。
 *
 * 引擎负责在收到事件后回填本对象（见 `RemoteLlmEngine.track`），
 * 再交给 [ProviderAdapter.finish] 做终帧裁决。
 */
class AdapterStreamState {
    /** 供应商显式回报的 finish_reason。非 null ⇒ 不再补终帧。 */
    var finishReason: FinishReason? = null

    var usage: TokenUsage? = null

    /** 是否见到本族的结束标记（OpenAI `[DONE]` / Anthropic `message_stop`）。 */
    var sawTerminalMarker: Boolean = false

    /**
     * 已产出的字符数。**不是 token 数** —— 这里只判「有没有内容」。
     *
     * ⚠️ 名字叫 textChars，但 `RemoteLlmEngine.track` 把**正文与思考两个通道**
     * 的增量都累加进来（截断判定关心的是「模型有没有产出过东西」，只思考不正文
     * 的流被掐断同样不该算正常结束）。要区分通道请看各自的 tracker。
     */
    var textChars: Int = 0

    var eventCount: Int = 0

    /**
     * 正文增量判定器（每次尝试一个实例）。
     *
     * 存在理由：部分 OpenAI 兼容代理返回**累积式** content（每帧是从开头到现在的
     * 完整前缀）。原样透出会让下游按增量拼接 ⇒ 文本按 O(n²) 膨胀
     * （旧仓 `StreamAccumulator` KDoc 记录的 P1）。
     *
     * 放在引擎层而不是内核层：内核只应看到**真实增量**，UI 与 `RunState`
     * 都不该知道供应商用了哪种语义（`docs/04-risk-register.md` R19）。
     */
    val textTracker: DeltaTracker = DeltaTracker()

    /** 思考通道的独立判定器。与正文分开：两条通道的帧序列互不相干。 */
    val reasoningTracker: DeltaTracker = DeltaTracker()

    /**
     * 已收到的工具调用碎片数。
     *
     * **必须计入「已向上游 emit 过内容」**：工具优先的模型常常只吐
     * `tool_calls` 碎片、一个正文字符都没有。若重试判据只看 `textChars`，
     * 这类流中断后会被判「可重试」，而内核侧 `fragments` 是 per-attempt 的、
     * 跨引擎内部重试**不重置** ⇒ 两次尝试的 arguments 碎片被拼进同一个 slot
     * ⇒ `{"path":"a"}{"path":"a"}` 坏 JSON（外审 P0-3）。
     */
    var toolCallFragments: Int = 0

    /**
     * 是否已经向上游 emit 过任何内容（正文 / 思考 / 工具碎片）。
     *
     * 两个消费点共用它，口径必须同时满足两边：**重试判据**（已吐过内容就不许重发，
     * 否则工具参数碎片被拼进同一个 slot ⇒ 坏 JSON，外审 P0-3）与**终帧裁决**
     * （[terminationReason] 第 3 条：零产出才是空回答）。
     *
     * ⚠️ 实施细节：[textChars] 由 `RemoteLlmEngine.track` 回填，而且**正文与思考
     * 两个通道都累加进它**（`emitFlushed` 也走 `track`）⇒ 本谓词在生产路径上已覆盖
     * 「思考」。唯一不进 [textChars] 的通道是工具碎片（[toolCallFragments] 由本类的
     * [normalize] 自己累计）。
     */
    val hasEmittedAny: Boolean
        get() = textChars > 0 || toolCallFragments > 0

    /**
     * 归一化一条待 emit 的事件。
     *
     * - `TextDelta` / `ReasoningDelta`：先喂 [DeltaTracker]，只放行真实增量；
     *   累积式的重复帧 ⇒ 返回 null（不 emit 空串，避免 UI 收到无意义事件）。
     * - `ToolCallDelta`：累计碎片数（判定用），原样放行。
     * - 其余事件原样放行。
     *
     * 归一化必须在 `emit` **之前**：一旦上游看到重复文本，回滚就不可能了。
     */
    fun normalize(event: GenerationEvent): GenerationEvent? = when (event) {
        is GenerationEvent.TextDelta -> {
            val delta = textTracker.feed(event.text)
            if (delta.isEmpty()) null else GenerationEvent.TextDelta(delta)
        }

        is GenerationEvent.ReasoningDelta -> {
            val delta = reasoningTracker.feed(event.text)
            if (delta.isEmpty()) null else GenerationEvent.ReasoningDelta(delta)
        }

        is GenerationEvent.ToolCallDelta -> {
            toolCallFragments++
            event
        }

        else -> event
    }

    /**
     * 流结束时补出两条通道的待决帧。
     *
     * [DeltaTracker] 的「两击确认」会延迟一帧：第二帧若是歧义帧（以首帧为前缀，
     * 但还看不出是累积式还是增量式），本帧暂不 emit。流恰好在那里结束
     * （短回答、`[DONE]` 紧跟第二帧、连接被掐断）时不补发就会**永久丢字**。
     *
     * 返回的事件顺序固定「正文 → 思考」：两条通道互不相干，顺序只影响 UI 里
     * 两段的相对落位，固定顺序便于测试断言。没有待决帧时返回空列表。
     *
     * 调用点必须**早于** [ProviderAdapter.finish]：终帧裁决用
     * [AdapterStreamState.hasEmittedAny] 判「有没有内容」，补发的字符要先记进 [track]。
     */
    fun flushPending(): List<GenerationEvent> {
        val events = ArrayList<GenerationEvent>(2)
        val text = textTracker.flush()
        if (text.isNotEmpty()) events.add(GenerationEvent.TextDelta(text))
        val reasoning = reasoningTracker.flush()
        if (reasoning.isNotEmpty()) events.add(GenerationEvent.ReasoningDelta(reasoning))
        return events
    }
}

/**
 * 供应商适配器。
 *
 * 三族（OpenAI 兼容 / Anthropic / Gemini）在六处结构不同（01-architecture §3.2 表），
 * 所以是**三个实现**，不是三个 `if`。W1 只落地 [OpenAiCompatibleAdapter]。
 *
 * 实现约定：
 * - **无状态**：所有可变状态进 [AdapterStreamState]；
 * - 不持有密钥：密钥由调用方作为参数传入，用完即弃；
 * - 不发网络请求：URL 与 header 只是「怎么发」的声明。
 */
interface ProviderAdapter {

    val kind: ProviderKind

    /** 端点 → 实际 URL。取代旧仓 `RemoteEndpoint.chatCompletionsUrl()` 的硬编码。 */
    fun endpointUrl(endpoint: RemoteEndpoint): String

    /**
     * 请求头。`Authorization` 在这里生成。
     * @param secret 现取的密钥（**不进任何 data class**）。null / 空 = 无鉴权端点。
     */
    fun headers(endpoint: RemoteEndpoint, secret: String?): Map<String, String>

    /**
     * 请求体。
     *
     * 用 `buildJsonObject` 手搭而不是 `@Serializable` 中介类：三族的 body 差异太大，
     * 中介类会退化成一堆 nullable 字段 + 一堆「这族不填这个」的注释，
     * 而 nullable 字段的默认值会静默混进别族的请求体。
     */
    fun buildBody(request: GenerationRequest): JsonObject

    /** 一帧 SSE → 0..n 个事件。**这是唯一需要为每族单独写死的部分。** */
    fun decodeEvent(event: SseEvent): List<GenerationEvent>

    /**
     * 一帧 SSE 是否是**错误帧**（W24-02）。
     *
     * 为什么必须与 [decodeEvent] 分开：`decodeEvent` 的契约是「把能读的都读出来」，
     * 让它在错误帧上返回 `Failed` 会让引擎在循环后**再补一个 `Finished`** ⇒ 双终态
     * （两个终态事件 = UI 收尾两次、journal 落两行）。所以错误帧由引擎单独查，
     * 命中即 `break` 并直接返回 `AttemptOutcome`，**不经过 [finish]**。
     *
     * 默认 `null`：另外两族（Anthropic / Gemini）的错误帧形态不同，将来各自 override；
     * 默认值让既有实现与单测零改动就编译（与 [contextLimitHint] 同一处置）。
     * 引擎只在**尚未见到 finish_reason** 时调用它 —— 正常收尾后追打的错误帧不得改判结论。
     */
    fun decodeFailure(event: SseEvent): GenerationEvent.Failed? = null

    /** 该帧是否为本族的结束标记。引擎据此停止读流（不必等 TCP FIN）。 */
    fun isTerminal(event: SseEvent): Boolean

    /**
     * 收尾裁决。**所有族共用同一条截断规则**（[terminationReason]）：
     * 供应商没给 finish_reason、也不是正常结束 ⇒ 有内容就是 [FinishReason.LENGTH]。
     * 这条规则不能让各 adapter 自己写，否则「半截回答被当完整回答落库」
     * 会在某一族上复活（AGENTS.md §五.6）。
     */
    fun finish(state: AdapterStreamState): GenerationEvent.Finished

    /**
     * 从**错误响应体**里解析服务端回报的真实窗口（W5-02 的「学习式写回」通道）。
     *
     * 返回 `null` = 本族不认这个文案 / 报文里没有该信息。默认实现恒 `null`：
     * 另外两族（Anthropic / Gemini）的错误体格式不同，将来各自 override，
     * 现在给默认值可以让既有实现与单测**无需改动**就编译。
     *
     * 为什么放在 adapter 而不是 engine：文案是**族**的属性（同一族的所有供应商
     * 共用一套 400 措辞），而 engine 是与供应商无关的驱动层。放在 engine 里会让
     * 「认哪句话」变成第二套按 baseUrl 分支的判断。
     */
    fun contextLimitHint(errorBody: String): Int? = null
}

/**
 * 终帧裁决的唯一实现。三族共用。
 *
 * 判定顺序（每一步都有现实动因）：
 * 1. 供应商给了 finish_reason ⇒ 以它为准（最权威）；
 * 2. 没给但见到了结束标记 ⇒ [FinishReason.STOP]（服务端显式宣告结束）；
 * 3. 三条产出通道（正文 / 思考 / 工具碎片）**全都为零** ⇒ [FinishReason.STOP]
 *    （「什么都没说」才是空回答，不是截断）；
 * 4. 有产出、既没 finish_reason 也没结束标记 ⇒ [FinishReason.LENGTH]（连接被掐断）。
 *
 * 第 3 条的判据是 [AdapterStreamState.hasEmittedAny]，**不能**退回 `textChars == 0`：
 * `textChars` 由 `RemoteLlmEngine.track` 回填且**同时累计正文与思考两通道** ⇒
 * 「零正文」与「零产出」之间唯一的缺口是**工具碎片**（`toolCallFragments` 由
 * [AdapterStreamState.normalize] 单独累计，不进 `textChars`）。工具优先的模型
 * 只吐 `tool_calls` 碎片时连接被掐断，旧判据会把它标成 STOP —— 半截工具调用
 * 被当正常结束落库，截断证据（`BottleneckReport`）一并丢失（W9-09）。
 */
internal fun terminationReason(state: AdapterStreamState): FinishReason {
    state.finishReason?.let { return it }
    if (state.sawTerminalMarker) return FinishReason.STOP
    if (!state.hasEmittedAny) return FinishReason.STOP
    return FinishReason.LENGTH
}
