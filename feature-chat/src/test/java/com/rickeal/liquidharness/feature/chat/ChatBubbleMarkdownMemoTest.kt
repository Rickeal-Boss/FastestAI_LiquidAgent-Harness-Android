package com.rickeal.liquidharness.feature.chat

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * W154-F3：定稿气泡的 Markdown 解析必须记忆化。
 *
 * `ModelBubble` 直接在组合体内调 `bubbleText(...)`（→ `parseMarkdown` 全文扫描）时，
 * 该行任何一次重组（思考折叠 / JSON 检查 / 新气泡入列重排）都会重解析整段文本。
 * 长回答（几 KB）下是可感知的重组开销，也违背「派生值必须 remember」的 Compose 契约。
 */
class ChatBubbleMarkdownMemoTest {

    private fun readSource(): String {
        val candidates = listOf(
            "src/main/java/com/rickeal/liquidharness/feature/chat/ChatBubble.kt",
            "feature-chat/src/main/java/com/rickeal/liquidharness/feature/chat/ChatBubble.kt",
        )
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "ChatBubble.kt 源码不可达（已试 $candidates）—— 本钉子不得静默跳过")
        return source!!
    }

    @Test
    fun bubbleTextIsMemoized() {
        val source = readSource()
        assertTrue(
            source.contains("remember(bubble.text, renderMarkdown)"),
            "Markdown 解析必须 remember(bubble.text, renderMarkdown)（每次重组重解析必红）",
        )
        // 负控：不得残留「组合体内直调」形态（无 remember 包裹的裸调用）。
        assertFalse(
            source.contains("annotatedText = if (bubble.text.isNotBlank()) bubbleText("),
            "不得在组合体内直调 bubbleText（裸调用 = 每次重组重解析必红）",
        )
    }
}
