package com.rickeal.liquidharness.core.agent.loop

import com.rickeal.liquidharness.core.agent.AgentRequest
import com.rickeal.liquidharness.core.agent.approval.ToolApprovalCache
import com.rickeal.liquidharness.core.agent.approval.ToolApprovalHandler
import com.rickeal.liquidharness.core.agent.engine.LlmEngine
import com.rickeal.liquidharness.core.agent.policy.AgentPolicy
import com.rickeal.liquidharness.core.agent.tool.ToolRegistry
import com.rickeal.liquidharness.core.model.AgentEvent
import com.rickeal.liquidharness.core.model.ToolSpec
import com.rickeal.liquidharness.core.model.UsageRecord
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * 一次 run 的全部可变状态与不可变输入的**唯一**载体。
 * 存在理由（这是本仓最重要的一处设计决定）：旧仓 `AgentRunner` 2838 行拆不动的根因
 * **不是文件太长**，是传参范式 —— 每个方法都是
 * `private suspend fun FlowCollector<AgentEvent>.xxx(10~12 个参数)`，抽任何一个方法出来
 * 都要把全部参数再传一遍（实测调用点 `AgentRunner.kt:960-972` 有 11 个实参）⇒ 谁都抽不出
 * 去，只能往同一个方法里继续加分支。新仓铁律（`00-brief.md` A3）：**任何方法参数 ≤ 5 个，
 * 超出的一律进 TurnContext**，于是方法签名恒为 `(ctx) -> Step`，拆分不再需要「先造接缝」。
 *
 * 为什么 [emit] 是构造参数而不是 `FlowCollector` 接收者：旧仓把事件收集器当接收者
 * （`FlowCollector<AgentEvent>.xxx(...)`），导致每个方法都绑定在收集器上、只能从
 * `collect { }` 内部调用。改成函数字段后，`loop/` 里任何类都能发事件，且单测可以传
 * `{ events += it }` 直接断言事件序列（不需要起 Flow）。参数是 `suspend (AgentEvent) -> Unit`
 * 而不是 `FlowCollector`：收集器是 Flow 的实现细节，内核只需要「发出去」这一个动作。
 */
class TurnContext(
    /** 不可变输入。 */
    val request: AgentRequest,
    /** 本次 run 的策略（数字全在这里，`loop/` 内不许出现魔数）。 */
    val policy: AgentPolicy,
    /** 引擎端口。内核不知道它是 HTTP 还是别的什么。 */
    val engine: LlmEngine,
    /** 工具注册中心。W1 无工具时为空注册表，但工具面从第一天就存在。 */
    val tools: ToolRegistry,
    /** 可变运行状态（轮次 / token / 已收文本 / 取消标记）。 */
    val state: RunState,
    /**
     * 审批通道。**按 run 传入**（[com.rickeal.liquidharness.core.agent.AgentRunner.run] 的参数），
     * 不进任何长生命周期对象 —— `AgentRunner` 按端点缓存，持有 UI 回调等于持有 Activity
     * （与 `ToolContext` 的「绝不持有 Activity」同款泄漏面）。`null` = **本 run 没有审批通道**
     * ⇒ 需要审批的工具一律拒绝（fail-closed，见 `ToolApprovalFlow`）。这条默认值让 W1 的
     * 既有调用点（含单测）不需要改动就能编译。
     */
    val approval: ToolApprovalHandler? = null,
    /** 事件出口。**内核发出的每一个 AgentEvent 都必须经过它**，便于单测断言序列。 */
    val emit: suspend (AgentEvent) -> Unit,
    /**
     * 会话级审批缓存（「本会话相同调用不再询问」的授权存储）。
     * `null` = 由 [TurnLoop] 在本次 run 内新建一个 ⇒ 授权范围 = 一次 run（单测 / 无宿主）；
     * 宿主传入会话级实例 ⇒ 跨 run 生效，与 UI 文案「本会话」对齐。
     * **禁止**把它做成进程级单例：那会把上一个会话的授权带进下一个会话。
     */
    val approvalCache: ToolApprovalCache? = null,
    /**
     * W209：用量 sink（与 `AgentRunner.usageSink` 同一个）。`ContextBudget` 把它传给
     * `EngineBackedSummarizer`，让 L2 压缩摘要的 usage 也进账本（l2Runs 单列）。
     */
    val usageSink: (suspend (UsageRecord) -> Unit)? = null,
) {

    /**
     * 取消检查点。**所有协程切换后、所有工具执行前必须先调它。**
     * 用 `ensureActive()` 而不是自查标记：它同时覆盖「Job 被取消」与「线程被中断」，
     * 且抛的是标准 `CancellationException`，不会像布尔标记那样被 `runCatching` 静默吞掉
     * （`AGENTS.md` §五.4）。
     */
    suspend fun checkActive() {
        currentCoroutineContext().ensureActive()
        if (state.cancelled) {
            // 取消标记由 `AgentRunner.cancel()` 置位：`stop()` 之后即便 Job 还没被取消，
            // 也不许再进下一轮（用户点停止 → 引擎断开 → 事件流可能还剩几帧）。
            throw kotlinx.coroutines.CancellationException("run cancelled")
        }
    }

    /**
     * W99：本轮允许**下发并执行**的工具声明 —— 工具面的唯一权威读口。
     * 收窄依据 = [com.rickeal.liquidharness.core.model.AgentMode.allows]（ASK/PLAN 只留
     * `effect == READ`，PLAN 另加计划工具）。提示词、指纹、预算估算、请求体四处的工具面
     * 必须同源，否则会出现「提示词里说只能用只读工具，但请求体把写工具发出去了」。
     * **不做缓存**：注册表本身是并发 Map、工具数 ≤ 数十，每次过滤的代价远低于
     * 「缓存键漏了模式」这类不一致。真正需要 run 内快照的是 `ContextBudget.toolSpecsFor`。
     */
    fun allowedSpecs(): List<ToolSpec> = tools.specs().filter { request.mode.allows(it) }
}

/**
 * 每一步的返回值。**用 sealed 而不是 Boolean** —— 旧仓纪律：
 * 「Boolean → sealed 是消灭静默失败的范式」（知识库 §5）。
 * 旧仓真实事故：`ToolCallStep` 从二态扩到三态时，`if (== NextCall) continue`
 * 把 `Terminal` 静默落成了 `Proceed`，编译不报错，行为回归（`AgentRunner.kt:955-959`）。
 * sealed 的 `when` 在新增分支时强制编译报错，这是它唯一的、也是足够的价值。
 */
sealed interface Step {

    /** 本轮结束，进下一轮。 */
    data object Continue : Step

    /** 同一轮内继续（如：一批工具里还有下一个）。 */
    data object Proceed : Step

    /** 正常终止，**已 emit `Finished`**。 */
    data object Done : Step

    /** 异常终止，**已 emit `Failed` / `Cancelled`**。 */
    data object Terminated : Step
}
