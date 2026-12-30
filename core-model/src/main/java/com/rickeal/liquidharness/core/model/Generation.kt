package com.rickeal.liquidharness.core.model

import kotlinx.serialization.Serializable

/**
 * 一次生成的结束原因。[LENGTH] 在本仓有**双重语义**，两者都必须被上层当成「回答可能不完整」：
 * ① 模型确实撞到 `max_tokens`（`finish_reason = "length"`）；② 连接被中途掐断 —— 有内容、
 * 但既没有 `finish_reason` 也没有 `[DONE]`，由 `ProviderAdapter.finish(state)` 补发
 * （AGENTS.md §五.6：「有内容但无 finish_reason」= 被截断，不是正常结束）。
 */
@Serializable
enum class FinishReason {
    /** 模型自己停了 —— 正常。 */
    STOP,

    /** 撞到输出上限，或流被截断。**半截回答不得当完整回答落库。** */
    LENGTH,

    /** 模型要调工具，本轮流结束（调用由内核执行）。 */
    TOOL_CALLS,

    /** 供应商侧内容过滤。 */
    FILTER,

    /** 用户主动停止 / 协程取消。已产出的文本由调用方保留（`Cancelled(partialText)`）。 */
    CANCELLED,
}

/**
 * 用量。API 路径下 token 直接等于钱，provider 回报的值是**权威值**；[estimated] = true 才是本地估算兜底。
 * [cachedPromptTokens]：prompt cache 命中量。三家位置不同（OpenAI `usage.prompt_tokens_details.cached_tokens`、
 * Anthropic `cache_read_input_tokens`、Gemini `cachedContentTokenCount`），由 adapter 归一到这里；
 * 是 00-brief A8「保住 prompt cache」唯一可观测判据。**三态，不是 Int**：`null` = provider 没上报，
 * `0` = 上报了且没命中，`>0` = 命中。W4 之前是 `Int = 0`，把「没上报」压成「0 命中」—— 两事处置相反
 * （前者查端点支持，后者查前缀稳定），同形展示会让排查方向反掉（design §2.4）。旧 journal 缺字段 ⇒ `null`，兼容。
 * W9-04：三态在**整个 usage 都没到达**时也落成 `null` ⇒ 由 [promptCacheStatus] 用 `usageObserved` 补第四态。
 * [cacheWriteTokens]：缓存写入量，**也是计费输入**，进 [cacheHitRatio] 分母；与命中量分开存，绝不合并成模糊值。
 */
@Serializable
data class TokenUsage(
    val prompt: Int = 0,
    val completion: Int = 0,
    val total: Int = 0,
    val cachedPromptTokens: Int? = null,
    /** true = 本地 `TokenEstimator` 兜底（provider 未回报 usage）。 */
    val estimated: Boolean = false,
    /** 缓存写入量；`null` = 未上报。旧 journal 缺字段 ⇒ `null`，兼容。 */
    val cacheWriteTokens: Int? = null,
) {
    companion object {
        val Zero: TokenUsage = TokenUsage()
    }
}

/**
 * prompt cache 的**四态观测结果**（W9-04）。三态 [TokenUsage.cachedPromptTokens] 回答不了
 * W7-02「OR 免费池恒 0 到底是没命中还是字段没上报」——「整个 usage 末帧没来」与「usage 来了
 * 但没带缓存字段」都落成 `null`，而两态处置相反：前者查传输/末帧，后者查端点能力。
 */
@Serializable
enum class PromptCacheStatus {
    /** 上报了命中量且 > 0。 */
    HIT,

    /** 上报了命中量且 == 0 ⇒ 真没命中，查前缀稳定性。 */
    MISS,

    /** usage 到了，但没有任何一家认识的缓存字段 ⇒ 查端点是否支持上报。W44 窗口边界：
     *  run 级累计窗口下此态只表示「整个 run 从未收到缓存字段」（累计量从不清零 ⇒
     *  报过一次后此态不可达）；per-request 语义见下方 `promptCacheStatus` 观察窗口边界 KDoc。 */
    CACHE_FIELDS_NOT_REPORTED,

    /** 整个 usage 都没观测到（流被截 / 端点不回报）⇒ 查传输与末帧，不是缓存结论。 */
    USAGE_NOT_OBSERVED,
}

/**
 * 四态派生。**唯一口径**，不要在 UI / 日志 / 台账里各自 `?: 0` 重算。
 * @param usageObserved 是否有真实 provider usage 可供判定（不是本地估算兜底）；本地估算必须传 `false`，
 *   否则把「没测」写成「没命中」。W43 口径订正：可传「本次生成」的观测态（`AdapterStreamState` /
 *   `EventReducer`，per-request）或 run 级累计标志（`ContextBudget.cachedLabel` 经 `RunState.usageEverObserved`），
 *   两者都是「是否见过真值」、只是观察窗口不同；本函数只认布尔不区分窗口，累计口径下命中量由调用方带 `(cumulative)` 后缀明示。
 */
fun promptCacheStatus(cachedPromptTokens: Int?, usageObserved: Boolean): PromptCacheStatus = when {
    !usageObserved -> PromptCacheStatus.USAGE_NOT_OBSERVED
    cachedPromptTokens == null -> PromptCacheStatus.CACHE_FIELDS_NOT_REPORTED
    cachedPromptTokens > 0 -> PromptCacheStatus.HIT
    else -> PromptCacheStatus.MISS
}

/**
 * 四态的**观察窗口边界**（W44 补写，不改语义）。[promptCacheStatus] 只认布尔，但窗口不同 ⇒ 四态含义不同：
 * - **per-request 窗口**（`AdapterStreamState` / `EventReducer` 路径）：四态描述**本条请求**，
 *   `CACHE_FIELDS_NOT_REPORTED` = 「本轮报了 usage 但缺缓存字段」（查端点是否支持上报）。
 * - **run 级累计窗口**（`ContextBudget.cachedLabel` 经 `RunState.usageEverObserved` /
 *   `RunState.cachedPromptTokens`，发送前日志点）：`cachedPromptTokens` 只在非 null 时累加、从不清零
 *   ⇒ 整个 run 报过一次缓存字段后 `n/a-fields` 就**结构不可达**；此窗口下 `CACHE_FIELDS_NOT_REPORTED`
 *   只表示「整个 run 从未收到缓存字段」。「本轮缺字段」的 per-request 事实由 `AdapterStreamState` /
 *   `EventReducer` 路径独立表达，两条路径各表各的、不得互相冒充（W43 裁决 + 累计用例钉住）。
 */

/**
 * 缓存命中率，**分母一次钉死**（W9-04；报告1 §二「分母口径」）。口径 = `cachedPromptTokens / (prompt + cacheWriteTokens ?: 0)`。
 * - OpenAI 兼容族 / DeepSeek 归一后的 `prompt` **已包含**命中量，**不**再加一次 `cached`（加了就是双计）；
 * - `cacheWriteTokens` 是独立计费输入，留在分母（deepseek-harness TUI 同口径）；
 * - 未上报命中量 / 分母 <= 0 ⇒ 返回 `null`（**不伪装成 0%**，与三态纪律一致）；
 * - 结果钳制在 `[0, 1]`。⚠️ **这是显示上界，不是「100% 命中」的事实声明**：DeepSeek 平铺族 /
 *   Anthropic 的 `prompt_tokens` 可能**不含**命中量（原始比值 > 1，说明该族分母尚未归一，W11-05 待办），
 *   钳到 1.0 只保证 UI 不显示 600% 荒谬值，不得据此写「命中率 100%」。`null` 的四态归因读 [promptCacheStatus]，
 *   不要拿 `null` 当「缓存全失效」。
 */
fun cacheHitRatio(usage: TokenUsage): Double? {
    val read = usage.cachedPromptTokens ?: return null
    val denominator = usage.prompt + (usage.cacheWriteTokens ?: 0)
    if (denominator <= 0) return null
    return (read.toDouble() / denominator).coerceIn(0.0, 1.0)
}

/**
 * 采样参数。远程侧只有 temperature / topP / maxTokens / stop / reasoningEffort 有效；旧仓的
 * `repetitionPenalty` / `topK` / `mirostat` 是端侧采样器概念，**已删除**（远程不接受，留着
 * 就是永远被忽略的字段，00-brief A1 同一逻辑）。
 */
@Serializable
data class SamplingParams(
    val temperature: Double = 1.0,
    val topP: Double = 1.0,
    /** 单轮输出上限。null = 用端点的 `maxOutputTokens`。 */
    val maxTokens: Int? = null,
    val stop: List<String> = emptyList(),
    /** 未接线，勿用；唯一真值源 = `RemoteEndpoint.reasoningEffort`。 */
    val reasoningEffort: String = "medium",
    val seed: Long? = null,
)
