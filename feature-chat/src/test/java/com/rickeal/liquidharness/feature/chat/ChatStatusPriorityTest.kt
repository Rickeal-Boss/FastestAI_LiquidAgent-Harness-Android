package com.rickeal.liquidharness.feature.chat

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * W183（外审 P3-3）：状态行必须「切换态优先」——在途窗口内归约器写入的迟到终态 status
 * 不得盖住「正在切换会话…」，否则发送键已禁用而状态行还是旧文案（可见反馈自相矛盾）。
 * 旧形态 `state.status ?: if (identitySwitching) …` 是 status 优先，回归即红。
 * 判别力边界：文本形态抓不到等价重排（如抽成函数），视觉帧由真机验收兜底（简化治理不回灌截图）。
 */
class ChatStatusPriorityTest {

    @Test
    fun statusLinePutsSwitchingFirst() {
        val rel = "src/main/java/com/rickeal/liquidharness/feature/chat/ChatScreen.kt"
        val source = listOf(File(rel), File("feature-chat/$rel"))
            .firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "ChatScreen.kt 不可达——本钉子不得静默跳过")
        val line = source.lines()
            .firstOrNull { it.contains("ChatStatus.SWITCHING_IDENTITY") && it.contains("identitySwitching") }
        assertTrue(
            line != null && line.trim().startsWith("val status = if (state.identitySwitching)"),
            "状态行必须是 if (state.identitySwitching) SWITCHING_IDENTITY else state.status（切换态优先），实际：$line",
        )
        assertFalse(source.contains("state.status ?: if (state.identitySwitching)"), "不得回退为 status 优先的旧形态")
        // W185（外审 P3-1 g4）：else 分支必须是 state.status——改成 null 会让 RETRYING /
        // WAITING_FIRST_BYTE / CANCELLED_EMPTY / TRUNCATED 四种状态行全部消失。
        assertTrue(
            line != null && line.contains("else state.status"),
            "状态行 else 分支必须是 state.status（不得改 null 丢弃全部运行态提示），实际：$line",
        )
    }

    /**
     * W185（外审 P3-3）：全局切换在途（`identitySwitching`）时三类入口一律不渲染 ——
     * `newConversation` / `branch` / `returnToParent` 的前门本会静默早退（点了没反应），
     * 旧形态菜单项与「新对话」按钮仍亮着可点。null = 宿主不渲染（与既有入口纪律一致）。
     */
    @Test
    fun switchingGatesBranchReturnAndNewConversationEntries() {
        val rel = "src/main/java/com/rickeal/liquidharness/feature/chat/ChatScreen.kt"
        val source = listOf(File(rel), File("feature-chat/$rel"))
            .firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "ChatScreen.kt 不可达——本钉子不得静默跳过")
        for (needle in listOf(
            "onNewConversation = onNewConversation?.takeIf { !state.identitySwitching },",
            "onBranch = onBranchConversation?.takeIf { !state.identitySwitching },",
            "onReturnToParent = onReturnToParent?.takeIf { !state.identitySwitching },",
        )) {
            assertTrue(source!!.contains(needle), "切换在途入口必须传 null（不渲染）：缺 $needle")
        }
    }
}
