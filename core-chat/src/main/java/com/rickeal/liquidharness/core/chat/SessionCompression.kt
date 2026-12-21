package com.rickeal.liquidharness.core.chat

/**
 * W10/S3 会话级压缩的产物描述（尾部摘要前置形态）。
 *
 * 见 [compressBubbles] 类头的「压缩形态」。真值源仍只有 [ChatUiState.bubbles]；
 * 本类是**指针描述**，不是第二份内容。
 *
 * @param headBubbleCount 头锚气泡数（最老 N 条，字节不动 ⇒ 缓存前缀命中延续）。
 * @param droppedFromId 被压段起点气泡 id（含）。
 * @param droppedToId 被压段终点气泡 id（含）。
 * @param summaryText 尾部追加的摘要消息文本（机械模板，零 LLM，ASCII）。
 * @param droppedBubbleCount 被压气泡数（分隔卡「已压缩 N 条」）。
 * @param savingTokens 压缩前 − 压缩后的估算 token。
 */
data class SessionCompression(
    val headBubbleCount: Int,
    val droppedFromId: String,
    val droppedToId: String,
    val summaryText: String,
    val droppedBubbleCount: Int,
    val savingTokens: Int,
)
