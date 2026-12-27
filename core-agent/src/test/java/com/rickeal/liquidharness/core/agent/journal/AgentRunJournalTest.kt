package com.rickeal.liquidharness.core.agent.journal

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * W70：`AgentRunJournal` 纯函数的独立形态集 —— [AgentRunJournal.findUnsettledIn] 七形态
 * + [AgentRunJournal.wellFormed] 六形态。
 *
 * 此前 journal 只经 `AgentRunnerTest` 的单个方法间接覆盖（W64 合流判据 + W65 配对语义
 * 并在门面测试体内）—— 本类把形态钉成**独立可指认的用例**，让必红变异能归因到具体行为
 * （「哪一条红了」而不是「门面测试挂了」）。语义以 `AgentRunJournal.kt` 源码为准：
 *
 *  - `findUnsettledIn`：按 `run_(started|settled) ` 前缀把每行切成段、**每段 trim** 后走
 *    [AgentRunJournal.wellFormed]，settled 消同 runId 的 started，反查 started 得**最新**
 *    未结算 runId；无则 null（空命中不代表「已恢复」）。
 *  - `wellFormed`：kind 前缀 + runId 32 位小写 hex + ` at=` **恰好一次** + 尾纯数字。
 *    截断落尾部字段的半写行判废且不影响其他行（W63/W64）。
 *  - `FileRunJournalStore` 有界轮转**不在本类覆盖**：它住 :core-data，而 :core-agent
 *    禁依赖 :core-data（G6 硬边）—— 测试类按任务白名单落位在 :core-agent 侧，模块边界
 *    优先于覆盖面；maybeRotate 是 java.io.File 纯 JVM 逻辑，可另立 :core-data 测试补。
 *
 * JUnit4 纪律（G13）：方法一律块体返回 `Unit`；本类不使用 `assertFailsWith`。
 */
class AgentRunJournalTest {

    private val runA = "110eda9612345678abcdef9012345678" // 32 位小写 hex
    private val runB = "ffffffffffffffffffffffffffffffff"

    private fun started(id: String): String =
        "run_started runId=$id inputChars=12 at=1795783954214"

    private fun settled(id: String): String =
        "run_settled runId=$id activeMs=103 frozenMs=0 tools=0 cancelled=false at=1795783999000"

    // ---- findUnsettledIn 七形态 ----

    /** ① started/settled 配对成双 ⇒ 不弹（配对成立的「不弹」≠ 空命中）。 */
    @Test
    fun pairedStartedAndSettledDoesNotPop() {
        assertEquals(
            null,
            AgentRunJournal.findUnsettledIn(listOf(started(runA), settled(runA))),
            "配对成双必须不弹（与空输入的 null 同值但语义不同：这里配对真的发生过）",
        )
    }

    /** ② 只有 started 无 settled ⇒ 弹出该 runId。 */
    @Test
    fun startedWithoutSettledPopsRunId() {
        assertEquals(
            runA,
            AgentRunJournal.findUnsettledIn(listOf(started(runA))),
            "单条 started 必须弹 A —— 进程被杀时这就是恢复卡的触发条件",
        )
    }

    /** ③ 只有 settled 无 started ⇒ 不弹（无可弹之物；fail-safe 不多弹）。 */
    @Test
    fun settledWithoutStartedDoesNotPop() {
        assertEquals(
            null,
            AgentRunJournal.findUnsettledIn(listOf(settled(runA))),
            "孤立 settled 没有对应 started ⇒ 不弹（不多弹方向的边界）",
        )
    }

    /** ④ 多 run 混合交错：settled 只消同 runId；未结算取事件顺序最新的一条。 */
    @Test
    fun interleavedRunsResolveLatestUnsettled() {
        assertEquals(
            runA,
            AgentRunJournal.findUnsettledIn(listOf(started(runA), started(runB), settled(runB))),
            "A 未结算、B 已结算 ⇒ 弹 A（B 的 settled 不消除 A）",
        )
        assertEquals(
            runB,
            AgentRunJournal.findUnsettledIn(listOf(started(runA), settled(runA), started(runB))),
            "A 已结算、B 未结算 ⇒ 弹 B（最新未结算）",
        )
        assertEquals(
            runB,
            AgentRunJournal.findUnsettledIn(listOf(started(runA), started(runB))),
            "两条都未结算 ⇒ 弹最新（事件顺序最后一条 started），避免把用户带回更旧的现场",
        )
        assertEquals(
            runA,
            AgentRunJournal.findUnsettledIn(listOf(started(runA), settled(runB))),
            "B 的 settled 不消除 A 的 started（方向 fail-safe：宁多弹不少弹）",
        )
    }

    /**
     * ⑤ 半写行（截断落尾部字段）被丢弃且不影响其他行：
     * 半写 settled **不生效** ⇒ 该 started 仍弹（「不弹」必须来自配对成立，不能来自整行丢）。
     */
    @Test
    fun halfWrittenTailLineIsDroppedWithoutAffectingOthers() {
        val halfSettled = "run_settled runId=$runA activeMs=103 cancelled=" // 缺 ` at=` 尾巴
        assertEquals(
            runA,
            AgentRunJournal.findUnsettledIn(listOf(started(runA), halfSettled)),
            "半写 settled 必须被丢弃 ⇒ A 仍弹（fail-safe 多弹，W63 语义）",
        )
        assertEquals(
            runA,
            AgentRunJournal.findUnsettledIn(
                listOf(started(runA), halfSettled, started(runB), settled(runB)),
            ),
            "半写行不影响其他行的配对：B 的配对照常成立（不弹 B），A 因 settled 半写被丢而弹出 —— " +
                "若半写行污染了整段解析，结果会错成 null 或 B",
        )
        assertEquals(
            null,
            AgentRunJournal.findUnsettledIn(listOf("run_started runId=abc inputChars=1 at=1")),
            "runId 被截断（非 32 hex）的半写 started 必须丢弃，不产生幻影未结算 run",
        )
    }

    /** ⑥ 空输入 ⇒ null（无未结算 run）。 */
    @Test
    fun emptyInputReturnsNull() {
        assertEquals(
            null,
            AgentRunJournal.findUnsettledIn(emptyList()),
            "空输入必须返回 null",
        )
    }

    /**
     * ⑦ 分合流（W65 P0-2 修复点）：合流行按 `run_(started|settled) ` 切分、每段 trim 后
     * 配对 —— 合流不再整行丢弃，前一条完整 started 不被吞。
     */
    @Test
    fun conflatedLinesSplitTrimAndPair() {
        assertEquals(
            runA,
            AgentRunJournal.findUnsettledIn(listOf(started(runA) + settled(runB))),
            "合流（无分隔）不同 runId：B settled 不消 A ⇒ 弹 A",
        )
        assertEquals(
            null,
            AgentRunJournal.findUnsettledIn(listOf(started(runA) + settled(runA))),
            "合流同 runId 配对成立 ⇒ 不弹（W65：不许整行丢弃后多弹）",
        )
        assertEquals(
            runA,
            AgentRunJournal.findUnsettledIn(listOf("${started(runA)} ${settled(runB)}")),
            "合流带空格：前段尾部残留空格必须 trim —— 不 trim 前段被判废、A 漏弹",
        )
        assertEquals(
            runB,
            AgentRunJournal.findUnsettledIn(listOf("${started(runA)} ${started(runB)}")),
            "合流带空格两条 started ⇒ trim 后都合格，弹最新 B",
        )
    }

    // ---- wellFormed 六形态 ----

    /** 合法行（正控）+ 限定 1：`at=17` 时间戳被截断仍合格（runId 已完整，行为正确）。 */
    @Test
    fun wellFormedAcceptsValidLinesAndTruncatedTimestamp() {
        assertTrue(
            AgentRunJournal.wellFormed(started(runA), "run_started"),
            "完整 run_started 必须合格（正控：判据先在已知样本上响过）",
        )
        assertTrue(
            AgentRunJournal.wellFormed(settled(runA), "run_settled"),
            "完整 run_settled 必须合格（正控）",
        )
        assertTrue(
            AgentRunJournal.wellFormed("run_started runId=$runA inputChars=12 at=17", "run_started"),
            "at=17 截断尾巴按限定 1 宽容",
        )
    }

    /** 非 32 hex runId（过短 / 大写 hex / 缺失）⇒ 不合格。 */
    @Test
    fun wellFormedRejectsBadRunIdShape() {
        assertFalse(
            AgentRunJournal.wellFormed("run_started runId=abc inputChars=1 at=1", "run_started"),
            "过短 runId 必须不合格",
        )
        assertFalse(
            AgentRunJournal.wellFormed(
                "run_started runId=${runA.uppercase()} inputChars=1 at=1",
                "run_started",
            ),
            "大写 hex runId 不合格（Ids.newId() 恒小写）",
        )
        assertFalse(
            AgentRunJournal.wellFormed("run_started inputChars=1 at=1", "run_started"),
            "缺 runId 必须不合格",
        )
    }

    /** ` at=` 零次与两次 ⇒ 不合格（W64：合流形态靠「恰好一次」拦下）。 */
    @Test
    fun wellFormedRejectsZeroOrDoubleAtMarker() {
        assertFalse(
            AgentRunJournal.wellFormed("run_started runId=$runA inputChars=12", "run_started"),
            "` at=` 零次必须不合格",
        )
        val conflated = started(runA) + settled(runB)
        assertFalse(
            AgentRunJournal.wellFormed(conflated, "run_started"),
            "` at=` 两次（合流行）必须被计数约束拦下（W63 旧判据误判 True ⇒ 多弹恢复卡）",
        )
        assertFalse(
            AgentRunJournal.wellFormed(conflated, "run_settled"),
            "合流行对 settled 侧同样不合格",
        )
    }

    /** 尾部非纯数字（含空尾 `at=`）⇒ 不合格。 */
    @Test
    fun wellFormedRejectsNonDigitTail() {
        assertFalse(
            AgentRunJournal.wellFormed("run_started runId=$runA inputChars=12 at=12x", "run_started"),
            "尾部含非数字必须不合格",
        )
        assertFalse(
            AgentRunJournal.wellFormed("run_started runId=$runA inputChars=12 at=", "run_started"),
            "空尾必须不合格",
        )
    }

    /** 半写行（截断落尾部字段，缺 ` at=` 尾巴）⇒ 不合格。 */
    @Test
    fun wellFormedRejectsHalfWrittenLine() {
        assertFalse(
            AgentRunJournal.wellFormed("run_settled runId=$runA activeMs=103 cancelled=", "run_settled"),
            "缺 at= 尾巴的半写行必须不合格（W63 既有判据）",
        )
        assertFalse(
            AgentRunJournal.wellFormed("run_started runId=$runA inputChars=12", "run_started"),
            "截断在 at= 之前的半写 started 同样不合格",
        )
    }

    /** kind 前缀与目标不符 ⇒ 不合格（settled 行不能被 started 侧收走，反之亦然）。 */
    @Test
    fun wellFormedRejectsWrongKindPrefix() {
        assertFalse(
            AgentRunJournal.wellFormed(settled(runA), "run_started"),
            "settled 行对 started 判定必须不合格",
        )
        assertFalse(
            AgentRunJournal.wellFormed(started(runA), "run_settled"),
            "started 行对 settled 判定必须不合格",
        )
    }

    // ---- W114·D4/D5：run_started 行形态 rev= 与相邻去重 ----

    /** rev= 出现且等于注入值；其余形态不变（field 可读、wellFormed 仍合格 ⇒ 解析器不破）。 */
    @Test
    fun runStartedRecordsRevisionAndKeepsLineShape() {
        val journal = AgentRunJournal()

        journal.runStarted(runA, inputChars = 12, rev = 7, mode = "AGENT")

        val line = journal.recent().single()
        assertEquals("7", AgentRunJournal.field(line, "rev"), "rev= 必须等于注入的 revision")
        assertEquals(runA, AgentRunJournal.field(line, "runId"))
        assertEquals("12", AgentRunJournal.field(line, "inputChars"))
        assertTrue(
            AgentRunJournal.wellFormed(line, "run_started"),
            "加 rev= 字段后行形态必须仍合格（findUnsettledIn / 落盘侧解析不受影响）",
        )
    }

    /**
     * W123：mode= 出现且等于注入值。B7 三次 `tools=0` 因 journal 不带模式而无法排除
     * 「非 AGENT 模式」假设 ⇒ 模式名入行形态（真机排障第一核对位）。
     */
    @Test
    fun runStartedRecordsModeAndKeepsLineShape() {
        val journal = AgentRunJournal()

        journal.runStarted(runA, inputChars = 12, rev = 0, mode = "ASK")

        val line = journal.recent().single()
        assertEquals("ASK", AgentRunJournal.field(line, "mode"), "mode= 必须等于注入的模式名")
        assertTrue(
            AgentRunJournal.wellFormed(line, "run_started"),
            "加 mode= 字段后行形态必须仍合格",
        )
    }

    /** 同 runId 的相邻重复 run_started 只记一次（幂等）；不同 runId 不误伤。 */
    @Test
    fun duplicateAdjacentRunStartedIsIgnoredButDifferentRunIdIsNot() {
        val journal = AgentRunJournal()

        assertTrue(journal.runStarted(runA, 12, 0, mode = "AGENT"), "首次必须记录")
        assertFalse(journal.runStarted(runA, 12, 0, mode = "AGENT"), "相邻重复必须被忽略（operation identity 幂等）")
        assertEquals(1, journal.recent().count { AgentRunJournal.field(it, "runId") == runA })
        assertEquals(1, journal.size())

        assertTrue(journal.runStarted(runB, 12, 0, mode = "AGENT"), "不同 runId 不得误伤")
        assertEquals(2, journal.size())
    }

    /**
     * W115（外审 EXT-D §四）：[clear] 必须同时重置去重记忆——缓冲与 [AgentRunJournal]
     * 的相邻判据状态同生命周期。若不重置，将来 runId 确定性派生时 `discard()` 后的首次
     * `runStarted` 会被静默忽略且不落盘。变异：删掉 `clear()` 内 `lastStartedRunId = null`
     * ⇒ 本测红。
     */
    @Test
    fun clearResetsAdjacentDedup() {
        val journal = AgentRunJournal()

        assertTrue(journal.runStarted(runA, 12, 0, mode = "AGENT"))
        journal.clear()
        // clear 后同 runId 的 run_started 是新生命周期首条，必须记录（不得被旧记忆吞掉）
        assertTrue(journal.runStarted(runA, 12, 0, mode = "AGENT"), "clear 后去重记忆必须重置——首条不得被静默忽略")
        assertEquals(1, journal.size())
    }

    /** settled 重置相邻判据：settled 之后的同 runId started 不是相邻重复。 */
    @Test
    fun settledResetsAdjacentDedup() {
        val journal = AgentRunJournal()

        journal.runStarted(runA, 12, 0, mode = "AGENT")
        journal.runSettled(runA, activeMillis = 1, tools = 0, cancelled = false)
        assertTrue(journal.runStarted(runA, 12, 0, mode = "AGENT"), "settled 之后的同 runId started 不是相邻重复")

        assertEquals(2, journal.recent().count { it.startsWith("run_started ") })
    }

    /** W192 · M-2：恢复「继续」补标记不得伪造 0ms 正常完成（cancelled=true + recovered=true）。 */
    @Test
    fun recoveredRunSettlesWithCancelledMarker() {
        val journal = AgentRunJournal(nowMillis = { 1000L })
        journal.runStarted(runA, 12, 0, mode = "AGENT")
        assertEquals(runA, journal.findUnsettled())

        journal.runRecovered(runA)

        assertEquals(null, journal.findUnsettled())
        val line = journal.recent().last()
        assertTrue(line.startsWith("run_settled "), line)
        assertTrue(line.contains("cancelled=true"), line)
        assertTrue(line.contains("recovered=true"), line)
        assertTrue(AgentRunJournal.wellFormed(line, "run_settled"), line)
    }
}
