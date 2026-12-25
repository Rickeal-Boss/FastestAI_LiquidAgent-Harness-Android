package com.rickeal.liquidharness.feature.chat

import java.io.File
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** W174：新会话 rotate / 分支身份切换在途窗口内发送必须先等切换收口，再快照 sandboxId。 */
class IdentitySwitchJoinTest {

    @Test
    fun runOnceAwaitsIdentitySwitchBeforeSnapshottingIdentity() {
        val rel = "src/main/java/com/rickeal/liquidharness/feature/chat/ChatViewModel.kt"
        val source = listOf(File(rel), File("core-chat-state/$rel")).firstOrNull { it.isFile }?.readText()
        assertNotNull("ChatViewModel.kt 不可达——不得静默跳过", source)
        val text = source!!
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
        val gateRel = "src/main/java/com/rickeal/liquidharness/feature/chat/IdentitySwitchGate.kt"
        val gateSrc = listOf(File(gateRel), File("core-chat-state/$gateRel")).firstOrNull { it.isFile }?.readText()
        assertTrue("currentDone 必须返回当前真实在途 token 的 Deferred（不得恒已完成）", gateSrc!!.contains("synchronized(lock) { latest.done }"))
        assertTrue("branch 与 restoreParent 必须同样走共享 switchGate.run", branch!!.split("switchGate.run(token)").size - 1 >= 2)

        // W176：发送侧等身份提交必须走 awaitCurrent（可单测函数，超时语义有行为判据兜底），
        // 不得回退成内联 withTimeoutOrNull 或同步阻塞包裹（runBlocking 会阻塞主线程最长 5s）。
        assertTrue(
            "runOnce 必须消费 switchGate.awaitCurrent()（超时行为判据见 IdentitySwitchGateTest）",
            text.contains("switchGate.awaitCurrent()"),
        )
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
        val actionEnd = text.indexOf("}) {\n                true ->", actionStart)
        val restoreIdx = text.indexOf("if (!saved)", actionStart)
        assertTrue(
            "失败恢复必须在 action 内（token.done 在 finally 才释放 ⇒ 等待方醒来时 UI 已一致）",
            actionStart >= 0 && restoreIdx > actionStart && actionEnd > restoreIdx,
        )
        assertTrue(
            "超时必须给用户可见错误（不得静默 return）",
            text.contains("errorMessage = IDENTITY_SWITCH_TIMEOUT"),
        )
    }
}
