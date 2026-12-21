package com.rickeal.liquidharness.core.agent.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * `:core-kernel` 的最小测试源集（W92 新增）。
 *
 * ## 为什么需要（W92 外审发现①「测试面板裂缝」）
 *
 * W87 结构专波把 `AgentLogStore` 拆到 `:core-log` 后，本模块只剩 `policy/AgentPolicy.kt`
 * 一个文件，且 `src/test/java` 是**空目录** ⇒ `fulltest` 的「覆盖模块数 16（include=18）」
 * 连挂五波无人处理。`978 全绿` 底下实际只覆盖 16 个模块，本模块是缺口之一。
 *
 * 本文件**不追求覆盖率**，只做两件事：
 *  1. 让本模块进「有测试源集」一侧，把 16/18 的差值收窄到只剩 `:core-overlay`
 *     （后者已登记 `scripts/test-module-exemptions.txt`，理由是两个文件全 Compose）；
 *  2. 钉住「策略默认值是不变量」——这些数字是压缩/截断/审批三条链的行为基线，
 *     被「顺手调参」时本用例必红，而不是等真机行为变了才发现。
 *
 * ⚠️ 本文件不是「AgentPolicy 已充分测试」的证明：策略的**行为面**（压缩触发、截断生效）
 * 由 `:core-context` / `:core-agent` 的用例覆盖，本文件只钉默认值本身。
 */
class AgentPolicyTest {

    @Test
    fun defaultsMatchDocumentedBaseline() {
        val p = AgentPolicy()
        // 循环与超时
        assertEquals(12, p.maxRounds)
        assertEquals(60_000L, p.toolTimeoutMillis)
        assertEquals(120_000L, p.generationTimeoutMillis)
        // 截断分档（读是工作材料、写是回执）
        assertEquals(16_000, p.maxReadToolOutputChars)
        assertEquals(2_000, p.maxWriteToolOutputChars)
        // 审批
        assertEquals(300_000L, p.approvalTimeoutMillis)
        assertEquals(5_000L, p.approvalEmitTimeoutMillis)
        assertEquals(false, p.autoApproveDangerous)
    }

    @Test
    fun compressionDefaultsKeepTwoRulersSeparate() {
        val p = AgentPolicy()
        // 「要不要压」与「压到多小」是两个数，混用会让压缩目标变成触发线。
        assertEquals(0.75f, p.compressThreshold)
        assertEquals(DEFAULT_COMPRESS_TARGET_RATIO, 0.6f)
        assertTrue(p.compressThreshold > DEFAULT_COMPRESS_TARGET_RATIO)
        // 压缩两把尺：token 维软预算 + 字符维硬上限，下界 1.8 / 上界 6.0
        assertEquals(1.8f, p.hardCharsPerToken)
        assertEquals(6.0f, p.maxCalibratedCharsPerToken)
        assertTrue(p.hardCharsPerToken < p.maxCalibratedCharsPerToken)
    }

    @Test
    fun contextDefaultsStayWithinDocumentedEnvelope() {
        val p = AgentPolicy()
        assertEquals(32_000, p.maxContextTokens)
        assertEquals(400_000, p.maxRunPromptTokens)
        // 会话档位必须显著小于单轮提示上限，否则「档位」失去意义
        assertTrue(p.maxContextTokens < p.maxRunPromptTokens)
    }

    @Test
    fun copyOverridesOnlyTheNamedField() {
        // data class 的 copy 语义：未点名的字段保持默认 —— 策略覆盖必须可局部化，
        // 否则「只调一个阈值」会变成整份策略漂移。
        val base = AgentPolicy()
        val tuned = base.copy(maxRounds = 3, compressThreshold = 0.5f)
        assertEquals(3, tuned.maxRounds)
        assertEquals(0.5f, tuned.compressThreshold)
        assertEquals(base.toolTimeoutMillis, tuned.toolTimeoutMillis)
        assertEquals(base.maxContextTokens, tuned.maxContextTokens)
    }
}