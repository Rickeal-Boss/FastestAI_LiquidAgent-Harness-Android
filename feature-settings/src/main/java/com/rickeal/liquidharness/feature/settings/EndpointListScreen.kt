package com.rickeal.liquidharness.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.GlassCard
import com.rickeal.liquidharness.core.design.GlassChip
import com.rickeal.liquidharness.core.design.GlassConfirmDialog
import com.rickeal.liquidharness.core.design.GlassFab
import com.rickeal.liquidharness.core.design.GlassIconButton
import com.rickeal.liquidharness.core.design.GlassScaffold
import com.rickeal.liquidharness.core.design.GlassTopBar
import com.rickeal.liquidharness.core.design.LocalBottomBarOverlay
import com.rickeal.liquidharness.core.design.LocalGlassColors
import com.rickeal.liquidharness.core.design.LocalGlassTokens
import com.rickeal.liquidharness.core.design.TabDockButtonBottomMargin
import com.rickeal.liquidharness.core.design.TabDockButtonSize
import com.rickeal.liquidharness.core.model.RemoteEndpoint

/**
 * 端点列表（设置子页）：`GlassScaffold` 壁纸 → `GlassTopBar` → 玻璃卡片列表，新增走 `GlassFab`。
 * 无状态：列表来自 [SettingsUiState]，动作全走回调（UI 测试不需要 ViewModel）。
 */
@Composable
fun EndpointListScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit,
    onSetActive: (String) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGlassTokens.current
    var pendingDelete by remember { mutableStateOf<RemoteEndpoint?>(null) }
    GlassScaffold(
        modifier = modifier,
        topBar = {
            GlassTopBar(
                title = stringResource(R.string.settings_manage_endpoints),
                subtitle = stringResource(R.string.settings_section_endpoints),
                modifier = Modifier.statusBarsPadding(),
                navigationIcon = {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.settings_back),
                        onClick = onBack,
                    )
                },
            )
        },
        floatingActionButton = {
            GlassFab(onClick = onAdd) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.settings_add_endpoint),
                    tint = LocalGlassColors.current.onGlass,
                )
            }
        },
    ) { _ ->
        Column(modifier = Modifier.fillMaxSize()) {
            // W182：错误条固定在列表外（LazyColumn 按 key 锚定可视项时列表内首项会被顶出视口）。
            if (state.deleteError != null) {
                Text(
                    // W183：按失败类别分三句（密钥删除失败 / 清单写失败 / 密钥已丢），不再塌缩成一句。
                    text = stringResource(deleteErrorRes(state.deleteError)),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalGlassColors.current.danger,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                )
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .navigationBarsPadding()
                    // W221（P2 真机）：收起态坞按钮（左下 56dp + 10dp）悬浮在内容上；
                    // 视口底边内缩其占位高度，内容不再渲染在按钮后面（滚动到底控件天然露出）。
                    .padding(bottom = TabDockButtonSize + TabDockButtonBottomMargin),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 12.dp,
                    // 末尾卡片能滚出悬浮页签区（竖屏 84dp，横屏 0dp）。
                    bottom = 12.dp + LocalBottomBarOverlay.current,
                ),
                verticalArrangement = Arrangement.spacedBy(tokens.cardGap),
            ) {
                if (state.endpoints.isEmpty()) {
                item {
                    GlassCard(contentPadding = PaddingValues(16.dp)) {
                        Column {
                            Text(
                                text = stringResource(R.string.settings_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = LocalGlassColors.current.onGlass,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.settings_empty_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = LocalGlassColors.current.onGlassSubtle,
                            )
                        }
                    }
                }
            } else {
                items(state.endpoints, key = { it.id }) { endpoint ->
                    EndpointCard(
                        endpoint = endpoint,
                        active = endpoint.id == state.activeId,
                        // W7：按当前会话体积预计算的「装不下」集合——文案换成「装不下」，点击仍走守卫（会弹原因卡），不禁用：让用户知道为什么。
                        blocked = endpoint.id in state.blockedIds,
                        onClick = { onEdit(endpoint.id) },
                        onSetActive = { onSetActive(endpoint.id) },
                        onDelete = { pendingDelete = endpoint },
                    )
                }
            }
            }
        }
    }

    pendingDelete?.let { target ->
        GlassConfirmDialog(
            title = stringResource(R.string.settings_endpoint_delete_title),
            message = stringResource(R.string.settings_endpoint_delete_message, target.name),
            cancelText = stringResource(R.string.settings_action_cancel),
            confirmText = stringResource(R.string.settings_action_delete),
            onDismissRequest = { pendingDelete = null },
            onConfirm = { onDelete(target.id) },
            // W185：删除在途禁用确认键（防 IO 慢于退场动画时再开弹窗确认 ⇒ delete() 静默早退）。
            confirmEnabled = !state.deleting,
        )
    }
}

/**
 * 单个端点卡片：名称 + 活跃徽标 + 地址/模型 + 行内动作。整卡可点 = 编辑；行内「设为当前」「删除」
 * 是独立点击目标，先于整卡命中（Compose 命中测试的自然后果），不会冒泡成"点了删除却打开了编辑页"。
 */
@Composable
private fun EndpointCard(
    endpoint: RemoteEndpoint,
    active: Boolean,
    blocked: Boolean,
    onClick: () -> Unit,
    onSetActive: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = LocalGlassColors.current
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = endpoint.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onGlass,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (active) {
                    GlassChip(
                        text = stringResource(R.string.settings_active_badge),
                        selected = true,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = endpoint.baseUrl + "  ·  " + endpoint.modelId,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onGlassSubtle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!active) {
                    GlassChip(
                        text = stringResource(
                            if (blocked) R.string.settings_action_set_active_blocked
                            else R.string.settings_action_set_active,
                        ),
                        onClick = onSetActive,
                    )
                }
                GlassChip(
                    text = stringResource(R.string.settings_action_delete),
                    onClick = onDelete,
                )
            }
        }
    }
}
