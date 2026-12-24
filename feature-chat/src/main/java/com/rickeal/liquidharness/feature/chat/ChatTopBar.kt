package com.rickeal.liquidharness.feature.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.GlassIconButton
import com.rickeal.liquidharness.core.design.GlassMaterial
import com.rickeal.liquidharness.core.design.GlassThinkingIndicator
import com.rickeal.liquidharness.core.design.GlassTopBar
import com.rickeal.liquidharness.core.design.LocalGlassColors
import com.rickeal.liquidharness.core.design.LocalGlassTokens
import com.rickeal.liquidharness.core.design.liquidGlass
import com.rickeal.liquidharness.core.design.liquidTriggerFx
import com.rickeal.liquidharness.core.design.popup.LiquidPopup

/** 对话页顶栏：标题 + 端点副标题，右侧「轮次指示器 → 溢出菜单 → 沙箱 → 新对话」；W129 标题 Liquid 胶囊即端点切换入口（原输入栏下角徽标已移除）；按钮拆开 v2（用户裁决）：图标按钮各自独立圆玻璃、与标题条留 8dp，回调 null = 不渲染该入口；@param compressEnabled 在途 run 置 false（压缩会改写本次 run 已发出的历史副本）。 */
@Composable
internal fun ChatTopBar(
    title: String,
    subtitle: String,
    isStreaming: Boolean,
    round: Int,
    maxRounds: Int,
    onNewConversation: (() -> Unit)?,
    onOpenDrawer: (() -> Unit)? = null,
    onOpenSandbox: (() -> Unit)? = null,
    onCompressContext: (() -> Unit)? = null,
    compressEnabled: Boolean = true,
    /** W100/批D：对话参数二级页入口（模式轴 + 提示词模板）。null = 宿主不提供该能力。 */
    onOpenParams: (() -> Unit)? = null,
    onBranch: (() -> Unit)? = null,
    /** W123：回到父对话（分支单向门收口）。null = 无可回退父对话 ⇒ 不渲染菜单项。 */
    onReturnToParent: (() -> Unit)? = null,
    /** W129：端点切换入口 = 顶部 Liquid 标题胶囊（点击开端点抽屉）。null = 宿主不提供。 */
    onOpenEndpointPicker: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalGlassColors.current
    GlassTopBar(
        title = title,
        subtitle = subtitle,
        modifier = modifier.statusBarsPadding(),
        onTitleClick = onOpenEndpointPicker,
        titleClickLabel = stringResource(R.string.chat_endpoint_picker),
        // 抽屉入口放在标题左侧：旧仓的位置，也是用户唯一能「看见」的入口（只剩边缘滑手势 = 功能被藏起来）。
        navigationIcon = onOpenDrawer?.let { open ->
            {
                GlassIconButton(
                    icon = Icons.Filled.Menu,
                    contentDescription = stringResource(R.string.chat_open_drawer),
                    onClick = open,
                    contentColor = colors.onGlassMuted,
                )
            }
        },
        actions = {
            if (isStreaming && maxRounds > 0) {
                // 拆开后无容器玻璃：指示器非按钮，补独立薄玻璃胶囊（不裸浮）；W141 P2：label 走 onGlassSubtle（第 7 个 ULTRA_THIN 弱文本面）⇒ photoGuard = true。
                Box(
                    modifier = Modifier
                        .liquidGlass(GlassMaterial.ULTRA_THIN, LocalGlassTokens.current.radiusFull, capsule = true, photoGuard = true)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    GlassThinkingIndicator(label = stringResource(R.string.chat_round_indicator, round, maxRounds))
                }
            }
            if (onCompressContext != null || onOpenParams != null || onBranch != null ||
                onReturnToParent != null
            ) {
                ChatOverflowMenu(
                    onCompressContext = onCompressContext,
                    compressEnabled = compressEnabled,
                    onOpenParams = onOpenParams,
                    onBranch = onBranch,
                    onReturnToParent = onReturnToParent,
                )
            }
            if (onOpenSandbox != null) {
                GlassIconButton(
                    icon = Icons.Filled.FolderOpen,
                    contentDescription = stringResource(R.string.chat_sandbox),
                    onClick = onOpenSandbox,
                    contentColor = colors.onGlassMuted,
                )
            }
            if (onNewConversation != null) {
                GlassIconButton(
                    icon = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.chat_action_new_conversation),
                    onClick = onNewConversation,
                    contentColor = colors.onGlassMuted,
                )
            }
        },
    )
}

/** 顶栏溢出菜单：玻璃 blob 弹出（[LiquidPopup]，focusable=true 返回键先关菜单不减页）。 */
@Composable
private fun ChatOverflowMenu(
    onCompressContext: (() -> Unit)?,
    compressEnabled: Boolean,
    onOpenParams: (() -> Unit)?,
    onBranch: (() -> Unit)? = null,
    onReturnToParent: (() -> Unit)? = null,
) {
    val colors = LocalGlassColors.current
    val view = LocalView.current
    var expanded by remember { mutableStateOf(false) }
    // 触发钮右下角的屏幕坐标（W128：Popup 独立窗口起点在状态栏下 ⇒ 统一屏幕坐标，防双重状态栏偏移）。
    var anchor by remember { mutableStateOf(Offset.Zero) }
    Box {
        GlassIconButton(
            icon = Icons.Filled.MoreVert,
            contentDescription = stringResource(R.string.chat_more_actions),
            onClick = { expanded = true },
            contentColor = colors.onGlassMuted,
            modifier = Modifier
                .onGloballyPositioned { coords ->
                    val bounds = coords.boundsInWindow()
                    val loc = IntArray(2)
                    view.getLocationOnScreen(loc)
                    anchor = Offset(loc[0] + bounds.right, loc[1] + bounds.bottom)
                }
                // W134/C1：开合弹窗时触发钮「渐变+位移+放大」反馈；graphicsLayer 不改布局边界 ⇒ 上方锚点实测不受形变影响。
                .liquidTriggerFx(active = expanded),
        )
        LiquidPopup(
            visible = expanded,
            anchor = { anchor },
            onDismiss = { expanded = false },
            focusable = true,
            placeAtAnchor = true,
            panelModifier = Modifier.width(240.dp),
        ) {
            // 占住面板本体点击：点条目空隙不穿透到收起层（同 ConversationDrawer 空白占位）。
            Column(modifier = Modifier.fillMaxWidth().clickable(interactionSource = null, indication = null, onClick = {})) {
                // 回调 null = 宿主不提供该项 ⇒ 不渲染（与顶栏入口共用纪律）。
                onCompressContext?.let { OverflowItem(stringResource(R.string.chat_action_compress), compressEnabled, { expanded = false }, it) }
                onOpenParams?.let { OverflowItem(stringResource(R.string.chat_params_open), onDismiss = { expanded = false }, action = it) }
                onBranch?.let { OverflowItem(stringResource(R.string.chat_action_branch), onDismiss = { expanded = false }, action = it) }
                onReturnToParent?.let { OverflowItem(stringResource(R.string.chat_action_return_parent), onDismiss = { expanded = false }, action = it) }
            }
        }
    }
}

/** 溢出菜单项（同包附件菜单复用，W140 D）：禁用态 onGlass ×0.38 不可点（流式中「压缩上下文」）；先收菜单再回调。 */
@Composable
internal fun OverflowItem(
    label: String,
    enabled: Boolean = true,
    onDismiss: () -> Unit,
    action: () -> Unit,
) {
    val colors = LocalGlassColors.current
    Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = if (enabled) colors.onGlass else colors.onGlass.copy(alpha = 0.38f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, interactionSource = null, indication = null, role = Role.Button) {
                onDismiss()
                action()
            }
            .padding(horizontal = 16.dp, vertical = 14.dp), // 21sp+2×14dp=49dp ≥48 触摸目标（12dp 时 45dp 不达标）
    )
}
