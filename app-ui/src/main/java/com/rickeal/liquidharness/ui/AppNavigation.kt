package com.rickeal.liquidharness.ui

import android.app.Activity
import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.rickeal.liquidharness.ui.R
import com.rickeal.liquidharness.core.design.TabBarPlacement
import com.rickeal.liquidharness.core.design.TabSpec
import com.rickeal.liquidharness.feature.settings.SettingsRoute

/** 对话页路由（定义在 :app 以决定 startDestination；与 composable 注册同源，否则 popUpTo 静默失效）。 */
internal const val CHAT_ROUTE = "chat"

/** 一级目的地枚举（页签条 / 竖栏 / 选中态 / 滑动方向全部由此派生）；文案资源化。 */
internal enum class TopDestination(
    @StringRes val labelRes: Int,
    val route: String,
) {
    CHAT(R.string.tab_chat, CHAT_ROUTE),
    SETTINGS(R.string.tab_settings, SettingsRoute.ROUTE),
}

/** 对话页签图标（自绘，零新增依赖；material-icons-extended 在 :app 未声明）。 */
private val ChatTabIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ChatBubble",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(20f, 2f)
            horizontalLineTo(4f)
            curveTo(2.9f, 2f, 2f, 2.9f, 2f, 4f)
            verticalLineTo(22f)
            lineTo(6f, 18f)
            horizontalLineTo(20f)
            curveTo(21.1f, 18f, 22f, 17.1f, 22f, 16f)
            verticalLineTo(4f)
            curveTo(22f, 2.9f, 21.1f, 2f, 20f, 2f)
            close()
        }
    }.build()
}

/** 一级目的地 → 图标。枚举加项时这里的 `when` 不穷尽会**编译失败**（天然守卫）。 */
internal fun iconOf(destination: TopDestination): ImageVector = when (destination) {
    TopDestination.CHAT -> ChatTabIcon
    TopDestination.SETTINGS -> Icons.Filled.Settings
}

/** TopDestination → [TabSpec]（文案/图标在壳层解析；core-overlay 不认识 app R）。 */
@Composable
internal fun topDestinationTabs(): List<TabSpec> = TopDestination.entries.map { destination ->
    TabSpec(label = stringResource(destination.labelRes), icon = iconOf(destination))
}

/** route → 一级目的地的最长前缀匹配（子路由自然继承所属页签）。 */
internal fun routeTop(route: String?): TopDestination? {
    if (route == null) return null
    return TopDestination.entries
        .filter {
            route == it.route ||
                route.startsWith("${it.route}?") ||
                route.startsWith("${it.route}/")
        }
        .maxByOrNull { it.route.length }
}

/** 一级目的地在一级导航里的序号；未知 route 归 0（对话）。 */
internal fun topIndex(route: String?): Int =
    routeTop(route)?.let { TopDestination.entries.indexOf(it) } ?: 0

/** 页签切换的滑动方向：+1 = 新页从右入（序号增大），-1 = 从左入；子路由按所属一级目的地计。 */
internal fun slideDirection(initialRoute: String?, targetRoute: String?): Int =
    if (topIndex(targetRoute) >= topIndex(initialRoute)) 1 else -1
/** pop 方向（W133 P1-1）：同 topIndex 固定 −1（退回上一层）；跨组沿用 [slideDirection]。 */
internal fun popSlideDirection(initialRoute: String?, targetRoute: String?): Int =
    if (topIndex(initialRoute) == topIndex(targetRoute)) -1 else slideDirection(initialRoute, targetRoute)

/** 当前 route 是否指向对话页（保留 `?` 前缀判据）。 */
internal fun isChatRoute(route: String): Boolean =
    route == CHAT_ROUTE || route.startsWith("$CHAT_ROUTE?")

/**
 * 顶层页签跳转：必须 popUpTo 到起始目的地（否则回退栈无限增长且每次切页重建 ViewModel）。
 * W217：去掉状态保存/恢复（用户字面裁决「页签点击固定回落根路由」）——切回设置页签时
 * 不再恢复上次停留的子页（如 settings/tools），只落设置根；子页栈随之清空。
 */
internal fun NavHostController.navigateTop(route: String) {
    navigate(route) {
        popUpTo(graph.startDestinationId) {
            inclusive = false
        }
        launchSingleTop = true
    }
}

/** 返回键兜底收敛的 pop 次数上限（固定上限，不押在 Navigation 内部实现上）。 */
internal const val MAX_BACK_STACK_DRAIN = 12

/** W217：系统返回键分派动作（层级回落：设置子页 → 页签根/对话根 → 退出）。 */
internal enum class BackAction { EXIT_APP, POP_SUB, GO_CHAT }

/**
 * W217 层级返回判定（纯函数）：对话根且无上一页 → 退出；设置族且栈内有上一页 → pop 一级；
 * 其余 → 收敛回对话根。设置根（settings）同样吃 POP_SUB —— popBackStack 回到对话根。
 */
internal fun backAction(route: String?, hasPrevious: Boolean): BackAction = when {
    route == null -> BackAction.GO_CHAT
    isChatRoute(route) && !hasPrevious -> BackAction.EXIT_APP
    routeTop(route) == TopDestination.SETTINGS && hasPrevious -> BackAction.POP_SUB
    else -> BackAction.GO_CHAT
}

/**
 * W217：层级返回后是否补展开坞 —— 只有真的落到对话根且返回前不在对话页
 * （子页 pop 回设置根时不得展开坞）。
 */
internal fun shouldExpandDockAfterBack(landedRoute: String?, selected: TopDestination): Boolean =
    landedRoute != null && isChatRoute(landedRoute) && shouldExpandDockOnBack(selected)

/**
 * 页签点击是否需要执行 navigateTop —— **按当前路由判，不按选中态判**（W218，兑现用户字面
 * 「页签点击固定回落根」的另一半）：停留在本页签的子页（如 settings/tools）时点本页签，
 * 选中态未变但路由不是页签根 ⇒ 仍须回落根；已在页签根 ⇒ 不动作。
 * route 为 null 时保守跳转（fail-safe，与 backAction 的 null 分支同向）。
 */
internal fun shouldNavigateTopForTab(currentRoute: String?, destination: TopDestination): Boolean =
    currentRoute != destination.route

/**
 * 系统返回键分派（W217 层级回落）：子页 pop 一级 → 页签根收敛回对话根 → 对话根且无上一页
 * 才退出应用。落点由调用方回读当前路由判定（见 [shouldExpandDockAfterBack]）。
 */
internal fun twoStageBack(navController: NavHostController, activity: Activity?) {
    val route = navController.currentBackStackEntry?.destination?.route
    val action = backAction(route, navController.previousBackStackEntry != null)
    when (action) {
        BackAction.EXIT_APP -> {
            // 已在对话根且栈里只剩它 → 退出应用。显式判空：解析不到 Activity 时静默什么都不做会让用户「按返回没反应」且无迹可寻，这条日志是唯一线索。
            if (activity != null) {
                activity.finish()
            } else {
                Log.w(TAG, "back exit failed: LocalActivity is null, cannot call finish()")
            }
        }
        BackAction.POP_SUB -> {
            // 设置族子页逐级回落；pop 失败时退回对话根兜底（不留在死页）。
            if (!navController.popBackStack()) goChatRoot(navController)
        }
        BackAction.GO_CHAT -> goChatRoot(navController)
    }
}

/** 收敛回对话根（W217 自 [twoStageBack] 抽出，行为与 W127 起逐字节一致）。 */
private fun goChatRoot(navController: NavHostController) {
    navController.navigateTop(CHAT_ROUTE)
    // 兜底收敛：navigateTop 依赖 graph.startDestinationId 命中对话页，一旦被改坏 popUpTo 会静默失败、
    // 栈继续增长；这里强制 pop 到只剩栈底，让「再按一次就退出」不依赖 popUpTo 是否生效。
    for (i in 0 until MAX_BACK_STACK_DRAIN) {
        if (navController.previousBackStackEntry == null) break
        if (!navController.popBackStack()) break
    }
    if (navController.previousBackStackEntry != null) {
        Log.w(
            TAG,
            "back-stack drain failed after $MAX_BACK_STACK_DRAIN pops; " +
                "check that startDestination and the composable route are the same string",
        )
    }
}

/** 本文件诊断日志的 tag（twoStageBack 两处兜底警告）。 */
private const val TAG = "AppNavigation"

/**
 * 顶层页签切换的 1:1 整页平移参数（W130）：入/退场各整页宽（1.0）、slide 400ms FastOutSlowIn。
 * 反转留证：旧 260ms 视差+交叉淡入与胶囊 TabSwitch（≈120ms）同量级快放完 ⇒ Liquid 来不及被看见；
 * 改平移后与慢档 TabGlide（≈320ms）两轴同窗、1:1 拼接无缝。reduceMotion 仍 tween(0)（可 seek，勿换 spring）。
 */
internal const val PUSH_ENTER_PARALLAX = 1.0f
internal const val PUSH_EXIT_PARALLAX = 1.0f
internal const val PUSH_SLIDE_MS = 400

/**
 * 页切换是否触发坞自动 blob 展开（W130/E R3，纯函数，判据 = DockAutoExpandTest）。
 * Bottom + 坞收起且非动画窗（`dockActive=false`）+ 页签真切换（首拍 previous==next 不算）才展开；
 * 「选完即收」压制在 W131 改由 DockAutoExpandOnSwitch 来源判别承担，本函数 dockActive 门只挡动画窗内非点选切换。
 */
internal fun shouldAutoExpand(
    previous: TopDestination,
    next: TopDestination,
    placement: TabBarPlacement,
    dockTarget: Boolean,
    dockActive: Boolean,
): Boolean = placement == TabBarPlacement.Bottom && !dockTarget && !dockActive && previous != next

/**
 * W130/E R3：页切换联动坞自动展开（效应壳；落本文件守 app 单文件 350 门）。
 * 真前值追踪：首拍 previous == next（冷启守卫），之后 previous 恒为上一次 selected。
 * W131 P2 订正：只靠 `dockActive` 门压「选完即收」有两个洞——reduceMotion 下 snapTo 无动画窗
 * （点选切页被误判成真切换重开）、收起动画窗内的返回键被压掉后无补触发。改用**来源判别**：
 * `previousDockTarget && !dockTarget` = 坞内点选收起（选完即收不重开），其余页切换照常展开；
 * dockActive 门保留挡动画窗内的非点选切换。
 */
@Composable
internal fun DockAutoExpandOnSwitch(
    selected: TopDestination,
    tabPlacement: TabBarPlacement,
    dockTarget: Boolean,
    dockActive: Boolean,
    onExpand: () -> Unit,
) {
    var previousSelected by remember { mutableStateOf(selected) }
    var previousDockTarget by remember { mutableStateOf(dockTarget) }
    LaunchedEffect(selected, dockTarget) {
        val selectionCollapse = previousDockTarget && !dockTarget
        if (!selectionCollapse &&
            shouldAutoExpand(previousSelected, selected, tabPlacement, dockTarget, dockActive)
        ) {
            onExpand()
        }
        previousSelected = selected
        previousDockTarget = dockTarget
    }
}

/** 返回键回对话页是否补展开坞（W131 P2）：仅当不在对话页（在对话页 = 退出应用）。 */
internal fun shouldExpandDockOnBack(current: TopDestination): Boolean = current != TopDestination.CHAT
