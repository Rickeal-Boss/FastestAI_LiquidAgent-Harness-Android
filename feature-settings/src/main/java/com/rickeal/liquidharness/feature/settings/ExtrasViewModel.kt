package com.rickeal.liquidharness.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.rickeal.liquidharness.core.data.AppContainer
import com.rickeal.liquidharness.core.data.degradeTo
import com.rickeal.liquidharness.core.data.runIgnoringCancellation
import com.rickeal.liquidharness.core.data.suspendResultOf
import com.rickeal.liquidharness.core.mcp.McpServerConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * MCP / 记忆两个子页的共享 ViewModel（技能页 W101 起迁到 `:feature-skills`）。
 *
 * ## 为什么 MCP 与记忆共用
 *
 * 两页的数据都来自 `AppContainer` 的同一层（`mcpServers` / `memory`），生命周期都是
 * 「进页面读一次、操作后重读」。拆成两个类会得到两段几乎相同的 `load/refresh` 样板。
 * 技能页在 W101 随模块拆分迁出（`:feature-skills/SkillViewModel`）。
 *
 * 与 `SettingsViewModel` 分开的理由：那个类已经负责端点与密钥（含 probe / save 失败
 * 分支），再塞三个领域进去会让它变成旧仓那种「什么都装」的上帝对象。
 *
 * ## 失败口径
 *
 * 所有操作**不抛异常**：读失败 ⇒ 空列表 + [ExtrasUiState.error]；
 * 写失败 ⇒ 保留原状态 + error。UI 因此永远有东西可渲染，不需要 try/catch。
 */
class ExtrasViewModel(private val container: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(ExtrasUiState())
    val state: StateFlow<ExtrasUiState> = _state.asStateFlow()

    suspend fun loadMcp() {
        _state.update { it.copy(mcpLoading = true) }
        val servers = degradeTo(emptyList()) { container.mcpServers.list() }
        val rows = servers.map { config ->
            McpRow(
                id = config.id,
                alias = config.alias,
                url = config.url,
                enabled = config.enabled,
                // 有缓存工具清单 ⇒ 至少同步过一次；状态由最近一次同步是否成功决定。
                status = when {
                    !config.enabled -> "disabled"
                    config.lastToolsJson.isBlank() -> "error"
                    else -> "cached"
                },
                toolCount = countTools(config.lastToolsJson),
                cachedAtMillis = config.lastSyncedAtMillis,
                // W63 · P2-1：缺这一行 ⇒ 编辑表单的开关恒回填 false，保存即抹掉持久化的 true。
                allowPrivateNetwork = config.allowPrivateNetwork,
            )
        }
        _state.update { it.copy(mcp = rows, mcpLoading = false, error = null) }
    }

    suspend fun loadMemory() {
        _state.update { it.copy(memoryLoading = true) }
        val rows = degradeTo(emptyList()) {
            container.memory.all().map { MemoryRow(it.id, it.title, it.content, it.updatedAtMillis) }
        }
        _state.update { it.copy(memory = rows, memoryLoading = false, error = null) }
    }

    /** 「测试连接」：只探测不注册（见 McpToolSources.probe 的 KDoc）。 */
    fun testMcp(draft: McpDraft) = viewModelScope.launch {
        _state.update { it.copy(mcpTesting = true, mcpTestResult = null) }
        val config = McpServerConfig(
            id = draft.id.ifBlank { "probe" },
            alias = draft.alias.trim().ifBlank { "probe" },
            url = draft.url.trim(),
            headers = if (draft.token.isBlank()) emptyMap() else mapOf("Authorization" to "Bearer " + draft.token.trim()),
            enabled = true,
            allowPrivateNetwork = draft.allowPrivateNetwork,
        )
        val snapshot = suspendResultOf { container.mcpTools.probe(config) }.getOrNull()
        _state.update {
            it.copy(
                mcpTesting = false,
                mcpTestResult = when {
                    snapshot == null -> "probe_failed"
                    snapshot.ok -> "ok: " + snapshot.tools.size + " tools"
                    else -> "error: " + (snapshot.message ?: "unknown")
                },
            )
        }
    }

    fun saveMcp(draft: McpDraft, onDone: () -> Unit) = viewModelScope.launch {
        val existing = suspendResultOf { container.mcpServers.get(draft.id) }.getOrNull()
        val config = McpServerConfig(
            id = draft.id.ifBlank { com.rickeal.liquidharness.core.model.newId() },
            alias = draft.alias.trim(),
            url = draft.url.trim(),
            // token 只作为 Bearer 头带出；落盘时由 McpServerStore 脱敏（见其 KDoc 的已知缺口）。
            headers = if (draft.token.isBlank()) {
                existing?.headers.orEmpty()
            } else {
                mapOf("Authorization" to "Bearer " + draft.token.trim())
            },
            enabled = draft.enabled,
            allowPrivateNetwork = draft.allowPrivateNetwork,
        )
        val ok = suspendResultOf { container.mcpServers.upsert(config) }.isSuccess
        if (ok) {
            // 保存后立刻同步一次工具清单：用户点「保存」的期待是「现在就能用」。
            runIgnoringCancellation { container.mcpTools.refresh(config, currentRegistry()) }
            loadMcp()
            onDone()
        } else {
            _state.update { it.copy(error = "save_failed") }
        }
    }

    fun toggleMcp(id: String, enabled: Boolean) = viewModelScope.launch {
        val existing = suspendResultOf { container.mcpServers.get(id) }.getOrNull() ?: return@launch
        val ok = suspendResultOf { container.mcpServers.upsert(existing.copy(enabled = enabled)) }.isSuccess
        if (!ok) {
            _state.update { it.copy(error = "save_failed") }
            return@launch
        }
        if (!enabled) container.mcpTools.unregister(id, currentRegistry())
        loadMcp()
    }

    fun refreshMcp(id: String) = viewModelScope.launch {
        val existing = suspendResultOf { container.mcpServers.get(id) }.getOrNull() ?: return@launch
        val count = degradeTo(0) { container.mcpTools.refresh(existing, currentRegistry()) }
        runIgnoringCancellation {
            container.mcpServers.recordSync(id, "{\"count\":" + count + "}", System.currentTimeMillis())
        }
        loadMcp()
    }

    fun deleteMcp(id: String) = viewModelScope.launch {
        val removed = suspendResultOf { container.mcpServers.remove(id) }.isSuccess
        if (removed) container.mcpTools.unregister(id, currentRegistry())
        loadMcp()
        if (!removed) _state.update { it.copy(error = "delete_failed") }
    }

    fun deleteMemory(title: String) = viewModelScope.launch {
        val removed = suspendResultOf { container.memory.delete(title) }.isSuccess
        loadMemory()
        if (!removed) _state.update { it.copy(error = "delete_failed") }
    }

    fun updateMemory(title: String, content: String) = viewModelScope.launch {
        val ok = suspendResultOf { container.memory.upsert(title, content) }.isSuccess
        loadMemory()
        if (!ok) _state.update { it.copy(error = "save_failed") }
    }

    /** `lastToolsJson` 是同步摘要（`{"count":N}`）或完整清单，两种都只取数量。 */
    private fun countTools(json: String): Int {
        if (json.isBlank()) return 0
        val digits = json.substringAfter("\"count\":", "").takeWhile { it.isDigit() }
        if (digits.isNotEmpty()) return digits.toIntOrNull() ?: 0
        // 完整清单形态：数 `"name"` 出现次数（粗算即可，UI 只展示量级）。
        return Regex("\"name\"").findAll(json).count()
    }

    /**
     * 当前会话工具表。W156（P3，与 `ConversationOps.syncMcpTools` 同型）：首次解析某 sid
     * 会做 `mkdirs()` + `getSystemService()`（阻塞，见 `AppContainer.toolRegistry` 的调用方
     * 纪律），而本类操作全在 `viewModelScope`（Main）—— 冷启后直接进设置页操作 MCP 时
     * 这两件事落在主线程。取表统一收口到 IO 段。
     */
    private suspend fun currentRegistry() = withContext(Dispatchers.IO) { container.toolRegistry() }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ExtrasViewModel(container) as T
    }
}

/** 三个子页的合并状态。字段前缀区分来源，避免三个 `loading` 撞名。 */
data class ExtrasUiState(
    val mcp: List<McpRow> = emptyList(),
    val mcpLoading: Boolean = false,
    val memory: List<MemoryRow> = emptyList(),
    val memoryLoading: Boolean = false,
    val mcpTesting: Boolean = false,
    val mcpTestResult: String? = null,
    val error: String? = null,
)
