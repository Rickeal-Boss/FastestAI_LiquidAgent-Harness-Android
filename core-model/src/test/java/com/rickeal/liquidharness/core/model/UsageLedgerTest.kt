package com.rickeal.liquidharness.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

/** W206：UsageLedger 纯聚合判据（total 与 byModel 同步累加；时间窗首写 / 末写；数字紧凑化）。 */
class UsageLedgerTest {

    private fun rec(
        model: String,
        prompt: Int,
        completion: Int,
        cached: Int? = null,
        cacheWrite: Int? = null,
        estimated: Boolean = false,
    ) = UsageRecord(model, prompt, completion, cached, cacheWrite, estimated)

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
}
