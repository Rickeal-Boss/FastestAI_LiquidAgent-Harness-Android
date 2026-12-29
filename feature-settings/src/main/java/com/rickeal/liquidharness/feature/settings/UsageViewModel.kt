package com.rickeal.liquidharness.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.rickeal.liquidharness.core.data.AppContainer
import com.rickeal.liquidharness.core.model.UsageLedger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** W206：用量页状态（只读账本快照）。 */
data class UsageUiState(
    val ledger: UsageLedger = UsageLedger(),
    val loading: Boolean = true,
)

/** W206：Token 用量页 ViewModel（读 `usage.json` 快照，不写）。 */
class UsageViewModel(private val container: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(UsageUiState())
    val state: StateFlow<UsageUiState> = _state.asStateFlow()

    fun load() = viewModelScope.launch {
        val ledger = withContext(Dispatchers.IO) { container.usage.snapshot() }
        _state.value = UsageUiState(ledger = ledger, loading = false)
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            UsageViewModel(container) as T
    }
}
