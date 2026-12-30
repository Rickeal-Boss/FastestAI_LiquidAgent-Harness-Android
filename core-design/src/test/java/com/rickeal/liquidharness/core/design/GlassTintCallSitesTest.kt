package com.rickeal.liquidharness.core.design

import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.Test

/**
 * W132 按钮与胶囊多色配色的**源码形态判据**（探路件 §八·3/④，v2 裁决版）——
 * 与 [GlassSplitStructureTest]、G22/G23 的调用点钉子同族：不是行为判据。
 *
 * 正控（15 调用点 = 蓝 9 / 橙 2 / 红 4，裁决 2/3 落案）+ 负控两条：
 *  - 发送键仍走 `containerColor` 实心 accent 逃生口（裁决 2 钉现状，防被「顺手统一」）；
 *  - 取消/次级类调用点不带 tint（按文件精确计数钉死，多一处少一处都红）。
 * 另钉分段选中胶囊淡染蓝（裁决 4，`GlassSegmented` 两路径）与 `GlassChip` 选中淡染。
 *
 * 各自的必红变异：
 *  - 任一正控调用点删 `tint = …` ⇒ 对应计数/包含断言 RED；
 *  - 发送键被改成 tint 玻璃 ⇒ 负控 RED；
 *  - 分段/Chip 淡染写回黑白 0.10 ⇒ 形态断言 RED。
 *
 * 判别力边界（如实声明）：文本形态抓不到「等价重排」（如改用本地 val 中转再传参）；
 * 语义面由 code review 与真机判据兜底（真机判据归主批）。
 */
class GlassTintCallSitesTest {

    /** Gradle 单测工作目录 = 模块目录；IDE 里可能是仓库根 —— 两个候选都试。 */
    private fun readModuleSource(moduleDir: String, relative: String): String {
        // W203 拆分：MCP/Memory 三屏迁 :core-settings-extras、诊断域迁 :core-diagnostics
        //（包路径不变，模块根变化）⇒ 模块目录候选补新模块。
        val moduleDirs = when (moduleDir) {
            "feature-settings" -> listOf(moduleDir, "core-settings-extras")
            "feature-chat" -> listOf(moduleDir, "core-diagnostics")
            else -> listOf(moduleDir)
        }
        val candidates = moduleDirs.flatMap { listOf(File("../$it/$relative"), File("$it/$relative")) }
        val source = candidates.firstOrNull { it.isFile }?.readText()
        assertNotNull(
            source,
            "$moduleDir/$relative 源码不可达（已试 ${candidates.joinToString { it.path }}）——" +
                "本钉子必须能读到源码，不得静默跳过",
        )
        return source!!
    }

    private fun count(source: String, needle: String): Int = source.split(needle).size - 1

    // ---- 正控：15 调用点（蓝 9 / 橙 2 / 红 4，逐文件精确计数）----

    @Test
    fun primaryActionCallSitesAreTintedAccent() {
        // 蓝 ×9（主操作：完成/切换/压缩/保存×2/创建/模板/导出/新建会话）
        assertEquals(
            2,
            count(
                readModuleSource(
                    "feature-chat",
                    "src/main/java/com/rickeal/liquidharness/feature/chat/ModelEndpointSheet.kt",
                ),
                "tint = GlassTint.Accent",
            ),
            "ModelEndpointSheet：完成 + 切换确认 = 2 处 Accent",
        )
        assertEquals(
            1,
            count(
                readModuleSource(
                    "feature-chat",
                    "src/main/java/com/rickeal/liquidharness/feature/chat/ChatScreen.kt",
                ),
                "tint = GlassTint.Accent",
            ),
            "ChatScreen：压缩确认 = 1 处 Accent",
        )
        assertEquals(
            1,
            count(
                readModuleSource(
                    "feature-chat",
                    "src/main/java/com/rickeal/liquidharness/feature/chat/ChatParamsSheet.kt",
                ),
                "tint = GlassTint.Accent",
            ),
            "ChatParamsSheet：模板保存 = 1 处 Accent",
        )
        assertEquals(
            1,
            count(
                readModuleSource(
                    "feature-chat",
                    "src/main/java/com/rickeal/liquidharness/feature/chat/DiagnosticsScreen.kt",
                ),
                "tint = GlassTint.Accent",
            ),
            "DiagnosticsScreen：导出 = 1 处 Accent",
        )
        assertEquals(
            1,
            count(
                readModuleSource(
                    "feature-settings",
                    "src/main/java/com/rickeal/liquidharness/feature/settings/EndpointEditScreen.kt",
                ),
                "tint = GlassTint.Accent",
            ),
            "EndpointEditScreen：保存 = 1 处 Accent",
        )
        assertEquals(
            1,
            count(
                readModuleSource(
                    "feature-settings",
                    "src/main/java/com/rickeal/liquidharness/feature/settings/McpServerEditScreen.kt",
                ),
                "tint = GlassTint.Accent",
            ),
            "McpServerEditScreen：保存 = 1 处 Accent",
        )
        assertEquals(
            1,
            count(
                readModuleSource(
                    "feature-skills",
                    "src/main/java/com/rickeal/liquidharness/feature/skills/SkillListScreen.kt",
                ),
                "tint = GlassTint.Accent",
            ),
            "SkillListScreen：创建确认 = 1 处 Accent",
        )
        assertEquals(
            1,
            count(
                readModuleSource(
                    "core-overlay",
                    "src/main/java/com/rickeal/liquidharness/core/overlay/ConversationDrawer.kt",
                ),
                "tint = GlassTint.Accent",
            ),
            "ConversationDrawer：新建会话 = 1 处 Accent",
        )
    }

    @Test
    fun cautiousAndDestructiveCallSitesAreTintedWarningOrDanger() {
        // 橙 ×2（裁决 3：允许一次 + 打开设置）
        val errorPanel = readModuleSource(
            "feature-chat",
            "src/main/java/com/rickeal/liquidharness/feature/chat/ChatErrorPanel.kt",
        )
        assertEquals(1, count(errorPanel, "tint = GlassTint.Warning"), "ChatErrorPanel：允许一次 = 1 处 Warning")
        assertEquals(
            1,
            count(
                readModuleSource(
                    "feature-chat",
                    "src/main/java/com/rickeal/liquidharness/feature/chat/ModelEndpointSheet.kt",
                ),
                "tint = GlassTint.Warning",
            ),
            "ModelEndpointSheet：打开设置 = 1 处 Warning（裁决 3）",
        )
        // 红 ×4（删除 ×3 + 停止运行 —— 现役蓝色语义纠正）
        assertEquals(1, count(errorPanel, "tint = GlassTint.Danger"), "ChatErrorPanel：停止运行 = 1 处 Danger")
        assertEquals(
            1,
            count(
                readModuleSource(
                    "feature-settings",
                    "src/main/java/com/rickeal/liquidharness/feature/settings/EndpointEditScreen.kt",
                ),
                "tint = GlassTint.Danger",
            ),
            "EndpointEditScreen：删除 = 1 处 Danger",
        )
        assertEquals(
            1,
            count(
                readModuleSource(
                    "feature-settings",
                    "src/main/java/com/rickeal/liquidharness/feature/settings/MemoryScreen.kt",
                ),
                "tint = GlassTint.Danger",
            ),
            "MemoryScreen：删除 = 1 处 Danger",
        )
        assertEquals(
            1,
            count(
                readModuleSource(
                    "feature-tools",
                    "src/main/java/com/rickeal/liquidharness/feature/tools/SandboxFilesScreen.kt",
                ),
                "tint = GlassTint.Danger",
            ),
            "SandboxFilesScreen：删除 = 1 处 Danger",
        )
        // W213：确认键染色参数化 —— 内部写死 Danger 的旧锚随 confirmTint 默认参改钉新形态
        // （语义不变：默认仍是 Danger；新形态细节归 GlassConfirmDialogTintTest 钉）。
        assertEquals(
            1,
            count(
                readModuleSource(
                    "core-design",
                    "src/main/java/com/rickeal/liquidharness/core/design/GlassConfirmDialog.kt",
                ),
                "confirmTint: GlassTint = GlassTint.Danger",
            ),
            "GlassConfirmDialog：确认键染色默认参 = 1 处 Danger（W213 参数化后新锚）",
        )
        // W212：MCP 删除确认键补 Danger 染色（此前缺；与 Memory / 沙箱两屏同款）。
        assertEquals(
            1,
            count(
                readModuleSource(
                    "core-settings-extras",
                    "src/main/java/com/rickeal/liquidharness/feature/settings/McpServerListScreen.kt",
                ),
                "tint = GlassTint.Danger",
            ),
            "McpServerListScreen：删除 = 1 处 Danger（W212 补齐）",
        )
    }

    // ---- 负控：发送键维持实心 accent；取消类零 tint ----

    @Test
    fun sendButtonKeepsSolidAccentEscapeHatchAndCancelStaysNeutral() {
        // 负控 1（裁决 2 钉现状）：发送键仍走 GlassIconButton containerColor 实心逃生口，
        // 不在 GlassTint 染色体系内 —— 防被「顺手统一」。
        val inputBar = readModuleSource(
            "feature-chat",
            "src/main/java/com/rickeal/liquidharness/feature/chat/ChatInputBar.kt",
        )
        assertTrue(
            inputBar.contains("containerColor = if (active) colors.accent else colors.accentMuted"),
            "发送键必须维持 containerColor 实心 accent 现状（裁决 2 负控）",
        )
        assertTrue(
            !inputBar.contains("GlassTint"),
            "发送键文件不得引入 GlassTint 染色（裁决 2 负控）",
        )
        // 负控 2：取消/次级类零 tint —— 按文件精确计数把「中性不动 ×11」钉死
        //（多一处 = 有人给取消键上了色；少一处 = 正控被删）。
        assertEquals(
            3,
            count(
                readModuleSource(
                    "feature-chat",
                    "src/main/java/com/rickeal/liquidharness/feature/chat/ModelEndpointSheet.kt",
                ),
                "tint = GlassTint.",
            ),
            "ModelEndpointSheet 恰 3 处 tint（完成/切换=Accent，打开设置=Warning；返回/取消中性）",
        )
        assertEquals(
            2,
            count(
                readModuleSource(
                    "feature-chat",
                    "src/main/java/com/rickeal/liquidharness/feature/chat/ChatErrorPanel.kt",
                ),
                "tint = GlassTint.",
            ),
            "ChatErrorPanel 恰 2 处 tint（允许一次=Warning，停止运行=Danger；拒绝/允许本会话中性）",
        )
        assertEquals(
            2,
            count(
                readModuleSource(
                    "feature-settings",
                    "src/main/java/com/rickeal/liquidharness/feature/settings/EndpointEditScreen.kt",
                ),
                "tint = GlassTint.",
            ),
            "EndpointEditScreen 恰 2 处 tint（保存=Accent，删除=Danger；测试中性）",
        )
    }

    // ---- 裁决 4：分段选中胶囊 + Chip 选中淡染蓝 ----

    @Test
    fun segmentedSelectedPillUsesAccentTintInBothPaths() {
        val source = readModuleSource(
            "core-design",
            "src/main/java/com/rickeal/liquidharness/core/design/GlassSegmented.kt",
        )
        // 正常路径：黑白 0.10 对比层 → accent 0.20 淡染（裁决 4）。
        assertTrue(
            source.contains("colors.accent.copy(alpha = 0.20f)"),
            "分段选中胶囊必须淡染蓝（colors.accent.copy(alpha = 0.20f)，裁决 4）；写回黑白 0.10 ⇒ 本条必红",
        )
        assertTrue(
            !source.contains("Color.White.copy(alpha = 0.10f)") &&
                !source.contains("Color.Black.copy(alpha = 0.10f)"),
            "分段选中胶囊不得回退黑白 0.10 对比层（裁决 4）",
        )
        // 退化路径（enableBackdropBlur=false）：填充同样 accent 0.20（1:1 换色）。
        assertEquals(
            2,
            count(source, "colors.accent.copy(alpha = 0.20f)"),
            "分段淡染两路径（正常 + 退化）各 1 处 accent 0.20",
        )
    }

    @Test
    fun glassChipSelectedUsesAccentTint() {
        val source = readModuleSource(
            "core-design",
            "src/main/java/com/rickeal/liquidharness/core/design/GlassChip.kt",
        )
        assertTrue(
            source.contains("colors.accent.copy(alpha = 0.20f)"),
            "GlassChip 选中态必须淡染蓝（裁决 4，与分段同色系）",
        )
        // 运行时配套钉：染色管线必须尊重 tint 自带 alpha（minOf 上限语义）。
        // 写回固定 0.92 替换（丢 minOf）⇒ 淡染 0.20 被强改实心蓝、onGlass 墨字
        // 对比度塌陷 —— 本条必红（文本形态抓运行时语义的唯一抓手，深度复查补）。
        // W144 修复批拆分后染色管线在 GlassRenderCache.kt（G10/G11 守门）。
        val pipeline = readModuleSource(
            "core-design",
            "src/main/java/com/rickeal/liquidharness/core/design/GlassRenderCache.kt",
        )
        assertTrue(
            pipeline.contains("minOf(tint.alpha, GLASS_TINT_FILL_ALPHA)"),
            "染色管线必须 minOf(tint.alpha, GLASS_TINT_FILL_ALPHA) 上限语义（保 GlassChip 淡染 0.20）；写回固定替换必红",
        )
    }
}
