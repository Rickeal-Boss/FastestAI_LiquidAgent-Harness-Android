package com.rickeal.liquidharness.core.agent.tool

import com.rickeal.liquidharness.core.model.safeCutChars
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** W174：工具侧字符串截断不切断 UTF-16 代理对，且 4 个工具写点统一消费 [safeCutChars]。 */
class SafeCutCharsTest {

    @Test
    fun safeCutCharsDropsOnlyOrphanHighSurrogate() {
        // 切点恰好落在 😀 高代理上（index 9 为高代理，limit=10 取到高代理后结束）⇒ 退一格保留 9 个 'a'。
        val split = "a".repeat(9) + "😀bc"
        assertEquals(11, split.indexOf('b'), "正控：前置字符串构造含代理对")
        assertEquals("a".repeat(9), safeCutChars(split, 10))
        // 完整代理对落在界内 ⇒ 原样保留两个码元。
        assertEquals("a".repeat(8) + "😀", safeCutChars("a".repeat(8) + "😀bc", 10))
        // ASCII 与短串不变。
        assertEquals("abcd", safeCutChars("abcd", 10))
        assertEquals("", safeCutChars("abcd", 0))
    }

    @Test
    fun fourToolsConsumeSafeCutCharsWithoutRawSubstringCut() {
        val files = listOf("MemoryTools.kt", "PlanTools.kt", "SkillTools.kt", "SpeakTool.kt")
        for (name in files) {
            val rel = "src/main/java/com/rickeal/liquidharness/core/agent/tool/tools/$name"
            val source = listOf(File(rel), File("core-agent/$rel")).firstOrNull { it.isFile }?.readText()
            assertNotNull(source, "$name 源码不可达（已试 $rel）——不得静默跳过")
            assertTrue(source.contains("safeCutChars("), "$name 必须调用 safeCutChars 截断")
            assertFalse(source.contains(".substring(0,"), "$name 不得回退裸 substring(0, 切代理对")
        }
    }
}
