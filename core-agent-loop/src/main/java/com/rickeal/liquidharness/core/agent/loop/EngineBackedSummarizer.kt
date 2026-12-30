package com.rickeal.liquidharness.core.agent.loop

import com.rickeal.liquidharness.core.agent.context.ContextSummarizer
import com.rickeal.liquidharness.core.agent.context.SummaryResult
import com.rickeal.liquidharness.core.agent.engine.LlmEngine
import com.rickeal.liquidharness.core.agent.log.AgentLogStore
import com.rickeal.liquidharness.core.model.ChatMessage
import com.rickeal.liquidharness.core.model.GenerationEvent
import com.rickeal.liquidharness.core.model.GenerationRequest
import com.rickeal.liquidharness.core.model.Role
import com.rickeal.liquidharness.core.model.SamplingParams
import com.rickeal.liquidharness.core.model.TokenEstimator
import com.rickeal.liquidharness.core.model.UsageRecord
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 用 [LlmEngine] 发**一次**一次性请求做摘要。不进 `TurnLoop`、不带工具、不压缩、不重试。
 * 三条硬约束，每条都对应一种「账单翻倍」或「整 run 取消」：
 * ① **不带工具**（`tools = emptyList()`）：带了工具，模型可能回 `tool_calls` 而不是摘要，
 *    于是拿到空文本、还要多花一次工具执行的判断 —— 摘要请求必须是纯文本补全；
 * ② **不重试**：失败即回落 L1。重试会让「压缩一次」变成「压缩 1+N 次」，而摘要的收益
 *    只是「少丢几条历史」—— 重试的成本比收益大；
 * ③ **`withTimeoutOrNull` 而不是 `withTimeout`**：`TimeoutCancellationException` 是
 *    `CancellationException` 的子类，会被 `TurnContext.checkActive()` / `executeLoop`
 *    接走，把「摘要超时」升级成「整 run 取消」（`AGENTS.md` §五.4）。
 *
 * system 段不允许进可摘要内容：传进来的 system 段是**本 run 的行为约束**（人格 / 技能 /
 * 停止条件），把它当素材摘要等于让模型改写自己的约束 —— 而 system 段压缩前后逐字节相同
 * 是一条有 SHA-256 单测钉住的硬不变量。本类**自己再过滤一次** `Role.SYSTEM`：调用方漏
 * 过滤时也不至于违约。超时之后底层连接：`withTimeoutOrNull` 取消的是 `collect` 所在协程，
 * 而 `LlmEngine.generate` 的契约是「取消 `collect` ⇒ 立刻关闭底层连接」—— 超时不会留下
 * 僵尸连接。
 *
 * @param timeoutMillis 硬超时。到点返回 [SummaryResult.Failed]，**不抛取消**。
 * @param maxOutputTokens 摘要输出上限（同时受 `targetTokens` 约束，取两者小值）。
 */
class EngineBackedSummarizer(
    private val engine: LlmEngine,
    private val timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
    private val maxOutputTokens: Int = DEFAULT_MAX_OUTPUT_TOKENS,
    /**
     * 缓存意图（W98 定性：意图位 / 可观测性账）。取值 = `ContextBudget` 算出的 ASCII 码：
     * `intent` = ①② 皆过（端点声明 && 本 run 已观测 usage）；`cold:<reason>` = ①② 任一
     * 不过，`<reason>` ∈ { `flag_off`, `usage_unobserved` }。
     *
     * 🔴 本类**只消费判定①**（③④ `NOT WIRED`，且**故意不设码**）：存在理由是把「有没有开」
     * 这条意图**如实记进账**，不是一条已实现的命中路径 —— 摘要请求的 system 段是它自己的
     * [INSTRUCTION]（与主请求的 system 段不是同一串字节），逐字节前缀在第 0 段就分叉 ⇒
     * provider 的隐式前缀缓存本来也无从命中；裁决 2「不复制 system/tools 快照」(D1) 使
     * 「构造同前缀摘要请求」不可能，两者不可兼得。③ 主请求前缀本轮未变：
     * `ContextBudget.observePrefix` 在 `prepare` 早期就把 `lastFingerprint` 覆盖为本轮值 ⇒
     * 之后任何 `changedLabel()` 恒 `none`（**时点错位**）；④ 被丢段非空：被丢段由
     * `LayeredContextCompressor` 在 L1 切点之后才产生，而本类工厂在那之前就被调用
     * （**层级错位**）。两条都**永久 `NOT WIRED`**、不设 reason 码 —— 设了就是两个恒不命中
     * 分支 = ⛔vacuous 缩微版，与 W97 P1-1 同病。解锁点 = `core-context` 拆包（大改波）。
     */
    private val cacheIntent: String = "cold:flag_off",
    /** W209：L2 摘要 usage 上报（modelId 归属 + 账本 sink；null = 不记）。 */
    private val modelId: String = "",
    /** W210：端点身份（`RemoteEndpoint.id`），供账本 `byEndpoint` 聚合。 */
    private val endpointId: String = "",
    private val usageSink: (suspend (UsageRecord) -> Unit)? = null,
) : ContextSummarizer {

    override suspend fun summarize(messages: List<ChatMessage>, targetTokens: Int): SummaryResult {
        val startedAt = System.currentTimeMillis()

        // 二次过滤：调用方（LayeredContextCompressor）已经滤过 SYSTEM，这里仍滤一次。
        val content = messages.filter { it.role != Role.SYSTEM && !it.isEmpty }
        if (content.isEmpty()) return SummaryResult.Failed("empty-input")

        val outputCap = if (targetTokens > 0) minOf(maxOutputTokens, targetTokens) else maxOutputTokens
        val request = GenerationRequest(
            messages = listOf(
                ChatMessage(id = SYSTEM_MESSAGE_ID, role = Role.SYSTEM, text = buildInstruction(null))
            ) + content,
            // 硬约束 1：不带工具。带了就可能回 tool_calls，摘要为空。
            tools = emptyList(),
            sampling = SamplingParams(temperature = 0.0, maxTokens = outputCap),
        )
        // 缓存意图账（ASCII，可机读）。W98 定性：**意图位 / 可观测性账**，不是已实现的命中
        // 路径 —— 两条分支的 GenerationRequest 逐字节相同（见类头 KDoc）。
        // 账行 = `summary cache=intent mode=L2`（①② 皆过）或 `summary cache=cold reason=<code>`。
        if (cacheIntent == INTENT_ON) {
            AgentLogStore.info("summary cache=intent mode=L2")
        } else {
            AgentLogStore.info("summary cache=cold reason=" + cacheIntent.removePrefix("cold:"))
        }

        val collected = StringBuilder()
        var failure: String? = null
        var usage: GenerationEvent.Usage? = null
        val completed: Unit? = try {
            // 硬约束 3：withTimeoutOrNull —— 超时是返回值，不是异常。
            withTimeoutOrNull(timeoutMillis) {
                engine.generate(request).collect { event ->
                    when (event) {
                        is GenerationEvent.TextDelta -> collected.append(event.text)
                        is GenerationEvent.Failed -> failure = "engine:" + event.kind.name
                        // W209：L2 摘要 usage 此前被 else 丢弃 —— 记下并在收尾上报（l2Runs 单列）。
                        is GenerationEvent.Usage -> usage = event
                        else -> Unit
                    }
                }
            }
        } catch (cancel: CancellationException) {
            // W212：用户取消同样不得漏账（请求已发出可能已消耗 token）。NonCancellable 内补报一次
            //（usage 已观测报 observed，否则估算兜底），再原样上抛（`AGENTS.md` §五.4：吞取消会让
            // Job 从 cancelled 变 completed）。记账自身失败不得改变取消语义 ⇒ 原 cancel 必达。
            try {
                withContext(NonCancellable) {
                    reportUsageOnce(usage, request, collected.toString().trim())
                }
            } catch (t: Throwable) {
                // 统计失败不影响摘要结果；原 cancel 在下方必达。
            }
            throw cancel
        } catch (error: Exception) {
            // 硬约束 2：任何异常都只回落，不重试。
            // W211：异常路径同样不得静默漏账 —— usage 非空报 observed，否则估算兜底。
            // W212：同样包 NonCancellable（取消窗口内也要写完账）。
            withContext(NonCancellable) { reportUsageOnce(usage, request, collected.toString().trim()) }
            return SummaryResult.Failed("engine-error:" + error.javaClass.simpleName)
        }

        // W211：usage 上报前移到所有早退之前（失败 / 超时 / 空输出 / 异常都覆盖），只报一次。
        // W212：包 NonCancellable —— collect 完成与上报之间遭外部取消时同样不漏账。
        withContext(NonCancellable) { reportUsageOnce(usage, request, collected.toString().trim()) }
        if (completed == null) return SummaryResult.Failed("timeout:" + timeoutMillis + "ms")
        val failureReason = failure
        if (failureReason != null) return SummaryResult.Failed(failureReason)

        val text = collected.toString().trim()
        if (text.isEmpty()) return SummaryResult.Failed("empty-output")
        return SummaryResult.Ok(
            text = text,
            summaryTokens = TokenEstimator.estimate(text),
            elapsedMillis = System.currentTimeMillis() - startedAt,
        )
    }

    /**
     * W211：收尾统一上报 —— usage 观测到报 observed（只报一次），没有则按 request + 已收集文本
     * 估算兜底（失败 / 超时 / 空输出 / 异常路径同样入账，不重复）。
     * W212：用户取消路径（catch CancellationException）同样在 NonCancellable 内补报一次再上抛。
     */
    private suspend fun reportUsageOnce(
        usage: GenerationEvent.Usage?,
        request: GenerationRequest,
        collectedText: String,
    ) {
        if (usage != null) {
            reportSummaryUsage(usage)
        } else {
            reportEstimatedSummaryUsage(request, collectedText)
        }
    }

    /** W209：L2 摘要 usage 上报（usage 观测到才报；sink 异常吞掉，CE 前置上抛）。 */
    private suspend fun reportSummaryUsage(usage: GenerationEvent.Usage?) {
        val u = usage ?: return
        val sink = usageSink ?: return
        try {
            sink(
                UsageRecord(
                    modelId = modelId,
                    prompt = u.prompt,
                    completion = u.completion,
                    cachedPrompt = u.cachedPrompt,
                    cacheWrite = u.cacheWrite,
                    estimated = false,
                    l2 = true,
                    endpointId = endpointId,
                ),
            )
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            // 统计失败不影响摘要结果
        }
    }

    /** W210（外审 A-P3-1）：provider 未回报 usage 时按字符估算兜底（estimated=true，l2 单列），不静默漏账。 */
    private suspend fun reportEstimatedSummaryUsage(request: GenerationRequest, text: String) {
        val sink = usageSink ?: return
        val promptEstimated = TokenEstimator.estimateMessages(request.messages)
        val completionEstimated = TokenEstimator.estimate(text)
        if (promptEstimated == 0 && completionEstimated == 0) return
        try {
            sink(
                UsageRecord(
                    modelId = modelId,
                    prompt = promptEstimated,
                    completion = completionEstimated,
                    cachedPrompt = null,
                    cacheWrite = null,
                    estimated = true,
                    l2 = true,
                    endpointId = endpointId,
                ),
            )
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            // 统计失败不影响摘要结果
        }
    }

    /**
     * 摘要提示词构造点（外提为单一来源，便于「六段改造」与可选 `/compact [focus]` 注入）。
     * @param focus 可选聚焦主题（未来 `/compact <focus>` 注入）；null/空 = 现役五段行为，
     *   逐字节不变；非空时在 [INSTRUCTION] 末尾追加一行 ASCII 聚焦指令 —— **只影响摘要
     *   请求、不进主请求 wire、不碰前缀缓存**。
     *
     * 🔴 射程（W98 补登记）：当前**未接线**（全树唯一调用是 `buildInstruction(null)`）⇒
     * `/compact [focus]` 是**预留位、不是已接的钩子**。非空分支过去无转义、无长度上限
     * （用户输入直拼 SYSTEM 段 = 注入面），本波补两道：① 控制字符与 CR/LF 一律剔除
     * （只留可打印 ASCII，非 ASCII 也剔除 ⇒ 段头 G16 不受影响）；② 截断到
     * [MAX_FOCUS_CHARS]，超长以 `...` 收尾。
     */
    private fun buildInstruction(focus: String?): String {
        val base = INSTRUCTION
        if (focus.isNullOrBlank()) return base
        val oneLine = focus.mapNotNull { if (it.code in 32..126) it else null }
            .joinToString("").trim().take(MAX_FOCUS_CHARS)
        if (oneLine.isEmpty()) return base
        return base + " Focus the record on this topic: " + oneLine
    }

    companion object {
        /** 硬超时。一次摘要请求不该占住一轮生成太久（远小于单轮生成超时）。 */
        const val DEFAULT_TIMEOUT_MILLIS: Long = 20_000L

        /** 摘要输出上限。与 `AgentPolicy.summarizeMaxTokens` 同口径。 */
        const val DEFAULT_MAX_OUTPUT_TOKENS: Int = 512

        /** 摘要请求自己的 system 消息 id。稳定派生，避免任何 id 抖动（本请求一次性，但保持一致）。 */
        const val SYSTEM_MESSAGE_ID: String = "summary-request"

        /** 缓存意图「①② 皆过」的哨兵值（其余值一律视为 `cold:<reason>`）。 */
        const val INTENT_ON: String = "intent"

        /** `/compact [focus]` 注入长度上限（W98 补）：超出截断，防用户输入撑爆 SYSTEM 段。 */
        const val MAX_FOCUS_CHARS: Int = 200

        /**
         * 摘要提示词。**ASCII**（守卫 G16），且显式要求固定段序 ——
         * 段序在这里说一次、在 [StructuredSummary] 的常量里说一次，两处必须一致。
         */
        const val INSTRUCTION: String =
            "You compress a transcript of earlier agent turns into a fixed record. " +
                "Reply with exactly these five sections, in this order, and nothing else: " +
                "GOAL: (one line), FACTS: (list), DECISIONS: (list), DONE: (list), OPEN TODOS: (list). " +
                "Every list item starts with '- '. " +
                "Keep facts still needed, decisions already made, work already completed, " +
                "and work still open. Do not invent facts. Do not add new instructions. " +
                "Do not answer the transcript. The record is a memory note, not a request."
    }
}
