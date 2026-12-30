package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.agent.log.AgentLogStore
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

    /** 只读快照（用量页用）；不触发坏文件备份（备份只在 [record] 写路径发生）。 */
    suspend fun snapshot(): UsageLedger = mutex.withLock { read() ?: UsageLedger() }

    /** 记一条 run 用量（累加到 total / byModel / byEndpoint / recent）。写失败落 WARN（统计域不抛）。 */
    suspend fun record(record: UsageRecord) {
        mutex.withLock {
            val existing = read()
            if (existing == null && files.exists(FILE_NAME)) files.backup(FILE_NAME)
            val ledger = existing ?: UsageLedger()
            val written = files.write(FILE_NAME, UsageLedger.serializer(), ledger.plus(record, nowMillis()))
            // W210（外审 C-P3-1）：W54·P0-1 同型 —— 丢返回值会让「记了」与「盘上没有」不可辨；
            // 不抛（reportUsage 外层 catch Throwable 会吞），落 WARN 留可观测出口（非 key=value 形态，不进 w55 认领面）。
            if (!written) AgentLogStore.warn("usage ledger write failed")
        }
    }

    /** W210：清空账本（删 `usage.json`，对不存在幂等；不清 `usage.json.corrupt` 取证现场）。 */
    suspend fun clear() {
        mutex.withLock { files.delete(FILE_NAME) }
    }

    private suspend fun read(): UsageLedger? = files.read(FILE_NAME, UsageLedger.serializer())

    companion object {
        const val FILE_NAME = "usage.json"
    }
}
