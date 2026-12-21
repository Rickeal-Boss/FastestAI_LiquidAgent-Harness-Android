package com.rickeal.liquidharness.feature.chat

import com.rickeal.liquidharness.core.chat.ChatBubble
import com.rickeal.liquidharness.core.model.AgentMode
import com.rickeal.liquidharness.core.model.Role
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W123：父对话链接状态机（分支单向门收口）的 JVM 判据。
 *
 * 防的失真：
 * 1. **链接该在时不在**（stash 后 `canReturn` 仍 false ⇒ 菜单永不出现）；
 * 2. **链接不该在时还在**（新对话未切断 ⇒ 跨沙箱回退到旧沙箱）；
 * 3. **peek/clear 时序**：回退落盘失败必须保留链接（可重试），成功才切断 ——
 *    若误用 take 语义，失败一次父对话就永久丢失。
 */
class ParentContextTest {

    private fun stashedBubbles() = listOf(
        ChatBubble(id = "b0", role = Role.USER, text = "parent question"),
        ChatBubble(id = "b1", role = Role.MODEL, text = "parent answer"),
    )

    @Test
    fun freshContextHasNoParent() {
        assertFalse(ParentContext().canReturn.value)
        assertNull(ParentContext().peek())
    }

    @Test
    fun stashMakesParentAvailableWithSnapshot() {
        val ctx = ParentContext()
        ctx.stash(identity = ConversationIdentityFixture.A, bubbles = stashedBubbles(), compression = null, mode = AgentMode.AGENT)

        assertTrue(ctx.canReturn.value)
        val parent = ctx.peek()!!
        assertEquals(ConversationIdentityFixture.A, parent.identity)
        assertEquals(2, parent.bubbles.size)
        assertEquals("parent question", parent.bubbles[0].text)
        assertEquals(AgentMode.AGENT, parent.mode)
    }

    @Test
    fun reBranchOverwritesToLatestParent() {
        val ctx = ParentContext()
        ctx.stash(identity = ConversationIdentityFixture.A, bubbles = emptyList(), compression = null, mode = AgentMode.ASK)
        ctx.stash(identity = ConversationIdentityFixture.B, bubbles = emptyList(), compression = null, mode = AgentMode.AGENT)

        assertEquals(ConversationIdentityFixture.B, ctx.peek()!!.identity)
    }

    @Test
    fun clearCutsTheLink() {
        val ctx = ParentContext()
        ctx.stash(identity = ConversationIdentityFixture.A, bubbles = emptyList(), compression = null, mode = AgentMode.AGENT)
        ctx.clear()

        assertFalse(ctx.canReturn.value)
        assertNull(ctx.peek())
    }

    /** 回退失败保留链接：peek 不消耗，clear 只由「回退成功」路径调用。 */
    @Test
    fun peekDoesNotConsumeAndFailedRestoreCanRetry() {
        val ctx = ParentContext()
        ctx.stash(identity = ConversationIdentityFixture.A, bubbles = stashedBubbles(), compression = null, mode = AgentMode.AGENT)

        assertEquals(ConversationIdentityFixture.A, ctx.peek()!!.identity)
        assertEquals(ConversationIdentityFixture.A, ctx.peek()!!.identity)
        assertTrue(ctx.canReturn.value)
    }

    /** canReturn 是 StateFlow：UI collect 语义（stash 后首个值即 true）。 */
    @Test
    fun canReturnIsObservableStateFlow() = runBlocking {
        val ctx = ParentContext()
        assertFalse(ctx.canReturn.first())

        ctx.stash(identity = ConversationIdentityFixture.A, bubbles = emptyList(), compression = null, mode = AgentMode.AGENT)
        assertTrue(ctx.canReturn.first())

        ctx.clear()
        assertFalse(ctx.canReturn.first())
    }

    /** 压缩指针随暂存保留（回退后压缩区不丢）。 */
    @Test
    fun compressionPointerIsStashed() {
        val ctx = ParentContext()
        val compression = com.rickeal.liquidharness.core.chat.SessionCompression(
            headBubbleCount = 4,
            droppedFromId = "b4",
            droppedToId = "b9",
            summaryText = "summary",
            droppedBubbleCount = 6,
            savingTokens = 100,
        )
        ctx.stash(identity = ConversationIdentityFixture.A, bubbles = stashedBubbles(), compression = compression, mode = AgentMode.AGENT)

        assertEquals(compression, ctx.peek()!!.compression)
    }

    /** 测试夹具：身份是纯数据类，直接构造（不走 newId，保证断言确定性）。 */
    private object ConversationIdentityFixture {
        val A = com.rickeal.liquidharness.core.model.ConversationIdentity(
            conversationId = "a".repeat(32),
            sandboxId = "s".repeat(32),
            createdAtMillis = 1_700_000_000_000,
        )
        val B = com.rickeal.liquidharness.core.model.ConversationIdentity(
            conversationId = "b".repeat(32),
            sandboxId = "s".repeat(32),
            createdAtMillis = 1_700_000_001_000,
        )
    }
}
