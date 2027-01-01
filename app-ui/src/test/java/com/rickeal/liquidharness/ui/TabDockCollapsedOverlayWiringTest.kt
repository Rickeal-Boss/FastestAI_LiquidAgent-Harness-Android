package com.rickeal.liquidharness.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * W222 源码形态判据：坞收起态视口让位单源（TabDockCollapsedOverlay）+ 十页视口内缩接线钉。
 *
 * 背景（W221 外审 P3-A / P3-2）：收起态坞按钮（56dp + 10dp）悬浮在内容上，同形态页面
 * 未做视口内缩 ⇒ 末卡行内控件（删除钮 / 开关）被实心按钮盖住；W221 只修了端点两页，
 * 且内缩量是内联算式（TabDockButtonSize + TabDockButtonBottomMargin）。W222 把让位收口到
 * core-design 单源常量 TabDockCollapsedOverlay（= 56 + 10 = 66dp，单源派生），十页统一
 * 「视口 `.padding(bottom = TabDockCollapsedOverlay)`（挂滚动容器之外）」；contentPadding
 * 尾留白（12dp + LocalBottomBarOverlay）一律不动 —— 展开态玻璃面板带按叠层语义穿过
 * （P4-A 收起态滚到底留白偏多登记不修，见常量 KDoc 的双态双语义契约）。
 *
 * W221 的教训：两处内缩改 0.dp 后 feature-settings 单测全绿 —— 纯 UI 几何没有 JVM
 * 行为判据可写，源码形态钉是这类回归的唯一机器判据（本文件沿用 TabDockHostGeometryTest
 * 的多候选路径读源码约定）。形态判据边界（如实声明）：抓不到「等价改写」（换常量别名、
 * 提取函数），钉的是「删任一页视口内缩 / 回退内联算式 / 提供点双态化复活」三条回归路径。
 * 锚定用行首形态（`(?m)^[ \t]*\.padding\(...)`），不用裸子串 —— 注释 / 文档提及同名字串
 * 不算命中（W138 教训：裸 indexOf 会被函数定义自身的同名字串满足）。
 */
class TabDockCollapsedOverlayWiringTest {

    private fun readSource(vararg candidates: String): String {
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "源码不可达（已试 ${candidates.toList()}）—— 本钉子不得静默跳过")
        return source!!
    }

    /** Gradle 单测工作目录 = app 模块目录；IDE 里可能是仓库根 —— 两个候选都试（同 TabDockHostGeometryTest）。 */
    private fun moduleSource(module: String, relative: String): String =
        readSource("../$module/$relative", "$module/$relative")

    /** 视口内缩的行首命中数：注释 / 文档提及同名字串不算（裸子串会假绿，W138 教训）。 */
    private fun insetLineCount(source: String): Int =
        Regex("""(?m)^[ \t]*\.padding\(bottom = TabDockCollapsedOverlay\),?$""").findAll(source).count()

    private fun assertImported(source: String, label: String) {
        assertTrue(
            source.contains("import com.rickeal.liquidharness.core.design.TabDockCollapsedOverlay"),
            "$label 必须显式 import TabDockCollapsedOverlay（防用点被改成本地常量 / 死 import 漂移）",
        )
    }

    /** LazyColumn 页通用钉：视口内缩恰 1 处、挂在 LazyColumn modifier 上（contentPadding 之前）。 */
    private fun assertLazyColumnInset(source: String, label: String) {
        assertEquals(
            1,
            insetLineCount(source),
            "$label：视口内缩必须恰 1 处（删该行 = 收起态遮挡回归，必红）",
        )
        val viewport = source.indexOf(".padding(bottom = TabDockCollapsedOverlay)")
        val contentPadding = source.indexOf("contentPadding = PaddingValues(")
        assertTrue(
            viewport in 0 until contentPadding,
            "$label：视口内缩必须挂在 LazyColumn modifier 上（contentPadding 之前）；" +
                "只垫 contentPadding = 内容仍渲染在实心按钮后面",
        )
        assertImported(source, label)
    }

    /** verticalScroll 页通用钉：视口内缩恰 1 处、挂在 verticalScroll 之前（滚动容器之外）。 */
    private fun assertScrollInset(source: String, label: String, scrollAnchor: String) {
        assertEquals(
            1,
            insetLineCount(source),
            "$label：视口内缩必须恰 1 处（删该行 = 收起态遮挡回归，必红）",
        )
        val viewport = source.indexOf(".padding(bottom = TabDockCollapsedOverlay)")
        val scroll = source.indexOf(scrollAnchor)
        assertTrue(
            viewport in 0 until scroll,
            "$label：视口内缩必须挂在 $scrollAnchor 之前（滚动容器之外）；挂在之内 = 内容仍渲染在实心按钮后面",
        )
        assertImported(source, label)
    }

    /** 单源常量钉：让位量必须 = 坞按钮两常量之和（单源派生），KDoc 必须记载双态双语义契约。 */
    @Test
    fun collapsedOverlayConstantBindsDockButtonGeometry() {
        val source = moduleSource(
            "core-design",
            "src/main/java/com/rickeal/liquidharness/core/design/GlassScaffold.kt",
        )
        assertTrue(
            source.contains("val TabDockCollapsedOverlay = TabDockButtonSize + TabDockButtonBottomMargin"),
            "单源常量必须 = TabDockButtonSize + TabDockButtonBottomMargin（56+10；写死 66dp 或换算式 = 双源漂移必红）",
        )
        assertTrue(
            source.contains("双态双语义契约"),
            "常量 KDoc 必须记载双态双语义契约（收起视口内缩 / 展开 contentPadding 叠层）—— 契约只活在口头会被忘掉",
        )
    }

    /** 提供点钉：LocalBottomBarOverlay 必须保持单值 84dp 语义（W222 裁决否决按坞目标态双态化）。 */
    @Test
    fun appScaffoldKeepsSingleValueOverlayProvision() {
        val source = moduleSource("app-ui", "src/main/java/com/rickeal/liquidharness/ui/AppScaffold.kt")
        assertTrue(
            source.contains("LocalBottomBarOverlay provides if (tabPlacement == TabBarPlacement.Bottom) 84.dp else 0.dp"),
            "LocalBottomBarOverlay 必须保持单值 84dp 语义（双态化会让 FAB / 输入栏锚 / 渐隐带 / veil 全壳跳变）",
        )
        assertFalse(
            source.contains("bottomBarOverlayValue"),
            "不得复活按坞目标态的双态提供函数（W222 裁决否决；复活必红）",
        )
    }

    @Test
    fun settingsScreenInsetsViewportBeforeScroll() {
        val source = moduleSource(
            "feature-settings",
            "src/main/java/com/rickeal/liquidharness/feature/settings/SettingsScreen.kt",
        )
        assertScrollInset(source, "设置页", ".verticalScroll(scrollState)")
    }

    @Test
    fun skillListScreenInsetsViewportOutsideContentPadding() {
        val source = moduleSource(
            "feature-skills",
            "src/main/java/com/rickeal/liquidharness/feature/skills/SkillListScreen.kt",
        )
        assertLazyColumnInset(source, "技能列表")
    }

    @Test
    fun usageScreenInsetsViewportOutsideContentPadding() {
        val source = moduleSource(
            "feature-settings",
            "src/main/java/com/rickeal/liquidharness/feature/settings/UsageScreen.kt",
        )
        assertLazyColumnInset(source, "用量页")
    }

    @Test
    fun mcpServerListScreenInsetsViewportOutsideContentPadding() {
        val source = moduleSource(
            "core-settings-extras",
            "src/main/java/com/rickeal/liquidharness/feature/settings/McpServerListScreen.kt",
        )
        assertLazyColumnInset(source, "MCP 列表")
    }

    @Test
    fun mcpServerEditScreenInsetsViewportBeforeScroll() {
        val source = moduleSource(
            "core-settings-extras",
            "src/main/java/com/rickeal/liquidharness/feature/settings/McpServerEditScreen.kt",
        )
        assertScrollInset(source, "MCP 编辑", ".verticalScroll(rememberScrollState())")
    }

    @Test
    fun memoryScreenInsetsViewportOutsideContentPadding() {
        val source = moduleSource(
            "core-settings-extras",
            "src/main/java/com/rickeal/liquidharness/feature/settings/MemoryScreen.kt",
        )
        assertLazyColumnInset(source, "记忆页")
    }

    @Test
    fun toolsScreenInsetsViewportOutsideContentPadding() {
        val source = moduleSource(
            "feature-tools",
            "src/main/java/com/rickeal/liquidharness/feature/tools/ToolsScreen.kt",
        )
        assertLazyColumnInset(source, "工具页")
    }

    @Test
    fun sandboxFilesScreenInsetsViewportOutsideContentPadding() {
        val source = moduleSource(
            "feature-tools",
            "src/main/java/com/rickeal/liquidharness/feature/tools/SandboxFilesScreen.kt",
        )
        assertLazyColumnInset(source, "沙箱文件页")
    }

    /** 端点两页（W221 已修页）：内联算式必须换成单源常量（纯改名，W221 真机 bounds 结论不失效）。 */
    @Test
    fun endpointListScreenInsetsViaCollapsedOverlay() {
        val source = moduleSource(
            "feature-settings",
            "src/main/java/com/rickeal/liquidharness/feature/settings/EndpointListScreen.kt",
        )
        assertLazyColumnInset(source, "端点列表")
        assertFalse(
            source.contains("TabDockButtonSize + TabDockButtonBottomMargin"),
            "端点列表不得回退内联算式（W222 单源化：让位量改读 TabDockCollapsedOverlay）",
        )
    }

    @Test
    fun endpointEditScreenInsetsViaCollapsedOverlay() {
        val source = moduleSource(
            "feature-settings",
            "src/main/java/com/rickeal/liquidharness/feature/settings/EndpointEditScreen.kt",
        )
        assertScrollInset(source, "端点编辑", ".verticalScroll(scrollState)")
        assertFalse(
            source.contains("TabDockButtonSize + TabDockButtonBottomMargin"),
            "端点编辑不得回退内联算式（W222 单源化：让位量改读 TabDockCollapsedOverlay）",
        )
    }
}
