package com.rickeal.liquidharness.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.rickeal.liquidharness.core.data.AppContainer
import com.rickeal.liquidharness.core.data.UsageExporter
import com.rickeal.liquidharness.core.model.UsageLedger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** W206：用量页状态（只读账本快照）；W210 加端点标签映射（按端点卡的显示名）。 */
data class UsageUiState(
    val ledger: UsageLedger = UsageLedger(),
    val loading: Boolean = true,
    val endpointLabels: Map<String, String> = emptyMap(),
)

/** W206：Token 用量页 ViewModel（读 `usage.json` 快照）；W210 加清空 / 导出。 */
class UsageViewModel(private val container: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(UsageUiState())
    val state: StateFlow<UsageUiState> = _state.asStateFlow()

    fun load() = viewModelScope.launch {
        val ledger = withContext(Dispatchers.IO) { container.usage.snapshot() }
        val labels = withContext(Dispatchers.IO) {
            container.endpoints.list().associate { it.id to it.name }
        }
        _state.value = _state.value.copy(ledger = ledger, loading = false, endpointLabels = labels)
    }

    /** W210：清空账本（确认框之后调用）。 */
    fun clear() = viewModelScope.launch {
        withContext(Dispatchers.IO) { container.usage.clear() }
        _state.value = _state.value.copy(ledger = UsageLedger(), loading = false)
    }

    /** W210：导出账本到诊断导出目录（W99 黄金链）；`onReady(null)` = 写失败。W211：导出瞬间重读盘。 */
    fun export(onReady: (File?) -> Unit) = viewModelScope.launch {
        val file = withContext(Dispatchers.IO) {
            UsageExporter.write(container.diagnosticsDir(), container.usage.snapshot())
        }
        onReady(file)
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            UsageViewModel(container) as T
    }
}
