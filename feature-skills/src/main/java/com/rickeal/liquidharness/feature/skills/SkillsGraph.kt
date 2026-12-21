package com.rickeal.liquidharness.feature.skills

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.rickeal.liquidharness.core.data.AppContainer

/**
 * 技能页路由。
 *
 * route 前缀刻意保持 `settings`：`:app` 的 `routeTop()` 按**最长前缀**把子路由归到所属页签
 * （见 `AppNavigation.routeTop`），因此 `settings/skills` 天然继承设置的选中态与滑动方向 ——
 * 它本来就是设置页的一个入口。
 */
object SkillRoute {
    const val ROUTE = "settings/skills"
}

/**
 * 技能子图（W101 从 `:feature-settings` 迁出）。
 *
 * 由 `:app` 的 NavHost 调用（外壳持有唯一的 NavHostController）。本模块依赖 `:core-data`，
 * 直接收 `AppContainer` —— 与 `:feature-settings` 同口径（`:feature-tools` 的 lambda 注入
 * 是因为它刻意不依赖 core-data，两者不是同一约束）。
 */
fun NavGraphBuilder.skillsGraph(
    navController: NavHostController,
    container: AppContainer,
) {
    composable(route = SkillRoute.ROUTE) {
        val viewModel: SkillViewModel = viewModel(factory = SkillViewModel.Factory(container))
        val state by viewModel.state.collectAsStateWithLifecycle()
        LaunchedEffect(Unit) { viewModel.load() }

        var showCreate by remember { mutableStateOf(false) }
        val createError = state.createError

        SkillListScreen(
            skills = state.skills,
            onToggle = viewModel::setEnabled,
            onRefresh = { viewModel.load(refreshFirst = true) },
            onCreate = { showCreate = true },
            onBack = { navController.popBackStack() },
            loading = state.loading,
            error = state.error,
        )

        if (showCreate) {
            SkillCreateDialog(
                onDismiss = {
                    showCreate = false
                    viewModel.clearCreateError()
                },
                onConfirm = { name, description, body ->
                    viewModel.create(name, description, body) { showCreate = false }
                },
                submitting = state.creating,
                error = createError?.let { stringResource(it) },
            )
        }
    }
}
