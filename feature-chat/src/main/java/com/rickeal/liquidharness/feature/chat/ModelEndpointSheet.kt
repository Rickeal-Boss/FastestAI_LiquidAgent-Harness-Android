package com.rickeal.liquidharness.feature.chat

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.agent.context.SwitchAction
import com.rickeal.liquidharness.core.agent.context.decideSwitch
import com.rickeal.liquidharness.core.agent.context.evaluateSwitch
import com.rickeal.liquidharness.core.data.AppContainer
import com.rickeal.liquidharness.core.data.SettingsRepository
import com.rickeal.liquidharness.core.data.contextWindowCap
import com.rickeal.liquidharness.core.design.GlassButton
import com.rickeal.liquidharness.core.design.GlassMaterial
import com.rickeal.liquidharness.core.design.GlassTint
import com.rickeal.liquidharness.core.design.LiquidDialog
import com.rickeal.liquidharness.core.design.LocalGlassColors

import com.rickeal.liquidharness.core.model.RemoteEndpoint
import com.rickeal.liquidharness.core.model.carriesEffort
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 模型端点抽屉（W126 批B / ①，两段式）：一段端点列表（切换走 W7 守卫：BLOCKED 上屏原因、其余二次确认）+ 内联可展开的上下文档位行（W134/A′）+ 模型配置入口；二段仅思考强度只读（档位平铺已下沉到一段内联行）。写盘后回调 [onEndpointChanged] 通知宿主刷新 ChatViewModel（W128 修复 P1-1）。
 * @param onDismiss 关闭抽屉
 * @param onOpenSettings 跳设置页（端点编辑 / 思考档位的完整入口）
 * @param onEndpointChanged 写盘后通知宿主刷新
 */
@Composable
fun ModelEndpointSheet(
    container: AppContainer,
    visible: Boolean,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
    onEndpointChanged: () -> Unit = {},
) {
    if (!visible) return
    var section by remember { mutableStateOf(SECTION_ENDPOINTS) }
    var endpoints by remember { mutableStateOf<List<RemoteEndpoint>>(emptyList()) }
    var activeId by remember { mutableStateOf<String?>(null) }
    var cap by remember { mutableStateOf(SettingsRepository.DEFAULT_MAX_CONTEXT_TOKENS) }
    var blockedReason by remember { mutableStateOf<String?>(null) }
    var pendingConfirm by remember { mutableStateOf<RemoteEndpoint?>(null) }
    var pendingCap by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        endpoints = container.endpoints.list()
        activeId = container.settings.activeEndpointId.first()
        cap = contextWindowCap(container)
    }

    // 写盘后必须回调宿主刷新（W128 P1-1）：否则顶栏/徽标/contextLimit 仍是旧端点。
    fun writeCap(tokens: Int) {
        scope.launch {
            container.settings.setMaxContextTokens(tokens)
            cap = tokens
            blockedReason = null
            onEndpointChanged()
        }
    }
    // W7 切换守卫（与设置页同一判定式）：BLOCKED 原因上屏，其余显式二次确认。
    fun guard(target: RemoteEndpoint, window: Int, confirmed: () -> Unit) {
        scope.launch {
            val committed = container.sessionFootprint.current()
            val verdict = evaluateSwitch(committed, target, window, 0f)
            when (decideSwitch(verdict).action) {
                SwitchAction.BLOCK -> blockedReason = verdict.reason
                SwitchAction.CONFIRM -> confirmed()
            }
        }
    }

    EndpointSheetPanel(
        section = section, endpoints = endpoints, activeId = activeId, cap = cap,
        blockedReason = blockedReason, onDismiss = onDismiss, onOpenSettings = onOpenSettings,
        onSection = { section = it },
        onPick = { endpoint ->
            if (endpoint.id != activeId) guard(endpoint, cap) { pendingConfirm = endpoint }
        },
        onPickCap = { value ->
            val target = endpoints.firstOrNull { it.id == activeId }
            // 无活跃端点：同设置页口径，档位只是钱包上限，直接写。
            if (target == null) writeCap(value) else guard(target, value) { pendingCap = value }
        },
    )

    // VACUOUS / 放行的二次确认：不进任何 ViewModel state（EndpointEditScreen 同款纪律）。
    pendingConfirm?.let { endpoint ->
        EndpointConfirmDialog(
            title = stringResource(R.string.endpoint_sheet_confirm_title),
            subtitle = stringResource(R.string.endpoint_sheet_confirm_subtitle, endpoint.name),
            onDismiss = { pendingConfirm = null },
            onConfirm = {
                scope.launch {
                    container.settings.setActiveEndpointId(endpoint.id)
                    activeId = endpoint.id
                    blockedReason = null
                    onEndpointChanged()
                }
            },
        )
    }
    pendingCap?.let { tokens ->
        EndpointConfirmDialog(
            title = stringResource(R.string.endpoint_sheet_confirm_cap_title),
            subtitle = stringResource(R.string.endpoint_sheet_confirm_cap_subtitle, capLabel(tokens)),
            onDismiss = { pendingCap = null },
            onConfirm = { writeCap(tokens) },
        )
    }
}

/** 弹窗与动作区（外提守 G11）：二段内容 + blockedReason 两种 section 都可见。 */
@Composable
private fun EndpointSheetPanel(
    section: Int,
    endpoints: List<RemoteEndpoint>,
    activeId: String?,
    cap: Int,
    blockedReason: String?,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
    onSection: (Int) -> Unit,
    onPick: (RemoteEndpoint) -> Unit,
    onPickCap: (Int) -> Unit,
) {
    LiquidDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.endpoint_sheet_title),
        subtitle = stringResource(
            if (section == SECTION_ENDPOINTS) R.string.endpoint_sheet_subtitle_endpoints
            else R.string.endpoint_sheet_subtitle_config,
        ),
        // 二段三按钮在窄屏会把「完成」挤成省略号（真机实摔）：统一小 padding 压总宽。
        actions = { dismiss ->
            val compact = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
            if (section == SECTION_CONFIG) {
                GlassButton(
                    text = stringResource(R.string.endpoint_sheet_back),
                    onClick = { onSection(SECTION_ENDPOINTS) },
                    material = GlassMaterial.THIN,
                    contentPadding = compact,
                )
            }
            GlassButton(
                text = stringResource(R.string.endpoint_sheet_settings),
                tint = GlassTint.Warning,
                onClick = { dismiss(); onOpenSettings() },
                material = GlassMaterial.THIN,
                contentPadding = compact,
            )
            GlassButton(
                text = stringResource(R.string.endpoint_sheet_done),
                tint = GlassTint.Accent,
                onClick = dismiss,
                contentPadding = compact,
            )
        },
    ) {
        Column {
            if (section == SECTION_ENDPOINTS) {
                // W134/A′：上下文档位行内联展开（收起 = 标题 + 当前值 + 箭头；展开 = 同面板
                // 撑开档位行 + ✓，下方内容被推下），展开态由本段自管。
                var capExpanded by remember { mutableStateOf(false) }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!capExpanded) for (endpoint in endpoints) {
                        EndpointRow(endpoint, endpoint.id == activeId) { onPick(endpoint) }
                    }
                    CapExpandRow(
                        cap = cap,
                        expanded = capExpanded,
                        onToggle = { capExpanded = !capExpanded },
                        onPick = onPickCap,
                    )
                    ConfigEntryRow(onOpen = { onSection(SECTION_CONFIG) })
                }
            } else {
                ConfigSection(
                    endpoint = endpoints.firstOrNull { it.id == activeId },
                )
            }
            blockedReason?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalGlassColors.current.danger,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

/** 二次确认框（W128：端点切换与窗口档位共用；「切换」先确认再 dismiss 留住出场动画）。 */
@Composable
private fun EndpointConfirmDialog(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    LiquidDialog(
        onDismissRequest = onDismiss,
        // W128：次级确认框横向缩进 24dp（与下层主面板区分层级）。
        modifier = Modifier.padding(horizontal = 24.dp),
        title = title,
        subtitle = subtitle,
        actions = { dismiss ->
            GlassButton(
                text = stringResource(R.string.endpoint_sheet_confirm_cancel),
                onClick = dismiss,
                material = GlassMaterial.THIN,
            )
            GlassButton(
                text = stringResource(R.string.endpoint_sheet_confirm_switch),
                tint = GlassTint.Accent,
                onClick = { dismiss(); onConfirm() },
            )
        },
    ) {}
}

/** 一段的单行端点：名称 + 选中勾；无选中态样式复用现役「已选」标出口径。 */
@Composable
private fun EndpointRow(
    endpoint: RemoteEndpoint,
    active: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalGlassColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = endpoint.name,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onGlass,
            )
            if (active) {
                Text(
                    text = stringResource(R.string.endpoint_sheet_active),
                    style = MaterialTheme.typography.labelSmall,
                    // W128：accent 蓝在深色面板上对比度仅 ~1.3:1 ⇒ 文本取白族。
                    color = colors.onGlass,
                )
            }
        }
        if (active) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = if (colors.isDark) colors.accent else Color(0xFFC9DDFF),
            )
        }
    }
}

/** 一段底部的「模型配置」二级入口行。 */
@Composable
private fun ConfigEntryRow(onOpen: () -> Unit) {
    val colors = LocalGlassColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.endpoint_sheet_config_entry),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onGlassMuted,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = colors.onGlassMuted,
        )
    }
}

/**
 * 一段的内联上下文档位行（W134/A′，视频范式）：
 * 收起 = 标题 + 当前值副标题 + 右箭头；点开 = 同面板向下撑开 6 档位行（✓ 选中、下方内容被推下、箭头 −90° 旋转向上），收起反向；选档后不收（✓ 即时移动）。
 * 选档逻辑原样走 onPickCap（W7 守卫 → 二次确认 → writeCap）。
 */
@Composable
private fun CapExpandRow(
    cap: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onPick: (Int) -> Unit,
) {
    val colors = LocalGlassColors.current
    val arrow by animateFloatAsState(
        targetValue = if (expanded) -90f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "capArrow",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggle)
                .padding(horizontal = 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.endpoint_sheet_cap_title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onGlass,
                )
                Text(
                    text = capLabel(cap),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onGlassMuted,
                )
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = colors.onGlassMuted,
                modifier = Modifier.graphicsLayer { rotationZ = arrow },
            )
        }
        if (expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                for (value in CAP_PRESETS) {
                    val label = capLabel(value)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { onPick(value) }
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onGlass,
                            modifier = Modifier.weight(1f),
                        )
                        if (value == cap) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = colors.accent,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 二段：思考强度只读（上下文档位平铺已移至一段内联行，W134/A′）。 */
@Composable
private fun ConfigSection(
    endpoint: RemoteEndpoint?,
) {
    val colors = LocalGlassColors.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.endpoint_sheet_thinking_title),
            style = MaterialTheme.typography.labelLarge,
            color = colors.onGlassMuted,
        )
        val supportsThinking = endpoint?.reasoningStyle?.carriesEffort() == true
        Text(
            text = if (supportsThinking) {
                stringResource(
                    R.string.endpoint_sheet_thinking_on,
                    endpoint?.thinkingMode?.name ?: "",
                )
            } else {
                stringResource(R.string.endpoint_sheet_thinking_off)
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (supportsThinking) colors.onGlass else colors.onGlassSubtle,
        )
    }
}

/** `32000 -> 32K`、`1000000 -> 1M`。与设置页 windowLabel 同款（G6 镜像，改须同步）。 */
private fun capLabel(tokens: Int): String = when {
    tokens >= 1_000_000 -> (tokens / 1_000_000).toString() + "M"
    else -> (tokens / 1_000).toString() + "K"
}

/** 段位常量。 */
private const val SECTION_ENDPOINTS = 0
private const val SECTION_CONFIG = 1

/** 上下文档位 presets：模型端点抽屉二段唯一入口（W129 设置页重复分组已移除）。 */
internal val CAP_PRESETS = listOf(32_000, 128_000, 192_000, 256_000, 512_000, 1_000_000)
