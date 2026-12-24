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
        val joinIdx = text.indexOf("switchGate.currentDone().await()", readyIdx)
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
    }
}
