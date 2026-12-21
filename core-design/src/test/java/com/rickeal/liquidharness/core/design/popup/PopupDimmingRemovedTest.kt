package com.rickeal.liquidharness.core.design.popup

import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test

/**
 * W134/B1「去压暗」的**源码形态**判据 —— 与 GlassSplitStructureTest / PressOnlyZeroHitTest
 * 同族：不是行为判据。
 *
 * - 正控：`LiquidPopup` 的全屏根不再含 `.background(colors.glassShadow.copy(alpha = 0.28f))`
 *   弹窗压暗层；面板自身实底（防底层透字，W128）与外点关闭 clickable 必须保留。
 * - 负控：全模块扫描 `glassShadow.copy(alpha = 0.28f)` 命中必须为 0（防被"顺手"恢复）。
 *
 * 必红变异：恢复 scrim 行 ⇒ 用例 2 RED；删外点关闭 clickable ⇒ 用例 1 RED；
 * 删面板实底（退回透明面板 + 无 scrim ⇒ 底层文字穿透）⇒ 用例 1 RED。
 *
 * 判别力边界（如实声明）：文本形态抓不到「等价重写」（如换别的压暗 API）；
 * 语义面由 code review 与真机判据兜底（真机归主批：展开时背景不压暗的观感）。
 */
class PopupDimmingRemovedTest {

    /** Gradle 单测工作目录 = 模块目录；IDE 里可能是仓库根 —— 两个候选都试。 */
    private fun readSource(relative: String): String {
        val candidates = listOf(File(relative), File("core-design/$relative"))
        val source = candidates.firstOrNull { it.isFile }?.readText()
        assertTrue(source != null, "$relative 源码不可达——本钉子不得静默跳过")
        return source!!
    }

    @Test
    fun popupRootKeepsDismissClickAndPanelBackingWithoutScrim() {
        val source = readSource("src/main/java/com/rickeal/liquidharness/core/design/popup/LiquidPopup.kt")
        // 全屏根：外点关闭必须保留（focusable 弹窗的既有契约，删 ⇒ 点外不收）。
        val dismissClick = source.indexOf("onClick = onDismiss")
        assertTrue(
            dismissClick > 0,
            "全屏根的外点关闭 clickable(onClick = onDismiss) 必须保留",
        )
        // 面板实底（W128 防透字）仍在：玻璃退化到 tint+rim，无 scrim 时这是唯一可读性保障。
        assertTrue(
            source.contains("matchParentSize().background("),
            "面板实底必须保留（无 scrim 时面板可读性不依赖压暗）",
        )
        // 压暗源必须删除：面板区之前的全屏根链上不得再挂 glassShadow 压暗。
        // 锚点：全屏根的 fillMaxSize（dismiss clickable 所在的 Box）；取它到面板
        // background 之间的区段 = 全屏根容器体。
        val fillRoot = source.indexOf(".fillMaxSize()")
        val panelBacking = source.indexOf("matchParentSize().background(")
        assertTrue(fillRoot > 0 && panelBacking > fillRoot, "锚点自检：全屏根与面板实底须存在且有序")
        val rootRegion = source.substring(fillRoot, panelBacking)
        assertFalse(
            rootRegion.contains("glassShadow"),
            "全屏根不得再含 scrim 压暗层（恢复 ⇒ 本条必红）",
        )
    }

    @Test
    fun scrimCallSiteHasZeroProductionHits() {
        // 全模块扫描：glassShadow.copy(alpha = 0.28f) 生产命中必须为 0。
        val candidates = listOf(File("src/main"), File("core-design/src/main"))
        val root = candidates.firstOrNull { it.isDirectory }
        assertTrue(root != null, "core-design main 源不可达")
        val hits = root!!.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .flatMap { file ->
                file.readLines().withIndex()
                    .filter { it.value.contains("glassShadow.copy(alpha = 0.28f)") }
                    .map { "${file.path}:${it.index + 1}" }
            }
            .toList()
        assertTrue(
            hits.isEmpty(),
            "glassShadow.copy(alpha = 0.28f) 生产命中应为 0（W134/B1 已删 scrim），实际：$hits",
        )
    }
}
