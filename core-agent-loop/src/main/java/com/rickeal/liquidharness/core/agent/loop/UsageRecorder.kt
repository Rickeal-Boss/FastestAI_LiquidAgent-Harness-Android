package com.rickeal.liquidharness.core.agent.loop

import com.rickeal.liquidharness.core.agent.AgentRequest
import com.rickeal.liquidharness.core.model.UsageRecord
import kotlinx.coroutines.CancellationException

/**
 * W206：run 唯一出口的用量上报（AgentRunner `finally` 内调用，覆盖 finished / maxRounds /
 * failed / cancelled 全路径）。零用量（`usage()==null`）不记；sink 异常吞掉 —— 统计不是 run 结果的一部分。
 */
internal suspend fun reportUsage(
    state: RunState,
    request: AgentRequest,
    sink: (suspend (UsageRecord) -> Unit)?,
) {
    if (sink == null) return
    val u = state.usage() ?: return
    try {
        sink(
            UsageRecord(
                modelId = request.endpoint.modelId,
                prompt = u.prompt,
                completion = u.completion,
                cachedPrompt = u.cachedPromptTokens,
                cacheWrite = u.cacheWriteTokens,
                estimated = u.estimated,
                endpointId = request.endpoint.id,
            ),
        )
    } catch (c: CancellationException) {
        throw c
    } catch (t: Throwable) {
        // 统计写失败不影响 run 结果
    }
}
