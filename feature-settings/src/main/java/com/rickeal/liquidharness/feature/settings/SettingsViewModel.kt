package com.rickeal.liquidharness.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.rickeal.liquidharness.core.agent.context.PendingSwitch
import com.rickeal.liquidharness.core.agent.context.SwitchAction
import com.rickeal.liquidharness.core.agent.context.SwitchKind
import com.rickeal.liquidharness.core.agent.context.SwitchNotice
import com.rickeal.liquidharness.core.agent.context.SwitchState
import com.rickeal.liquidharness.core.agent.context.blockedEndpointIds
import com.rickeal.liquidharness.core.agent.context.decideSwitch
import com.rickeal.liquidharness.core.agent.context.evaluateSwitch
import com.rickeal.liquidharness.core.agent.context.noticeOf
import com.rickeal.liquidharness.core.agent.log.AgentLogStore
import com.rickeal.liquidharness.core.design.GlassMaterialPreset
import com.rickeal.liquidharness.core.design.GlassBackdropBlurOverride
import com.rickeal.liquidharness.core.design.GlassPresetOverride
import com.rickeal.liquidharness.core.data.AppContainer
import com.rickeal.liquidharness.core.data.EndpointSaveError
import com.rickeal.liquidharness.core.data.EndpointSaveException
import com.rickeal.liquidharness.core.data.ProbeOutcome
import com.rickeal.liquidharness.core.data.SettingsRepository
import com.rickeal.liquidharness.core.model.RemoteEndpoint
import com.rickeal.liquidharness.core.model.validateAdvanced
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

/** 设置页状态。[probeResult] 是一次性动作：只对刚测的那个端点有意义（挂在列表项会让「改 A 测 B」看到 A 的旧结论）。 */
data class SettingsUiState(
    val endpoints: List<RemoteEndpoint> = emptyList(),
    val activeId: String? = null,
    val maxContextTokens: Int = SettingsRepository.DEFAULT_MAX_CONTEXT_TOKENS,
    val compressContext: Boolean = SettingsRepository.DEFAULT_COMPRESS_CONTEXT,
    /** W224：剪贴板读取放行（默认 false = fail-closed，与 `AgentPolicy.allowClipboardRead` 同源）。 */
    val allowClipboardRead: Boolean = SettingsRepository.DEFAULT_ALLOW_CLIPBOARD_READ,
    val probing: Boolean = false,
    val probeTarget: String? = null,
    val probeResult: ProbeOutcome? = null,
    val loaded: Boolean = false,
    val saveError: EndpointSaveError? = null,
    val saveCompleted: Boolean = false,
    val deleteError: EndpointSaveError? = null,
    /** W182：删除在途（防连点/重入导致双退栈；一次只删一个端点）。 */
    val deleting: Boolean = false,
    val switchNotice: SwitchNotice? = null,
    val pendingSwitch: PendingSwitch? = null,
    /** W7 切换守卫：按当前会话字符数现算的「装不下」端点 id 集合（[blockedEndpointIds]，不持久化）。 */
    val blockedIds: Set<String> = emptySet(),
)

/** 端点管理 ViewModel。密钥只经 [AppContainer.saveEndpoint] 读写；本类**永不持有明文 key**（不进 [SettingsUiState]）。 */
class SettingsViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()
    /** W192 · P3-2：探测代次；delete 复位 probing 并作废旧在途结果（W193：零调用点的 clearProbe 已删）。 */
    private var probeSeq = 0L

    init {
        viewModelScope.launch { load() }
    }

    fun refresh() {
        // W183：删除在途不刷新——load() 会把未落盘的旧清单读回来，盖掉删除结论（中间帧「删了却显示旧列表」）。
        if (_state.value.deleting) return
        // W182：重入页面即清上一条删除失败提示（否则失败红字一直挂到下一次删除）。
        _state.update { it.copy(deleteError = null) }
        viewModelScope.launch { load() }
    }

    /** 保存端点。失败**必须上屏**：状态只放 [EndpointSaveError] 码，英文异常串（含 host）只进日志。 */
    fun save(endpoint: RemoteEndpoint, apiKey: String?) {
        viewModelScope.launch {
            _state.update { it.copy(saveError = null, saveCompleted = false) }
            // F-1：落盘前过高级配置校验，非空即 BLOCKED 上屏、不写盘（唯二生产调用点的保存侧）。
            if (validateAdvanced(endpoint).isNotEmpty()) {
                _state.update { it.copy(saveError = EndpointSaveError.ADVANCED_INVALID) }
                return@launch
            }
            // W7 切换守卫：仅当保存会改变活跃端点时判容量；BLOCKED 硬拦、放行直存（明文 key 不进 state）。
            val activeIdNow = container.settings.activeEndpointId.first()
            if (endpoint.id == activeIdNow || activeIdNow == null) {
                val committed = container.sessionFootprint.current()
                val verdict = evaluateSwitch(committed, endpoint, _state.value.maxContextTokens, 0f)
                if (verdict.state == SwitchState.BLOCKED) {
                    _state.update {
                        it.copy(
                            switchNotice = noticeOf(
                                verdict, SwitchKind.SAVE_ENDPOINT, endpoint.id, committed, true,
                            ),
                        )
                    }
                    return@launch
                }
            }
            try {
                container.saveEndpoint(endpoint, apiKey)
                load()
                // 只有走到这里才算「真的存上了」：saveEndpoint 内部先把 URL 过 UrlGuard、再写密钥、最后写清单。
                _state.update { it.copy(saveCompleted = true, deleteError = null) }
            } catch (e: EndpointSaveException) {
                _state.update { it.copy(saveError = e.error) }
            } catch (e: IOException) {
                _state.update { it.copy(saveError = EndpointSaveError.SAVE_FAILED) }
            }
        }
    }

    /** 路由退栈后清掉完成信号，避免下次进入编辑页立刻被「已完成」弹回去。 */
    fun consumeSaveCompleted() {
        _state.update { it.copy(saveCompleted = false) }
    }

    /** 删除端点（同时删密钥）。失败上屏不退栈、成功才 [onDone]；deleting 在途互斥；remaining 先上屏、刷新失败内层吞掉；deleting 由 finally 收口。 */
    fun delete(id: String, onDone: () -> Unit = {}) {
        if (_state.value.deleting) return
        _state.update { it.copy(deleteError = null, deleting = true) }
        viewModelScope.launch {
            try {
                val remaining = container.deleteEndpoint(id)
                _state.update {
                    it.copy(endpoints = remaining, probeResult = null, probeTarget = null,
                        probing = if (it.probeTarget == id) false else it.probing)
                }
                try {
                    load()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    // W187：端点已删、remaining 已上屏——刷新失败（含非 IO）不得崩 UI 或误报删除失败。
                    AgentLogStore.warn("settings_delete_refresh_failed")
                }
                onDone()
            } catch (e: EndpointSaveException) {
                _state.update { it.copy(deleteError = e.error) }
            } catch (e: IOException) {
                _state.update { it.copy(deleteError = EndpointSaveError.SAVE_FAILED) }
            } catch (c: CancellationException) {
                // W186（外审 P3-3）/ W187（外审 P3-2）：取消不是失败终态——rename 可能已落盘（端点已删）。
                // NonCancellable 下按盘上真值回读；非取消异常同吞并落 warn 账（不得穿透跳过 throw c）；不调 onDone。
                withContext(NonCancellable) {
                    try {
                        load()
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (e: Exception) {
                        AgentLogStore.warn("settings_delete_cancel_reload_failed")
                    }
                }
                throw c
            } finally {
                _state.update { it.copy(deleting = false) }
            }
        }
    }

    fun setActive(id: String) {
        val target = _state.value.endpoints.firstOrNull { it.id == id }
        if (target == null) {
            // 目标端点不在清单里（竞态：刚被删）：拦下并刷新，避免 set 悬空 id。
            refresh()
            return
        }
        // W7：换活跃端点 = 换模型，三形态里最直接的一条。BLOCKED ⇒ 原因卡、不写盘；
        // 其余（含 VACUOUS）⇒ 二次确认后才写（前缀缓存会从头重建，代价必须可见）。
        guardSwitch(SwitchKind.SET_ACTIVE, target, _state.value.maxContextTokens, id)
    }

    /** 二次确认通过，真正写盘。密钥类动作（SAVE_ENDPOINT）不走这条（见 [save]）。 */
    fun confirmSwitch() {
        val pending = _state.value.pendingSwitch ?: return
        _state.update { it.copy(pendingSwitch = null) }
        viewModelScope.launch {
            when (pending.kind) {
                SwitchKind.SET_ACTIVE -> {
                    container.settings.setActiveEndpointId(pending.endpointId)
                    load()
                }
                SwitchKind.SET_WINDOW -> {
                    val tokens = pending.tokens ?: return@launch
                    container.settings.setMaxContextTokens(tokens)
                    _state.update { it.copy(maxContextTokens = tokens) }
                    load() // W9-00 P2：降档后重算 blockedEndpointIds，别沿用旧窗口口径。
                }
                SwitchKind.SAVE_ENDPOINT -> Unit
            }
        }
    }

    fun dismissSwitch() {
        _state.update { it.copy(pendingSwitch = null) }
    }

    fun consumeSwitchNotice() {
        _state.update { it.copy(switchNotice = null) }
    }

    /** 测试连接。`apiKey = null` 用已存密钥（编辑页不必重填）。W157：取钥是阻塞 Keystore 解密（R11），必须包 IO。 */
    fun test(endpoint: RemoteEndpoint, apiKey: String?) {
        viewModelScope.launch {
            val seq = ++probeSeq
            _state.update { it.copy(probing = true, probeTarget = endpoint.id, probeResult = null) }
            val key = apiKey ?: withContext(Dispatchers.IO) { container.secrets.read(endpoint.id) }
            val outcome = container.probe.test(endpoint, key)
            _state.update {
                if (it.probeTarget == endpoint.id && it.probing) { if (seq == probeSeq) it.copy(probing = false, probeResult = outcome) else it } else it
            }
        }
    }

    /** 「这个端点存过密钥吗」——只判**文件存在**（不解密，R11）；「能不能用」由 `hasUsable` 判并落进 `RemoteEndpoint.hasSecret`。 */
    fun secretFor(id: String): Boolean = container.secrets.hasFile(id)

    private suspend fun load() {
        // W193 调用层显式 IO 边界（W194 归因订正：endpoints.list 底层 JsonFileStore 已自带 IO，非解密、非修复主线程阻塞）。
        val list = withContext(Dispatchers.IO) { container.endpoints.list() }
        var active = container.settings.activeEndpointId.first()
        // W183（P3-4）：活跃 id 悬空（指向已删端点）时自愈到首项并 best-effort 落盘（避免「显示 A、请求拿 null」错位）。
        if (active != null && list.none { it.id == active }) {
            // W185（外审 P3-2）：落盘成功才自愈（失败保持悬空原值，state 与 DataStore 一致）；
            // W186（外审 P3-4）：catch 面扩到全部非取消异常——非 IO RuntimeException 不得穿透 delete()。
            val healed = list.firstOrNull()?.id
            val persisted = try { container.settings.setActiveEndpointId(healed); true } catch (c: CancellationException) { throw c } catch (e: Exception) { false }
            if (persisted) active = healed
        }
        val window = container.settings.maxContextTokens.first()
        val compress = container.settings.compressContext.first()
        val clipboard = container.settings.allowClipboardRead.first()
        _state.update {
            it.copy(
                endpoints = list,
                activeId = active,
                maxContextTokens = window,
                compressContext = compress,
                allowClipboardRead = clipboard,
                blockedIds = blockedEndpointIds(list, container.sessionFootprint.current(), window),
                loaded = true,
            )
        }
    }

    /** 切换单次请求窗口上限（下一次建 runner 时生效；写后立刻回写 state 回显）。 */
    fun setMaxContextTokens(tokens: Int) {
        val activeId = _state.value.activeId
        val target = activeId?.let { id -> _state.value.endpoints.firstOrNull { it.id == id } }
        if (target == null) {
            // 无活跃端点：档位只是本应用的钱包上限，不存在「当前会话装不装得下」语义，直接写。
            viewModelScope.launch {
                container.settings.setMaxContextTokens(tokens)
                _state.update { it.copy(maxContextTokens = tokens) }
            }
            return
        }
        // W7：调档位 = 改当前端点的生效硬预算。降档可能让现有会话装不下 ⇒ 过守卫。
        guardSwitch(SwitchKind.SET_WINDOW, target, tokens, activeId)
    }

    /** 开关自动压缩（W6 调试项）：写盘 + 立刻回写 state（否则开关弹回去）；下一次建 runner 生效。 */
    fun setCompressContext(enabled: Boolean) {
        viewModelScope.launch {
            container.settings.setCompressContext(enabled)
            _state.update { it.copy(compressContext = enabled) }
        }
    }

    /** 开关剪贴板读取（W224 用户功能）：写盘 + 立刻回写 state（否则开关弹回去）；下一次建 runner 生效。默认关 = fail-closed（见 `AgentPolicy.allowClipboardRead`）。 */
    fun setAllowClipboardRead(enabled: Boolean) {
        viewModelScope.launch {
            container.settings.setAllowClipboardRead(enabled)
            _state.update { it.copy(allowClipboardRead = enabled) }
        }
    }

    /** W8：Markdown 渲染开关。**不回写 state**（单一真值源 = DataStore，本处只写盘）。 */
    fun setMarkdownRender(enabled: Boolean) {
        viewModelScope.launch {
            container.settings.setMarkdownRender(enabled)
        }
    }

    /** W126 批D：玻璃质感三预设档。**双写**：DataStore（持久）+ `GlassPresetOverride`（进程内即时生效）。 */
    fun setGlassPreset(raw: String) {
        viewModelScope.launch {
            container.settings.setGlassPreset(raw)
            GlassPresetOverride.apply(GlassMaterialPreset.fromStorage(raw))
        }
    }

    /** W135：自定义壁纸 uri（空串 = 删键恢复默认）；单一真值源 = DataStore（不回写 state）。 */
    fun setWallpaperUri(uri: String) {
        viewModelScope.launch { container.settings.setWallpaperUri(uri) }
    }

    /** W167：背景模糊总闸。**双写**（DataStore + `GlassBackdropBlurOverride`，进程内即时生效，与 setGlassPreset 同款）。 */
    fun setEnableBackdropBlur(enabled: Boolean) {
        viewModelScope.launch {
            container.settings.setEnableBackdropBlur(enabled)
            GlassBackdropBlurOverride.setBlurEnabled(enabled)
        }
    }

    /** W99：诊断采集开关（落盘）。不回写 state（真值源 DataStore，页面 collect 回显）；生效点 = `AgentLogFileStore.appendBlocking()` 首行守卫。 */
    fun setDiagnosticsCapture(enabled: Boolean) {
        viewModelScope.launch {
            container.settings.setDiagnosticsCapture(enabled)
        }
    }

    /** W7 三处写入点共用判定 + 分流（calibratedCharsPerToken=0f 保守：floor 1.8 不伪造真值）；BLOCKED ⇒ 原因卡，其余 ⇒ 二次确认。 */
    private fun guardSwitch(
        kind: SwitchKind,
        target: RemoteEndpoint,
        maxContextTokens: Int,
        targetId: String?,
    ) {
        val committed = container.sessionFootprint.current()
        val verdict = evaluateSwitch(committed, target, maxContextTokens, 0f)
        when (decideSwitch(verdict).action) {
            SwitchAction.BLOCK -> _state.update {
                it.copy(switchNotice = noticeOf(verdict, kind, targetId, committed, true))
            }
            SwitchAction.CONFIRM -> _state.update {
                it.copy(
                    pendingSwitch = PendingSwitch(
                        kind = kind,
                        endpointId = targetId,
                        tokens = if (kind == SwitchKind.SET_WINDOW) maxContextTokens else null,
                        vacuous = verdict.state == SwitchState.VACUOUS,
                        reason = verdict.reason,
                    ),
                )
            }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SettingsViewModel(container) as T
    }
}

/** W183：删除失败错误码 → 中文文案资源（**错误码不是文案**，UI 不裸显英文码、不再塌缩成一句 Boolean）。 */
internal fun deleteErrorRes(error: EndpointSaveError): Int = when (error) {
    EndpointSaveError.SECRET_WRITE_FAILED -> R.string.settings_delete_error_secret
    EndpointSaveError.SECRET_RESTORE_FAILED -> R.string.settings_delete_error_key_lost
    else -> R.string.settings_delete_error_save
}
