package com.rickeal.liquidharness.core.mcp

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * W175：远端文本截断（cleanText / description 装配）不得切断 UTF-16 代理对。
 * 孤立高代理在 JSON 编码后是非法转义，部分端点直接 400。
 */
class McpSchemaTest {

    @Test
    fun cleanTextDoesNotSplitSurrogatePair() {
        // limit=10：9 个 'a' + 😀(2 码元) + "bc" ⇒ 截到第 10 码元时末位是 😀 高代理。
        val raw = "a".repeat(9) + "😀bc"
        assertTrue(raw[9].isHighSurrogate(), "正控：切点必须落在高代理上")
        val cleaned = cleanText(raw, 10)
        assertEquals(9, cleaned.length)
        assertFalse(cleaned.last().isHighSurrogate(), "cleanText 不得以孤立高代理收尾")
        assertEquals("a".repeat(9), cleaned)
    }

    @Test
    fun descriptionTruncationDoesNotSplitSurrogatePair() {
        val description = "a".repeat(McpProtocol.MAX_DESCRIPTION - 1) + "😀tail"
        val json = "{\"tools\":[{\"name\":\"echo\",\"description\":\"$description\"}]}"
        val descriptor = parseToolList(json).single()
        val spec = buildToolSpec("srv", descriptor)
        val out = spec.description
        assertFalse(out.last().isHighSurrogate(), "description 不得以孤立高代理收尾")
        assertEquals(McpProtocol.MAX_DESCRIPTION - 1, out.length)
        assertEquals("a".repeat(McpProtocol.MAX_DESCRIPTION - 1), out)
    }
}
