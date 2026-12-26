package com.rickeal.liquidharness.feature.chat

import com.rickeal.liquidharness.core.data.AppContainer
import com.rickeal.liquidharness.core.model.AgentMode
import com.rickeal.liquidharness.core.model.ConversationIdentity
import com.rickeal.liquidharness.core.model.branch as branchIdentity
import com.rickeal.liquidharness.core.model.newConversation as newConversationIdentity
import com.rickeal.liquidharness.core.model.switchConversationIdentity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first

/**
 * W188（G10 拆分，自 `ConversationOps.kt` 迁出）：会话身份状态机（[BranchSessionPort] 实现）。
 * 原文件 495/500 贴线且身份链/导入链同住一处；拆出后 ConversationOps 只留会话级写动作。
 */
internal class SessionIdentityState(private val container: AppContainer) : BranchSessionPort {

    /** 当前会话身份（sandboxId 定工具根，promptTemplate 是本段快照）。 */
    override var identity: ConversationIdentity = newConversationIdentity()
        private set

    /** 下一段对话的默认模式（设置页可改；本段对话用 `ChatUiState.mode`）。 */
    var defaultMode: AgentMode = AgentMode.AGENT
        private set

    /** 下一段对话的提示词模板（空串 = 默认）。 */
    var defaultTemplate: String = ""
        private set

    /**
     * 首启引导门闩（W102）：`bootstrap` 的 `first()`/`load()` 是挂起点，窗口期内 [identity]
     * 还是构造期随机 sid；此时发消息会让首条 run 建到重启后不再被引用的工具根。
     * 发送侧运行体先 await 本门闩；**必须 finally 开门**（抛异常不开门 = 发送永久挂起，
     * 比错一个 sid 更坏）。
     */
    private val ready = CompletableDeferred<Unit>()

    /** 等首启引导完成（立即返回 = 已完成）。 */
    suspend fun awaitReady() = ready.await()

    /**
     * 启动引导。顺序不可交换：先读设置，再恢复/新建身份 —— 首会话的 `promptTemplate` 快照
     * 必须取到设置里的当前值。@param onSaveFailed 首启写盘失败时的留痕回调（固定账码）。
     */
    suspend fun bootstrap(onSaveFailed: () -> Unit) {
        try {
            defaultMode = container.settings.agentMode.first()
            defaultTemplate = container.settings.promptTemplate.first()
            val loaded = container.sessionStore.load()
            identity = loaded ?: newConversationIdentity(promptTemplate = defaultTemplate).also {
                // 首启没有旧值可回退：写失败只能留痕（不静默），内存态照常可用。
                if (!container.sessionStore.save(it)) onSaveFailed()
            }
            // B8：恢复/新建的 sid 必须在首帧挂起点之前成为「当前会话」指针（零 IO）。
            container.activateSession(identity.sandboxId)
        } finally {
            ready.complete(Unit)
            // W117：引导收口同时开工具页的冷启门闩 —— 引导失败也开门，防工具页永久挂起。
            container.settleSessionBootstrap()
        }
    }

    /**
     * 换一段新会话身份。
     *
     * @return true = 落盘成功且内存态已切换；false = 保留旧身份（与磁盘一致）。
     */
    suspend fun rotate(onSaveFailed: () -> Unit): Boolean {
        val previous = identity
        val candidate = newConversationIdentity(promptTemplate = defaultTemplate)
        val saved = container.sessionStore.save(candidate)
        identity = switchConversationIdentity(saved, candidate, previous)
        // B8：拨「当前会话」指针与身份切换同刻（零 IO）——工具页此后不可能读到旧会话的表。
        container.activateSession(identity.sandboxId)
        if (!saved) onSaveFailed()
        return saved
    }

    /** 默认模式：只更新缓存（下一段对话生效），写盘由宿主负责。 */
    fun setDefaultMode(mode: AgentMode) {
        defaultMode = mode
    }

    /**
     * 从当前身份**分支**（W110 批4）：新 conversationId + 沿用父 sandboxId（共享文件工作区
     * 与计划状态，见 `w105-acceptance` 规则值①②③）+ 全新上下文 + 沿用父模板快照。
     *
     * 与 [rotate] 同一 TOCTOU 纪律：**落盘成功才切换内存态**，失败保留旧身份并留痕。
     */
    override suspend fun branch(onSaveFailed: () -> Unit): Boolean {
        val previous = identity
        val candidate = branchIdentity(previous)
        val saved = container.sessionStore.save(candidate)
        identity = switchConversationIdentity(saved, candidate, previous)
        // B8：分支同样在身份切换同刻拨指针（沿父 sid，拨指针幂等）。
        container.activateSession(identity.sandboxId)
        if (!saved) onSaveFailed()
        return saved
    }

    /**
     * 回到父对话（W123，分支单向门收口）：恢复分支前暂存的父身份。与 [rotate] / [branch]
     * 同一 TOCTOU 纪律（落盘成功才切换内存态），失败保留当前身份并留痕 —— 调用方
     * （`BranchReturnOps`）据返回值决定是否切断父链接。父身份沿分支链沙箱 ⇒ 拨指针幂等。
     */
    override suspend fun restoreParent(parent: ConversationIdentity, onSaveFailed: () -> Unit): Boolean {
        val previous = identity
        val saved = container.sessionStore.save(parent)
        identity = switchConversationIdentity(saved, parent, previous)
        container.activateSession(identity.sandboxId)
        if (!saved) onSaveFailed()
        return saved
    }

    /** 保存下一段对话的提示词模板（空串 = 恢复默认）。只写设置，不动本段快照。 */
    suspend fun saveTemplate(template: String) {
        container.settings.setPromptTemplate(template)
        // 重新读一次：设置层可能对空串做「删键恢复默认」的归一（W100/批D）。
        defaultTemplate = container.settings.promptTemplate.first()
    }
}
