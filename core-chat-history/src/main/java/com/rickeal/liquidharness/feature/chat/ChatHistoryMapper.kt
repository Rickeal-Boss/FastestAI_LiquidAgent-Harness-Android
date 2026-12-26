package com.rickeal.liquidharness.feature.chat

import com.rickeal.liquidharness.core.model.ChatMessage
import com.rickeal.liquidharness.core.model.Role
import com.rickeal.liquidharness.core.model.ToolCall
import com.rickeal.liquidharness.core.model.ToolResult
import com.rickeal.liquidharness.core.model.newId
import com.rickeal.liquidharness.core.chat.ChatBubble
import com.rickeal.liquidharness.core.chat.ChatUiState
import com.rickeal.liquidharness.core.chat.SessionCompression
import com.rickeal.liquidharness.core.chat.ToolTraceStatus

/*
 * 从 UI 气泡重建线上 history。
 *
 * 单独成文件（而不是留在 ChatViewModel 里）是为了守住 feature-chat 的
 * 单文件 500 行闸门（arch-guard G10）。同时它本身是**纯函数**：
 * 输入气泡列表、输出 ChatMessage 列表，零 IO、零协程、零 Android 依赖，
 * 因此可以脱离 ViewModel 单独做 JVM 单测。
 */

/**
 * 视图气泡 → 线上消息（**可能多条**）。
 *
 * ## 这是 W26-04（I1）的修复点
 *
 * W2.6 实测：跨轮从 UI 气泡重建 history 时，`assistant(tool_calls)` 与 `tool(result)` 整段消失
 * —— 模型下一轮**看不到自己调过什么、拿到过什么**，于是重复调用同一工具或凭记忆编事实。
 *
 * 重建规则：MODEL 气泡有轨迹 ⇒ 先 `MODEL(text + toolCalls)` 再逐条 `TOOL(result)`（声明在前、
 * 结果在后）；SKIPPED 轨迹**不重建调用声明**（没有结果，重建会让 `sanitizeForProvider` 补一条
 * 假「结果缺失」）；失败轨迹保留（模型需要知道这条路上次不通）。
 *
 * ## 附件只在**当前轮**发送
 *
 * 历史图片不回灌：请求体体积会随轮次线性膨胀（每张 ~2 MB base64），且多数端点对历史图片无
 * 额外信息增益。历史里只保留文本。
 *
 * ## 跨 run 回灌走 shown（W189 订正 W188 语义注记，W176–W187 审查 §六）
 *
 * TOOL 轨迹的 `output` 取 `trace.result`＝`ToolResult.shown`（`displayOutput ?: output`；
 * W175 起 `ToolResultCommit.truncate` 仅在密钥命中时填脱敏版 `displayOutput`，无命中即原文）：
 * 同 run 多跳由内核 `toolResults` 持有原文供 wire；跨 run 由本函数从气泡物化 shown；
 * 导入不物化 TOOL（`toChatBubbles` 丢弃）⇒ 该面不存在。
 */
internal fun ChatBubble.toHistoryMessages(): List<ChatMessage> {
    if (role == Role.TOOL) return emptyList()
    if (role == Role.SYSTEM) return emptyList()

    val calls = traces
        .filter { it.status != ToolTraceStatus.SKIPPED }
        .map { trace ->
            ToolCall(
                id = trace.id,
                name = trace.name,
                argumentsJson = trace.arguments.ifBlank { "{}" },
            )
        }
    if (text.isBlank() && calls.isEmpty()) return emptyList()

    val head = ChatMessage(role = role, text = text, toolCalls = calls)
    if (calls.isEmpty()) return listOf(head)

    val results = traces
        .filter { it.status != ToolTraceStatus.SKIPPED }
        .map { trace ->
            ToolResult(
                callId = trace.id,
                name = trace.name,
                ok = trace.status == ToolTraceStatus.OK,
                output = if (trace.status == ToolTraceStatus.OK) trace.result.orEmpty() else "",
                errorMessage = if (trace.status == ToolTraceStatus.FAILED) {
                    trace.result.orEmpty().ifBlank { "tool failed" }
                } else {
                    null
                },
                elapsedMillis = trace.elapsedMillis,
            )
        }
    // 每个 tool_call_id 一条 TOOL 消息：OpenAI 兼容族要求一一对应
    // （`OpenAiCompatibleAdapter.messageObjects` 对多结果也是拆成多条）。
    return listOf(head) + results.map { ChatMessage(role = Role.TOOL, toolResults = listOf(it)) }
}

/**
 * 整段气泡 → 线上 history，并支持「手动压缩」的压缩区（W10/S3）。
 *
 * @param compression 非空 = 头锚 `headBubbleCount` 条 + 压缩区之后的气泡 + 尾部摘要。
 *   压缩区段仍留在 [ChatUiState.bubbles] 里给用户读 —— 改变的是「发回模型的字节」，不是
 *   「用户能看到的内容」，两件事必须分开。
 *
 * 压缩区是**气泡级**的：一条 MODEL 气泡可能映射成 `1 + N` 条消息，从消息中间切会把
 * `assistant.tool_calls` 与它的 `tool` 结果拆散 ⇒ 端点 400。气泡边界天然是安全边界。
 *
 * **头锚字节不动** ⇒ 下一次请求的前缀缓存对头锚段仍命中（`cached_tokens > 0` 可观测）。
 * **失效压缩区回落到全量**：找不到 id 只有一种成因（气泡列表被整体换掉 = 新对话/导入，那时
 * compression 本来就被重置）；真不一致时宁可多发一段（可见、可诊断），不静默少发。
 */
fun List<ChatBubble>.toHistoryMessages(compression: SessionCompression? = null): List<ChatMessage> {
    if (compression == null) return flatMap { it.toHistoryMessages() }
    val from = indexOfFirst { it.id == compression.droppedFromId }
    val to = indexOfFirst { it.id == compression.droppedToId }
    if (from < 0 || to < 0 || from < compression.headBubbleCount || to < from) {
        return flatMap { it.toHistoryMessages() }
    }
    val head = subList(0, compression.headBubbleCount.coerceAtMost(size)).flatMap { it.toHistoryMessages() }
    val tail = if (to + 1 <= size) subList(to + 1, size).flatMap { it.toHistoryMessages() } else emptyList()
    val summary = ChatMessage(role = Role.SYSTEM, text = compression.summaryText)
    return head + tail + listOf(summary)
}

/**
 * 线上消息 → 视图气泡（**导入通道的反向映射**）。
 *
 * 只映射 [Role.USER] 与 [Role.MODEL]（`SessionImportParser` 只产出这两种）；其余角色被丢弃
 * 而不是硬塞成气泡。**不带附件**（历史图片不回灌的同一口径）。空正文**不过滤**（调用方已
 * 过滤；再过滤一次会让「气泡数 == 消息数」这条判据在别处悄悄不成立）。
 */
fun List<ChatMessage>.toChatBubbles(): List<ChatBubble> = mapNotNull { message ->
    when (message.role) {
        Role.USER -> ChatBubble(id = newId(), role = Role.USER, text = message.text)
        Role.MODEL -> ChatBubble(id = newId(), role = Role.MODEL, text = message.text)
        else -> null
    }
}
