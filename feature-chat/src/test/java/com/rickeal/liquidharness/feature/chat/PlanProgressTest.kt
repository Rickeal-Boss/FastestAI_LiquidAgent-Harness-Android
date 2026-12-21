package com.rickeal.liquidharness.feature.chat

import com.rickeal.liquidharness.core.model.PlanStep
import com.rickeal.liquidharness.core.model.PlanStepStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 「已完成 N / M」的计数判据（W102）。
 *
 * 背景：W101 把 `SKIPPED` 一起算进「已完成」，`2 完成 + 1 跳过` 会显示 `3/3`。
 * 真机造不出 skipped（W101 记 ⛔vacuous），所以这条**必须**是 JVM 判据 ——
 * 计数逻辑因此从 Composable 里抽成 [planDoneCount]。
 */
class PlanProgressTest {

    private fun step(status: PlanStepStatus) = PlanStep(title = "t", status = status)

    @Test
    fun doneCountExcludesSkippedAndEveryOtherState() {
        val plan = listOf(
            step(PlanStepStatus.DONE),
            step(PlanStepStatus.SKIPPED),
            step(PlanStepStatus.PENDING),
            step(PlanStepStatus.IN_PROGRESS),
            step(PlanStepStatus.BLOCKED),
            step(PlanStepStatus.DONE),
        )
        // 2 个 DONE、1 个 SKIPPED ⇒ 只能是 2（W101 行为会得 3）。
        assertEquals(2, planDoneCount(plan))
        assertEquals(0, planDoneCount(emptyList()))
        assertEquals(0, planDoneCount(listOf(step(PlanStepStatus.SKIPPED))))
    }
}

/**
 * W110 批3：关键路径当前节点 = **唯一** IN_PROGRESS；无 IN_PROGRESS 全 false（不替模型猜下一步）。
 *
 * 真机只能断言「`current` 后缀节点数 == 1」（uiautomator dump），语义本身在这里钉住。
 */
class PlanCurrentStepTest {

    private fun step(status: PlanStepStatus) = PlanStep(title = "t", status = status)

    @Test
    fun currentStepIsOnlyInProgress() {
        val plan = listOf(
            step(PlanStepStatus.DONE),
            step(PlanStepStatus.IN_PROGRESS),
            step(PlanStepStatus.PENDING),
            step(PlanStepStatus.BLOCKED),
        )

        assertEquals(1, plan.count { isCurrentPlanStep(it) })
        assertFalse(isCurrentPlanStep(plan.first()))
        assertTrue(isCurrentPlanStep(plan[1]))
        // 没有 IN_PROGRESS 时断言：「首个未完成」不算当前节点。
        val noCurrent = listOf(step(PlanStepStatus.DONE), step(PlanStepStatus.PENDING))
        assertEquals(0, noCurrent.count { isCurrentPlanStep(it) })
    }
}
