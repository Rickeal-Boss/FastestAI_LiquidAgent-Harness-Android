package com.rickeal.liquidharness.core.agent.tool.tools

import com.rickeal.liquidharness.core.agent.tool.ParamGatedTool
import com.rickeal.liquidharness.core.model.PlanStepStatus
import com.rickeal.liquidharness.core.model.ToolEffect
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 批 E 计划工具的行为判据。
 *
 * 覆盖的是**生产者**一侧（工具解析与状态机）；「事件是否发出去」由
 * `ToolCallExecutor` 侧的接线保证（`PlanEmittingTool` 标记），不在这里伪造事件通道。
 */
class PlanToolsTest {

    private fun set(holder: PlanStateHolder, steps: String) = runBlocking {
        PlanSetTool(holder).invoke("{\"steps\":" + quote(steps) + "}")
    }

    private fun update(holder: PlanStateHolder, index: Int, status: String) = runBlocking {
        PlanUpdateTool(holder).invoke("{\"index\":" + index + ",\"status\":\"" + status + "\"}")
    }

    /** JSON 字符串转义只处理本测试用到的换行与引号，避免为测试引第三方库。 */
    private fun quote(s: String): String =
        "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\""

    @Test
    fun planSetSplitsLinesAndIgnoresListMarkers() {
        val holder = PlanStateHolder()
        val result = set(holder, "1. read the file\n- patch it\n\n3) verify")

        assertTrue(result.ok)
        assertEquals(listOf("read the file", "patch it", "verify"), holder.snapshot().map { it.title })
        assertTrue(holder.snapshot().all { it.status == PlanStepStatus.PENDING })
        // 回灌文本编号从 1 起，模型据此决定 plan_update 的 index。
        assertTrue(result.output.startsWith("1. [pending] read the file"))
    }

    @Test
    fun planSetRejectsEmptyAndTooManySteps() {
        val empty = PlanStateHolder()
        assertFalse(set(empty, "  \n  ").ok)
        assertTrue(empty.snapshot().isEmpty())

        val many = PlanStateHolder()
        val result = set(many, (1..13).joinToString("\n") { "step " + it })
        assertFalse(result.ok)
        // 拒绝必须**不落状态**：半截计划比没有计划更糟（UI 会显示一份不存在的计划）。
        assertTrue(many.snapshot().isEmpty())
    }

    @Test
    fun planSetTruncatesOverlongTitle() {
        val holder = PlanStateHolder()
        assertTrue(set(holder, "x".repeat(300)).ok)
        assertEquals(120, holder.snapshot().single().title.length)
    }

    /**
     * W102：`plan_update` 改标题也必须走同一条 120 字上限。
     *
     * 此前只有 `plan_set` 截断 —— 模型可以在 `plan_update` 里塞一个上万字符的标题，
     * 工具结果与回灌文本同比例膨胀（同一份计划里一行 120、一行 10000）。
     */
    @Test
    fun planUpdateTruncatesOverlongTitleToSameCap() {
        val holder = PlanStateHolder()
        set(holder, "a")
        val longTitle = "y".repeat(500)
        val result = runBlocking {
            PlanUpdateTool(holder).invoke("{\"index\":1,\"status\":\"done\",\"title\":" + quote(longTitle) + "}")
        }
        assertTrue(result.ok)
        assertEquals(120, holder.snapshot().single().title.length)
        // 状态改动不能因为标题截断而丢失。
        assertEquals(PlanStepStatus.DONE, holder.snapshot().single().status)
    }

    @Test
    fun planUpdateMarksOneStepAndKeepsOthers() {
        val holder = PlanStateHolder()
        set(holder, "a\nb\nc")

        val result = update(holder, 2, "in_progress")

        assertTrue(result.ok)
        assertEquals(
            listOf(PlanStepStatus.PENDING, PlanStepStatus.IN_PROGRESS, PlanStepStatus.PENDING),
            holder.snapshot().map { it.status },
        )
        assertTrue(result.output.contains("2. [in_progress] b"))
    }

    /**
     * W111 唯一当前节点（写点判据）：置新 in_progress 时，写点把**其他** IN_PROGRESS 降回
     * pending —— 「唯一 IN_PROGRESS = 当前节点」由代码保证而非模型自律（多值时 UI 会亮两行
     * ` current`，与文档措辞不符）。变异：删 update 里的降级循环 ⇒ 本测试必红。
     */
    @Test
    fun planUpdateDemotesOtherInProgressToKeepSingleCurrent() {
        val holder = PlanStateHolder()
        set(holder, "a\nb\nc")
        assertTrue(update(holder, 2, "in_progress").ok)

        assertTrue(update(holder, 1, "in_progress").ok)

        assertEquals(
            listOf(PlanStepStatus.IN_PROGRESS, PlanStepStatus.PENDING, PlanStepStatus.PENDING),
            holder.snapshot().map { it.status },
        )
        assertEquals(1, holder.snapshot().count { it.status == PlanStepStatus.IN_PROGRESS })
    }

    /** 五格全部可解析（大小写与连字符宽容），未知值必须被拒而不是静默落成 PENDING。 */
    @Test
    fun planUpdateAcceptsFiveStatusesAndRejectsUnknown() {
        val holder = PlanStateHolder()
        set(holder, "a")
        listOf(
            "pending" to PlanStepStatus.PENDING,
            "in_progress" to PlanStepStatus.IN_PROGRESS,
            "in-progress" to PlanStepStatus.IN_PROGRESS,
            "DONE" to PlanStepStatus.DONE,
            "blocked" to PlanStepStatus.BLOCKED,
            "skipped" to PlanStepStatus.SKIPPED,
        ).forEach { (wire, expected) ->
            assertTrue(update(holder, 1, wire).ok, "status should parse: " + wire)
            assertEquals(expected, holder.snapshot().single().status)
        }
        assertFalse(update(holder, 1, "doneish").ok)
        assertEquals(PlanStepStatus.SKIPPED, holder.snapshot().single().status)
    }

    @Test
    fun planUpdateRejectsOutOfRangeIndexWithExecutableHint() {
        val holder = PlanStateHolder()
        set(holder, "a")

        val zero = update(holder, 0, "done")
        val beyond = update(holder, 9, "done")

        assertFalse(zero.ok)
        assertFalse(beyond.ok)
        assertTrue(beyond.errorMessage!!.contains("plan_set"))
    }

    /** 两个计划工具都是 WRITE（ASK 模式下不下发）；`plan_set` 静态弹卡，`plan_update` 静态不弹（改标题走参数级闸，见下）。 */
    @Test
    fun planToolsDeclareWriteEffectAndOnlySetRequiresConfirmation() {
        val holder = PlanStateHolder()
        val tools = planTools(holder)
        assertEquals(listOf("plan_set", "plan_update"), tools.map { it.spec.name })
        assertTrue(tools.all { it.spec.effect == ToolEffect.WRITE })
        assertTrue(tools.first { it.spec.name == "plan_set" }.spec.requiresConfirmation)
        assertFalse(tools.first { it.spec.name == "plan_update" }.spec.requiresConfirmation)
    }

    /**
     * W196（F-B2）：`plan_update` **改标题**走参数级审批 —— 标题经 `renderPlanSection` 进 SYSTEM 段，
     * 是模型可写、跨 run 持续的 system 级内容，不能成为绕过 `plan_set` 确认点的通道；
     * 只改状态不弹卡（审批疲劳）；解析失败按要弹（fail-closed）。
     *
     * 必红变异：`requiresConfirmationFor` 改回恒 `false`（或删掉 `ParamGatedTool`）⇒ 后四条断言红。
     */
    @Test
    fun planUpdateTitleChangeRequiresConfirmation() {
        val update = PlanUpdateTool(PlanStateHolder()) as ParamGatedTool

        assertFalse(update.requiresConfirmationFor("{\"index\":1,\"status\":\"done\"}"))
        assertFalse(update.requiresConfirmationFor("{\"index\":1,\"status\":\"done\",\"title\":\"  \"}"))
        assertTrue(update.requiresConfirmationFor("{\"index\":1,\"status\":\"done\",\"title\":\"new\"}"))
        assertTrue(update.requiresConfirmationFor("{\"title\":\"new\"}"))
        assertTrue(update.requiresConfirmationFor("{not json"), "解析失败必须按要弹（fail-closed）")
        assertTrue(update.requiresConfirmationFor("{\"index\":1,\"title\":{\"nested\":1}}"), "非原始类型与 invoke 同口径：算改标题")
    }
}

/**
 * W110 批1 / 批2 的判据：持久化、宿主核验规则、注入段与标题单行化。
 *
 * 用内存 persister 替代文件端口（[PlanFileStore] 的磁盘行为由 core-data 的
 * `PlanFileStoreTest` 覆盖）—— 这一组只钉 **holder 的状态机语义**。
 */
class PlanPersistenceAndSectionTest {

    /** 内存版端口：load 返回预置快照，persist 记录每次写入（便于断言「写点确实发生」）。 */
    private class MemoryPersister(var initial: List<com.rickeal.liquidharness.core.model.PlanStep>? = null) :
        PlanPersister {
        var saved: List<com.rickeal.liquidharness.core.model.PlanStep>? = null
        override fun load() = initial
        override fun persist(steps: List<com.rickeal.liquidharness.core.model.PlanStep>) {
            saved = steps
        }
    }

    private fun quote(s: String): String =
        "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\""

    /** 懒加载：首次 snapshot 才读盘，且读到的就是预置快照（重启/逐出重建的模拟）。 */
    @Test
    fun holderLoadsPersistedPlanOnFirstSnapshot() {
        val seeded = listOf(
            com.rickeal.liquidharness.core.model.PlanStep(title = "alpha", status = PlanStepStatus.PENDING),
            com.rickeal.liquidharness.core.model.PlanStep(title = "beta", status = PlanStepStatus.IN_PROGRESS),
        )
        val holder = PlanStateHolder(MemoryPersister(seeded))

        assertEquals(seeded, holder.snapshot())
    }

    /** 懒加载后 plan_update 直接可用（规则值③「逐出须先 plan_set」已被 W110 取代）。 */
    @Test
    fun planUpdateAfterReloadMutatesLoadedStep() {
        val seeded = listOf(
            com.rickeal.liquidharness.core.model.PlanStep(title = "alpha", status = PlanStepStatus.PENDING),
        )
        val holder = PlanStateHolder(MemoryPersister(seeded))

        val result = runBlocking {
            PlanUpdateTool(holder).invoke("{\"index\":1,\"status\":\"done\"}")
        }
        assertTrue(result.ok)
        assertEquals(PlanStepStatus.DONE, holder.snapshot().single().status)
    }

    /** 无持久化 / load 返回 null ⇒ 空计划起（不崩、不伪造步骤）。 */
    @Test
    fun treatsNullLoadAsEmptyPlan() {
        val holder = PlanStateHolder(MemoryPersister(null))

        assertTrue(holder.snapshot().isEmpty())
    }

    /** 两个写点都必须落盘（replace / update 各一次），否则「重启后进度丢失」无法解释。 */
    @Test
    fun persistsOnSetAndUpdate() {
        val persister = MemoryPersister()
        val holder = PlanStateHolder(persister)

        runBlocking { PlanSetTool(holder).invoke("{\"steps\":" + quote("a\nb") + "}") }
        assertEquals(listOf("a", "b"), persister.saved?.map { it.title })

        runBlocking { PlanUpdateTool(holder).invoke("{\"index\":1,\"status\":\"done\"}") }
        assertEquals(PlanStepStatus.DONE, persister.saved?.first()?.status)
    }

    /** 注入段：良构快照可无损回读（行数 == 步骤数、每行 index/status 前缀匹配）。 */
    @Test
    fun renderPlanSectionWellFormed() {
        val steps = listOf(
            com.rickeal.liquidharness.core.model.PlanStep(title = "a", status = PlanStepStatus.IN_PROGRESS),
            com.rickeal.liquidharness.core.model.PlanStep(title = "b", status = PlanStepStatus.PENDING),
        )

        val section = renderPlanSection(steps)

        assertTrue(section!!.startsWith(PLAN_SECTION_PREFIX))
        assertTrue(section.contains("1. [in_progress] a"))
        assertTrue(section.contains("2. [pending] b"))
    }

    /** 标题带换行 ⇒ renderPlan 会多出一行 ⇒ 核验必须 fail-closed（返回 null，不注入错位的行号）。 */
    @Test
    fun renderPlanSectionFailsClosedOnMultilineTitle() {
        val steps = listOf(
            com.rickeal.liquidharness.core.model.PlanStep(title = "line1\nline2", status = PlanStepStatus.PENDING),
        )

        assertEquals(null, renderPlanSection(steps))
        // 空计划也不注入（返回 null 而不是 "plan is empty" 段）。
        assertEquals(null, renderPlanSection(emptyList()))
    }

    /** 宿主核验规则：工具侧空不抹镜像；非空且不同 ⇒ 需要刷新；相等 ⇒ 不动。 */
    @Test
    fun planMirrorRefreshRule() {
        val a = listOf(com.rickeal.liquidharness.core.model.PlanStep(title = "a"))
        val b = listOf(com.rickeal.liquidharness.core.model.PlanStep(title = "b"))

        assertFalse(planMirrorNeedsRefresh(a, emptyList()))
        assertFalse(planMirrorNeedsRefresh(a, null))
        assertTrue(planMirrorNeedsRefresh(emptyList(), a))
        assertTrue(planMirrorNeedsRefresh(a, b))
        assertFalse(planMirrorNeedsRefresh(a, a))
    }

    /** plan_update 的标题带换行必须被折平（否则回灌文本与注入段行号错位）。 */
    @Test
    fun planUpdateFlattensMultilineTitle() {
        val holder = PlanStateHolder()
        runBlocking { PlanSetTool(holder).invoke("{\"steps\":" + quote("a") + "}") }

        runBlocking {
            PlanUpdateTool(holder).invoke("{\"index\":1,\"status\":\"done\",\"title\":" + quote("x\ny") + "}")
        }

        assertEquals("x y", holder.snapshot().single().title)
    }
}
