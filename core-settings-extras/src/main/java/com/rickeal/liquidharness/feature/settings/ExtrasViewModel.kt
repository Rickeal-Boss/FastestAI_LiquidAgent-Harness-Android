package com.rickeal.liquidharness.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.rickeal.liquidharness.core.data.AppContainer
import com.rickeal.liquidharness.core.data.McpRefreshOutcome
import com.rickeal.liquidharness.core.data.McpServerStore
import com.rickeal.liquidharness.core.data.degradeTo
import com.rickeal.liquidharness.core.data.runIgnoringCancellation
import com.rickeal.liquidharness.core.data.suspendResultOf
import com.rickeal.liquidharness.core.mcp.McpServerConfig
import com.rickeal.liquidharness.feature.settings.extras.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * MCP / 记忆两个子页的共享 ViewModel（技能页 W101 起迁到 `:feature-skills`；与 `SettingsViewModel` 分开：后者已负责端点与密钥）。失败口径：所有操作**不抛异常** —— 读失败 ⇒ 空列表 + [ExtrasUiState.error]；写失败 ⇒ 保留原状态 + error；UI 不裸显 error 码，统一经 [extrasErrorRes] 映射中文资源（W182）。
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
        // W202：单次 all() 供 rows 与 renderedCount 同源（双 all() 各自快照，中间插入写入即
        // 撕裂 ⇒ K/N 失真）；读失败走空态（0 < 0 为假 ⇒ 不显 K/N），不再记成 0 造假淘汰提示。
        val entries = degradeTo(emptyList()) { container.memory.all() }
        val rows = entries.map { MemoryRow(it.id, it.title, it.content, it.updatedAtMillis, it.conversationId) }
        val rendered = com.rickeal.liquidharness.core.agent.memory.renderMemoryChecked(entries).renderedCount
        _state.update { it.copy(memory = rows, memoryLoading = false, error = null, memoryRenderedCount = rendered) }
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
        // W188/W189：读失败或读成功但该 id 已不在清单，都不得当「新建」继续落盘（旧形态空 headers 覆盖/同 id 重建无认证 server）。
        val existing = if (draft.id.isBlank()) {
            null
        } else {
            val read = suspendResultOf { container.mcpServers.get(draft.id) }
            val found = read.getOrNull()
            if (found == null) {
                _state.update { it.copy(error = "mcp_missing") }
                return@launch
            }
            found
        }
        val config = McpServerConfig(
            id = draft.id.ifBlank { com.rickeal.liquidharness.core.model.newId() },
            alias = draft.alias.trim(),
            url = draft.url.trim(),
            // W191：令牌留空只剥敏感头占位符；继承 protocolEra 与上次同步缓存，避免改别名后误报「连接失败」。
            headers = if (draft.token.isBlank()) {
                McpServerStore.stripRedactedPlaceholders(existing?.headers.orEmpty())
            } else mapOf("Authorization" to "Bearer " + draft.token.trim()),
            enabled = draft.enabled, allowPrivateNetwork = draft.allowPrivateNetwork, protocolEra = existing?.protocolEra ?: com.rickeal.liquidharness.core.mcp.McpProtocol.ERA_AUTO,
            lastToolsJson = existing?.lastToolsJson.orEmpty(), lastSyncedAtMillis = existing?.lastSyncedAtMillis ?: 0L,
        )
        val ok = suspendResultOf { container.mcpServers.upsert(config) }.isSuccess
        if (ok) {
            // 保存后立刻同步并落 recordSync：否则工具已注册而列表仍因 lastToolsJson="" 显示「连接失败」。
            val sync = suspendResultOf { container.mcpTools.refresh(config, currentRegistry()) }.getOrNull()
            if (sync is McpRefreshOutcome.Ok) {
                suspendResultOf { container.mcpServers.recordSync(config.id, "{\"count\":" + sync.count + "}", System.currentTimeMillis()) }
            }
            loadMcp()
            onDone()
        } else {
            _state.update { it.copy(error = "save_failed") }
        }
    }

    fun toggleMcp(id: String, enabled: Boolean) = viewModelScope.launch {
        val read = suspendResultOf { container.mcpServers.get(id) }
        val existing = read.getOrNull()
        if (existing == null) {
            // W182/W189：读失败或配置已不在清单都刷新列表并上屏（W183：走 generic 文案）。
            loadMcp()
            if (read.isFailure) _state.update { it.copy(error = "read_failed") }
            return@launch
        }
        val ok = suspendResultOf { container.mcpServers.upsert(existing.copy(enabled = enabled)) }.isSuccess
        if (!ok) {
            _state.update { it.copy(error = "save_failed") }
            return@launch
        }
        if (enabled) {
            // W188：开/关对称收口——关闭立即 unregister，开启立即 refresh 注册工具（旧形态只改配置 ⇒ 当前沙箱工具表已打 synced 标，开关打开后工具要等新会话/重建才出现，模型看不见它）。
            refreshMcp(id)
        } else {
            container.mcpTools.unregister(id, currentRegistry())
            loadMcp()
        }
    }

    fun refreshMcp(id: String) = viewModelScope.launch {
        // W188/W189：读失败或配置已不在清单都刷新列表并上屏；刷新失败不得写 {"count":0} 掩盖成「缓存」。
        val read = suspendResultOf { container.mcpServers.get(id) }
        val existing = read.getOrNull()
        if (existing == null) {
            loadMcp()
            if (read.isFailure) _state.update { it.copy(error = "read_failed") }
            return@launch
        }
        val sync = suspendResultOf { container.mcpTools.refresh(existing, currentRegistry()) }
        val outcome = sync.getOrNull()
        val failed = sync.isFailure || outcome is McpRefreshOutcome.Failed
        val count = (outcome as? McpRefreshOutcome.Ok)?.count ?: 0
        if (outcome is McpRefreshOutcome.Ok) {
            runIgnoringCancellation {
                container.mcpServers.recordSync(id, "{\"count\":" + count + "}", System.currentTimeMillis())
            }
        }
        loadMcp()
        if (failed) _state.update { it.copy(error = "refresh_failed") }
    }

    fun deleteMcp(id: String) = viewModelScope.launch {
        // W214：在途互斥早退（防连点 / 重开弹窗二次确认）；置位与复位走 MCP 专属位 deletingMcp。
        if (_state.value.deletingMcp) return@launch
        // W213：删除在途置位（与端点两屏 deleting 同型）——UI 据此禁用确认键，防「IO 慢于动画时
        // 弹窗已关、重开弹窗再点确认 ⇒ delete() 静默早退」；finally 收口（viewModelScope 取消也复位，不 catch CE）。
        _state.update { it.copy(deletingMcp = true) }
        try {
            val removed = suspendResultOf { container.mcpServers.remove(id) }.isSuccess
            if (removed) container.mcpTools.unregister(id, currentRegistry())
            loadMcp()
            if (!removed) _state.update { it.copy(error = "delete_failed") }
        } finally {
            _state.update { it.copy(deletingMcp = false) }
        }
    }

    /** W201 · P3-3：delete 对不存在标题返回 false（不抛异常），`.isSuccess` 恒真 ⇒ getOrDefault(false) 让两种失败都落 error。 */
    fun deleteMemory(title: String) = viewModelScope.launch {
        // W214：在途互斥早退与 deleteMcp 同型，走记忆专属位 deletingMemory（两路互不干扰）。
        if (_state.value.deletingMemory) return@launch
        // W213：同 deleteMcp 的在途置位与 finally 收口。
        _state.update { it.copy(deletingMemory = true) }
        try {
            val removed = suspendResultOf { container.memory.delete(title) }.getOrDefault(false)
            loadMemory()
            if (!removed) _state.update { it.copy(error = "delete_failed") }
        } finally {
            _state.update { it.copy(deletingMemory = false) }
        }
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

    /** 当前会话工具表。W156（P3）：首次解析某 sid 会做 `mkdirs()` + `getSystemService()`（阻塞，见 `AppContainer.toolRegistry` 调用方纪律），本类操作全在 Main —— 统一收口到 IO 段。 */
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
    /** W201 · P2-3：实装进 system 的记忆条数（K）。K < memory.size = 有条目被预算淘汰。 */
    val memoryRenderedCount: Int = 0,
    val mcpTesting: Boolean = false,
    val mcpTestResult: String? = null,
    /** W214：MCP 删除在途位（W213 的共用 deleting 拆分后的 MCP 一路，互不干扰）——子屏删除确认键据它禁用。 */
    val deletingMcp: Boolean = false,
    /** W214：记忆删除在途位（与 [deletingMcp] 分位，互不干扰）——子屏删除确认键据它禁用。 */
    val deletingMemory: Boolean = false,
    val error: String? = null,
)

/**
 * W182：Extras 错误码不是文案 —— 映射到中文字符串资源（UI 不得裸显英文码）。
 *
 * W203 拆分：原 `internal` 于 :feature-settings，随本文件迁 :core-settings-extras 后
 * feature-settings 的 SettingsDeleteGuardTest 仍钉「错误码 → 资源 id」纯函数行为
 * （跨模块不可见 internal）⇒ 按 W95 拆分可见性放宽先例改 `public`，语义未变。
 */
fun extrasErrorRes(code: String): Int = when (code) {
    "delete_failed" -> R.string.extras_error_delete_failed
    "save_failed" -> R.string.extras_error_save_failed
    "mcp_missing" -> R.string.extras_error_mcp_missing
    else -> R.string.extras_error_generic
}
