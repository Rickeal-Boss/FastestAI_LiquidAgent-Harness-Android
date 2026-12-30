package com.rickeal.liquidharness.core.design

import java.io.File
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * W213：`GlassConfirmDialog` 确认键染色参数的**源码形态判据**（与 GlassTintCallSitesTest 同族）。
 *
 * 默认参 `confirmTint: GlassTint = GlassTint.Danger` 保持现行为（零回归）；确认键内部
 * `tint = confirmTint` 接通参数 —— 内部写死 Danger（变异 A）或默认参改成别的 tint（变异 B）都红。
 */
class GlassConfirmDialogTintTest {

    @Test
    fun confirmTintDefaultsToDangerAndFeedsTheConfirmButton() {
        val rel = "src/main/java/com/rickeal/liquidharness/core/design/GlassConfirmDialog.kt"
        val source = listOf(File(rel), File("core-design/$rel"))
            .firstOrNull { it.isFile }?.readText()
        assertNotNull(
            source,
            "GlassConfirmDialog.kt 源码不可达（已试两个 cwd 口径）—— 本钉子不得静默跳过",
        )
        val text = source!!
        assertTrue(
            text.contains("confirmTint: GlassTint = GlassTint.Danger"),
            "默认参必须是 confirmTint: GlassTint = GlassTint.Danger（破坏性确认的现行为，零回归）",
        )
        assertTrue(
            text.contains("tint = confirmTint"),
            "确认键必须把 tint 接到 confirmTint（内部写死 GlassTint.Danger = 变异必红）",
        )
    }
}
