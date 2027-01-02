package com.rickeal.liquidharness.feature.settings

import com.rickeal.liquidharness.core.agent.policy.AgentPolicy
import com.rickeal.liquidharness.core.data.EndpointSaveError
import com.rickeal.liquidharness.core.data.EndpointStore
import com.rickeal.liquidharness.core.data.JsonFileStore
import com.rickeal.liquidharness.core.data.SettingsRepository
import com.rickeal.liquidharness.core.model.RemoteEndpoint
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * `:feature-settings` 的契约测试（挂账 W4-06：本模块此前只有 1 条 `SmokeTest`）。
 *
 * ## 这个文件测的是什么（以及**不**测什么）
 *
 * 设置模块的两块行为：
 *
 * 1. **端点持久化**（[EndpointStore] + [JsonFileStore]）：本模块是唯一写端点清单的
 *    消费者，「保存」的语义是「**重启后还在**」，所以判据一律是「换一个 store 实例
 *    读同一目录」，而不是「内存里对就行」。种子只种一次的规则也在这里钉住 ——
 *    它是 `EndpointStore` KDoc 点名的「最容易被写成 bug 的一条」（用户删掉的预置
 *    端点会在下次启动复活）。
 * 2. **状态与路由契约**（[SettingsUiState] / `EndpointEditRoute` / `McpEditRoute` /
 *    [EndpointSaveError]）：这些是 UI 与数据层之间的**稳定形状**，改名的代价是
 *    「错误码静默失去文案」「编辑页永远以新增打开」，都属于没有编译错误的那类回归。
 *
 * ## 覆盖边界（哪一条在哪个文件里）
 *
 * - **窗口档位的真实持久化**（选中 → 写盘 → 重读仍是选中）与**上下边界钳制**
 *   （8000 / 1_000_000 合法，越界被钳到边界）在
 *   [SettingsRepositoryPersistenceTest] —— 那个文件用手写的 `DataStore<Preferences>`
 *   走真实 `dataStore.edit { }` 写入路径。
 * - **非法 baseUrl 被拒**仍**未覆盖**：校验在 `AppContainer.saveEndpoint` →
 *   `core-net` 的 `UrlGuard`，而 `core-net` 是 `:core-data` 的 `implementation` 依赖、
 *   不向上暴露 ⇒ 本模块的测试源集拿不到 `UrlGuard`（也不该为了测它而把网络栈
 *   泄漏到 feature 层）。本文件只钉住错误码集合本身。
 */
class SettingsContractTest {

    // ---------------------------------------------------------------- 端点持久化

    private fun tempStore(): Pair<File, EndpointStore> {
        val dir = Files.createTempDirectory("settings-endpoint-test").toFile()
        return dir to EndpointStore(JsonFileStore(dir))
    }

    /**
     * 保存 → 「重启」（新 store 读同一目录）→ 仍在。
     *
     * 判据是**读回**而不是写返回值：`upsert` 返回的列表来自内存态，一个只改内存
     * 不落盘的实现照样能返回正确列表。
     */
    @Test
    fun savedEndpointSurvivesRestart() {
        val (dir, store) = tempStore()
        val saved = RemoteEndpoint(
            id = "ep-a",
            name = "My gateway",
            baseUrl = "https://api.example.com/v1",
            modelId = "gpt-4o-mini",
        )
        runBlocking { store.upsert(saved) }

        val reopened = EndpointStore(JsonFileStore(dir))
        val loaded = runBlocking { reopened.get("ep-a") }

        val actual = requireNotNull(loaded) { "保存过的端点在新实例里读不回来" }
        assertEquals("https://api.example.com/v1", actual.baseUrl)
        assertEquals("gpt-4o-mini", actual.modelId)
        assertEquals("My gateway", actual.name)
    }

    /** 同 id 再保存 = **覆盖**，不是追加（列表里出现两条同 id 会让「编辑」变成「复制」）。 */
    @Test
    fun upsertWithSameIdOverwritesInsteadOfAppending() {
        val (dir, store) = tempStore()
        runBlocking {
            store.upsert(RemoteEndpoint(id = "ep-b", name = "before", baseUrl = "https://a.example.com"))
            store.upsert(RemoteEndpoint(id = "ep-b", name = "after", baseUrl = "https://b.example.com"))
        }

        val reopened = EndpointStore(JsonFileStore(dir))
        val all = runBlocking { reopened.list() }
        val mine = all.filter { it.id == "ep-b" }

        assertEquals(1, mine.size)
        assertEquals("after", mine.first().name)
        assertEquals("https://b.example.com", mine.first().baseUrl)
    }

    /** 删除后不得复活 —— 这是「预置只种一次」在**用户删除**方向上的判据。 */
    @Test
    fun removedEndpointStaysRemovedAfterRestart() {
        val (dir, store) = tempStore()
        runBlocking {
            store.list()
            store.remove(EndpointStore.SEED_OLLAMA)
        }

        val reopened = EndpointStore(JsonFileStore(dir))
        val all = runBlocking { reopened.list() }

        assertTrue(all.none { it.id == EndpointStore.SEED_OLLAMA })
        assertNull(runBlocking { reopened.get(EndpointStore.SEED_OLLAMA) })
    }

    /**
     * 首次启动写入三组预置；**文件一旦存在就绝不补种**。
     *
     * 反过来（每次启动补齐）会让删除操作永远无效 —— 用户在设置页删掉 Ollama 之后
     * 重启，它又回来了，而且没有任何提示。
     */
    @Test
    fun seedsAreWrittenOnceAndNeverResurrected() {
        val (dir, store) = tempStore()
        val first = runBlocking { store.list() }
        assertEquals(3, first.size)
        assertEquals(
            listOf(EndpointStore.SEED_OPENAI, EndpointStore.SEED_DEEPSEEK, EndpointStore.SEED_OLLAMA),
            first.map { it.id },
        )

        runBlocking { store.remove(EndpointStore.SEED_DEEPSEEK) }

        val reopened = EndpointStore(JsonFileStore(dir))
        val second = runBlocking { reopened.list() }
        assertEquals(2, second.size)
        assertTrue(second.none { it.id == EndpointStore.SEED_DEEPSEEK })
    }

    // ------------------------------------------------------------ 状态与路由契约

    /**
     * 未设置时的窗口初值 = 32 000（与 `AgentPolicy.maxContextTokens` 同源）。
     *
     * 这个数同时是**账单护栏**：默认值被悄悄调大，等于所有用户的下一次请求都变贵。
     * 改它必须同时改 `SettingsRepository.DEFAULT_MAX_CONTEXT_TOKENS` 与 `AgentPolicy`
     * —— 本条会在只改一处时立刻红。
     */
    @Test
    fun settingsStateDefaultsToThirtyTwoKWindow() {
        assertEquals(SettingsRepository.DEFAULT_MAX_CONTEXT_TOKENS, SettingsUiState().maxContextTokens)
        assertEquals(32_000, SettingsUiState().maxContextTokens)
    }

    /**
     * W224：剪贴板读取开关三处默认同源且恒为 **false**（fail-closed）：
     * `SettingsUiState` == `SettingsRepository.DEFAULT_ALLOW_CLIPBOARD_READ` == `AgentPolicy()` 默认。
     * 默认值是安全姿态（`clipboard get` 不弹审批卡，是提示注入的外带通道）——
     * 任何一处单独放开都会让「默认关」变成谎话，本条在只改一处时立刻红。
     */
    @Test
    fun clipboardReadDefaultsAlignAcrossUiStateRepositoryAndPolicy() {
        assertEquals(SettingsRepository.DEFAULT_ALLOW_CLIPBOARD_READ, SettingsUiState().allowClipboardRead)
        assertFalse(SettingsUiState().allowClipboardRead)
        assertEquals(AgentPolicy().allowClipboardRead, SettingsUiState().allowClipboardRead)
    }

    /**
     * W224：装配钉 —— `AppContainer.agentRunnerFor` 必须把剪贴板开关「读盘 → 进 RunnerKey →
     * 传 AgentPolicy」三件全做。只加 Flow/setter 不接线 = W6 compressContext 的「零写入点」
     * 同型缺陷（开关看起来点了没反应，且无任何报错）。源码双候选（仓根 / 模块目录）与
     * `core-data` 的 `W191AssemblyContractTest.readSource` 同款。
     */
    @Test
    fun appContainerWiresClipboardReadIntoRunnerKeyAndPolicy() {
        val rel = "core-data/src/main/java/com/rickeal/liquidharness/core/data/AppContainer.kt"
        val file = listOf(File(rel), File("../$rel")).firstOrNull { it.isFile }
        val source = requireNotNull(file) { "源码不可达：$rel" }.readText()
        val body = source.substringAfter("suspend fun agentRunnerFor")
            .substringBefore("private val endpointOps")
        assertTrue(
            body.contains("settings.allowClipboardRead.first()"),
            "必须读盘取剪贴板开关（不读 = 开关永不生效）",
        )
        assertTrue(
            body.indexOf("settings.allowClipboardRead.first()") < body.indexOf("runners.getOrBuild"),
            "读盘必须发生在建 runner 之前（否则键用的是旧值）",
        )
        assertTrue(
            body.contains("RunnerKey(endpoint, windowCap, compress, allowClipboard, sandboxId)"),
            "开关必须进 RunnerKey（不进键 = 改了被缓存吃掉）",
        )
        assertTrue(
            body.contains("allowClipboardRead = allowClipboard"),
            "开关必须传进 AgentPolicy（不传 = policy 恒默认 false）",
        )
    }

    /** 初始态必须「未加载 + 无错误 + 无端点」：UI 靠 `loaded` 区分空态与骨架。 */
    @Test
    fun settingsStateStartsUnloadedWithoutError() {
        val state = SettingsUiState()

        assertFalse(state.loaded)
        assertFalse(state.probing)
        assertFalse(state.saveCompleted)
        assertNull(state.saveError)
        assertNull(state.activeId)
        assertNull(state.probeTarget)
        assertNull(state.probeResult)
        assertTrue(state.endpoints.isEmpty())
    }

    /**
     * W129：上下文窗口分组已整体从设置页移除（与端点抽屉二段档位重复且 6 行玻璃成本高）。
     * 变异：把 ContextCard / onSetContextWindow / settings_section_context 恢复回设置页 ⇒ 本条红。
     */
    @Test
    fun settingsScreenHasNoDuplicateContextWindowSection() {
        val source = File("src/main/java/com/rickeal/liquidharness/feature/settings/SettingsScreen.kt").readText()
        assertFalse(source.contains("ContextCard"), "设置页不得再渲染上下文窗口分组")
        assertFalse(source.contains("ContextWindowRows"), "设置页不得再保留窗口档位行")
        assertFalse(source.contains("onSetContextWindow"), "设置页入口参数须一并移除")
        val strings = File("src/main/res/values/strings.xml").readText()
        assertFalse(strings.contains("settings_section_context"), "上下文窗口分组文案须移除")
    }

    /** 编辑页带 id ⇒ 走查询段；新增 ⇒ 不带任何查询段。 */
    @Test
    fun endpointEditRouteBuildsIdIntoQuerySegment() {
        assertEquals("settings/endpoints/edit?id=ep-1", EndpointEditRoute.build("ep-1"))
    }

    /** `null` / 空串 / 纯空白都算「新增」—— 三者都必须落到同一条无参路径。 */
    @Test
    fun endpointEditRouteWithoutIdIsTheCreatePath() {
        assertEquals("settings/endpoints/edit", EndpointEditRoute.build(null))
        assertEquals("settings/endpoints/edit", EndpointEditRoute.build(""))
        assertEquals("settings/endpoints/edit", EndpointEditRoute.build("   "))
    }

    /**
     * 注册用的 [EndpointEditRoute.PATTERN] 与导航用的 `build()` **必须同源**。
     *
     * KDoc 明写：两者不同源会让 `id` 参数静默解析不出来，编辑页永远以「新增」打开。
     * 判据钉住路径前缀 + 占位符名，任何一侧改路径都会红。
     */
    @Test
    fun endpointEditRoutePatternAndBuildShareTheSamePath() {
        assertEquals("settings/endpoints/edit?id={id}", EndpointEditRoute.PATTERN)
        assertTrue(EndpointEditRoute.PATTERN.startsWith("settings/endpoints/edit?"))
        assertTrue(EndpointEditRoute.build("x").startsWith("settings/endpoints/edit?"))
    }

    /** MCP 编辑页与端点编辑页同款契约（同一个坑，两处实现，必须一起钉住）。 */
    @Test
    fun mcpEditRouteMirrorsEndpointEditRouteContract() {
        assertEquals("settings/mcp/edit?id={id}", McpEditRoute.PATTERN)
        assertEquals("settings/mcp/edit", McpEditRoute.build(null))
        assertEquals("settings/mcp/edit", McpEditRoute.build(""))
        assertEquals("settings/mcp/edit?id=srv-1", McpEditRoute.build("srv-1"))
    }

    /**
     * 保存失败错误码是 UI 的**映射键**（`stringResource(settings_save_error_<code>)`）。
     *
     * 改名没有编译错误、没有运行时异常 —— 只是那句错误文案变成空白，而它恰恰是
     * 「用户以为存上了其实没有」时唯一的提示（`UNSAFE_URL` / `SECRET_WRITE_FAILED`）。
     * 所以码值集合按契约钉死：增删改都必须显式改这里。
     */
    @Test
    fun endpointSaveErrorCodesAreStable() {
        assertEquals(
            listOf("UNSAFE_URL", "SECRET_WRITE_FAILED", "SAVE_FAILED", "SECRET_RESTORE_FAILED", "ADVANCED_INVALID"),
            EndpointSaveError.values().map { it.name },
        )
    }

    /**
     * F-1：「组件写完 ≠ 组件被使用」。`validateAdvanced` 的定义 / 单测 / KDoc 命中都不算，
     * 只有 **SettingsViewModel.save 落盘前**的那次调用才是生产调用点。
     */
    @Test
    fun saveChainCallsValidateAdvancedBeforePersisting() {
        val source = File("src/main/java/com/rickeal/liquidharness/feature/settings/SettingsViewModel.kt").readText()
        val saveBody = source.substringAfter("fun save(endpoint: RemoteEndpoint")
            .substringBefore("catch (e: EndpointSaveException)")
        assertTrue(saveBody.contains("validateAdvanced(endpoint)"), "保存链必须调用 validateAdvanced")
        assertTrue(
            saveBody.indexOf("validateAdvanced(endpoint)") < saveBody.indexOf("container.saveEndpoint(endpoint"),
            "校验必须在写盘之前",
        )
        assertTrue(source.contains("EndpointSaveError.ADVANCED_INVALID"), "校验失败必须上屏 BLOCKED")
        // 静态「被调用」判据的反向锚：把校验挪到写盘之后会立刻红。
        assertTrue(saveBody.contains("container.saveEndpoint(endpoint"))
    }

    /** W9-00 选 b / P2：UI 不摆假入口（REASONING_ONLY、AUDIO），kind 收窄为禁用态入口 + 原因。 */
    @Test
    fun advancedUiDoesNotExposeFakeOrIneffectiveEntries() {
        val source = File("src/main/java/com/rickeal/liquidharness/feature/settings/EndpointAdvancedConfig.kt").readText()
        val strings = File("src/main/res/values/strings_advanced.xml").readText()
        assertFalse(source.contains("R.string.adv_mode_REASONING_ONLY"), "REASONING_ONLY 档位必须从 UI 移除")
        assertFalse(strings.contains("adv_mode_REASONING_ONLY"), "UI 文案必须连资源一起删")
        assertTrue(source.contains("it != ThinkingMode.REASONING_ONLY"), "入口集合必须显式过滤该档")
        assertTrue(source.contains("it != Modality.AUDIO"), "输出模态必须过滤 AUDIO 假入口")
        assertTrue(source.contains("e.supportsOpenAiAdvanced"), "非 OpenAI 兼容族必须有禁用态判据")
        assertTrue(source.contains("blockedSubRes"), "禁用态必须带原因，不静默隐藏")
        assertTrue(source.contains("R.string.adv_hard_off_downgraded"), "硬关降级 reason 必须上屏")
        assertTrue(source.contains("R.string.adv_effort_downgraded"), "档位降级 reason 必须上屏")
    }

    /**
     * W18-09/W19-09（双因掩盖）：`droppedBlank` 与 `dropped`（role=tool 丢弃）同时 >0 时，
     * 副标题必须走**合并**形态 —— 旧实现 if/else if 只显示前者，role=tool 计数被掩盖。
     *
     * 变异自证：把 `importedSubtitleRes` 恢复成「只看 droppedBlank」的 else-if 链，
     * 本条的合并断言必红；两个单因回落分支为正控。
     */
    @Test
    fun importSubtitleCountsMergeWhenBothDropped() {
        // 双因同时 >0：必须选合并资源，且参数序 = count, dropped, droppedBlank（资源占位符 %1/%2/%3）。
        assertEquals(R.string.settings_import_session_ok_blank_dropped, importedSubtitleRes(count = 3, dropped = 2, droppedBlank = 5))
        assertEquals(listOf(3, 2, 5), importedSubtitleArgs(3, 2, 5).toList())
        // 正控 1：只有空正文计数 ⇒ 原 blank 资源 + 两参。
        assertEquals(R.string.settings_import_session_ok_blank, importedSubtitleRes(count = 3, dropped = 0, droppedBlank = 5))
        assertEquals(listOf(3, 5), importedSubtitleArgs(3, 0, 5).toList())
        // 正控 2：只有 role=tool 计数 ⇒ 原 dropped 资源 + 两参。
        assertEquals(R.string.settings_import_session_ok_dropped, importedSubtitleRes(count = 3, dropped = 2, droppedBlank = 0))
        assertEquals(listOf(3, 2), importedSubtitleArgs(3, 2, 0).toList())
        // 正控 3：零丢弃 ⇒ 最简「已导入 N 条」。
        assertEquals(R.string.settings_import_session_ok, importedSubtitleRes(count = 3, dropped = 0, droppedBlank = 0))
        assertEquals(listOf(3), importedSubtitleArgs(3, 0, 0).toList())
        // 合并文案资源必须真实存在且带三个占位符（防「资源被删、引用悬空」的静默回归）。
        val strings = File("src/main/res/values/strings.xml").readText()
        assertTrue(
            strings.contains("settings_import_session_ok_blank_dropped"),
            "合并文案资源必须在 strings.xml 里登记",
        )
        val mergedLine = strings.lineSequence()
            .firstOrNull { it.contains("settings_import_session_ok_blank_dropped") }
            .orEmpty()
        assertTrue(
            mergedLine.contains("%1\$d") &&
                mergedLine.contains("%2\$d") &&
                mergedLine.contains("%3\$d"),
            "合并文案必须含三个位置参数（count/dropped/droppedBlank）",
        )
    }

    /**
     * W67 brief P2（jsonMode 让路可观测性）：jsonMode 开启时高级配置区的副标题必须切换为
     * 「工具调用优先」让路说明 —— `buildBody` 的 `&& tools.isEmpty()`（W11-04）是静默让路，
     * UI 不提示的话用户会以为设置被丢弃。
     *
     * 变异自证：把 `if (e.jsonMode) R.string.adv_json_mode_yield` 恢复成恒 `adv_json_mode_sub`，
     * 断言 1 必红；资源登记为正控。
     */
    @Test
    fun jsonModeToggleShowsYieldSubtitleWhenEnabled() {
        val source = File("src/main/java/com/rickeal/liquidharness/feature/settings/EndpointAdvancedConfig.kt").readText()
        assertTrue(
            source.contains("if (e.jsonMode) R.string.adv_json_mode_yield else R.string.adv_json_mode_sub"),
            "jsonMode 开启时副标题必须切换为让路说明",
        )
        val strings = File("src/main/res/values/strings_advanced.xml").readText()
        assertTrue(strings.contains("adv_json_mode_yield"), "让路文案必须在 strings_advanced.xml 里登记")
    }

    /**
     * W218：结构化输出开关源码钉 —— 开关存在、禁用原因复用 adv_kind_unsupported、
     * 副标题按开关态切换（开启态写明「工具轮次不生效；部分端点会 400 或静默降级」）、
     * schema 开启后必须给字段编辑入口。
     *
     * 变异自证：删掉 outputSchema 开关 / 把禁用原因换成静默隐藏 / 删编辑入口行，对应断言即红。
     */
    @Test
    fun outputSchemaToggleIsPinnedWithBlockedReasonAndEditorEntry() {
        val source = File("src/main/java/com/rickeal/liquidharness/feature/settings/EndpointAdvancedConfig.kt").readText()
        assertTrue(source.contains("R.string.adv_output_schema"), "结构化输出开关必须存在")
        val schemaBlock = source.substringAfter("R.string.adv_output_schema").substringBefore("OutputSchemaSpec()")
        assertTrue(
            schemaBlock.contains("e.supportsOpenAiAdvanced"),
            "非兼容族必须走禁用态入口（enabled = supportsOpenAiAdvanced）",
        )
        assertTrue(
            schemaBlock.contains("R.string.adv_kind_unsupported"),
            "禁用原因必须复用 adv_kind_unsupported，不静默隐藏",
        )
        assertTrue(
            source.contains(
                "if (e.outputSchema != null) R.string.adv_output_schema_yield else R.string.adv_output_schema_sub",
            ),
            "副标题必须按开关态切换（开启态写明让路与降级边界）",
        )
        assertTrue(source.contains("OutputSchemaEditorRow"), "schema 开启后必须有字段编辑入口")
        val strings = File("src/main/res/values/strings_advanced.xml").readText()
        assertTrue(strings.contains("adv_output_schema_yield"), "开启态副标题必须在 strings_advanced.xml 登记")
        assertTrue(strings.contains("adv_schema_fields_row"), "字段编辑入口文案必须登记")
        // W218 真机 FATAL：LiquidDialog 内容区自带滚动，编辑器再套一层 verticalScroll 会被以
        // 无限高度测量直接崩溃（Vertically scrollable component … infinity maximum height）。
        val editor = File("src/main/java/com/rickeal/liquidharness/feature/settings/OutputSchemaEditor.kt").readText()
        assertFalse(editor.contains(".verticalScroll("), "编辑器对话框内容不得再套 verticalScroll（LiquidDialog 自带滚动，嵌套即崩）")
        val validateFirst = editor.indexOf("val spec = save() ?: return@GlassButton")
        assertTrue(validateFirst > 0, "保存必须先校验（save() ?: return 留在对话框内报错；W218 真机：先 dismiss 再校验 ⇒ 非法输入零报错且草稿丢失）")
        assertTrue(
            editor.indexOf("dismiss()", validateFirst) > validateFirst,
            "合法路径的 dismiss() 必须排在校验之后",
        )
    }
}
