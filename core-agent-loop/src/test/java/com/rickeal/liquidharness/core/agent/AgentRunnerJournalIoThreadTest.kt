@file:OptIn(ExperimentalCoroutinesApi::class)

package com.rickeal.liquidharness.core.agent

import com.rickeal.liquidharness.core.agent.journal.AgentRunJournal
import com.rickeal.liquidharness.core.agent.loop.FakeEngine
import com.rickeal.liquidharness.core.agent.loop.testRequest
import java.io.File
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W191：run journal 的 `runStarted` / `runSettled` 落盘不得在调用方（生产 Main）线程同步执行，
 * 且 `runSettled` 必须在 `NonCancellable` 下收敛（取消收尾也必落 settled 再解锁 runMutex）。
 */
class AgentRunnerJournalIoThreadTest {

    @Test
    fun journalSinkRunsOffCollectorThreadAndPairingHolds() {
        val collectorThreadName = "w191-journal-collector"
        val executor = Executors.newSingleThreadExecutor { r -> Thread(r, collectorThreadName) }
        val dispatcher = executor.asCoroutineDispatcher()
        val lines = ConcurrentLinkedQueue<String>()
        val threads = ConcurrentLinkedQueue<String>()
        try {
            val journal = AgentRunJournal(sink = { line ->
                lines.add(line)
                threads.add(Thread.currentThread().name)
            })
            val runner = AgentRunner(
                engine = FakeEngine(scripts = listOf(FakeEngine.textOnly("ok"))),
                journal = journal,
            )
            runBlocking {
                withContext(dispatcher) {
                    runner.run(testRequest()).collect { }
                }
            }
        } finally {
            executor.shutdownNow()
        }

        assertEquals("正控：run_started 恰好落 1 次（判据非空行使）", 1, lines.count { it.startsWith("run_started") })
        assertEquals("run_settled 恰好落 1 次", 1, lines.count { it.startsWith("run_settled") })
        assertEquals("sink 调用次数与行数一致", lines.size, threads.size)
        assertTrue(
            "journal sink 不得在 collector（生产 Main）线程同步执行（实测线程：${threads.toSet()}）",
            threads.isNotEmpty() && threads.none { it == collectorThreadName },
        )

        val rel = "src/main/java/com/rickeal/liquidharness/core/agent/AgentRunner.kt"
        val src = listOf(File(rel), File("core-agent-loop/$rel")).firstOrNull { it.isFile }?.readText()
            ?: throw AssertionError("AgentRunner.kt 不可达")
        assertTrue("runStarted 必须切到 Dispatchers.IO", src.contains("withContext(Dispatchers.IO) { journal?.runStarted("))
        val ncIdx = src.indexOf("withContext(NonCancellable + Dispatchers.IO)")
        val settledIdx = src.indexOf("journal?.runSettled(", ncIdx)
        assertTrue(
            "runSettled 必须在 NonCancellable + Dispatchers.IO 下落盘（取消时防异常中断锁释放）",
            ncIdx >= 0 && settledIdx > ncIdx && settledIdx - ncIdx < 200,
        )
    }
}
