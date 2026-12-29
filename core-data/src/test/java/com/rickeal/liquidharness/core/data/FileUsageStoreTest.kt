package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.model.UsageRecord
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** W206：FileUsageStore 落盘判据——跨实例累计可读回；坏文件备份后以空账续记。 */
class FileUsageStoreTest {

    private fun rec(model: String, prompt: Int, completion: Int) =
        UsageRecord(model, prompt, completion, null, null, false)

    @Test
    fun recordAccumulatesAndSurvivesRestart() = runBlocking {
        val dir = Files.createTempDirectory("usage-test").toFile()
        val store = FileUsageStore(JsonFileStore(dir), nowMillis = { 1000L })
        store.record(rec("m1", 10, 5))
        store.record(rec("m1", 20, 7))
        store.record(rec("m2", 1, 1))

        // 换一个实例读同一目录 —— 模拟「重启 App」。
        val snap = FileUsageStore(JsonFileStore(dir)).snapshot()
        assertEquals(31L, snap.total.prompt)
        assertEquals(13L, snap.total.completion)
        assertEquals(3L, snap.total.runs)
        assertEquals(30L, snap.byModel.getValue("m1").prompt)
        assertEquals(1L, snap.byModel.getValue("m2").runs)
    }

    @Test
    fun corruptFileIsBackedUpAndTreatedAsEmpty() = runBlocking {
        val dir = Files.createTempDirectory("usage-corrupt").toFile()
        val files = JsonFileStore(dir)
        dir.mkdirs()
        files.file("usage.json").writeText("{not json")
        val store = FileUsageStore(files, nowMillis = { 42L })

        store.record(rec("m1", 3, 4))

        assertEquals(3L, store.snapshot().total.prompt)
        assertTrue(files.file("usage.json.corrupt").exists(), "坏账本必须先备份现场再续记")
    }
}
