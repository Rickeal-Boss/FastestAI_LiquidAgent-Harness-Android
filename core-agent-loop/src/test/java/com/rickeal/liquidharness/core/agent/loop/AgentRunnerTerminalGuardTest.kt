package com.rickeal.liquidharness.core.agent.loop

import java.io.File
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * W173 F1 补钉：`AgentRunner.run` 补发 Cancelled 前必须检查 `!state.terminalEmitted`。
 *
 * [RunTerminationSingleTerminalTest] 钉住 `RunTermination` 五个出口的 CAS 唯一门；
 * 本钉子钉住 `AgentRunner.kt:132` 的迟到 stop 消费点 —— 两者共同保证「双终态」必红。
 * 变异：去掉 `!state.terminalEmitted` ⇒ 本测试红。
 */
class AgentRunnerTerminalGuardTest {

    @Test
    fun agentRunnerChecksTerminalEmittedBeforeLateCancelEmit() {
        val rel = "src/main/java/com/rickeal/liquidharness/core/agent/AgentRunner.kt"
        val candidates = listOf(rel, "core-agent-loop/$rel")
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "AgentRunner.kt 源码不可达（已试 $candidates）—— 本钉子不得静默跳过")
        assertTrue(
            source.contains("if (state.cancelled && !state.terminalEmitted) termination.emitCancelled(ctx)"),
            "迟到 stop 补发 Cancelled 前必须检查 !state.terminalEmitted",
        )
    }
}
