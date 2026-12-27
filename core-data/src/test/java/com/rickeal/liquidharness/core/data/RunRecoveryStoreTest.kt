package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.agent.journal.AgentRunJournal
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W193 · P3-2 p3：恢复卡「继续」的落盘形态（W192 · M-2 的装配/落盘面）。
 *
 * `AgentRunJournalTest` 只测内存 journal；本条走真实 `FileRunJournalStore` + `AgentRunJournal`，
 * 钉住 `RunRecoveryStore.continueRun` 写出的行是 `recovered=true` 固定枚举且 wellFormed，
 * 退回 `runSettled(runId, 0, 0, false)`（伪造正常完成）即红。
 */
class RunRecoveryStoreTest {

    private fun store(): Triple<FileRunJournalStore, AgentRunJournal, RunRecoveryStore> {
        val file = File(Files.createTempDirectory("w193-recovery").toFile(), "run-journal.txt")
        val files = FileRunJournalStore(file)
        val journal = AgentRunJournal(sink = { line -> files.append(line) })
        return Triple(files, journal, RunRecoveryStore(files, journal))
    }

    @Test
    fun continueRunSettlesWithRecoveredMarkerAndClearsUnsettled() {
        val (files, journal, recovery) = store()
        val runId = "a".repeat(32)
        assertTrue(journal.runStarted(runId, inputChars = 10, rev = 0, mode = "AGENT"))
        assertEquals("前置正控：落盘存在未结算 run", runId, runBlocking { recovery.findUnsettled() })

        recovery.continueRun(runId)

        val lines = runBlocking { files.readAll() }
        val settled = lines.firstOrNull { it.startsWith("run_settled ") }
        assertNotNull("必须写出 run_settled 行（实际 $lines）", settled)
        assertTrue("结算行归属该 runId（实际 $settled）", settled!!.contains("runId=$runId"))
        assertTrue(
            "继续 = 恢复标记（cancelled=true recovered=true），不得伪造正常完成：$settled",
            settled.contains("cancelled=true recovered=true"),
        )
        assertTrue("结算行必须仍满足 wellFormed 固定形态", AgentRunJournal.wellFormed(settled, "run_settled"))
        assertNull("结算后不得再报未结算", runBlocking { recovery.findUnsettled() })
    }

    @Test
    fun discardClearsPersistedJournalSoNoCardOnNextLaunch() {
        val (files, journal, recovery) = store()
        journal.runStarted("b".repeat(32), inputChars = 5, rev = 0, mode = "AGENT")
        assertEquals("b".repeat(32), runBlocking { recovery.findUnsettled() })

        recovery.discard()

        assertNull("丢弃后落盘不得再有未结算", runBlocking { recovery.findUnsettled() })
        assertTrue("丢弃后落盘文件应被清空（实际 ${runBlocking { files.readAll() }}）", runBlocking { files.readAll() }.isEmpty())
    }
}
