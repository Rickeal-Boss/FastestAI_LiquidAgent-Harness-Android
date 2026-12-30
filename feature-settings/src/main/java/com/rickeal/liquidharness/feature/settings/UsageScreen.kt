package com.rickeal.liquidharness.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.GlassCard
import com.rickeal.liquidharness.core.design.GlassIconButton
import com.rickeal.liquidharness.core.design.GlassScaffold
import com.rickeal.liquidharness.core.design.GlassTopBar
import com.rickeal.liquidharness.core.design.LocalBottomBarOverlay
import com.rickeal.liquidharness.core.design.LocalGlassColors
import com.rickeal.liquidharness.core.design.LocalGlassTokens
import com.rickeal.liquidharness.core.model.UsageLedger
import com.rickeal.liquidharness.core.model.UsageTotals
import com.rickeal.liquidharness.core.model.compactCount
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 各模型 Token 用量页（W206）。只读展示总用量 + 按 `modelId` 聚合明细；
 * 空态 / 加载态与记忆页同款。统计口径：对话 run 与 L2 压缩摘要（`l2Runs` 另计），估算项单列。
 * 缓存命中 / 缓存写入 > 0 时各显示一行（W207 起 `cacheWrite` 也上屏）。
 */
@Composable
fun UsageScreen(
    ledger: UsageLedger,
    loading: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGlassTokens.current
    val rows = usageModelRows(ledger)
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
            )
        },
    ) { _ ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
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
            } else if (ledger.total.runs == 0L) {
                item { UsageNotice(text = stringResource(R.string.settings_usage_empty)) }
            } else {
                item { UsageTotalCard(ledger) }
                items(rows, key = { it.first }) { (modelId, totals) -> UsageModelCard(modelId, totals) }
                item { UsageNotice(text = stringResource(R.string.settings_usage_footnote)) }
            }
        }
    }
}

/** 按总用量降序的模型行（W206 纯函数，排序可测）。 */
internal fun usageModelRows(ledger: UsageLedger): List<Pair<String, UsageTotals>> =
    ledger.byModel.entries
        .sortedByDescending { it.value.prompt + it.value.completion }
        .map { it.key to it.value }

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
                text = stringResource(R.string.settings_usage_runs, total.runs.toInt(), total.estimatedRuns.toInt()),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onGlassSubtle,
            )
            if (total.l2Runs > 0) {
                Text(
                    text = stringResource(R.string.settings_usage_l2_runs, total.l2Runs.toInt()),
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
            Text(
                text = stringResource(
                    R.string.settings_usage_model_line,
                    compactCount(totals.prompt),
                    compactCount(totals.completion),
                    totals.runs.toInt(),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onGlassMuted,
            )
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
