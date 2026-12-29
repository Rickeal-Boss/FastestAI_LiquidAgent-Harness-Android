package com.rickeal.liquidharness.core.design

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** W174：确认/删除路径不得同步提前卸载 LiquidDialog，必须交给 dismiss() 播完出场动画再回调清状态。 */
class DialogExitAnimationWiringTest {

    @Test
    fun confirmAndDeleteButtonsDoNotUnmountBeforeDismissAnimation() {
        val chat = readModule("feature-chat", "ChatScreen.kt")
        val host = chat.substringAfter("private fun CompressConfirmDialogHost").substringBefore("\n@Composable")
        val confirm = host.substringAfter("onConfirm = {").substringBefore("},")
        assertTrue(confirm.contains("onCompressContext(focus)"))
        assertFalse("压缩确认 onConfirm 里提前调 onDismiss() 会立即卸载宿主、丢掉退场动画", confirm.contains("onDismiss()"))

        val mcp = readModule("feature-settings", "McpServerListScreen.kt")
        val mcpBefore = mcp.substringBefore("onDelete(target.id)").substringAfterLast("onClick = {")
        assertTrue(mcpBefore.contains("dismiss()"))
        assertFalse(mcpBefore.contains("pendingDelete = null"))
        assertTrue("W175：删除按钮必须加 acted 守卫防退场动画期间二次触发", mcpBefore.contains("if (!acted)"))
        assertTrue(mcp.contains("var acted by remember(target) { mutableStateOf(false) }"))

        val memory = readModule("feature-settings", "MemoryScreen.kt")
        val memoryBefore = memory.substringBefore("onDelete(target.title)").substringAfterLast("onClick = {")
        assertTrue(memoryBefore.contains("dismiss()"))
        assertFalse(memoryBefore.contains("pendingDelete = null"))
        assertTrue("W175：删除按钮必须加 acted 守卫防退场动画期间二次触发", memoryBefore.contains("if (!acted)"))
        assertTrue(memory.contains("var acted by remember(target) { mutableStateOf(false) }"))

        val sandbox = readModule("feature-tools", "SandboxFilesScreen.kt")
        val sandboxBefore = sandbox.substringBefore("onDelete(target)").substringAfterLast("onClick = {")
        assertTrue(sandboxBefore.contains("dismiss()"))
        assertFalse(sandboxBefore.contains("pendingDelete = null"))
        assertTrue("W175：删除按钮必须加 acted 守卫防退场动画期间二次触发", sandboxBefore.contains("if (!acted)"))
        assertTrue(sandbox.contains("var acted by remember(target) { mutableStateOf(false) }"))

        val endpoint = readModule("feature-chat", "ModelEndpointSheet.kt")
        assertTrue(endpoint.contains("onClick = { dismiss(); onConfirm() },"))
    }

    private fun readModule(module: String, name: String): String {
        val rel = "src/main/java/com/rickeal/liquidharness/" +
            (if (module == "feature-tools") "feature/tools/" else module.removePrefix("feature-") + "/")
        val pkg = when (module) {
            "feature-chat" -> "feature/chat/"
            "feature-settings" -> "feature/settings/"
            else -> "feature/tools/"
        }
        val full = "src/main/java/com/rickeal/liquidharness/$pkg$name"
        // W203 拆分：MCP/Memory 三屏迁 :core-settings-extras（包名保留 feature.settings），
        // 模块目录候选补新模块（包路径不变，仅 Gradle 模块根变化）。
        val moduleDirs = if (module == "feature-settings") listOf(module, "core-settings-extras") else listOf(module)
        val candidates = moduleDirs.flatMap { listOf(File("../$it/$full"), File("$it/$full")) }
        val text = candidates.firstOrNull { it.isFile }?.readText()
        assertNotNull("$module/$name 不可达（已试 $rel）——不得静默跳过", text)
        return text!!
    }
}
