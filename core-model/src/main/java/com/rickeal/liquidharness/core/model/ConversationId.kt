package com.rickeal.liquidharness.core.model

import kotlinx.serialization.Serializable

/**
 * 会话身份：一次对话的稳定标识 + 它所属的沙箱。
 *
 * ## 两个 id 的语义不同（分支的关键）
 *
 * - [conversationId]：**每次新对话 / 分支都新生成** —— 对话历史按它分叉。
 * - [sandboxId]：**同一分支链共享** —— 分支出的对话仍读写同一个沙箱目录，
 *   文件工作区不因分支而分裂；只有「普通新对话」才连 sandboxId 一起换新。
 *
 * 派单卡原文：分支 = 新 conversationId + 同 sandboxId + 全新上下文。
 *
 * 纯契约：不依赖 Android、不依赖任何本仓模块（id 生成走 [newId]）。
 */
@Serializable
data class ConversationIdentity(
    val conversationId: String,
    val sandboxId: String,
    val createdAtMillis: Long,
    /**
     * 会话创建时的**提示词模板快照**（W100/批D）。
     *
     * 快照而不是实时读设置：当前会话改模板必须**不改 system 一个字节**
     * （改一个字 = 整段前缀按全价重算），新会话才取新版。空串 = 无自定义模板。
     * 旧 `conversation.json` 没有这个字段 ⇒ 反序列化取默认空串，不丢会话。
     */
    val promptTemplate: String = "",
    /**
     * 能力面档位（D3）：`standard` / `lightweight`。**会话级不可变**。
     *
     * 属「会话参数」而不是「对话历史」：建会话那一刻定死，之后只读（`val`、无 setter）；
     * [branch] 沿用父会话（分支不换能力面），[switchConversationIdentity] 返回
     * candidate 或 current 整体、不改写字段。旧 `conversation.json` 没有这个字段
     * ⇒ 反序列化取默认 `"standard"`（与 [promptTemplate] 同款兼容，不丢会话）。
     */
    val capabilityMode: String = "standard",
)

/**
 * 普通新对话：conversationId 与 sandboxId **都新生成**（全新工作区）。
 *
 * [nowMillis] 可注入，便于 JVM 单测断言时间戳。
 * [promptTemplate] 是调用方在**建会话这一刻**从设置里取的快照（见 [ConversationIdentity]）。
 * [capabilityMode] 是同一刻定死的能力面档位（见 [ConversationIdentity]）。
 */
fun newConversation(
    // 顺序有意：尾随 lambda 绑定**最后一个参数**，所以函数类型参数必须放最后 ——
    // 全仓既有调用是 `newConversation { 1L }`（尾随 lambda 传时间戳）。
    promptTemplate: String = "",
    capabilityMode: String = "standard",
    nowMillis: () -> Long = { System.currentTimeMillis() },
): ConversationIdentity =
    ConversationIdentity(
        conversationId = newId(),
        sandboxId = newId(),
        createdAtMillis = nowMillis(),
        promptTemplate = promptTemplate,
        capabilityMode = capabilityMode,
    )

/**
 * 从 [from] 分支：新 conversationId、**沿用 from.sandboxId**、新时间戳。
 *
 * 语义 = 派单卡原文「新 conversationId + 同 sandboxId + 全新上下文」：
 * 分支对话与父对话共享沙箱文件，但对话历史独立、上下文全新。
 * 模板快照沿用父会话：它属于「会话参数」，不是「对话历史」，分支不该换掉它。
 * 能力面同样沿用（D3）：capabilityMode 属会话参数，分支不换。
 */
fun branch(
    from: ConversationIdentity,
    nowMillis: () -> Long = { System.currentTimeMillis() },
): ConversationIdentity =
    ConversationIdentity(
        conversationId = newId(),
        sandboxId = from.sandboxId,
        createdAtMillis = nowMillis(),
        promptTemplate = from.promptTemplate,
        capabilityMode = from.capabilityMode,
    )

/**
 * 会话身份切换的**唯一决策点**（W100）：落盘成功才换新，失败保留旧身份。
 *
 * 为什么抽成纯函数：`ChatViewModel` 依赖 `viewModelScope`，本仓测试源集没有
 * `kotlinx-coroutines-test` / Robolectric ⇒ 无法在 JVM 上实例化。把「成功换 / 失败留旧」
 * 这条决策抽出来，才能有一条**真判据**（而不是只靠读代码）。失败时保留旧 identity 的
 * 理由见 `ChatViewModel.newConversation`：留「内存新 sid / 磁盘旧 sid」会让重启后沙箱失联。
 */
fun switchConversationIdentity(
    saved: Boolean,
    candidate: ConversationIdentity,
    current: ConversationIdentity,
): ConversationIdentity = if (saved) candidate else current
