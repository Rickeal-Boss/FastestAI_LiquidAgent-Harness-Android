package com.rickeal.liquidharness.feature.chat

import com.rickeal.liquidharness.core.model.safeCutChars
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** W180（P3-4）：附件 chip 名截断必须走代理对安全截断（旧裸 take(8) 在 emoji 名下产出孤立高代理）。 */
class AttachmentChipSafeCutTest {

    @Test
    fun attachmentChipNameUsesProxySafeCut() {
        val rel = "src/main/java/com/rickeal/liquidharness/feature/chat/ChatInputBar.kt"
        val source = listOf(File(rel), File("feature-chat/$rel")).firstOrNull { it.isFile }?.readText()
        assertNotNull("ChatInputBar.kt 不可达（已试 $rel）—— 不得静默跳过", source)
        val text = source!!
        assertTrue("附件 chip 名必须走 safeCutChars（core-model 统一口径）", text.contains("safeCutChars(attachment.name, 8)"))
        assertFalse("不得回退为裸 attachment.name.take(截断)", text.contains("attachment.name.take("))
        assertTrue("必须显式 import safeCutChars", text.contains("import com.rickeal.liquidharness.core.model.safeCutChars"))
        // 行为正控：第 8 码元恰落高代理时不得产出孤立代理项（旧 take(8) 会产出 "abcdefg" + 高代理）。
        val cut = safeCutChars("abcdefg\uD83D\uDCF8.png", 8)
        assertEquals("abcdefg", cut)
        assertFalse("截断结果不得以孤立高代理收尾", cut.lastOrNull()?.isHighSurrogate() == true)
    }
}
