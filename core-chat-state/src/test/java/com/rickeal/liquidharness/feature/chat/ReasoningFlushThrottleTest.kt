package com.rickeal.liquidharness.feature.chat

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * W195：思考增量与正文增量共用 120ms 节流窗（源码钉）。
 *
 * 修前 `ChatViewModel.onEvent` 只把 TextDelta 攒进 flushBuffer；ReasoningDelta 走
 * else 分支，每个 token 直接 `_state.update` —— 可配置支持思考流的端点时每 token
 * 一次 StateFlow 发射 + 整页重组（观察项「ReasoningDelta 节流」落地）。
 * 现在思考走独立 reasoningBuffer，flushNow 同窗取两路并一次 `appendDeltas` 落 state；
 * 换会话/失代时必须两路一起清（只清正文会让旧思考漏进新会话）。
 *
 * JVM 无法实例化 ViewModel（同 StreamFlushBufferTest 类头），按仓内源码钉惯例。
 * 变异（删 ReasoningDelta 分支 / flushNow 不取 reasoningBuffer / reset 不清它）必红。
 */
class ReasoningFlushThrottleTest {

    private val source: String by lazy {
        val candidates = listOf(
            "../core-chat-state/src/main/java/com/rickeal/liquidharness/feature/chat/ChatViewModel.kt",
            "core-chat-state/src/main/java/com/rickeal/liquidharness/feature/chat/ChatViewModel.kt",
        )
        candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
            ?: throw AssertionError("ChatViewModel.kt 不可达（源码钉不得静默跳过）")
    }

    @Test
    fun reasoningDeltasAreBufferedAndFlushedTogether() {
        val branch = blockAfter("is AgentEvent.ReasoningDelta ->")
        assertTrue("思考增量必须进 reasoningBuffer（逐 token 直推 state = 退化为旧行为）", branch.contains("reasoningBuffer.append(event.text)"))
        assertTrue("思考增量必须启动/复用 120ms 刷新循环", branch.contains("ensureFlushLoop(generation)"))

        val flush = functionBody("private fun flushNow(generation: Int): Boolean")
        assertTrue("flushNow 必须同时取两路缓冲", flush.contains("flushBuffer.drain()") && flush.contains("reasoningBuffer.drain()"))
        assertTrue("同窗两路必须一次 appendDeltas 落 state（两次 update = 双发射）", flush.contains("EventReducer.appendDeltas(it, chunk, reasoning)"))
        assertTrue("空窗判据必须同时看两路", flush.contains("chunk.isEmpty() && reasoning.isEmpty()"))

        val reset = functionBody("private fun resetForNewContext()")
        assertTrue("换上下文必须清 reasoningBuffer（残段不得漏进新会话）", reset.contains("reasoningBuffer.clear()"))
        assertTrue("失代路径必须清 reasoningBuffer", flush.contains("reasoningBuffer.clear()"))
    }

    /**
     * W196：① 刷新间隔走 `StreamFlushBuffer.nextDelayMillis`（长回答自适应；固定 120ms 常量下线）；
     * ② 技能名有重读口 —— init 与 run 收尾都调 `refreshSkillNames`（对话页重入由 ChatRoute 调），
     *    新建 / 停用技能后 `/`、`@` 白名单不再等到进程重启才更新。
     * 必红变异：`delay(...)` 改回固定常量 / 删掉收尾处的 `refreshSkillNames()` ⇒ 对应断言红。
     */
    @Test
    fun adaptiveFlushIntervalAndSkillNameRefreshAreWired() {
        val loop = functionBody("private fun ensureFlushLoop(generation: Int)")
        assertTrue("刷新间隔必须走自适应函数", loop.contains("delay(StreamFlushBuffer.nextDelayMillis("))
        assertTrue("思考长度也必须计入自适应间隔（W197：纯思考流不得固定 120ms）", loop.contains("streaming.reasoning.length"))
        assertTrue("固定 120ms 常量必须下线", !source.contains("FLUSH_INTERVAL_MS"))

        val refresh = functionBody("suspend fun refreshSkillNames()")
        assertTrue("重读口必须经唯一加载函数", refresh.contains("ChatSkillInput.loadSkillNames(container)"))
        val callSites = Regex("viewModelScope.launch \\{ refreshSkillNames\\(\\) \\}").findAll(source).count()
        assertTrue("init 与 run 收尾都必须重读技能名，实际调用点=$callSites", callSites >= 2)
    }

    private fun functionBody(header: String): String {
        val start = source.indexOf(header)
        assertNotNull("找不到「$header」（源码不可达或被改名）", start.takeIf { it >= 0 })
        val open = source.indexOf('{', start)
        assertTrue("「$header」后找不到函数体", open > start)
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
        throw AssertionError("「$header」函数体未闭合")
    }

    private fun blockAfter(marker: String): String {
        val start = source.indexOf(marker)
        assertTrue("找不到分支「$marker」", start >= 0)
        val open = source.indexOf('{', start)
        assertTrue("分支「$marker」后无块体", open > start)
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
        throw AssertionError("分支「$marker」块体未闭合")
    }
}
