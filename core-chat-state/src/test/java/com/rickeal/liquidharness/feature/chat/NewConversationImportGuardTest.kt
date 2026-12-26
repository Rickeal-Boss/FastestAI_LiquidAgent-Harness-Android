package com.rickeal.liquidharness.feature.chat

import java.io.File
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W184 两处收口的判据（源码钉 —— `ChatViewModel` / `ConversationOps` 依赖 `AppContainer`，
 * JVM 无法实例化；形态与顺序由本文件钉住，行为由变异自证）。
 *
 * ## F1：导入题面不得被身份落盘失败覆盖
 *
 * `importConversation` 复用 `newConversation()` 作 reset：reset 之后同步写入导入题面
 * （气泡引用被换掉）。若 `rotate` 落盘失败，旧恢复分支会把 `previous.bubbles` 写回去
 * —— 用户看到「导入成功」然后内容静默变回旧会话。修复 = 失败恢复加 bubbles 引用守卫：
 * 气泡已被导入换引用时只报错、不恢复；errorMessage 照写（身份失败任何场景都必须可见）。
 *
 * ## F2：已压缩态的自动压缩评估提前退出
 *
 * `autoCompactOnSettled` 在 `snapshot.compression != null` 时 `shouldApply` 必然
 * already_compressed 拒绝——旧路径仍先跑 `compressBubbles`（长对话 O(n) 映射 + token
 * 估算，百 ms 级 CPU）与 3 次 DataStore/端点 IO 再被拒绝。提前退出必须**在 scope.launch
 * 之前**（即 compressBubbles 之前），且落账行 `reason=already_compressed` 保留
 * （「每次评估必落可见账」契约，不静默）。
 */
class NewConversationImportGuardTest {

    /** 仓根解析：测试工作目录可能是模块目录或仓根（与 BranchReturnOpsTest 同款双路径）。 */
    private fun readSource(rel: String): String =
        listOf(File(rel), File("core-chat-state/$rel")).firstOrNull { it.isFile }?.readText() ?: ""

    /** F1：newConversation 失败恢复的 bubbles 引用守卫（形态 + 捕获顺序）。 */
    @Test
    fun newConversationRestoreIsGuardedAgainstImportedBubbles() {
        val rel = "src/main/java/com/rickeal/liquidharness/feature/chat/ChatViewModel.kt"
        val src = readSource(rel)
        assertTrue("ChatViewModel.kt 不可达——不得静默跳过", src.isNotEmpty())
        val funIdx = src.indexOf("fun newConversation(): Boolean {")
        assertTrue("newConversation 必须存在且返回 Boolean（W185：导入侧感知未 reset）", funIdx >= 0)
        val resetIdx = src.indexOf("resetForNewContext()", funIdx)
        val resetBubblesIdx = src.indexOf("val resetBubbles = _state.value.bubbles", funIdx)
        val switchingIdx = src.indexOf("_state.update { it.copy(identitySwitching = true) }", funIdx)
        assertTrue(
            "resetBubbles 必须在 resetForNewContext 之后、identitySwitching 置位之前捕获 [$resetIdx,$resetBubblesIdx,$switchingIdx]",
            resetIdx >= 0 && resetBubblesIdx > resetIdx && switchingIdx > resetBubblesIdx,
        )
        val guardIdx = src.indexOf("it.bubbles !== resetBubbles", funIdx)
        val prevBubblesIdx = src.indexOf("bubbles = previous.bubbles", funIdx)
        assertTrue(
            "失败恢复必须有 bubbles 引用守卫（it.bubbles !== resetBubbles）且先于旧气泡恢复 [$guardIdx,$prevBubblesIdx]",
            guardIdx >= 0 && prevBubblesIdx > guardIdx,
        )
        // 守卫与恢复必须在同一 _state.update 块内（errorMessage 照写由块内收口保证）。
        val updateStart = src.lastIndexOf("_state.update {", guardIdx)
        assertTrue("守卫必须在 _state.update 块内（块开始紧邻守卫之前）", updateStart >= 0 && updateStart < guardIdx)
        // W185（外审 P3-1 g2）：恢复结果必须写回 state——restored 计算后丢弃 = 普通「新对话」
        // 失败时旧会话气泡/压缩指针/模式全部不恢复（W176/W180 恢复语义整段失效、停在空白页）。
        val restoredIdx = src.indexOf("val restored = if (it.bubbles !== resetBubbles)", funIdx)
        val restoredUsedIdx = src.indexOf("restored.copy(errorMessage = IDENTITY_SAVE_FAILED)", funIdx)
        assertTrue(
            "restored 必须作为 update 结果写回（restored.copy 收尾，不得计算后丢弃）[$restoredIdx,$restoredUsedIdx]",
            restoredIdx >= 0 && restoredUsedIdx > restoredIdx,
        )
        // restored 必须与守卫同块（update 内收尾 = 写回 state）。
        assertTrue("restored 收尾必须在守卫所在 _state.update 块内", restoredUsedIdx > updateStart)
    }

    /** F2：alreadyCompressed 提前退出在 launch 之前 + 落账行保留。 */
    @Test
    fun autoCompactAlreadyCompressedExitsBeforeLaunchWithLedger() {
        val rel = "src/main/java/com/rickeal/liquidharness/feature/chat/ConversationOps.kt"
        val src = readSource(rel)
        assertTrue("ConversationOps.kt 不可达——不得静默跳过", src.isNotEmpty())
        val funIdx = src.indexOf("fun autoCompactOnSettled() {")
        assertTrue("autoCompactOnSettled 必须存在", funIdx >= 0)
        val emptyIdx = src.indexOf("snapshot.bubbles.isEmpty()", funIdx)
        val compressedIdx = src.indexOf("if (snapshot.compression != null) {", funIdx)
        val launchIdx = src.indexOf("scope.launch {", funIdx)
        assertTrue(
            "alreadyCompressed 早退必须在 bubbles 空判之后、scope.launch（compressBubbles）之前 [$emptyIdx,$compressedIdx,$launchIdx]",
            emptyIdx >= 0 && compressedIdx > emptyIdx && launchIdx > compressedIdx,
        )
        val earlyLedger = src.indexOf("\"auto_compact=noop reason=already_compressed\"", funIdx)
        assertTrue(
            "提前退出必须保留 already_compressed 落账（不静默）",
            earlyLedger in compressedIdx until launchIdx,
        )
        // 早退分支不得触发 compressBubbles：launch 之前不得出现压缩调用。
        val beforeLaunch = src.substring(funIdx, launchIdx)
        assertTrue(
            "提前退出路径不得跑 compressBubbles（性能点：长对话白跑百 ms 级 CPU）",
            !beforeLaunch.contains("compressBubbles("),
        )
        // W185（外审 P3-1 g1）：早退块必须真的退出——块内缺 return = 落账后继续落到
        // scope.launch 跑完整压缩（每次 settled 两条 already_compressed 账 + 白跑原样回归）。
        assertTrue(
            "提前退出块内必须含 return（落账后不得继续落到 scope.launch）",
            src.substring(compressedIdx, launchIdx).contains("return"),
        )
    }

    /**
     * W185（外审次要项）：`importConversation` 必须感知 reset 是否执行 —— `newConversation`
     * 在切换在途会早退（不 reset），旧形态 `reset()` 后照样写气泡 = 把导入题面写进未重置的会话
     * （与 W184 F1 同型串台）。修复 = reset 返回 Boolean；false 时不写气泡并落 warn 账。
     */
    @Test
    fun importConversationSkipsBubblesWhenResetSkipped() {
        val rel = "src/main/java/com/rickeal/liquidharness/feature/chat/ConversationOps.kt"
        val src = readSource(rel)
        assertTrue("ConversationOps.kt 不可达——不得静默跳过", src.isNotEmpty())
        val funIdx = src.indexOf("fun importConversation(messages: List<ChatMessage>, reset: () -> Boolean) {")
        assertTrue("importConversation 必须以 Boolean-returning reset 为参数（W185）", funIdx >= 0)
        val gateIdx = src.indexOf("if (!reset()) {", funIdx)
        val writeIdx = src.indexOf("state.update { it.copy(bubbles = messages.toChatBubbles()) }", funIdx)
        assertTrue(
            "reset() 返回 false（切换在途未 reset）时必须在写气泡之前早退 [$gateIdx,$writeIdx]",
            gateIdx > funIdx && writeIdx > gateIdx,
        )
        assertTrue(
            "reset 未执行必须落 warn 账（不静默丢弃）",
            src.indexOf("session import dropped: identity switching", gateIdx) in gateIdx until writeIdx,
        )
        val vm = readSource("src/main/java/com/rickeal/liquidharness/feature/chat/ChatViewModel.kt")
        val body = vm.substringAfter("fun newConversation(): Boolean {").substringBefore("fun branchConversation")
        assertTrue(
            "newConversation 切换在途早退必须 return false（缺省 true 会让导入侧误以为已 reset；须在函数体内钉住）",
            body.contains("if (switchGate.isSwitching()) return false"),
        )
        assertTrue(
            "newConversation 必须显式 return true（非早退路径）",
            body.contains("return true"),
        )
    }
}
