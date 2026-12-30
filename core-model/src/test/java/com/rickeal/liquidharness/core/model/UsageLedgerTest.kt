package com.rickeal.liquidharness.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** W206：UsageLedger 纯聚合判据（total 与 byModel 同步累加；时间窗首写 / 末写；数字紧凑化）。 */
class UsageLedgerTest {

    private fun rec(
        model: String,
        prompt: Int,
        completion: Int,
        cached: Int? = null,
        cacheWrite: Int? = null,
        estimated: Boolean = false,
        l2: Boolean = false,
    ) = UsageRecord(model, prompt, completion, cached, cacheWrite, estimated, l2)

    @Test
    fun plusAccumulatesTotalAndPerModelBuckets() {
        val a = UsageLedger().plus(rec("gpt-4o-mini", 100, 20, cached = 80, cacheWrite = 2), 1000L)
        val b = a.plus(rec("gpt-4o-mini", 50, 10, cached = 40), 2000L)
        val c = b.plus(rec("deepseek-chat", 30, 5, estimated = true), 3000L)

        assertEquals(180L, c.total.prompt)
        assertEquals(35L, c.total.completion)
        assertEquals(120L, c.total.cachedPrompt)
        assertEquals(2L, c.total.cacheWrite)
        assertEquals(3L, c.total.runs)
        assertEquals(1L, c.total.estimatedRuns)
        assertEquals(150L, c.byModel.getValue("gpt-4o-mini").prompt)
        assertEquals(2L, c.byModel.getValue("gpt-4o-mini").runs)
        assertEquals(30L, c.byModel.getValue("deepseek-chat").prompt)
        assertEquals(1L, c.byModel.getValue("deepseek-chat").estimatedRuns)
        assertEquals(1000L, c.firstAtMillis)
        assertEquals(3000L, c.lastAtMillis)
    }

    @Test
    fun compactCountFormatsThousandsAndMillions() {
        assertEquals("999", compactCount(999L))
        assertEquals("1.5k", compactCount(1500L))
        assertEquals("1.2M", compactCount(1_200_000L))
    }

    /** W209：L2 压缩摘要 usage 只计 l2Runs（不计入 runs），prompt/completion 照常累加。 */
    @Test
    fun plusCountsL2RunsSeparately() {
        val l2 = UsageLedger().plus(rec("m-l2", 120, 30, l2 = true), 1000L)

        assertEquals(0L, l2.total.runs)
        assertEquals(1L, l2.total.l2Runs)
        assertEquals(120L, l2.total.prompt)
        assertEquals(30L, l2.total.completion)
        assertEquals(120L, l2.byModel.getValue("m-l2").prompt)

        val mixed = l2.plus(rec("m-l2", 10, 5), 2000L)
        assertEquals(1L, mixed.total.runs)
        assertEquals(1L, mixed.total.l2Runs)
        assertEquals(130L, mixed.total.prompt)
    }

    /** W210：按端点聚合 —— endpointId 非空才入桶（空串不记）。 */
    @Test
    fun plusAggregatesByEndpointBucket() {
        val a = UsageLedger().plus(rec("m1", 100, 20).copy(endpointId = "ep-1"), 1000L)
        val b = a.plus(rec("m1", 50, 5).copy(endpointId = "ep-1"), 2000L)
        val c = b.plus(rec("m2", 30, 3).copy(endpointId = ""), 3000L)

        assertEquals(150L, c.byEndpoint.getValue("ep-1").prompt)
        assertEquals(2L, c.byEndpoint.getValue("ep-1").runs)
        assertTrue("" !in c.byEndpoint, "空 endpointId 不得入桶")
    }

    /** W210：recent 保留最近 MAX_RECENT 条明细（尾部最新，最早的被裁掉）。 */
    @Test
    fun plusKeepsRecentTrimmedToLimit() {
        var ledger = UsageLedger()
        for (i in 1..(UsageLedger.MAX_RECENT + 1)) {
            ledger = ledger.plus(rec("m", i, 0), i.toLong())
        }

        assertEquals(UsageLedger.MAX_RECENT, ledger.recent.size)
        assertEquals(2L, ledger.recent.first().atMillis)
        assertEquals((UsageLedger.MAX_RECENT + 1).toLong(), ledger.recent.last().atMillis)
    }

    /** W211：MAX_RECENT 钉字面 50（导出件与 UI 明细条数口径依赖它，改值必须显式过审）。 */
    @Test
    fun maxRecentIsPinnedToFifty() {
        assertEquals(50, UsageLedger.MAX_RECENT)
    }

    /** W211（N2）：L2 估算记录只入 l2Runs，不计入 estimatedRuns（仅对话 run 计估算次数）。 */
    @Test
    fun l2EstimatedDoesNotCountAsEstimatedConversationRun() {
        val ledger = UsageLedger().plus(rec("m-l2", 10, 0, estimated = true, l2 = true), 1000L)

        assertEquals(0L, ledger.total.runs)
        assertEquals(1L, ledger.total.l2Runs)
        assertEquals(0L, ledger.total.estimatedRuns)
    }

    /** W210：旧版 usage.json（无 byEndpoint / recent 键）必须按默认值反序列化（向后兼容）。 */
    @Test
    fun legacyLedgerWithoutV2FieldsDeserializes() {
        val legacy = """{"version":1,"total":{"prompt":5,"completion":2,"cachedPrompt":0,"cacheWrite":0,"runs":1,"estimatedRuns":0,"l2Runs":0},"byModel":{"m":{"prompt":5,"completion":2,"cachedPrompt":0,"cacheWrite":0,"runs":1,"estimatedRuns":0,"l2Runs":0}},"firstAtMillis":10,"lastAtMillis":20}"""

        val decoded = AgentJson.json.decodeFromString(UsageLedger.serializer(), legacy)

        assertEquals(5L, decoded.total.prompt)
        assertEquals(emptyMap(), decoded.byEndpoint)
        assertEquals(emptyList(), decoded.recent)
    }
}
