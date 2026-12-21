package com.rickeal.liquidharness.feature.skills

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.rickeal.liquidharness.core.data.AppContainer
import com.rickeal.liquidharness.core.data.degradeTo
import com.rickeal.liquidharness.core.data.runIgnoringCancellation
import com.rickeal.liquidharness.core.skills.SkillWriter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 技能页的 ViewModel（W101 从 `:feature-settings/ExtrasViewModel` 的三合一里拆出）。
 *
 * 为什么拆：`ExtrasViewModel` 同时管技能 / MCP / 记忆，三个页面的状态挤在一个类里，
 * 任何一页的字段变化都要读另外两页的 KDoc；技能页迁出模块后，MCP 与记忆留在设置页，
 * 这里只留技能一件事。
 *
 * ## 失败口径（沿用 ExtrasViewModel）
 *
 * 读失败 ⇒ 空列表 + [UiState.error]；写失败 ⇒ 保留原状态 + 错误原因。
 * 不抛异常：UI 永远有东西可渲染。创建失败的原因是 **resource id**（本模块自己的 R），
 * 文案由 UI 用 `stringResource` 取 —— ViewModel 不拼中文（G16 同理，且便于翻译）。
 */
class SkillViewModel(private val container: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    /** 列表加载。`refresh` 会先清目录缓存（新建 / 导入后必须调，否则看不到变化）。 */
    fun load(refreshFirst: Boolean = false) = viewModelScope.launch {
        _state.update { it.copy(loading = true) }
        if (refreshFirst) runIgnoringCancellation { container.skills.refresh() }
        val disabled = degradeTo(emptySet()) { container.settings.disabledSkills.first() }
        val rows = degradeTo(emptyList()) {
            container.skills.list().map {
                SkillRow(it.name, it.description, it.allowedTools, it.source, enabled = it.name !in disabled)
            }
        }
        _state.update { it.copy(skills = rows, loading = false, error = null) }
    }

    /** 停用是持久化的（`SettingsRepository.disabledSkills`），不只是 UI 状态。 */
    fun setEnabled(name: String, enabled: Boolean) = viewModelScope.launch {
        runIgnoringCancellation { container.settings.setSkillEnabled(name, enabled) }
        load()
    }

    /**
     * 新建技能。成功后 `onDone()` 关弹窗并重读列表 —— **不**在本地插入一行：
     * 目录的真值源是磁盘，手动插行会让「写盘成功但解析失败」的技能出现在列表里。
     */
    fun create(name: String, description: String, body: String, onDone: () -> Unit) =
        viewModelScope.launch {
            _state.update { it.copy(creating = true, createError = null) }
            val result = container.skillWriter.create(name, description, body)
            when (result) {
                is SkillWriter.Result.Ok -> {
                    _state.update { it.copy(creating = false, createError = null) }
                    onDone()
                    load(refreshFirst = true)
                }
                is SkillWriter.Result.Rejected -> _state.update {
                    it.copy(creating = false, createError = reasonRes(result.reason))
                }
            }
        }

    fun clearCreateError() = _state.update { it.copy(createError = null) }

    /** 原因码 → 文案资源。未知码走通用写失败（不静默：用户至少知道没成功）。 */
    @StringRes
    private fun reasonRes(reason: String): Int = when (reason) {
        SkillWriter.REASON_INVALID_NAME -> R.string.settings_skills_reason_invalid_name
        SkillWriter.REASON_INVALID_DESCRIPTION -> R.string.settings_skills_reason_invalid_description
        SkillWriter.REASON_INVALID_BODY -> R.string.settings_skills_reason_invalid_body
        SkillWriter.REASON_INVALID_SKILL_MD -> R.string.settings_skills_reason_invalid_skill_md
        SkillWriter.REASON_ALREADY_EXISTS -> R.string.settings_skills_reason_already_exists
        else -> R.string.settings_skills_reason_write_failed
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = SkillViewModel(container) as T
    }
}

/** 技能页状态。 */
data class UiState(
    val skills: List<SkillRow> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val creating: Boolean = false,
    @StringRes val createError: Int? = null,
)
