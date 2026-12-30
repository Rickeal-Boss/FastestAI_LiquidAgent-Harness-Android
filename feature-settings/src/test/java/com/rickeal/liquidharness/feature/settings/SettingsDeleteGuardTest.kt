package com.rickeal.liquidharness.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import com.rickeal.liquidharness.core.data.EndpointSaveError
import com.rickeal.liquidharness.feature.settings.extras.R as ExtrasR
import org.junit.Test
import java.io.File

/**
 * W181/W182：端点删除失败处理 / 二次确认 / Extras 错误码契约（源码钉 + 纯函数映射判据）。
 *
 * 修复面（负控 = 变异必红）：
 * 1. `SettingsViewModel.delete` 捕获 `EndpointSaveException` / `IOException` 写 `deleteError`，
 *    `deleting` 在途互斥；先用 `deleteEndpoint` 返回的 `remaining` 上屏，刷新失败不改写删除结论；
 *    `onDone()` 只在成功路径（旧实现不捕获 ⇒ 写盘失败崩应用；编辑页先 pop 再删）。
 * 2. 编辑页退栈只走 `viewModel.delete(id) { popBackStack() }` 完成回调。
 * 3. 列表页与编辑页删除先生成 `pendingDelete` 并经共享 `GlassConfirmDialog` 二次确认；
 *    编辑页确认回调不得提前清 pendingDelete（腰斩退场动画）。
 * 4. 共享确认弹窗遵守 W174/W175：`acted` 守卫（确认与取消都置位）+ key 化 + 先 `dismiss()` 再 `onConfirm()`。
 * 5. `ExtrasViewModel` 写失败写有限错误码、赋值在 `loadXxx()` 之后；UI 经 [extrasErrorRes] 映射中文，不裸显英文码。
 * 6. 判据自身：`indexOf` 的 `Int` 结果用 `>= 0` 断言（`assertNotNull(-1)` 恒真，W182 收口）。
 * 7. W183（外审 P2-1/n1/n2）：删除原子性（先备份密文、清单写失败回写、SECRET_RESTORE_FAILED）、
 *    deleting 守卫先于置位 + finally 收口、内层刷新必须 catch 吞噬；删除失败文案按错误码分三句。
 */
class SettingsDeleteGuardTest {

    @Test
    fun deleteCatchesFailuresAndRunsOnDoneOnlyAfterSuccess() {
        val body = bodyOf(settingsFile("SettingsViewModel.kt"), "fun delete(id: String, onDone: () -> Unit = {})")
        val tryIdx = body.indexOf("try {")
        val callIdx = body.indexOf("container.deleteEndpoint(id)")
        val successUpdate = body.indexOf("endpoints = remaining,")
        val doneIdx = body.indexOf("onDone()")
        val firstCatch = body.indexOf("} catch (e: EndpointSaveException)")
        val flat = body.replace(Regex("\\s+"), " ")
        val refreshIdx = flat.indexOf("try { load() } catch (ce: CancellationException) { throw ce } catch (e: Exception)")
        val refreshWarn = flat.indexOf("AgentLogStore.warn(\"settings_delete_refresh_failed\")")
        val doneFlat = flat.indexOf("onDone()")
        val successFlat = flat.indexOf("endpoints = remaining,")
        assertTrue("delete 必须用 try 包住 container.deleteEndpoint(id)", tryIdx >= 0 && callIdx > tryIdx)
        assertTrue("先把 delete 返回的 remaining 上屏，再 onDone", successUpdate > callIdx && doneIdx > successUpdate)
        assertTrue("onDone 必须恰好一次且在成功段（失败/刷新失败都不得退栈）", countOf(body, "onDone()") == 1)
        assertTrue("onDone 必须在删除失败 catch 之前", firstCatch > 0 && doneIdx < firstCatch)
        assertTrue("load() 必须在内层 try 里且与删除失败 catch 分离（刷新失败不得误报端点仍保留）", refreshIdx > successFlat && refreshIdx < doneFlat)
        // W183（外审 n2）/ W187：内层必须是吞噬形态且 catch 面扩到非取消 Exception + 落 warn 账
        //（只 catch IOException = 非 IO 异常穿透外泄成崩溃/误报；finally / 无 catch 同理）。
        assertTrue(
            "内层刷新必须是 try { load() } + 取消重抛 + catch (e: Exception) + warn 账，且位于成功上屏与 onDone 之间 [$refreshIdx,$refreshWarn,$successFlat,$doneFlat]",
            refreshIdx > successFlat && refreshWarn > refreshIdx && refreshWarn < doneFlat,
        )
        assertTrue("EndpointSaveException 必须把错误码写进 deleteError", body.contains("deleteError = e.error"))
        assertTrue("IOException 必须降级成 SAVE_FAILED 上屏", body.contains("EndpointSaveError.SAVE_FAILED"))
        // W188（外审 P3-1 p1/p4）：catch 体必须真的「吞」且 warn 在块内——只钉 catch 头与下标时，
        // 体内加 throw e（log-and-rethrow）或把 warn 挪出块体都全绿。
        val exBlocks = blocksOf(body, "catch (e: Exception)")
        assertTrue("delete 内恰有两处 Exception catch 面（成功刷新 / 取消回读），实测 ${exBlocks.size} 处", exBlocks.size == 2)
        val refreshCatchFlat = exBlocks[0].replace(Regex("\\s+"), " ")
        assertTrue(
            "成功刷新 catch 块体内必须只落 warn 账、不得重抛（外审 p1/p4）: $refreshCatchFlat",
            refreshCatchFlat.contains("AgentLogStore.warn(\"settings_delete_refresh_failed\")") && !refreshCatchFlat.contains("throw"),
        )
    }

    @Test
    fun deleteIsReentrancyGuardedAndRefreshClearsError() {
        val vm = settingsFile("SettingsViewModel.kt")
        val body = bodyOf(vm, "fun delete(id: String, onDone: () -> Unit = {})")
        assertTrue("delete 开头必须清上次 deleteError 并置 deleting 在途", body.contains("deleteError = null, deleting = true"))
        assertTrue("delete 必须在途互斥早退（防连点双退栈）", body.contains("if (_state.value.deleting) return"))
        // W183（外审 n1）：守卫必须先于状态置位（挪后 = deleting 恒真，delete 永久早退）。
        val guardIdx = body.indexOf("if (_state.value.deleting) return")
        val updateIdx = body.indexOf("deleteError = null, deleting = true")
        assertTrue("deleting 守卫必须先于状态置位 [$guardIdx,$updateIdx]", guardIdx in 0 until updateIdx)
        // W183：deleting 必须由 finally 统一收口（成功 / 失败 / 非 IO 异常都不漏，全函数恰一处赋 false）。
        assertTrue(
            "deleting 必须由 finally 统一收口（全函数恰一处 deleting = false 且存在 finally 块）",
            countOf(body, "deleting = false") == 1 && body.contains("} finally {"),
        )
        val refresh = bodyOf(vm, "fun refresh()")
        assertTrue("refresh 必须清 deleteError（失败红字不得永久挂屏）", refresh.contains("deleteError = null"))
        assertTrue("refresh 必须在删除在途早退（不得回写未落盘的旧清单）", refresh.contains("if (_state.value.deleting) return"))
        val save = bodyOf(vm, "fun save(endpoint: RemoteEndpoint, apiKey: String?)")
        assertTrue("保存成功同时清掉上次删除失败提示", save.contains("saveCompleted = true, deleteError = null"))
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
        val listErrIdx = list.indexOf("if (state.deleteError != null)")
        val lazyIdx = list.indexOf("LazyColumn(")
        assertTrue("列表错误条必须在 LazyColumn 外的固定可视区域 [$listErrIdx, $lazyIdx]", listErrIdx >= 0 && lazyIdx > listErrIdx)
        val edit = settingsFile("EndpointEditScreen.kt")
        assertTrue("编辑页删除按钮只置 pendingDelete", edit.contains("onDeleteClick = { pendingDelete = true }"))
        assertTrue("编辑页必须用 GlassConfirmDialog 二次确认", edit.contains("GlassConfirmDialog("))
        assertTrue("编辑页必须把 onDelete 接进确认弹窗", edit.contains("EndpointDeleteConfirm(initial, pendingDelete, { pendingDelete = false }, onDelete, deleting)"))
        assertTrue("编辑页确认回调只调 onConfirm(initial.id)（不得提前 onDismiss 腰斩退场动画）", edit.contains("onConfirm = { onConfirm(initial.id) },"))
        assertTrue("编辑页删除按钮不得直调 onDelete（旧形态必红）", !edit.contains("initial?.let { onDelete(it.id) }"))
    }

    @Test
    fun sharedConfirmDialogDismissesThenCallsBackWithActedGuard() {
        val dialog = designFile("GlassConfirmDialog.kt")
        assertTrue("共享确认弹窗必须用 LiquidDialog", dialog.contains("LiquidDialog("))
        // W213：确认键染色参数化（confirmTint 默认 Danger）—— 旧字面锚随参数化改钉默认参形态，语义不变。
        assertTrue("确认键必须 Danger 染色（默认参形态）", dialog.contains("confirmTint: GlassTint = GlassTint.Danger"))
        assertTrue("acted 必须按标题/正文 key 化防弹窗复用残留", dialog.contains("var acted by remember(title, message) { mutableStateOf(false) }"))
        assertTrue("取消键也必须置 acted 守卫（防退场动画期改点确认）", dialog.contains("onClick = { if (!acted) { acted = true; dismiss() } },"))
        val click = dialog.substringAfter("tint = confirmTint").substringAfter("onClick = {")
        val normalized = click.replace(Regex("\\s+"), " ")
        assertTrue(
            "确认键必须 acted = true → dismiss() → onConfirm()（实测：${normalized.take(120)}）",
            normalized.contains("if (!acted) { acted = true dismiss() onConfirm() }"),
        )
    }

    @Test
    fun confirmDialogsCancelAlsoConsumesActedGuard() {
        val dialog = designFile("GlassConfirmDialog.kt")
        assertTrue("共享弹窗取消键必须置 acted=true", dialog.substringAfter("text = cancelText").substringBefore("tint = confirmTint").contains("acted = true"))
        for (name in listOf("MemoryScreen.kt", "McpServerListScreen.kt")) {
            val src = settingsFile(name)
            val cancelSection = src.substringAfter("text = stringResource(R.string.settings_action_cancel)")
                .substringBefore("text = stringResource(R.string.settings_action_delete)")
            assertTrue("$name 取消键必须置 acted=true 且调用 dismiss()", cancelSection.contains("acted = true") && cancelSection.contains("dismiss()"))
            assertTrue("$name 内联弹窗 acted 必须按 target key 化", src.contains("var acted by remember(target) { mutableStateOf(false) }"))
        }
    }

    @Test
    fun deleteFailureSurfacesOnListAndEditScreens() {
        val list = settingsFile("EndpointListScreen.kt")
        assertTrue("列表页必须渲染 deleteError", list.contains("if (state.deleteError != null)"))
        // W183：按错误码映射三句文案，不得塌缩成一句 Boolean。
        assertTrue("列表页删除失败文案必须按错误码映射", list.contains("deleteErrorRes(state.deleteError)"))
        val edit = settingsFile("EndpointEditScreen.kt")
        assertTrue("编辑页必须接收 deleteError 参数", edit.contains("deleteError: EndpointSaveError? = null"))
        assertTrue("编辑页删除失败文案必须按错误码映射（不得塌缩 Boolean）", edit.contains("deleteErrorRes(deleteError)"))
        val route = settingsFile("SettingsRoute.kt")
        assertTrue("路由必须把 state.deleteError 传给编辑页", route.contains("deleteError = state.deleteError,"))
        val strings = read("src/main/res/values/strings.xml", "feature-settings/src/main/res/values/strings.xml")
        assertTrue(
            "三分删除文案必须登记",
            listOf("settings_delete_error_secret", "settings_delete_error_save", "settings_delete_error_key_lost")
                .all { strings.contains("name=\"$it\"") },
        )
        assertTrue("删除确认标题必须登记", strings.contains("name=\"settings_endpoint_delete_title\""))
        assertTrue("删除确认说明必须登记", strings.contains("name=\"settings_endpoint_delete_message\""))
    }

    /** W183：删除失败错误码 → 分类别中文文案的纯函数行为测（SECRET / RESTORE / 其余三分）。 */
    @Test
    fun deleteErrorCodesMapToDifferentiatedMessages() {
        assertEquals(R.string.settings_delete_error_secret, deleteErrorRes(EndpointSaveError.SECRET_WRITE_FAILED))
        assertEquals(R.string.settings_delete_error_key_lost, deleteErrorRes(EndpointSaveError.SECRET_RESTORE_FAILED))
        assertEquals(R.string.settings_delete_error_save, deleteErrorRes(EndpointSaveError.SAVE_FAILED))
        assertEquals(R.string.settings_delete_error_save, deleteErrorRes(EndpointSaveError.UNSAFE_URL))
        val strings = read("src/main/res/values/strings.xml", "feature-settings/src/main/res/values/strings.xml")
        assertTrue(
            "三分删除中文文案必须登记",
            listOf("settings_delete_error_secret", "settings_delete_error_save", "settings_delete_error_key_lost")
                .all { strings.contains("name=\"$it\"") },
        )
    }

    @Test
    fun extrasWriteFailuresSurfaceErrorContract() {
        val vm = settingsFile("ExtrasViewModel.kt")
        val delete = bodyOf(vm, "fun deleteMcp(id: String)")
        assertTrue("deleteMcp 必须用 suspendResultOf 捕获删除失败", delete.contains("val removed = suspendResultOf { container.mcpServers.remove(id) }.isSuccess"))
        assertTrue("deleteMcp 只在删除成功后才下线工具", delete.contains("if (removed) container.mcpTools.unregister(id, currentRegistry())"))
        assertTrue("deleteMcp 失败必须写 error", delete.contains("if (!removed) _state.update { it.copy(error = \"delete_failed\") }"))
        assertTrue("deleteMcp 错误赋值必须在 loadMcp() 之后（否则被清成 null）", delete.indexOf("loadMcp()") >= 0 && delete.indexOf("if (!removed)") > delete.indexOf("loadMcp()"))
        val toggle = bodyOf(vm, "fun toggleMcp(id: String, enabled: Boolean)")
        assertTrue("toggleMcp 必须检查 upsert 失败", toggle.contains("suspendResultOf { container.mcpServers.upsert(existing.copy(enabled = enabled)) }.isSuccess"))
        assertTrue("toggleMcp 失败必须写 error", toggle.contains("error = \"save_failed\""))
        assertTrue("toggleMcp 读配置失败也必须写 error（不得静默早退；读失败≠保存失败，走 generic 文案）", toggle.contains("if (read.isFailure) _state.update { it.copy(error = \"read_failed\") }"))
        assertTrue("toggleMcp 失败必须在 unregister 前早退", toggle.indexOf("if (!ok)") in 0 until toggle.indexOf("container.mcpTools.unregister"))
        // W188（对称收口）：开启必须立即注册工具（复用 refreshMcp），关闭才 unregister —— 旧形态只改
        // 配置 ⇒ 当前沙箱工具表已打 synced 标，开关打开后工具要等新会话/重建才出现。
        val toggleFlat = toggle.replace(Regex("\\s+"), " ")
        val onIdx = toggleFlat.indexOf("if (enabled) {")
        val offIdx = toggleFlat.indexOf("} else {", onIdx)
        val onRefresh = toggleFlat.indexOf("refreshMcp(id)", onIdx)
        val offUnreg = toggleFlat.indexOf("container.mcpTools.unregister(id, currentRegistry())", offIdx)
        val offLoad = toggleFlat.indexOf("loadMcp()", offIdx)
        assertTrue(
            "toggleMcp 开启必须走 refreshMcp 立即注册工具，关闭走 unregister + loadMcp（W188）[$onIdx,$onRefresh,$offIdx,$offUnreg,$offLoad]",
            onIdx >= 0 && onRefresh > onIdx && offIdx > onRefresh && offUnreg > offIdx && offLoad > offUnreg,
        )
        // W188：refreshMcp 读失败不得静默返回（旧形态 getOrNull() ?: return 无任何错误上屏）。
        val refreshMcp = bodyOf(vm, "fun refreshMcp(id: String)")
        val rIdx = refreshMcp.indexOf("val read = suspendResultOf { container.mcpServers.get(id) }")
        val failIdx = refreshMcp.indexOf("if (read.isFailure) _state.update { it.copy(error = \"read_failed\") }")
        assertTrue("refreshMcp 读失败必须落 read_failed（不得静默返回）[$rIdx,$failIdx]", rIdx >= 0 && failIdx > rIdx)
        assertFalse("refreshMcp 不得再用 getOrNull() ?: return 吞掉读失败", refreshMcp.contains("getOrNull() ?: return"))
        // W188/W189：saveMcp 编辑既有 server 时读失败或该 id 已不在清单都不得当「新建」继续落盘（旧形态空 headers 覆盖旧 server）。
        val saveMcp = bodyOf(vm, "fun saveMcp(draft: McpDraft, onDone: () -> Unit)")
        val sRead = saveMcp.indexOf("val read = suspendResultOf { container.mcpServers.get(draft.id) }")
        val sFound = saveMcp.indexOf("val found = read.getOrNull()")
        val sFail = saveMcp.indexOf("if (found == null) {")
        val sConfig = saveMcp.indexOf("val config = McpServerConfig(")
        assertTrue("saveMcp 既有 id 必须读配置并在 found == null（读失败或已不在清单）时早退 mcp_missing（先于构造 config）[$sRead,$sFound,$sFail,$sConfig]", sRead >= 0 && sFound > sRead && sFail > sFound && sConfig > sFail)
        assertTrue("saveMcp 读失败/缺失必须落 mcp_missing 错误码（W190：与刷新失败 read_failed 区分）", saveMcp.substring(sFail, sConfig).contains("error = \"mcp_missing\""))
        assertFalse("saveMcp 不得再用 getOrNull() 把读失败折成 null（当新建）", saveMcp.contains("suspendResultOf { container.mcpServers.get(draft.id) }.getOrNull()"))
        val memDelete = bodyOf(vm, "fun deleteMemory(title: String)")
        // W201 · P3-3：delete 对不存在的标题返回 false（不抛异常），`.isSuccess` 恒 true
        // ⇒ 删除失败分支永不可达。必须用 getOrDefault(false) 把「异常」与「返回 false」都判失败。
        assertTrue(
            "deleteMemory 失败必须写 error（getOrDefault(false) 口径）",
            memDelete.contains("suspendResultOf { container.memory.delete(title) }.getOrDefault(false)") &&
                memDelete.contains("error = \"delete_failed\""),
        )
        assertFalse(
            "deleteMemory 不得用 .isSuccess 判删除成败（不存在 ⇒ false 不抛异常，恒真）",
            memDelete.contains(".isSuccess"),
        )
        assertTrue("deleteMemory 错误赋值必须在 loadMemory() 之后", memDelete.indexOf("loadMemory()") >= 0 && memDelete.indexOf("if (!removed)") > memDelete.indexOf("loadMemory()"))
        val memUpdate = bodyOf(vm, "fun updateMemory(title: String, content: String)")
        assertTrue("updateMemory 失败必须写 error", memUpdate.contains("suspendResultOf { container.memory.upsert(title, content) }.isSuccess") && memUpdate.contains("error = \"save_failed\""))
        assertTrue("updateMemory 错误赋值必须在 loadMemory() 之后", memUpdate.indexOf("loadMemory()") >= 0 && memUpdate.indexOf("if (!ok)") > memUpdate.indexOf("loadMemory()"))
        val memoryScreen = settingsFile("MemoryScreen.kt")
        assertTrue("MemoryScreen 必须渲染本地化 error（不得裸显英文码）", memoryScreen.contains("if (error != null)") && memoryScreen.contains("stringResource(extrasErrorRes(error))"))
        val mcpList = settingsFile("McpServerListScreen.kt")
        assertTrue("McpServerListScreen 必须渲染本地化 error", mcpList.contains("stringResource(extrasErrorRes(error))"))
        val mcpEdit = settingsFile("McpServerEditScreen.kt")
        assertTrue("McpServerEditScreen 必须渲染本地化 error", mcpEdit.contains("text = stringResource(extrasErrorRes(error)),"))
        val route = settingsFile("SettingsRoute.kt")
        assertTrue("路由必须把 state.error 传给 MemoryScreen", route.contains("error = state.error,"))
    }

    /**
     * W201 外审 q2（绿探针转红）：设置页「已上屏 K/N」接线的生产形态钉。
     * 日志侧 `memory_rendered=r/t` 账已由 w55 认领 23 钉住，但 UI 侧唯一可观测通道是
     * 「路由传参 + 副标题分支」——任一被摘除即退回「设置页显示 N 条、system 只装 K 条」
     * 的静默淘汰态。readSource 形态与 [W201AssemblyContractTest]（core-data）同款。
     */
    @Test
    fun memoryRenderedCountWiredIntoMemoryScreenSubtitle() {
        val route = settingsFile("SettingsRoute.kt")
        assertTrue(
            "SettingsRoute 必须把 state.memoryRenderedCount 传给 MemoryScreen（K/N 可观测唯一通道）",
            route.contains("renderedCount = state.memoryRenderedCount,"),
        )
        val screen = settingsFile("MemoryScreen.kt")
        assertTrue(
            "MemoryScreen 副标题必须按 renderedCount < entries.size 分支明示「已上屏 K/N」",
            screen.contains("renderedCount < entries.size") && screen.contains("R.string.settings_memory_partial"),
        )
    }

    /**
     * W205 · ⓓ-④：设置页记忆卡「来源」标记接线钉（源码钉 + 资源键登记）。
     * loadMemory 必须把 conversationId 带进 MemoryRow（数据源）；MemoryCard 必须按
     * conversationId 分支显示「来源：对话 xxxxxxxx」/「来源：设置页」（上屏面）；
     * 两键必须在 :core-settings-extras strings.xml 登记。
     * 必红变异 m2：MemoryCard 来源分支删 ⇒ ② 红。
     */
    @Test
    fun memoryOriginSourceLabelWiredIntoMemoryCard() {
        val load = bodyOf(settingsFile("ExtrasViewModel.kt"), "suspend fun loadMemory()")
        assertTrue(
            "loadMemory 必须把 conversationId 带进 MemoryRow（来源标记数据源）",
            load.contains("it.conversationId"),
        )
        val screen = settingsFile("MemoryScreen.kt")
        assertTrue(
            "MemoryCard 必须经 memoryOriginLabel 按 conversationId 分支显示来源（非空=对话 / 空=未记录）",
            screen.contains("memoryOriginLabel(") &&
                screen.contains("if (conversationId.isNotEmpty()) sessionText else unknownText") &&
                screen.contains("R.string.settings_memory_origin_session") &&
                screen.contains("R.string.settings_memory_origin_manual"),
        )
        val sessionIdx = screen.indexOf("R.string.settings_memory_origin_session")
        val manualIdx = screen.indexOf("R.string.settings_memory_origin_manual")
        assertTrue(
            "来源两文案实参顺序：session 必须在 manual 之前（对调即来源整体反转，W206 加固）",
            sessionIdx in 0 until manualIdx,
        )
        val strings = read(
            "../core-settings-extras/src/main/res/values/strings.xml",
            "core-settings-extras/src/main/res/values/strings.xml",
        )
        assertTrue(
            "来源两键必须登记（settings_memory_origin_session / settings_memory_origin_manual）",
            strings.contains("name=\"settings_memory_origin_session\"") &&
                strings.contains("name=\"settings_memory_origin_manual\""),
        )
    }

    /**
     * W202（外审 P2 裁决：真缺陷，非小冗余）：loadMemory 必须单次 all()。
     * 双 all() 各自快照，两次之间插入写入（模型 memory_write / 设置页动作）即撕裂 ——
     * rows 与 renderedCount 不同源，K/N 失真或该显不显；读失败 degradeTo(0) 会造
     * 「已上屏 0/N」假淘汰提示（refreshMcp 同型已被判过红）。
     */
    @Test
    fun loadMemoryReadsMemoryExactlyOnce() {
        val vm = settingsFile("ExtrasViewModel.kt")
        val load = bodyOf(vm, "suspend fun loadMemory()")
        assertEquals(
            "loadMemory 必须恰调一次 container.memory.all()（两次各自快照，中间写入即撕裂）",
            1,
            load.split("container.memory.all()").size - 1,
        )
        assertTrue(
            "renderedCount 必须由同一 entries 列表算得（同源对账）",
            load.contains("renderMemoryChecked(entries)"),
        )
        assertFalse(
            "读失败不得 degradeTo(0)（「已上屏 0/N」是假淘汰提示）",
            load.contains("degradeTo(0)"),
        )
    }

    /**
     * W189/W190（外审 P3-1 / P3-2 + W190 失败面）：MCP 写/刷新失败面的块级判据。
     * - saveMcp 读成功但配置已不在清单（成功 null）必须早退 `mcp_missing`（W190：与刷新失败 read_failed 区分），
     *   不得以同 id 重建无认证配置；写失败 else 块只落 save_failed（不 onDone / 不 loadMcp）；
     *   成功块顺序 = refresh → loadMcp → onDone；令牌留空必须剔除落盘占位符 `***`；
     * - toggleMcp 写失败块必须 return@launch 且不调 refreshMcp/loadMcp/unregister（否则 error 被 loadMcp 抹成 null）；
     * - toggleMcp / refreshMcp 读不到配置（失败或已删）必须 loadMcp → 按需 read_failed → return@launch；
     * - refreshMcp 成败读 refresh 返回的 `McpRefreshOutcome`（W190 根治全局 lastMessage 并发覆盖），
     *   失败不得 recordSync 掩盖成「缓存」，须 loadMcp 后落 refresh_failed。
     */
    @Test
    fun mcpSaveMissingAndRefreshFailureBlocks() {
        val vm = settingsFile("ExtrasViewModel.kt")
        val saveMcp = bodyOf(vm, "fun saveMcp(draft: McpDraft, onDone: () -> Unit)")
        val sMiss = saveMcp.indexOf("if (found == null) {")
        val sConfig = saveMcp.indexOf("val config = McpServerConfig(")
        assertTrue("saveMcp 必须以 found == null 同时兜住读失败与成功 null（先于 config 构造）[$sMiss,$sConfig]", sMiss >= 0 && sConfig > sMiss)
        val missBlock = braceBlock(saveMcp, sMiss)
        val missFlat = missBlock.replace(Regex("\\s+"), " ")
        assertTrue(
            "saveMcp 缺失/读失败块必须落 mcp_missing + return@launch、不得 onDone、不得退回 read_failed（外审 P3-1：删 return 会以空 headers 同 id append）: $missFlat",
            missFlat.contains("error = \"mcp_missing\"") && missFlat.contains("return@launch") &&
                !missFlat.contains("onDone") && !missFlat.contains("read_failed"),
        )
        assertTrue("缺失块必须整体在 config 构造之前", saveMcp.indexOf(missBlock) + missBlock.length <= sConfig)
        assertFalse("saveMcp 不得退回单条件 if (read.isFailure)（成功 null 会漏过）", saveMcp.contains("if (read.isFailure) {"))
        // W190（外审绿探针）：saveMcp 写失败 else 块只落 save_failed，不得 onDone/loadMcp。
        val upsertIdx = saveMcp.indexOf("suspendResultOf { container.mcpServers.upsert(config) }.isSuccess")
        val saveElseIdx = saveMcp.indexOf("} else {", upsertIdx)
        assertTrue("saveMcp 必须以 upsert.isSuccess 分支成败 [$upsertIdx,$saveElseIdx]", upsertIdx >= 0 && saveElseIdx > upsertIdx)
        val saveElseFlat = braceBlock(saveMcp, saveElseIdx).replace(Regex("\\s+"), " ")
        assertTrue(
            "saveMcp 写失败 else 块必须落 save_failed 且不得 onDone()/loadMcp(): $saveElseFlat",
            saveElseFlat.contains("error = \"save_failed\"") && !saveElseFlat.contains("onDone()") && !saveElseFlat.contains("loadMcp()"),
        )
        // W190（外审绿探针）：saveMcp 成功块顺序 refresh → loadMcp → onDone。
        val okBlock = braceBlock(saveMcp, saveMcp.indexOf("if (ok) {"))
        val okRefresh = okBlock.indexOf("container.mcpTools.refresh(")
        val okLoad = okBlock.indexOf("loadMcp()")
        val okDone = okBlock.indexOf("onDone()")
        assertTrue(
            "saveMcp 成功块必须 refresh → loadMcp → onDone（顺序错 = 未同步即退栈）[$okRefresh,$okLoad,$okDone]",
            okRefresh >= 0 && okLoad > okRefresh && okDone > okLoad,
        )
        // W190：令牌留空必须剔除落盘占位符（McpServerStore 把 Authorization 脱敏成 ***，旧代码把它当令牌发上 wire）。
        assertTrue(
            "saveMcp 令牌留空必须按敏感头名剥离占位符（W191 McpServerStore.stripRedactedPlaceholders）",
            saveMcp.contains("McpServerStore.stripRedactedPlaceholders(existing?.headers.orEmpty())"),
        )
        val toggle = bodyOf(vm, "fun toggleMcp(id: String, enabled: Boolean)")
        val failBlock = braceBlock(toggle, toggle.indexOf("if (!ok) {"))
        val failFlat = failBlock.replace(Regex("\\s+"), " ")
        assertTrue(
            "toggleMcp 写失败块必须 save_failed + return@launch 且不调 refreshMcp/loadMcp/unregister（外审 p3：删 return 则 error 被后续 loadMcp 抹 null）: $failFlat",
            failFlat.contains("error = \"save_failed\"") && failFlat.contains("return@launch") &&
                !failFlat.contains("refreshMcp") && !failFlat.contains("loadMcp") && !failFlat.contains("unregister"),
        )
        val toggleNull = braceBlock(toggle, toggle.indexOf("if (existing == null) {"))
        assertTrue(
            "toggleMcp 读不到配置必须 loadMcp 刷新列表 → 按需 read_failed → return@launch（顺序钉死）",
            toggleNull.contains("loadMcp()") && toggleNull.contains("return@launch") &&
                toggleNull.indexOf("loadMcp()") in 0 until toggleNull.indexOf("if (read.isFailure)") &&
                toggleNull.indexOf("if (read.isFailure)") in 0 until toggleNull.indexOf("return@launch") &&
                toggleNull.contains("error = \"read_failed\""),
        )
        val refreshMcp = bodyOf(vm, "fun refreshMcp(id: String)")
        val syncIdx = refreshMcp.indexOf("val sync = suspendResultOf { container.mcpTools.refresh(existing, currentRegistry()) }")
        val outcomeIdx = refreshMcp.indexOf("val outcome = sync.getOrNull()")
        val failIdx = refreshMcp.indexOf("val failed = sync.isFailure || outcome is McpRefreshOutcome.Failed")
        val countIdx = refreshMcp.indexOf("val count = (outcome as? McpRefreshOutcome.Ok)?.count ?: 0")
        val guardIdx = refreshMcp.indexOf("if (outcome is McpRefreshOutcome.Ok) {")
        val recordIdx = refreshMcp.indexOf("container.mcpServers.recordSync(id,")
        val loadIdx = refreshMcp.lastIndexOf("loadMcp()")
        val errIdx = refreshMcp.indexOf("if (failed) _state.update { it.copy(error = \"refresh_failed\") }")
        assertTrue(
            "refreshMcp 必须读 McpRefreshOutcome 判成败（sync → outcome → failed → count → Ok 守卫 recordSync → loadMcp → refresh_failed）" +
                "[$syncIdx,$outcomeIdx,$failIdx,$countIdx,$guardIdx,$recordIdx,$loadIdx,$errIdx]",
            syncIdx >= 0 && outcomeIdx > syncIdx && failIdx > outcomeIdx && countIdx > failIdx && guardIdx > countIdx &&
                recordIdx > guardIdx && loadIdx > recordIdx && errIdx > loadIdx,
        )
        assertFalse("refreshMcp 不得读全局 lastMessage 判成败（W190：并发刷新会被后完成者覆盖）", refreshMcp.contains("lastMessage"))
        assertEquals("refreshMcp 不得再用 degradeTo(0) 吞拉取异常（异常被记成 0 工具缓存）", -1, refreshMcp.indexOf("degradeTo(0) { container.mcpTools.refresh"))
        assertTrue("recordSync 必须包在 outcome is Ok 守卫内（Skipped 未提交不写缓存）", braceBlock(refreshMcp, guardIdx).contains("recordSync(id,"))
        val refreshNull = braceBlock(refreshMcp, refreshMcp.indexOf("if (existing == null) {"))
        assertTrue(
            "refreshMcp 读不到配置必须 loadMcp → 按需 read_failed → return@launch（顺序钉死）",
            refreshNull.contains("loadMcp()") && refreshNull.contains("return@launch") &&
                refreshNull.indexOf("loadMcp()") in 0 until refreshNull.indexOf("if (read.isFailure)") &&
                refreshNull.indexOf("if (read.isFailure)") in 0 until refreshNull.indexOf("return@launch"),
        )
        assertEquals("mcp_missing 必须映射到独立中文文案（不裸显英文码）", ExtrasR.string.extras_error_mcp_missing, extrasErrorRes("mcp_missing"))
        // W203 拆分：extras_error_* 键已迁 :core-settings-extras 的 strings.xml —— 专读新模块
        //（两种 cwd 口径；不得回退到 feature-settings 的 strings.xml，那里已无此键）。
        val strings = read(
            "../core-settings-extras/src/main/res/values/strings.xml",
            "core-settings-extras/src/main/res/values/strings.xml",
        )
        assertTrue("mcp_missing 中文文案必须登记", strings.contains("name=\"extras_error_mcp_missing\""))
        assertEquals("refresh_failed 必须映射到通用中文文案（不裸显英文码）", ExtrasR.string.extras_error_generic, extrasErrorRes("refresh_failed"))
    }

    @Test
    fun w191McpSaveSyncAndProbeGuards() {
        val vm = settingsFile("ExtrasViewModel.kt")
        val saveMcp = bodyOf(vm, "fun saveMcp(draft: McpDraft, onDone: () -> Unit)")
        val cStart = saveMcp.indexOf("val config = McpServerConfig(")
        val cEnd = saveMcp.indexOf("val ok = suspendResultOf { container.mcpServers.upsert(config) }")
        assertTrue("saveMcp config 段可达 [$cStart,$cEnd]", cStart >= 0 && cEnd > cStart)
        val configSeg = saveMcp.substring(cStart, cEnd)
        assertTrue("saveMcp 编辑须继承 protocolEra（不抹回默认 auto）", configSeg.contains("protocolEra = existing?.protocolEra"))
        assertTrue("saveMcp 编辑须继承 lastToolsJson 缓存（不置空误报连接失败）", configSeg.contains("lastToolsJson = existing?.lastToolsJson"))
        assertTrue("saveMcp 编辑须继承 lastSyncedAtMillis", configSeg.contains("lastSyncedAtMillis = existing?.lastSyncedAtMillis"))

        val okBlock = braceBlock(saveMcp, saveMcp.indexOf("if (ok) {"))
        val okFlat = okBlock.replace(Regex("\\s+"), " ")
        assertTrue("saveMcp 成功块必须记录 refresh 真 0/N 工具缓存（Skipped 不记）", okFlat.contains("if (sync is McpRefreshOutcome.Ok)") && okFlat.contains("recordSync("))
        val recGuard = okBlock.indexOf("if (sync is McpRefreshOutcome.Ok)")
        assertTrue("recordSync 必须落在 Ok 守卫块内", braceBlock(okBlock, recGuard).contains("recordSync(config.id,"))
        val rIdx = okBlock.indexOf("container.mcpTools.refresh(")
        val recIdx = okBlock.indexOf("recordSync(config.id,")
        val lIdx = okBlock.indexOf("loadMcp()")
        val dIdx = okBlock.indexOf("onDone()")
        assertTrue("saveMcp 成功顺序必须 refresh → Ok 守卫 recordSync → loadMcp → onDone [$rIdx,$recIdx,$lIdx,$dIdx]", rIdx >= 0 && recIdx > rIdx && lIdx > recIdx && dIdx > lIdx)

        val svm = settingsFile("SettingsViewModel.kt")
        val testFn = bodyOf(svm, "fun test(endpoint: RemoteEndpoint, apiKey: String?)")
        val tFlat = testFn.replace(Regex("\\s+"), " ")
        assertTrue(
            "SettingsViewModel.test 迟到/已清空 probe 结果必须核对 probeTarget 与 probing 再写 probeResult",
            tFlat.contains("if (it.probeTarget == endpoint.id && it.probing)") && tFlat.indexOf("it.probeTarget == endpoint.id") < tFlat.indexOf("probeResult = outcome"),
        )
    }

    /** W183（P3-4）：load 必须把悬空活跃 id 自愈到首项并 best-effort 落盘（否则请求路径拿 null ⇒ NO_ENDPOINT 隐形错位）。 */
    @Test
    fun loadSelfHealsDanglingActiveEndpoint() {
        val vm = settingsFile("SettingsViewModel.kt")
        val body = bodyOf(vm, "private suspend fun load()")
        val heal = body.indexOf("if (active != null && list.none { it.id == active })")
        val reassign = body.indexOf("val healed = list.firstOrNull()?.id")
        val persist = body.indexOf("val persisted = try { container.settings.setActiveEndpointId(healed); true }")
        val apply = body.indexOf("if (persisted) active = healed")
        assertTrue(
            "load 必须自愈悬空活跃 id（重指向 → 落盘 → 成功才写 UI）[$heal,$reassign,$persist,$apply]",
            heal >= 0 && reassign > heal && persist > reassign && apply > persist,
        )
        // W185（外审 P3-1 g3 探针 + P3-2）：自愈必须先重指向再落盘（缺赋值 = 悬空 id 原样写回，
        // 自愈空转）；落盘失败必须保持悬空原值（persisted 门控——无条件写 UI = state 与 DataStore
        // 真值错位，「显示 A、请求 NO_ENDPOINT」回归；变异 = 去掉 if (persisted) 前缀 ⇒ 必红）。
        assertTrue(
            "自愈落盘失败必须保持悬空原值（if (persisted) 门控）",
            body.contains("if (persisted) active = healed"),
        )
        // W186（外审 P3-4）：自愈落盘 catch 面必须扩到非 IO 异常（保留 CancellationException 重抛）——
        // 否则非 IO RuntimeException 会穿透 SettingsViewModel.delete 的内层/外层 catch。
        assertTrue(
            "自愈落盘必须 catch (Exception) 且显式重抛 CancellationException",
            body.contains("catch (c: CancellationException) { throw c } catch (e: Exception) { false }"),
        )
        assertFalse(
            "自愈落盘不得只 catch IOException（非 IO 异常会穿透删除协程）",
            body.contains("catch (e: IOException) { false }"),
        )
        // W193：端点清单是阻塞读盘（JsonFileStore + 解密），load() 在 Main 协程里跑 ⇒ 必须包 IO。
        assertTrue(
            "load() 的 endpoints.list() 必须包 withContext(Dispatchers.IO)",
            body.contains("withContext(Dispatchers.IO) { container.endpoints.list() }"),
        )
    }

    /** W186（外审 P3-3）/ W187（外审 P3-2、g2）：delete 的取消分支必须按盘上真值回读（NonCancellable 块内）且不调 onDone。 */
    @Test
    fun deleteCancelRefreshesTruthWithoutOnDone() {
        val body = bodyOf(settingsFile("SettingsViewModel.kt"), "fun delete(id: String, onDone: () -> Unit = {})")
        val cancelBlocks = blocksOf(body, "catch (c: CancellationException)")
        assertTrue("delete 必须有且仅有一处取消分支（实测 ${cancelBlocks.size} 处）", cancelBlocks.size == 1)
        val blk = cancelBlocks[0]
        val ioCatch = body.indexOf("} catch (e: IOException) {")
        val cancelIdx = body.indexOf("catch (c: CancellationException)")
        val finallyIdx = body.indexOf("} finally {")
        assertTrue(
            "取消分支必须在 IOException catch 之后、finally 之前 [$ioCatch,$cancelIdx,$finallyIdx]",
            ioCatch >= 0 && cancelIdx > ioCatch && finallyIdx > cancelIdx,
        )
        // W187（外审 g2）：只钉 blk 含 withContext(NonCancellable) 与 load() 不够——load() 必须在
        // NonCancellable 块**内**（抽空块体把 load() 挪到块外 = 已取消 Job 上首个 IO 切换即抛取消）。
        val ncOpen = blk.indexOf("withContext(NonCancellable) {")
        assertTrue("取消分支必须包 withContext(NonCancellable) 块", ncOpen >= 0)
        val ncBlock = braceBlock(blk, ncOpen)
        val ncFlat = ncBlock.replace(Regex("\\s+"), " ")
        val loadIdx = ncFlat.indexOf("try { load() }")
        val ceIdx = ncFlat.indexOf("catch (ce: CancellationException) { throw ce }")
        val exIdx = ncFlat.indexOf("catch (e: Exception)")
        val warnIdx = ncFlat.indexOf("AgentLogStore.warn(\"settings_delete_cancel_reload_failed\")")
        assertTrue(
            "NonCancellable 块内必须 try { load() } → 取消重抛 → catch (e: Exception) 吞非 IO 异常并落 warn 账" +
                "（W187 外审 P3-2）[$loadIdx,$ceIdx,$exIdx,$warnIdx]",
            loadIdx >= 0 && ceIdx > loadIdx && exIdx > ceIdx && warnIdx > exIdx,
        )
        val afterNcBlock = blk.substring(blk.indexOf(ncBlock) + ncBlock.length)
        assertTrue(
            "取消分支必须在 NonCancellable 块之后重抛 throw c（块内不得直接 throw c 跳过块体）",
            afterNcBlock.contains("throw c"),
        )
        assertFalse("取消分支不得退回只 catch IOException（非 IO 异常穿透跳过重抛）", blk.contains("catch (e: IOException)"))
        assertFalse("取消分支不得调用 onDone()（未确认成功不退栈）", blk.contains("onDone()"))
        // W188（外审 P3-1 p2/p4）：取消回读 catch 块体内必须只落 warn 账、不得重抛（throw e 会
        // 从 NonCancellable 逃出并跳过块后 throw c）；warn 必须真在块内（挪到块外/块后仍绿即漏）。
        val exBlocks = blocksOf(body, "catch (e: Exception)")
        assertTrue("delete 内恰有两处 Exception catch 面（成功刷新 / 取消回读），实测 ${exBlocks.size} 处", exBlocks.size == 2)
        val cancelCatchFlat = exBlocks[1].replace(Regex("\\s+"), " ")
        assertTrue(
            "取消回读 catch 块体内必须只落 warn 账、不得重抛（外审 p2/p4）: $cancelCatchFlat",
            cancelCatchFlat.contains("AgentLogStore.warn(\"settings_delete_cancel_reload_failed\")") && !cancelCatchFlat.contains("throw"),
        )
    }

    /**
     * W201 · P3-6：记忆卡的编辑/删除按钮不得低于 48dp 最小触控热区
     * （GlassIconButton 默认 size = 48.dp = GlassTokens.minTouchTarget；记忆纠错是精细操作）。
     * 必红变异：调用点加回 36dp 的 size 覆盖 ⇒ 本钉红。
     */
    @Test
    fun memoryCardActionsKeepThe48dpTouchTarget() {
        // W197 m03 同型教训：源码钉必须注释免疫 —— 先剥整行 `//` 注释再匹配，
        // 防止注释里的 `size = 36.dp` 字面量被当成真实调用点（假红 / 假绿双向）。
        val screen = settingsFile("MemoryScreen.kt").lines()
            .filterNot { it.trimStart().startsWith("//") }
            .joinToString("\n")
        val overrides = Regex("(?<![a-zA-Z])size\\s*=\\s*([0-9]+)\\.dp").findAll(screen).map { it.groupValues[1].toInt() }.toList()
        assertTrue(
            "MemoryScreen 里所有 GlassIconButton 的 size 覆盖不得低于 48dp（实测 $overrides）",
            overrides.all { it >= 48 },
        )
    }

    /** W182：错误码 → 中文文案资源的纯函数行为测（不裸显英文码）。 */
    @Test
    fun extrasErrorCodesMapToLocalizedResources() {
        assertEquals(ExtrasR.string.extras_error_delete_failed, extrasErrorRes("delete_failed"))
        assertEquals(ExtrasR.string.extras_error_save_failed, extrasErrorRes("save_failed"))
        assertEquals(ExtrasR.string.extras_error_generic, extrasErrorRes("unknown_code"))
        assertEquals(ExtrasR.string.extras_error_generic, extrasErrorRes("read_failed"))
        // W203 拆分：extras_error_* 键已迁 :core-settings-extras —— 专读新模块 strings.xml。
        val strings = read(
            "../core-settings-extras/src/main/res/values/strings.xml",
            "core-settings-extras/src/main/res/values/strings.xml",
        )
        assertTrue("删除失败中文文案必须登记", strings.contains("name=\"extras_error_delete_failed\""))
        assertTrue("保存失败中文文案必须登记", strings.contains("name=\"extras_error_save_failed\""))
        assertTrue("兜底中文文案必须登记", strings.contains("name=\"extras_error_generic\""))
    }

    /** W185（外审 P3-5）：保存侧 when 的 SECRET_RESTORE_FAILED 必须给独立兜底文案（旧兜底「端点未保存」与删除链语义相反）。 */
    @Test
    fun saveSideRestoreFailedGetsDedicatedFallback() {
        val edit = settingsFile("EndpointEditScreen.kt")
        assertTrue(
            "保存侧 SECRET_RESTORE_FAILED 必须映射 settings_save_error_restore_failed（不得复用 save_failed）",
            edit.contains("EndpointSaveError.SECRET_RESTORE_FAILED -> R.string.settings_save_error_restore_failed"),
        )
        assertFalse(
            "保存侧不得再把 SECRET_RESTORE_FAILED 兜到「端点未保存」文案",
            edit.contains("SECRET_RESTORE_FAILED -> R.string.settings_save_error_save_failed"),
        )
        val strings = read("src/main/res/values/strings.xml", "feature-settings/src/main/res/values/strings.xml")
        assertTrue("独立兜底中文文案必须登记", strings.contains("name=\"settings_save_error_restore_failed\""))
    }

    /** W185（外审次要项）：deleting 必须接 UI——两屏删除确认弹窗在删除在途时禁用确认键（防静默早退）。 */
    @Test
    fun deletingMustGateConfirmButtonsOnBothScreens() {
        val dialog = designFile("GlassConfirmDialog.kt")
        assertTrue("共享确认弹窗必须提供 confirmEnabled 开关", dialog.contains("confirmEnabled: Boolean = true"))
        assertTrue("确认键必须把 enabled 接到 confirmEnabled", dialog.contains("enabled = confirmEnabled"))
        val list = settingsFile("EndpointListScreen.kt")
        assertTrue("列表页删除确认键必须按 deleting 禁用", list.contains("confirmEnabled = !state.deleting"))
        val edit = settingsFile("EndpointEditScreen.kt")
        assertTrue("编辑页删除确认键必须按 deleting 禁用", edit.contains("confirmEnabled = !deleting"))
        val route = settingsFile("SettingsRoute.kt")
        assertTrue("路由必须把 state.deleting 传给编辑页", route.contains("deleting = state.deleting,"))
    }

    /** W183：EndpointOps.delete 必须先备份密文 → 删密钥（remove=false 必抛）→ 清单写失败在 catch 内回写 → 活跃端点读写同属一个 best-effort try。 */
    @Test
    fun endpointOpsDeleteRemovesSecretBeforeListAndSurfacesFailure() {
        val ops = read("../core-data/src/main/java/com/rickeal/liquidharness/core/data/EndpointOps.kt", "core-data/src/main/java/com/rickeal/liquidharness/core/data/EndpointOps.kt")
        val body = bodyOf(ops, "suspend fun delete(id: String): List<RemoteEndpoint>")
        val backupIdx = body.indexOf("val backup = withContext(Dispatchers.IO) { secrets.readCiphertext(id) }")
        val keyCall = body.indexOf("val keyRemoved = try {")
        val removeCall = body.indexOf("withContext(Dispatchers.IO) { secrets.remove(id) }")
        val keyCheck = body.indexOf("if (!keyRemoved) {")
        val throwIdx = body.indexOf("throw EndpointSaveException(")
        val listCall = body.indexOf("endpoints.remove(id)")
        assertTrue(
            "必须先备份密文 → 删密钥 → remove=false 必抛 → 再删清单 [$backupIdx,$keyCall,$removeCall,$keyCheck,$throwIdx,$listCall]",
            backupIdx >= 0 && backupIdx < keyCall && removeCall > keyCall && keyCheck > removeCall && throwIdx > keyCheck && listCall > throwIdx,
        )
        // W183（P2-1）/W185：清单写失败必须在 EndpointSaveException catch 内回写密文（NonCancellable 助手）；
        // 回写失败升级 SECRET_RESTORE_FAILED。
        val listCatch = body.indexOf("catch (e: EndpointSaveException)")
        val restoreIdx = body.indexOf("restoreBackupNonCancellable(id, backup)", listCatch)
        assertTrue(
            "清单写失败必须在 catch 内回写密文（否则端点留成「有配置无密钥」）[$listCatch,$restoreIdx]",
            listCatch > listCall && restoreIdx > listCatch,
        )
        assertTrue("回写失败必须升级为 SECRET_RESTORE_FAILED（不得当无事发生）", body.contains("EndpointSaveError.SECRET_RESTORE_FAILED"))
        // W185（外审 P2-1 残余）：回写必须包 NonCancellable（已取消的 Job 上普通 withContext
        // 会立即再抛 CancellationException，回写静默跳过）；remove 与 endpoints.remove 两处
        // 取消窗口都必须 catch CancellationException 先回写再重抛（否则「密钥已丢+端点仍在」无提示）。
        assertTrue(
            "密文回写助手必须包 NonCancellable + Dispatchers.IO（取消窗口内也必须执行完）",
            ops.contains("withContext(NonCancellable + Dispatchers.IO) { secrets.restoreCiphertext(id, backup) }"),
        )
        // W186（外审 g6）：不能只数 catch 个数与 warn 次数——逐个取消 catch 块内钉「真的回写且先于 warn/重抛」。
        val cancelBlocks = blocksOf(body, "catch (c: CancellationException)")
        assertTrue(
            "remove 与 endpoints.remove 两处取消窗口都必须 catch CancellationException（实测 ${cancelBlocks.size} 处）",
            cancelBlocks.size == 2,
        )
        cancelBlocks.forEachIndexed { i, block ->
            val restore = listOf(
                block.indexOf("restoreBackupNonCancellable(id, backup)"),
                block.indexOf("restoreBackupOnListCancel(endpoints, secrets, id, backup)"),
            ).filter { it >= 0 }.minOrNull() ?: -1
            val warn = block.indexOf("AgentLogStore.warn(\"endpoint_secret_restore_failed_on_cancel\")")
            val rethrow = block.lastIndexOf("throw c")
            assertTrue(
                "取消 catch #$i 必须先回写密文、回写失败才 warn、最后重抛取消 [$restore,$warn,$rethrow]",
                restore >= 0 && warn > restore && rethrow > warn,
            )
        }
        // W186（外审 P2-1）：secrets.remove 取消块直接回写；endpoints.remove 取消块必须经清单真值
        // 复核助手回写——rename 已落盘后取消时清单已不含端点，无条件回写 = 无主密钥残留。
        assertTrue(
            "secrets.remove 取消块必须直接调用 NonCancellable 回写助手",
            cancelBlocks[0].contains("restoreBackupNonCancellable(id, backup)"),
        )
        assertTrue(
            "endpoints.remove 取消块必须经清单真值复核助手回写（不得无条件回写）",
            cancelBlocks[1].contains("restoreBackupOnListCancel(endpoints, secrets, id, backup)"),
        )
        val helper = braceBlock(ops, ops.indexOf("internal suspend fun restoreBackupOnListCancel("))
        val hFlat = helper.replace(Regex("\\s+"), " ")
        val checkIdx = hFlat.indexOf("withContext(NonCancellable) { endpoints.diskPresence(id) }")
        val absentIdx = hFlat.indexOf("if (presence == DiskPresence.ABSENT) return true")
        val unknownIdx = hFlat.indexOf("if (presence == DiskPresence.UNKNOWN) AgentLogStore.warn(\"endpoint_list_truth_unknown_on_cancel\")")
        val helperRestore = hFlat.indexOf("withContext(NonCancellable + Dispatchers.IO) { secrets.restoreCiphertext(id, backup) }")
        assertTrue(
            "助手必须经盘上真值 diskPresence（不经 cache 回退）→ ABSENT 不回写 → UNKNOWN 落 warn → 回写包 NonCancellable" +
                "[$checkIdx,$absentIdx,$unknownIdx,$helperRestore]",
            checkIdx >= 0 && absentIdx > checkIdx && unknownIdx > absentIdx && helperRestore > unknownIdx,
        )
        // W187（外审 c2）：复核异常必须按保守方向落 UNKNOWN（折成「已删」= 取消窗口读失败时丢密钥）。
        assertTrue(
            "复核异常必须 catch (t: Throwable) { DiskPresence.UNKNOWN } 且取消重抛先于它",
            hFlat.contains("catch (c: CancellationException) { throw c } catch (t: Throwable) { DiskPresence.UNKNOWN }"),
        )
        assertFalse("W187（外审 P3-1）：真值复核不得再经 endpoints.get(id) 的 cache 回退", helper.contains("endpoints.get(id)"))
        assertTrue(
            "取消路径回写失败必须落 warn 账（无法上屏）",
            countOf(body, "endpoint_secret_restore_failed_on_cancel") == 2,
        )
        // W183（外审报告二）：活跃端点 first() 读与写必须同属一个 best-effort try（读失败不得外泄成误报）。
        val activeRead = body.indexOf("if (settings.activeEndpointId.first() == id) {")
        val activeTry = body.lastIndexOf("try {", activeRead)
        val activeCatch = body.indexOf("catch (e: IOException)", activeRead)
        assertTrue(
            "活跃端点读写必须同属一个 best-effort try [$activeTry,$activeRead,$activeCatch]",
            activeRead >= 0 && activeTry in 0 until activeRead && activeCatch > activeRead,
        )
        assertTrue("活跃端点更新失败不得回写成「删除失败、端点仍保留」", body.contains("AgentLogStore.warn(\"endpoint_active_update_failed\")"))
        // W188（外审 P3-1 p3）：盘上真值缺失与解析失败同走 UNKNOWN（单次读盘；旧形态独立的
        // files.exists 分支无判据承重，改 ABSENT 会静默丢密钥）。
        val storeSrc = read(
            "../core-data/src/main/java/com/rickeal/liquidharness/core/data/EndpointStore.kt",
            "core-data/src/main/java/com/rickeal/liquidharness/core/data/EndpointStore.kt",
        )
        val dp = braceBlock(storeSrc, storeSrc.indexOf("internal suspend fun diskPresence("))
        val dpFlat = dp.replace(Regex("\\s+"), " ")
        assertTrue(
            "diskPresence 必须在读/解析失败（含文件缺失）时返回 UNKNOWN: $dpFlat",
            dpFlat.contains("val stored = files.read(FILE_NAME, ListSerializer(RemoteEndpoint.serializer())) ?: return DiskPresence.UNKNOWN"),
        )
        assertFalse(
            "diskPresence 不得把读失败回退成 ABSENT/PRESENT",
            dpFlat.contains("?: return DiskPresence.ABSENT") || dpFlat.contains("?: return DiskPresence.PRESENT"),
        )
    }

    private fun countOf(source: String, needle: String): Int =
        source.split(needle).size - 1

    /** 从 [from] 之后第一个 `{` 起取平衡块（含首尾花括号），用于按块核对取消 catch / 助手函数体。 */
    private fun braceBlock(source: String, from: Int): String {
        val open = source.indexOf('{', from)
        assertTrue("「${source.substring(from, minOf(from + 60, source.length))}」后找不到块起点", from >= 0 && open >= 0)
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
        throw AssertionError("块未闭合")
    }

    /** 全部 [needle] 命中处之后的平衡块（逐个 catch 块核对用）。 */
    private fun blocksOf(source: String, needle: String): List<String> {
        val out = ArrayList<String>()
        var from = 0
        while (true) {
            val idx = source.indexOf(needle, from)
            if (idx < 0) break
            val block = braceBlock(source, idx)
            out.add(block)
            from = source.indexOf(block, idx) + block.length
        }
        return out
    }

    private fun bodyOf(source: String, header: String): String {
        val start = source.indexOf(header)
        assertTrue("找不到「$header」—— 本钉子不得静默跳过", start >= 0)
        // 形参里的默认 lambda（`onDone: () -> Unit = {}`）也含 '{'：取声明行最后一个 '{'（函数体起点）。
        val lineEnd = source.indexOf('\n', start).let { if (it < 0) source.length else it }
        val open = source.lastIndexOf('{', lineEnd)
        assertTrue("「$header」后找不到函数体（open=$open）", open > start)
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
        // W203 拆分：MCP/Memory 三屏与 ExtrasViewModel 迁 :core-settings-extras。
        // Gradle 测试 cwd = 模块目录（feature-settings/）⇒ 迁移文件须走 ../ 前缀；
        // 仓根 cwd 口径下用 feature-settings/ 与 core-settings-extras/ 前缀（四种候选全覆盖）。
        return read(
            rel,
            "feature-settings/$rel",
            "../core-settings-extras/$rel",
            "core-settings-extras/$rel",
        )
    }

    /** W192 · P3-2 + W193：探测代次与 delete 复位 probing；零调用点的 clearProbe 已删除（复用时须递增 probeSeq）。 */
    @Test
    fun w192ProbeGuardsResetOnDelete() {
        val svm = settingsFile("SettingsViewModel.kt")
        assertTrue(svm.contains("private var probeSeq = 0L"))
        val testFn = bodyOf(svm, "fun test(endpoint: RemoteEndpoint, apiKey: String?)")
        assertTrue(testFn.contains("val seq = ++probeSeq"))
        assertTrue(testFn.contains("seq == probeSeq"))
        assertTrue(svm.contains("probing = if (it.probeTarget == id) false else it.probing"))
        assertTrue("零调用点的 clearProbe 已删除（W193）", !svm.contains("fun clearProbe()"))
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
