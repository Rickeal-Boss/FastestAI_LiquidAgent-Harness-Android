package com.rickeal.liquidharness.core.design

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** W166：折叠态思考预览截断纯函数 + 接线钉（流式 flush 不再对整段思考全量 replace / 持续重排 2 行 Text）。 */
class ThinkingPreviewTest {

    private fun readSource(): String {
        val candidates = listOf(
            "src/main/java/com/rickeal/liquidharness/core/design/GlassSurface.kt",
            "../core-design/src/main/java/com/rickeal/liquidharness/core/design/GlassSurface.kt",
        )
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "GlassSurface.kt 源码不可达——本钉子不得静默跳过")
        return source!!
    }

    @Test
    fun thinkingPreviewBoundsWorkAndStabilizesLongThinking() {
        assertTrue(
            THINKING_PREVIEW_MAX_CHARS in 100..240,
            "预览上限须在 100~240 字符（2 行可见 ≈≤120 留余量；过大=流式每 flush 重排，过小=吞字）",
        )
        // 短文本：与旧 replace('\n',' ') 逐字节等价。
        assertEquals("a b c", thinkingPreview("a\nb\nc"), "短思考预览必须与原 replace 等价")
        assertEquals("", thinkingPreview(""), "空思考必须返回空串")
        // 长文本：上限截断 + O(上限) 扫描（不再全量拷贝）。
        val long = buildString { for (i in 0 until 5000) append(if (i % 37 == 0) '\n' else 'x') }
        val preview = thinkingPreview(long)
        assertEquals(THINKING_PREVIEW_MAX_CHARS, preview.length, "超长思考预览必须截断到上限（不再全量拷贝）")
        assertTrue(!preview.contains('\n'), "预览不得含换行（旧语义压成空格）")
        // 稳定性：两条仅上限之后不同的长思考，预览完全相等（⇒ 2 行 Text 入参不变、可跳过重组/重排）。
        assertEquals(
            thinkingPreview(long + "AAAA"),
            thinkingPreview(long + "BBBB"),
            "超过上限的尾部变化不得改变预览串（流式 flush 应可跳过 2 行 Text 重排）",
        )
        // 源码钉：折叠分支必须消费 thinkingPreview（回退全量 replace 必红）；展开分支仍用完整 thinking。
        val source = readSource()
        assertTrue(
            source.contains("text = thinkingPreview(thinking)"),
            "折叠预览必须走 thinkingPreview（全量 replace 回潮必红）",
        )
        assertTrue(
            !source.contains("text = thinking.replace('\\n', ' ')"),
            "折叠分支不得回退 thinking.replace 全量拷贝",
        )
        assertTrue(source.contains("text = thinking,"), "展开分支必须仍渲染完整 thinking（不得被截断）")
    }

    @Test
    fun thinkingPreviewDropsTrailingHighSurrogateAtCut() {
        val cutAtHigh = thinkingPreview("a".repeat(159) + "😀rest")
        assertEquals(159, cutAtHigh.length, "第 160 码元是高代理时必须丢掉，不留孤立代理")
        assertEquals("a".repeat(159), cutAtHigh)
        val intactPair = thinkingPreview("a".repeat(158) + "😀rest")
        assertEquals(160, intactPair.length, "第 159-160 码元恰成完整代理对时必须完整保留")
        assertTrue(intactPair.endsWith("😀"))
    }
}
