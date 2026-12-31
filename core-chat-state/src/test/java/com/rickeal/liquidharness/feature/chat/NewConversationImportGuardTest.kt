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
     * W185（外审次要项）/ W186（外审 P3-1、g5）：`importConversation` 必须感知 reset 是否执行 ——
     * `newConversation` 在切换在途会早退（不 reset），旧形态 `reset()` 后照样写气泡 = 把导入题面
     * 写进未重置的会话（与 W184 F1 同型串台）。修复 = reset 返回 Boolean；false 时不写气泡、
     * 落 warn 账并 `return false`（真正退出，不得继续落到写气泡）+ 成功返回 true。
     */
    @Test
    fun importConversationSkipsBubblesWhenResetSkipped() {
        val rel = "src/main/java/com/rickeal/liquidharness/feature/chat/ConversationOps.kt"
        val src = readSource(rel)
        assertTrue("ConversationOps.kt 不可达——不得静默跳过", src.isNotEmpty())
        val funIdx = src.indexOf("fun importConversation(messages: List<ChatMessage>, reset: () -> Boolean): Boolean {")
        assertTrue("importConversation 必须以 Boolean-returning reset 为参数并返回 Boolean（W185/W186）", funIdx >= 0)
        val body = braceBlock(src, funIdx)
        val gateIdx = body.indexOf("if (!reset()) {")
        val warnIdx = body.indexOf("AgentLogStore.warn(\"session import dropped: identity switching\")")
        val writeIdx = body.indexOf("state.update { it.copy(bubbles = messages.toChatBubbles()) }")
        val retFalseIdx = body.indexOf("return false", gateIdx.coerceAtLeast(0))
        // W186（外审 g5）：门控块必须真的退出——钉 return false 位置（缺 return = warn 后继续写气泡）。
        assertTrue(
            "reset 返回 false 时必须先 warn 再 return false 退出且早于写气泡 [$gateIdx,$warnIdx,$retFalseIdx,$writeIdx]",
            gateIdx > 0 && warnIdx > gateIdx && retFalseIdx > warnIdx && retFalseIdx < writeIdx,
        )
        // W187（外审 g1）：只钉「warn 后、写气泡前」不够——return false 必须真在 if (!reset()) 门控块内
        // （挪到 } 之后 = 非空导入 reset 照做后恒 return false、切换翻转反复 reset、导入永不上屏）。
        val gateBlock = braceBlock(body, gateIdx)
        val gateWarn = gateBlock.indexOf("AgentLogStore.warn(\"session import dropped: identity switching\")")
        val gateRet = gateBlock.indexOf("return false")
        assertTrue(
            "return false 必须位于 if (!reset()) 门控块内且在 warn 之后 [$gateWarn,$gateRet]",
            gateWarn >= 0 && gateRet > gateWarn,
        )
        assertTrue(
            "空列表按已消费返回 true（调用方必须清待导，不得永久保留）",
            body.indexOf("if (messages.isEmpty()) return true") in 0 until gateIdx,
        )
        assertTrue("物化成功路径必须返回 true", body.indexOf("return true", writeIdx) > writeIdx)
        val vm = readSource("src/main/java/com/rickeal/liquidharness/feature/chat/ChatViewModel.kt")
        val vmBody = vm.substringAfter("fun newConversation(): Boolean {").substringBefore("fun branchConversation")
        assertTrue(
            "newConversation 切换在途早退必须 return false（缺省 true 会让导入侧误以为已 reset；须在函数体内钉住）",
            vmBody.contains("if (switchGate.isSwitching()) return false"),
        )
        assertTrue(
            "newConversation 必须显式 return true（非早退路径）",
            vmBody.contains("return true"),
        )
        assertTrue(
            "ChatViewModel.importConversation 必须回传 Boolean（ChatRoute 据此决定是否清待导）",
            vm.contains("fun importConversation(messages: List<ChatMessage>): Boolean"),
        )
        // W187（外审 g3）：只钉签名不够——必须是表达式体直接回传 ops 结果（块体恒 return true =
        // 切换在途被丢弃后 ChatRoute 仍清信箱、永不重试，W186 P3-1 原样回归）。
        val flatVm = vm.replace(Regex("\\s+"), " ")
        assertTrue(
            "ChatViewModel.importConversation 必须 = ops.importConversation(messages) { newConversation() }（不得块体恒 true）",
            flatVm.contains("fun importConversation(messages: List<ChatMessage>): Boolean = ops.importConversation(messages) { newConversation() }"),
        )
    }

    /** W186（外审 P3-1）：ChatRoute 消费导入必须按结果清信箱——切换在途丢弃（false）保留待导，switching 收口后重试。 */
    @Test
    fun chatRouteKeepsPendingImportWhenDroppedAndRetriesOnSwitch() {
        val route = listOf(
            File("../app-ui/src/main/java/com/rickeal/liquidharness/ui/ChatRoute.kt"),
            File("app-ui/src/main/java/com/rickeal/liquidharness/ui/ChatRoute.kt"),
        ).firstOrNull { it.isFile }?.readText()
        assertTrue("ChatRoute.kt 不可达——不得静默跳过", route != null && route.isNotEmpty())
        val switchingIdx = route!!.indexOf("val switching = state.identitySwitching")
        val effectIdx = route.indexOf("LaunchedEffect(imported, switching)", switchingIdx.coerceAtLeast(0))
        val guardIdx = route.indexOf("if (imported == null || switching) return@LaunchedEffect", effectIdx.coerceAtLeast(0))
        val retryIdx = route.indexOf("if (viewModel.importConversation(imported)) pendingImport.value = null", effectIdx.coerceAtLeast(0))
        assertTrue(
            "ChatRoute 必须以 switching 为重试键：切换在途不清信箱、收口后重试、仅消费成功（true）才清 " +
                "[$switchingIdx,$effectIdx,$guardIdx,$retryIdx]",
            switchingIdx >= 0 && effectIdx > switchingIdx && guardIdx > effectIdx && retryIdx > guardIdx,
        )
    }

    private fun braceBlock(source: String, from: Int): String {
        val open = source.indexOf('{', from)
        assertTrue("找不到函数体起点（from=$from）", from >= 0 && open >= 0)
        var depth = 0
        for (i in open until source.length) {
            when (source[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return source.substring(open, i + 1)
                }
            }
        }
        throw AssertionError("函数体未闭合")
    }
}
