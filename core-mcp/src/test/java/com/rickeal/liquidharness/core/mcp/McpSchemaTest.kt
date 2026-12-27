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

    /**
     * W196（F-A2）：参数数与枚举封顶 —— 枚举全文进工具声明、每轮都发，病态 schema 不得无界。
     * 必红变异：去掉 `take(McpProtocol.MAX_ENUM_VALUES)` 或 `safeCutChars(..., MAX_ENUM_VALUE_CHARS)` ⇒ 对应断言红。
     */
    @Test
    fun paramsAndEnumValuesAreCapped() {
        val params = (1..(McpProtocol.MAX_PARAMS + 3)).joinToString(",") { "\"p$it\":{\"type\":\"string\"}" }
        assertEquals(McpProtocol.MAX_PARAMS, parseParameters("{\"type\":\"object\",\"properties\":{$params}}").size)

        val longValue = "x".repeat(McpProtocol.MAX_ENUM_VALUE_CHARS + 40)
        val enums = (1..(McpProtocol.MAX_ENUM_VALUES + 5)).joinToString(",") { "\"v$it\"" } + ",\"$longValue\""
        val mode = parseParameters("{\"type\":\"object\",\"properties\":{\"mode\":{\"type\":\"string\",\"enum\":[$enums]}}}").single()
        assertEquals(McpProtocol.MAX_ENUM_VALUES, mode.enumValues.size)
        assertTrue(mode.enumValues.all { it.length <= McpProtocol.MAX_ENUM_VALUE_CHARS }, "超长枚举值必须裁到上限内")
        assertEquals("v1", mode.enumValues.first())
    }

    /** W196（F-A2 附带）：零宽 / 双向控制 / BOM 同剥 —— 远端 description 进审批卡与工具轨迹，RLO 可做视觉伪装。 */
    @Test
    fun cleanTextStripsBidiAndZeroWidthControls() {
        val raw = "ab\u202Acd\u200Bef\uFEFFgh\u2066ij\u202Ckl"
        assertEquals("abcdefghijkl", cleanText(raw, 512))
        assertEquals("abcd", cleanText("ab\u0000cd\r\n", 512), "C0 控制剥除；换行折空格后经 trim（原口径）")
    }
}
