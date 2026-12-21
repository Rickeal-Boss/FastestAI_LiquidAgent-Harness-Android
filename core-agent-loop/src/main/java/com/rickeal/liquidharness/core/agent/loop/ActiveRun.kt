package com.rickeal.liquidharness.core.agent.loop

import kotlinx.coroutines.Job

/**
 * 一次在途 run 的句柄：`AgentRunner.cancel()` 靠它拿到「取消谁」。
 *
 * 从 `AgentRunner` 的内部类移出（W78）：门面文件受 G12 200 行闸门约束，而
 * [state] / [job] 的组合与「怎么跑循环」无关，它是 run 的可寻址句柄。
 * `internal` 而非 `private` —— 现在跨文件可见，但不出 `core-agent` 模块。
 */
internal class ActiveRun(val state: RunState, val job: Job?)
