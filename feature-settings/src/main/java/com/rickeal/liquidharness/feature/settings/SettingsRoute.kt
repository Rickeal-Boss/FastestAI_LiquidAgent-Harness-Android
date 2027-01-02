package com.rickeal.liquidharness.feature.settings

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.rickeal.liquidharness.core.data.AppContainer
import com.rickeal.liquidharness.core.model.ChatMessage
import java.io.File

/**
 * 设置一级目的地。route 前缀刻意保持 `settings`：`app` 的 `routeTop()` 按**最长前缀**把子路由
 * 归到所属页签，因此 `settings/endpoints`、`settings/endpoints/edit` 天然继承设置的选中态与滑动方向，
 * 不需要在子路由上再登记一次。
 */
object SettingsRoute {
    const val ROUTE = "settings"
}

/** 端点列表（设置子页）。 */
object EndpointListRoute {
    const val ROUTE = "settings/endpoints"
}

/**
 * 端点编辑 / 新增（设置子页）。可选参数用**查询段模式**（`?id={id}`）+ `nullable = true`：
 * 缺省即「新增」；注册必须用 [PATTERN]、导航必须用 [build]（不同源会让 `id` 静默解析不出）。
 */
object EndpointEditRoute {
    const val ARG_ID = "id"
    private const val PATH = "settings/endpoints/edit"
    val PATTERN: String = "$PATH?$ARG_ID={$ARG_ID}"

    fun build(id: String?): String = if (id.isNullOrBlank()) PATH else "$PATH?$ARG_ID=$id"
}

/** MCP 服务器列表子页（W3）。 */
object McpListRoute {
    const val ROUTE = "settings/mcp"
}

/** MCP 服务器编辑子页（W3）。`id` 缺省 = 新增。 */
object McpEditRoute {
    const val ARG_ID = "id"
    private const val PATH = "settings/mcp/edit"
    val PATTERN: String = "$PATH?$ARG_ID={$ARG_ID}"

    fun build(id: String?): String = if (id.isNullOrBlank()) PATH else "$PATH?$ARG_ID=$id"
}

/** 长期记忆子页（W3）。 */
object MemoryRoute {
    const val ROUTE = "settings/memory"
}

/** 各模型 Token 用量子页（W206）。 */
object UsageRoute {
    const val ROUTE = "settings/usage"
}

/**
 * 设置模块的路由图（由 `:app` 的 NavHost 调用）。图定义放 feature 模块：新增子页只动本文件。
 * 「借来的」入口 [onOpenTools] / [onOpenSandbox] / [onOpenDiagnostics] / [onImportSession]：
 * 工具/沙箱页在 `:feature-tools`（feature ↛ feature 是 G6 硬边）⇒ 入口由外壳注入回调
 * （null = 本构建没有该页，不摆假入口）；[onImportSession] 同理（解析器在 core-data 可见，
 * 落点 ChatViewModel 在 core-chat-state 不可见，null = 非 debuggable 不渲染）。
 */
fun NavGraphBuilder.settingsGraph(
    navController: NavHostController,
    container: AppContainer,
    appVersion: String,
    onOpenTools: (() -> Unit)? = null,
    onOpenSandbox: (() -> Unit)? = null,
    /** W101：技能页迁到 `:feature-skills`（G10 处置）—— 入口动作由外壳注入，理由同 [onOpenTools]。 */
    onOpenSkills: (() -> Unit)? = null,
    /** W99 诊断导出页（页面与生成器都在 `:app`，reason 见 `DiagnosticsViewModel` 类头）。 */
    onOpenDiagnostics: (() -> Unit)? = null,
    onImportSession: ((List<ChatMessage>) -> Unit)? = null,
    /** W210：用量导出件的系统分享（:app 的 FileProvider lambda 注入；null = 不提供分享入口）。 */
    onShareUsage: ((File) -> Unit)? = null,
    debugTools: Boolean = false,
) {
    composable(route = SettingsRoute.ROUTE) {
        val viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(container))
        val state by viewModel.state.collectAsStateWithLifecycle()
        // 从端点页返回时活跃端点可能变了，必须重读，否则「当前：xxx」还显示旧值。
        LaunchedEffect(Unit) { viewModel.refresh() }

        SettingsScreen(
            state = state,
            appVersion = appVersion,
            onManageEndpoints = { navController.navigate(EndpointListRoute.ROUTE) },
            onManageSkills = onOpenSkills,
            onManageMcp = { navController.navigate(McpListRoute.ROUTE) },
            onManageMemory = { navController.navigate(MemoryRoute.ROUTE) },
            onManageTools = onOpenTools,
            onManageSandbox = onOpenSandbox,
            onOpenUsage = { navController.navigate(UsageRoute.ROUTE) },
            // 导入落点 ChatViewModel 在 :core-chat-state（feature↛feature 是 G6 硬边）⇒ 由外壳注入落点。
            onImportSession = onImportSession,
            // W6 调试项：只在 debuggable 包注入回调，非 debug 不渲染该行（「回调 null = 不摆假入口」）。
            onSetCompressContext = if (debugTools) viewModel::setCompressContext else null,
            // W224：剪贴板读取开关。**用户功能**（默认关 = fail-closed）⇒ 恒注入，不挂 debugTools。
            onSetAllowClipboardRead = viewModel::setAllowClipboardRead,
            // W8：Markdown 渲染开关。**单一真值源 = DataStore**，直接 collect（不绕 SettingsUiState）。
            markdownRender = container.settings.markdownRender.collectAsStateWithLifecycle(
                com.rickeal.liquidharness.core.data.SettingsRepository.DEFAULT_MARKDOWN_RENDER,
            ).value,
            onSetMarkdownRender = viewModel::setMarkdownRender,
            // W99：诊断导出入口（页面在 :app）+ 采集开关（单一真值源 = DataStore 直接 collect）。
            onOpenDiagnostics = onOpenDiagnostics,
            diagnosticsCapture = container.settings.diagnosticsCapture.collectAsStateWithLifecycle(
                com.rickeal.liquidharness.core.data.SettingsRepository.DEFAULT_DIAGNOSTICS_CAPTURE,
            ).value,
            onSetDiagnosticsCapture = viewModel::setDiagnosticsCapture,
            // W126 批D：玻璃质感三预设档（单一真值源 = DataStore，与 markdownRender 同款直采）。
            glassPreset = container.settings.glassPreset.collectAsStateWithLifecycle("").value,
            onSetGlassPreset = viewModel::setGlassPreset,
            // W167：背景模糊总闸（单一真值源 = DataStore；ViewModel 双写进程 override）。
            enableBackdropBlur = container.settings.enableBackdropBlur.collectAsStateWithLifecycle(
                com.rickeal.liquidharness.core.data.SettingsRepository.DEFAULT_ENABLE_BACKDROP_BLUR,
            ).value,
            onSetBackdropBlur = viewModel::setEnableBackdropBlur,
            // W135：自定义壁纸（单一真值源 = DataStore；空串 = 默认壁纸）。
            wallpaperUri = container.settings.wallpaperUri.collectAsStateWithLifecycle("").value,
            onPickWallpaper = viewModel::setWallpaperUri,
            onClearWallpaper = { viewModel.setWallpaperUri("") },
        )
        // W7 切换守卫：设为当前端点的 BLOCKED 原因卡与放行确认（W129 窗口档位入口已移出设置页）。
        SwitchDialogs(state = state, viewModel = viewModel)
    }
    // 子图拆分只为守 G11（单方法 ≤120 行）；路由语义不变，仍挂在同一个 graph 下。
    endpointGraph(navController, container)
    extrasGraph(navController, container, onShareUsage)
}

/** 端点子图（列表 + 编辑）。单独成函数是 G11 要求（方法 ≤120 行），不是分层：仍挂同一 graph 下。 */
private fun NavGraphBuilder.endpointGraph(
    navController: NavHostController,
    container: AppContainer,
) {
    composable(route = EndpointListRoute.ROUTE) {
        val viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(container))
        val state by viewModel.state.collectAsStateWithLifecycle()
        LaunchedEffect(Unit) { viewModel.refresh() }

        EndpointListScreen(
            state = state,
            onBack = { navController.popBackStack() },
            onAdd = { navController.navigate(EndpointEditRoute.build(null)) },
            onEdit = { id -> navController.navigate(EndpointEditRoute.build(id)) },
            onSetActive = viewModel::setActive,
            onDelete = { id -> viewModel.delete(id) },
        )
        // W7 切换守卫：「设为当前」的 BLOCKED 原因卡与放行二次确认。
        SwitchDialogs(state = state, viewModel = viewModel)
    }

    composable(
        route = EndpointEditRoute.PATTERN,
        arguments = listOf(
            navArgument(EndpointEditRoute.ARG_ID) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
        ),
    ) { entry ->
        val viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(container))
        val state by viewModel.state.collectAsStateWithLifecycle()
        val endpointId = entry.arguments?.getString(EndpointEditRoute.ARG_ID)
        LaunchedEffect(endpointId) { viewModel.refresh() }
        // 保存成功才退栈：失败必须留在本页把错误码渲染出来（见 SettingsUiState.saveCompleted）。
        LaunchedEffect(state.saveCompleted) {
            if (state.saveCompleted) {
                viewModel.consumeSaveCompleted()
                navController.popBackStack()
            }
        }

        val initial = remember(state.endpoints, endpointId) {
            endpointId?.let { id -> state.endpoints.firstOrNull { it.id == id } }
        }
        val hasSecret = remember(endpointId) {
            endpointId != null && viewModel.secretFor(endpointId)
        }

        EndpointEditScreen(
            initial = initial,
            probing = state.probing,
            probeResult = state.probeResult,
            saveError = state.saveError,
            deleteError = state.deleteError,
            deleting = state.deleting,
            hasStoredSecret = hasSecret,
            onBack = { navController.popBackStack() },
            onSave = { endpoint, apiKey -> viewModel.save(endpoint, apiKey) },
            onTest = viewModel::test,
            // W181：只有删除成功才退栈（失败留在本页把 deleteError 渲染出来）。
            onDelete = { id -> viewModel.delete(id) { navController.popBackStack() } },
        )
        // W7 切换守卫：编辑当前端点 / 首存时容量不足的 BLOCKED 原因卡（save 内判定）。
        SwitchDialogs(state = state, viewModel = viewModel)
    }
}

/** 技能 / MCP / 记忆子图（W3 新增的三页）。 */
private fun NavGraphBuilder.extrasGraph(
    navController: NavHostController,
    container: AppContainer,
    onShareUsage: ((File) -> Unit)? = null,
) {
    composable(route = McpListRoute.ROUTE) {
        val viewModel: ExtrasViewModel = viewModel(factory = ExtrasViewModel.Factory(container))
        val state by viewModel.state.collectAsStateWithLifecycle()
        LaunchedEffect(Unit) { viewModel.loadMcp() }

        McpServerListScreen(
            servers = state.mcp,
            onToggle = viewModel::toggleMcp,
            onEdit = { id -> navController.navigate(McpEditRoute.build(id)) },
            onAdd = { navController.navigate(McpEditRoute.build(null)) },
            onRefresh = viewModel::refreshMcp,
            onDelete = viewModel::deleteMcp,
            onBack = { navController.popBackStack() },
            loading = state.mcpLoading,
            error = state.error,
            // W213/W214：删除在途透传（确认键禁用；MCP 专属位）。
            deleting = state.deletingMcp,
        )
    }

    composable(
        route = McpEditRoute.PATTERN,
        arguments = listOf(
            navArgument(McpEditRoute.ARG_ID) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
        ),
    ) { entry ->
        val viewModel: ExtrasViewModel = viewModel(factory = ExtrasViewModel.Factory(container))
        val state by viewModel.state.collectAsStateWithLifecycle()
        val serverId = entry.arguments?.getString(McpEditRoute.ARG_ID)
        LaunchedEffect(serverId) { viewModel.loadMcp() }

        val initial = remember(state.mcp, serverId) {
            val row = serverId?.let { id -> state.mcp.firstOrNull { it.id == id } }
            if (row == null) {
                McpDraft()
            } else {
                McpDraft(
                    id = row.id,
                    alias = row.alias,
                    url = row.url,
                    // token 不回填（与端点编辑同一条纪律）。
                    token = "",
                    allowPrivateNetwork = row.allowPrivateNetwork,
                    enabled = row.enabled,
                )
            }
        }

        McpServerEditScreen(
            initial = initial,
            isNew = serverId == null,
            onSave = { draft -> viewModel.saveMcp(draft) { navController.popBackStack() } },
            onTest = { draft -> viewModel.testMcp(draft) },
            onBack = { navController.popBackStack() },
            testing = state.mcpTesting,
            testResult = state.mcpTestResult,
            error = state.error,
        )
    }

    composable(route = MemoryRoute.ROUTE) {
        val viewModel: ExtrasViewModel = viewModel(factory = ExtrasViewModel.Factory(container))
        val state by viewModel.state.collectAsStateWithLifecycle()
        LaunchedEffect(Unit) { viewModel.loadMemory() }

        MemoryScreen(
            entries = state.memory,
            onDelete = viewModel::deleteMemory,
            onEdit = viewModel::updateMemory,
            onBack = { navController.popBackStack() },
            loading = state.memoryLoading,
            error = state.error,
            renderedCount = state.memoryRenderedCount,
            // W213/W214：删除在途透传（确认键禁用；记忆专属位）。
            deleting = state.deletingMemory,
        )
    }

    composable(route = UsageRoute.ROUTE) {
        val viewModel: UsageViewModel = viewModel(factory = UsageViewModel.Factory(container))
        val state by viewModel.state.collectAsStateWithLifecycle()
        LaunchedEffect(Unit) { viewModel.load() }

        val context = androidx.compose.ui.platform.LocalContext.current
        UsageScreen(
            ledger = state.ledger,
            loading = state.loading,
            onBack = { navController.popBackStack() },
            endpointLabels = state.endpointLabels,
            onClear = viewModel::clear,
            onExport = {
                viewModel.export { file ->
                    if (file != null) {
                        onShareUsage?.invoke(file)
                    } else {
                        // W210 审查 P3-2：写盘失败 UI 不得零反馈（与 shareUsage 内部失败 Toast 对称）。
                        android.widget.Toast.makeText(
                            context,
                            R.string.settings_usage_export_failed,
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            },
        )
    }
}
