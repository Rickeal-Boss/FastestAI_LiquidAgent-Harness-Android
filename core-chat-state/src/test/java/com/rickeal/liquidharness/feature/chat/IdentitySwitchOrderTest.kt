package com.rickeal.liquidharness.feature.chat

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * W187（外审 P3-3）：`identitySwitching = true` 必须先于 `switchGate.begin()`。
 *
 * `ChatRoute` 以 `state.identitySwitching` 为导入重试键；`newConversation` 在 `switchGate.isSwitching()`
 * 真时早退返回 false。若窗口内 `isSwitching()==true` 而 flag 未置，丢弃的导入不会在收口时重启（永久挂起）。
 * 三个拨代次入口（新对话 / 分支 / 回到父对话）逐一源码钉住顺序。
 */
class IdentitySwitchOrderTest {

    private fun readSource(rel: String): String =
        listOf(File(rel), File("core-chat-state/$rel")).firstOrNull { it.isFile }?.readText() ?: ""

    private fun assertFlagBeforeBegin(src: String, anchor: String) {
        val funIdx = src.indexOf(anchor)
        assertTrue("找不到 $anchor —— 不得静默跳过", funIdx >= 0)
        val open = src.indexOf('{', funIdx)
        var depth = 0
        var end = -1
        for (i in open until src.length) {
            when (src[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) {
                        end = i
                        break
                    }
                }
            }
        }
        assertTrue("$anchor 函数体未闭合", end > open)
        val body = src.substring(open, end + 1)
        val flagIdx = body.indexOf("identitySwitching = true")
        val beginIdx = body.indexOf("val token = switchGate.begin()")
        assertTrue(
            "$anchor 必须先置 identitySwitching = true 再 switchGate.begin() [$flagIdx,$beginIdx]",
            flagIdx >= 0 && beginIdx > flagIdx,
        )
    }

    @Test
    fun identitySwitchingFlagPrecedesGateBeginAtEveryEntry() {
        val vm = readSource("src/main/java/com/rickeal/liquidharness/feature/chat/ChatViewModel.kt")
        assertTrue("ChatViewModel.kt 不可达", vm.isNotEmpty())
        assertFlagBeforeBegin(vm, "fun newConversation(): Boolean {")
        val op = readSource("src/main/java/com/rickeal/liquidharness/feature/chat/BranchReturnOps.kt")
        assertTrue("BranchReturnOps.kt 不可达", op.isNotEmpty())
        assertFlagBeforeBegin(op, "fun branch() {")
        assertFlagBeforeBegin(op, "fun returnToParent() {")
    }
}
