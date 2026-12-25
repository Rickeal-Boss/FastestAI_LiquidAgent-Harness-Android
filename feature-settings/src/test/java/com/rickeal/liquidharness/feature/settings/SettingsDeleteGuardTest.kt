package com.rickeal.liquidharness.feature.settings

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * W181：端点删除的失败处理 / 二次确认，以及 Extras 写失败契约（源码钉）。
 *
 * 修复面（各条负控 = 变异必红）：
 * 1. `SettingsViewModel.delete` 捕获 `EndpointSaveException` / `IOException` 写 `deleteError`，
 *    且 `onDone()` 只在成功路径（旧实现不捕获 ⇒ 写盘失败崩应用；编辑页先 pop 再删）。
 * 2. 编辑页退栈只走 `viewModel.delete(id) { popBackStack() }` 完成回调。
 * 3. 列表页与编辑页删除先生成 `pendingDelete` 并经共享 `GlassConfirmDialog` 二次确认
 *    （MCP / 记忆 / 沙箱页均有确认，端点页此前误触即不可恢复地删掉密钥）。
 * 4. 共享确认弹窗遵守 W174/W175：`acted` 守卫 + 先 `dismiss()` 再 `onConfirm()`。
 * 5. `ExtrasViewModel` 写失败不再被 `runIgnoringCancellation` 吞掉（头注「写失败 ⇒ error」），
 *    `MemoryScreen` 渲染 error。
 */
class SettingsDeleteGuardTest {

    @Test
    fun deleteCatchesFailuresAndRunsOnDoneOnlyAfterSuccess() {
        val body = bodyOf(settingsFile("SettingsViewModel.kt"), "fun delete(id: String, onDone: () -> Unit = {})")
        val tryIdx = body.indexOf("try {")
        val callIdx = body.indexOf("container.deleteEndpoint(id)")
        val doneIdx = body.indexOf("onDone()")
        val firstCatch = body.indexOf("catch (")
        assertTrue("delete 必须用 try 包住 container.deleteEndpoint(id)（旧实现不捕获 ⇒ 写盘失败崩应用）", tryIdx >= 0 && callIdx > tryIdx)
        assertTrue("onDone 只能在删除成功后调用", doneIdx > callIdx)
        assertTrue("onDone 必须在第一个 catch 之前（失败不得退栈）", firstCatch > 0 && doneIdx < firstCatch)
        assertTrue("EndpointSaveException 必须把错误码写进 deleteError", body.contains("deleteError = e.error"))
        assertTrue("IOException 必须降级成 SAVE_FAILED 上屏", body.contains("EndpointSaveError.SAVE_FAILED"))
        assertTrue("delete 开头必须清掉上次 deleteError", body.contains("deleteError = null"))
    }

    @Test
    fun editRoutePopsOnlyThroughDeleteSuccessCallback() {
        val route = settingsFile("SettingsRoute.kt")
        assertTrue(
            "编辑页删除必须走 viewModel.delete(id) { popBackStack() }（成功回调才退栈）",
            route.contains("onDelete = { id -> viewModel.delete(id) { navController.popBackStack() } },"),
        )
        val endpointGraph = route.substringAfter("private fun NavGraphBuilder.endpointGraph(")
        assertTrue("端点子图不得保留「先 delete 再独立 popBackStack」两段式", !endpointGraph.contains("viewModel.delete(id)\n"))
    }

    @Test
    fun endpointListAndEditConfirmBeforeDelete() {
        val list = settingsFile("EndpointListScreen.kt")
        assertTrue("列表页删除 chip 只记 pendingDelete（不得直接调 onDelete(endpoint.id)）", list.contains("onDelete = { pendingDelete = endpoint }"))
        assertTrue("列表页必须用 GlassConfirmDialog 二次确认", list.contains("GlassConfirmDialog("))
        assertTrue("列表页确认回调才真正 onDelete(target.id)", list.contains("onConfirm = { onDelete(target.id) }"))
        val edit = settingsFile("EndpointEditScreen.kt")
        assertTrue("编辑页删除按钮只置 pendingDelete", edit.contains("onDeleteClick = { pendingDelete = true }"))
        assertTrue("编辑页必须用 GlassConfirmDialog 二次确认", edit.contains("GlassConfirmDialog("))
        assertTrue("编辑页必须把 onDelete 接进确认弹窗", edit.contains("EndpointDeleteConfirm(initial, pendingDelete, { pendingDelete = false }, onDelete)"))
        assertTrue("编辑页确认回调才真正删除（onConfirm(initial.id)）", edit.contains("onConfirm(initial.id)"))
        assertTrue("编辑页删除按钮不得直调 onDelete（旧形态必红）", !edit.contains("initial?.let { onDelete(it.id) }"))
    }

    @Test
    fun sharedConfirmDialogDismissesThenCallsBackWithActedGuard() {
        val dialog = designFile("GlassConfirmDialog.kt")
        assertTrue("共享确认弹窗必须用 LiquidDialog", dialog.contains("LiquidDialog("))
        assertTrue("确认键必须 Danger 染色", dialog.contains("tint = GlassTint.Danger"))
        assertTrue("W175：退场动画期间必须 acted 守卫防二次触发", dialog.contains("if (!acted) {"))
        assertTrue("W175：acted 必须 remember 状态", dialog.contains("var acted by remember { mutableStateOf(false) }"))
        val click = dialog.substringAfter("tint = GlassTint.Danger").substringAfter("onClick = {")
        val dismissIdx = click.indexOf("dismiss()")
        val confirmIdx = click.indexOf("onConfirm()")
        assertTrue("必须先 dismiss() 播完退场动画再 onConfirm()", dismissIdx >= 0 && confirmIdx > dismissIdx)
    }

    @Test
    fun deleteFailureSurfacesOnListAndEditScreens() {
        val list = settingsFile("EndpointListScreen.kt")
        assertTrue("列表页必须渲染 deleteError", list.contains("if (state.deleteError != null)"))
        assertTrue("列表页删除失败文案走资源", list.contains("R.string.settings_delete_error"))
        val edit = settingsFile("EndpointEditScreen.kt")
        assertTrue("编辑页必须接收 deleteError 参数", edit.contains("deleteError: EndpointSaveError? = null"))
        assertTrue("编辑页必须渲染删除失败文案", edit.contains("if (deleteFailed)"))
        val route = settingsFile("SettingsRoute.kt")
        assertTrue("路由必须把 state.deleteError 传给编辑页", route.contains("deleteError = state.deleteError,"))
        val strings = read("src/main/res/values/strings.xml", "feature-settings/src/main/res/values/strings.xml")
        assertTrue("删除失败文案必须登记", strings.contains("name=\"settings_delete_error\""))
        assertTrue("删除确认标题必须登记", strings.contains("name=\"settings_endpoint_delete_title\""))
        assertTrue("删除确认说明必须登记", strings.contains("name=\"settings_endpoint_delete_message\""))
    }

    @Test
    fun extrasWriteFailuresSurfaceErrorContract() {
        val vm = settingsFile("ExtrasViewModel.kt")
        val delete = bodyOf(vm, "fun deleteMcp(id: String)")
        assertTrue("deleteMcp 必须用 suspendResultOf 捕获删除失败", delete.contains("val removed = suspendResultOf { container.mcpServers.remove(id) }.isSuccess"))
        assertTrue("deleteMcp 只在删除成功后才下线工具", delete.contains("if (removed) container.mcpTools.unregister(id, currentRegistry())"))
        assertTrue("deleteMcp 失败必须写 error", delete.contains("if (!removed) _state.update { it.copy(error = \"delete_failed\") }"))
        val toggle = bodyOf(vm, "fun toggleMcp(id: String, enabled: Boolean)")
        assertTrue("toggleMcp 必须检查 upsert 失败", toggle.contains("suspendResultOf { container.mcpServers.upsert(existing.copy(enabled = enabled)) }.isSuccess"))
        assertTrue("toggleMcp 失败必须写 error", toggle.contains("error = \"save_failed\""))
        assertTrue("toggleMcp 失败必须在 unregister 前早退", toggle.indexOf("if (!ok)") in 0 until toggle.indexOf("container.mcpTools.unregister"))
        val memDelete = bodyOf(vm, "fun deleteMemory(title: String)")
        assertTrue("deleteMemory 失败必须写 error", memDelete.contains("suspendResultOf { container.memory.delete(title) }.isSuccess") && memDelete.contains("error = \"delete_failed\""))
        val memUpdate = bodyOf(vm, "fun updateMemory(title: String, content: String)")
        assertTrue("updateMemory 失败必须写 error", memUpdate.contains("suspendResultOf { container.memory.upsert(title, content) }.isSuccess") && memUpdate.contains("error = \"save_failed\""))
        val memoryScreen = settingsFile("MemoryScreen.kt")
        assertTrue("MemoryScreen 必须渲染 error", memoryScreen.contains("if (error != null)") && memoryScreen.contains("NoticeCard(text = error"))
        val route = settingsFile("SettingsRoute.kt")
        assertTrue("路由必须把 state.error 传给 MemoryScreen", route.contains("error = state.error,"))
    }

    private fun bodyOf(source: String, header: String): String {
        val start = source.indexOf(header)
        assertNotNull("找不到「$header」—— 本钉子不得静默跳过", start)
        // 形参里的默认 lambda（`onDone: () -> Unit = {}`）也含 '{'：取声明行最后一个 '{'（函数体起点）。
        val lineEnd = source.indexOf('\n', start).let { if (it < 0) source.length else it }
        val open = source.lastIndexOf('{', lineEnd)
        assertNotNull("「$header」后找不到函数体", if (open >= start) open else null)
        var depth = 0
        for (i in open until source.length) {
            when (source[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return source.substring(open, i + 1)
                }
            }
        }
        throw AssertionError("「$header」函数体未闭合")
    }

    private fun settingsFile(name: String): String {
        val rel = "src/main/java/com/rickeal/liquidharness/feature/settings/$name"
        return read(rel, "feature-settings/$rel")
    }

    private fun designFile(name: String): String {
        val rel = "src/main/java/com/rickeal/liquidharness/core/design/$name"
        return read("../core-design/$rel", "core-design/$rel")
    }

    private fun read(vararg candidates: String): String {
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull("源码不可达（已试 ${candidates.toList()}）—— 本钉子不得静默跳过", source)
        return source!!
    }
}
