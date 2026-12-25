package com.rickeal.liquidharness.core.agent.log

import com.rickeal.liquidharness.core.model.SecretRedactor

/**
 * 进程内诊断日志的**环形缓冲**（本仓的「黑匣子」）。
 *
 * ## 为什么需要它
 *
 * 验证通道只有「编译 + 单测 + 一台真机」：编译只能证明能编译，证明不了行为对。
 * 真机上出问题时（工具结果被丢弃、半截回答落库、重试后重复输出……）这些是**静默缺陷** ——
 * 不崩不报错，只是结果错，用户不会去抓 logcat。把关键决策点留在进程内，
 * 至少能在出事后回看「刚才发生了什么」。
 *
 * ## 设计取舍
 *
 * - **绝不无限增长**：容量固定 [DEFAULT_CAPACITY] 条，写满丢最旧（端侧内存不允许扩容）。
 * - **不落盘**：日志不进会话 JSON、不写文件；杀进程即清空。代价是重启后现场丢失，
 *   换来的是会话文件不被撑大。落盘由 `core-data` 的 `AgentLogFileStore` 负责（W2）。
 * - **进程级单例**：写入方（内核 / 引擎）与读取方（设置页）横跨多个模块，
 *   走单例不需要任何 DI 装配。
 * - **线程安全**：run 跑在 Default/IO 线程，UI 在主线程读，全部经同一把锁。
 *
 * ## 脱敏（这是本类唯一不能省的部分）
 *
 * 正则**复用 `core-model` 的 [SecretRedactor]**，不在这里写第二份。两份正则的结局是
 * 「改一处漏一处」，而漏的那一处正好是上屏路径 —— 上屏风险 > 落盘风险
 * （会进截图与 bug report，`AGENTS.md` §六）。
 *
 * 与旧仓 `AgentLogStore`（core-model，214 行）的差别：旧仓自带 `secretPattern` 正则，
 * 新仓把它移到 [SecretRedactor]（8 类扩容 + `redactHeaders` / `redactUrl`），
 * 本类只负责「出口先脱敏再截断」。
 */
object AgentLogStore {

    /** 环形缓冲容量上限。超出后丢弃最旧的一条。 */
    const val DEFAULT_CAPACITY: Int = 200

    /**
     * 单条消息保留上限：防止把整段模型输出 / 工具输出塞进日志导致内存膨胀。
     *
     * 它同时是「崩溃现场单行预算」的口径（`core-data` 的崩溃留痕按它反推），
     * 所以**不要**在别处再写一个数字。
     */
    const val MAX_MESSAGE_CHARS: Int = 400

    private val lock = Any()

    // 用 kotlin.collections.ArrayDeque：带初始容量的主构造器是 internal（跨模块不可见），
    // 所以只能无参构造；容量上限由 DEFAULT_CAPACITY 在写入处强制。
    private val buffer = ArrayDeque<Entry>()

    /**
     * 落盘镜像（W44，W12-02 出口判据「设备侧探针按四态落盘」）。
     *
     * 本类刻意**不落盘**（KDoc 上方「不落盘」段），落盘由 `core-data` 的
     * `AgentLogFileStore` 负责；但 `:core-kernel` 不能依赖 `:core-data`（模块边界），
     * 所以这里只开一个**端口**：由 `:app` 在进程启动时把「环形缓冲 → 文件」的镜像装上。
     *
     * 为什么端口放在这里而不是让调用方自己双写：`cached=` 四态探针、压缩账、熔断账的
     * 写点分散在多个模块，双写要求每个写点都知道落盘存在 —— 改一处漏一处。端口放在
     * 单一出口 [record] 上，新增日志点自动获得落盘，不需要逐个接线。
     *
     * 契约：
     * - sink 在**锁外**调用（落盘是 IO，不得持锁）；
     * - sink 抛异常**不影响**缓冲写入与调用方（日志失败不得让 run 失败）；
     * - sink 收到的是**已脱敏**的文本（与缓冲同一份，不重新拼）；
     * - `null` = 卸下镜像（单测与诊断页可清）。
     */
    private var fileSink: ((Level, String) -> Unit)? = null

    /** 安装 / 卸下落盘镜像（`null` 卸载）。进程级单例，后装覆盖先装。 */
    fun installFileSink(sink: ((Level, String) -> Unit)?) {
        synchronized(lock) { fileSink = sink }
    }

    fun info(message: String) = record(Level.INFO, message)

    fun warn(message: String) = record(Level.WARN, message)

    fun error(message: String) = record(Level.ERROR, message)

    fun record(level: Level, message: String) {
        val sanitized = sanitize(message)
        val entry = Entry(level = level, message = sanitized, atMillis = System.currentTimeMillis())
        val sink: ((Level, String) -> Unit)?
        synchronized(lock) {
            // 满缓冲且没有可牺牲的 INFO ⇒ 这条 INFO 自己就是最不重要的一条，直接不写。
            // 不这么做的后果：一条 INFO 会挤掉一条 WARN/ERROR，而诊断页恰恰只需要那几条。
            val keptInRing = buffer.size < DEFAULT_CAPACITY || dropOneFor(entry)
            if (keptInRing) buffer.addLast(entry)
            sink = fileSink
        }
        // 落盘与环形缓冲的容量口径**分开**：环形缓冲丢的是「内存里最不重要的一条」，
        // 不代表这条日志不值得查（`cached=` 探针恰恰是 INFO）。文件侧有自己的
        // 「256KB × 3」轮转上限，不靠环形缓冲的驱逐来控量。
        if (sink != null) {
            try {
                sink(level, sanitized)
            } catch (t: Throwable) {
                // 日志落盘失败不改变主流程语义（与 AgentLogFileStore 内部同一契约）。
                // 这里不能吞 CancellationException 的问题不存在：本函数是同步出口，
                // 无挂起点；sink 实现（app 侧）只做 trySend，不做阻塞 IO。
            }
        }
    }

    /**
     * 缓冲满时腾一个位置（调用方必须持有 [lock]）。
     *
     * @return true = 已腾出位置，可以写入 [incoming]；false = 腾不出，[incoming] 应被丢弃。
     *
     * ## 为什么不是一律丢最旧
     *
     * 工具调用、上下文压缩都会写 INFO，200 条缓冲很快被 INFO 填满；若一律丢最旧，
     * **崩溃前刚发生的 WARN/ERROR 会被 INFO 挤掉** —— 恰恰是用户来诊断页最该看到的那几条没了。
     *
     * ## 三档优先级（与类 KDoc 的承诺一致）
     *
     * 1. 缓冲里有 INFO ⇒ 丢**最旧的一条 INFO**（任何级别的新条目都走这条）；
     * 2. 缓冲里全是 WARN/ERROR，新来的是 WARN/ERROR ⇒ 退化成丢最旧一条（确实一直在报错）；
     * 3. 缓冲里全是 WARN/ERROR，新来的是 INFO ⇒ **丢弃这条 INFO**，不动既有条目。
     *
     * ⚠️ 第 3 档是 W2.6 补的：原实现的 INFO 分支无条件 `removeFirst()`，把「优先丢 INFO」
     * 实现成了「INFO 优先挤掉别人」，与 KDoc 相反，且会顶掉熔断/压缩等关键证据。
     * 单测 `AgentLogStoreTest` 的 `infoDoesNotEvictWarnOrError` 钉住这一档。
     *
     * ## W178 性能：`removeAt` 取代全量重建
     *
     * 满缓冲后**每条**日志都走本函数（写路径热点：每轮 hard_budget 一行 + 探针 +
     * 压缩账 + 审批 bypass + summary cache 账）。旧实现 victim 命中时
     * 「ArrayList(199) 分配 → 复制 199 条 → clear → addAll 199 条」= 每条日志 2 次全量
     * 分配 + ~600 次元素操作；`ArrayDeque.removeAt(victim)` 内部单次 arraycopy 移动、
     * 零分配，语义逐位等价（删 victim 下标、其余保持原序）。victim 扫描不变。
     */
    private fun dropOneFor(incoming: Entry): Boolean {
        var victim = -1
        for (i in buffer.indices) {
            if (buffer[i].level == Level.INFO) {
                victim = i
                break
            }
        }
        if (victim < 0) {
            if (incoming.level == Level.INFO) return false
            buffer.removeFirst()
            return true
        }
        buffer.removeAt(victim)
        return true
    }

    /** 按时间**正序**（最旧 → 最新）返回最近 [limit] 条。`limit <= 0` 返回空。 */
    fun recent(limit: Int = DEFAULT_CAPACITY): List<Entry> {
        if (limit <= 0) return emptyList()
        return synchronized(lock) {
            if (buffer.isEmpty()) emptyList() else buffer.drop((buffer.size - limit).coerceAtLeast(0))
        }
    }

    /** 当前已保留条数（上限 [DEFAULT_CAPACITY]）。 */
    fun size(): Int = synchronized(lock) { buffer.size }

    /** 清空（供诊断页 / 单测使用）。 */
    fun clear() = synchronized(lock) { buffer.clear() }

    /**
     * 给**要显示给用户看**的文本做脱敏 + 截断 —— 与进日志的是同一套规则。
     *
     * 为什么必须单独开一个入口：上屏的文本和进日志的文本风险等级不同。日志留在设备
     * 私有目录，上屏文案会进截图、录屏、用户发来的 bug report —— 相当于主动外发。
     *
     * 这个方法是**纯函数**：不写缓冲，可以在任意线程调。
     */
    fun sanitizeUserFacing(raw: String): String = sanitize(raw)

    /** 脱敏 + 代理对安全截断。两条都是为了「日志本身不能变成新的内存 / 安全风险」。 */
    private fun sanitize(raw: String): String {
        val redacted = SecretRedactor.redact(raw)
        return if (redacted.length > MAX_MESSAGE_CHARS) {
            truncateSafe(redacted, MAX_MESSAGE_CHARS) + "..."
        } else {
            redacted
        }
    }

    /**
     * 代理对安全截断：绝不在一个 surrogate pair 中间切开。
     *
     * 切开一个 emoji / 生僻字（U+1F600 之类）会得到孤立代理项，落进日志与诊断面板
     * 就是 U+FFFD 乱码 —— 而乱码本身会让人误判「日志编码坏了」。
     *
     * ⚠️ `core-model` 若日后提供 `TruncateSafe`，本函数应改为复用它（同「正则不写两份」
     * 的理由）。当前 `core-model` 尚未提供，故就近实现，不外泄。
     */
    private fun truncateSafe(text: String, maxChars: Int): String {
        if (text.length <= maxChars) return text
        var end = maxChars
        if (end > 0 && Character.isHighSurrogate(text[end - 1])) end -= 1
        return text.substring(0, end)
    }

    /** 日志级别。刻意只有三档：再细的分级在 200 条缓冲里没有意义。 */
    enum class Level { INFO, WARN, ERROR }

    /** 一条日志。不可变。 */
    data class Entry(
        val level: Level,
        val message: String,
        val atMillis: Long,
    )
}
