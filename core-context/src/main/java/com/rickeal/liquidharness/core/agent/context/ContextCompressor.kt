package com.rickeal.liquidharness.core.agent.context

import com.rickeal.liquidharness.core.agent.log.AgentLogStore
import com.rickeal.liquidharness.core.agent.policy.DEFAULT_COMPRESS_ALIGN_MAX_EXTRA_DROP_RATIO
import com.rickeal.liquidharness.core.agent.policy.DEFAULT_COMPRESS_TARGET_RATIO
import com.rickeal.liquidharness.core.model.ChatMessage
import com.rickeal.liquidharness.core.model.Role
import com.rickeal.liquidharness.core.model.TokenEstimator
import com.rickeal.liquidharness.core.model.ToolResult

/** 上下文压缩器端口。实现方只允许「无损放弃」，不允许「尽力而为删一半」（理由见下）。 */
interface ContextCompressor {
    /**
     * @param budgetTokens 估算量纲的预算（软预算 / 压缩目标）。
     * @param charBudget **字符**量纲的硬上限，默认 `Int.MAX_VALUE` = 不判。
     *
     * 🔴 为什么要第二个量纲（W54 · P0-2，W53 现场 `chars=226442 cap=223027`）：
     * 压缩器按 token 估算落刀、`PreStepBudget` 按字符裁决，两把尺子在中文 / 代码会话里
     * 相差 2 倍以上 ⇒ 「压缩成功（dropped=80）」之后下一次请求仍被熔断，
     * 用户点完压缩还是发不出去。两个量纲必须由**同一个压缩动作**同时满足。
     */
    suspend fun compress(
        messages: List<ChatMessage>,
        budgetTokens: Int,
        charBudget: Int = Int.MAX_VALUE,
    ): List<ChatMessage>

    /**
     * 带诊断结果的压缩（W192）。默认把 [compress] 包装成「变了 = L1 / 没变 = NONE」；
     * 分层实现重写以保留 L2 / 回落 / 丢弃量。`ContextBudget` 用它判真动作与诊断。
     */
    suspend fun compressDetailed(
        messages: List<ChatMessage>,
        budgetTokens: Int,
        charBudget: Int = Int.MAX_VALUE,
    ): CompressionOutcome {
        val out = compress(messages, budgetTokens, charBudget)
        val mode = if (out === messages || out == messages) CompressionMode.NONE else CompressionMode.L1
        return CompressionOutcome(messages = out, mode = mode)
    }
}

// 预算算式（软 / 硬两条）已搬到 `BudgetFormula.kt`：本文件已触 G10 单文件上限，
// 拆的是「算式」与「压缩算法」两件事，不是调大上限。
//   - 软预算 `contextBudgetTokens`（含水位线）⇒ 丢最老历史（本文件的压缩器）
//   - 硬预算 `hardContextBudgetTokens`（不含水位线）⇒ 原地收缩 / 熔断

/**
 * 切点策略。**默认 [MINIMAL]** —— 保持现役行为，既有调用点与既有单测不受影响。
 */
enum class CutPolicy {
    /** 回溯到第一个非 TOOL 即可（现役行为）。 */
    MINIMAL,

    /**
     * 在 [MINIMAL] 的结果上继续往回走到最近的 `Role.USER`（turn 边界）。
     *
     * 为什么值得：保留区若以 `MODEL` 开头，模型看到的是一段「没有对应问题的回答」——
     * 这是语义退化，比丢几个 token 更贵；且切点落在 turn 上之后，`historyStartId`
     * 的变化可以解释（= 丢掉了整数个 turn）。
     */
    TURN_ALIGNED,
}

// W47（W9-01 拆分）：上面的两个压缩常量已搬入唯一真值源
// `com.rickeal.liquidharness.core.agent.policy.AgentPolicy`（DEFAULT_COMPRESS_TARGET_RATIO /
// DEFAULT_COMPRESS_ALIGN_MAX_EXTRA_DROP_RATIO），本文件与 core-agent / feature-chat 的三个
// 消费方统一 import 该处。历史理由（design §2.1 / §3.A.5、W4/W5/W6 挂账沿革）随常量搬入
// AgentPolicy 的 KDoc；本文件仅保留端口与实现，不再持有可漂移的第二份常量定义。

/**
 * 朴素滑动窗口压缩。
 *
 *  - 系统消息与「最近若干条」优先保留；
 *  - 从最新往回贪心装填，装不下就丢最老的；
 *  - **切点必须落在「工具调用原子组」的边界上**，找不到安全切点就放弃压缩。
 *
 * ## 为什么必须这么严（这段 KDoc 是踩过 400 换来的，逐字保留动机）
 *
 * OpenAI 兼容协议要求每条 `role=tool` 的结果都能对应到声明它的 `assistant.tool_calls`。
 * 只按 token 贪心切会把「assistant(toolCalls) + 紧随其后的 toolResult」从中间截断，
 * 发出去就是 400 ⇒ 压缩失败必须**无损**（原样返回），绝不「尽力而为地删一半」。
 *
 * @param keepRecent 旧语义「保留最近 N 条」。现在切点完全由「预算贪心 + 安全切点调整」
 *   决定，该参数不再影响结果，仅作为构造参数保留，以免破坏既有调用方的具名参数写法。
 * @param targetRatio 水位线（见 [DEFAULT_COMPRESS_TARGET_RATIO]）。`>= 1.0` 等价于关闭。
 * @param cutPolicy 切点策略（见 [CutPolicy]）。默认 [CutPolicy.MINIMAL] = 现役行为。
 * @param alignMaxExtraDropRatio `TURN_ALIGNED` 的额外丢弃上限（见
 *   [DEFAULT_COMPRESS_ALIGN_MAX_EXTRA_DROP_RATIO]）。
 */
class WindowContextCompressor(
    keepRecent: Int = 8,
    private val targetRatio: Float = DEFAULT_COMPRESS_TARGET_RATIO,
    private val cutPolicy: CutPolicy = CutPolicy.MINIMAL,
    private val alignMaxExtraDropRatio: Float = DEFAULT_COMPRESS_ALIGN_MAX_EXTRA_DROP_RATIO,
) : ContextCompressor {

    override suspend fun compress(
        messages: List<ChatMessage>,
        budgetTokens: Int,
        charBudget: Int,
    ): List<ChatMessage> {
        if (messages.isEmpty()) return messages
        val overTokens = TokenEstimator.estimateMessages(messages) > budgetTokens
        val overChars = charBudget != Int.MAX_VALUE && HardBudgetShrinker.promptChars(messages) > charBudget
        if (!overTokens && !overChars) return messages

        // W192：只把**首部连续** SYSTEM 当系统前缀；尾部 SYSTEM（手动压缩摘要）随 rest 保序。
        val system = messages.takeWhile { it.role == Role.SYSTEM }
        val rest = messages.drop(system.size)
        if (rest.isEmpty()) return messages

        // 1) 从最新往回贪心，求「不超预算的最长后缀」的起点下标。
        // 每条 cost 先算一次并存起来：在贪心循环里逐条 estimate 等于把整段历史全量字符
        // 遍历两遍（O(n²)），长会话时用户感知为「卡住」（旧仓实测）。
        val costs = IntArray(rest.size) { TokenEstimator.estimateMessages(listOf(rest[it])) }
        val charCosts = IntArray(rest.size) { HardBudgetShrinker.promptChars(listOf(rest[it])) }
        // 前缀和：`sum(costs[from until to])` 就是 `estimateMessages(rest[from until to])`
        // 的精确值（每条消息的开销可加），对齐上限判定因此是 O(1)。
        val prefix = IntArray(rest.size + 1)
        for (index in rest.indices) prefix[index + 1] = prefix[index] + costs[index]

        val usedBySystem = TokenEstimator.estimateMessages(system)
        val systemChars = HardBudgetShrinker.promptChars(system)
        val target = targetTokens(budgetTokens, usedBySystem, prefix[rest.size] - prefix[rest.size - 1])
        val charTarget = targetChars(charBudget, systemChars, charCosts.last())
        var used = usedBySystem
        var usedChars = systemChars
        var candidate = rest.size
        for (index in rest.indices.reversed()) {
            val cost = costs[index]
            if (used + cost > target) break
            if (usedChars + charCosts[index] > charTarget) break
            used += cost
            usedChars += charCosts[index]
            candidate = index
        }
        // 连最近一条都装不下：没有任何可保留的东西，无损放弃
        if (candidate >= rest.size) return messages

        // 2) 把候选切点调整到工具组边界；调不到安全位置就无损放弃
        val safe = safeCutIndex(rest, candidate) ?: return messages

        // 3) 可选：继续往回走到 turn 边界（有额外丢弃上限）
        val cut = alignToTurn(rest, safe, budgetTokens, prefix)

        val kept = system + rest.subList(cut, rest.size)
        // 日志形状注意：计数单位词与等号不得紧邻后接数字 —— gitleaks 的 generic-api-key
        // 会把该形态当成 api key（W54 第一次 push 的 CI 即因此判红）；故字符维字段前置、
        // token 计数移到句尾不带等号（W55 订正：注释不再原样复现会触发规则的字面量形态）。
        AgentLogStore.info(
            "context compressed: " + messages.size + " -> " + kept.size +
                " messages (chars=" + HardBudgetShrinker.promptChars(kept) +
                ", dropped=" + cut + ", char_budget=" + charBudget +
                ", char_target=" + charTarget + ", budget=" + budgetTokens +
                ", target=" + target + " tokens)"
        )
        return kept
    }

    /**
     * 字符维的目标。**`charBudget` 就是目标本身**（不是硬上限）：装得下最新一条是硬底线。
     *
     * 水位线放在调用方（`compressTargets` 传 `hardCap × DEFAULT_COMPRESS_TARGET_RATIO`），
     * 而不是在这里再乘一次 —— 内核算的 L1 传的是**硬 cap**（它自己已有 token 水位线），
     * UI 的自动 / 手动压缩传的是**水位线**。在这里重复相乘会让 UI 路径压到 0.36×cap。
     */
    private fun targetChars(charBudget: Int, systemChars: Int, newestChars: Int): Int {
        if (charBudget == Int.MAX_VALUE) return Int.MAX_VALUE
        return maxOf(charBudget, systemChars + newestChars)
    }

    /**
     * 本轮贪心装填的上限。
     *
     * 水位线只能**收紧**，不能收紧到「连最新一条都装不下」—— 那会让压缩无条件放弃，
     * 于是超预算的请求照发（端点 400），水位线反而把唯一的自救手段关掉。
     * 故取 `max(水位线, system + 最新一条的代价)`：装得下最新一条是硬底线。
     */
    private fun targetTokens(budgetTokens: Int, usedBySystem: Int, newestCost: Int): Int {
        if (targetRatio >= 1.0f) return budgetTokens
        val watermark = (budgetTokens * targetRatio).toInt()
        val floor = usedBySystem + newestCost
        return if (watermark > floor) watermark else floor
    }

    /**
     * 把切点从 [safe] 往回走到最近的 `Role.USER`（turn 边界）。
     *
     * 三条约束：
     *  - 走不到（一路到 0 都不是 USER）⇒ 原样返回 [safe]；
     *  - 额外丢弃超过 `budgetTokens × alignMaxExtraDropRatio` ⇒ 原样返回 [safe]，
     *    并记 `compress_align=skipped`（理由见 [DEFAULT_COMPRESS_ALIGN_MAX_EXTRA_DROP_RATIO]）；
     *  - [safe] 本身已是 USER ⇒ 不动（省一次日志）。
     *
     * `Role.USER` 作为切点是**天然安全**的：工具组的结构是「MODEL(toolCalls) 紧跟若干 TOOL」，
     * USER 不可能出现在组内部（与 [safeCutIndex] 的既有论证同源）。
     */
    private fun alignToTurn(rest: List<ChatMessage>, safe: Int, budgetTokens: Int, prefix: IntArray): Int {
        if (cutPolicy != CutPolicy.TURN_ALIGNED) return safe
        if (rest[safe].role == Role.USER) return safe
        var aligned = -1
        for (index in safe - 1 downTo 0) {
            if (rest[index].role == Role.USER) {
                aligned = index
                break
            }
        }
        if (aligned < 0) return safe
        val extraDrop = prefix[safe] - prefix[aligned]
        val cap = (budgetTokens * alignMaxExtraDropRatio).toInt()
        if (extraDrop > cap) {
            AgentLogStore.warn(
                "compress_align=skipped extra=" + extraDrop + " cap=" + cap + " budget=" + budgetTokens
            )
            return safe
        }
        return aligned
    }

    /**
     * 把候选切点 [candidate] 调整到安全的「工具组边界」，返回调整后的下标；无法保证安全时返回 null。
     *
     * 规则：
     *  - 落点是 toolResult（[Role.TOOL]）→ 按 `callId` 回溯到声明它的 MODEL(toolCalls)，
     *    让整组一起进保留区。
     *  - 落点是其它任何消息（USER / 普通 MODEL / SYSTEM）→ 天然安全，直接采用。
     *    这里**选择允许 USER 作为硬边界**：工具组的结构固定为「MODEL(toolCalls) 紧跟若干
     *    TOOL」，USER 不可能出现在组内部，截在它之前不会拆散配对，比一律回溯更省 token。
     *  - 回溯不到宿主，或回溯到下标 0 后首条仍是 TOOL → 返回 null，让调用方放弃压缩。
     */
    private fun safeCutIndex(messages: List<ChatMessage>, candidate: Int): Int? {
        var index = candidate
        while (true) {
            if (index <= 0) {
                // 保留区首条仍是 toolResult 说明这段历史缺宿主，满足不了不变量 → 放弃
                return if (messages.firstOrNull()?.role == Role.TOOL) null else 0
            }
            val message = messages[index]
            if (message.role != Role.TOOL) return index
            index = ownerIndex(messages, index) ?: return null
        }
    }

    /** 回溯查找声明了 `messages[at]` 那条 toolResult 的 MODEL(toolCalls) 下标。 */
    private fun ownerIndex(messages: List<ChatMessage>, at: Int): Int? {
        val callId = messages[at].toolResults.firstOrNull()?.callId
        if (callId.isNullOrEmpty()) return null
        for (index in at - 1 downTo 0) {
            if (messages[index].toolCalls.any { it.id == callId }) return index
        }
        return null
    }
}

/**
 * 发送前的最后一道清洗：保证 `MODEL(toolCalls)` 与 `TOOL(toolResult)` 严格成对，
 * 并把相邻同角色消息合并。三件事各有各的 400 来源：
 *
 * 1. **孤儿 toolResult**（`callId` 找不到 MODEL 声明）→ 丢弃：OpenAI 兼容端点直接 400。
 * 2. **声明了却没有结果的 toolCall** → 补一条合成的错误结果：端点对它的容忍度更低。
 * 3. **相邻同角色合并** → Anthropic 族要求交替；旧仓只做 1+2（只有 OpenAI 一条路），
 *    新仓三族并存，必须补这一条。
 *
 * 补丁消息用**稳定派生 id**：补丁 id 抖动会让前缀字节变化 ⇒ prompt cache 失效
 * （`00-brief.md` A8；旧仓的理由是引擎水印，新仓换了个理由但结论相同）。
 *
 * 空命中语义：已经成对且无相邻同角色 ⇒ **返回同一个对象**（调用方可据此判「没变化」）。
 */
fun sanitizeForProvider(messages: List<ChatMessage>): List<ChatMessage> {
    if (messages.isEmpty()) return messages

    // 先整体扫描：一次拿到「声明过的 id」与「已被回应的 id」，
    // 这样补合成结果时不会把「结果其实在更后面」的调用误判成缺失。
    val declared = HashSet<String>()
    for (message in messages) for (call in message.toolCalls) declared.add(call.id)
    val answered = HashSet<String>()
    for (message in messages) {
        if (message.role != Role.TOOL) continue
        for (result in message.toolResults) answered.add(result.callId)
    }

    var changed = false
    val paired = ArrayList<ChatMessage>(messages.size)
    for (message in messages) {
        if (message.role == Role.TOOL) {
            val kept = message.toolResults.filter { it.callId in declared }
            if (kept.isEmpty()) {
                changed = true
                continue                    // 整条都是孤儿结果 → 丢弃
            }
            if (kept.size != message.toolResults.size) {
                changed = true
                paired.add(message.copy(toolResults = kept))
            } else {
                paired.add(message)
            }
            continue
        }

        paired.add(message)
        val missing = message.toolCalls.filter { it.id !in answered }
        if (missing.isNotEmpty()) {
            changed = true
            val patch = missing.map { call ->
                ToolResult(
                    callId = call.id,
                    name = call.name,
                    ok = false,
                    output = "",
                    errorMessage = MISSING_RESULT_MESSAGE,
                )
            }
            paired.add(
                ChatMessage(
                    // 稳定派生 id：同一组缺失补丁在任何一轮都得到同一个 id（保 prompt cache）。
                    id = "patch:" + missing.joinToString("_") { it.id },
                    role = Role.TOOL,
                    toolResults = patch,
                )
            )
            AgentLogStore.warn("missing tool results patched: " + missing.joinToString { it.name })
        }
    }

    val merged = mergeAdjacentSameRole(paired)
    if (merged !== paired) changed = true
    return if (changed) merged else messages
}

/**
 * 合并相邻同角色消息（Anthropic 族的交替要求）。
 *
 * 三条保守限制，每条都有理由：
 * - 只合并 [Role.USER] 与 [Role.MODEL]；
 * - 带 `toolCalls` 的 MODEL 不参与合并 —— 合并会把它与下一条 MODEL 的调用声明揉在一起，
 *   破坏 `tool_call` ↔ `tool_result` 的配对关系；
 * - 带 `toolResults` 的 TOOL 一律不合并 —— OpenAI 兼容族要求一条 tool 消息对应一个
 *   `tool_call_id`，合并会让两个 id 挤进一条消息。
 *
 * 合并后的消息沿用**第一条**的 id：id 抖动同样会让前缀字节变化。
 */
private fun mergeAdjacentSameRole(messages: List<ChatMessage>): List<ChatMessage> {
    if (messages.size < 2) return messages
    val out = ArrayList<ChatMessage>(messages.size)
    var mergedAny = false
    for (message in messages) {
        val previous = out.lastOrNull()
        if (previous != null && canMerge(previous, message)) {
            out[out.size - 1] = previous.copy(text = previous.text + "\n\n" + message.text)
            mergedAny = true
        } else {
            out.add(message)
        }
    }
    return if (mergedAny) out else messages
}

private fun canMerge(previous: ChatMessage, next: ChatMessage): Boolean {
    if (previous.role != next.role) return false
    if (previous.role != Role.USER && previous.role != Role.MODEL) return false
    if (previous.toolCalls.isNotEmpty() || next.toolCalls.isNotEmpty()) return false
    if (previous.toolResults.isNotEmpty() || next.toolResults.isNotEmpty()) return false
    // 压缩摘要**永不参与合并**（W4 / 判据 B10）。
    // 合并会把段头 `[CONTEXT SUMMARY]` 埋进正文中段，模型对「这是压缩记录、不是新指令」的
    // 识别随之退化 —— 而这条识别正是摘要安全的唯一前提。判定函数只有一份，
    // 在 `LayeredContextCompressor.isSummaryMessage`，此处不重复写前缀字面量。
    if (LayeredContextCompressor.isSummaryMessage(previous)) return false
    if (LayeredContextCompressor.isSummaryMessage(next)) return false
    // 纯视觉缺口2：带附件的消息**绝不合并** —— 合并会把图片 / base64 塞进「正文」字段，
    // 前缀字节与模型可见内容全乱，且视觉消息的合并无任何语义收益。
    if (previous.attachments.isNotEmpty() || next.attachments.isNotEmpty()) return false
    return previous.text.isNotEmpty() && next.text.isNotEmpty()
}

/** 补丁结果的错误文案。ASCII（守卫 N3），由 UI 决定是否展示。 */
private const val MISSING_RESULT_MESSAGE =
    "tool result missing (context was compressed or the call was interrupted); continue with what you have."
