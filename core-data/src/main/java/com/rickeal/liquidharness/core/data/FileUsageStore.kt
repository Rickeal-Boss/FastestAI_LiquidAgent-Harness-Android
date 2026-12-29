package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.model.UsageLedger
import com.rickeal.liquidharness.core.model.UsageRecord
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Token 用量累计账本（`usage.json`，W206）。
 *
 * 读改写全在 [mutex] 内；写走 [JsonFileStore] 原子写。坏文件读失败 ⇒ 先备份现场再以空账续记，
 * 写失败被吞（统计不是 run 结果的一部分）。备份排除见 `data_extraction_rules.xml`。
 */
class FileUsageStore(
    private val files: JsonFileStore,
    private val nowMillis: () -> Long = { System.currentTimeMillis() },
) {
    private val mutex = Mutex()

    /** 只读快照（用量页用）。 */
    suspend fun snapshot(): UsageLedger = mutex.withLock { read() ?: UsageLedger() }

    /** 记一条 run 用量（累加到 total 与 byModel[modelId]）。 */
    suspend fun record(record: UsageRecord) {
        mutex.withLock {
            val existing = read()
            if (existing == null && files.exists(FILE_NAME)) files.backup(FILE_NAME)
            val ledger = existing ?: UsageLedger()
            files.write(FILE_NAME, UsageLedger.serializer(), ledger.plus(record, nowMillis()))
        }
    }

    private suspend fun read(): UsageLedger? = files.read(FILE_NAME, UsageLedger.serializer())

    companion object {
        const val FILE_NAME = "usage.json"
    }
}
