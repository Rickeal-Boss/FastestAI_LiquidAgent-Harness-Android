package com.rickeal.liquidharness.ui

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.rickeal.liquidharness.ui.R
import com.rickeal.liquidharness.core.data.AppContainer
import com.rickeal.liquidharness.core.design.liquid.backdrops.LayerBackdrop
import com.rickeal.liquidharness.core.design.liquid.backdrops.layerBackdrop
import com.rickeal.liquidharness.core.model.ChatMessage
import com.rickeal.liquidharness.core.model.RemoteEndpoint
import com.rickeal.liquidharness.feature.chat.ChatScreen
import com.rickeal.liquidharness.feature.chat.ChatViewModel
import com.rickeal.liquidharness.feature.chat.DiagnosticsRoute
import com.rickeal.liquidharness.feature.chat.ModelEndpointSheet
import com.rickeal.liquidharness.feature.chat.DiagnosticsScreen
import com.rickeal.liquidharness.feature.settings.SettingsRoute
import com.rickeal.liquidharness.feature.settings.settingsGraph
import com.rickeal.liquidharness.feature.skills.SkillRoute
import com.rickeal.liquidharness.feature.skills.skillsGraph
import com.rickeal.liquidharness.feature.tools.SandboxFilesRoute
import com.rickeal.liquidharness.feature.tools.ToolsRoute
import com.rickeal.liquidharness.feature.tools.toolsGraph

/**
 * 导航宿主：一级目的地（对话 / 设置）+ 子图（settingsGraph / toolsGraph / skillsGraph）与诊断导出页。
 * @param recordBackdrop 非 null 时录进该 LayerBackdrop（竖栏传 null）。
 */
@Composable
internal fun AppNavHost(
    navController: NavHostController,
    container: AppContainer,
    reduceMotion: Boolean,
    recordBackdrop: LayerBackdrop?,
    onOpenDrawer: () -> Unit,
    callbacks: ShellCallbacks,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appVersion = rememberAppVersion(context)
    // 会话导入一次性信箱（W6）：UI 载荷不放容器（否则 8 MiB 挂到进程结束）；提升到 NavHost 之上。
    val pendingImport = remember { mutableStateOf<List<ChatMessage>?>(null) }
    // W61/R5 恢复卡：读落盘 journal 找未结算 run；「继续」只清标记，不冒充还原。
    val pendingRecovery = remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { pendingRecovery.value = kotlinx.coroutines.withContext(Dispatchers.IO) { container.runRecovery.findUnsettled() } } // W194：调用层 IO 边界对齐（readAll 底层已自带 IO）
    val importEnabled = remember(context) { isDebuggable(context) }

    NavHost(
        navController = navController,
        // 必须与 composable 注册的 route 同源，否则 navigateTop 的 popUpTo 静默失效（见 CHAT_ROUTE KDoc）。
        startDestination = CHAT_ROUTE,
        modifier = modifier
            .fillMaxSize()
            .then(
                if (recordBackdrop != null) Modifier.layerBackdrop(recordBackdrop) else Modifier,
            ),
        // 页签切换 = 1:1 整页平移（W130：两页同速、无缝贴边，去视差与交叉淡入）；四方向显式给值；reduceMotion 时 tween(0)（近瞬时切页，保留层级变化）。
        enterTransition = { pushEnter(reduceMotion) },
        exitTransition = { pushExit(reduceMotion) },
        popEnterTransition = { popEnter(reduceMotion) },
        popExitTransition = { popExit(reduceMotion) },
    ) {
        composable(CHAT_ROUTE) {
            ChatTiltedDestination(navController, container, reduceMotion, onOpenDrawer, pendingImport)
        }
        settingsGraph(
            navController = navController,
            container = container,
            appVersion = appVersion,
            // 工具页 / 沙箱页在 :feature-tools（W4 因 G10 行数闸门从设置模块拆出）；feature ↛ feature 是 G6 硬边 ⇒ 由外壳把「跳到那一页」作为回调注入设置页。
            onOpenTools = { navController.navigate(ToolsRoute.ROUTE) },
            onOpenSandbox = { navController.navigate(SandboxFilesRoute.ROUTE) },
            // W99 诊断导出：预览页已迁 :feature-chat，设置模块仍只留一行入口 —— 与上面两个入口同一套回调注入。
            onOpenDiagnostics = { navController.navigate(DiagnosticsRoute.ROUTE) },
            onOpenSkills = { navController.navigate(SkillRoute.ROUTE) },
            // W210：用量导出件的系统分享（FileProvider lambda，同 W99 诊断导出的注入方式；W216 经 ShellCallbacks 注入）。
            onShareUsage = { file -> callbacks.shareUsage(context, file) },
            // 会话导入（W6）：解析在设置页，落点是对话页的 ChatViewModel ⇒ 外壳转交；仅 debuggable 注入。
            onImportSession = if (importEnabled) {
                { messages ->
                    pendingImport.value = messages
                    // 落到对话页本身就是「导入成功」的反馈（题面已经在屏幕上）。
                    navController.navigateTop(CHAT_ROUTE)
                }
            } else {
                null
            },
            // 自动压缩开关同理：只在 debuggable 安装包上出现（设置页按回调是否为 null 决定渲染）。
            debugTools = importEnabled,
        )
        toolsGraph(
            navController = navController,
            registryProvider = container::toolRegistryWhenReady,
            // W101/P1-1 按当前会话取沙箱根（组合期求值）+ W118 awaitSettled 门闩（外审 P1）。
            sandboxRoot = container::activeSandboxRootWhenReady,
            // W99：工作区完全读写开关（只免三件工作区工具的审批卡；W201 起 memory_write 不在内）；与 registryProvider 同一纪律：feature-tools 不依赖 core-data，外壳翻译成最小输入。
            workspaceFullAccess = container.settings.workspaceFullAccess,
            onSetWorkspaceFullAccess = { container.settings.setWorkspaceFullAccess(it) },
        )
        skillsGraph(
            navController = navController,
            container = container,
        )
        // W99 诊断导出页（已迁 :feature-chat）：产物目录与两个 app 内部符号仍留 :app，lambda 注入。
        composable(DiagnosticsRoute.ROUTE) {
            DiagnosticsTiltedDestination(navController, container, reduceMotion, appVersion, context, callbacks)
        }
    }
    if (pendingRecovery.value != null) {
        val recoveryScope = rememberCoroutineScope()
        AlertDialog(
            onDismissRequest = { pendingRecovery.value = null },
            title = { Text(stringResource(R.string.recovery_title)) },
            text = { Text(stringResource(R.string.recovery_body)) },
            confirmButton = {
                TextButton(onClick = {
                    val id = pendingRecovery.value
                    pendingRecovery.value = null
                    // W192·M-4/W193：阻塞 IO 不得在 Main；+NonCancellable 防派发前取消 ⇒ 没落盘、卡复弹。
                    if (id != null) recoveryScope.launch(Dispatchers.IO + kotlinx.coroutines.NonCancellable) { container.runRecovery.continueRun(id) }
                }) {
                    Text(stringResource(R.string.recovery_continue))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingRecovery.value = null
                    recoveryScope.launch(Dispatchers.IO + kotlinx.coroutines.NonCancellable) { container.runRecovery.discard() }
                }) { Text(stringResource(R.string.recovery_discard)) }
            },
        )
    }
}

/** 本安装包是否 debuggable（读 manifest 标志，不用库模块 BuildConfig）。 */
@Suppress("DEPRECATION")
private fun isDebuggable(context: Context): Boolean = runCatching {
    (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
}.getOrDefault(false)

/** 取安装包版本名（packageManager 而非库模块 BuildConfig）。 */
@Suppress("DEPRECATION")
@Composable
private fun rememberAppVersion(context: Context): String =
    androidx.compose.runtime.remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull()
            .orEmpty()
    }

/** 转场偏移纯函数（W131 P3）：整页宽 × 视差 × 方向（行为判据见 AppNavigationTest）。 */
internal fun slideOffsetPx(fullWidth: Int, parallax: Float, dir: Int): Int =
    (fullWidth * parallax).toInt() * dir

private fun AnimatedContentTransitionScope<NavBackStackEntry>.pushEnter(
    reduceMotion: Boolean,
): EnterTransition {
    val dir = slideDirection(initialState.destination.route, targetState.destination.route)
    return slideInHorizontally(
        initialOffsetX = { fullWidth -> slideOffsetPx(fullWidth, PUSH_ENTER_PARALLAX, dir) },
        animationSpec = tween(
            if (reduceMotion) 0 else PUSH_SLIDE_MS,
            easing = FastOutSlowInEasing,
        ),
    )
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.pushExit(
    reduceMotion: Boolean,
): ExitTransition {
    val dir = slideDirection(initialState.destination.route, targetState.destination.route)
    return slideOutHorizontally(
        targetOffsetX = { fullWidth -> slideOffsetPx(fullWidth, PUSH_EXIT_PARALLAX, -dir) },
        animationSpec = tween(
            if (reduceMotion) 0 else PUSH_SLIDE_MS,
            easing = FastOutSlowInEasing,
        ),
    )
}

/** pop 返回方向：同组固定 −1、跨组沿用 slideDirection（W133 用 popSlideDirection）；勿再取负（W130 订正双重取反）。 */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.popEnter(
    reduceMotion: Boolean,
): EnterTransition {
    val dir = popSlideDirection(initialState.destination.route, targetState.destination.route)
    return slideInHorizontally(
        initialOffsetX = { fullWidth -> slideOffsetPx(fullWidth, PUSH_ENTER_PARALLAX, dir) },
        animationSpec = tween(
            if (reduceMotion) 0 else PUSH_SLIDE_MS,
            easing = FastOutSlowInEasing,
        ),
    )
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.popExit(
    reduceMotion: Boolean,
): ExitTransition {
    val dir = popSlideDirection(initialState.destination.route, targetState.destination.route)
    return slideOutHorizontally(
        targetOffsetX = { fullWidth -> slideOffsetPx(fullWidth, PUSH_EXIT_PARALLAX, -dir) },
        animationSpec = tween(
            if (reduceMotion) 0 else PUSH_SLIDE_MS,
            easing = FastOutSlowInEasing,
        ),
    )
}

/* ------------------------------------------------- W129/D2 目的地（拆自 AppNavHost，守 G11） */

/** 对话页目的地：3D 透视转场包装（AppNavHost 外提守 G11；wrapper 与 slide/fade 正交）。 */
@Composable
private fun AnimatedContentScope.ChatTiltedDestination(
    navController: NavHostController,
    container: AppContainer,
    reduceMotion: Boolean,
    onOpenDrawer: () -> Unit,
    pendingImport: MutableState<List<ChatMessage>?>,
) {
    TiltedPage(reduceMotion) {
        ChatRoute(
            container = container,
            onOpenSettings = { navController.navigateTop(SettingsRoute.ROUTE) },
            // W91：顶栏的沙箱出口（普通路由压栈，回来时回到对话页原位）。
            onOpenSandbox = { navController.navigate(SandboxFilesRoute.ROUTE) },
            onOpenDrawer = onOpenDrawer,
            pendingImport = pendingImport,
        )
    }
}

/** 诊断导出页目的地：同款 wrapper，产物/符号由 :app lambda 注入。 */
@Composable
private fun AnimatedContentScope.DiagnosticsTiltedDestination(
    navController: NavHostController,
    container: AppContainer,
    reduceMotion: Boolean,
    appVersion: String,
    context: android.content.Context,
    callbacks: ShellCallbacks,
) {
    TiltedPage(reduceMotion) {
        DiagnosticsScreen(
            container = container,
            appVersion = appVersion,
            isProbeLine = callbacks.isProbeLine,
            onShare = { file -> callbacks.shareDiagnostics(context, file) },
            onBack = { navController.popBackStack() },
        )
    }
}
