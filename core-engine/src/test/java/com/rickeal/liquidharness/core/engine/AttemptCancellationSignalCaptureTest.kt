package com.rickeal.liquidharness.core.engine

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * `AttemptCancellation.cancel()` 停止信号捕获时序判据（W173 F4）。
 *
 * 旧实现在 `synchronized(lock)` 外读 `@Volatile stopSignal` 并 `complete(Unit)`：若
 * `resetForNewRun()` 在释放锁后、complete 前执行，旧 cancel 会完成**新 run** 的 stopSignal。
 * 修复是在锁内捕获 `val signal = stopSignal`，锁外仅 `signal.complete(Unit)`。
 *
 * 该窗口依赖锁释放与 volatile 读之间的线程调度，JVM 单测无法无注入地可靠复现，
 * 故按仓内源码钉惯例（见 `McpSyncIoDispatchTest`）钉 `cancel()` 函数体的捕获位置；
 * 并补 `resetForNewRun` 后信号不粘滞的行为判据。变异（改回读成员字段）必红。
 */
class AttemptCancellationSignalCaptureTest {

    @Test
    fun cancelCapturesStopSignalInsideLockAndCompletesItOutside() {
        val body = functionBody("fun cancel()")
        val syncStart = body.indexOf("synchronized(lock) {")
        assertTrue("cancel() 必须有 synchronized(lock) 块", syncStart >= 0)
        val syncBlock = balancedBlock(body, syncStart + "synchronized(lock) ".length)
        assertTrue(
            "stopSignal 必须在 synchronized(lock) 内捕获，否则 resetForNewRun 可插在捕获前",
            syncBlock.contains("val signal = stopSignal"),
        )
        val tail = body.substringAfter(syncBlock)
        assertTrue(
            "锁外必须完成捕获到的 signal，而不是重新读成员字段",
            tail.contains("signal.complete(Unit)") && !body.contains("stopSignal.complete(Unit)"),
        )

        val gate = AttemptCancellation()
        gate.cancel()
        gate.resetForNewRun()
        assertTrue(
            "resetForNewRun 之后旧 cancel 不得完成新 run 的 stopSignal",
            !runBlocking { gate.awaitStopDuringBackoff(20L) },
        )
    }

    /** 截取从 [header] 起的整个函数体（花括号配平）。 */
    private fun functionBody(header: String): String {
        val source = readSource()
        val start = source.indexOf(header)
        assertTrue("找不到「$header」—— 本钉子不得静默跳过", start >= 0)
        return balancedBlock(source, source.indexOf('{', start))
    }

    /** 从 [open] 处 '{' 起做花括号配平，返回整个块（含首尾花括号）。 */
    private fun balancedBlock(source: String, open: Int): String {
        assertTrue("找不到函数体起始 '{'", open >= 0 && source[open] == '{')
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
        throw AssertionError("函数体未闭合（花括号不配平）")
    }

    private fun readSource(): String {
        val rel = "src/main/java/com/rickeal/liquidharness/core/engine/AttemptCancellation.kt"
        val candidates = listOf(rel, "core-engine/$rel")
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull("AttemptCancellation.kt 源码不可达（已试 $candidates）", source)
        return source!!
    }
}
