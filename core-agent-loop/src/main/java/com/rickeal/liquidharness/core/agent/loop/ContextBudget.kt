package com.rickeal.liquidharness.core.agent.loop

import com.rickeal.liquidharness.core.agent.context.ContextCompressor
import com.rickeal.liquidharness.core.agent.context.ContextSummarizer
import com.rickeal.liquidharness.core.agent.context.CutPolicy
import com.rickeal.liquidharness.core.agent.context.HardBudgetShrinker
import com.rickeal.liquidharness.core.agent.context.LayeredContextCompressor
import com.rickeal.liquidharness.core.agent.context.PrefixFingerprint
import com.rickeal.liquidharness.core.agent.context.PrefixSegmentKind
import com.rickeal.liquidharness.core.agent.context.WindowContextCompressor
import com.rickeal.liquidharness.core.agent.policy.DEFAULT_COMPRESS_TARGET_RATIO
import com.rickeal.liquidharness.core.agent.context.contextBudgetTokens
import com.rickeal.liquidharness.core.agent.context.fingerprintOf
import com.rickeal.liquidharness.core.agent.context.historySegment
import com.rickeal.liquidharness.core.agent.context.promptCharCap
import com.rickeal.liquidharness.core.agent.context.sanitizeForProvider
import com.rickeal.liquidharness.core.agent.context.skillsSegment
import com.rickeal.liquidharness.core.agent.context.systemSegment
import com.rickeal.liquidharness.core.agent.context.toolSchemaSegment
import com.rickeal.liquidharness.core.agent.engine.LlmEngine
import com.rickeal.liquidharness.core.agent.log.AgentLogStore
import com.rickeal.liquidharness.core.agent.prompt.AgentPromptComposer
import com.rickeal.liquidharness.core.model.ChatMessage
import com.rickeal.liquidharness.core.model.PromptCacheStatus
import com.rickeal.liquidharness.core.model.Role
import com.rickeal.liquidharness.core.model.TokenEstimator
import com.rickeal.liquidharness.core.model.ToolSpec
import com.rickeal.liquidharness.core.model.promptCacheStatus

/**
 * 发送前的上下文预算与压缩。**每轮生成前唯一允许改写工作副本的地方。**
 *
 * ## 存在理由：外审点名的一处系统性低估
 *
 * `contextBudgetTokens(endpoint, policy)` 只被喂 `working`，而 `system` 是每轮**临时**拼在
 * 最前的（不在工作副本里）。于是预算判断永远少算一整段 system —— 技能元数据 + 工具清单 +
 * 停止条件在 FULL 披露档位下可以到几千 token。低估的后果不是「少压缩一点」，
 * 而是**发出的请求真的超窗口**：输入 + 输出共享同一个窗口，system 又恰恰是最不可压缩的
 * 那一段（压它 = prompt cache 全失效，且模型丢失行为约束）。
 *
 * 所以 [prepare] 的估算是**全量**（`system + tools + working`），压缩只动 `working`。
 *
 * ## 不变量：system 段压缩前后**逐字节相同**
 *
 * 压缩是「丢最老的历史」，不是「改写前缀」。`WindowContextCompressor` 把 SYSTEM 单独摘出来
 * 再原样拼回，本类也只把非 SYSTEM 部分写回 `RunState`。这条不变量有单测钉住
 * （SHA-256 比对）—— 一旦有人把 system 也喂进压缩器做摘要，prompt cache 会整段失效，
 * 而账单上只表现为「贵了」，不表现为「错了」，属于最难发现的回归。
 *
 * ## 压缩失败必须无损
 *
 * 压缩器返回原列表（装不下 / 找不到工具组安全切点）时**不改写历史**：宁可发一个超预算的
 * 请求（端点会报错，可见），也不要把 `assistant.tool_calls` 与 `tool` 结果拆散
 * （端点 400，且现场已经被破坏）。
 *
 * ## W4 起的账本（三条结论）
 *
 * 工具声明计入预算且 run 内快照（[toolSpecsFor]）；每请求一行分段前缀 INFO、变化记 WARN；
 * 指纹状态按 `runId` 就近留在本类（design 要求搬进 `RunState`，W5 对齐）。
 *
 * @param compressor 压缩器。默认 = 水位线 0.6 + `TURN_ALIGNED`（理由见
 *   `DEFAULT_COMPRESS_TARGET_RATIO` 与 `CutPolicy`）。
 */
class ContextBudget(
    private val compressor: ContextCompressor = WindowContextCompressor(
        targetRatio = DEFAULT_COMPRESS_TARGET_RATIO,
        cutPolicy = CutPolicy.TURN_ALIGNED,
    ),
    /**
     * L2 摘要器的工厂。**按 run 懒构建**，`null` = 本波不启用 L2。
     * 第二参数 = 缓存意图 ASCII 码（`intent` / `cold:flag_off` / `cold:usage_unobserved`）：
     * ①② 已接线（端点声明 && 本 run 已观测 usage），③④ **永久 `NOT WIRED`**
     * （见 `EngineBackedSummarizer` 构造参 KDoc）。**意图位，不是命中路径**。
     *
     * ## 为什么是工厂而不是实例
     *
     * 摘要需要 `LlmEngine`，而引擎是**按 run 传进来的**（`TurnContext.engine`），
     * `ContextBudget` 在构造时拿不到它。把引擎塞进构造函数会让这个类持有一次 run 的
     * 引用（生命周期泄漏面），而在这里懒构建既拿到了引擎，又保证「一个 run 一个摘要器」。
     *
     * ## 默认值为什么是「启用」
     *
     * 用户可感知的收益是「长会话不再整段丢历史」，代价是一次**不带工具、不重试**的
     * 廉价调用，且仅在「被丢的那段 ≥ `summarizeMinTokens`」时才触发。
     * 摘要失败一律回落 L1（`LayeredContextCompressor` 保证不抛），所以默认启用不会
     * 让任何一次 run 因为摘要而失败。
     */
    private val summarizerFactory: ((LlmEngine, String) -> ContextSummarizer)? = { engine, intent ->
        EngineBackedSummarizer(engine, cacheIntent = intent)
    },
) {

    /** 本 run 的分层压缩器。按 `runId` 失效，见 [activeCompressor]。 */
    private var layeredForRun: ContextCompressor? = null

    /**
     * 取本次 run 实际使用的压缩器：装了摘要器就是 `LayeredContextCompressor`，否则纯 L1。
     *
     * **按 run 缓存**而不是每次重建：`LayeredContextCompressor` 无状态，但重建会丢掉
     * 未来可能加进去的 run 级计数（摘要次数上限等）。缓存键与 [toolSpecsFor] 同源。
     */
    private fun activeCompressor(ctx: TurnContext): ContextCompressor {
        val existing = layeredForRun
        if (existing != null) return existing
        val factory = summarizerFactory
        val built: ContextCompressor = if (factory == null) {
            compressor
        } else {
            // ①② 已接线（单行表达式，守住本文件 400 行上限）；③④ 永久 NOT WIRED。
            // reason 分码而非布尔：端点没开 ⇒ cold:flag_off；开了但本 run 未观测 usage ⇒
            // cold:usage_unobserved（旧版恒 flag_off，排障时误导）。
            val intent = if (!ctx.request.endpoint.supportsImplicitPrefixCache) "cold:flag_off"
            else if (!ctx.state.usageEverObserved) "cold:usage_unobserved" else "intent"
            LayeredContextCompressor(delegate = compressor, summarizer = factory(ctx.engine, intent))
        }
        layeredForRun = built
        return built
    }

    /** 快照所属的 run。与当前 `ctx.state.runId` 不等 ⇒ 视为新 run，整份重置。 */
    private var snapshotRunId: String? = null

    /** run 内工具面快照。**首次 [prepare] 取一次，之后不再读 `ctx.allowedSpecs()`**（W99：模式已收窄）。 */
    private var toolSpecsSnapshot: List<ToolSpec> = emptyList()

    /** 上一次（或本轮压缩后）的前缀指纹。诊断与单测都从这里读。 */
    private var lastFingerprint: PrefixFingerprint? = null

    /**
     * 本 run 最近一次算出的前缀指纹。**未算过返回 null**（例如 [prepare] 还没被调过）。
     *
     * 公开读口不是给测试专用的：`GenerationRound` 的 usage 账行需要把
     * `fp` / `changed` 与 provider 回报的 `prompt_tokens` 并排写在一行里
     * （design §3.A.6 的 `usage: prompt=.. cached=.. prefix=.. changed=..`）。
     */
    val lastPrefixFingerprint: PrefixFingerprint? get() = lastFingerprint

    /**
     * 组装本轮要发的消息：`system` 在最前（id 稳定派生），其后是清洗过的工作副本。
     *
     * 顺序：**先 sanitize，再判预算**。反过来的话，估算的是「未补丁」的历史 ——
     * 缺结果的 tool_call 会由 `sanitizeForProvider` 补上一条合成结果，那段字节也要算钱。
     *
     * 超预算才压缩；压缩后**再 sanitize 一次**（压缩可能丢掉某条结果的宿主声明）。
     *
     * `force=true`（400 自愈）是**唯一绕过 `compressContext` 开关**的路径 ——
     * 不发注定 400 的请求优先于省 token（此处只声明语义，行为变更须用户裁决）。
     */
    suspend fun prepare(ctx: TurnContext, systemText: String, force: Boolean = false): List<ChatMessage> {
        val specs = toolSpecsFor(ctx)
        val system = systemMessage(ctx, systemText)
        val body = ctx.state.working().filterNot { it.isEmpty }
        val full = sanitizeForProvider(listOf(system) + body)

        val budget = contextBudgetTokens(ctx.request.endpoint, ctx.policy)
        val toolTokens = TokenEstimator.estimateToolSpecs(specs)
        val estimated = estimatePrompt(ctx, full, toolTokens)
        observePrefix(ctx, systemText, full, specs, estimated)
        if (!force && !ctx.policy.compressContext) {
            // 压缩总开关（`AgentPolicy.compressContext`，默认 true）。W6 已把设置页开关
            // → SettingsRepository → AppContainer → AgentPolicy 全链接线（台账 W6-01
            // 已 CLOSED），不再是「声明了没消费者」。关掉后本行日志是唯一可见证据，别删：
            // 没有它，压缩静默跳过只能靠账单猜（账单不会变，只是每次请求都超窗）。
            AgentLogStore.info("compress=disabled_by_policy prompt=" + estimated + " budget=" + budget)
            return full
        }
        if (!force && estimated <= budget) return full

        // 工具声明也占窗口，而压缩器只看 messages ⇒ 先把工具那一段从预算里扣掉，
        // 否则「工具面几千 token」时压缩器会以为还很宽松、一条都不丢（假压缩）。
        val messageBudget = (budget - toolTokens).coerceAtLeast(1)
        // W54 · P0-2：与 `PreStepBudget` 共用同一字符 cap（只按 token 压缩会「压完仍熔断」）。
        val charCap = promptCharCap(ctx.request.endpoint, ctx.policy, ctx.state.measuredCharsPerToken)
        // W93：400 已证明估算偏乐观 ⇒ 相对**这份请求的实际大小**砍 0.6（相对预算砍在低估时一条都丢不掉）。
        val forcedBudget = (minOf(messageBudget, estimated) * FORCED_COMPRESS_TARGET_RATIO).toInt().coerceAtLeast(1)
        // W95（外审 P1-2）/ W96（报告①P1-1 订正）：两个消费者的 char 口径相反，必须拆两个量各走各的——
        // `ContextCompressor.compress(charBudget)` 是**整请求口径**：overChars 对含 system 的 messages
        // 求 promptChars，targetChars 还有 `systemChars + newestChars` 的 floor ⇒ 标尺就是 0.6×含 system 的 full；
        // `HardBudgetShrinker.shrinkToCharCap(cap)` 是**body 口径**（keptBody 不含 system）⇒ 从同一份额里
        // 再减 systemChars 才是留给工作副本的那一份。早先两者共用一个减了 system 的 forcedCap：
        // 对 shrinker 对，对 compress 则双扣偏紧（char 维退化，但 floor 兜底、token 维照常收敛，并非恒放弃）。
        val systemChars = HardBudgetShrinker.promptChars(listOf(system))
        val compressCharCap = (minOf(charCap, HardBudgetShrinker.promptChars(full)) * FORCED_COMPRESS_TARGET_RATIO)
            .toInt().coerceAtLeast(1)
        val shrinkCharCap = (compressCharCap - systemChars).coerceAtLeast(1)
        val compressed = activeCompressor(ctx).compress(listOf(system) + body, if (force) forcedBudget else messageBudget, if (force) compressCharCap else charCap)
        val keptBody = compressed.filter { it.role != Role.SYSTEM }
        if (keptBody.size >= body.size) {
            // 无损放弃：压缩器没能安全丢掉任何一条 ⇒ 不改写历史（见类头最后一段）。
            // 措辞必须**可机读**（`compress_skipped=not_compressible`）：旧文案
            // `context over budget but not compressible` 在 W5 排障时被误读成「没有压缩逻辑」，
            // 而它其实正是「压缩跑了、但没有可丢的东西」这条结论本身。
            // W9-08 缺口 B：force 时换维度再试一次 —— 一条不删，只把最旧的工具结果正文换占位
            // （`HardBudgetShrinker`；「单轮 + 一大批工具」是 400 最常见形态，`shrunk > 0` 才算真动作）。
            if (force) {
                val shrunk = HardBudgetShrinker.shrinkToCharCap(keptBody, shrinkCharCap)
                if (shrunk.shrunk > 0) {
                    ctx.state.replaceWorking(shrunk.messages)
                    ctx.state.invalidatePromptAnchor()
                    AgentLogStore.warn("overflow_shrink_inplace messages=" + body.size + " shrunk=" + shrunk.shrunk + " chars=" + shrunk.chars + " cap=" + shrinkCharCap)
                    return sanitizeForProvider(listOf(system) + shrunk.messages)
                }
            }
            AgentLogStore.warn("compress_skipped=not_compressible prompt=" + estimated + " budget=" + budget + " messages=" + body.size)
            return full
        }
        ctx.state.replaceWorking(keptBody)
        // 压缩改写了历史前半段 ⇒ 估算锚点（上次真值 + 其后增量）的下标失去意义。
        // 不置 0 会把「压缩后重排的整段历史」当成增量，估算暴涨到误熔断。
        ctx.state.invalidatePromptAnchor()
        AgentLogStore.info(
            "context compressed before round " + ctx.state.round + ": " + body.size + " -> " +
                keptBody.size + " messages (estimated " + estimated + " > budget " + budget + ")"
        )
        if (force) AgentLogStore.warn("overflow_forced_compress messages=" + body.size + "->" + keptBody.size + " target=" + forcedBudget)
        val keptFull = sanitizeForProvider(listOf(system) + keptBody)
        // 压缩本身就是一次前缀失效事件：立刻用**压缩后**的指纹覆盖账本，
        // 否则下一轮会把「压缩造成的变化」记成「这一轮的新变化」（判据 A5）。
        observePrefix(ctx, systemText, keptFull, specs, estimated = 0, logInfo = false)
        return keptFull
    }

    /**
     * run 内工具面快照。
     *
     * 三条约束：
     *  - **只在 runId 变化时取一次**：run 中途 `unregister` / `register` / MCP 动态注册
     *    都不改变本次 run 的指纹（判据 A4）。理由与 `RunState.systemText` 同源：
     *    前缀一旦在中段增删，从该位置起整段 `body.tools` 重排 ⇒ prompt cache 全失效。
     *  - 取到的是 `ToolSpec` 不可变列表，不是注册中心的活视图。
     *  - 新 run 重置 [lastFingerprint]：跨 run 比指纹没有意义（历史已被 UI 气泡重建，
     *    内容只能做到语义等价，不能逐字节）。
     */
    fun toolSpecsFor(ctx: TurnContext): List<ToolSpec> {
        val runId = ctx.state.runId
        if (snapshotRunId != runId) {
            snapshotRunId = runId
            toolSpecsSnapshot = ctx.allowedSpecs()
            lastFingerprint = null
            // 新 run 换新的摘要器：旧 run 的 `LlmEngine` 引用不该被带过来（同 run 同引擎）。
            layeredForRun = null
        }
        return toolSpecsSnapshot
    }

    /**
     * 本轮请求的 token 估算：**上次真值 + 其后新增部分的估算**（W6 / T5）。
     *
     * ```
     * estimated = state.lastReportedPrompt + estimate(full.drop(state.lastReportedAtMessageCount))
     *             + toolTokens
     * ```
     *
     * ## 它修的是什么，以及它**修不了**什么（必须一起读）
     *
     * 修的是**静态部分**：历史里那一大段已经被 provider 数过一次（真值），之后每轮不再
     * 用启发式重复估它 —— 否则启发式的偏差会随轮次累积。
     *
     * **修不了** W5-01 那次事故：本例的增量本身就是被低估的那一段（工具结果正文，
     * 估算按 4 字符/token、实测 ≈2）⇒ 锚点对「本轮新增的工具结果」**一次都拦不住**。
     * 真正的兜底是字符量纲（`PreStepBudget` + `AgentPolicy.hardCharsPerToken`）。
     * 看到这段就以为「估算器已经准了」是下一个 agent 最容易犯的错。
     *
     * ## 锚点失效的三条路径
     *
     * 1. 压缩改写了历史（`invalidatePromptAnchor`）；
     * 2. `lastReportedAtMessageCount` 超过本轮请求条数（sanitize 合并 / 补丁改写了条数）；
     * 3. provider 从未回报过 usage（`lastReportedPrompt == 0`）。
     *
     * 三条都回落成「整条请求全量估算」，即 W5 之前的语义 —— **宁可退回旧行为，也不要
     * 用一个错位的锚点算出一个小得多的数**（那会把「该压缩」判成「不用压」）。
     */
    private fun estimatePrompt(ctx: TurnContext, full: List<ChatMessage>, toolTokens: Int): Int {
        val anchor = ctx.state.lastReportedPrompt
        val anchorAt = ctx.state.lastReportedAtMessageCount
        val base = if (anchor > 0 && anchorAt in 0..full.size) {
            anchor + TokenEstimator.estimateMessages(full.drop(anchorAt))
        } else {
            TokenEstimator.estimateMessages(full)
        }
        return base + toolTokens
    }

    /**
     * 算本轮指纹、记一行账，并在变化时补一条 WARN。
     *
     * `logInfo=false`（压缩后刷新）时只记 WARN —— **每请求一行账**的纪律（W98 合并：
     * 原 `observeCompressedPrefix` 是本方法的真子集，合并腾行守 400 上限）。
     *
     * @param full 已 sanitize 的整条请求（`full[0]` 是本轮的 system）。
     */
    private fun observePrefix(
        ctx: TurnContext,
        systemText: String,
        full: List<ChatMessage>,
        specs: List<ToolSpec>,
        estimated: Int,
        logInfo: Boolean = true,
    ) {
        val fingerprint = fingerprintFor(ctx, systemText, full, specs)
        val changed = fingerprint.changedLabel(lastFingerprint)
        // W114·D2：run 内非 HISTORY 段变化 = 前缀字节被改写（prompt cache 不变量破坏）⇒ 必红：
        // 显式异常，由 `AgentRunner.executeLoop` 转为固定 evidenceTag 的 Failed 事件，不再只打日志。
        if (fingerprint.changedFrom(lastFingerprint).any { it != PrefixSegmentKind.HISTORY }) throw PrefixDriftException(changed)
        if (changed != "none") warnPrefixChanged(ctx, changed, fingerprint, if (logInfo) "request" else "compress")
        lastFingerprint = fingerprint
        if (!logInfo) return
        AgentLogStore.info(
            "prefix fp=" + fingerprint.combined.take(FP_LOG_CHARS) +
                " changed=" + changed +
                " prompt=" + estimated +
                " cached=" + cachedLabel(ctx)
        )
    }

    /**
     * 把四段折成指纹。
     *
     * - `SYSTEM` 段用**真正上线的** `systemText`（`TurnLoop` 每 run 缓存一份），不是重渲染；
     * - `SKILLS` 段从 [AgentPromptComposer.sectionsTyped] 取（它物理上也在 system 里，
     *   单列只为让「技能变了」在账里可分辨 —— 技能变化会同时命中 SYSTEM 与 SKILLS）；
     * - `TOOLS_SCHEMA` 段来自 run 内快照；
     * - `HISTORY` 段只取头部 K 条（`full.drop(1)` = 去掉 system 的线上 body），
     *   取尾部会让每次正常追加都报「前缀变了」（见 `fingerprintOf` 的 KDoc）。
     */
    private fun fingerprintFor(
        ctx: TurnContext,
        systemText: String,
        full: List<ChatMessage>,
        specs: List<ToolSpec>,
    ): PrefixFingerprint {
        val typed = AgentPromptComposer.sectionsTyped(ctx.request, specs)
        val skills = typed.filter { it.kind == PrefixSegmentKind.SKILLS }.joinToString("\n\n") { it.text }
        return fingerprintOf(
            listOf(
                systemSegment(systemText),
                skillsSegment(skills),
                toolSchemaSegment(specs),
                historySegment(full.drop(1)),
            )
        )
    }

    private fun warnPrefixChanged(
        ctx: TurnContext,
        changed: String,
        fingerprint: PrefixFingerprint,
        cause: String,
    ) {
        AgentLogStore.warn(
            "prefix changed segments=" + changed +
                " fp=" + fingerprint.combined.take(FP_LOG_CHARS) +
                " round=" + ctx.state.round +
                " cause=" + cause
        )
    }

    /**
     * `cached=` 字段。⚠️ 口径是**本 run 累计**命中量，不是本请求（本请求真值在
     * `GenerationRound` 的 `Usage` 分支），HIT/MISS 值必须带 `(cumulative)` 后缀。
     * 四态：`n/a-usage`（截至上一条请求无真实 usage）/ `n/a-fields`（报了 usage 无缓存字段）/
     * `HIT` / `MISS`；**「未上报」≠「0 命中」**，不许合并成裸 `n/a`（design §2.4）。
     * `usageObserved` 读 run 级持久标志 [RunState.usageEverObserved]，不拿累计 token 反推、
     * 也不读每轮 `beginRound` 重置的本轮标志（那条生产路径恒退化为 `n/a-usage`）。
     * `n/a-fields` 只表示整个 run 未收到过缓存字段；「本轮」四态由 UI 路径独立表达。
     */
    private fun cachedLabel(ctx: TurnContext): String = when (
        promptCacheStatus(
            ctx.state.cachedPromptTokens,
            usageObserved = ctx.state.usageEverObserved,
        )
    ) {
        PromptCacheStatus.USAGE_NOT_OBSERVED -> "n/a-usage"
        PromptCacheStatus.CACHE_FIELDS_NOT_REPORTED -> "n/a-fields"
        // W42：值是本 run 累计命中量（见上 KDoc ⚠️ 段），标签必须自带口径，防止被读成
        // 「上一条请求命中了这么多」。删 `(cumulative)` 改回裸数字 ⇒ P0-2 用例必红。
        PromptCacheStatus.HIT, PromptCacheStatus.MISS ->
            ctx.state.cachedPromptTokens.toString() + "(cumulative)"
    }

    /**
     * system 消息：**id 用 `sys:<runId>` 稳定派生**，每轮复用同一个 id。
     *
     * 不是性能优化：id 抖动会让这段前缀的字节变化 ⇒ prompt cache 失效
     * （`00-brief.md` A8）。同一个 run 内 system 文本本身也必须字节稳定，
     * 由 `TurnLoop.systemTextFor` 的缓存保证。
     */
    private fun systemMessage(ctx: TurnContext, systemText: String): ChatMessage =
        ChatMessage(id = "sys:" + ctx.state.runId, role = Role.SYSTEM, text = systemText)

    private companion object {
        /** 账行里展示的指纹长度（前 8 位即可人工比对，全量 12 位在日志里太占宽）。 */
        const val FP_LOG_CHARS = 8
    }
}

/** run 内非 HISTORY 前缀段变化（前缀字节被改写）；必红判据见 `ContextBudgetTest` 的 drift 用例。 */
class PrefixDriftException(changed: String) : IllegalStateException("prefix drift within run: " + changed)
