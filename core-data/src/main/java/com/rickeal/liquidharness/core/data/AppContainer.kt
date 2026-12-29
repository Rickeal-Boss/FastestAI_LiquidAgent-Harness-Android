package com.rickeal.liquidharness.core.data

import android.content.ClipboardManager
import android.content.Context
import com.rickeal.liquidharness.core.agent.AgentRunner
import com.rickeal.liquidharness.core.agent.journal.AgentRunJournal
import com.rickeal.liquidharness.core.agent.journal.FreezeClock
import com.rickeal.liquidharness.core.agent.memory.MemoryOrigin
import com.rickeal.liquidharness.core.agent.memory.SessionOriginMemoryStore
import com.rickeal.liquidharness.core.agent.policy.AgentPolicy
import com.rickeal.liquidharness.core.agent.tool.ToolContext
import com.rickeal.liquidharness.core.agent.tool.ToolRegistry
import com.rickeal.liquidharness.core.agent.tool.registerBuiltins
import com.rickeal.liquidharness.core.engine.RemoteLlmEngine
import com.rickeal.liquidharness.core.engine.RetryPolicy
import com.rickeal.liquidharness.core.engine.SecretProvider
import com.rickeal.liquidharness.core.engine.provider.OpenAiCompatibleAdapter
import com.rickeal.liquidharness.core.model.ProviderKind
import com.rickeal.liquidharness.core.model.RemoteEndpoint
import com.rickeal.liquidharness.core.net.HttpTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 手写 DI 的唯一装配点（禁 Hilt / Koin）。
 *
 * ## 为什么这个类必须保持短
 *
 * 旧仓 `AppContainer` 实测 861 行，最后变成「什么都装」的上帝对象。本类只做三件事：
 * **持有**（repository / store 单例）、**装配**（引擎与内核）、**生命周期**
 * （`applicationContext` 一个引用）。任何业务判断都不许进来。
 *
 * ## 为什么引擎按端点造、而 runner 按 endpointId 缓存
 *
 * 端点可编辑（换模型 / baseUrl）：引擎单例会让 `stop()` 定位到旧流 ⇒ 点了停止停不掉，
 * 故「按端点造」。runner 则**不能每次 new**：`runMutex` 是实例字段，每次 new 等于每次换锁
 * （旧实现正是如此，单测复用同实例所以一直绿 —— 典型判据空转）。缓存键带配置指纹
 * （[RunnerKey]）：端点或窗口档位变即重建。失效走 `removeIfIdle`：无条件 remove 会在旧实例
 * 正忙时换掉 `runMutex` ⇒ 双 runner 并发窗口。
 */
class AppContainer(context: Context) {

    private val appContext: Context = context.applicationContext

    /** 全部私有数据集中在 `filesDir/harness/` 一层，便于导出与清理。 */
    private val dataDir: File = File(appContext.filesDir, "harness")

    val jsonFiles: JsonFileStore = JsonFileStore(dataDir)

    /** per-session 沙箱文件根（`sandboxes/<sid>`）；sid 白名单校验见 [sandboxFilesFor]。 */
    fun sandboxFiles(sandboxId: String): JsonFileStore = sandboxFilesFor(dataDir, sandboxId)

    val endpoints: EndpointStore = EndpointStore(jsonFiles)

    val secrets: EndpointSecretStore = EndpointSecretStore(
        dir = File(dataDir, "secrets"),
        cipher = AndroidKeyStoreCipher(),
    )

    val settings: SettingsRepository = SettingsRepository.create(appContext)
    // W9-01 P1-3：活跃端点响应式流（能力位变化即时刷新），实现抽到 ActiveEndpointFlow.kt。
    val activeEndpointFlow: Flow<RemoteEndpoint?> = activeEndpointFlow(settings.activeEndpointId, endpoints)

    /** 当前会话已物化上下文字符数（W7）：feature-chat 写、feature-settings 读；feature ↛ feature ⇒ 进程级快照中转。 */
    val sessionFootprint: SessionFootprintStore = SessionFootprintStore()

    /** 当前会话身份（`conversation.json`）：conversationId 分历史，sandboxId 定工具根。 */
    val sessionStore: SessionStore = SessionStore(jsonFiles)

    val logs: AgentLogFileStore = AgentLogFileStore(File(dataDir, "logs"))

    /**
     * W99 诊断产物目录（`filesDir/harness/diagnostics/`）。与 `harness/logs/` **分开两棵子树**：
     * 前者是脱敏导出件（进 `file_paths.xml` 白名单），后者是原始账行（不进白名单）。路径只在
     * 这里拼一次 —— `file_paths.xml` 与 `DiagnosticsExporter` 都对齐本方法。
     */
    fun diagnosticsDir(): File = File(dataDir, "diagnostics")

    /** run journal（R5/W61）：run 边界事件溯源，单一实例跨 runner 共享；落盘失败被吞。 */
    val runJournalFiles: FileRunJournalStore = FileRunJournalStore(File(dataDir, FileRunJournalStore.FILE_NAME))
    val runJournal: AgentRunJournal = AgentRunJournal(sink = { line -> runJournalFiles.append(line) })


    val runRecovery: RunRecoveryStore = RunRecoveryStore(runJournalFiles, runJournal)

    /** 冻结源：elapsedRealtime 含深度睡眠、uptime 不含 ⇒ 差值是冻结累计；每次 run 新建。 */
    private val frozenNanos: () -> Long = {
        // 两者均为开机累计量，FreezeClock 在 run 起点采样后相减即本 run 冻结增量。
        android.os.SystemClock.elapsedRealtimeNanos() -
            android.os.SystemClock.uptimeMillis() * com.rickeal.liquidharness.core.agent.journal.FreezeClock.NANOS_PER_MILLI
    }

    private val transport: HttpTransport = HttpTransport()

    /** 引擎侧在发请求那一刻现取密钥（`00-brief` A7），故这里只是端口的薄封装。 */
    private val secretProvider: SecretProvider = secrets.asSecretProvider()

    val probe: EndpointProbe = EndpointProbe(transport)

    /** 附件导入（W3 多模态）。解码在 IO 线程内，构造期零工作。 */
    val attachments: AttachmentImporter = AttachmentImporter(appContext)

    /**
     * 长期记忆（`memory.json`，与端点清单同一 `dataDir`）。正文在**每 run 开始快照一次**进
     * system（见 `ChatViewModel.runOnce`），run 内不变 —— prompt cache 前缀稳定的前提。
     * [memoryMutex] 同时给全局实例与 per-session 实例：同一文件被设置页与 memory_write
     * 两条路径写，锁不共享会丢更新。
     *
     * W201 · P2-2：md 工作副本收敛为**单一全局视图**（[memoryMarkdownFile]）—— 此前只有
     * per-session 实例带 md 且各沙箱一份，模型在 sidA 写入只刷 sidA 的 md、设置页编辑
     * 不刷任何 md，视图与真值源必然漂移。现在两条写路径刷同一份，全量重渲染无漂移。
     */
    private val memoryMutex = kotlinx.coroutines.sync.Mutex()

    /** 全局记忆 md 镜像（诊断视图；真值源是 `memory.json`，备份排除同族）。 */
    private val memoryMarkdownFile = File(dataDir, "memory.md")

    val memory: com.rickeal.liquidharness.core.agent.memory.MemoryStore =
        FileMemoryStore(jsonFiles, markdownFile = memoryMarkdownFile, mutex = memoryMutex)

    /** W204：当前 run 的会话来源（runOnce 启动时写入；per-session 记忆实例写入时读取，见 [memory] 的装配）。 */
    val memoryOrigin = MemoryOrigin()

    /**
     * 技能目录：**用户目录在前**（同名覆盖内置版 —— 用户意图优先；「内置受保护」会让用户
     * 永远改不掉一个不合适的技能），内置 assets 在后。
     */
    val skills: com.rickeal.liquidharness.core.skills.SkillCatalogImpl by lazy {
        val userDir = File(dataDir, "skills").apply { mkdirs() }
        com.rickeal.liquidharness.core.skills.SkillCatalogImpl(
            listOf(
                com.rickeal.liquidharness.core.skills.FileSkillSource(userDir),
                com.rickeal.liquidharness.core.skills.AssetSkillSource(appContext.assets),
            )
        )
    }

    /**
     * 用户技能落盘器（批 F）。与 `skill_create` 工具、技能页「新建」共用**同一实例**：
     * 落盘后的 `refresh()` 必须清同一个目录缓存，否则一边能看到新技能、另一边看不到。
     */
    val skillWriter: com.rickeal.liquidharness.core.skills.SkillWriter by lazy {
        com.rickeal.liquidharness.core.skills.SkillWriter(
            userDir = File(dataDir, "skills").apply { mkdirs() },
            refresh = { skills.refresh() },
        )
    }

    /** MCP server 配置（不含明文 token）。 */
    val mcpServers: McpServerStore = McpServerStore(jsonFiles)

    /** MCP 工具装配器（传输层复用 `:core-net` 的连接池与代理配置）。 */
    val mcpTools: McpToolSources by lazy { McpToolSources(NetMcpTransport(transport), mcpServers) }

    /**
     * 按端点造引擎。W1 只有 OpenAI 兼容族 —— 另外两族的 adapter 是 W2，
     * 现在放行会得到一个「能建端点但发不出请求」的假象，故 fail-fast。
     */
    fun engineFor(endpoint: RemoteEndpoint): RemoteLlmEngine {
        require(endpoint.kind == ProviderKind.OPENAI_COMPATIBLE) {
            "provider not supported in this build: " + endpoint.kind.name
        }
        // W191：重试唯一权威归内核 GenerationRound（尊重 Retry-After 且可取消 delay），避免引擎 3 次 × 内核 1 次叠加成 6 连发。
        return RemoteLlmEngine(
            endpoint = endpoint,
            adapter = OpenAiCompatibleAdapter(),
            transport = transport,
            secrets = secretProvider,
            retryPolicy = RetryPolicy(maxAttempts = 1),
        )
    }

    /**
     * B8：「当前会话」指针 + 严格解析（见 [ActiveSessionRegistry]）。会话层在身份切换的
     * 同一单线程时刻经 [activateSession] 拨指针；工具页 / 文件页 / run 侧都经它解析。
     * 指针拨动零 IO，建表推迟到真正取用 ⇒ 「切完会话先开工具页」读不到旧会话的表。
     */
    private val activeSession: ActiveSessionRegistry<ToolRegistry> =
        ActiveSessionRegistry(resolve = { sandboxId -> sessionRegistry.forSession(sandboxId) })

    /** 会话层拨指针的唯一写口（同步、非阻塞；白名单在解析侧 fail-closed）。 */
    fun activateSession(sandboxId: String) = activeSession.activate(sandboxId)

    /**
     * 已为哪个沙箱下发过 MCP 工具（W101/D7）：「工具表实例 + 打标」成对成立 —— LRU 逐出后
     * `forSession(sid)` 得到只有内置工具的新表，[buildTools] 建表时把 sid 移出本集合 ⇒ 下一 run
     * 前 `needsMcpSync` 为真、重放 `syncMcpTools`。没有它逐出是**静默**的（模型「突然不会用那个
     * MCP 工具」）。
     */
    private val mcpSyncedSandboxes: MutableSet<String> =
        java.util.Collections.synchronizedSet(mutableSetOf<String>())

    /** 会话工具表已可用的 MCP 面标记（见 [mcpSyncedSandboxes]）。 */
    fun markMcpSynced(sandboxId: String) {
        mcpSyncedSandboxes.add(sandboxId)
    }

    /** true = 该沙箱的工具表是新建的（或从未同步），MCP 工具需要重放。 */
    fun needsMcpSync(sandboxId: String): Boolean = sandboxId !in mcpSyncedSandboxes

    /**
     * 当前会话的沙箱文件根（`sandboxes/<sid>/workspace`）—— 文件页与分享的**唯一**根。与
     * [buildTools] 同一装配点（W101/P1-1：两处指不同根会让新沙箱写的文件在文件页看不到）。
     */
    fun activeSandboxRoot(): File = sandboxFiles(activeSession.activeSandboxId).file("workspace")

    /** per-session 工具根缓存：同 sid 复用、异 sid 隔离、sid 白名单 fail-closed。 */
    private val sessionRegistry = SessionRegistry(builder = { sandboxId -> buildTools(sandboxId) })

    /**
     * 按 sandboxId 装配工具面（内置 6 个 + 记忆 / 技能 / 计划）。
     *
     * 沙箱根 = `sandboxes/<sid>/workspace`；记忆 md 工作副本为**全局单一视图**（不在本沙箱
     * 内，真值源仍是全局 `memory.json`；W202 订正 KDoc 口径）。**计划状态每沙箱一份、随沙箱
     * 目录落盘**（W110 批1）：工具表被 LRU 逐出后重建时从 `plan.json` 恢复，进程重启同样恢复。
     *
     * 🔴 `getSystemService()` 绝不能出现在字段初始化期（W78 P0：构造期抛 NPE ⇒ 启动即崩，
     * 三层闸门全绿也发现不了）。故装配推迟到「第一次真要用某会话的工具」。
     */
    private fun buildTools(sandboxId: String): ToolRegistry {
        // 新表 = MCP 面还没下发（D7 判据，见 mcpSyncedSandboxes）。
        mcpSyncedSandboxes.remove(sandboxId)
        // W201 · P2-2：旧版每沙箱 memory.md 镜像已失效（新版单一全局视图），装配工具时
        // 幂等清扫（delete 不存在的文件是 no-op；防旧记忆内容随备份/换机静默外带）。
        sweepLegacyMemoryMirrors(File(dataDir, "sandboxes"))
        val workspace = sandboxFiles(sandboxId).file("workspace")
        workspace.mkdirs()
        val toolContext = ToolContext(
            sandboxDir = workspace,
            appContext = appContext,
            clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager,
        )
        // 注册结果在此处无处分支：内置路径恒 Ok，唯一可失败路径「跨来源同名覆盖」只存在于
        // `registerContributed`。显式丢弃而不是包一层假处理 —— 让返回值在这里被真正读过再放掉。
        return ToolRegistry().also { registry ->
            registerBuiltins(registry, toolContext)
            // W3 能力面：记忆三件套 / 技能两件套。随 APK 编译进来，故走 `register`。
            // W201 · P2-2：md 指向全局单一视图（与全局实例同文件），不再每沙箱一份。
            // W204：per-session 实例包会话来源层 —— 模型 memory_write 带 conversationId；
            // 全局实例（[memory]，设置页写路径）不包，写入维持空串。
            val sessionMemory = SessionOriginMemoryStore(
                FileMemoryStore(
                    jsonFiles,
                    markdownFile = memoryMarkdownFile,
                    mutex = memoryMutex,
                ),
            ) { memoryOrigin.conversationId }
            com.rickeal.liquidharness.core.agent.tool.tools.memoryTools(sessionMemory)
                .forEach { registry.register(it) }
            com.rickeal.liquidharness.core.agent.tool.tools.skillTools(
                DisabledFilteringCatalog(skills) { settings.disabledSkillSet() },
                writer = { name, description, body ->
                    when (val r = skillWriter.create(name, description, body)) {
                        is com.rickeal.liquidharness.core.skills.SkillWriter.Result.Ok ->
                            com.rickeal.liquidharness.core.agent.tool.tools.SkillDraftResult.Ok(r.name)
                        is com.rickeal.liquidharness.core.skills.SkillWriter.Result.Rejected ->
                            com.rickeal.liquidharness.core.agent.tool.tools.SkillDraftResult.Rejected(r.reason)
                    }
                },
            ).forEach { registry.register(it) }
            // W101/批E：计划工具（每沙箱一份 PlanStateHolder —— 计划随会话隔离）；W110 批1：
            // 随沙箱目录落盘（重建 / 重启从 `plan.json` 恢复，懒加载 ⇒ 构造期零 IO）。
            com.rickeal.liquidharness.core.agent.tool.tools.planTools(
                com.rickeal.liquidharness.core.agent.tool.tools.PlanStateHolder(
                    PlanFileStore(sandboxFiles(sandboxId).file(PlanFileStore.FILE_NAME)),
                ),
            ).forEach { registry.register(it) }
            // ⚠️ `speak` **默认不注册**（W3 真机实测后关闭）：某 OPPO 机型的默认 TTS
            // `com.iflytek.speechsuite` 会把工具协程挂住 40s+ 且点停止无法中断（阻塞调用
            // 不在挂起点上）—— 会挂死 run 的工具比没有更糟。实现与单测保留，换 TTS 正常的
            // 设备后取消下面注释即可启用（**能力缺口**，非「已支持」）。
            // com.rickeal.liquidharness.core.agent.tool.tools.speakTools(toolContext)
            //     .forEach { registry.register(it) }
        }
    }

    /**
     * 一次 run 的提示词上下文（记忆 + 技能一级披露）。
     *
     * W37 拆分：实现迁至 `PromptContextAssembler.kt`（G10 单文件上限），本方法保留为
     * 一行门面；语义、降级与取消纪律零变更。`PromptContext` 同文件迁为顶层类。
     */
    suspend fun promptContext(): PromptContext = assemblePromptContext()

    /**
     * 取 [sandboxId] 的工具注册表（**切会话即换根**，canonical #4）。
     *
     * 无参重载留给工具页与设置页的 MCP 同步（那两处的入参类型是 `() -> ToolRegistry`）：
     * 返回「当前会话身份层拨定的根」（B8 严格 per-session：拨指针与身份切换同刻、零 IO，
     * 见 [ActiveSessionRegistry]），会话层首次拨指针前是 `sandboxes/default`。
     *
     * 首次求值某 sid 会做 `mkdirs()` + `getSystemService()`（阻塞），调用方应在 IO 线程 ——
     * 会话层的 MCP 同步解析已在 W156 包进 IO（工具页 / 设置页取表也各自在 IO 段；
     * 历史抖动点登记见 `docs/notes/w3-provider-matrix.md`）。
     */
    fun toolRegistry(sandboxId: String): ToolRegistry = activeSession.forSession(sandboxId)

    /** 见上一条：无参 = 「当前会话」的那个根（工具页 / 设置页用）。 */
    fun toolRegistry(): ToolRegistry = activeSession.current()

    /**
     * W117 冷启窗口：工具页专用 —— 先等会话指针拨定（引导成功）或引导收口（失败兜底），再读当前注册表。
     * W119：经 [ActiveSessionRegistry.readWhenSettled] 单一实现（先等门闩，再取）。
     */
    suspend fun toolRegistryWhenReady(): ToolRegistry = activeSession.readWhenSettled { toolRegistry() }

    /**
     * W118 冷启窗口（外审 P1 收口）：沙箱文件页专用 —— 先等会话指针拨定（引导成功）或
     * 引导收口（失败兜底），再读当前会话的沙箱根。与 [toolRegistryWhenReady] 同一门闩
     * （W117 只修了工具页，文件页 `init { refresh() }` 在 bootstrap 挂起期间仍读
     * `sandboxes/default/workspace` 并把错误根固化整个 VM 生命周期）。
     * W119：经 [ActiveSessionRegistry.readWhenSettled] 单一实现（先等门闩，再取）。
     */
    suspend fun activeSandboxRootWhenReady(): File = activeSession.readWhenSettled { activeSandboxRoot() }

    /** W117：引导收口开闸（由 ConversationOps.bootstrap 的 finally 调用；activate 成功路径已开，此处兜失败）。 */
    fun settleSessionBootstrap() = activeSession.settle()

    /**
     * 内核门面：按 endpointId + sandboxId 缓存，配置指纹变了就重建（[RunnerCache]）。
     * 缓存是互斥语义的前提（`runMutex` 在实例里，每次 new 等于每次换锁）。
     *
     * `supportsTools=false` 的端点给**空注册表**而非 null：否则模型调一个协议层发不出去
     * 的工具，用户看到「反复说要用工具但什么都没发生」。空注册表 = 工具面不存在。
     *
     * `suspend`（W2 外审 §四.1）：首次装配 [buildTools] 会 `mkdirs()` + `getSystemService()`
     * （阻塞），旧普通函数在 `viewModelScope` 首帧主线程做磁盘 IO ⇒ 掉帧。整段包进
     * `withContext(IO)`，`getOrBuild` 构造 lambda 里的 [AgentRunner] 也一起在 IO 段。
     * 构造期仍不碰系统服务（W78 纪律不变），变的只是首帧落在哪个线程。
     */
    private val runners = RunnerCache<AgentRunner>(isBusy = { it.isBusy })

    /**
     * 取本端点可用的 runner。
     *
     * **每次调用都现读一次窗口档位**并把它算进缓存键：用户改「上下文窗口」后，下一次 run 就
     * 拿到新预算（W4-07 的缺陷正是「不换端点不重启就永远不生效」）。
     *
     * ⚠️ 不是热更新：policy 依旧是 run 级快照，在途 run 手里那份 [AgentPolicy] 不会被改写 ——
     * 一次 run 中途改预算会让「这一轮压不压缩」在轮间跳变。这里只保证「下一次 run 用新值」。
     */
    suspend fun agentRunnerFor(endpoint: RemoteEndpoint, sandboxId: String): AgentRunner = withContext(Dispatchers.IO) {
        val windowCap = settings.maxContextTokens.first()
        // 自动压缩开关（W6 调试项）：它此前是 `AgentPolicy.compressContext` 的**零写入点**
        // 声明 —— 一旦有人接进设置页并默认关，全部压缩会静默消失且无任何日志。现在它
        // 有真实写入点，且必须进 `RunnerKey`（否则改了不生效，与 W4-07 同型）。
        val compress = settings.compressContext.first()
        // keepWhile：**在途 run 未结束就绝不换实例**。换掉等于换掉 `runMutex` ——
        // 新实例的锁是空闲的，此时再发一次就是两条并发 run 写同一份历史。
        // 新配置不会丢，只是推迟到这一轮跑完后的下一次取用才生效。
        runners.getOrBuild(
            // sandboxId 进键（C2a）：切会话必须换 runner，否则工具面还指着旧沙箱根。
            RunnerKey(endpoint, windowCap, compress, sandboxId),
            keepWhile = { it.isBusy },
        ) {
            AgentRunner(
                engine = RemoteEngineBridge(engineFor(endpoint)),
                tools = if (endpoint.supportsTools) toolRegistry(sandboxId) else ToolRegistry(),
                policy = AgentPolicy(maxContextTokens = windowCap, compressContext = compress),
                journal = runJournal,
                newFreezeClock = { FreezeClock(frozenNanos = frozenNanos) },
            )
        }
    }

    /**
     * 活跃端点。W193 起调用层显式 `withContext(Dispatchers.IO)` 统一 IO 边界；底层 `endpoints.get` →
     * `JsonFileStore.read` 本已自带 `withContext(IO)`（W194 归因订正：这是防御性对齐，不是修复主线程阻塞）。
     */
    suspend fun activeEndpoint(): RemoteEndpoint? = withContext(Dispatchers.IO) {
        val id = settings.activeEndpointId.first() ?: return@withContext null
        endpoints.get(id)
    }

    /**
     * 端点写操作（保存 / 窗口写回 / 删除）—— W101 外提到 [EndpointOps]（G10 处置）。
     * 三个门面方法保持签名与失败语义不变，调用点零改动。
     */
    private val endpointOps: EndpointOps by lazy { EndpointOps(endpoints, secrets, settings, runners) }

    /**
     * 保存端点 + 密钥，并保证「首次保存的端点自动成为活跃端点」。
     * 顺序（先判 URL → 再落密钥 → 最后写清单）与失败语义见 [EndpointOps.save]。
     */
    suspend fun saveEndpoint(endpoint: RemoteEndpoint, apiKey: String?): List<RemoteEndpoint> =
        endpointOps.save(endpoint, apiKey)

    /** 把真实运行学到的窗口写回端点。语义见 [EndpointOps.recordContextLimit]。 */
    suspend fun recordContextLimit(endpointId: String, verified: Int) =
        endpointOps.recordContextLimit(endpointId, verified)

    /** 删端点必须**同时删密钥**：否则 Keystore 里留下一份无主密钥（`01-architecture` §十一）。 */
    suspend fun deleteEndpoint(id: String): List<RemoteEndpoint> = endpointOps.delete(id)
}
