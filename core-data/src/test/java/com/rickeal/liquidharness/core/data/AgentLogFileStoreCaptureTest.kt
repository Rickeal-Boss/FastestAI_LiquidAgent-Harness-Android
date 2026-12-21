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
 *   `append` 既是探针镜像的入口，也是 `ConversationOps.persist()` 直写的入口）。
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
}
