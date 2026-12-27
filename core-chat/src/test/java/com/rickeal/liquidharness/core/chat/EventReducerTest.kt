package com.rickeal.liquidharness.core.chat

import com.rickeal.liquidharness.core.agent.loop.FILTERED_KIND
import com.rickeal.liquidharness.core.agent.loop.TRUNCATED_KIND
import com.rickeal.liquidharness.core.model.AgentEvent
import com.rickeal.liquidharness.core.model.BottleneckReport
import com.rickeal.liquidharness.core.model.PlanStep
import com.rickeal.liquidharness.core.model.PlanStepStatus
import com.rickeal.liquidharness.core.model.Role
import com.rickeal.liquidharness.core.model.TerminationReason
import com.rickeal.liquidharness.core.model.ToolCall
import com.rickeal.liquidharness.core.model.ToolResult
import com.rickeal.liquidharness.core.model.ToolSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [EventReducer] 的纯函数单测。
 *
 * 这些用例覆盖的是「流式路径的静默失败」—— 它们不会崩溃、不会报错，只会让界面
 * 停在错误状态（永远转圈 / 空回答 / 半截文本 / 工具卡永远转）。旧仓这类 bug 只能
 * 靠真机点出来，所以这里把每条不变量都钉成断言。
 *
 * ## 相对 W1 版本增删的用例与理由
 *
 * 删：
 * - `textDeltaCreatesStreamingBubble` / `textDeltaAppendsToSameBubble` /
 *   `finishedFinalizesAndClearsStreaming`：W1 把在途文本塞进 `bubbles` 并打
 *   `streaming` 标记，本轮改为 `StreamingState` 单一真源（气泡列表只放定稿内容），
 *   旧断言的对象已不存在。对应行为由下面三条 `streaming*` 用例接管。
 *
 * 增：
 * - `toolResultWithoutStartedTraceIsIgnored` / `toolSkippedWithoutStartedTraceIsIgnored`：
 *   钉 `AGENTS.md` §五.3「ToolResultReceived / ToolSkipped 只更新不新建」。
 * - `approvalRequestedDoesNotWritePendingApproval` / `approvalRequestedOnEmptyStateLeavesNoCard`：
 *   钉「审批卡单写者」—— 归约器不再写 `pendingApproval`，唯一产地是 ViewModel 的
 *   handler（外审 §四.1）。**原用例 `approvalRequestedOverwritesPrevious` 已删除**：
 *   它钉的是「归约器覆盖写」，而那正是本轮要去掉的第二个写者。
 * - `retryingClearsStreamingText` / `streamResetClearsStreamingText`：钉「两条事件
 *   语义不同但都要清缓冲」—— 分开测是为了将来给 Retrying 加「重试中」提示时，
 *   StreamReset 的行为不被顺手改掉。
 * - `bubbleIdsAreUnique`：气泡 id 改用 `newId()` 后，同角色连发两条不得撞 key。
 * - `finishedAttachesTracesToBubble`：run 结束后轨迹必须跟着气泡走，否则工具过程
 *   随流式区一起从屏幕上消失。
 */
class EventReducerTest {

    private val initial = ChatUiState()

    @Test
    fun textDeltaCreatesStreamingText() {
        val next = EventReducer.reduce(initial, AgentEvent.TextDelta("he"))
        assertEquals("he", next.streaming.text)
        assertTrue(next.streaming.isStreaming)
        assertTrue(next.isStreaming)
        assertEquals(0, next.bubbles.size)
    }

    @Test
    fun textDeltaAppendsToSameStream() {
        var state = EventReducer.reduce(initial, AgentEvent.TextDelta("he"))
        state = EventReducer.reduce(state, AgentEvent.TextDelta("llo"))
        assertEquals("hello", state.streaming.text)
        assertEquals(0, state.bubbles.size)
    }

    @Test
    fun finishedCommitsBubble() {
        var state = EventReducer.reduce(initial, AgentEvent.TextDelta("hi"))
        state = EventReducer.reduce(state, AgentEvent.Finished(text = "hi", rounds = 1))
        assertEquals(1, state.bubbles.size)
        assertEquals(Role.MODEL, state.bubbles[0].role)
        assertEquals("hi", state.bubbles[0].text)
        assertFalse(state.bubbles[0].streaming)
        assertFalse(state.isStreaming)
        assertEquals("", state.streaming.text)
    }

    /**
     * 回归：服务端没给 finish_reason 但流里有内容（半截流）时，`Finished.text` 可能是空串。
     * 此时必须保留累积文本，否则用户看到的是「回答突然消失」。
     */
    @Test
    fun finishedWithEmptyTextKeepsAccumulated() {
        var state = EventReducer.reduce(initial, AgentEvent.TextDelta("partial"))
        state = EventReducer.reduce(state, AgentEvent.Finished(text = "", rounds = 1))
        assertEquals("partial", state.bubbles[0].text)
        assertFalse(state.isStreaming)
    }

    /** 空气泡比「没有回答」更糟：它让用户以为模型回了但内容丢了。 */
    @Test
    fun finishedWithNoContentAddsNoBubble() {
        val state = EventReducer.reduce(initial, AgentEvent.Finished(text = "", rounds = 1))
        assertEquals(0, state.bubbles.size)
        assertFalse(state.isStreaming)
    }

    @Test
    fun failedKeepsPartialTextAndSetsError() {
        var state = EventReducer.reduce(initial, AgentEvent.TextDelta("half"))
        state = EventReducer.reduce(state, AgentEvent.Failed(message = "http 401"))
        assertFalse(state.isStreaming)
        assertEquals("half", state.bubbles[0].text)
        assertEquals("http 401", state.errorMessage)
    }

    /** W177：Failed 正文来自 provider（HTTP 错误体 / URL / 异常消息），上屏前必须过脱敏。 */
    @Test
    fun failedMessageIsRedactedBeforeReachingUi() {
        // 夹具拼接构造（运行期等价）：源码不得含可被 secret scanning 伙伴模式整串匹配的明文形态。
        val googleKey = "AIza" + "SyA1234567890abcdefghijklmnopqrstUV"
        val state = EventReducer.reduce(
            initial,
            AgentEvent.Failed(message = "request failed: https://api.example.com/v1?key=$googleKey"),
        )
        assertFalse("api key 不得原样上屏", state.errorMessage!!.contains("AIzaSyA1234567890"))
        assertTrue("命中段必须打码", state.errorMessage!!.contains("***"))
        // 固定错误码形态（无敏感命中）必须原样保留（redact 空命中返回同一实例）。
        val plain = EventReducer.reduce(initial, AgentEvent.Failed(message = "timeout: no response"))
        assertEquals("timeout: no response", plain.errorMessage)
    }

    @Test
    fun cancelledKeepsPartialText() {
        var state = EventReducer.reduce(initial, AgentEvent.TextDelta("abc"))
        state = EventReducer.reduce(state, AgentEvent.Cancelled(partialText = "abc"))
        assertFalse(state.isStreaming)
        assertEquals("abc", state.bubbles[0].text)
        assertEquals("", state.streaming.text)
    }

    @Test
    fun appendUserClearsInputAndKeepsOrder() {
        var state = initial.copy(input = "你好")
        state = EventReducer.appendUser(state, "你好")
        assertEquals("", state.input)
        assertEquals(1, state.bubbles.size)
        assertEquals(Role.USER, state.bubbles[0].role)
        assertEquals("你好", state.bubbles[0].text)
    }

    /**
     * W196（F-C4）：新发送一并清 `streaming` 残段。run 未经终态事件结束时 `finally` 的兜底刷新会把半截
     * 正文留在 `streaming`；下一轮增量接在残段后面，`Cancelled` / `Failed` 读 `streaming.text` 定稿 ⇒ 串台。
     * 必红变异：删掉 `appendUser` 里的 `streaming = StreamingState(),` ⇒ 本用例红。
     */
    @Test
    fun appendUserClearsStreamingResidue() {
        val residue = initial.copy(streaming = StreamingState(text = "old", reasoning = "old-r", isStreaming = true))

        val next = EventReducer.appendUser(residue, "next")

        assertEquals(StreamingState(), next.streaming)
        assertEquals(1, next.bubbles.size)
    }

    @Test
    fun blankInputIsIgnored() {
        val state = EventReducer.appendUser(initial, "   ")
        assertEquals(0, state.bubbles.size)
    }

    /**
     * 气泡 id 不能用「前缀 + 列表长度」：同角色连发两条、或将来中段插入一条，
     * 都会算出同一个 key，LazyColumn 会复用错误的 item 状态。
     */
    @Test
    fun bubbleIdsAreUnique() {
        var state = EventReducer.appendUser(initial, "one")
        state = EventReducer.appendUser(state, "two")
        assertEquals(2, state.bubbles.size)
        assertFalse(state.bubbles[0].id == state.bubbles[1].id)
    }

    @Test
    fun canSendRequiresEndpointAndInput() {
        assertFalse(initial.copy(input = "hi").canSend)
        assertTrue(initial.copy(input = "hi", endpointLabel = "OpenAI").canSend)
        assertFalse(initial.copy(input = "  ", endpointLabel = "OpenAI").canSend)
        assertFalse(initial.copy(input = "hi", endpointLabel = "OpenAI", isStreaming = true).canSend)
    }

    @Test
    fun errorIsClearedOnNextDelta() {
        val errored = initial.copy(errorMessage = "boom")
        val next = EventReducer.reduce(errored, AgentEvent.TextDelta("x"))
        assertNull(next.errorMessage)
    }

    @Test
    fun reasoningDoesNotPolluteText() {
        var state = EventReducer.reduce(initial, AgentEvent.ReasoningDelta("thinking"))
        state = EventReducer.reduce(state, AgentEvent.TextDelta("answer"))
        assertEquals("answer", state.streaming.text)
        assertEquals("thinking", state.streaming.reasoning)
    }

    @Test
    fun toolCallStartedCreatesRunningTrace() {
        val next = EventReducer.reduce(initial, AgentEvent.ToolCallStarted(call = readCall(), spec = readSpec()))
        assertEquals(1, next.toolTraces.size)
        assertEquals("call-1", next.toolTraces[0].id)
        assertEquals(ToolTraceStatus.RUNNING, next.toolTraces[0].status)
    }

    /**
     * `AGENTS.md` §五.3：`ToolResultReceived` 只更新不新建。
     * 没有 `ToolCallStarted` 就凭空造一条轨迹，会得到一张「参数为空、状态 OK」的卡，
     * 用户无从判断模型到底调了什么。
     */
    @Test
    fun toolResultWithoutStartedTraceIsIgnored() {
        val next = EventReducer.reduce(
            initial,
            AgentEvent.ToolResultReceived(ToolResult(callId = "ghost", ok = true, output = "x")),
        )
        assertEquals(0, next.toolTraces.size)
    }

    @Test
    fun toolResultUpdatesTrace() {
        var state = EventReducer.reduce(initial, AgentEvent.ToolCallStarted(call = readCall(), spec = readSpec()))
        state = EventReducer.reduce(
            state,
            AgentEvent.ToolResultReceived(
                ToolResult(callId = "call-1", ok = false, output = "denied", elapsedMillis = 7L),
            ),
        )
        assertEquals(1, state.toolTraces.size)
        assertEquals(ToolTraceStatus.FAILED, state.toolTraces[0].status)
        assertEquals("denied", state.toolTraces[0].result)
        assertEquals(7L, state.toolTraces[0].elapsedMillis)
    }

    /**
     * W175：轨迹参数上屏前过 SecretRedactor；结果展示优先用 `displayOutput`（`shown`），
     * 不得把 `output` 里的原文密钥带上屏。
     */
    @Test
    fun traceArgumentsAreRedactedAndResultUsesDisplayOutput() {
        val secret = "sk-proj-" + "AbCdEfGhIjKlMnOpQrStUvWxYz012345"
        val call = ToolCall(
            id = "call-9",
            name = "file_read",
            argumentsJson = """{"api_key":"$secret"}""",
        )
        var state = EventReducer.reduce(initial, AgentEvent.ToolCallStarted(call = call, spec = readSpec()))

        assertFalse("参数不得原样上屏", state.toolTraces.last().arguments.contains(secret))
        assertTrue(state.toolTraces.last().arguments.contains("sk-***"))

        state = EventReducer.reduce(
            state,
            AgentEvent.ToolResultReceived(
                ToolResult(
                    callId = "call-9",
                    ok = true,
                    output = "raw ANTHROPIC_API_KEY=" + "sk-ant-api03-" + "AbCdEfGhIjKlMnOpQrStUvWxYz",
                    displayOutput = "ANTHROPIC_API_KEY=sk-ant-***",
                ),
            ),
        )
        assertEquals("结果事件只更新不新建", 1, state.toolTraces.size)
        assertEquals("ANTHROPIC_API_KEY=sk-ant-***", state.toolTraces.last().result)
    }

    @Test
    fun toolSkippedWithoutStartedTraceIsIgnored() {
        val next = EventReducer.reduce(
            initial,
            AgentEvent.ToolSkipped(call = readCall(), reason = "blocked"),
        )
        assertEquals(0, next.toolTraces.size)
    }

    @Test
    fun toolSkippedMarksTrace() {
        var state = EventReducer.reduce(initial, AgentEvent.ToolCallStarted(call = readCall(), spec = readSpec()))
        state = EventReducer.reduce(state, AgentEvent.ToolSkipped(call = readCall(), reason = "blocked"))
        assertEquals(ToolTraceStatus.SKIPPED, state.toolTraces[0].status)
        assertEquals("blocked", state.toolTraces[0].result)
    }

    /**
     * `ApprovalRequested` **不由归约器写** `pendingApproval`（外审 §四.1 的「双写者」）。
     *
     * 唯一写者是 `ChatViewModel` 的审批 handler —— 它写 state 的同时要把
     * `CompletableDeferred` 存进字段，两者必须配对。归约器再写一遍就等于第二个真值源，
     * 而它拿不到句柄 ⇒ 会出现「卡在、句柄不在」（点了没反应）或反过来的分家状态。
     *
     * 断言用「等值」而不是「同一实例」：归约器返回 `state` 本身是当前实现，
     * 但真正的契约是**语义不变**（将来为了其他原因 copy 一次也不该红）。
     * 事件本身保留 —— 内核仍必须发它（`ChatViewModel` 的 handler 就是被它触发的）。
     */
    @Test
    fun approvalRequestedDoesNotWritePendingApproval() {
        val before = initial.copy(
            pendingApproval = PendingApproval(
                callId = "call-0",
                toolName = "file_read",
                arguments = "{\"path\":\"before.txt\"}",
            ),
        )
        val next = EventReducer.reduce(
            before,
            AgentEvent.ApprovalRequested(call = readCall(), spec = readSpec()),
        )
        assertEquals(before, next)
        assertEquals("call-0", next.pendingApproval?.callId)
        assertEquals(0, next.toolTraces.size)
    }

    /** 空 state 上收到 `ApprovalRequested` 同样不该凭空造卡（handler 才是产地）。 */
    @Test
    fun approvalRequestedOnEmptyStateLeavesNoCard() {
        val next = EventReducer.reduce(
            initial,
            AgentEvent.ApprovalRequested(call = readCall(), spec = readSpec()),
        )
        assertNull(next.pendingApproval)
    }

    @Test
    fun retryingClearsStreamingText() {
        var state = EventReducer.reduce(initial, AgentEvent.TextDelta("half"))
        state = EventReducer.reduce(state, AgentEvent.Retrying(reason = "timeout"))
        assertEquals("", state.streaming.text)
        assertTrue(state.isStreaming)
    }

    @Test
    fun streamResetClearsStreamingText() {
        var state = EventReducer.reduce(initial, AgentEvent.TextDelta("half"))
        state = EventReducer.reduce(state, AgentEvent.StreamReset(reason = "truncated"))
        assertEquals("", state.streaming.text)
        assertEquals(0, state.bubbles.size)
    }

    @Test
    fun finishedAttachesTracesToBubble() {
        var state = EventReducer.reduce(initial, AgentEvent.ToolCallStarted(call = readCall(), spec = readSpec()))
        state = EventReducer.reduce(state, AgentEvent.TextDelta("done"))
        state = EventReducer.reduce(state, AgentEvent.Finished(text = "done", rounds = 2))
        assertEquals(1, state.bubbles.size)
        assertEquals(1, state.bubbles[0].traces.size)
        assertEquals(0, state.toolTraces.size)
    }

    @Test
    fun breakerTrippedIsRecorded() {
        val state = EventReducer.reduce(
            initial,
            AgentEvent.Finished(
                text = "x",
                rounds = 3,
                terminatedBy = TerminationReason.BreakerTripped,
            ),
        )
        assertEquals(TerminationReason.BreakerTripped, state.terminatedBy)
    }

    @Test
    fun usageLabelShowsZeroCachedExplicitly() {
        // 「0 命中」必须与「字段缺失」在展示层可区分：
        // 上报了 0 ⇒ 必须出现 "(0.0%, 0 cached)"（W162 起命中率前置），而不是什么都不显示。
        val state = EventReducer.reduce(
            initial,
            AgentEvent.UsageUpdated(prompt = 1000, completion = 10, cachedPrompt = 0),
        )
        assertTrue(state.usageLabel.orEmpty().contains("0 cached"))
        assertTrue(state.usageLabel.orEmpty().contains("0.0%"))
    }

    @Test
    fun usageLabelComputesCacheHitRate() {
        val state = EventReducer.reduce(
            initial,
            AgentEvent.UsageUpdated(prompt = 1000, completion = 10, cachedPrompt = 600),
        )
        assertTrue(state.usageLabel.orEmpty().contains("600 cached"))
        assertTrue(state.usageLabel.orEmpty().contains("60.0%"))
    }

    /**
     * W162：命中率必须**前置**（"(60.0%, 600 cached)"）。W162 起用量与上下文共用一行，
     * 行宽不足从尾部截断——命中率（可操作的信号）必须比 cached 计数（细节）后消失。
     * 交换回旧序「cached, rate」⇒ indexOf 失配必红。
     */
    @Test
    fun usageLabelPutsHitRateBeforeCachedCount() {
        val state = EventReducer.reduce(
            initial,
            AgentEvent.UsageUpdated(prompt = 1000, completion = 10, cachedPrompt = 600),
        )
        val label = state.usageLabel.orEmpty()
        val rateIdx = label.indexOf("60.0%")
        val cachedIdx = label.indexOf("600 cached")
        assertTrue("命中率必须先于 cached 计数（尾部截断保命中率）：$label", rateIdx in 0 until cachedIdx)
    }

    /**
     * W9-04：写入量必须进分母（600 / (1000 + 200) = 50.0%）。
     *
     * 此前 UI 在这里自己算 `cached * 100 / prompt`，与账本 / 探针口径分叉；
     * 现在统一调 `cacheHitRatio`。本例删掉分母里的 write ⇒ 显示回 60.0% ⇒ 必红。
     */
    @Test
    fun usageLabelKeepsCacheWriteInTheSingleDenominator() {
        val state = EventReducer.reduce(
            initial,
            AgentEvent.UsageUpdated(
                prompt = 1000,
                completion = 10,
                cachedPrompt = 600,
                cacheWrite = 200,
            ),
        )
        assertTrue(state.usageLabel.orEmpty().contains("600 cached"))
        assertTrue(state.usageLabel.orEmpty().contains("50.0%"))
    }

    /**
     * 三态的第三态：`null` = provider **没上报**这个字段。
     *
     * 它不能显示成 `0.0%` —— 那会让人去查「前缀为什么不稳定」，而真实原因可能是
     * 「这个端点根本不报缓存字段」。两件事的处置相反，展示必须不同形（design §2.4）。
     * 用 `n/a` 而不是中文：`usageLabel` 是纯 ASCII 的（守卫 G16），中文只在 `strings.xml`。
     */
    @Test
    fun usageLabelMarksUnreportedCacheAsUnknown() {
        val state = EventReducer.reduce(
            initial,
            AgentEvent.UsageUpdated(prompt = 1000, completion = 10, cachedPrompt = null),
        )
        assertTrue(state.usageLabel.orEmpty().contains("n/a"))
        // 关键否定断言：不许把「未上报」算成一次 0% 的命中。
        assertFalse(state.usageLabel.orEmpty().contains("0.0%"))
        assertFalse(state.usageLabel.orEmpty().contains("cached"))
    }

    // ---------------------------------------------------------------- 等待首字节

    /** run 启动（每轮开始）⇒ 进入等待态。用户需要知道「请求发出去了，但还没回」。 */
    @Test
    fun roundStartedEntersWaitingFirstByte() {
        val state = EventReducer.reduce(initial, AgentEvent.RoundStarted(round = 1, maxRounds = 12))
        assertEquals(ChatStatus.WAITING_FIRST_BYTE, state.status)
    }

    /** 首个正文增量 ⇒ 离开等待态（回到「正在输出」的既有态，状态行为空）。 */
    @Test
    fun firstTextDeltaLeavesWaitingState() {
        var state = EventReducer.reduce(initial, AgentEvent.RoundStarted(round = 1, maxRounds = 12))
        state = EventReducer.reduce(state, AgentEvent.TextDelta("he"))
        assertNull(state.status)
        assertEquals("he", state.streaming.text)
    }

    /**
     * 思考通道同样算「开口了」：推理模型先吐 thinking 再吐正文，若不清等待态，
     * 状态行会在思考块上方一直涨秒数，看起来像没响应。
     */
    @Test
    fun firstReasoningDeltaLeavesWaitingState() {
        var state = EventReducer.reduce(initial, AgentEvent.RoundStarted(round = 1, maxRounds = 12))
        state = EventReducer.reduce(state, AgentEvent.ReasoningDelta("thinking"))
        assertNull(state.status)
    }

    /** 工具优先的模型一个正文字都不吐：首个工具调用到达也必须离开等待态。 */
    @Test
    fun firstToolCallLeavesWaitingState() {
        var state = EventReducer.reduce(initial, AgentEvent.RoundStarted(round = 1, maxRounds = 12))
        state = EventReducer.reduce(state, AgentEvent.ToolCallStarted(call = readCall(), spec = readSpec()))
        assertNull(state.status)
    }

    /**
     * 取消 ⇒ 离开等待态，并落到「已停止（本轮没有产出内容）」。
     *
     * 不能回到 null：那样提问气泡下面空着，看起来像回答丢了 —— 而实际是用户自己停的。
     */
    @Test
    fun cancelWhileWaitingFallsBackToCancelledEmpty() {
        var state = EventReducer.reduce(initial, AgentEvent.RoundStarted(round = 1, maxRounds = 12))
        state = EventReducer.reduce(state, AgentEvent.Cancelled(partialText = ""))
        assertEquals(ChatStatus.CANCELLED_EMPTY, state.status)
        assertFalse(state.isStreaming)
    }

    /**
     * 失败也要离开等待态。首字节超时（看门狗）**就是在等待态里失败**的：
     * 不清状态行的话，「正在等待模型响应… 120s」会一直跳，旁边还挂着一条错误。
     */
    @Test
    fun failureWhileWaitingClearsStatus() {
        var state = EventReducer.reduce(initial, AgentEvent.RoundStarted(round = 1, maxRounds = 12))
        state = EventReducer.reduce(state, AgentEvent.Failed(message = "timeout: no response"))
        assertNull(state.status)
        assertEquals("timeout: no response", state.errorMessage)
    }

    /**
     * **`UsageUpdated` 不退出等待态 —— 这是有意钉住的（W6 / P3）。**
     *
     * 两个口径不同，混用会各自错一半（详见 `ChatStatus.WAITING_FIRST_BYTE` 的 KDoc）：
     * - UI 语义 = 「模型开口」（用户要看到回答开始出来）。usage 是计费账，有些端点上它
     *   先于正文到达 —— 此时屏幕上一个字都没有，把状态行撤掉会让用户看到「圈没了、也没
     *   内容」，比一直转圈更像死机。
     * - 看门狗语义 = 「连接产出」（任何帧都算），所以内核侧看到 usage 就该重置超时计时。
     *
     * 这条用例不是「顺手钉一下现状」：它把**UI 语义**固定下来。将来若有人为了「让等待
     * 提示早点消失」在这里加 `status = null`，本用例会立刻判红，逼他先想清楚改的是哪个语义。
     */
    @Test
    fun usageUpdatedDoesNotLeaveWaitingState() {
        var state = EventReducer.reduce(initial, AgentEvent.RoundStarted(round = 1, maxRounds = 12))
        assertEquals(ChatStatus.WAITING_FIRST_BYTE, state.status)

        state = EventReducer.reduce(
            state,
            AgentEvent.UsageUpdated(prompt = 1_200, completion = 0, cachedPrompt = null),
        )

        assertEquals(ChatStatus.WAITING_FIRST_BYTE, state.status)
        // usage 本身仍然要落进 state：不退出等待态 ≠ 忽略这一帧。
        assertEquals(1_200, state.contextTokens)
    }

    /** 状态行的秒数：整秒向下取整、非负。文案本体在 `strings.xml`（守卫 G16）。 */
    @Test
    fun waitingLabelCountsWholeSeconds() {
        assertEquals(0, waitingSeconds(0L))
        assertEquals(0, waitingSeconds(999L))
        assertEquals(1, waitingSeconds(1_000L))
        assertEquals(3, waitingSeconds(3_400L))
        assertEquals(0, waitingSeconds(-1L))
    }

    /**
     * W24-02：`Finished` 带**截断诊断卡** ⇒ 状态行提示「回答可能不完整」，气泡照常定稿。
     *
     * 判据只认 `report.kind == TRUNCATED_KIND`（与内核共用同一个常量，不拼字面量）：
     * 截断**不是**新的终止原因（`terminatedBy` 仍是 ModelStopped），否则
     * `SettledCompressPolicy.shouldEvaluate` 会在截断轮次静默不压缩。
     */
    @Test
    fun finishedWithTruncationReportSurfacesTruncatedStatus() {
        var state = ChatUiState()
        state = EventReducer.reduce(state, AgentEvent.RoundStarted(round = 1, maxRounds = 8))
        state = EventReducer.reduce(state, AgentEvent.TextDelta("Hel"))
        state = EventReducer.reduce(
            state,
            AgentEvent.Finished(
                text = "Hel",
                rounds = 1,
                terminatedBy = TerminationReason.ModelStopped,
                report = BottleneckReport(
                    kind = TRUNCATED_KIND,
                    detail = "finish reason LENGTH: output may be truncated",
                    round = 1,
                ),
            ),
        )

        assertTrue("截断必须可见（不许静默落库）", state.status == ChatStatus.TRUNCATED)
        assertEquals("已收到的内容不丢", "Hel", state.bubbles.single().text)
        assertFalse(state.isStreaming)
        assertTrue("截断不是新的终止原因", state.terminatedBy == TerminationReason.ModelStopped)
    }

    /** W24-02 反向：正常结束必须把状态行**回落 null**，否则「可能不完整」会永久挂着。 */
    @Test
    fun normalFinishClearsPreviouslyTruncatedStatus() {
        var state = ChatUiState()
        state = EventReducer.reduce(
            state,
            AgentEvent.Finished(
                text = "a",
                rounds = 1,
                report = BottleneckReport(kind = TRUNCATED_KIND),
            ),
        )
        assertTrue(state.status == ChatStatus.TRUNCATED)

        state = EventReducer.reduce(state, AgentEvent.Finished(text = "b", rounds = 2))
        assertNull("正常结束必须清掉截断提示", state.status)
    }

    /**
     * W193 · P2-1：`Finished` 带内容过滤诊断卡（`FILTERED_KIND`）⇒ 状态行必须是 FILTERED。
     * 过滤通常没有任何正文，旧实现落成 `CANCELLED_EMPTY`（与用户点停止不可区分）。
     */
    @Test
    fun finishedWithFilterReportSurfacesFilteredStatusEvenWithoutText() {
        val state = EventReducer.reduce(
            ChatUiState(),
            AgentEvent.Finished(
                text = "",
                rounds = 1,
                terminatedBy = TerminationReason.ModelStopped,
                report = BottleneckReport(kind = FILTERED_KIND, detail = "finish reason FILTER"),
            ),
        )
        assertEquals(ChatStatus.FILTERED, state.status)
        assertEquals("过滤不是新的终止原因", TerminationReason.ModelStopped, state.terminatedBy)
        assertFalse(state.isStreaming)
        assertTrue("过滤无正文时不伪造空气泡", state.bubbles.isEmpty())
    }

    @Test
    fun finishedWithFilterReportKeepsPartialTextAndStillShowsFiltered() {
        val state = EventReducer.reduce(
            ChatUiState(),
            AgentEvent.Finished(
                text = "partial",
                rounds = 1,
                report = BottleneckReport(kind = FILTERED_KIND),
            ),
        )
        assertEquals(ChatStatus.FILTERED, state.status)
        assertEquals("partial", state.bubbles.single().text)
    }

    private fun readCall(): ToolCall =
        ToolCall(id = "call-1", name = "file_read", argumentsJson = "{\"path\":\"a.txt\"}")

    private fun readSpec(): ToolSpec =
        ToolSpec(name = "file_read", description = "read a file")

    /**
     * W101/批E：计划是**单向镜像** —— `PlanUpdated` 整体替换 UI 侧列表，
     * 且不碰气泡 / 流式态（计划块与对话是两条独立的渲染通道）。
     */
    @Test
    fun planUpdatedMirrorsTheSnapshotWithoutTouchingBubbles() {
        val steps = listOf(
            PlanStep(title = "read"),
            PlanStep(title = "patch", status = PlanStepStatus.IN_PROGRESS),
            PlanStep(title = "verify", status = PlanStepStatus.BLOCKED),
        )

        val state = EventReducer.reduce(ChatUiState(), AgentEvent.PlanUpdated(steps))

        assertEquals(steps, state.plan)
        assertTrue(state.bubbles.isEmpty())
        // 第二次是全量替换而不是追加：工具侧已经持有全量，追加会让 UI 出现两份计划。
        val replaced = EventReducer.reduce(state, AgentEvent.PlanUpdated(steps.take(1)))
        assertEquals(1, replaced.plan.size)
    }

    /** W192 · H-13：取消 / 失败时在途轨迹必须落终态（不再 RUNNING，气泡不永久转圈）。 */
    @Test
    fun cancelledRunSettlesInFlightTrace() {
        var state = EventReducer.reduce(initial, AgentEvent.ToolCallStarted(call = readCall(), spec = readSpec()))
        state = EventReducer.reduce(state, AgentEvent.Cancelled(partialText = "half"))
        assertEquals(1, state.bubbles.size)
        assertEquals(1, state.bubbles[0].traces.size)
        assertEquals(ToolTraceStatus.FAILED, state.bubbles[0].traces[0].status)
    }

    /** W182：身份切换在途禁发（按钮禁用 + 可见提示，不静默吞点击），收口后恢复。 */
    @Test
    fun canSendBlockedWhileIdentitySwitching() {
        val ready = ChatUiState(input = "hi", endpointLabel = "OpenAI")
        assertTrue("正常态可发送", ready.canSend)
        assertFalse("切换在途必须禁发", ready.copy(identitySwitching = true).canSend)
        assertTrue("切换收口后恢复可发送", ready.copy(identitySwitching = true).copy(identitySwitching = false).canSend)
    }
    /** W195：节流窗口内正文与思考合并进一次 state.copy（状态行清除、正文到达才清错误）。 */
    @Test
    fun appendDeltasMergesTextAndReasoningInOneStateCopy() {
        val before = ChatUiState(
            streaming = StreamingState(text = "A", reasoning = "R"),
            errorMessage = "old",
            status = ChatStatus.RETRYING,
        )
        val after = EventReducer.appendDeltas(before, "B", "S")
        assertEquals("AB", after.streaming.text)
        assertEquals("RS", after.streaming.reasoning)
        assertTrue(after.streaming.isStreaming)
        assertTrue(after.isStreaming)
        assertNull(after.status)
        assertNull(after.errorMessage)
    }

    /** W195：仅思考增量与 appendReasoning 语义一致 —— 清状态行但不抹已有错误文案。 */
    @Test
    fun appendDeltasReasoningOnlyKeepsErrorMessage() {
        val before = ChatUiState(errorMessage = "stay", status = ChatStatus.RETRYING)
        val after = EventReducer.appendDeltas(before, "", "think")
        assertEquals("think", after.streaming.reasoning)
        assertEquals("", after.streaming.text)
        assertNull(after.status)
        assertEquals("stay", after.errorMessage)
    }
}
