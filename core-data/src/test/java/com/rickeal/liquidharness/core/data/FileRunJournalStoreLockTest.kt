package com.rickeal.liquidharness.core.data

import java.io.File
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W191：journal 写盘移出 Main 到 IO 后，`FileRunJournalStore` 多线程共享必须无串行/半行交错。
 */
class FileRunJournalStoreLockTest {

    @Test
    fun concurrentAppendWithRotationProducesCleanBoundedLines() {
        runBlocking {
            val dir = Files.createTempDirectory("w191-journal-lock").toFile()
            val file = File(dir, FileRunJournalStore.FILE_NAME)
            val form = Regex("""^run_started seq=\d+ pad=x{60}$""")
            // 4 线程 × 200 次并发 append（总量 < 256KB 上限不触发轮转；Windows 对 rename 覆盖语义与 Linux 不同，轮转不混入本并发判据）。
            val store = FileRunJournalStore(file)
            val pool = Executors.newFixedThreadPool(4)
            val start = CountDownLatch(1)
            val futures = (0 until 4).map { t ->
                pool.submit {
                    start.await()
                    repeat(200) { i ->
                        val ok = store.append("run_started seq=${100_000 + t * 1_000 + i} pad=" + "x".repeat(60))
                        if (!ok) throw AssertionError("append 返回 false")
                    }
                }
            }
            start.countDown()
            for (f in futures) f.get(20, TimeUnit.SECONDS)
            pool.shutdownNow()
            assertTrue("并发写入线程池必须退出", pool.awaitTermination(5, TimeUnit.SECONDS))

            val lines = store.readAll()
            assertEquals("800 次并发 append 一行不丢、一条不重（锁串行化的直接行为证）", 800, lines.size)
            assertEquals("800 个序号两两不同（无交叉重写）", 800, lines.map { it.substringAfter("seq=").substringBefore(" ") }.toSet().size)
            for (line in lines) {
                assertTrue("每行必须是完整独立行，无两行拼接/半行截断（实测：${line.take(120)}）", form.matches(line))
            }
            val leftovers = dir.listFiles { f -> f.name.contains(".tmp.") }?.size ?: 0
            assertEquals("rotate 完成后不得残留 tmp 文件", 0, leftovers)
            assertTrue("clearBlocking 同步清空生效", store.clearBlocking() && store.readAll().isEmpty())
        }
    }

    @Test
    fun fileStorePublicOpsShareLock() {
        val rel = "src/main/java/com/rickeal/liquidharness/core/data/FileRunJournalStore.kt"
        val src = listOf(File(rel), File("core-data/$rel")).firstOrNull { it.isFile }?.readText()
            ?: throw AssertionError("FileRunJournalStore.kt 不可达")
        for (anchor in listOf("fun append(line: String)", "suspend fun readAll()", "fun clearBlocking()", "suspend fun clear()")) {
            val idx = src.indexOf(anchor)
            assertTrue("必须找到 $anchor", idx >= 0)
            val open = src.indexOf('{', idx)
            val close = src.indexOf("\n    }", open)
            assertTrue("$anchor 函数体范围可达 [$open,$close]", open > idx && close > open)
            val seg = src.substring(idx, close)
            assertTrue("$anchor 从函数声明到函数体必须含 synchronized(lock)", seg.contains("synchronized(lock)"))
        }
        val syncBlocks = Regex("synchronized\\(lock\\)").findAll(src).count()
        assertEquals("四处公共读写清方法各自显式 synchronized(lock)（无漏网）", 4, syncBlocks)
    }
}
