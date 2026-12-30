package com.rickeal.liquidharness.core.model

import kotlinx.serialization.Serializable

/**
 * 一次 run 的用量快照（W206）。仅内存传递、不落盘；字段避开 G17 精确禁名（无 `token`）。
 */
data class UsageRecord(
    val modelId: String,
    val prompt: Int,
    val completion: Int,
    val cachedPrompt: Int?,
    val cacheWrite: Int?,
    val estimated: Boolean,
    /** W209：L2 压缩摘要的用量（另计 l2Runs，不计入 runs）。 */
    val l2: Boolean = false,
)

/** 累计桶（Long 防溢出）。cached / cacheWrite 单列，不计入 total（W11-05 口径）。 */
@Serializable
data class UsageTotals(
    val prompt: Long = 0,
    val completion: Long = 0,
    val cachedPrompt: Long = 0,
    val cacheWrite: Long = 0,
    val runs: Long = 0,
    val estimatedRuns: Long = 0,
    /** W209：L2 压缩摘要次数（单列，不计入 [runs]）。 */
    val l2Runs: Long = 0,
) {
    operator fun plus(other: UsageTotals): UsageTotals = UsageTotals(
        prompt = prompt + other.prompt,
        completion = completion + other.completion,
        cachedPrompt = cachedPrompt + other.cachedPrompt,
        cacheWrite = cacheWrite + other.cacheWrite,
        runs = runs + other.runs,
        estimatedRuns = estimatedRuns + other.estimatedRuns,
        l2Runs = l2Runs + other.l2Runs,
    )
}

/** 累计账本（`usage.json` 真值源）。`byModel` 按 modelId 聚合；首末时间戳记统计窗口。 */
@Serializable
data class UsageLedger(
    val version: Int = 1,
    val total: UsageTotals = UsageTotals(),
    val byModel: Map<String, UsageTotals> = emptyMap(),
    val firstAtMillis: Long? = null,
    val lastAtMillis: Long? = null,
) {
    /** 追加一条 run 记录：total 与 byModel[modelId] 同步累加；时间窗首写 / 末写。 */
    fun plus(record: UsageRecord, atMillis: Long): UsageLedger {
        val add = UsageTotals(
            prompt = record.prompt.toLong(),
            completion = record.completion.toLong(),
            cachedPrompt = (record.cachedPrompt ?: 0).toLong(),
            cacheWrite = (record.cacheWrite ?: 0).toLong(),
            runs = if (record.l2) 0 else 1,
            estimatedRuns = if (!record.l2 && record.estimated) 1 else 0,
            l2Runs = if (record.l2) 1 else 0,
        )
        val model = byModel[record.modelId] ?: UsageTotals()
        return copy(
            total = total + add,
            byModel = byModel + (record.modelId to model + add),
            firstAtMillis = firstAtMillis ?: atMillis,
            lastAtMillis = atMillis,
        )
    }
}

/** 数字紧凑化（W206，UI 用；与 EventReducer.compact 同口径并补 M 档）。 */
fun compactCount(value: Long): String = when {
    value >= 1_000_000 -> ((value / 100_000) / 10.0).toString() + "M"
    value >= 1000 -> ((value / 100) / 10.0).toString() + "k"
    else -> value.toString()
}
