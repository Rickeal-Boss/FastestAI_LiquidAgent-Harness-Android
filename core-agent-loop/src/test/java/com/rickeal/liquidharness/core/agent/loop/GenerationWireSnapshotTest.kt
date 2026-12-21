package com.rickeal.liquidharness.core.agent.loop

import com.rickeal.liquidharness.core.agent.AgentRunner
import com.rickeal.liquidharness.core.agent.engine.LlmEngine
import com.rickeal.liquidharness.core.agent.tool.ToolRegistry
import com.rickeal.liquidharness.core.model.EngineCapabilities
import com.rickeal.liquidharness.core.model.FinishReason
import com.rickeal.liquidharness.core.model.GenerationEvent
import com.rickeal.liquidharness.core.model.GenerationRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * F03 的 wire 级必红：**工具声明必须在 run 开始取一次快照**，
 * 而不是每轮从活 `ToolRegistry` 现读。
 *
 * 旧缺陷形态：`GenerationRound` 用 `ctx.tools.specs()` 组装请求。run 中途
 * `ToolRegistry.register` / MCP refresh 一旦落地，第二轮请求的工具面就变了 ——
 * 模型看到的是新清单、预算指纹是旧清单、实际执行又是第三份。`ContextBudget` 的
 * 快照测试只测它自己，把 GenerationRound 改回 live 它仍然绿，所以本类专门走
 * `AgentRunner` + 捕获 `GenerationRequest.tools`。
 */
class GenerationWireSnapshotTest {

    @Test
    fun secondGenerationRequestKeepsTheRunStartToolSnapshot() = runBlocking {
        val registry = ToolRegistry()
        registry.register(FakeTool(fakeSpec(name = "first")))
        val engine = MutatingEngine(registry)

        AgentRunner(engine = engine, tools = registry)
            .run(testRequest())
            .collect { }

        val second = requireNotNull(engine.secondRequest) { "第二次 generate 没有被调用" }
        assertEquals(
            listOf("first"),
            second.tools.map { it.name },
            "run 中途注册的 second 不得进入本次 run 的 wire 工具面",
        )
    }

    /**
     * 第一次 generate 时向**同一个** registry 注册 `second`，然后发 first 的工具调用；
     * 第二次 generate 捕获 request 供断言。
     */
    private class MutatingEngine(
        private val registry: ToolRegistry,
    ) : LlmEngine {

        override val endpointId: String = "wire-snapshot"

        var secondRequest: GenerationRequest? = null
            private set

        private var calls = 0

        override suspend fun capabilities(): EngineCapabilities = EngineCapabilities(
            supportsTools = true,
            maxContextTokens = 32_768,
            maxOutputTokens = 4_096,
            label = "wire-snapshot",
        )

        override fun generate(request: GenerationRequest): Flow<GenerationEvent> = flow {
            calls += 1
            if (calls == 1) {
                // 模拟 MCP refresh / 动态注册：发生在第一轮请求已经组装之后。
                registry.register(FakeTool(fakeSpec(name = "second")))
                emit(GenerationEvent.ToolCallDelta(0, "c1", "first", "{}"))
                emit(GenerationEvent.Finished(FinishReason.TOOL_CALLS))
            } else {
                secondRequest = request
                emit(GenerationEvent.TextDelta("done"))
                emit(GenerationEvent.Finished(FinishReason.STOP))
            }
        }

        override suspend fun stop() = Unit
    }
}
