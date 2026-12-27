package com.rickeal.liquidharness.feature.chat

import java.io.File
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W193 · P3-1(b)：`@`/`/` 技能引用名必须过滤停用技能（与工具面/提示词段同一真值源），且目录读盘走 IO。
 *
 * 为什么是源码钉：`loadSkillNames(container: AppContainer)` 需要 Android `Context` / DataStore，
 * JVM 单测源集没有 Robolectric（见 `AutoCompactDiagnosticsTest` 类头）。过滤语义本身由
 * `core-data` 的 `SkillDisabledToolFaceTest` 承重；本条钉住 `ChatSkillInput` 的接线形态。
 */
class ChatSkillInputDisabledFilterTest {

    @Test
    fun loadSkillNamesReadsDisabledSetAndFiltersIt() {
        val rel = "src/main/java/com/rickeal/liquidharness/feature/chat/ChatSkillInput.kt"
        val source = listOf(File(rel), File("core-chat-state/$rel"))
            .firstOrNull { it.isFile }?.readText()
        assertNotNull("ChatSkillInput.kt 不可达（已试 $rel / core-chat-state/$rel）—— 本钉子不得静默跳过", source)
        val body = functionBody(source!!, "suspend fun loadSkillNames(")
        assertTrue(
            "loadSkillNames 必须现读停用集合（settings.disabledSkills.first()），不能只读未过滤目录：" + body.take(160),
            body.contains("container.settings.disabledSkills.first()"),
        )
        assertTrue("loadSkillNames 必须过滤停用名（filterNot { it in disabled }）", body.contains(".filterNot { it in disabled }"))
        assertTrue(
            "loadSkillNames 的目录读盘必须走 withContext(Dispatchers.IO)（viewModelScope 在 Main）",
            body.contains("withContext(Dispatchers.IO) { container.skills.list() }"),
        )
    }

    private fun functionBody(source: String, header: String): String {
        val start = source.indexOf(header)
        assertTrue("找不到「$header」（源码不可达或被改名）", start >= 0)
        val eq = source.indexOf('=', start)
        val open = source.indexOf('{', if (eq in 0..start + 80) eq else start)
        assertTrue("「$header」后找不到函数体", open >= 0)
        var depth = 0
        for (i in open until source.length) {
            when (source[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return source.substring(open, i + 1)
                }
            }
        }
        throw AssertionError("「$header」函数体未闭合")
    }
}
