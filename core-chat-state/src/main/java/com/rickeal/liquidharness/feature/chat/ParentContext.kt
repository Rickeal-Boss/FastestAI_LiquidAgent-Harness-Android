package com.rickeal.liquidharness.feature.chat

import com.rickeal.liquidharness.core.chat.ChatBubble
import com.rickeal.liquidharness.core.chat.SessionCompression
import com.rickeal.liquidharness.core.model.AgentMode
import com.rickeal.liquidharness.core.model.ConversationIdentity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 「回到父对话」的暂存快照（W123，分支单向门收口）。
 *
 * 分支 = 新 conversationId + 同 sandboxId + 全新上下文；父对话的气泡只活在
 * `ChatUiState`（进程内存），分支瞬间不暂存就永久丢失。本快照在**分支前**捕获
 * 父对话的四件套：身份（回退的目标）、气泡与压缩指针（界面还原）、模式（本段对话态）。
 * 用量 / 轮次是 run 量纲，不随回退还原。
 */
internal class StashedParent(
    val identity: ConversationIdentity,
    val bubbles: List<ChatBubble>,
    val compression: SessionCompression?,
    val mode: AgentMode,
)

/**
 * 父对话链接的**纯状态机**（W123）。
 *
 * 生命周期三条（与 [BranchReturnOps] 的编排一一对应）：
 * - **branch 时 stash**：当前对话成为「父」；重复分支覆盖为最近父（祖父不可达，单层语义）；
 * - **newConversation 时 clear**：普通新对话换了沙箱，跨沙箱回退不提供；
 * - **回退成功后 clear**：一次性语义 —— 回到父对话后分支上下文不保留（不做成来回切换）。
 *
 * `canReturn` 是给 UI 的渲染开关（溢出菜单「回到父对话」只在有链接时出现）。
 * 不持协程句柄、不碰 Android ⇒ JVM 可测。
 */
internal class ParentContext {

    private val _canReturn = MutableStateFlow(false)

    /** 非空 = 当前存在可回退的父对话（UI 据此渲染菜单项）。 */
    val canReturn: StateFlow<Boolean> = _canReturn.asStateFlow()

    private var stashed: StashedParent? = null

    /** 分支前调用：把当前对话暂存为「父」。重复分支覆盖（单层语义，见类头）。 */
    fun stash(
        identity: ConversationIdentity,
        bubbles: List<ChatBubble>,
        compression: SessionCompression?,
        mode: AgentMode,
    ) {
        stashed = StashedParent(identity, bubbles, compression, mode)
        _canReturn.value = true
    }

    /** 只读窥视（回退**成功后**才 clear：落盘失败保留链接，用户可重试）。 */
    fun peek(): StashedParent? = stashed

    /** 切断链接（新对话 / 回退成功）。 */
    fun clear() {
        stashed = null
        _canReturn.value = false
    }
}
