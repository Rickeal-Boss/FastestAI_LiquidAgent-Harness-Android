package com.rickeal.liquidharness.feature.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * W173 压缩指针陈旧快照跨会话 / 跨轮写回的源码钉判据。
 *
 * [ConversationOps.autoCompactOnSettled] 与 [ConversationOps.compressContext] 都在 `launch`
 * 前取 `snapshot = state.value`，随后经 DataStore / `activeEndpoint()` 挂起。挂起期间用户
 * 切新对话（`resetForNewContext` 换新 bubbles 列表）或发下一条消息（bubbles 变新列表），
 * 协程恢复后若无条件 `state.update { it.copy(compression = ...) }`，旧压缩指针会落进新会话。
 *
 * 判据：两个函数体内**每个** `state.update` 块都必须含 `it.bubbles !== snapshot.bubbles`
 * 身份守卫，且守卫位于 `.copy(` 之前。变异（删任一守卫）必红。
 *
 * `ConversationOps` 需 `AppContainer`（Android Context / Keystore）⇒ 无法在 JVM 上造可控
 * 实例，故判据钉在写点源码上（与 `CompressSuccessErrorClearTest` 同型）。
 */
class CompressionSnapshotGuardTest {

    private val source: String by lazy {
        val relative = "core-chat-state/src/main/java/com/rickeal/liquidharness/feature/chat/ConversationOps.kt"
        val root = generateSequence(File("").absoluteFile) { it.parentFile }
            .firstOrNull { File(it, relative).isFile }
            ?: throw AssertionError("ConversationOps.kt not found from " + File("").absolutePath)
        File(root, relative).readText()
    }

    /** 从函数声明行起做花括号配平，抽出函数体（含声明行）。 */
    private fun functionBody(signature: String): String {
        val lines = source.lines()
        val start = lines.indexOfFirst { it.contains(signature) }
            .takeIf { it >= 0 } ?: throw AssertionError("function not found: " + signature)
        var depth = 0
        var seenOpen = false
        val body = StringBuilder()
        for (i in start until lines.size) {
            val line = lines[i]
            body.append(line).append('\n')
            for (ch in line) {
                if (ch == '{') { depth++; seenOpen = true }
                if (ch == '}') depth--
            }
            if (seenOpen && depth == 0) return body.toString()
        }
        throw AssertionError("unterminated function body: " + signature)
    }

    /** 逐个 `state.update` 块抽出「块起始 → 首个 `.copy(`」之间的守卫区。 */
    private fun updateBlocks(body: String): List<String> {
        val token = "state.update"
        val blocks = mutableListOf<String>()
        var from = 0
        while (true) {
            val start = body.indexOf(token, from)
            if (start < 0) break
            val brace = body.indexOf('{', start + token.length)
            assertTrue("state.update without lambda body", brace >= 0)
            val copy = body.indexOf(".copy(", brace + 1)
            assertTrue("state.update without .copy( writeback", copy >= 0)
            blocks += body.substring(start, copy)
            from = copy + 1
        }
        return blocks
    }

    private fun assertGuarded(signature: String, expectedUpdates: Int) {
        val body = functionBody(signature)
        val blocks = updateBlocks(body)
        assertEquals(signature + " state.update count", expectedUpdates, blocks.size)
        blocks.forEachIndexed { index, block ->
            assertTrue(
                signature + " update #" + index + " misses identity guard before .copy(: " + block,
                block.contains("it.bubbles !== snapshot.bubbles") &&
                    block.contains("return@update it"),
            )
        }
    }

    @Test
    fun bothCompressionPathsGuardEveryWriteback() {
        assertGuarded("fun autoCompactOnSettled()", 1)
        assertGuarded("fun compressContext(", 3)
    }

    @Test
    fun noopLedgersGuardedBeforeWriteAndNoDirectPersistChannel() {
        val guardFlat = "if(state.value.bubbles!==snapshot.bubbles)return@launch"
        val auto = functionBody("fun autoCompactOnSettled()")
        val manual = functionBody("fun compressContext(")
        val branches = listOf(
            branchThroughWarn(auto, "val line = \"auto_compact=noop reason=disabled\""),
            branchThroughWarn(auto, "val line = \"auto_compact=noop reason=nothing_to_drop\""),
            branchThroughWarn(auto, "val line = \"auto_compact=noop reason=\" + decision.reason"),
            branchThroughWarn(manual, "if (!outcome.applied) {"),
        )
        for ((idx, seg) in branches.withIndex()) {
            val warnIdx = seg.indexOf("AgentLogStore.warn")
            val identityIdx = seg.indexOf("bubbles !== snapshot.bubbles")
            assertTrue("noop 分支 #$idx 必须保留可见账写点（不得靠删账过守卫钉）", warnIdx >= 0)
            assertTrue(
                "noop 分支 #$idx 的身份守卫必须在写账之前且为真条件：$seg",
                identityIdx in 0 until warnIdx && seg.replace(Regex("\\s+"), "").contains(guardFlat),
            )
        }
        assertEquals("ConversationOps 压缩账不得再经 logs.append 直写双落盘", -1, source.indexOf(".logs.append("))
        assertEquals("旧双出口直写助手必须删除", -1, source.indexOf("private fun persist"))
    }

    private fun branchThroughWarn(body: String, anchor: String): String {
        val start = body.indexOf(anchor)
        assertTrue("noop 锚点不可达（判据非空命中自证）：$anchor", start >= 0)
        val warnIdx = body.indexOf("AgentLogStore.warn", start)
        assertTrue("noop 分支必须含 AgentLogStore.warn：$anchor", warnIdx > start)
        val end = body.indexOf("return@launch", warnIdx)
        assertTrue("noop 分支必须有收尾 return@launch：$anchor", end > warnIdx)
        return body.substring(start, end)
    }
}
