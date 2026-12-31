package com.rickeal.liquidharness.ui

import java.io.File
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W196（C2）：抽屉「新建对话」接线（源码钉，同 `RecoveryIoDispatchTest` 口径）。
 *
 * 修前 `AppScaffold` 的 `onNewConversation` 只关抽屉（W3 遗留空动作）—— 点「新建对话」后
 * 当前对话原样留在屏上。修复 = `core-overlay` 的 `LocalDrawerNewConversationTick` 计数信号：
 * 外壳在按钮回调里 `++`，对话页对**进入组合后新来的**计数调 `viewModel.newConversation()`。
 * 必红变异：删掉 `drawerNewConversationTick++` / 删掉 `ChatRoute` 的 `viewModel.newConversation()`
 * 调用 / 把基线比较删掉（重入对话页重复触发）⇒ 对应断言红。
 */
class DrawerNewConversationWiringTest {

    @Test
    fun drawerNewConversationTickIsProvidedAndConsumed() {
        val scaffold = read("src/main/java/com/rickeal/liquidharness/ui/AppScaffold.kt")
        assertTrue(
            "外壳必须 provide LocalDrawerNewConversationTick：$scaffold",
            scaffold.contains("CompositionLocalProvider(LocalDrawerNewConversationTick provides drawerNewConversationTick)"),
        )
        val drawer = read("src/main/java/com/rickeal/liquidharness/core/overlay/ConversationDrawer.kt", "core-overlay")
        assertTrue(
            "抽屉侧必须定义计数信号（compositionLocalOf { 0 }）",
            drawer.contains("val LocalDrawerNewConversationTick = compositionLocalOf { 0 }"),
        )

        val route = read("src/main/java/com/rickeal/liquidharness/ui/ChatRoute.kt")
        assertTrue(
            "对话页必须读取信号并消费",
            route.contains("LocalDrawerNewConversationTick.current") && route.contains("viewModel.newConversation()"),
        )
        assertTrue("必须比较基线（重入对话页不得重复触发新建）", route.contains("if (drawerNewTick != handledDrawerTick)"))
    }

    private fun read(rel: String, module: String = "app-ui"): String {
        val source = listOf(File(rel), File("$module/$rel"), File("../$module/$rel"))
            .firstOrNull { it.isFile }?.readText()
        assertNotNull("$rel 不可达（已试 $rel / $module/$rel）—— 本钉子不得静默跳过", source)
        return source!!
    }
}
