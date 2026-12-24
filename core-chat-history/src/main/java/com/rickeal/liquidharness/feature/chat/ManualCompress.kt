package com.rickeal.liquidharness.feature.chat

import com.rickeal.liquidharness.core.agent.context.ContextCompressor
import com.rickeal.liquidharness.core.agent.context.CutPolicy
import com.rickeal.liquidharness.core.agent.context.HardBudgetShrinker
import com.rickeal.liquidharness.core.agent.context.WindowContextCompressor
import com.rickeal.liquidharness.core.agent.policy.DEFAULT_COMPRESS_TARGET_RATIO
import com.rickeal.liquidharness.core.model.ChatMessage
import com.rickeal.liquidharness.core.model.Role
import com.rickeal.liquidharness.core.model.TokenEstimator
import com.rickeal.liquidharness.core.model.safeCutChars
import com.rickeal.liquidharness.core.chat.ChatBubble
import com.rickeal.liquidharness.core.chat.ChatUiState
import com.rickeal.liquidharness.core.chat.SessionCompression

/**
 * 手动压缩：把「气泡映射出的 history」压到预算以内，并给出一个**压缩区**描述。
 *
 * ## 为什么压缩必须在 UI 侧做（这条决定了整个设计的形状）
 *
 * history 真值源是 UI 气泡（`ChatViewModel.send` 的 `bubbles.toHistoryMessages()`）；内核
 * **没有**跨 run 的上下文可压（`RunState` 每 run 新建，`ContextBudget` 是 `GenerationRound`
 * 私有构造参数）。所以压缩产物必须落回气泡侧，否则下一次 run 又从全量气泡重建。
 *
 * ## 压缩形态：保头锚 + 砍中段 + 尾部追加摘要（W10/S3）
 *
 * 「砍头 + 单指针」会让压缩后请求**第一个字节就变**（丢最老段 = 前缀锚）⇒ provider 前缀
 * 缓存整段重建、`cached_tokens` 归 0。本形态三原则（`SessionCompression`）：
 * 1. **头锚保序**：最老 [HEAD_ANCHOR_BUBBLES] 条气泡原样保留（字节稳定 ⇒ 缓存命中延续）；
 * 2. **中段砍掉**：`[droppedFromId..droppedToId]` 不进 history（气泡仍留着给用户读）；
 * 3. **尾部摘要**：被压段物化成一条**机械摘要消息**（零 LLM、ASCII 模板）追加在尾部。
 *
 * ## 不新建算法 / 四条额外职责
 *
 * 算法就是 [WindowContextCompressor]（配置与 `ContextBudget` 默认值同源）。本文件只做：
 * ① 气泡对齐（压缩区吸附到气泡边界）；② 无损校验（保留段必须是输入保序子序列，否则放弃）；
 * ③ 代价可见（返回省下的 token 与被丢条数）；④ 前缀守恒（头锚字节不动）。
 *
 * ## 纯函数
 *
 * 零 IO、零 Android、零 ViewModel 依赖，只有 `suspend`（压缩器端口是 suspend）⇒ 可 JVM
 * 单测断言「丢了几条 / 留下什么 / 头锚有没有被动过」。
 */

/**
 * 头锚气泡数：保留最老的 4 条（两问两答）作为前缀锚。取 4 = `PromptPrefix.HISTORY_HEAD_SIZE`
 * （`renderHistoryHead` 默认读前 4 条消息）：头锚 < 4 时会读到头锚之外的已变动 tail ⇒ HISTORY
 * 段非逐字节稳定、缓存命中窗被截（审查席 R1）；4 气泡 ≥ 4 消息 ⇒ 完整覆盖 k=4 稳定窗。
 */
const val HEAD_ANCHOR_BUBBLES: Int = 4

/** 摘要消息本身的估算 token 预留（保守值：ASCII 模板 + 截断片段）。 */
internal const val SUMMARY_TOKENS_RESERVE: Int = 64

/** 手动压缩 `focus` 注记上限：单行 + 限长，避免用户输入把摘要撑出预算。 */
internal const val MAX_FOCUS_CHARS: Int = 100

data class ManualCompressOutcome(
    /**
     * 压缩区描述。`null` = 没有压缩（无损放弃 / 没有可丢的内容）。
     */
    val compression: SessionCompression?,
    /** 被移出 history 的气泡数（= 分隔卡上的「已压缩 N 条」）。 */
    val droppedBubbles: Int,
    /** 被移出 history 的**消息**数（≥ [droppedBubbles]，一条气泡可映射多条消息）。 */
    val droppedMessages: Int,
    /** 压缩后仍进 history 的消息（顺序与压缩前一致）。放弃时为全量。 */
    val keptMessages: List<ChatMessage>,
    /** 省下的估算 token（压缩前 − 压缩后）。放弃时为 0。 */
    val savingTokens: Int,
    /** ASCII 诊断码：`applied` / [MANUAL_COMPRESS_NOOP]。只进日志与错误码，不上屏。 */
    val reason: String,
) {
    val applied: Boolean get() = compression != null
}

/**
 * 无损放弃的诊断码。
 *
 * 单独成常量而不是内联字符串：`ChatViewModel` 要拿它跟 `errorMessage` 比对来决定上屏
 * 哪句话（与 [NO_ENDPOINT] 同一套做法），两处字面量漂移会让提示永远走「未知错误」分支。
 */
const val MANUAL_COMPRESS_NOOP = "manual compress: nothing to drop"

/**
 * 手动压缩入口。
 *
 * @param bubbles 当前会话的全部气泡（顺序即时间顺序）。
 * @param budgetTokens 软预算（`contextBudgetTokens` 的返回值）。**不是**硬窗口：
 *   压到软预算以下意味着下一次请求不会立刻再次触发自动压缩。
 * @param charBudget 字符维压缩目标（`hardCharCap × DEFAULT_COMPRESS_TARGET_RATIO`，见 BudgetFormula）。W54 起与 token
 *   预算**同时**生效：只按 token 落刀会让「压缩成功」与「下一轮仍熔断」同时成立。
 * @param systemText 本轮 system 段文本。**只用于扣预算，绝不参与压缩**：它不在 history 里
 *   （`ContextBudget` 每轮临时拼在最前），把它喂进压缩器等于改写前缀 —— 那是比
 *   「丢几条历史」贵得多的代价。传 `null` 表示调用方拿不到（本仓 `ChatViewModel` 就是
 *   这种情况：system 由内核 `TurnLoop` 每 run 组合，UI 侧复制一份就是第二个真值源）。
 * @param focus W100/批D：`/compact [focus]` 的可选重点。**只作为摘要尾部一行注记**，
 *   不改变压缩算法与切点（摘要仍是零 LLM 机械模板）：它给模型一个「这段历史为什么被压、
 *   接下来该关注什么」的提示，而不是让模型重新总结。空串 = 不加这行。
 * @param compressor 压缩器端口。默认值 = 现役配置，测试可注入。
 */
suspend fun compressBubbles(
    bubbles: List<ChatBubble>,
    budgetTokens: Int,
    systemText: String? = null,
    charBudget: Int = Int.MAX_VALUE,
    focus: String = "",
    compressor: ContextCompressor = manualCompressor(),
): ManualCompressOutcome {
    val perBubble = bubbles.map { bubble -> bubble to bubble.toHistoryMessages() }
    val all = perBubble.flatMap { it.second }
    val untouched = ManualCompressOutcome(null, 0, 0, all, 0, MANUAL_COMPRESS_NOOP)
    if (all.size < 2 || bubbles.size <= HEAD_ANCHOR_BUBBLES + 1) return untouched

    // 头锚：最老 HEAD_ANCHOR_BUBBLES 条气泡原样保留（字节不动 ⇒ 缓存前缀命中延续）。
    val head = perBubble.take(HEAD_ANCHOR_BUBBLES)
    val candidates = perBubble.drop(HEAD_ANCHOR_BUBBLES)
    val candidateAll = candidates.flatMap { it.second }
    if (candidateAll.size < 2) return untouched

    val historyBudget = (budgetTokens - systemTokens(systemText)).coerceAtLeast(1)
    val headTokens = TokenEstimator.estimateMessages(head.flatMap { it.second })
    val candidatesBudget = (historyBudget - headTokens - SUMMARY_TOKENS_RESERVE).coerceAtLeast(1)
    // W54 · P0-2：字符维与 token 维同时落刀（头锚与摘要也占字符，先扣掉）。
    val headChars = HardBudgetShrinker.promptChars(head.flatMap { it.second })
    val summaryChars = SUMMARY_TOKENS_RESERVE * 4   // ASCII 上限 4 字符/token，宁可多扣
    val candidatesCharBudget = if (charBudget == Int.MAX_VALUE) {
        Int.MAX_VALUE
    } else {
        (charBudget - headChars - summaryChars).coerceAtLeast(1)
    }
    val compressed = compressor.compress(candidateAll, candidatesBudget, candidatesCharBudget)
    if (compressed.size >= candidateAll.size) return untouched

    // 无损校验：保留段必须是候选的**后缀**（WindowContextCompressor 只丢最老一段）。
    val cutMessages = candidateAll.size - compressed.size
    if (candidateAll.subList(cutMessages, candidateAll.size) != compressed) return untouched

    val cutBubbles = bubbleCut(candidates, cutMessages)
    if (cutBubbles <= 0) return untouched

    val droppedBubbles = candidates.take(cutBubbles)
    val droppedMessages = droppedBubbles.flatMap { it.second }
    val headMessages = head.flatMap { it.second }
    val keptCandidates = candidates.drop(cutBubbles).flatMap { it.second }
    val summary = ChatMessage(role = Role.SYSTEM, text = summaryOf(droppedBubbles, focus))
    val keptMessages = headMessages + keptCandidates + listOf(summary)
    val saving = TokenEstimator.estimateMessages(all) - TokenEstimator.estimateMessages(keptMessages)
    val compression = SessionCompression(
        headBubbleCount = HEAD_ANCHOR_BUBBLES,
        droppedFromId = droppedBubbles.first().first.id,
        droppedToId = droppedBubbles.last().first.id,
        summaryText = summary.text,
        droppedBubbleCount = cutBubbles,
        savingTokens = saving.coerceAtLeast(0),
    )
    return ManualCompressOutcome(
        compression = compression,
        droppedBubbles = cutBubbles,
        droppedMessages = droppedMessages.size,
        keptMessages = keptMessages,
        savingTokens = saving.coerceAtLeast(0),
        reason = "applied",
    )
}

/**
 * 消息切点 → 气泡切点。
 *
 * 取**最大**的 k 使得前 k 条气泡映射出的消息数 ≤ [cutMessages]：这样保留区一定覆盖
 * 压缩器要保留的全部消息（`kept.size >= compressed.size`），代价是可能多留半条气泡。
 * 反向取（最小 k）会把压缩器决定保留的那条气泡**整条丢掉**，等于压过头。
 */
private fun bubbleCut(perBubble: List<Pair<ChatBubble, List<ChatMessage>>>, cutMessages: Int): Int {
    var consumed = 0
    var cut = 0
    for (index in perBubble.indices) {
        val count = perBubble[index].second.size
        if (consumed + count > cutMessages) break
        consumed += count
        cut = index + 1
    }
    return cut
}

/**
 * 机械摘要模板（零 LLM，ASCII 安全）。
 *
 * 只提取被压段的**结构事实**：条数、角色分布。不调模型、不逐条搬运原文（零代码搬运 + 不膨胀
 * 请求体），也**不回显任何原文片段**（外审 MC-2：片段可能是密钥形态或注入指令）。摘要职责
 * 是「知道有被压历史」，不是「记得第一条」。
 */
private fun summaryOf(dropped: List<Pair<ChatBubble, List<ChatMessage>>>, focus: String = ""): String {
    val bubbleCount = dropped.size
    val userCount = dropped.count { it.first.role == Role.USER }
    val modelCount = dropped.count { it.first.role == Role.MODEL }
    val base = "[context summary] $bubbleCount earlier bubbles compressed " +
        "($userCount user / $modelCount assistant)." +
        " Conversation continues below."
    // focus 是**用户自己**在压缩确认框里写的重点（不是被压段的原文），单行 + 限长
    // （≤ MAX_FOCUS_CHARS，代理对安全）避免伪多行注入与预算击穿；它只追加在尾部摘要里，
    // 不改头锚、不改压缩算法。
    val trimmed = safeCutChars(focus.replace('\n', ' ').replace('\r', ' ').trim(), MAX_FOCUS_CHARS)
    return if (trimmed.isEmpty()) base else base + " Focus: " + trimmed
}

/** system 段占的估算 token。拿不到（null）就算 0 —— 见 [compressBubbles] 的 `systemText`。 */
private fun systemTokens(systemText: String?): Int {
    if (systemText.isNullOrEmpty()) return 0
    return TokenEstimator.estimateMessages(listOf(ChatMessage(role = Role.SYSTEM, text = systemText)))
}

/**
 * 账行 `cut_after=K` 的**唯一值来源**（W124 外审 F2 判据）：K 取本次压缩产物的
 * `headBubbleCount` 实值，applied ⇒ 产物恒非空（`compressBubbles` 的 `applied` 契约）。
 *
 * 抽成纯函数的理由：W123 把两处写点直接写成 `outcome.compression?.headBubbleCount`，
 * 声称「JVM 承重」却没有对应用例，变异回退全局变量全模块 0 失败（外审 M7）。现在写点
 * 统一调用本函数 ⇒ 一条 JVM 断言即可钉死值来源，变异必红。
 *
 * @return applied 产物的头锚气泡数；未 applied（理论上不会进账行）返回 null。
 */
fun cutAfterOf(outcome: ManualCompressOutcome): Int? = cutAfterOfCompression(outcome.compression)

/**
 * 同一个值来源的**指针形态**（W125 外审 P3-1）：undo 没有 `ManualCompressOutcome` 可读
 * （它读的是撤销前 `ChatUiState.compression`），于是走本函数 —— 与 [cutAfterOf] 共用
 * 同一条取值式 ⇒ auto / manual / undo **三写点同一入口**，undo 不再是第二个取值点。
 *
 * W124 只把 undo 从全局常量改成直读 `compression?.headBubbleCount`，写法上仍是独立
 * 取值点：变异它（M6）时 `:core-chat-state` 全绿，因为没有判据覆盖「undo 读的是谁」。
 * 现在它只能经由本函数取值，而本函数被 JVM 断言钉死。
 *
 * @return 压缩区头锚气泡数；指针已清（null）返回 null。
 */
fun cutAfterOfCompression(compression: SessionCompression?): Int? = compression?.headBubbleCount

/**
 * 手动压缩用的压缩器实例：**与 `ContextBudget` 的默认配置逐字同源**。
 *
 * 刻意不传 `keepRecent`（它已不参与判定，见 `WindowContextCompressor` 的 KDoc），也不
 * 自定义水位线：手动压缩与自动压缩用两套口径时，用户会看到「点了压缩，下一次请求又
 * 自动压一次」—— 那不是两个功能，那是两个数字打架。
 */
private fun manualCompressor(): ContextCompressor = WindowContextCompressor(
    targetRatio = DEFAULT_COMPRESS_TARGET_RATIO,
    cutPolicy = CutPolicy.TURN_ALIGNED,
)
