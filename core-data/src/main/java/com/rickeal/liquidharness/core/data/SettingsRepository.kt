package com.rickeal.liquidharness.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rickeal.liquidharness.core.model.AgentMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/**
 * 轻量设置。W1 只存两个键：当前活跃端点 id、首启引导是否完成。
 *
 * 刻意**不**用 `SharedPreferences`：它没有「读失败」的表达（`getString` 只能给默认值），
 * 而 DataStore 的 `IOException` 可以显式降级成默认值（见 [safeData]）。
 *
 * 密钥**不在这里** —— 那是 [EndpointSecretStore] 的职责（Keystore 信封）。
 * 这里出现任何密钥形态的字段都算回归。
 */
class SettingsRepository(
    private val dataStore: DataStore<Preferences>,
) {

    /** 当前活跃端点 id。null = 未选择（UI 走空态引导）。 */
    val activeEndpointId: Flow<String?> = safeData().map { it[KEY_ACTIVE_ENDPOINT] }

    val hasCompletedOnboarding: Flow<Boolean> = safeData().map { it[KEY_ONBOARDED] ?: false }

    /**
     * 被用户**停用**的技能名集合（W3）。
     *
     * 存「停用集合」而不是「启用集合」：新装技能默认可用，用户只需要关掉不想要的。
     * 反过来的话，每次导入新技能都要额外写一次启用记录，而漏写就表现为「装了但用不了」。
     */
    val disabledSkills: Flow<Set<String>> = safeData().map { it[KEY_DISABLED_SKILLS] ?: emptySet() }

    /**
     * 单次请求允许消耗的**输入窗口**上限（token）。W4 新增。
     *
     * ## 为什么必须可配
     *
     * 预算算式是 `min(endpoint.contextLength, maxContextTokens)`。`maxContextTokens` 写死 32 000 时，
     * 一个声明 1M 窗口的端点在设备上最多只能发 ≈24k —— 窗口能力永远行使不到，
     * 而这不是模型限制，是本应用的**钱包上限**。把它做成设置项，才谈得上「1M 窗口可行使」。
     *
     * 默认仍是 32 000（与 W3 基线一致，不改变既有用户的账单行为）。
     * 取值在 [MIN_MAX_CONTEXT_TOKENS]..[MAX_MAX_CONTEXT_TOKENS] 之间钳制：
     * 上限 1 000 000 是「别让一个手滑的输入产生四位数账单」的硬闸，不是模型能力上限。
     */
    val maxContextTokens: Flow<Int> = safeData().map { prefs ->
        (prefs[KEY_MAX_CONTEXT_TOKENS] ?: DEFAULT_MAX_CONTEXT_TOKENS)
            .coerceIn(MIN_MAX_CONTEXT_TOKENS, MAX_MAX_CONTEXT_TOKENS)
    }

    suspend fun setMaxContextTokens(tokens: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_MAX_CONTEXT_TOKENS] = tokens.coerceIn(MIN_MAX_CONTEXT_TOKENS, MAX_MAX_CONTEXT_TOKENS)
        }
    }

    /**
     * 是否允许内核自动压缩上下文。**默认 `true`**（与 `AgentPolicy.compressContext` 的默认同源）。
     *
     * ## 为什么这个开关必须存在（W6）
     *
     * 它此前是 `AgentPolicy.compressContext` 里**零写入点**的声明 —— 本仓第 4 个
     * 「声明了没消费者」的开关（前三个：`autoApproveDangerous` / `EngineCapabilities` /
     * 技能导入回调）。接上它同时清掉这条挂账。
     *
     * 更要紧的是**设备侧 1M 长上下文测试**离不开它：软预算 =
     * `(windowEffective − maxOutputTokens) × compressThreshold`，1M 窗口 + 4096 输出预留下
     * ≈746k 就触发压缩 ⇒ 990k 的干草堆会被压掉一大截，测出来的不是 1M 请求而是「压完的请求」。
     *
     * ## 关掉它的代价必须写清楚
     *
     * 关掉之后内核**没有任何兜底**：超出窗口的请求会直接吃端点 400（并且因为
     * `verifiedContextLength` 学习链仍在，400 反而会把真实窗口写回端点）。所以设置页那一行
     * 只在 **debug 变体**出现，副标题明写「仅用于长上下文验证」。
     *
     * 注意：本开关只影响**自动**压缩。用户手动点「压缩上下文」不受它约束 ——
     * 手动压缩是用户显式动作，与「内核是否自作主张丢历史」是两件事。
     */
    val compressContext: Flow<Boolean> = safeData().map { prefs ->
        prefs[KEY_COMPRESS_CONTEXT] ?: DEFAULT_COMPRESS_CONTEXT
    }

    suspend fun setCompressContext(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_COMPRESS_CONTEXT] = enabled }
    }

    /**
     * W8：定稿气泡是否走 Markdown 渲染。
     *
     * **单一真值源 = DataStore**：AppNavHost 直接 collect 它作参数下传 ChatScreen，
     * **不进 `ChatUiState` / `ChatViewModel`**（后者余 13 行且 G23 钉死调用点）。
     * 设置页只写盘 + 从同一 Flow 回显，避免出现第二个真值源。
     */
    val markdownRender: Flow<Boolean> = safeData().map { prefs ->
        prefs[KEY_MARKDOWN_RENDER] ?: DEFAULT_MARKDOWN_RENDER
    }

    suspend fun setMarkdownRender(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_MARKDOWN_RENDER] = enabled }
    }

    /**
     * W99：诊断采集开关（落盘）。**默认 ON**。
     *
     * ## 守卫落点必须选对
     *
     * 两条写入通道都汇到 `AgentLogFileStore.appendBlocking()`：
     * A = `DiagnosticLogSink`（探针白名单镜像）、B = `ConversationOps.persist()`
     * （压缩账行直写，绕过白名单）。只在 `DiagnosticLogSink.install()` 判开关会漏掉 B，
     * 所以守卫放在那个**唯一汇合点**。
     *
     * 只管**落盘**：进程内 200 条环形缓冲（诊断页可见）不受影响。
     * 默认 ON 是硬约束 —— 改成 false 会让 `DiagnosticLogSinkTest` 的两条端到端落盘用例
     * 与 W12-02 出口判据一起失效，属行为变更。
     */
    val diagnosticsCapture: Flow<Boolean> = safeData().map { prefs ->
        prefs[KEY_DIAGNOSTICS_CAPTURE] ?: DEFAULT_DIAGNOSTICS_CAPTURE
    }

    suspend fun setDiagnosticsCapture(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_DIAGNOSTICS_CAPTURE] = enabled }
    }

    /**
     * W99：下一段对话的**默认模式**（Ask / Plan / Agent）。默认 [AgentMode.AGENT]。
     *
     * 与 `ChatUiState.mode` 的分工：这里是「新对话从哪个模式开始」，那里是「本段对话
     * 现在是什么模式」。切换本段模式不写盘；用户改默认值只影响之后的新对话。
     */
    val agentMode: Flow<AgentMode> = safeData().map { prefs ->
        AgentMode.fromStorage(prefs[KEY_AGENT_MODE])
    }

    suspend fun setAgentMode(mode: AgentMode) {
        dataStore.edit { prefs -> prefs[KEY_AGENT_MODE] = mode.name }
    }

    /**
     * W126 批D：玻璃质感三预设档（通透/均衡/浓郁）。存储形态 = 枚举名字符串，
     * 解析回落 BALANCED（与 `AgentMode.fromStorage` 同款防非法值口径）。
     * 消费点：`:app` 启动读回灌 `GlassPresetOverride`（进程内立即生效），设置页双写
     * （DataStore 持久 + override 即时）。
     */
    val glassPreset: Flow<String> = safeData().map { prefs ->
        prefs[KEY_GLASS_PRESET] ?: ""
    }

    suspend fun setGlassPreset(raw: String) {
        dataStore.edit { prefs -> prefs[KEY_GLASS_PRESET] = raw }
    }

    /**
     * W167：真实背景模糊总闸（`GlassConfig.enableBackdropBlur`）。默认 **true**（现役观感）。
     *
     * 这是全 App **最贵**的渲染开销（每个玻璃节点每帧离屏录背景 + 高斯模糊），
     * `GlassBackdropBlurOverride` 的 KDoc 自 W1 起就声明「必须有一个用户能关掉它的入口」，
     * 但入口一直没建 —— 本键补上。消费链：`:app` 启动读回灌 override（与 glassPreset 同款
     * 「DataStore 单一真值源 + 进程 override 即时生效」双写），设置页写盘 + 直采回显。
     */
    val enableBackdropBlur: Flow<Boolean> = safeData().map { prefs ->
        prefs[KEY_ENABLE_BACKDROP_BLUR] ?: DEFAULT_ENABLE_BACKDROP_BLUR
    }

    suspend fun setEnableBackdropBlur(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_ENABLE_BACKDROP_BLUR] = enabled }
    }

    /**
     * W135（探路件需求①）：自定义壁纸的 SAF uri（持久权限的 `content://` 字符串）。
     * 空串 = 恢复默认（删键，语义同 [setPromptTemplate]）。**不入日志、不上报**。
     */
    val wallpaperUri: Flow<String> = safeData().map { prefs ->
        prefs[KEY_WALLPAPER_URI] ?: ""
    }

    /** 空串 = 恢复默认（删键，不是存空串）。 */
    suspend fun setWallpaperUri(uri: String) {
        dataStore.edit { prefs ->
            if (uri.isBlank()) prefs.remove(KEY_WALLPAPER_URI) else prefs[KEY_WALLPAPER_URI] = uri
        }
    }

    /**
     * W100/批D：**提示词模板**（用户自定义系统指令）。默认 [DEFAULT_PROMPT_TEMPLATE]（空串）。
     *
     * ## 语义是「快照」，不是「实时生效」
     *
     * 这里是**下一段对话**取用的值；当前会话用的是 `ConversationIdentity.promptTemplate`
     * 里的快照（建会话那一刻写入）。改这里只会影响之后的新对话 —— 这是硬约束：
     * system 段在 run 内必须字节稳定，中途换模板等于整段前缀按全价重算
     * （`AgentPromptComposer` 的类头 A8 条）。
     *
     * 「恢复默认」= 写回 [DEFAULT_PROMPT_TEMPLATE]，不是另存一份「默认模板」拷贝 ——
     * 常量是唯一真值源，改默认值不会留下两份历史口径。
     */
    val promptTemplate: Flow<String> = safeData().map { prefs ->
        prefs[KEY_PROMPT_TEMPLATE] ?: DEFAULT_PROMPT_TEMPLATE
    }

    /** 空串 = 恢复默认（**删键**，不是存空串：DataStore 里少一个键就少一处口径分叉）。 */
    suspend fun setPromptTemplate(template: String) {
        dataStore.edit { prefs ->
            if (template.isBlank()) prefs.remove(KEY_PROMPT_TEMPLATE) else prefs[KEY_PROMPT_TEMPLATE] = template
        }
    }

    /**
     * W99：「工作区完全读写」放行开关。**默认 `false`**（fail-closed）。
     *
     * 语义见 `AgentRequest.workspaceFullAccess`：只免三件工作区工具的审批卡（W201 起
     * memory_write 也在审批面内），其余工具原样走审批；Ask / Plan 模式压过放行；超时仍回落 `Deny`。
     * 读口在 run 起点取一次（`ChatViewModel.runOnce`），不进 runner 缓存键。
     */
    val workspaceFullAccess: Flow<Boolean> = safeData().map { prefs ->
        prefs[KEY_WORKSPACE_FULL] ?: DEFAULT_WORKSPACE_FULL
    }

    suspend fun setWorkspaceFullAccess(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_WORKSPACE_FULL] = enabled }
    }

    suspend fun setSkillEnabled(name: String, enabled: Boolean) {
        if (name.isBlank()) return
        dataStore.edit { prefs ->
            val current = prefs[KEY_DISABLED_SKILLS].orEmpty()
            prefs[KEY_DISABLED_SKILLS] = if (enabled) current - name else current + name
        }
    }

    suspend fun setActiveEndpointId(id: String?) {
        dataStore.edit { prefs ->
            if (id.isNullOrBlank()) prefs.remove(KEY_ACTIVE_ENDPOINT) else prefs[KEY_ACTIVE_ENDPOINT] = id
        }
    }

    suspend fun setHasCompletedOnboarding(done: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_ONBOARDED] = done }
    }

    /**
     * 读盘失败（文件损坏 / 磁盘 IO 错）降级成空 Preferences。
     *
     * `catch` 里必须先把 [CancellationException] 放行：它是协程取消的正常路径，
     * 吞掉会让 Job 从 cancelled 变 completed（`AGENTS.md` §五.4 的老坑）。
     */
    private fun safeData(): Flow<Preferences> = dataStore.data.catch { t ->
        if (t is CancellationException) throw t
        if (t is IOException) emit(emptyPreferences()) else throw t
    }

    companion object {
        private val KEY_ACTIVE_ENDPOINT = stringPreferencesKey("active_endpoint_id")
        private val KEY_ONBOARDED = booleanPreferencesKey("has_completed_onboarding")
        private val KEY_DISABLED_SKILLS = stringSetPreferencesKey("disabled_skills")
        private val KEY_MAX_CONTEXT_TOKENS = intPreferencesKey("max_context_tokens")
        private val KEY_COMPRESS_CONTEXT = booleanPreferencesKey("compress_context")
        private val KEY_MARKDOWN_RENDER = booleanPreferencesKey("markdown_render")
        private val KEY_DIAGNOSTICS_CAPTURE = booleanPreferencesKey("diagnostics_capture")
        private val KEY_AGENT_MODE = stringPreferencesKey("agent_mode")
        private val KEY_PROMPT_TEMPLATE = stringPreferencesKey("prompt_template")
        private val KEY_WORKSPACE_FULL = booleanPreferencesKey("workspace_full_access")
        private val KEY_GLASS_PRESET = stringPreferencesKey("glass_preset")
        private val KEY_WALLPAPER_URI = stringPreferencesKey("wallpaper_uri")
        private val KEY_ENABLE_BACKDROP_BLUR = booleanPreferencesKey("enable_backdrop_blur")

        /** 与 `AgentPolicy.compressContext` 的默认值同源（true），改一处必须改两处并加断言。 */
        const val DEFAULT_COMPRESS_CONTEXT: Boolean = true
        /** W8：定稿气泡 Markdown 渲染，默认 **false**（纯文本）⇒ 现役行为零回归。 */
        const val DEFAULT_MARKDOWN_RENDER: Boolean = false

        /** W99：诊断采集（落盘），默认 **ON** ⇒ 现役行为零回归（见 [diagnosticsCapture]）。 */
        const val DEFAULT_DIAGNOSTICS_CAPTURE: Boolean = true

        /** W99：工作区完全读写放行，默认 **false**（fail-closed，见 [workspaceFullAccess]）。 */
        const val DEFAULT_WORKSPACE_FULL: Boolean = false

        /**
         * W100/批D：提示词模板的默认值 = **空串**（不出现该段，与 W1 基线逐字节一致）。
         * 「恢复默认 == 本常量」是判据：UI 的恢复按钮写回它，不另存任何默认文案副本。
         */
        const val DEFAULT_PROMPT_TEMPLATE: String = ""

        /** 与 `AgentPolicy.maxContextTokens` 的默认值同源（32 000），改一处必须改两处并加断言。 */
        const val DEFAULT_MAX_CONTEXT_TOKENS: Int = 32_000

        /** W167：背景模糊总闸默认 **true**（与 `GlassConfig.enableBackdropBlur` 默认同源）。 */
        const val DEFAULT_ENABLE_BACKDROP_BLUR: Boolean = true

        const val MIN_MAX_CONTEXT_TOKENS: Int = 8_000

        /** 硬闸：单请求输入窗口不允许超过 1M（模型能力上限，也是账单失控的护栏）。 */
        const val MAX_MAX_CONTEXT_TOKENS: Int = 1_000_000

        /**
         * 生产装配入口。文件落在 `filesDir/datastore/settings.preferences_pb`
         * （`preferencesDataStore` 的默认位置），与端点 / 日志文件分属不同子目录。
         */
        fun create(context: Context): SettingsRepository =
            SettingsRepository(context.applicationContext.settingsDataStore)
    }
}

/** 顶层委托：一个进程只允许一个同名的 DataStore 实例，重复创建会抛异常。 */
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
)
