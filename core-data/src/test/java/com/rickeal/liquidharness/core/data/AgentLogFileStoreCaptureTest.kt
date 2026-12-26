package com.rickeal.liquidharness.core.data

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

/**
 * W99 诊断采集开关：守卫必须落在 `appendBlocking()` 这个**唯一汇合点**。
 *
 * 判据方向：
 * - 正向：默认 ON ⇒ 落盘（现役行为零回归）；
 * - 反向：`setCaptureEnabled(false)` ⇒ 一条都不落（且**两条通道都安静**——
 *   `append` 承载探针/账本镜像（W191 起压缩账去双写，统一经 sink 入 `append`））。
 *
 * 变异：把守卫从 `appendBlocking()` 挪回 `DiagnosticLogSink.install()`（只判通道 A）
 * 会让本用例的 `append` 直写仍然落盘 ⇒ 反向断言必红。
 */
class AgentLogFileStoreCaptureTest {

    @Test
    fun captureEnabledByDefaultWritesLines() = runBlocking {
        val dir = Files.createTempDirectory("w99-log-on").toFile()
        val store = AgentLogFileStore(dir)
        store.append("INFO", "auto_compact=noop reason=below_trigger")
        assertEquals(1, store.recentLines(limit = 10).size)
    }

    @Test
    fun captureDisabledWritesNothing() = runBlocking {
        val dir = Files.createTempDirectory("w99-log-off").toFile()
        val store = AgentLogFileStore(dir)
        store.setCaptureEnabled(false)
        store.append("INFO", "auto_compact=noop reason=below_trigger")
        store.append("WARN", "context_overflow_prevented: chars=59064 cap=50227")
        assertTrue(store.recentLines(limit = 10).isEmpty())
        assertFalse(File(dir, "agent-0.log").exists(), "capture=off must not create a log file")
    }

    @Test
    fun captureSwitchIsReversible() = runBlocking {
        val dir = Files.createTempDirectory("w99-log-toggle").toFile()
        val store = AgentLogFileStore(dir)
        store.setCaptureEnabled(false)
        store.append("INFO", "auto_compact=noop reason=below_trigger")
        store.setCaptureEnabled(true)
        store.append("INFO", "auto_compact=noop reason=below_trigger")
        assertEquals(1, store.recentLines(limit = 10).size)
    }

    @Test
    fun appendAndRecentLinesHoldSharedLock() {
        val rel = "src/main/java/com/rickeal/liquidharness/core/data/AgentLogFileStore.kt"
        val src = listOf(File(rel), File("core-data/$rel")).firstOrNull { it.isFile }?.readText()
            ?: throw AssertionError("AgentLogFileStore.kt 不可达（不得静默跳过）")
        val abIdx = src.indexOf("private fun appendBlocking")
        assertTrue(abIdx >= 0, "必须找到 appendBlocking")
        val abBody = blockOf(src, abIdx)
        assertTrue(abBody.contains("sanitizeUserFacing"), "正控：appendBlocking 块体抽对")
        val abSync = abBody.indexOf("synchronized(lock)")
        assertTrue(abSync >= 0, "appendBlocking 必须在 synchronized(lock) 内（外审 p1）")
        val abLock = blockOf(abBody, abSync)
        assertTrue(abLock.contains("rotate()") && abLock.contains("appendBytes"), "锁块必须同时包住 rotate 与 appendBytes")
        assertTrue(abLock.indexOf("rotate()") < abLock.indexOf("appendBytes"), "先 rotate 后 append 的既有顺序")

        val rlIdx = src.indexOf("suspend fun recentLines")
        assertTrue(rlIdx >= 0, "必须找到 recentLines")
        val rlBody = blockOf(src, rlIdx)
        val rlSync = rlBody.indexOf("synchronized(lock)")
        assertTrue(rlSync >= 0, "recentLines 必须与写侧同锁 synchronized(lock)")
        val rlLock = blockOf(rlBody, rlSync)
        assertTrue(rlLock.contains("fileFor(") && rlLock.contains("forEachLine"), "recentLines 的文件枚举与读取必须在锁内")
    }

    @Test
    fun recentLinesAfterRotationReturnsOrderedSuffix() {
        runBlocking {
            val dir = Files.createTempDirectory("w191-log-rot").toFile()
            val store = AgentLogFileStore(dir, maxFileBytes = 180L, maxFiles = 4)
            for (i in 0 until 30) {
                store.append("INFO", "rot-check-line-" + i.toString().padStart(2, '0'))
            }
            val lines = store.recentLines(limit = 1000)
            assertTrue(lines.size > 6, "轮转后跨文件读取非空且非 1 文件短读（实测 ${lines.size} 行）")
            val seq = lines.map { it.substringAfterLast("rot-check-line-").toInt() }
            assertEquals(seq.size, seq.distinct().size, "recentLines 轮转后返回顺序后缀（锁互斥由源码钉承重）")
            assertEquals((seq.first()..seq.last()).toList(), seq, "保留序列必须是连续递增后缀")
            assertEquals(29, seq.last(), "最新写入的第 29 行必须在末尾")
        }
    }

    private fun blockOf(src: String, from: Int): String {
        val open = src.indexOf('{', from)
        assertTrue(from >= 0 && open >= 0, "块起点不存在")
        var depth = 0
        for (i in open until src.length) {
            when (src[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return src.substring(open, i + 1)
                }
            }
        }
        throw AssertionError("块未闭合")
    }
}
