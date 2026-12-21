package com.rickeal.liquidharness.core.engine.provider

import com.rickeal.liquidharness.core.model.FinishReason
import com.rickeal.liquidharness.core.model.GenerationEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * [terminationReason] 的回归用例（W9-09：断流误标 STOP）。
 *
 * 这一层是「半截回答不得当完整回答落库」的唯一裁决点：判错不会抛异常，
 * 只会静默把截断标成 [FinishReason.STOP]，截断证据（`BottleneckReport`）
 * 也随之丢失。
 *
 * ⚠️ 口径（本条判据的前提，改测试前先读）：`textChars` 由 `RemoteLlmEngine.track`
 * 回填，且**正文与思考两个通道都累加进它**。所以「零正文」并不等于「零产出」——
 * 纯思考流在**生产路径**上 textChars > 0，从来不会走到第 3 条短路。
 * 本文件因此**不**用「只喂 ReasoningDelta 后断言 textChars==0」构造用例：
 * 那种状态在生产路径上不可达，拿它当必红样本等于自造一个假想缺陷。
 * 真正可达、且旧实现必红的缺口只有一个：**只有工具碎片**（`toolCallFragments`
 * 不进 `textChars`）。
 */
class TerminationReasonTest {

    /**
     * T1（本波唯一必红）：只有工具碎片、零字符，也没有 finish_reason / 结束标记。
     *
     * 工具优先的模型先吐 `tool_calls` 碎片：此时连接被掐断，参数 JSON 是半截的。
     * 旧实现 `textChars == 0 ⇒ STOP` 会把它标成正常结束 ⇒ 半截工具调用落库。
     */
    @Test
    fun toolFragmentsOnlyIsTruncation() {
        val state = AdapterStreamState()
        state.normalize(
            GenerationEvent.ToolCallDelta(
                index = 0,
                id = "c1",
                name = "file_read",
                argumentsFragment = "{\"path\":\"a",
            ),
        )

        // 前提自证：这一态确实「零字符 + 有工具碎片」，且确实进过真实放行点。
        assertEquals(0, state.textChars)
        assertEquals(1, state.toolCallFragments)
        assertTrue(state.hasEmittedAny)
        assertEquals(FinishReason.LENGTH, terminationReason(state))
    }

    /**
     * T2：三条产出通道全零、无 finish_reason、无结束标记 ⇒ 空回答。
     *
     * 正控：新旧实现同绿 —— 「什么都没说」确实不是截断。
     */
    @Test
    fun noContentAtAllIsStop() {
        val state = AdapterStreamState()

        assertFalse(state.hasEmittedAny)
        assertEquals(FinishReason.STOP, terminationReason(state))
    }

    /**
     * T3：供应商给了 finish_reason ⇒ 原样返回，最权威。
     *
     * 正控：即便同时有内容、也没结束标记，也不得改判。
     */
    @Test
    fun explicitFinishReasonWins() {
        val state = AdapterStreamState()
        state.normalize(GenerationEvent.TextDelta("半截"))
        state.finishReason = FinishReason.TOOL_CALLS

        assertEquals(FinishReason.TOOL_CALLS, terminationReason(state))
    }

    /**
     * T4：见到本族结束标记、但零产出 ⇒ STOP。
     *
     * 正控：钉住第 2 条在 第 3 条之前生效 —— 改第 3 条时不许把显式结束标记
     * 一起推到 LENGTH（否则每个「模型什么都没说但正常收尾」的回合都会变成截断告警）。
     */
    @Test
    fun terminalMarkerWithNoContentIsStop() {
        val state = AdapterStreamState()
        state.sawTerminalMarker = true

        assertFalse(state.hasEmittedAny)
        assertEquals(FinishReason.STOP, terminationReason(state))
    }
}
