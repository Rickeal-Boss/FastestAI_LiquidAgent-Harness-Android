package com.rickeal.liquidharness.core.agent

import com.rickeal.liquidharness.core.model.AgentMode
import com.rickeal.liquidharness.core.model.ChatMessage
import com.rickeal.liquidharness.core.model.RemoteEndpoint
import com.rickeal.liquidharness.core.model.SamplingParams

/**
 * 一次 run 的输入。**不可变**：run 期间任何状态变化都进 `RunState`，不进这里
 * （否则「这次 run 到底用的是什么参数」在事后无法回答）。
 *
 * 由 `feature-chat` 的 `RunLauncher` 组装（`01-architecture.md` §五 步骤 1）。
 *
 * 🔴 **不含 API Key**：密钥在 `EndpointSecretStore` 里，由 `core-engine` 在发请求那一刻
 * 现取（`00-brief.md` A7）。本对象会进日志与 journal，带密钥就多两处泄漏面。
 */
data class AgentRequest(

    /** 会话 id。null = 无会话归属的一次性 run（子代理 / 单测）。 */
    val conversationId: String? = null,

    /**
     * 已有历史（不含本次 [userInput]）。
     *
     * 语义是「只读输入」：`TurnLoop` 把它复制成工作副本后**不再回读**它 ——
     * 压缩、工具结果回灌都只改工作副本。这样调用方持有的列表不会被内核改写。
     */
    val history: List<ChatMessage> = emptyList(),

    /** 本次用户输入。会被追加到工作副本尾部（绝不在中段插入，`00-brief.md` A8）。 */
    val userInput: String = "",

    /**
     * 本次用户输入随附的附件（W3 多模态）。
     *
     * 只挂在本次用户消息上，**不回灌到历史**的旧消息里 —— 历史里的附件已经随
     * 当时的 `ChatMessage` 存在（调用方从会话里取），这里只补「这一次」。
     * 空 = 纯文本路径，与 W2 逐字节一致。
     */
    val userAttachments: List<com.rickeal.liquidharness.core.model.Attachment> = emptyList(),

    /** 端点配置（含 `kind` / `modelId` / 窗口声明）。**不含密钥**。 */
    val endpoint: RemoteEndpoint,

    /** 采样参数。默认值来自 `SamplingParams`，端点侧可再钳。 */
    val sampling: SamplingParams = SamplingParams(),

    /** 用户自定义的系统指令（设置页里的「自定义人格」）。空串 = 不出现该段。 */
    val systemInstruction: String = "",

    /**
     * 长期记忆正文（W3 接线）。null / 空串 = 不出现该段。
     *
     * ⚠️ 它会**进 system**，因此必须在整个 run 内字节稳定，否则 prompt cache 失效
     * （`00-brief.md` A8）。这也是为什么记忆的读写都必须走「尾部追加」，不能改这里。
     */
    val memoryText: String? = null,

    /**
     * 技能一级披露段（tier-1 元数据：name + description）。
     *
     * W1 **恒传空串**（技能系统是 W4）。留这个入口是为了让「正文永不进 system」
     * 这条纪律（`00-brief.md` A6）从第一天就有明确的落点：
     * 只有元数据能走这里，正文走 user 角色注入。
     */
    val skillsSection: String = "",

    /**
     * 当前计划段（W110 批2，六面「注入层」）。空串 = 不出现该段。
     *
     * 由宿主用 `renderPlanSection(steps)` 渲染（含宿主核验：不可无损回读时返回 null ⇒ 空串），
     * 源是**工具侧真值**而非 UI 镜像。计划在 run 间变化 ⇒ 段变化 ⇒ 段**之后**的内容（停止条件 +
     * 整段 history）本 run 不再命中前缀缓存，段之前仍命中。run 内每 run 只渲染一次（与记忆同纪律）。
     */
    val planSection: String = "",

    /**
     * 子代理递归深度。0 = 用户直接发起的 run。
     *
     * 旧仓靠「子 run 继承父 run 墙钟」间接约束递归，新仓改显式 depth 预算
     * （`01-architecture.md` §6.3）：`depth >= policy.maxSubagentDepth` ⇒ 子代理工具拒绝。
     */
    val depth: Int = 0,

    /**
     * 会话模式（W99）。默认 [AgentMode.AGENT] = 现役行为。
     *
     * 只影响两件事：**下发哪些工具**（`TurnContext.allowedSpecs`）与**执行闸门**
     * （`ToolCallExecutor` 对不在面上的调用直接跳过）。提示词模式段也读它。
     * **不改**工具自身的 `dangerous` / `requiresConfirmation` 静态标志。
     */
    val mode: AgentMode = AgentMode.AGENT,

    /**
     * 「工作区完全读写」放行开关（W99，默认 **false**）。
     *
     * 开启后，审批入口对**三件工作区工具**短路成 `Allowed`（白名单见
     * `ToolApprovalFlow.WORKSPACE_FULL_ALLOW`）：`file_read` / `file_write` /
     * `file_list`。其余工具（含 `memory_write` / `memory_delete` / `clipboard` /
     * MCP / 参数级闸门工具）**一律不放行** —— W201 起 memory_write 也在审批面内：
     * 记忆全局跨会话且每 run 进 system，属跨会话持久化影响面，不因本开关免审。
     *
     * 三条边界：① 只在审批入口短路，不改工具静态标志（设置页与执行闸门的展示不得失真）；
     * ② 与 [mode] 叠加时**模式压过放行** —— ASK / PLAN 下写类工具根本不在工具面上，
     * 即使被历史或幻觉调用也执行不到；③ 审批超时仍回落 `Deny`，放行不吞超时语义。
     *
     * 进请求而不是进 `AgentPolicy`：它是**每次 run 读一次**的开关，不需要重建 runner
     * （policy 是 runner 缓存键的一部分，为它改键会让开关切换重建引擎，代价与收益不成比例）。
     */
    val workspaceFullAccess: Boolean = false,
)
