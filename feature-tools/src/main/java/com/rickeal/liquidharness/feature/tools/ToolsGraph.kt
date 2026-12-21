package com.rickeal.liquidharness.feature.tools

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.rickeal.liquidharness.core.agent.tool.ToolRegistry
import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * 工具清单子页（只读）。
 *
 * route 前缀刻意保持 `settings`：`:app` 的 `routeTop()` 按**最长前缀**把子路由归到
 * 所属页签（见 `AppNavigation.routeTop`），因此 `settings/tools` 天然继承设置的选中态
 * 与滑动方向 —— 它本来就是设置页的一个入口。
 *
 * 路由常量住在本模块而不是 `:feature-settings`：feature ↛ feature 是 G6 的硬边，
 * 「谁拥有页面谁拥有路由」，`:app` 只做两边的粘合（把入口回调传给设置页）。
 */
object ToolsRoute {
    const val ROUTE = "settings/tools"
}

/** 沙箱文件浏览子页。前缀理由同 [ToolsRoute]。 */
object SandboxFilesRoute {
    const val ROUTE = "settings/sandbox"
}

/**
 * 工具 / 沙箱子图。
 *
 * 由 `:app` 的 NavHost 调用（外壳持有唯一的 NavHostController）。
 *
 * ## 两个入参为什么是「lambda + File」而不是 `AppContainer`
 *
 * 本模块**刻意不依赖 `:core-data`**（见 `feature-tools/build.gradle.kts` 的模块边界注释）。
 * 外壳负责把 core-data 的东西翻译成两个最小输入：
 *  - [registryProvider]：延迟求值，因为 `AppContainer.toolRegistry()` 首次调用会
 *    `mkdirs()` + `getSystemService()`（阻塞），必须在 ViewModel 的 IO 段内触发，
 *    不能在组装导航时触发；B8 起它读的是「当前会话」指针（会话层在身份切换同刻拨定，
 *    见 `core-data` 的 `ActiveSessionRegistry`），切完会话先开工具页也不会读到旧工具面；
 *    W117 起它是 suspend —— 首次取表前先等会话引导收口（冷启指针未拨定不得读 default 表）。
 *  - [sandboxRoot]：**按当前会话**取沙箱根（`filesDir/harness/sandboxes/<sid>/workspace`）。
 *    必须是 provider 而不是 `File`：W99 把工具根换成 per-session 之后，文件页仍拿旧全局根，
 *    新沙箱写的文件在页面上看不到（W101 修 P1-1）。provider 在**目的地的组合期**求值，
 *    进页面时才读「当前 sid」，不会把导航组装那一刻的根固化下来；W118 起它是 suspend ——
 *    首次取根前先等会话引导收口（冷启窗口与工具页同型，外审 P1：W117 只修了工具页）。
 *
 * ## ViewModel 的生命周期
 *
 * 两个 VM 都用 `viewModel(factory = ...)` 挂在**各自目的地**上：离开即销毁，
 * 再进来重新读 —— 沙箱是 Agent 随时在写的目录，缓存一份列表只会显示过期内容。
 */
fun NavGraphBuilder.toolsGraph(
    navController: NavHostController,
    registryProvider: suspend () -> ToolRegistry,
    sandboxRoot: suspend () -> File,
    /**
     * W99：工作区完全读写开关的**读口与写口**。与 `registryProvider` 同一条纪律 ——
     * 本模块不依赖 `:core-data`，`SettingsRepository` 的读写由外壳翻译成这两个最小输入。
     * 两者都为 null ⇒ 工具页不渲染该开关（不摆假入口）。
     */
    workspaceFullAccess: Flow<Boolean>? = null,
    onSetWorkspaceFullAccess: (suspend (Boolean) -> Unit)? = null,
) {
    composable(route = ToolsRoute.ROUTE) {
        val viewModel: ToolsViewModel = viewModel(factory = ToolsViewModel.Factory(registryProvider))
        val state by viewModel.state.collectAsStateWithLifecycle()
        LaunchedEffect(Unit) { viewModel.load() }
        val scope = rememberCoroutineScope()
        val fullAccess = workspaceFullAccess?.collectAsStateWithLifecycle(false)?.value ?: false

        ToolsScreen(
            tools = state.tools,
            onBack = { navController.popBackStack() },
            loading = state.loading,
            error = state.toolsError,
            workspaceFullAccess = fullAccess,
            onSetWorkspaceFullAccess = onSetWorkspaceFullAccess?.let { setter ->
                { enabled: Boolean -> scope.launch { setter(enabled) } }
            },
        )
    }

    composable(route = SandboxFilesRoute.ROUTE) {
        // provider 在目的地组合期求值：每次进页面都按当前会话 sid 取根（W118 起
        // 经 awaitSettled 等引导收口，见 KDoc）；VM 在自己的 IO 段内解析后缓存。
        val viewModel: SandboxFilesViewModel = viewModel(
            factory = SandboxFilesViewModel.Factory(sandboxRoot),
        )
        val state by viewModel.state.collectAsStateWithLifecycle()
        // 分享要 Context（FileProvider + startActivity），但 VM 里刻意只认 File：
        // 拿 Context 会让 ViewModel 持有 Activity 引用。合并点在本处 —— 外壳取 Context，
        // VM 只交出 canonical 判定过的 File。
        val context = LocalContext.current

        SandboxFilesScreen(
            state = state,
            onBack = { navController.popBackStack() },
            onRefresh = viewModel::refresh,
            onToggle = viewModel::toggle,
            onPreview = viewModel::onPreview,
            onDelete = viewModel::delete,
            // W91 审查 P1-1：越界（fileFor == null）由 shareSandboxFile 统一走失败 Toast，
            // 不再用 ?.let 静默吞掉。
            onShare = { node -> shareSandboxFile(context, viewModel.fileFor(node)) },
            onDismissPreview = viewModel::dismissPreview,
        )
    }
}
