package com.rickeal.liquidharness.feature.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rickeal.liquidharness.feature.chat.diagnostics.R
import com.rickeal.liquidharness.core.data.AppContainer
import com.rickeal.liquidharness.core.data.DiagnosticsExporter
import com.rickeal.liquidharness.core.data.DiagnosticsReport
import com.rickeal.liquidharness.core.design.GlassButton
import com.rickeal.liquidharness.core.design.GlassCard
import com.rickeal.liquidharness.core.design.GlassIconButton
import com.rickeal.liquidharness.core.design.GlassScaffold
import com.rickeal.liquidharness.core.design.GlassTint
import com.rickeal.liquidharness.core.design.GlassTopBar
import com.rickeal.liquidharness.core.design.LocalBottomBarOverlay
import com.rickeal.liquidharness.core.design.LocalGlassColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 诊断导出页状态。[exported] 是一次性交接：VM 只负责**写固定名产物**（IO），分享动作
 * 留在 Composable（需要 Activity Context 才能起 chooser）。消费后由
 * [DiagnosticsViewModel.consumeExported] 清空，避免重组时重复弹分享面板。
 */
data class DiagnosticsUiState(
    val loading: Boolean = true,
    val report: DiagnosticsReport? = null,
    val loadFailed: Boolean = false,
    val exporting: Boolean = false,
    val exported: File? = null,
    /**
     * W100：写盘失败的**可观测态**。此前 `DiagnosticsExporter.write()` 返回 null（目录建不出 /
     * 磁盘满 / 权限）时只把 `exporting` 置回 false —— 不弹分享、也没任何提示，用户点完
     * 「导出」像什么都没发生。写失败必须上屏（[DiagnosticsViewModel.consumeExportFailed] 消费）。
     */
    val exportFailed: Boolean = false,
) {
    /**
     * W100：写盘结果的**唯一映射点**。`file == null` = 目录建不出 / 磁盘满 / 权限 ⇒ 失败态。
     *
     * 抽成函数只为一件事：`DiagnosticsViewModel` 依赖 `viewModelScope`，JVM 测不了；
     * 把映射抽出来才有真判据（否则「失败上屏」永远只是读代码得出的结论）。
     */
    internal fun afterExport(file: File?): DiagnosticsUiState =
        copy(exporting = false, exported = file, exportFailed = file == null)
}

/**
 * W99 诊断导出：**页面在 `:feature-chat`，`isProbeLine` 谓词由 `:app` 注入**（app 内 internal，
 * `PROBE_FORMS` 不下沉共享模块；W97 批A 漏登记、W98 批E 19→17 都真判过红）。
 */
class DiagnosticsViewModel(
    private val container: AppContainer,
    private val appVersion: String,
    private val isProbeLine: (String) -> Boolean,
) : ViewModel() {

    private val _state = MutableStateFlow(DiagnosticsUiState())
    val state: StateFlow<DiagnosticsUiState> = _state.asStateFlow()

    init {
        reload()
    }

    fun reload() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, loadFailed = false) }
            val report = try {
                withContext(Dispatchers.IO) {
                    // 白名单谓词由 :app 注入：PROBE_FORMS 不下沉共享模块（见类头）。
                    DiagnosticsExporter.collect(
                        store = container.logs,
                        appVersion = appVersion,
                        isProbeLine = isProbeLine,
                    )
                }
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                null
            }
            _state.update { it.copy(loading = false, report = report, loadFailed = report == null) }
        }
    }

    /** 覆盖写固定名产物。写失败 ⇒ `exported` 为 null（UI 不弹分享，不假装成功）。 */
    fun export() {
        val report = _state.value.report ?: return
        if (_state.value.exporting) return
        viewModelScope.launch {
            _state.update { it.copy(exporting = true) }
            val file = withContext(Dispatchers.IO) {
                DiagnosticsExporter.write(container.diagnosticsDir(), report)
            }
            _state.update { it.afterExport(file) }
        }
    }

    fun consumeExported() {
        _state.update { it.copy(exported = null) }
    }

    /** 消费一次性失败标记（Toast 只该响一次）。 */
    fun consumeExportFailed() {
        _state.update { it.copy(exportFailed = false) }
    }

    class Factory(
        private val container: AppContainer,
        private val appVersion: String,
        private val isProbeLine: (String) -> Boolean,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            DiagnosticsViewModel(container, appVersion, isProbeLine) as T
    }
}

/** 诊断导出的路由名。前缀 `settings` ⇒ `routeTop()` 归到设置页签（见 `AppNavigation`）。 */
object DiagnosticsRoute {
    const val ROUTE = "settings/diagnostics"
}

/**
 * 诊断导出页。
 *
 * ## 布局顺序是判据，不是审美
 *
 * 「元信息 → 逐行预览 → 常驻提醒 → [取消][导出]」：提醒放在**固定底栏**（不随列表
 * 滚动），保证它一定先于导出按钮可见 —— 提醒若排在按钮之后 / 被滚出屏幕，
 * 就等于没有（W99 必红：提醒缺失或排在导出之后 ⇒ 红）。
 *
 * ## 措辞红线
 *
 * 只能提醒、建议用户：不得出现「已安全脱敏」「保证不含」「可放心分享」「用后即焚」。
 * 脱敏是**刻意不完备**的（`SecretRedactor` 只认前缀锚定的形态），不能当安全承诺。
 */
@Composable
fun DiagnosticsScreen(
    container: AppContainer,
    appVersion: String,
    isProbeLine: (String) -> Boolean,
    onShare: (File) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: DiagnosticsViewModel = viewModel(
        factory = DiagnosticsViewModel.Factory(container, appVersion, isProbeLine),
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    // 产物写完 → 起分享面板 → 清一次性交接。分享交给 :app 注入的 onShare ——
    // chooser 需要 Activity Context（application context 起 Activity 会缺 NEW_TASK）。
    androidx.compose.runtime.LaunchedEffect(state.exported) {
        val file = state.exported ?: return@LaunchedEffect
        onShare(file)
        viewModel.consumeExported()
    }

    // W100：写盘失败必须上屏。Toast 与分享面板同属「一次性交接」，由 state 标记驱动。
    val context = androidx.compose.ui.platform.LocalContext.current
    val exportFailedText = stringResource(R.string.diagnostics_export_failed)
    androidx.compose.runtime.LaunchedEffect(state.exportFailed) {
        if (!state.exportFailed) return@LaunchedEffect
        android.widget.Toast.makeText(context, exportFailedText, android.widget.Toast.LENGTH_LONG).show()
        viewModel.consumeExportFailed()
    }

    GlassScaffold(
        modifier = modifier,
        topBar = {
            GlassTopBar(
                title = stringResource(R.string.diagnostics_title),
                subtitle = stringResource(R.string.diagnostics_subtitle),
                modifier = Modifier.statusBarsPadding(),
                navigationIcon = {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.diagnostics_back),
                        onClick = onBack,
                    )
                },
            )
        },
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp)
                .padding(bottom = LocalBottomBarOverlay.current),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DiagnosticsBody(
                state = state,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
            DiagnosticsFooter(
                exporting = state.exporting,
                canExport = state.report != null && !state.loading,
                onCancel = onBack,
                onExport = viewModel::export,
            )
        }
    }
}

/** 列表区：元信息卡 + 逐行预览。抽方法只为守 G11（单方法 ≤120 行）。 */
@Composable
private fun DiagnosticsBody(
    state: DiagnosticsUiState,
    modifier: Modifier = Modifier,
) {
    val colors = LocalGlassColors.current
    val report = state.report
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            GlassCard {
                Column {
                    Text(
                        text = when {
                            state.loading -> stringResource(R.string.diagnostics_loading)
                            state.loadFailed -> stringResource(R.string.diagnostics_load_failed)
                            else -> stringResource(
                                R.string.diagnostics_preview_title,
                                report?.meta?.totalLines ?: 0,
                                report?.meta?.rejectedLines ?: 0,
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onGlass,
                    )
                    // 元信息逐字段展示（字段名与产物字面一致，便于对照）。
                    report?.meta?.let { meta ->
                        Text(
                            text = meta.render().trimEnd(),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = colors.onGlassSubtle,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
        }
        if (report != null && report.lines.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.diagnostics_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onGlassSubtle,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                )
            }
        }
        items(report?.lines?.size ?: 0) { index ->
            val line = report?.lines?.getOrNull(index) ?: return@items
            Text(
                text = line,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = colors.onGlassSubtle,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

/**
 * 固定底栏：**常驻提醒先于导出按钮**（见类头布局纪律）。
 *
 * 三条提醒缺一不可：① 仍可能含用户自行写入的内容；② 请逐行复核；③ 分享后由接收方持有。
 */
@Composable
private fun DiagnosticsFooter(
    exporting: Boolean,
    canExport: Boolean,
    onCancel: () -> Unit,
    onExport: () -> Unit,
) {
    val colors = LocalGlassColors.current
    GlassCard {
        Column {
            Text(
                text = stringResource(R.string.diagnostics_notice_title),
                style = MaterialTheme.typography.titleSmall,
                color = colors.onGlass,
            )
            Text(
                text = stringResource(R.string.diagnostics_notice_body),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onGlassSubtle,
                modifier = Modifier.padding(top = 6.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlassButton(
                    text = stringResource(R.string.diagnostics_action_cancel),
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                )
                GlassButton(
                    text = stringResource(R.string.diagnostics_action_export),
                    tint = GlassTint.Accent,
                    onClick = onExport,
                    enabled = canExport,
                    loading = exporting,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
