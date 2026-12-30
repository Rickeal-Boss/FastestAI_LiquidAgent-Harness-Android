package com.rickeal.liquidharness.core.model

import kotlinx.serialization.Serializable

/**
 * 一次 run 的用量快照（W206）。仅内存传递、不落盘；字段避开 G17 精确禁名（无 `token`）。
 * W210：[endpointId] 供按端点聚合（空串 = 未归属，不记入 `byEndpoint`）。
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
    /** W210：端点身份（`RemoteEndpoint.id`）；空串 = 未知。 */
    val endpointId: String = "",
)

/** 最近 N 条用量明细（W210：`UsageLedger.recent`）。聚合面已单列 cached / cacheWrite，明细不重复带。 */
@Serializable
data class RecentUsageEntry(
    val atMillis: Long,
    val modelId: String,
    val endpointId: String = "",
    val prompt: Long,
    val completion: Long,
    val estimated: Boolean = false,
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
    /** W211：估算次数只统计非 L2 的对话 run（L2 估算只入 [l2Runs]，不重复计）。 */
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

/**
 * 累计账本（`usage.json` 真值源）。`byModel` 按 modelId 聚合；`byEndpoint` 按 endpointId 聚合（W210）；
 * `recent` 记最近 [MAX_RECENT] 条明细（旧账本缺该键 ⇒ 空表）；首末时间戳记统计窗口。
 */
@Serializable
data class UsageLedger(
    val version: Int = 1,
    val total: UsageTotals = UsageTotals(),
    val byModel: Map<String, UsageTotals> = emptyMap(),
    /** W210：按端点聚合（键 = `RemoteEndpoint.id`；空串不入桶）。 */
    val byEndpoint: Map<String, UsageTotals> = emptyMap(),
    /** W210：最近 [MAX_RECENT] 条 run 明细（时间升序，尾部最新）。 */
    val recent: List<RecentUsageEntry> = emptyList(),
    val firstAtMillis: Long? = null,
    val lastAtMillis: Long? = null,
) {
    /** 追加一条 run 记录：total / byModel / byEndpoint 同步累加；recent 追加并裁到上限；时间窗首写 / 末写。 */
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
        val endpoint = byEndpoint[record.endpointId] ?: UsageTotals()
        val entry = RecentUsageEntry(
            atMillis = atMillis,
            modelId = record.modelId,
            endpointId = record.endpointId,
            prompt = record.prompt.toLong(),
            completion = record.completion.toLong(),
            estimated = record.estimated,
            l2 = record.l2,
        )
        return copy(
            total = total + add,
            byModel = byModel + (record.modelId to model + add),
            byEndpoint = if (record.endpointId.isEmpty()) byEndpoint else
                byEndpoint + (record.endpointId to endpoint + add),
            recent = (recent + entry).takeLast(MAX_RECENT),
            firstAtMillis = firstAtMillis ?: atMillis,
            lastAtMillis = atMillis,
        )
    }

    companion object {
        /** `recent` 保留条数上限（W210）。 */
        const val MAX_RECENT: Int = 50
    }
}

/** 数字紧凑化（W206，UI 用；与 EventReducer.compact 同口径并补 M 档）。 */
fun compactCount(value: Long): String = when {
    value >= 1_000_000 -> ((value / 100_000) / 10.0).toString() + "M"
    value >= 1000 -> ((value / 100) / 10.0).toString() + "k"
    else -> value.toString()
}
