package com.rickeal.liquidharness.core.model

import kotlin.math.ceil

/**
 * 无网络条件下的 token 估算。**只在两处被允许当权威值**：① 发送前的预算判断（那时还没有
 * provider 回报）；② provider 未回报 usage 时的兜底（标 `estimated = true`）。其余场合一律以
 * provider 回报为准：旧仓 KDoc 自陈「系统性低估中文 2~3 倍」，而 API 路径下 token 直接等于钱
 * （00-brief A5 的 `RunTokenLedger` 改判依据）。
 * 启发式：CJK ≈ 1 token/字；其余 ≈ 4 字符/token（英文 + 代码平均值）；每条消息固定 +4 协议开销
 * （role / 分隔符，照抄 OpenAI 公开口径）。
 */
object TokenEstimator {

    /**
     * 英文/代码的字符-token 比（**估算面**唯一真值源）；改数字前先看 `RunTokenLedger` 的校准 warn。
     * ## 量纲同源契约（W10/S1：四面统一，禁两处各写一份比例）——「字符↔token」全仓只有**两把尺**：
     * - **估算面（本常量 4.0）**：近似真实值，用于发送前预算与 usage 兜底；散文实测 ≈5.7、代码 ≈2.0，
     *   4.0 是有意取的中间偏保守值。
     * - **硬闸面（`AgentPolicy.hardCharsPerToken`，floor 1.8）**：**下界**保守值，用于 L3 字符硬预算
     *   —— 无论对端 tokenizer 多激进都不许超窗。
     * 不变量（`BudgetFormulaTest` 钉死）：`hardCharsPerToken ≤ CHARS_PER_TOKEN_ASCII`，即硬闸换算出的
     * 字符上限换算回 token **恒不超过**硬预算本身（硬闸恒保守）。任何第三处出现独立比例 = 违反本契约（W9-01）。
     */
    const val CHARS_PER_TOKEN_ASCII = 4.0

    /**
     * 每张可发送图片的估算 token（经验值，W10/S4 缺口1a）。取 1024 = 主流供应商视觉计费口径
     * （1568px 内）的经验上界；用于**预算面**（`estimateMessages`），让「带图会话」更早触发压缩判定。
     * ⚠️ 红线另一半：图片只进预算，**不进** `PromptPrefix` 指纹（`renderHistoryHead` 不渲染附件字节，
     * 否则 cached_tokens 分母漂移）。
     */
    const val ESTIMATED_IMAGE_TOKENS = 1024

    /** 每条消息的协议开销。 */
    private const val PER_MESSAGE_OVERHEAD = 4

    /** 每个工具声明的协议开销。与 [PER_MESSAGE_OVERHEAD] 同值不是巧合：都是「一层 JSON 包裹 + 一个名字」
     *  的固定代价；分开命名是出处不同（消息开销抄 OpenAI 公开口径，工具开销按 `body.tools[i]` 的
     *  `type/function/name` 三层包裹估）。 */
    private const val PER_TOOL_OVERHEAD = 4

    fun estimate(text: String): Int {
        if (text.isEmpty()) return 0
        var cjk = 0
        var other = 0
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            if (isCjk(cp)) cjk++ else other++
            i += Character.charCount(cp)
        }
        val asciiTokens = ceil(other / CHARS_PER_TOKEN_ASCII).toInt()
        return (cjk + asciiTokens).coerceAtLeast(1)
    }

    /**
     * 估算一组消息的总 prompt token。工具调用的 `argumentsJson` 与工具结果文本都计入 —— 同样是发出去的字节。
     * 附件（W10/S4）：`sendableAttachments` 同样计入 —— 图片按 [ESTIMATED_IMAGE_TOKENS]、文本附件按 [estimate] 同尺；
     * 不可发送附件（`isSendable=false`，如音频）与 MODEL 消息附件（编程错误，引擎整段丢弃）不计。
     * 只进预算，不进指纹（红线）。
     */
    fun estimateMessages(messages: List<ChatMessage>): Int {
        var total = 0
        for (message in messages) {
            total += PER_MESSAGE_OVERHEAD
            total += estimate(message.text)
            for (call in message.toolCalls) {
                total += estimate(call.name)
                total += estimate(call.argumentsJson)
            }
            for (result in message.toolResults) {
                // 线上口径同 OpenAiCompatibleAdapter.contentText：output 为空时发 errorMessage。
                total += estimate(result.output.ifBlank { result.errorMessage.orEmpty() })
            }
            for (attachment in message.sendableAttachments) {
                total += when (attachment.kind) {
                    AttachmentKind.TEXT -> estimate(attachment.textContent)
                    else -> ESTIMATED_IMAGE_TOKENS
                }
            }
        }
        return total
    }

    /**
     * 估算工具声明的 token。**同样是发出去的字节**，但不在 `messages` 里（OpenAI 兼容族放在
     * `body.tools` 顶层），[estimateMessages] 永远算不到。为什么必须补（W2.5 §4.2 的 M2，W3 未交付）：
     * 现役 6 个内置工具约 400–500 token，忽略只是「少算一点」；W3 接上 MCP 后工具面可到数千 token
     * ⇒ 低估会变成「以为没超、实际超窗」——输入 + 输出共享同一窗口，端点直接 400 而本地账本一切正常
     * （`w4-context-design.md` §2.3）。口径：每工具 +4 协议开销（与 [PER_MESSAGE_OVERHEAD] 同源），
     * 加 name / description / 各参数 name / description / 枚举值的文本估算。
     * **空工具面返回 0** 是回归钉：tools 为空时必须与「改动前只算 system + history」逐值相同（design §4 A6③）。
     */
    fun estimateToolSpecs(specs: List<ToolSpec>): Int {
        if (specs.isEmpty()) return 0
        var total = 0
        for (spec in specs) {
            total += PER_TOOL_OVERHEAD
            total += estimate(spec.name)
            total += estimate(spec.description)
            for (parameter in spec.parameters) {
                total += estimate(parameter.name)
                total += estimate(parameter.description)
                for (value in parameter.enumValues) total += estimate(value)
            }
        }
        return total
    }

    /** CJK 判定：汉字、假名、谚文、CJK 标点、全角形式。刻意用码点区间不用正则（压缩判定是热路径）。 */
    private fun isCjk(cp: Int): Boolean = when (cp) {
        in 0x3000..0x303F -> true   // CJK 标点
        in 0x3040..0x30FF -> true   // 平假名 / 片假名
        in 0x3400..0x4DBF -> true   // 扩展 A
        in 0x4E00..0x9FFF -> true   // 基本区
        in 0xAC00..0xD7AF -> true   // 谚文音节
        in 0xF900..0xFAFF -> true   // 兼容汉字
        in 0xFF00..0xFFEF -> true   // 全角形式
        in 0x20000..0x2FA1F -> true // 扩展 B~F
        else -> false
    }
}
