package com.rickeal.liquidharness.core.agent

import com.rickeal.liquidharness.core.agent.engine.LlmEngine
import com.rickeal.liquidharness.core.agent.loop.ActiveRun
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CancellationException

/**
 * 主动停止的协作对象（W82 从 `AgentRunner` 外提：该文件当时 **199/200**，G12 门面顶格）。
 *
 * 顺序是**先置状态标记、再取消子 job、最后断连接**（契约本身不随外提改变）：
 * 1. 置标记 ⇒ 即便 job 还没来得及取消，轮头检查点也不会放行下一轮；
 * 2. 取消子 job ⇒ 打断挂起点（退避 `delay` 等）；只取消子 job，**不动收集方**；
 * 3. `LlmEngine.stop()` ⇒ 断开底层阻塞读（只取消协程不会让 `readLine()` 立刻返回，
 *    这是旧仓「点停止毫无反应」的根因，`AGENTS.md` §五.5）。
 *
 * 无在途 run 时 no-op（W77：空闲不 stop，避免迟到 cancel 杀掉新 run）。
 * 「streaming 态已开、`activeRun` 尚未登记」之间的窄窗属长期边界，
 * 见 `docs/01-architecture.md` §6.2.1，本类不额外封口（不写成缺陷）。
 */
internal class AgentRunnerCancel(
    private val activeRun: AtomicReference<ActiveRun?>,
    private val engine: LlmEngine,
) {

    suspend fun cancel() {
        val active = activeRun.get() ?: return
        active.state.markCancelled()
        active.job?.cancel(CancellationException(CANCELLED_MESSAGE))
        engine.stop()
    }

    companion object {
        /** ASCII 常量（守卫 N3）；用户文案由 `:app` 按 `TerminationReason` 映射。 */
        const val CANCELLED_MESSAGE = "cancelled by user"

        /** 异常 → 固定摘要。正文只进 ring，落盘固定摘要 + 固定标签（W49）。 */
        fun describe(t: Throwable): String =
            "run failed: " + (t.message ?: t::class.simpleName ?: "unknown error")
    }
}
