package com.rickeal.liquidharness.core.agent.approval

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 审批代次门：每条用例对应一种真实串台路径。
 * 删除对应判定（代次比较 / accepting / 归属比较）都会让本类单独判红。
 */
class ApprovalGenerationGateTest {

    @Test
    fun staleGenerationCannotOpenApprovalAfterNewConversation() {
        val gate = ApprovalGenerationGate()
        val oldRun = gate.startRun()
        gate.newConversation()

        assertFalse(gate.beginApproval(oldRun, "old-call"))
        assertFalse(gate.isCurrent(oldRun))
    }

    @Test
    fun stoppedRunCannotOpenApprovalUntilNextRunStarts() {
        val gate = ApprovalGenerationGate()
        val run = gate.startRun()
        gate.stop()
        assertFalse(gate.beginApproval(run, "late-call"))

        val next = gate.startRun()
        assertTrue(gate.beginApproval(next, "next-call"))
    }

    @Test
    fun stopKeepsGenerationCurrentSoRunOnceFinallyCanResetStreaming() {
        // W103 门闩兜底的承重不变量：stop 只关 accepting、不改代次 ⇒ 「等待窗口内被 stop」时
        // runOnce 的 finally（isCurrent 守卫）仍能复位 isStreaming，发送键不会永久禁用。
        val gate = ApprovalGenerationGate()
        val run = gate.startRun()
        gate.stop()
        assertFalse(gate.isActive(run))
        assertTrue(gate.isCurrent(run))
    }

    @Test
    fun secondApprovalCannotOverwriteThePendingOne() {
        val gate = ApprovalGenerationGate()
        val run = gate.startRun()

        assertTrue(gate.beginApproval(run, "first"))
        assertFalse(gate.beginApproval(run, "second"))
        assertEquals(run, gate.currentGeneration())
    }

    @Test
    fun oldFinallyCannotClearANewCard() {
        val gate = ApprovalGenerationGate()
        val oldRun = gate.startRun()
        assertTrue(gate.beginApproval(oldRun, "old-card"))

        val newRun = gate.startRun()
        assertTrue(gate.beginApproval(newRun, "new-card"))

        assertFalse(gate.finishApproval(oldRun, "old-card"))
        assertTrue(gate.finishApproval(newRun, "new-card"))
    }

    @Test
    fun stopMakesTheRunInactiveButItsGenerationStillOwnsSettlement() {
        val gate = ApprovalGenerationGate()
        val run = gate.startRun()

        gate.stop()

        assertFalse(gate.isActive(run))
        assertTrue(gate.isCurrent(run))
    }

    @Test
    fun resolveConsumesOnlyTheCurrentTicket() {
        val gate = ApprovalGenerationGate()
        val run = gate.startRun()
        assertTrue(gate.beginApproval(run, "card"))

        assertFalse(gate.resolveCurrent(run - 1, "card"))
        assertFalse(gate.resolveCurrent(run, "old-card"))
        assertTrue(gate.resolveCurrent(run, "card"))
        assertFalse(gate.resolveCurrent(run, "card"))
        assertFalse(gate.finishApproval(run, "card"))
    }
}
