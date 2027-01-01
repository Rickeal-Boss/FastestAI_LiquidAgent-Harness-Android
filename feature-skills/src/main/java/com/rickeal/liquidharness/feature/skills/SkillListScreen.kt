package com.rickeal.liquidharness.feature.skills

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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.GlassButton
import com.rickeal.liquidharness.core.design.GlassCard
import com.rickeal.liquidharness.core.design.GlassIconButton
import com.rickeal.liquidharness.core.design.GlassMaterial
import com.rickeal.liquidharness.core.design.GlassScaffold
import com.rickeal.liquidharness.core.design.GlassSwitch
import com.rickeal.liquidharness.core.design.GlassTextField
import com.rickeal.liquidharness.core.design.GlassTint
import com.rickeal.liquidharness.core.design.GlassTopBar
import com.rickeal.liquidharness.core.design.LocalBottomBarOverlay
import com.rickeal.liquidharness.core.design.LocalGlassColors
import com.rickeal.liquidharness.core.design.LocalGlassTokens
import com.rickeal.liquidharness.core.design.TabDockCollapsedOverlay
import com.rickeal.liquidharness.core.design.LiquidDialog

/**
 * 技能列表的一行（纯数据，供无状态界面渲染）。
 *
 * [allowedTools] 为空 = 该技能不限制工具（SKILL.md 未声明 `allowed-tools`）。
 */
data class SkillRow(
    val name: String,
    val description: String,
    val allowedTools: List<String>,
    val source: String,
    val enabled: Boolean,
)

/**
 * 技能管理子页（W101 从 `:feature-settings` 迁入 `:feature-skills`）。骨架照旧：
 * `GlassScaffold` 铺壁纸 → `GlassTopBar` 顶栏（返回 + 刷新 + **新建**）→ 玻璃卡片列表。
 * 开关直接落在卡片右侧，因为"启用/停用"是这一屏唯一的就地写操作。
 * 无状态：列表与加载/错误都由参数给，动作全走回调——UI 测试不需要 ViewModel，也不读任何全局单例。
 * [onCreate] 为 null ⇒ 不渲染入口（不摆假按钮）。
 */
@Composable
fun SkillListScreen(
    skills: List<SkillRow>,
    onToggle: (name: String, enabled: Boolean) -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onCreate: (() -> Unit)? = null,
    loading: Boolean = false,
    error: String? = null,
) {
    val tokens = LocalGlassTokens.current
    val colors = LocalGlassColors.current
    GlassScaffold(
        modifier = modifier,
        topBar = {
            GlassTopBar(
                title = stringResource(R.string.settings_skills_title),
                subtitle = stringResource(R.string.settings_skills_subtitle),
                modifier = Modifier.statusBarsPadding(),
                navigationIcon = {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.settings_back),
                        onClick = onBack,
                    )
                },
                actions = {
                    if (onCreate != null) {
                        GlassIconButton(
                            icon = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.settings_skills_create),
                            onClick = { onCreate() },
                        )
                    }
                    GlassIconButton(
                        icon = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.settings_skills_refresh),
                        onClick = onRefresh,
                        enabled = !loading,
                    )
                },
            )
        },
    ) { _ ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                // W222：视口底边内缩收起态坞按钮占位（TabDockCollapsedOverlay = 56+10）——末卡开关不再
                // 渲染在实心按钮后面，滚到底天然露出（挂滚动容器之外；展开态面板带按叠层穿过）。
                .padding(bottom = TabDockCollapsedOverlay),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = 12.dp,
                // 末尾卡片能滚出悬浮页签区（见 LocalBottomBarOverlay 的 KDoc）。
                bottom = 12.dp + LocalBottomBarOverlay.current,
            ),
            verticalArrangement = Arrangement.spacedBy(tokens.cardGap),
        ) {
            if (error != null) {
                item { NoticeCard(text = error, color = colors.danger) }
            }
            when {
                skills.isEmpty() && loading -> item {
                    NoticeCard(
                        text = stringResource(R.string.settings_skills_loading),
                        color = colors.onGlassMuted,
                    )
                }
                skills.isEmpty() -> item {
                    NoticeCard(
                        text = stringResource(R.string.settings_skills_empty),
                        color = colors.onGlassMuted,
                    )
                }
                else -> items(skills) { row ->
                    SkillCard(row = row, onToggle = onToggle)
                }
            }
        }
    }
}

/**
 * 单条技能：名称 + 两行描述 + 来源/工具小字 + 启用开关。
 *
 * 描述与元信息都给 `maxLines`：技能描述由模型作者自由书写，可以长达数屏；
 * 列表里只做"这是干什么的"的速览，全文留给未来的详情页。
 */
@Composable
private fun SkillCard(
    row: SkillRow,
    onToggle: (name: String, enabled: Boolean) -> Unit,
) {
    val colors = LocalGlassColors.current
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onGlass,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (row.description.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = row.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onGlassMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (row.allowedTools.isEmpty()) {
                        stringResource(R.string.settings_skills_meta_unrestricted, row.source)
                    } else {
                        stringResource(
                            R.string.settings_skills_meta,
                            row.source,
                            row.allowedTools.joinToString(", "),
                        )
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onGlassSubtle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            GlassSwitch(
                checked = row.enabled,
                onCheckedChange = { onToggle(row.name, it) },
                modifier = Modifier.padding(start = 12.dp),
            )
        }
    }
}

/**
 * 新建技能的最小表单（批 F）。
 *
 * 只收三样：名称 / 一句话描述 / 正文。校验与落盘全在 `SkillWriter`（形态表只有一份），
 * 这里只负责把失败原因翻译成用户能改的动作 —— [error] 已由 ViewModel 按原因码映射。
 */
@Composable
fun SkillCreateDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String, body: String) -> Unit,
    submitting: Boolean = false,
    error: String? = null,
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    LiquidDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.settings_skills_create_title),
        subtitle = stringResource(R.string.settings_skills_create_subtitle),
        actions = { dismiss ->
            GlassButton(
                text = stringResource(R.string.settings_skills_create_cancel),
                onClick = dismiss,
                material = GlassMaterial.THIN,
            )
            GlassButton(
                text = stringResource(R.string.settings_skills_create_confirm),
                tint = GlassTint.Accent,
                onClick = { onConfirm(name.trim(), description.trim(), body) },
                enabled = !submitting,
            )
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (error != null) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalGlassColors.current.danger,
                    )
                }
                GlassTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = stringResource(R.string.settings_skills_create_name),
                    maxLines = 1,
                )
                Text(
                    text = stringResource(R.string.settings_skills_create_name_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalGlassColors.current.onGlassSubtle,
                )
                GlassTextField(
                    value = description,
                    onValueChange = { description = it },
                    placeholder = stringResource(R.string.settings_skills_create_description),
                    maxLines = 2,
                )
                GlassTextField(
                    value = body,
                    onValueChange = { body = it },
                    placeholder = stringResource(R.string.settings_skills_create_body),
                    maxLines = 6,
                )
            }
        },
    )
}

/** 空态 / 加载态 / 错误态共用的提示卡。 */
@Composable
private fun NoticeCard(text: String, color: Color) {
    GlassCard(contentPadding = PaddingValues(16.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = color,
        )
    }
}
