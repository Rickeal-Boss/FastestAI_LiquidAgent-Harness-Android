package com.rickeal.liquidharness.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.GlassCard
import com.rickeal.liquidharness.core.design.GlassConfirmDialog
import com.rickeal.liquidharness.core.design.GlassIconButton
import com.rickeal.liquidharness.core.design.GlassScaffold
import com.rickeal.liquidharness.core.design.GlassTopBar
import com.rickeal.liquidharness.core.design.LocalBottomBarOverlay
import com.rickeal.liquidharness.core.design.LocalGlassColors
import com.rickeal.liquidharness.core.design.LocalGlassTokens
import com.rickeal.liquidharness.core.design.TabDockCollapsedOverlay
import com.rickeal.liquidharness.core.model.RecentUsageEntry
import com.rickeal.liquidharness.core.model.UsageLedger
import com.rickeal.liquidharness.core.model.UsageTotals
import com.rickeal.liquidharness.core.model.compactCount
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 各模型 Token 用量页（W206；W210 起加按端点 / 最近 N / 清空 / 导出）。
 * 空态判据见 [usageIsEmpty]（L2-only 账本不是空）；口径：对话 run 与 L2 压缩摘要，估算项单列。
 */
@Composable
fun UsageScreen(
    ledger: UsageLedger,
    loading: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    endpointLabels: Map<String, String> = emptyMap(),
    onClear: () -> Unit = {},
    onExport: () -> Unit = {},
) {
    val tokens = LocalGlassTokens.current
    val rows = usageModelRows(ledger)
    val endpointRows = usageEndpointRows(ledger)
    var confirmClear by remember { mutableStateOf(false) }
    GlassScaffold(
        modifier = modifier,
        topBar = {
            GlassTopBar(
                title = stringResource(R.string.settings_usage_title),
                subtitle = stringResource(R.string.settings_usage_subtitle),
                modifier = Modifier.statusBarsPadding(),
                navigationIcon = {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.settings_back),
                        onClick = onBack,
                    )
                },
                actions = {
                    // W213：顶栏动作玻璃化（M3 文本按钮是"原生按钮贴玻璃纸"，与全仓玻璃语言不一致）。
                    GlassIconButton(
                        onClick = onExport,
                        contentDescription = stringResource(R.string.settings_usage_export),
                        enabled = !loading,
                    ) {
                        Text(stringResource(R.string.settings_usage_export))
                    }
                    GlassIconButton(
                        onClick = { confirmClear = true },
                        contentDescription = stringResource(R.string.settings_usage_clear),
                        enabled = !loading,
                    ) {
                        Text(stringResource(R.string.settings_usage_clear))
                    }
                },
            )
        },
    ) { _ ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                // W222：视口底边内缩收起态坞按钮占位（TabDockCollapsedOverlay = 56+10）——末卡不再
                // 渲染在实心按钮后面，滚到底天然露出（挂滚动容器之外；展开态面板带按叠层穿过）。
                .padding(bottom = TabDockCollapsedOverlay),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = 12.dp,
                bottom = 12.dp + LocalBottomBarOverlay.current,
            ),
            verticalArrangement = Arrangement.spacedBy(tokens.cardGap),
        ) {
            if (loading) {
                item { UsageNotice(text = stringResource(R.string.settings_usage_loading)) }
            } else if (usageIsEmpty(ledger)) {
                item { UsageNotice(text = stringResource(R.string.settings_usage_empty)) }
            } else {
                item { UsageTotalCard(ledger) }
                if (endpointRows.isNotEmpty()) {
                    item { UsageSectionTitle(stringResource(R.string.settings_usage_endpoints_title)) }
                    items(endpointRows, key = { "ep:" + it.first }) { (endpointId, totals) ->
                        UsageEndpointCard(usageEndpointLabel(endpointId, endpointLabels), totals)
                    }
                }
                item { UsageSectionTitle(stringResource(R.string.settings_usage_models_title)) }
                items(rows, key = { "model:" + it.first }) { (modelId, totals) -> UsageModelCard(modelId, totals) }
                if (ledger.recent.isNotEmpty()) {
                    item { UsageSectionTitle(stringResource(R.string.settings_usage_recent_title)) }
                    item { UsageRecentCard(ledger.recent) }
                }
                item { UsageNotice(text = stringResource(R.string.settings_usage_footnote)) }
            }
        }
    }
    if (confirmClear) {
        GlassConfirmDialog(
            title = stringResource(R.string.settings_usage_clear_confirm_title),
            message = stringResource(R.string.settings_usage_clear_confirm_body),
            cancelText = stringResource(R.string.settings_action_cancel),
            confirmText = stringResource(R.string.settings_usage_clear_confirm_ok),
            onDismissRequest = { confirmClear = false },
            onConfirm = { onClear() },
        )
    }
}

/** W210：空态判据 —— 对话 run 与 L2 摘要都为 0 才算空（L2-only 账本不是空）。 */
internal fun usageIsEmpty(ledger: UsageLedger): Boolean =
    ledger.total.runs == 0L && ledger.total.l2Runs == 0L

/** 按总用量降序的模型行（W206 纯函数，排序可测）。 */
internal fun usageModelRows(ledger: UsageLedger): List<Pair<String, UsageTotals>> =
    ledger.byModel.entries
        .sortedByDescending { it.value.prompt + it.value.completion }
        .map { it.key to it.value }

/** 按总用量降序的端点行（W210 纯函数，排序可测）。 */
internal fun usageEndpointRows(ledger: UsageLedger): List<Pair<String, UsageTotals>> =
    ledger.byEndpoint.entries
        .sortedByDescending { it.value.prompt + it.value.completion }
        .map { it.key to it.value }

/** W211：端点显示标签（未知端点或空白标签一律视为 null）。 */
internal fun usageEndpointLabel(endpointId: String, labels: Map<String, String>): String? =
    labels[endpointId]?.takeIf { it.isNotBlank() }

/** W211：最近明细展示序（时间升序的账本反转成新在上）。 */
internal fun usageRecentRows(entries: List<RecentUsageEntry>): List<RecentUsageEntry> =
    entries.asReversed()

@Composable
private fun UsageSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = LocalGlassColors.current.onGlassMuted,
    )
}

@Composable
private fun UsageTotalCard(ledger: UsageLedger) {
    val colors = LocalGlassColors.current
    val total = ledger.total
    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
        Column {
            Text(
                text = stringResource(R.string.settings_usage_total_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onGlass,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(
                    R.string.settings_usage_tokens,
                    compactCount(total.prompt + total.completion),
                    compactCount(total.prompt),
                    compactCount(total.completion),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onGlass,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.settings_usage_runs, total.runs, total.estimatedRuns),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onGlassSubtle,
            )
            if (total.l2Runs > 0) {
                Text(
                    text = stringResource(R.string.settings_usage_l2_runs, total.l2Runs),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onGlassSubtle,
                )
            }
            val first = ledger.firstAtMillis
            if (first != null) {
                Text(
                    text = stringResource(R.string.settings_usage_since, formatUsageTimestamp(first)),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onGlassSubtle,
                )
            }
        }
    }
}

@Composable
private fun UsageEndpointCard(label: String?, totals: UsageTotals) {
    val colors = LocalGlassColors.current
    val title = label?.takeIf { it.isNotBlank() } ?: stringResource(R.string.settings_usage_unknown_endpoint)
    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onGlass,
            )
            Spacer(Modifier.height(4.dp))
            UsageTotalsLines(totals)
        }
    }
}

@Composable
private fun UsageTotalsLines(totals: UsageTotals) {
    val colors = LocalGlassColors.current
    Text(
        text = stringResource(
            R.string.settings_usage_model_line,
            compactCount(totals.prompt),
            compactCount(totals.completion),
            totals.runs,
        ),
        style = MaterialTheme.typography.bodySmall,
        color = colors.onGlassMuted,
    )
    if (totals.l2Runs > 0) {
        Text(
            text = stringResource(R.string.settings_usage_model_l2_runs, totals.l2Runs),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onGlassSubtle,
        )
    }
    if (totals.cachedPrompt > 0) {
        Text(
            text = stringResource(R.string.settings_usage_model_cached, compactCount(totals.cachedPrompt)),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onGlassSubtle,
        )
    }
    if (totals.cacheWrite > 0) {
        Text(
            text = stringResource(R.string.settings_usage_model_cache_write, compactCount(totals.cacheWrite)),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onGlassSubtle,
        )
    }
}

@Composable
private fun UsageModelCard(modelId: String, totals: UsageTotals) {
    val colors = LocalGlassColors.current
    val title = if (modelId.isBlank()) stringResource(R.string.settings_usage_unknown_model) else modelId
    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onGlass,
            )
            Spacer(Modifier.height(4.dp))
            UsageTotalsLines(totals)
        }
    }
}

@Composable
private fun UsageRecentCard(entries: List<RecentUsageEntry>) {
    val colors = LocalGlassColors.current
    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
        Column {
            usageRecentRows(entries).forEach { entry ->
                val model = entry.modelId.ifBlank { stringResource(R.string.settings_usage_unknown_model) }
                val line = formatUsageTimestamp(entry.atMillis) + " · " + model + " · " +
                    stringResource(
                        R.string.settings_usage_recent_line,
                        compactCount(entry.prompt),
                        compactCount(entry.completion),
                    ) +
                    (if (entry.l2) " · " + stringResource(R.string.settings_usage_recent_l2) else "") +
                    (if (entry.estimated) " · " + stringResource(R.string.settings_usage_recent_estimated) else "")
                Text(text = line, style = MaterialTheme.typography.labelSmall, color = colors.onGlassSubtle)
            }
        }
    }
}

@Composable
private fun UsageNotice(text: String) {
    val colors = LocalGlassColors.current
    GlassCard(contentPadding = PaddingValues(16.dp)) {
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = colors.onGlassMuted)
    }
}

private fun formatUsageTimestamp(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(millis))
