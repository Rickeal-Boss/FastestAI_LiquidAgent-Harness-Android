package com.rickeal.liquidharness.feature.settings

import com.rickeal.liquidharness.core.model.UsageLedger
import com.rickeal.liquidharness.core.model.UsageTotals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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

    private fun read(vararg candidates: String): String {
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull("源码不可达（已试 ${candidates.toList()}）—— 本钉子不得静默跳过", source)
        return source!!
    }
}
