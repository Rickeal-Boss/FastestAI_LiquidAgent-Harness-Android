package com.rickeal.liquidharness.core.agent.tool.tools

import com.rickeal.liquidharness.core.agent.tool.ParamGatedTool
import com.rickeal.liquidharness.core.agent.tool.Tool
import com.rickeal.liquidharness.core.model.AgentJson
import com.rickeal.liquidharness.core.model.PlanStep
import com.rickeal.liquidharness.core.model.PlanStepStatus
import com.rickeal.liquidharness.core.model.ToolEffect
import com.rickeal.liquidharness.core.model.ToolParameter
import com.rickeal.liquidharness.core.model.ToolParamType
import com.rickeal.liquidharness.core.model.ToolResult
import com.rickeal.liquidharness.core.model.ToolSpec
import com.rickeal.liquidharness.core.model.safeCutChars
import kotlinx.serialization.json.JsonPrimitive

/**
 * 会话级计划状态（批 E 的生产者）。
 *
 * ## 为什么状态在工具侧而不是只在 UI state
 *
 * `plan_update(index)` 要知道「当前计划长什么样」，而工具调用无状态 ⇒ 状态只能挂在生命周期
 * 比一次 run 长的地方：`SessionRegistry` 的 per-sandbox 工具表。UI 侧只有**镜像**
 * （`ChatUiState.plan`），由 `PlanUpdated` 单向刷新，UI 不反写。
 *
 * ## 持久化（W110 批1，六面「真值源层」）
 *
 * 通过 [PlanPersister] 落盘到 `sandboxes/<sid>/plan.json`（与 workspace **同级**，模型经
 * canonical jail 读不到它）。三条边界：best-effort（失败不影响工具结果）、**懒加载**（首次
 * [snapshot] 才读盘；可能在主线程）、重启与 LRU 逐出重建均从盘恢复（规则值③作废）。
 */
class PlanStateHolder(private val persister: PlanPersister? = null) {

    /**
     * 懒加载与写入的互斥锁（W110 方案席 P1）：先置 `loaded = true` 再读盘会让并发读者看到
     * 「已加载但 steps 仍空」⇒ 空计划注入。`loaded` 只在**填完 steps 之后**置位（锁内完成）。
     */
    private val lock = Any()

    @Volatile
    private var steps: List<PlanStep> = emptyList()

    @Volatile
    private var loaded: Boolean = false

    fun snapshot(): List<PlanStep> {
        if (loaded) return steps
        synchronized(lock) {
            if (!loaded) {
                steps = persister?.load() ?: emptyList()
                loaded = true
            }
            return steps
        }
    }

    /** 全量替换：标题清空重排，状态一律 PENDING（新一轮计划的起点）。 */
    fun replace(titles: List<String>) {
        synchronized(lock) {
            steps = titles.map { PlanStep(title = oneLineTitle(it)) }
            loaded = true
            persister?.persist(steps)
        }
    }

    /** 单步更新。越界返回 false，由调用方回灌「先 plan_set」的可执行错误。 */
    fun update(index: Int, status: PlanStepStatus, title: String?): Boolean {
        synchronized(lock) {
            if (index !in snapshot().indices) return false
            val current = steps[index]
            steps = steps.toMutableList().also {
                // W111 唯一当前节点：置 in_progress 时把其他 IN_PROGRESS 降回 pending（多值会亮两行 current）。
                if (status == PlanStepStatus.IN_PROGRESS) {
                    for (j in it.indices) {
                        if (j != index && it[j].status == PlanStepStatus.IN_PROGRESS) {
                            it[j] = it[j].copy(status = PlanStepStatus.PENDING)
                        }
                    }
                }
                it[index] = current.copy(
                    title = title?.let(::oneLineTitle)?.ifEmpty { null } ?: current.title,
                    status = status,
                )
            }
            persister?.persist(steps)
            return true
        }
    }
}

/**
 * 计划状态的持久化端口（W110 批1）。
 *
 * 为什么是接口：`core-agent` 不可依赖 `core-data`（AGENTS §四），实现放在 core-data 的
 * `PlanFileStore`，由 `AppContainer` 注入。契约：同步、best-effort —— `load()` 无文件/解析
 * 失败返回 null（按空计划起）；`persist()` 失败静默（不该因磁盘问题让工具调用失败）。
 */
interface PlanPersister {
    fun load(): List<PlanStep>?
    fun persist(steps: List<PlanStep>)
}

/** 标题单行化（换行/制表→空格）：[renderPlan] 一行一步，带换行的标题会让模型按行号回读错位。 */
internal fun oneLineTitle(raw: String): String =
    raw.replace('\n', ' ').replace('\r', ' ').replace('\t', ' ').trim()

/**
 * 会产出计划状态的工具标记。
 *
 * `ToolCallExecutor` 在工具**执行成功后**读 [planSnapshot] 发 `AgentEvent.PlanUpdated` ——
 * 工具自身拿不到事件通道（`Tool.invoke` 只返回 `ToolResult`），而「改完状态再发事件」
 * 必须由执行器在同一处完成，否则两个写者会让 UI 镜像与工具侧状态分家。
 */
interface PlanEmittingTool {
    fun planSnapshot(): List<PlanStep>
}

/**
 * `plan_set`：把计划整体摆出来（全量替换）。
 *
 * 参数用「一行一步」文本（线上 schema 无 `items`，发 `{"type":"array"}` 会被部分端点拒绝）。
 * 审批：`plan_set` 弹卡（一次性承诺）；`plan_update` 只改状态不弹、改标题走参数级闸（W196，见其 KDoc）。
 */
class PlanSetTool(private val holder: PlanStateHolder) : Tool, PlanEmittingTool {

    override val spec: ToolSpec = ToolSpec(
        name = "plan_set",
        description = "Publish or replace the step plan for this conversation: one step per line, max " +
            MAX_STEPS + " steps",
        parameters = listOf(
            ToolParameter(
                "steps",
                ToolParamType.STRING,
                "One step per line; leading list markers such as '1. ' or '- ' are ignored",
            ),
        ),
        category = "plan",
        effect = ToolEffect.WRITE,
        requiresConfirmation = true,
    )

    override suspend fun invoke(argumentsJson: String): ToolResult {
        val raw = stringArg(argumentsJson, "steps")
        val titles = raw.split('\n')
            .map { normalizeTitle(it) }
            .filter { it.isNotEmpty() }
        if (titles.isEmpty()) {
            return ToolResult(name = spec.name, ok = false, errorMessage = "steps is empty: give one step per line")
        }
        if (titles.size > MAX_STEPS) {
            return ToolResult(
                name = spec.name,
                ok = false,
                errorMessage = "too many steps (" + titles.size + " > " + MAX_STEPS + "): merge or drop some",
            )
        }
        holder.replace(titles)
        return ToolResult(name = spec.name, ok = true, output = renderPlan(holder.snapshot()))
    }

    override fun planSnapshot(): List<PlanStep> = holder.snapshot()

    private fun normalizeTitle(line: String): String {
        var t = line.trim()
        // 模型常带列表标记；去掉后再判空，否则「1. 」会变成一条空步骤。
        t = t.removePrefix("- ").removePrefix("* ").trim()
        t = t.replace(LEADING_NUMBER, "").trim()
        t = oneLineTitle(t)
        return if (t.length > MAX_TITLE_CHARS) safeCutChars(t, MAX_TITLE_CHARS) else t
    }

    private companion object {
        /** 12 步足够描述一次任务；上限存在是为了让「计划块」不占满对话。 */
        const val MAX_STEPS = 12
        val LEADING_NUMBER = Regex("^[0-9]{1,2}[.)]\\s+")
    }
}

/**
 * `plan_update`：单步改状态 / 改标题。
 *
 * 审批（W196 订正）：**只改状态不弹卡** —— 逐步弹卡会在一次任务里堆出十几张必须点的卡
 * （审批疲劳比不弹卡更危险）；**改标题走参数级闸门**（[ParamGatedTool]）—— 计划段自 W110 批2
 * 起经 `renderPlanSection` 进 SYSTEM 段，标题是模型可写、跨 run 持续的 system 级内容，
 * 与 `memory_write` 强制审批同一理由，不能成为绕过 `plan_set` 确认点的通道。
 * 这是与审查线「两个计划工具都走审批」建议的**有意分歧**（分歧只剩状态标记）。
 */
class PlanUpdateTool(private val holder: PlanStateHolder) : Tool, PlanEmittingTool, ParamGatedTool {

    override val spec: ToolSpec = ToolSpec(
        name = "plan_update",
        description = "Update one step of the current plan: set its status and optionally its title",
        parameters = listOf(
            ToolParameter("index", ToolParamType.INTEGER, "1-based step index as shown by plan_set"),
            ToolParameter(
                "status",
                ToolParamType.STRING,
                "One of: pending, in_progress, done, blocked, skipped",
                enumValues = STATUS_WIRE,
            ),
            ToolParameter("title", ToolParamType.STRING, "Optional new title for this step", required = false),
        ),
        category = "plan",
        effect = ToolEffect.WRITE,
    )

    /** 改标题才弹卡；判定与 [invoke] 的取值同口径（非原始类型按 `toString` 写入 ⇒ 也算改标题）；解析失败按要弹（fail-closed）。 */
    override fun requiresConfirmationFor(argumentsJson: String): Boolean {
        val args = AgentJson.decodeObjectOrNull(argumentsJson) ?: return true
        val title = args["title"] ?: return false
        return if (title is JsonPrimitive) title.content.isNotBlank() else true
    }

    override suspend fun invoke(argumentsJson: String): ToolResult {
        val index = intArg(argumentsJson, "index", 0) - 1
        val statusRaw = stringArg(argumentsJson, "status").trim().lowercase()
        val status = PlanStepStatus.fromWire(statusRaw)
            ?: return ToolResult(
                name = spec.name,
                ok = false,
                errorMessage = "unknown status '" + statusRaw + "': use one of " + STATUS_WIRE.joinToString(","),
            )
        val title = safeCutChars(oneLineTitle(stringArg(argumentsJson, "title")), MAX_TITLE_CHARS).ifEmpty { null }
        if (!holder.update(index, status, title)) {
            return ToolResult(
                name = spec.name,
                ok = false,
                errorMessage = "index out of range: the plan has " + holder.snapshot().size +
                    " steps; call plan_set first or use a valid 1-based index",
            )
        }
        return ToolResult(name = spec.name, ok = true, output = renderPlan(holder.snapshot()))
    }

    override fun planSnapshot(): List<PlanStep> = holder.snapshot()

    private companion object {
        /** 与 [PlanStepStatus.wire] 同源（枚举侧定义，工具只引用，避免第二份真值）。 */
        val STATUS_WIRE: List<String> = PlanStepStatus.entries.map { it.wire }
    }
}

/**
 * 计划的可回灌文本形态：`1. [in_progress] title`。
 *
 * 纯函数、无 UI 依赖 —— 模型读它确认「我写的计划被正确记录」，UI 另有独立渲染
 * （`feature-chat/PlanProgress`）。
 */
fun renderPlan(steps: List<PlanStep>): String {
    if (steps.isEmpty()) return "plan is empty"
    return steps.mapIndexed { i, step -> (i + 1).toString() + ". [" + step.status.wire + "] " + step.title }
        .joinToString("\n")
}

/** 注入 system 的计划段前缀（ASCII，G16；拼段与「本段是什么」的识别共用这一份）。 */
const val PLAN_SECTION_PREFIX: String =
    "[CURRENT PLAN] Step plan for this conversation (keep it current with plan_update: " +
        "in_progress before starting a step, done or blocked when it ends):\n"

/**
 * 从工具表读计划**真值**（W110 批2 宿主核验读侧）：null = 该沙箱未注册计划工具（或被禁用；
 * 模式收窄发生在 `allowedSpecs`，不影响本读侧）。
 *
 * 为什么从工具侧读而不是 UI 镜像：镜像在「进程重启 / 分支 / 工具表重建」后可能为空，而盘上
 * 计划已恢复进 holder；注入源若取镜像，批1 的持久化就永远进不了 system。
 * 会触发 holder 懒加载（磁盘 IO）⇒ 调用方须在 IO 线程。
 */
fun planTruthOf(registry: com.rickeal.liquidharness.core.agent.tool.ToolRegistry): List<PlanStep>? =
    ((registry.get("plan_set") ?: registry.get("plan_update")) as? PlanEmittingTool)?.planSnapshot()

/** 镜像是否需以工具侧为准刷新（W110 批2 核验判据）：工具侧空**不抹 UI**（fail-safe）。 */
fun planMirrorNeedsRefresh(mirror: List<PlanStep>, truth: List<PlanStep>?): Boolean =
    truth != null && truth.isNotEmpty() && truth != mirror

/**
 * 注入 system 的**计划段**（W110 批2，六面「注入层」+ 宿主核验）。
 *
 * 为什么由宿主渲染：计划真值在工具侧，模型跨 run 看不到上一轮工具结果（历史重建只回灌气泡
 * 的 toolCalls/results，`plan_update` 输出可能在被压段里）⇒ 宿主每 run 注入是唯一可靠通道。
 *
 * ## 宿主核验（本函数即判据）
 *
 * 注入前核验快照**可无损回读**：步骤非空、行数 == 步骤数、每行 `<i>. [<wire>] ` 开头
 * （标题已在写点单行化）；不过 ⇒ 返回 null 不注入（fail-closed），绝不给行号错位的计划。
 *
 * ⚠️ 代价：计划在 run 间变化 ⇒ 本段变化 ⇒ 段**之后**的内容（STOP_CONDITIONS + 整段 history）
 * 本 run 不再命中前缀缓存，段之前仍命中 —— 这是把本段排在靠尾部的唯一理由。
 */
fun renderPlanSection(steps: List<PlanStep>): String? {
    if (steps.isEmpty()) return null
    val body = renderPlan(steps)
    val lines = body.split('\n')
    // 核验：行数必须等于步骤数，且每行以 `<i>. [<wire>] ` 开头（标题单行 ⇒ 不会被拆行）。
    if (lines.size != steps.size) return null
    val wellFormed = lines.withIndex().all { (i, line) ->
        line.startsWith((i + 1).toString() + ". [" + steps[i].status.wire + "] ")
    }
    return if (wellFormed) PLAN_SECTION_PREFIX + body else null
}

/** 装配两个计划工具（同一 [PlanStateHolder] 实例；顺序固定）。 */
fun planTools(holder: PlanStateHolder): List<Tool> = listOf(
    PlanSetTool(holder),
    PlanUpdateTool(holder),
)

/**
 * 单步标题的字符上限（W102 从 [PlanSetTool] 的 companion 提到文件级）。
 *
 * `plan_set` 一直截断到 120；`plan_update` 的 `title` 此前无上限 —— 同块两行可能一行 120、
 * 另一行上万字符。两处共用同一常量，超长截断而不是拒绝（长标题不是错误，是啰嗦）。
 */
private const val MAX_TITLE_CHARS = 120
