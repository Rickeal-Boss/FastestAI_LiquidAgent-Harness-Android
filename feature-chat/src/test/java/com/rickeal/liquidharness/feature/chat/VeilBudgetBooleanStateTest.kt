package com.rickeal.liquidharness.feature.chat

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W173 F3：IME 动画期 onSizeChanged 不得把 IntSize 写进组合态，只写布尔预算结论。
 *
 * 根因：旧实现 `var contentSize by remember { mutableStateOf(IntSize.Zero) }` 在
 * `.onSizeChanged { contentSize = it }` 写入，IME 起落每次尺寸变化都触发
 * ChatVeiledMessageList 整子树重组，而唯一消费点只是布尔 `veilBudgetAllows(contentSize)`。
 * 改为布尔态后，预算结论不变时的相等写不触发重组。
 *
 * 必红变异：回退成 mutableStateOf(IntSize.Zero) 或 onSizeChanged 直接写 IntSize ⇒ 本测试红。
 * 判别力边界：文本形态不验证实际重组次数；IME 起落重组数由 Compose 重组计数/真机帧率兜底。
 */
class VeilBudgetBooleanStateTest {

    private fun readSource(): String {
        val candidates = listOf(
            "src/main/java/com/rickeal/liquidharness/feature/chat/ChatScreen.kt",
            "../feature-chat/src/main/java/com/rickeal/liquidharness/feature/chat/ChatScreen.kt",
        )
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull("ChatScreen.kt 源码不可达（已试 $candidates）—— 本钉子不得静默跳过", source)
        return source!!
    }

    @Test
    fun imeSizeChangesWriteBooleanBudgetConclusionOnly() {
        val source = readSource()
        val start = source.indexOf("private fun ChatVeiledMessageList(")
        assertTrue("ChatVeiledMessageList 入口不可达", start >= 0)
        val end = source.indexOf("\n}\n", start)
        assertTrue("ChatVeiledMessageList 函数体边界不可达", end > start)
        val body = source.substring(start, end)

        assertTrue(
            "组合态必须收窄为布尔预算结论 veilBudgetOk",
            body.contains("var veilBudgetOk by remember { mutableStateOf(false) }"),
        )
        assertFalse(
            "不得再以 IntSize 作为组合态触发 IME 动画期逐帧重组",
            body.contains("mutableStateOf(IntSize.Zero)") || body.contains("contentSize"),
        )
        assertTrue(
            "veilOn 必须消费布尔预算结论（保留 enableBackdropBlur 降级门）",
            body.contains("val veilOn = LocalGlassConfig.current.enableBackdropBlur && veilBudgetOk"),
        )
        assertTrue(
            "onSizeChanged 必须写 veilBudgetAllows(it) 的布尔结论",
            body.contains(".onSizeChanged { veilBudgetOk = veilBudgetAllows(it) }"),
        )
        assertEquals(
            "ChatVeiledMessageList 内 veilBudgetAllows 只应在 onSizeChanged 调用一次",
            1,
            Regex("veilBudgetAllows\\(").findAll(body).count(),
        )
    }
}
