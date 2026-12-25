package com.rickeal.liquidharness.feature.chat

import com.rickeal.liquidharness.core.agent.approval.ApprovalGenerationGate
import com.rickeal.liquidharness.core.chat.ChatBubble
import com.rickeal.liquidharness.core.chat.ChatUiState
import com.rickeal.liquidharness.core.chat.SessionCompression
import com.rickeal.liquidharness.core.model.AgentMode
import com.rickeal.liquidharness.core.model.ConversationIdentity
import com.rickeal.liquidharness.core.model.PlanStep
import com.rickeal.liquidharness.core.model.Role
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W124 外审 P2-3：`BranchReturnOps` 编排层的三条 JVM 判据。
 *
 * W123 只有 [ParentContext] 纯状态机 7 条，编排层（身份落盘 / 清链接 / 刷 UI 的时序）
 * 零用例 —— 三条真实窗口（P1-1 / P2-1 / P2-2）恰好落在这个空格子里。W124 把 session / ops
 * 收窄成 [BranchSessionPort] / [BranchOpsPort]，替身即可驱动整条编排，`AppContainer` 不进测试面。
 *
 * 判据命名的「必红」语义：
 * - 失败恢复：去掉 else 里的 state.update ⇒ 断言父气泡回屏失败；
 * - 成功收敛：把 clear 提前到 sync 前 / 去掉代次门 ⇒ 「迟到完成不写 UI」失败；
 * - 连点门：去掉 [BranchReturnOps.branch] 的 switching 早退 ⇒ 第二次 stash 覆盖空白快照。
 */
private fun identity(id: String = "parent") = ConversationIdentity(
    conversationId = id,
    sandboxId = "sandbox-" + id,
    createdAtMillis = 1000L,
)

private fun bubble(id: String, text: String) = ChatBubble(id = id, role = Role.USER, text = text)

private fun compression() = SessionCompression(
    headBubbleCount = 4,
    droppedFromId = "b1",
    droppedToId = "b2",
    summaryText = "摘要",
    droppedBubbleCount = 2,
    savingTokens = 10,
)

class BranchReturnOpsTest {

    /** 可编排的 session 替身：branch / restoreParent 的返回值与回调由用例控制。 */
    private class FakeSession(
        override var identity: ConversationIdentity,
        private val branchResult: () -> Boolean = { true },
        private val restoreResult: () -> Boolean = { true },
    ) : BranchSessionPort {
        var branchCalls = 0
        var restoreCalls = 0

        override suspend fun branch(onSaveFailed: () -> Unit): Boolean {
            branchCalls++
            return branchResult().also { if (!it) onSaveFailed() }
        }

        override suspend fun restoreParent(parent: ConversationIdentity, onSaveFailed: () -> Unit): Boolean {
            restoreCalls++
            return restoreResult().also { if (!it) onSaveFailed() }
        }
    }

    private class FakeOps : BranchOpsPort {
        var mcpSyncs = 0
        var planSyncs = 0

        override suspend fun syncMcpTools(sandboxId: String) {
            mcpSyncs++
        }

        override suspend fun syncPlanMirror(sandboxId: String, isActive: () -> Boolean): List<PlanStep>? {
            planSyncs++
            return null
        }
    }

    private class Fixture(
        branchResult: () -> Boolean = { true },
        restoreResult: () -> Boolean = { true },
    ) {
        val parent = identity("parent")
        val state = MutableStateFlow(
            ChatUiState(
                bubbles = listOf(bubble("b1", "父对话"), bubble("b2", "第二句")),
                compression = compression(),
                mode = AgentMode.AGENT,
            ),
        )
        val session = FakeSession(parent, branchResult, restoreResult)
        val ops = FakeOps()
        val gate = ApprovalGenerationGate()
        var resets = 0
        var saveFailures = 0
    }

    /** P1-1：branch 落盘失败 ⇒ 父气泡 / 压缩指针 / 模式必须回屏，链接切断，留痕一次。 */
    @Test
    fun branchSaveFailureRestoresParentScene() = runBlocking {
        val f = Fixture(branchResult = { false })
        // 用同一个 runBlocking scope 重建，保证 launch 在本测试返回前完成。
        val sut = BranchReturnOps(
            f.state, f.session, f.ops, this, f.gate,
            resetForNewContext = {
                f.resets++
                f.gate.newConversation()
                f.state.value = ChatUiState(mode = AgentMode.AGENT)
            },
            onIdentitySaveFailed = { f.saveFailures++ },
        )
        sut.branch()
        kotlinx.coroutines.withTimeout(3_000) {
            while (f.state.value.bubbles.size != 2) kotlinx.coroutines.yield()
        }

        assertEquals("落盘失败必须恢复父气泡", 2, f.state.value.bubbles.size)
        assertEquals("父对话", f.state.value.bubbles[0].text)
        assertEquals(4, f.state.value.compression?.headBubbleCount)
        assertEquals(AgentMode.AGENT, f.state.value.mode)
        assertFalse("落盘失败后链接必须切断（身份仍是父，回退会回到自己）", sut.canReturnToParent.value)
        assertEquals(1, f.saveFailures)
        assertEquals(1, f.resets)
    }

    /** P2-1：回退成功 ⇒ 气泡与链接同刻收敛（先恢复 UI、再清链接），sync 各一次。 */
    @Test
    fun returnToParentRestoresSceneAndClearsLinkAtomically() = runBlocking {
        val f = Fixture(restoreResult = { true })
        val sut = BranchReturnOps(
            f.state, f.session, f.ops, this, f.gate,
            resetForNewContext = {
                f.resets++
                f.gate.newConversation()
                f.state.value = ChatUiState(mode = AgentMode.AGENT)
            },
            onIdentitySaveFailed = { f.saveFailures++ },
        )
        sut.branch() // 先 stash 父快照；branch 成功 ⇒ 身份换到分支
        kotlinx.coroutines.yield()
        assertTrue(sut.canReturnToParent.value)
        assertEquals(0, f.state.value.bubbles.size) // resetForNewContext 清空

        sut.returnToParent()
        kotlinx.coroutines.yield()
        kotlinx.coroutines.yield()

        assertEquals(2, f.state.value.bubbles.size)
        assertEquals("父对话", f.state.value.bubbles[0].text)
        assertEquals(4, f.state.value.compression?.headBubbleCount)
        assertFalse("回退成功后链接一次性切断", sut.canReturnToParent.value)
        // branch 成功也各调一次 sync，回退成功再各一次 ⇒ 共 2（此处断言「回退也走了 sync」）。
        assertEquals(2, f.ops.mcpSyncs)
        assertEquals(2, f.ops.planSyncs)
        assertEquals(1, f.session.restoreCalls)
    }

    /** P2-1：落盘期间代次失效（用户开新对话）⇒ 迟到完成整块丢弃，绝不写父气泡。 */
    @Test
    fun staleReturnCompletionDoesNotWriteParentScene() = runBlocking {
        val f = Fixture()
        var resumeRestore = false
        // 同一个 session 替身：branch 立即成功，restoreParent 可暂停 ⇒ 全程一个 sut，
        // 保证 stash 的父快照与被测的 returnToParent 是同一份（外审 P2-1 交错窗口）。
        val session = object : BranchSessionPort by f.session {
            override suspend fun restoreParent(parent: ConversationIdentity, onSaveFailed: () -> Unit): Boolean {
                while (!resumeRestore) kotlinx.coroutines.yield()
                return true
            }
        }
        val sut = BranchReturnOps(
            f.state, session, f.ops, this, f.gate,
            resetForNewContext = {
                f.resets++
                f.gate.newConversation()
                f.state.value = ChatUiState(mode = AgentMode.AGENT)
            },
            onIdentitySaveFailed = { f.saveFailures++ },
        )
        sut.branch()
        kotlinx.coroutines.yield()
        assertTrue(sut.canReturnToParent.value)

        sut.returnToParent() // launch 在 restoreParent 的 yield 循环里挂起
        kotlinx.coroutines.yield()
        f.gate.newConversation() // 用户开新对话 ⇒ 代次 +1（此时父快照必须保留）
        resumeRestore = true
        kotlinx.coroutines.yield()
        kotlinx.coroutines.yield()

        assertEquals("迟到完成不得把父气泡写进新上下文", 0, f.state.value.bubbles.size)
        // 措辞按实：迟到完成**不**由本方法切断链接，但真实 newConversation 的 rotate 成功分支
        // 会 clearParentLink ⇒ 「可重试」不成立。此处只断言本方法没有销毁 stash。
        assertTrue("迟到完成不得由本方法销毁父快照", sut.canReturnToParent.value)
    }

    /**
     * W125 外审 P1-1：代次在 `restoreParent` **之前**已失效 ⇒ 前门必须早退，
     * `restoreParent` 一次都不许被调用（它进去就已经落盘父身份 / 回拨内存身份 / 拨沙箱指针）。
     *
     * 变异验证：删掉 `returnToParent` 里 `session.restoreParent` 之前那道
     * `if (!runGate.isCurrent(generation)) return@launch` ⇒ `restoreCalls` 变 1 ⇒ 本条判红。
     */
    @Test
    fun staleReturnNeverTouchesIdentityOrDisk() = runBlocking {
        val f = Fixture()
        val switchGate = IdentitySwitchGate()
        val sut = BranchReturnOps(
            f.state, f.session, f.ops, this, f.gate,
            resetForNewContext = {
                f.resets++
                f.gate.newConversation()
                f.state.value = ChatUiState(mode = AgentMode.AGENT)
            },
            onIdentitySaveFailed = { f.saveFailures++ },
            switchGate = switchGate,
        )
        sut.branch()
        kotlinx.coroutines.yield()
        assertTrue(sut.canReturnToParent.value)

        sut.returnToParent()
        // 同步段已结束（switching / peek / reset / generation 已取），launch 体尚未被调度；
        // 此时代次再 +1 ⇒ 前门判定必然失败（**不 yield**，保证门判定发生在 bump 之后）。
        f.gate.newConversation()
        kotlinx.coroutines.yield()
        kotlinx.coroutines.yield()

        assertEquals("迟到完成不得改身份 / 磁盘 / 沙箱指针", 0, f.session.restoreCalls)
        assertEquals("迟到完成不得写父气泡", 0, f.state.value.bubbles.size)
        // W180：前门早退也必须收口 begin 的令牌（漏收口 ⇒ isSwitching 永真、awaitCurrent 白等 5s）。
        kotlinx.coroutines.withTimeout(2_000) {
            while (switchGate.isSwitching()) kotlinx.coroutines.yield()
        }
        assertFalse("前门早退后令牌必须已收口（isSwitching 不得永真）", switchGate.isSwitching())
    }

    /**
     * W129/D1 缺口暴露（characterization —— ⚠️ 如实钉住现状，**不是通过判据**）。
     *
     * `restoreParent` 的 `sessionStore.save()` 是挂起点：前门在**调用前**判 current，但 save
     * 挂起期间用户开新对话 ⇒ 代次失效；save 完成后后门只挡 UI 写回与清链接，**不挡
     * restoreParent 内部已发生的落盘 / 身份回拨 / 沙箱指针拨动**（W126 挂账 P1-1「挂起窗口」
     * + P2-1「三步互斥」的真实所指，W125 的前门只覆盖了调用前窗口）。
     *
     * 本条把现状钉死：测试桩里 `persistCalls++` **模拟** save 副作用（真实落盘由域外
     * SessionStore.save 执行，测试桩触达不到）=1 证明代次失效时 restoreParent 仍被调用；
     * 而后门仍能挡住 UI/链接。
     * **完整修复必须把「代次检查 + SessionStore.save」原子化**（落 `core-data.SessionStore`，
     * D 线独占域 = core-chat-state + app 导航，不越界）——修复落地后本条的 `persistCalls`
     * 断言会变红，届时须改写为「归位未发生」的判据。本波只补读侧判据 + 如实挂 ⓓ，
     * 不冒进做域外的部分修复（否则留下「磁盘=父 / 内存=新会话」的重启沙箱失联）。
     */
    @Test
    fun staleReturnStillInvokesRestoreDuringSaveWindow() = runBlocking {
        val f = Fixture()
        var resumeRestore = false
        var persistCalls = 0
        val session = object : BranchSessionPort by f.session {
            override suspend fun restoreParent(parent: ConversationIdentity, onSaveFailed: () -> Unit): Boolean {
                persistCalls++ // 模拟 SessionStore.save(parent) 的落盘副作用（在挂起点之前）
                while (!resumeRestore) kotlinx.coroutines.yield()
                return true
            }
        }
        val sut = BranchReturnOps(
            f.state, session, f.ops, this, f.gate,
            resetForNewContext = {
                f.resets++
                f.gate.newConversation()
                f.state.value = ChatUiState(mode = AgentMode.AGENT)
            },
            onIdentitySaveFailed = { f.saveFailures++ },
        )
        sut.branch()
        kotlinx.coroutines.yield()
        assertTrue(sut.canReturnToParent.value)

        sut.returnToParent() // launch 进入 restoreParent，persistCalls=1 后挂在 yield 循环
        kotlinx.coroutines.yield()
        f.gate.newConversation() // save 挂起期间代次失效
        resumeRestore = true
        kotlinx.coroutines.yield()
        kotlinx.coroutines.yield()

        assertEquals("save 挂起窗口内代次失效，父身份落盘副作用仍已发生（缺口如实钉住）", 1, persistCalls)
        assertEquals("后门仍挡住 UI 写回", 0, f.state.value.bubbles.size)
        assertTrue("后门仍保留父链接（未被本方法销毁）", sut.canReturnToParent.value)
    }

    /**
     * W125 外审 P3-3：切换在途时菜单项必须消失（否则用户点了被 switching 门静默早退）。
     *
     * 变异验证：把 `syncCanReturn` 里的 `&& !switching.value` 去掉（或 `switching` 改回
     * AtomicBoolean 直连 `parentContext.canReturn`）⇒ 在途断言 `assertFalse` 判红。
     */
    @Test
    fun menuHiddenWhileSwitchingInFlight() = runBlocking {
        val f = Fixture(branchResult = { true })
        var paused = false
        class PausedSession : BranchSessionPort by f.session {
            override suspend fun branch(onSaveFailed: () -> Unit): Boolean {
                while (!paused) kotlinx.coroutines.yield()
                return true
            }
        }
        val sut = BranchReturnOps(
            f.state, PausedSession(), f.ops, this, f.gate,
            resetForNewContext = {
                f.resets++
                f.gate.newConversation()
                f.state.value = ChatUiState(mode = AgentMode.AGENT)
            },
            onIdentitySaveFailed = { f.saveFailures++ },
        )
        sut.branch() // stash 父快照（canReturn=true），随后在 branch() 里挂起
        kotlinx.coroutines.yield() // 让 launch 调度到 PausedSession.branch 的挂起点
        assertFalse("切换在途时菜单项必须消失（点击会静默早退）", sut.canReturnToParent.value)

        paused = true
        kotlinx.coroutines.yield()
        kotlinx.coroutines.yield()
        assertTrue("切换完成后菜单项必须回来", sut.canReturnToParent.value)
    }

    /** P2-2：切换在途重复 branch ⇒ 早退，不把 reset 后的空快照覆盖成「父」。 */
    @Test
    fun reBranchWhileSwitchingKeepsRealParentSnapshot() = runBlocking {
        val f = Fixture(branchResult = { true })
        var paused = false
        class PausedSession : BranchSessionPort by f.session {
            override suspend fun branch(onSaveFailed: () -> Unit): Boolean {
                while (!paused) kotlinx.coroutines.yield()
                return true
            }
        }
        val sut = BranchReturnOps(
            f.state, PausedSession(), f.ops, this, f.gate,
            resetForNewContext = {
                f.resets++
                f.gate.newConversation()
                f.state.value = ChatUiState(mode = AgentMode.AGENT)
            },
            onIdentitySaveFailed = { f.saveFailures++ },
        )
        sut.branch() // 第一次：stash 真父快照，随后在 branch() 里挂起
        kotlinx.coroutines.yield() // 让 launch 调度到 PausedSession.branch 的挂起点
        val stashedParent = f.state.value // reset 后空白 —— 若第二次 stash 成功，父会被它覆盖
        assertEquals(0, stashedParent.bubbles.size)

        sut.branch() // 第二次：必须被 switching 门早退
        assertEquals("第二次 branch 不得触发 reset", 1, f.resets)

        paused = true
        kotlinx.coroutines.yield()
        kotlinx.coroutines.yield()
        sut.returnToParent() // 恢复的应是真父（2 条气泡），不是空快照
        kotlinx.coroutines.yield()
        kotlinx.coroutines.yield()
        assertEquals("真父快照未被连点覆盖", 2, f.state.value.bubbles.size)
        assertEquals("父对话", f.state.value.bubbles[0].text)
    }

    /** W182：两条切换入口在途都置 identitySwitching=true，提交收口后清 false（发送键可见禁用、不静默吞点击）。 */
    @Test
    fun branchAndReturnTrackIdentitySwitchingAroundCommit() = runBlocking {
        val f = Fixture()
        val sut = BranchReturnOps(
            f.state, f.session, f.ops, this, f.gate,
            resetForNewContext = {
                f.resets++
                f.gate.newConversation()
                f.state.value = ChatUiState(mode = AgentMode.AGENT)
            },
            onIdentitySaveFailed = { f.saveFailures++ },
        )
        sut.branch()
        assertTrue("branch 在途必须置 identitySwitching=true", f.state.value.identitySwitching)
        kotlinx.coroutines.withTimeout(3_000) {
            while (f.state.value.identitySwitching) kotlinx.coroutines.yield()
        }
        assertFalse("branch 收口后必须清 identitySwitching", f.state.value.identitySwitching)
        assertTrue(sut.canReturnToParent.value)

        sut.returnToParent()
        assertTrue("returnToParent 在途必须置 identitySwitching=true", f.state.value.identitySwitching)
        kotlinx.coroutines.withTimeout(3_000) {
            while (f.state.value.identitySwitching) kotlinx.coroutines.yield()
        }
        assertFalse("returnToParent 收口后必须清 identitySwitching", f.state.value.identitySwitching)
    }

    /**
     * W183：两入口必须有全局切换在途早退（与 newConversation 同纪律，防跨会话身份串台），
     * 且两处 finally 清零都必须带 isSwitching 守卫（外审 n4：被更新意图取代时旧协程不得
     * 提前清新意图的在途态 —— 删守卫变异必须转红）。
     */
    @Test
    fun branchAndReturnGateOnGlobalSwitchAndGuardFinallyClears() {
        val rel = "src/main/java/com/rickeal/liquidharness/feature/chat/BranchReturnOps.kt"
        val src = listOf(File(rel), File("core-chat-state/$rel")).firstOrNull { it.isFile }?.readText()
        assertNotNull("BranchReturnOps.kt 不可达——不得静默跳过", src)
        val branchIdx = src!!.indexOf("fun branch() {")
        val retIdx = src.indexOf("fun returnToParent() {")
        assertTrue("branch/returnToParent 必须存在", branchIdx >= 0 && retIdx > branchIdx)
        val branchEarly = src.indexOf("if (switchGate.isSwitching()) return", branchIdx)
        val branchCas = src.indexOf("compareAndSet(false, true)", branchIdx)
        val retEarly = src.indexOf("if (switchGate.isSwitching()) return", retIdx)
        val retCas = src.indexOf("compareAndSet(false, true)", retIdx)
        assertTrue(
            "branch/returnToParent 必须在各自 CAS 之前早退全局切换在途 [$branchEarly,$branchCas,$retEarly,$retCas]",
            branchEarly in branchIdx until branchCas && retEarly in retIdx until retCas,
        )
        assertEquals(
            "两处 identitySwitching 清零都必须是 if (!switchGate.isSwitching()) 守卫形态",
            2,
            src.split("if (!switchGate.isSwitching()) state.update { it.copy(identitySwitching = false) }").size - 1,
        )
    }
}
