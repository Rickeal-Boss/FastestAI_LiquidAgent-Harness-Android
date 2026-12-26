package com.rickeal.liquidharness.feature.chat

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** W174：新会话 rotate / 分支身份切换在途窗口内发送必须先等切换收口，再快照 sandboxId（W180 收紧窗口语义）。 */
class IdentitySwitchJoinTest {

    @Test
    fun runOnceAwaitsIdentitySwitchBeforeSnapshottingIdentity() {
        val text = vmSource()
        val gateSrc = gateSource()
        assertTrue("newConversation 必须先 begin 令牌再走门串行", text.contains("val token = switchGate.begin()") && text.contains("switchGate.run(token)"))

        val readyIdx = text.indexOf("session.awaitReady()")
        val joinIdx = text.indexOf("switchGate.awaitCurrent()", readyIdx)
        val genIdx = text.indexOf("if (!runGate.isActive(generation)) return", joinIdx)
        val snapIdx = text.indexOf("val runIdentity = identity", genIdx)
        assertTrue(
            "顺序必须为 awaitReady → 等身份提交（不等网络同步）→ isActive 复检（stop 后 false）→ 快照 identity：" +
                "[$readyIdx, $joinIdx, $genIdx, $snapIdx]",
            readyIdx >= 0 && readyIdx < joinIdx && joinIdx < genIdx && genIdx < snapIdx,
        )

        val brRel = "src/main/java/com/rickeal/liquidharness/feature/chat/BranchReturnOps.kt"
        val branch = listOf(File(brRel), File("core-chat-state/$brRel")).firstOrNull { it.isFile }?.readText()
        assertTrue("currentDone 必须返回当前真实在途 token 的 Deferred（不得恒已完成）", gateSrc.contains("synchronized(lock) { latest.done }"))
        assertTrue("branch 与 restoreParent 必须同样走共享 switchGate.run", branch!!.split("switchGate.run(token)").size - 1 >= 2)

        // W176：发送侧等身份提交必须走 awaitCurrent（可单测函数，超时语义有行为判据兜底），
        // W180（P3-2）：直接作 if 条件消费 + 全源无 runBlocking —— 同步阻塞包裹 / 假包装绕过旧子串钉。
        assertTrue(
            "runOnce 必须以 if (!switchGate.awaitCurrent()) 直接消费（超时置可见错误，见超时判据）",
            text.contains("if (!switchGate.awaitCurrent()) {"),
        )
        assertFalse("不得用 runBlocking 包裹 awaitCurrent（阻塞主线程最长 5s）", text.contains("runBlocking"))
        assertTrue("awaitCurrent 必须是 withTimeoutOrNull 包装的真挂起等待", gateSrc.contains("withTimeoutOrNull(timeoutMs) { currentDone().await() }"))
        assertTrue(
            "身份切换超时常量必须存在且为 5_000L",
            gateSrc.contains("IDENTITY_SWITCH_WAIT_MS = 5_000L"),
        )
        // W175：审批卡参数与工具轨迹参数上屏前必须过 SecretRedactor。
        assertTrue("审批卡参数必须脱敏后上屏", text.contains("SecretRedactor.redact(call.argumentsJson)"))
        // W176：newConversation 落盘失败（false）必须在 action 内恢复切换前现场 + 磁盘专用错误码
        //（不再用 RUN_SETUP_FAILED 误导用户去「检查端点」）；null = 被新意图取代，不报错。
        assertTrue(
            "newConversation 落盘失败必须置 IDENTITY_SAVE_FAILED（磁盘专用错误码）",
            text.contains("errorMessage = IDENTITY_SAVE_FAILED"),
        )
        val actionStart = text.indexOf("switchGate.run(token) {")
        val actionEnd = text.indexOf("if (!switchGate.isSwitching())", actionStart)
        val restoreIdx = text.indexOf("if (!ok && runGate.isCurrent(generation))", actionStart)
        assertTrue(
            "失败恢复必须在 action 内（token.done 在 finally 才释放 ⇒ 等待方醒来时 UI 已一致）",
            actionStart >= 0 && restoreIdx > actionStart && actionEnd > restoreIdx,
        )
        assertTrue(
            "超时必须给用户可见错误（不得静默 return）",
            text.contains("errorMessage = IDENTITY_SWITCH_TIMEOUT"),
        )
        // W182（m2 缺口）：超时块内必须真 return（只置错不退出会继续走后面的流程）。
        val timeoutStart = text.indexOf("if (!switchGate.awaitCurrent()) {")
        val timeoutEnd = text.indexOf("if (!runGate.isActive(generation))", timeoutStart)
        val timeoutBlock = if (timeoutStart >= 0 && timeoutEnd > timeoutStart) {
            text.substring(timeoutStart, timeoutEnd)
        } else {
            ""
        }
        assertTrue(
            "超时块内必须置 IDENTITY_SWITCH_TIMEOUT 并 return（[timeoutStart=$timeoutStart, timeoutEnd=$timeoutEnd]）",
            timeoutBlock.contains("errorMessage = IDENTITY_SWITCH_TIMEOUT") && timeoutBlock.contains("return"),
        )
    }

    /**
     * W180（P2-1）：连点新对话 / 窗口内发送使代次 +1 后，首次 rotate 失败的迟到恢复必须被
     * `runGate.isCurrent(generation)` 挡掉——旧写法只有 `if (!saved)`，恢复会把「第一次点击前」的
     * 旧气泡写回当前（新身份 / 新发送）state = 跨会话串台。与 BranchReturnOps 同款代次门。
     */
    @Test
    fun newConversationRestoreIsGuardedByResetGeneration() {
        val text = vmSource()
        val ncStart = text.indexOf("fun newConversation()")
        assertTrue("newConversation 必须存在", ncStart >= 0)
        val ncEnd = text.indexOf("fun branchConversation()", ncStart)
        val nc = text.substring(ncStart, ncEnd)
        val resetIdx = nc.indexOf("resetForNewContext()")
        val genIdx = nc.indexOf("val generation = runGate.currentGeneration()", resetIdx)
        val beginIdx = nc.indexOf("val token = switchGate.begin()", genIdx)
        val runIdx = nc.indexOf("switchGate.run(token) {", beginIdx)
        val guardIdx = nc.indexOf("if (!ok && runGate.isCurrent(generation))", runIdx)
        val actionEnd = nc.indexOf("if (!switchGate.isSwitching())", runIdx)
        assertTrue(
            "代次必须在 reset 之后、begin/run 之前捕获，失败恢复必须带 isCurrent 门且在 action 内：" +
                "[$resetIdx, $genIdx, $beginIdx, $runIdx, $guardIdx, $actionEnd]",
            resetIdx >= 0 && genIdx > resetIdx && beginIdx > genIdx && runIdx > beginIdx &&
                guardIdx > runIdx && guardIdx < actionEnd,
        )
        assertFalse("不得回退为无代次门的 if (!saved) { 恢复", nc.contains("if (!saved) {"))
    }

    /**
     * W182：`newConversation` 两道缺口收口 ——
     * ① 切换在途拒绝重入（与 `branch` 的 switching 同纪律：第二次快照会抓到 reset 后空白）；
     * ② 成功块必须带 `runGate.isCurrent(generation)`（否则被取代的旧成功会清掉新意图的父链接）；
     * ③ 在途态 `identitySwitching` 随 reset 置 true、提交收口（gate 空闲）清 false。
     */
    @Test
    fun newConversationGuardsReentryAndGatesSuccessByGeneration() {
        val text = vmSource()
        val ncStart = text.indexOf("fun newConversation()")
        assertTrue("newConversation 必须存在", ncStart >= 0)
        val ncEnd = text.indexOf("fun branchConversation()", ncStart)
        val nc = text.substring(ncStart, ncEnd)
        val firstStmt = nc.lines().drop(1).map { it.trim() }.first { it.isNotEmpty() && !it.startsWith("//") }
        assertTrue("切换在途必须先早退（第一条可执行语句，W185 起返回 false）实际：$firstStmt", firstStmt == "if (switchGate.isSwitching()) return false")
        val resetIdx = nc.indexOf("resetForNewContext()")
        val flagOn = nc.indexOf("identitySwitching = true", resetIdx)
        val beginIdx = nc.indexOf("val token = switchGate.begin()", resetIdx)
        assertTrue("identitySwitching=true 必须在 reset 之后、begin 之前 [$resetIdx,$flagOn,$beginIdx]", resetIdx >= 0 && flagOn > resetIdx && beginIdx > flagOn)
        val runIdx = nc.indexOf("switchGate.run(token) {", beginIdx)
        val successGate = nc.indexOf("if (!runGate.isCurrent(generation)) return@launch", runIdx)
        val clearLink = nc.indexOf("branchOps.clearParentLink()", runIdx)
        val sync = nc.indexOf("syncMcpTools(session.identity.sandboxId)", runIdx)
        assertTrue("成功块必须先用 isCurrent 门挡迟到完成，再清父链接/同步工具 [$successGate,$clearLink,$sync]", successGate > runIdx && clearLink > successGate && sync > clearLink)
        val clearFlag = nc.indexOf("identitySwitching = false", runIdx)
        val finallyIdx = nc.indexOf("finally {", runIdx)
        val finallyClear = nc.indexOf("identitySwitching = false", finallyIdx)
        assertTrue("身份提交收口后清 identitySwitching，finally 兜底亦清 [$clearFlag,$finallyIdx,$finallyClear]", clearFlag > runIdx && finallyIdx > clearFlag && finallyClear > finallyIdx)
        // W183（外审 n3）：两处清零必须都带 isSwitching 守卫（被取代协程的 finally 不得提前清新意图的在途态）。
        assertEquals(
            "newConversation 两处 identitySwitching 清零都必须是 if (!switchGate.isSwitching()) 守卫形态",
            2,
            nc.split("if (!switchGate.isSwitching()) _state.update { it.copy(identitySwitching = false) }").size - 1,
        )
    }

    /**
     * W180（窗口语义）：身份切换在途（落盘挂起窗口）send 直接返回 false（输入栏保留草稿，
     * 收口后可重试）；守卫必须在 CAS / startRun 之前，否则 rotate 失败后本轮会拿旧身份 +
     * reset 后空历史继续。IdentitySwitchGate 提供同步态 isSwitching（最新令牌未收口）。
     */
    @Test
    fun sendRejectedWhileIdentitySwitchInFlight() {
        val text = vmSource()
        val sendStart = text.indexOf("fun send(): Boolean")
        val sendEnd = text.indexOf("fun stop()", sendStart)
        assertTrue("send/stop 必须存在", sendStart >= 0 && sendEnd > sendStart)
        val sendBody = text.substring(sendStart, sendEnd)
        val guardIdx = sendBody.indexOf("if (switchGate.isSwitching()) return false")
        val casIdx = sendBody.indexOf("compareAndSet(")
        val startRunIdx = sendBody.indexOf("runGate.startRun()")
        assertTrue(
            "send 必须在 CAS 与 startRun 之前拒绝切换在途 [$guardIdx, $casIdx, $startRunIdx]",
            guardIdx >= 0 && casIdx > guardIdx && startRunIdx > guardIdx,
        )
        assertFalse("send 不得用 runBlocking 等待切换（阻塞主线程最长 5s）", sendBody.contains("runBlocking"))
        val gateSrc = gateSource()
        assertTrue(
            "IdentitySwitchGate.isSwitching 必须看最新令牌是否收口（不得恒真/恒假）",
            gateSrc.contains("fun isSwitching(): Boolean = synchronized(lock) { !latest.done.isCompleted }"),
        )
    }

    private fun vmSource(): String {
        val rel = "src/main/java/com/rickeal/liquidharness/feature/chat/ChatViewModel.kt"
        val source = listOf(File(rel), File("core-chat-state/$rel")).firstOrNull { it.isFile }?.readText()
        assertNotNull("ChatViewModel.kt 不可达——不得静默跳过", source)
        return source!!
    }

    private fun gateSource(): String {
        val rel = "src/main/java/com/rickeal/liquidharness/feature/chat/IdentitySwitchGate.kt"
        val source = listOf(File(rel), File("core-chat-state/$rel")).firstOrNull { it.isFile }?.readText()
        assertNotNull("IdentitySwitchGate.kt 不可达——不得静默跳过", source)
        return source!!
    }
}
