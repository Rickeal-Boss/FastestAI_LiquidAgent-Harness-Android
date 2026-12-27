package com.rickeal.liquidharness.core.agent.journal

import kotlinx.coroutines.CancellationException

/**
 * journal v1（R5 / W61）：一次 run 的**事件溯源最小集**。
 *
 * ## 为什么只记 run 边界，不记每一轮
 *
 * 恢复判据只需要回答一个问题：**进程被杀时，是否存在一个 `run_started` 没有对应的
 * `run_settled`**。`round` / `tool` 是诊断信息，不是恢复判据的必要条件 —— 把它们塞进
 * 最小集只会扩大落盘面与隐私面（工具名可以固定，轮次是数字，但每一条都是一次 IO）。
 * 工具执行次数由 [com.rickeal.liquidharness.core.agent.loop.RunState.executedToolCount]
 * 在 settled 行以 `tools=N` 一次性带出，既不丢信息也不增加写点。
 *
 * ## 落盘是端口，不是依赖
 *
 * `:core-agent` 不得依赖 `:core-data`（G6 硬边），所以本类只持有 `sink: (String) -> Unit`
 * 端口；真正的落盘由 `:core-data` 的 `FileRunJournalStore` 在 `:app` 装配时注入。
 * `sink == null`（单测 / 无宿主）时 journal **只活在内存在环形缓冲里**，零 IO。
 *
 * ## 三条纪律
 *
 * 1. **固定形态、不含用户内容**：每行都是 `kind key=value ... at=<millis>`，`value` 只可能是
 *   数字 / 枚举 / uuid / 固定工具名，不含 prompt、工具参数、模型输出。这样落盘行天然
 *   满足脱敏门禁，不需要事后过滤。
 * 2. **写盘失败不改变主流程**：`sink` 抛异常被吞，与 `AgentLogStore` 的镜像出口同一契约。
 * 3. **有界**：环形缓冲 [capacity] 条，写满丢最旧。落盘文件侧另有轮转上限（core-data 侧）。
 */
class AgentRunJournal(
    private val capacity: Int = DEFAULT_CAPACITY,
    private val sink: ((String) -> Unit)? = null,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    private val lock = Any()
    private val buffer = ArrayDeque<String>()

    /** 最近一条已记录的 `run_started` 的 runId（相邻去重判据，见 [runStarted]）。 */
    private var lastStartedRunId: String? = null

    /**
     * run 开始。判据起点：`run_started` 出现即进入「未结算」集合。
     *
     * [rev] = 开 run 时租下的 `ToolRegistry.revision`（能力视图租约，W114·D4）；
     * [mode] = 本次 run 的会话模式名（`ASK` / `PLAN` / `AGENT`，W123）。工具面按模式收窄
     * （`AgentMode.allows`），真机排障时「模型不调写工具」第一件要核对的就是它 ——
     * B7 三次 `tools=0` 因 journal 不带模式而无法排除「非 AGENT 模式」假设，教训入字段。
     * 本类只把它固定进行形态，不解释语义。
     *
     * @return false = 同 runId 的**相邻重复** `run_started` 被忽略（上一条已记录事件就是
     * 同 runId 的 run_started）—— operation identity 幂等，重复调用不产生第二条未结算记录；
     * true = 已记录。[runSettled] 会重置判据：settled 之后的同 runId started 不是相邻重复。
     */
    fun runStarted(runId: String, inputChars: Int, rev: Int, mode: String): Boolean {
        synchronized(lock) {
            if (lastStartedRunId == runId) return false
            lastStartedRunId = runId
        }
        record("run_started", "runId=$runId inputChars=$inputChars rev=$rev mode=$mode")
        return true
    }

    /**
     * run 结算。判据终点：`run_settled` 出现即从「未结算」集合移除。
     *
     * 恢复判据只看 settled **是否存在**，不依赖原因枚举；[cancelled] 仅作诊断布尔，
     * [activeMillis] 是 [FreezeClock] 扣除设备冻结后的活跃时长（不是裸墙钟），
     * [tools] 是本 run 已执行工具数。全部是数字 / 布尔，无自由文本。
     */
    fun runSettled(runId: String, activeMillis: Long, tools: Int, cancelled: Boolean, frozenMillis: Long = 0L) {
        synchronized(lock) { lastStartedRunId = null }
        record("run_settled", "runId=$runId activeMs=$activeMillis frozenMs=$frozenMillis tools=$tools cancelled=$cancelled")
    }

    /**
     * W192 · M-2：恢复卡「继续」补标记。事实是「上次运行被中断、用户选择继续」——
     * 不伪造 0ms / 正常完成的统计：`cancelled=true` 且带固定枚举 `recovered=true`。
     */
    fun runRecovered(runId: String) {
        synchronized(lock) { lastStartedRunId = null }
        record("run_settled", "runId=$runId activeMs=0 frozenMs=0 tools=0 cancelled=true recovered=true")
    }

    /**
     * 找一个**未结算**的 run（有 `run_started` 无 `run_settled`），返回最新的一条。
     *
     * 「最新」按事件顺序反查：进程被杀前的最后一次 run 才是需要恢复的那次；更早的
     * 未结算 run 若存在，说明上一次恢复也没结算 —— 仍以最新为准，避免把用户带回
     * 一个更旧的现场。
     *
     * @return runId；无未结算 run 时 `null`。
     */
    fun findUnsettled(): String? = synchronized(lock) { findUnsettledIn(buffer.toList()) }

    /** 最近 [limit] 条事件（最旧 → 最新），供诊断页与真机取证读取；`limit<=0` 返回空。 */
    fun recent(limit: Int = DEFAULT_CAPACITY): List<String> = synchronized(lock) {
        if (limit <= 0 || buffer.isEmpty()) emptyList() else buffer.drop((buffer.size - limit).coerceAtLeast(0))
    }

    /** 当前保留条数（上限 [capacity]）。 */
    fun size(): Int = synchronized(lock) { buffer.size }

    /**
     * 清空（供「丢弃恢复卡」与单测使用）。清空即放弃所有未结算 run。
     * W115（外审 EXT-D §四）：**去重记忆与缓冲同生命周期**——[lastStartedRunId] 一并重置。
     * 当前生产不可达（runId 每 run 随机），但若将来 runId 改为确定性派生或 [RunState] 被复用，
     * 不重置会让 `discard()` 后首次 `runStarted` 被静默忽略且不落盘。
     */
    fun clear() = synchronized(lock) {
        buffer.clear()
        lastStartedRunId = null
    }

    private fun record(kind: String, detail: String) {
        val line = "$kind $detail at=${nowMillis()}"
        synchronized(lock) {
            if (buffer.size >= capacity) buffer.removeFirst()
            buffer.addLast(line)
        }
        if (sink != null) {
            try {
                sink(line)
            } catch (c: CancellationException) {
                // CE 原样上抛（`AGENTS.md` §五.4）：sink 是**同步阻塞 IO**（:app 侧
                // FileRunJournalStore.append），取消可能发生在写盘中途；吞掉会让 Job
                // 从 cancelled 变 completed —— 与 W54 修掉的 10 处 `catch(Throwable)` 同型。
                throw c
            } catch (_: Throwable) {
                // 落盘失败不改变主流程（与 AgentLogStore.installFileSink 同契约）。
            }
        }
    }

    companion object {
        const val DEFAULT_CAPACITY: Int = 200

        /** 从 `key=value` 行里取一个 ASCII 值；不存在或含空白返回 null。 */
        fun field(line: String, key: String): String? {
            val needle = "$key="
            val at = line.indexOf(needle)
            if (at < 0) return null
            val start = at + needle.length
            var end = start
            while (end < line.length && line[end] != ' ') end++
            if (end == start) return null
            val value = line.substring(start, end)
            return if (value.any { it.isWhitespace() }) null else value
        }

        /**
         * 合流切分点：`run_started ` / `run_settled ` 前缀处的**零宽** lookahead。
         * 带尾空格匹配，避免误切 `runId=` 里的 `run_`；`split` 首段会得空串，调用方跳过。
         */
        private val CONFLAT_SPLIT = Regex("(?=run_(?:started|settled) )")

        /**
         * 从任意行集合（内存 buffer / 落盘文件）找最新未结算 runId，返回后按事件顺序反查。
         *
         * 落盘 `appendText` 非原子：截断行吃掉 `\n` 时，下一条会接在同一物理行（合流）。
         * 本机按 [CONFLAT_SPLIT] 把每行再切成 `run_(started|settled) ` 段，**每段 trim**
         * 后走 [wellFormed] 再进 started/settled 配对：
         * - 同 runId 的 settled 消除对应 started（不弹，符合事实）；
         * - 不同 runId 的 settled 不消除前一条 started（仍弹，方向 fail-safe）；
         * - 合流不再整行丢弃，前一条完整 started 不再被吞（W65 P0-2）。
         *
         * 🔴 每段必须 `.trim()`：合流缺 `\n` 时前段尾部残留空格，`wellFormed` 的
         * `tail.all { isDigit }` 会因空格判 false ⇒ 不 trim 则「A started + 空格 +
         * B settled」漏弹前一条 A。切分/裸遍历的对照见 W65 JVM 断言。
         *
         * 内存 buffer 侧不产生合流，但与落盘侧共用本纯函数 = 消掉双侧判据漂移（P3-1）。
         *
         * @return 最新未结算 runId；无未结算 run 时 `null`（空命中不代表「已恢复」）。
         */
        fun findUnsettledIn(lines: List<String>): String? {
            val settled = HashSet<String>()
            val started = ArrayList<String>()
            for (line in lines) {
                for (raw in CONFLAT_SPLIT.split(line)) {
                    val seg = raw.trim()
                    if (seg.isEmpty()) continue
                    if (wellFormed(seg, "run_settled")) {
                        field(seg, "runId")?.let { settled.add(it) }
                    }
                    if (wellFormed(seg, "run_started")) {
                        field(seg, "runId")?.let { started.add(it) }
                    }
                }
            }
            for (id in started.asReversed()) if (id !in settled) return id
            return null
        }

        /**
         * 行形态完整判定：kind 前缀 + **runId 形态**（32 位小写 hex）+ 结尾 `at=<纯数字>`
         * + **单 ` at=` 尾巴**（W64 合流形态约束）。
         *
         * 内存 buffer 的行恒为完整行，判据真正的用武之地是**落盘**侧（`RunRecoveryStore`）：
         * 非原子的 `appendText` 会在文件尾留截断行，旧写法只判 `startsWith` ⇒ 截断 runId
         * 直接进恢复卡（P2-2）。落盘侧与内存侧共用 [findUnsettledIn]（其内部逐段调本函数）
         * = 消掉双侧判据漂移（P3-1）。
         *
         * 四条限定（写实，防下一波误当缺陷）：
         * 1. `at=17`（时间戳数字被截断）仍算合格 —— 此时 runId 已完整，行为正确；
         * 2. **合流形态**（截断行吃掉 `\n`、下一次 append 接在同一物理行）：W63 旧判据
         *    `field("runId")` 读第一个 `runId=`（前一条完整 32 hex）、`lastIndexOf(" at=")`
         *    取**后一条**的纯数字尾巴 ⇒ 整行被误判为合格 `run_started`，且该行不以
         *    `run_settled ` 开头 ⇒ **后一条 `run_settled` 彻底丢失**。W64 加「` at=` 只
         *    出现一次」约束后，合流行在 `findUnsettledIn` 侧按 `run_(started|settled) `
         *    前缀切分后逐条判定、前后两条都进配对：同 runId 的 settled 消除对应 started
         *    （不弹，符合事实）、不同 runId 的 settled 不消除前一条 started（仍弹）；
         *    合流不再因「整行不合格」被丢弃，**前一条完整记录不再被吞**（W65 P0-2 修正
         *    W64「少弹」方向翻转）。本函数仍判单段形态、仍对单段返回 False（保回归断言）；
         * 3. 截断尾（如 `cancelled=` 字段被截断）仍按限定 1/4 判废；方向保持 fail-safe
         *    （宁多弹不少弹），但「不弹」必须来自**配对成立**（同 runId 已 settled），
         *    不能来自「整行被丢」——空命中语义不得被误读成恢复已完成；
         * 4. 截断落在 `runId=` 字段内部（旧限定 2 的形态）：併进值里 ⇒ 非 32 位 hex ⇒
         *    判不合格（与合流形态走不同分支，两者都被拦）。
         */
        fun wellFormed(line: String, kind: String): Boolean {
            if (!line.startsWith("$kind ")) return false
            // runId 由 `RunState.runId → Ids.newId()` 生成 = UUID 去横线 ⇒ 恒 32 位小写 hex。
            val id = field(line, "runId") ?: return false
            if (id.length != 32 || id.any { it !in '0'..'9' && it !in 'a'..'f' }) return false
            // W64：` at=` 必须恰好一次。合流行（前一条完整只缺 \n、后一条整行接在
            // at=<digits> 之后）会出现第二个 ` at=` ⇒ 拦下；单行截断（`at=17`）不引入
            // 第二个 ` at=` ⇒ 仍按限定 1 宽容。
            if (line.split(" at=").size - 1 != 1) return false
            val at = line.lastIndexOf(" at=")
            if (at < 0) return false
            val tail = line.substring(at + 4)
            return tail.isNotEmpty() && tail.all { it in '0'..'9' }
        }
    }
}
