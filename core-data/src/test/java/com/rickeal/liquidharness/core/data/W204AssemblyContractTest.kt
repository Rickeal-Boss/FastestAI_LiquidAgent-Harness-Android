package com.rickeal.liquidharness.core.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W204 装配级契约：会话级沉淀授权的**生产装配形态**钉。
 *
 * 行为测（`SessionOriginMemoryStoreTest`）钉的是 wrapper 自身的覆写与动态性，不读
 * AppContainer / ChatViewModel；本类钉两处装配写点——任一回退（per-session 实例退回
 * 裸 FileMemoryStore、runOnce 不再写 memoryOrigin），1659 判据 + 29 守卫仍全绿，而
 * 模型写的记忆 conversationId 恒为空串（W201 观察②的溯源通道静默关闭）。形态参照
 * [W201AssemblyContractTest] 的 readSource 钉，相对路径（w46 禁绝对盘符路径）。
 */
class W204AssemblyContractTest {

    @Test
    fun sessionMemoryIsWrappedAndRunOnceTagsConversationOrigin() {
        val appSrc = readSource("core-data/src/main/java/com/rickeal/liquidharness/core/data/AppContainer.kt")
        assertEquals(
            "per-session 记忆实例必须包 SessionOriginMemoryStore（恰 1 处：全局实例不包，设置页写路径维持空串）",
            1,
            appSrc.split("SessionOriginMemoryStore(").size - 1,
        )
        val vmSrc = readSource("core-chat-state/src/main/java/com/rickeal/liquidharness/feature/chat/ChatViewModel.kt")
        assertEquals(
            "runOnce 必须在 runIdentity 快照后写 memoryOrigin.conversationId（恰 1 处：唯一同时持有 runIdentity 与 container 的启动点）",
            1,
            vmSrc.split("memoryOrigin.conversationId =").size - 1,
        )
        // W205 订正（报告2 P3-2）：只数写点数不够 —— 右值回退成 `= ""`（q2）/ `{ "" }`（q3）
        // 形态时计数不变而溯源语义全丢，补右值 contains 断言钉死。
        assertTrue(
            "ChatViewModel 侧必须把 runIdentity.conversationId 写入 memoryOrigin（右值钉，回退 = \"\" 必红）",
            vmSrc.contains("container.memoryOrigin.conversationId = runIdentity.conversationId"),
        )
        assertTrue(
            "AppContainer 侧 origin 供给函数必须读 memoryOrigin.conversationId（右值钉，回退 { \"\" } 必红）",
            appSrc.contains(") { memoryOrigin.conversationId }"),
        )
    }

    private fun readSource(rel: String): String {
        val candidates = listOf(File(rel), File("../$rel"))
        val f = candidates.firstOrNull { it.isFile } ?: throw AssertionError("源码不可达：$rel")
        return f.readText()
    }
}
