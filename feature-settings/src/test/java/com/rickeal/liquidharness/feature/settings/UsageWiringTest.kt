package com.rickeal.liquidharness.feature.settings

import com.rickeal.liquidharness.core.model.RecentUsageEntry
import com.rickeal.liquidharness.core.model.UsageLedger
import com.rickeal.liquidharness.core.model.UsageTotals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** W206：Token 用量接线判据（设置页入口 → 路由 → 屏；AppContainer 账本装配 → AgentRunner sink）。 */
class UsageWiringTest {

    @Test
    fun usageModelRowsSortByTotalDescending() {
        val ledger = UsageLedger(
            byModel = mapOf(
                "small" to UsageTotals(prompt = 10, completion = 1),
                "big" to UsageTotals(prompt = 1000, completion = 50),
                "mid" to UsageTotals(prompt = 200, completion = 20),
            ),
        )
        assertEquals(listOf("big", "mid", "small"), usageModelRows(ledger).map { it.first })
    }

    @Test
    fun usageScreenIsWiredIntoTheSettingsGraph() {
        val route = read(
            "src/main/java/com/rickeal/liquidharness/feature/settings/SettingsRoute.kt",
            "feature-settings/src/main/java/com/rickeal/liquidharness/feature/settings/SettingsRoute.kt",
        )
        assertTrue("设置页入口必须导航到 UsageRoute", route.contains("onOpenUsage = { navController.navigate(UsageRoute.ROUTE) }"))
        assertTrue("UsageRoute 必须有 composable 注册", route.contains("composable(route = UsageRoute.ROUTE)"))
        assertTrue("路由必须渲染 UsageScreen", route.contains("UsageScreen("))
        assertTrue("路由必须构造 UsageViewModel", route.contains("UsageViewModel.Factory(container)"))
        val screen = read(
            "src/main/java/com/rickeal/liquidharness/feature/settings/SettingsScreen.kt",
            "feature-settings/src/main/java/com/rickeal/liquidharness/feature/settings/SettingsScreen.kt",
        )
        assertTrue("SettingsScreen 必须暴露 onOpenUsage 参数", screen.contains("onOpenUsage: (() -> Unit)? = null"))
        assertTrue("能力分组必须渲染 Token 用量入口行", screen.contains("R.string.settings_manage_usage"))
    }

    @Test
    fun appContainerWiresUsageSinkIntoAgentRunner() {
        val container = read(
            "../core-data/src/main/java/com/rickeal/liquidharness/core/data/AppContainer.kt",
            "core-data/src/main/java/com/rickeal/liquidharness/core/data/AppContainer.kt",
        )
        assertTrue("AppContainer 必须装配 usage 账本", container.contains("val usage: FileUsageStore = FileUsageStore(jsonFiles)"))
        assertTrue("AgentRunner 构造必须接 usage sink", container.contains("usageSink = { usage.record(it) }"))
        val runner = read(
            "../core-agent-loop/src/main/java/com/rickeal/liquidharness/core/agent/AgentRunner.kt",
            "core-agent-loop/src/main/java/com/rickeal/liquidharness/core/agent/AgentRunner.kt",
        )
        assertTrue("AgentRunner 必须持有 usageSink 参数", runner.contains("usageSink"))
        // W207（W206 审查 P2-3）+ W209 加固：reportUsage 必须在 finally 的 NonCancellable
        // + IO 块内（三阶位置钉：finally → withContext → reportUsage；移出即取消路径用量丢失）。
        val finallyIdx = runner.indexOf("} finally {")
        val ncIdx = runner.indexOf("withContext(NonCancellable + Dispatchers.IO)", finallyIdx)
        val reportIdx = runner.indexOf("reportUsage(", ncIdx)
        assertTrue(
            "reportUsage 必须在 finally 的 NonCancellable 块内（移出块 / 移出 finally 即 red）",
            finallyIdx >= 0 && ncIdx > finallyIdx && reportIdx > ncIdx && reportIdx - ncIdx < 600,
        )
    }

    /** W210：L2-only 账本不是空（空态判据 runs + l2Runs 双条件）。 */
    @Test
    fun usageEmptyStateRequiresNoRunsAndNoL2() {
        assertTrue(usageIsEmpty(UsageLedger()))
        assertTrue(!usageIsEmpty(UsageLedger(total = UsageTotals(l2Runs = 1, prompt = 10))))
        assertTrue(!usageIsEmpty(UsageLedger(total = UsageTotals(runs = 1, prompt = 10))))
    }

    /** W210：按端点行按总用量降序（纯函数）。 */
    @Test
    fun usageEndpointRowsSortByTotalDescending() {
        val ledger = UsageLedger(
            byEndpoint = mapOf(
                "ep-small" to UsageTotals(prompt = 10),
                "ep-big" to UsageTotals(prompt = 100),
            ),
        )
        assertEquals(listOf("ep-big", "ep-small"), usageEndpointRows(ledger).map { it.first })
    }

    /** W210：清空 / 导出接线（route 传回调；screen 有确认框）。 */
    @Test
    fun usageClearAndExportWiredIntoTheRoute() {
        val route = read(
            "src/main/java/com/rickeal/liquidharness/feature/settings/SettingsRoute.kt",
            "feature-settings/src/main/java/com/rickeal/liquidharness/feature/settings/SettingsRoute.kt",
        )
        assertTrue("路由必须传 onClear", route.contains("onClear = viewModel::clear"))
        assertTrue("路由必须接线导出回调", route.contains("viewModel.export"))
        assertTrue("路由必须透传 endpointLabels", route.contains("endpointLabels = state.endpointLabels"))
        val screen = read(
            "src/main/java/com/rickeal/liquidharness/feature/settings/UsageScreen.kt",
            "feature-settings/src/main/java/com/rickeal/liquidharness/feature/settings/UsageScreen.kt",
        )
        assertTrue("清空必须走共享确认弹窗", screen.contains("GlassConfirmDialog("))
        assertTrue("清空确认框标题必须走字符串资源", screen.contains("R.string.settings_usage_clear_confirm_title"))
    }

    /** W211：端点标签解析 —— 已知端点→标签、未知→null、空白标签→null。 */
    @Test
    fun usageEndpointLabelResolvesKnownAndRejectsBlank() {
        val labels = mapOf("ep-1" to "Primary", "ep-blank" to "   ")
        assertEquals("Primary", usageEndpointLabel("ep-1", labels))
        assertNull(usageEndpointLabel("ep-unknown", labels))
        assertNull(usageEndpointLabel("ep-blank", labels))
        assertNull(usageEndpointLabel("ep-1", emptyMap()))
    }

    /** W211：最近明细按新在上（账本时间升序反转）。 */
    @Test
    fun usageRecentRowsPutsNewestFirst() {
        val entries = listOf(
            RecentUsageEntry(atMillis = 1L, modelId = "old", prompt = 1, completion = 1),
            RecentUsageEntry(atMillis = 2L, modelId = "new", prompt = 2, completion = 2),
        )
        assertEquals(listOf("new", "old"), usageRecentRows(entries).map { it.modelId })
    }

    /** W211：导出失败 Toast 必须走专用字符串键。 */
    @Test
    fun exportFailureToastUsesDedicatedString() {
        val route = read(
            "src/main/java/com/rickeal/liquidharness/feature/settings/SettingsRoute.kt",
            "feature-settings/src/main/java/com/rickeal/liquidharness/feature/settings/SettingsRoute.kt",
        )
        assertTrue(
            "导出失败 Toast 必须走 R.string.settings_usage_export_failed",
            route.contains("R.string.settings_usage_export_failed"),
        )
    }

    /** W211：UsageScreen 两个顶栏按钮都带 enabled = !loading（源码锚）。 */
    @Test
    fun usageScreenTopBarButtonsDisabledWhileLoading() {
        val screen = read(
            "src/main/java/com/rickeal/liquidharness/feature/settings/UsageScreen.kt",
            "feature-settings/src/main/java/com/rickeal/liquidharness/feature/settings/UsageScreen.kt",
        )
        val enabledCount = Regex("enabled = !loading").findAll(screen).count()
        assertEquals("导出与清空两个顶栏按钮都必须带 enabled = !loading", 2, enabledCount)
    }

    /** W213：顶栏两个动作必须走 GlassIconButton 内容插槽（M3 TextButton 退场，源码锚）。 */
    @Test
    fun usageTopBarActionsUseGlassButtons() {
        // W197 m03 同型教训：剥整行 `//` 注释再匹配，防注释字样被当成调用点（假红 / 假绿双向）。
        val screen = read(
            "src/main/java/com/rickeal/liquidharness/feature/settings/UsageScreen.kt",
            "feature-settings/src/main/java/com/rickeal/liquidharness/feature/settings/UsageScreen.kt",
        ).lines().filterNot { it.trimStart().startsWith("//") }.joinToString("\n")
        val glassCount = screen.split("GlassIconButton(").size - 1
        assertTrue(
            "顶栏动作必须用 GlassIconButton（返回 + 导出 + 清空 ≥ 3 处，实测 $glassCount）",
            glassCount >= 3,
        )
        assertTrue(
            "顶栏不得再走 M3 TextButton（玻璃化收口后复发 = 变异必红）",
            !screen.contains("TextButton(") && !screen.contains("import androidx.compose.material3.TextButton"),
        )
    }

    /** W211：导出瞬间必须重读盘（container.usage.snapshot()，源码锚）。 */
    @Test
    fun exportReadsFreshSnapshotAtExportTime() {
        val viewModel = read(
            "src/main/java/com/rickeal/liquidharness/feature/settings/UsageViewModel.kt",
            "feature-settings/src/main/java/com/rickeal/liquidharness/feature/settings/UsageViewModel.kt",
        )
        assertTrue(
            "导出必须用 container.usage.snapshot() 重读盘",
            viewModel.contains("UsageExporter.write(container.diagnosticsDir(), container.usage.snapshot())"),
        )
    }

    /** W212：脚注必须说明 estimatedRuns 口径（「含估算 N 次」只统计对话 run；L2 估算只计入摘要次数）。 */
    @Test
    fun usageFootnoteExplainsEstimatedRunsScope() {
        val strings = read(
            "src/main/res/values/strings.xml",
            "feature-settings/src/main/res/values/strings.xml",
        )
        assertTrue(
            "脚注必须说明「含估算 N 次」只统计对话 run（W211 外审 P3-3 口径说明）",
            strings.contains("只统计对话 run") && strings.contains("只计入摘要次数"),
        )
    }

    private fun read(vararg candidates: String): String {
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull("源码不可达（已试 ${candidates.toList()}）—— 本钉子不得静默跳过", source)
        return source!!
    }
}
