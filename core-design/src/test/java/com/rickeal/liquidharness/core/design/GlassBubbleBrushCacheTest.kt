package com.rickeal.liquidharness.core.design

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W173 F2：GlassBubble 用户气泡渐变 Brush 必须在组合顶层按 colors.accent 记忆化。
 *
 * 根因：流式每 120ms flush 触发重组，旧实现在 `if (isUser)` 分支内直接
 * `Brush.verticalGradient(...)` 无 remember 新建 native LinearGradientShader。
 * 判据为源码钉：remember 必须在 GlassBubble 顶层（先于根 Column / if 分支），
 * `.background(...)` 消费缓存值，且全文件只有这一处 Brush.verticalGradient 构造。
 *
 * 必红变异：去掉 remember 或把 remember 移进 if/lambda ⇒ 本测试红。
 * 判别力边界：文本形态抓不到等价重排；native shader 分配数由真机帧率兜底。
 */
class GlassBubbleBrushCacheTest {

    private fun readSource(): String {
        val candidates = listOf(
            "src/main/java/com/rickeal/liquidharness/core/design/GlassSurface.kt",
            "../core-design/src/main/java/com/rickeal/liquidharness/core/design/GlassSurface.kt",
        )
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull("GlassSurface.kt 源码不可达（已试 $candidates）—— 本钉子不得静默跳过", source)
        return source!!
    }

    @Test
    fun userBubbleGradientIsRememberedAtComposableTopLevel() {
        val source = readSource()
        val start = source.indexOf("fun GlassBubble(")
        assertTrue("GlassBubble 入口不可达", start >= 0)
        val end = source.indexOf("\n}\n", start)
        assertTrue("GlassBubble 函数体边界不可达", end > start)
        val body = source.substring(start, end)

        assertEquals(
            "GlassBubble 内 Brush.verticalGradient 必须且只能构造一次",
            1,
            Regex("Brush\\.verticalGradient\\(").findAll(body).count(),
        )
        assertTrue(
            "Brush.verticalGradient 必须包在 remember(colors.accent) 内",
            Regex("val userBubbleBrush = remember\\(colors\\.accent\\)\\s*\\{\\s*Brush\\.verticalGradient\\(")
                .containsMatchIn(body),
        )
        val rememberAt = body.indexOf("val userBubbleBrush = remember(colors.accent)")
        val columnAt = body.indexOf("\n    Column(")
        val ifUserAt = body.indexOf("if (isUser)")
        assertTrue(
            "remember 必须位于 GlassBubble 组合顶层（根 Column 之前），不得放进 if(isUser) 或 lambda",
            rememberAt > 0 && columnAt > rememberAt && ifUserAt > columnAt,
        )
        assertTrue(
            ".background(...) 必须消费记忆化的 userBubbleBrush",
            body.contains(".background(userBubbleBrush)"),
        )
        assertTrue(
            "渐变两端透明度（0.22f / 0.08f）不得回归",
            body.contains("colors.accent.copy(alpha = 0.22f)") &&
                body.contains("colors.accent.copy(alpha = 0.08f)"),
        )
    }
}
