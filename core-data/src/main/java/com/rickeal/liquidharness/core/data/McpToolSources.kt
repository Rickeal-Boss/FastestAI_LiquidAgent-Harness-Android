package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.agent.tool.Tool
import com.rickeal.liquidharness.core.agent.tool.ToolRegistry
import com.rickeal.liquidharness.core.mcp.McpClient
import com.rickeal.liquidharness.core.mcp.McpTransport
import com.rickeal.liquidharness.core.model.ToolResult
import com.rickeal.liquidharness.core.model.ToolSpec
import com.rickeal.liquidharness.core.model.safeCutChars
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.WeakHashMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * 一次 [McpToolSources.refresh] 的**本次**结果（W190：成败从全局诊断字段迁入返回值）。
 *
 * [Ok.count] = 本次**真实提交**后注册成功的工具数（含合法 0 工具）；未提交（禁用 / 被取代 / 中断）返 [Skipped]；
 * [Failed.reason] = ASCII 原因码（同时写 [McpToolSources.lastMessage] 仅作诊断）。调用方必须读返回值判成败 ——
 * 并发刷新不同 server 时全局字段会被后完成者覆盖，不能当控制流输入。[Skipped] 不得被调用方记成 `{"count":0}` 缓存。
 */
sealed interface McpRefreshOutcome {
    data class Ok(val count: Int) : McpRefreshOutcome
    data class Failed(val reason: String) : McpRefreshOutcome
    data class Skipped(val reason: String) : McpRefreshOutcome
}

/**
 * MCP 工具装配：把远端 server 的 `tools/list` 结果注册进内核注册表。
 *
 * ## 为什么这里要重新包一层 [Tool]
 *
 * `McpClient` 实现的是 [com.rickeal.liquidharness.core.agent.tool.ToolSource]，
 * 它只产出**声明**（`ToolSpec`）。注册表要的是 `Tool`（带 `invoke`）。
 * 这一层薄适配把「声明」和「调用」接起来，同时保证：
 *
 * - 走 [ToolRegistry.registerContributed]（**同名拒绝 + 强制审批**），
 *   不是 `register` —— 远端 server 是不可信来源，不能覆盖内置工具；
 * - 失败返回 `ToolResult(ok=false)` 而不是抛异常（工具层不许把网络错误变成崩溃）；
 * - 输出截断到 [MAX_OUTPUT_CHARS]：远端 server 可以返回任意长文本，不截断会直接
 *   把上下文撑爆（一次 `tools/call` 返回 200 KB 是真实存在的）。
 *
 * ## 刷新语义
 *
 * `refresh()` 是**全量重建**：先 `unregister` 本来源上次注册的名字，再重新注册。
 * 增量更新会留下「server 已删掉但注册表里还在」的僵尸工具 —— 模型会去调一个
 * 必然 404 的名字，而 UI 上完全看不出来。
 *
 * ## W173 竞态纪律（refresh × unregister）
 *
 * `client.load()` 是挂起点，期间用户可能删除 / 禁用 server 并调用 [unregister]。
 * 旧实现里 [unregister] 因 `registered` 已被清空而无效，refresh 恢复后又把已删
 * server 的工具重新注册并记账，永久驻留直到重启。现在按 `config.id`：
 * 1. 串行互斥（[refreshLocks]）：并发 refresh 同一 server 不交叉提交；
 * 2. 取消代次（[unregisterEpochs]）：[unregister] 递增代次，refresh 提交前 / 提交窗口
 *    内复检，代次变了只清不注册；
 * 3. 提交前重读 [McpServerStore]（测试注入时）：server 已删或不 enabled 一律不注册。
 */
class McpToolSources(
    // 必须注入：网络栈在 :core-net，本模块只做适配（见 NetMcpTransport 的 KDoc）。
    private val transport: McpTransport,
) {

    /** 各 ToolRegistry 实例上次注册的工具名（按注册表隔离记账；禁用/删除下线全部已跟踪表），仅 [stateLock] 内读写。 */
    private val byRegistry = WeakHashMap<ToolRegistry, MutableMap<String, MutableSet<String>>>()

    /** `byRegistry` 与代次复检的共享监视器：与 [unregister] 的清理构成线性化提交。 */
    private val stateLock = Any()

    /** 按 config.id 串行 refresh：并发刷新同一 server 不交叉提交。 */
    private val refreshLocks = ConcurrentHashMap<String, Mutex>()

    /** 按 config.id 的取消代次：任何 unregister 都递增，即使当时 registered 为空。 */
    private val unregisterEpochs = ConcurrentHashMap<String, AtomicLong>()

    /** 配置真值源：生产由 AppContainer 注入；仅旧单参测试构造未注入（由代次守卫兜底）。 */
    private var serverStore: McpServerStore? = null

    /** 敏感头缓存条目：严格绑定缓存时的 [url]（跨源绝不回填，防改 URL 把旧源 token 发给新 host）。 */
    private data class CachedSessionHeaders(val url: String, val headers: Map<String, String>)

    /** W191 会话内敏感头内存镜像（只活内存、只缓存敏感头；仅 refresh 提交 Ok 时写，probe 只读不写不回填）。 */
    private val sessionHeaders = ConcurrentHashMap<String, CachedSessionHeaders>()

    /**
     * 合成出站 config（纯函数无副作用）：仅当缓存 url 与本次 url 完全一致**且** config 仍带该敏感头占位符时
     * 回填对应键；留空 token 保存后 headers 无该键 ⇒ 不回填（W192 · P2-1 凭据可撤销）；其余走
     * `stripRedactedPlaceholders`（只剥敏感名占位符，非敏感头值恰为 `***` 时保留）。
     */
    private fun outboundConfig(config: com.rickeal.liquidharness.core.mcp.McpServerConfig): com.rickeal.liquidharness.core.mcp.McpServerConfig {
        val cached = sessionHeaders[config.id]
        val real = McpServerStore.stripRedactedPlaceholders(config.headers)
        val backfill = if (cached != null && cached.url == config.url) {
            cached.headers.filterKeys { key ->
                // W193 · P3-6：同名不同大小写的真实新值已存在时不得回填（否则双键出站，服务端读哪个不确定）。
                real.keys.none { it.equals(key, ignoreCase = true) } &&
                    config.headers.any { (name, value) ->
                        name.equals(key, ignoreCase = true) && value == McpServerStore.REDACTED &&
                            McpServerStore.isSensitiveHeaderName(name)
                    }
            }
        } else {
            emptyMap()
        }
        return config.copy(headers = backfill + real)
    }

    internal constructor(transport: McpTransport, serverStore: McpServerStore) : this(transport) {
        this.serverStore = serverStore
    }

    private fun epochOf(configId: String): AtomicLong =
        unregisterEpochs.computeIfAbsent(configId) { AtomicLong(0L) }

    /** 提交前重读 store：仅当配置仍在且 enabled 时允许注册。未注入 store 时放行（由入口 enabled 闸与代次守卫把关）。 */
    private suspend fun stillEnabled(configId: String): Boolean {
        val store = serverStore ?: return true
        return store.get(configId)?.enabled == true
    }

    /**
     * 拉取并注册一个 server 的全部工具。
     *
     * @return 本次结果（W190/W191）：[McpRefreshOutcome.Ok] 仅表示真实提交（含合法 0 工具）；未提交返 [McpRefreshOutcome.Skipped]；
     *   [McpRefreshOutcome.Failed] 携带 ASCII 原因码。**调用方判成败必须读返回值**，不得读全局 [lastMessage]。
     */
    suspend fun refresh(config: com.rickeal.liquidharness.core.mcp.McpServerConfig, registry: ToolRegistry): McpRefreshOutcome {
        // 禁用分支放在 refreshLock 外：立即递增 epoch 取消在途 load 并全表下线，不排在慢网络请求后。
        if (!config.enabled) {
            unregister(config.id, registry)
            lastMessage = null
            return McpRefreshOutcome.Skipped("disabled")
        }
        val lock = refreshLocks.computeIfAbsent(config.id) { Mutex() }
        return lock.withLock {
            val startEpoch = epochOf(config.id).get()
            // 先下线本表旧工具：即使这次拉取失败，也不该让模型看到过期清单。
            synchronized(stateLock) {
                byRegistry[registry]?.remove(config.id)?.forEach { registry.unregister(it) }
            }
            val client = McpClient(outboundConfig(config), transport)
            val snapshot = client.load()
            if (!snapshot.ok) {
                val reason = snapshot.message ?: "load_failed"
                lastMessage = reason
                return@withLock McpRefreshOutcome.Failed(reason)
            }
            // W173：load 在途期间 server 可能被删除 / 禁用 / unregister ⇒ 只清不下线。
            if (epochOf(config.id).get() != startEpoch || !stillEnabled(config.id)) {
                lastMessage = null
                return@withLock McpRefreshOutcome.Skipped("superseded")
            }
            var committed: McpRefreshOutcome = McpRefreshOutcome.Ok(0)
            var aborted = false
            synchronized(stateLock) {
                if (epochOf(config.id).get() != startEpoch) {
                    lastMessage = null
                    aborted = true
                } else {
                    val names = LinkedHashSet<String>()
                    for (spec in snapshot.tools) {
                        val adapter = McpToolAdapter(client, spec)
                        when (registry.registerContributed(adapter)) {
                            is ToolRegistry.RegisterResult.Ok -> names.add(spec.name)
                            is ToolRegistry.RegisterResult.RejectedDuplicate -> Unit
                        }
                    }
                    val map = byRegistry.getOrPut(registry) { LinkedHashMap() }
                    map[config.id] = names
                    // 双检：unregister 若落在提交窗口内，清掉本轮残留（unregister 幂等）。
                    if (epochOf(config.id).get() != startEpoch) {
                        map.remove(config.id)
                        if (map.isEmpty()) byRegistry.remove(registry)
                        names.forEach { registry.unregister(it) }
                        lastMessage = null
                        aborted = true
                    } else {
                        lastMessage = null
                        committed = McpRefreshOutcome.Ok(names.size)
                    }
                }
            }
            val outcome = if (aborted) McpRefreshOutcome.Skipped("aborted") else committed
            // 仅本次真实提交 Ok 才更新缓存（per-id refreshLock 内串行写；原子 put，失败/Skipped 均不动旧缓存）。
            if (outcome is McpRefreshOutcome.Ok) {
                val sens = outboundConfig(config).headers.filterKeys { McpServerStore.isSensitiveHeaderName(it) }
                sessionHeaders[config.id] = CachedSessionHeaders(config.url, sens)
            }
            outcome
        }
    }

    /**
     * 只探测、不注册（设置页「测试连接」按钮用）。
     *
     * 与 [refresh] 分开是刻意的：测试既不写内存令牌缓存、也不从缓存回填（失败探测不毒化真令牌）；用户点「测试」不该改动工具面 ——
     * 一个配错地址的 server 不该把正在用的工具顶下线。
     */
    suspend fun probe(config: com.rickeal.liquidharness.core.mcp.McpServerConfig) =
        McpClient(config.copy(headers = McpServerStore.stripRedactedPlaceholders(config.headers)), transport).load()

    /**
     * 下线一个 server 的全部工具（删除 / 禁用时调用）。
     *
     * 即使记账当前为空（[refresh] 已先清、load 仍在途），也必须递增代次 ——
     * 否则在途 refresh 恢复后会复活僵尸工具。
     */
    @Suppress("UNUSED_PARAMETER")
    fun unregister(configId: String, registry: ToolRegistry) {
        // 禁用/删除是全局语义：只清 currentRegistry 会让其它已缓存会话残留可调用工具。
        synchronized(stateLock) {
            epochOf(configId).incrementAndGet()
            // W192 · P2-1：下线/删除同时撤销会话内缓存的敏感头（否则删除后同 id 重建会复活旧凭据）。
            sessionHeaders.remove(configId)
            val iterator = byRegistry.entries.iterator()
            while (iterator.hasNext()) {
                val entry = iterator.next()
                entry.value.remove(configId).orEmpty().forEach { entry.key.unregister(it) }
                if (entry.value.isEmpty()) iterator.remove()
            }
        }
    }

    /**
     * 最近一次失败原因码，**仅诊断用途，禁止作为控制流输入**（W190：并发刷新不同 server 时
     * 会被后完成者覆盖；成败判定读 [refresh] 返回的 [McpRefreshOutcome]）。null = 最近一次终态为成功 / 取消。
     */
    @Volatile
    var lastMessage: String? = null
        private set

    private class McpToolAdapter(
        private val source: McpClient,
        override val spec: ToolSpec,
    ) : Tool {
        override suspend fun invoke(argumentsJson: String): ToolResult {
            val outcome = source.call(spec.name, argumentsJson)
            val output = if (outcome.output.length > MAX_OUTPUT_CHARS) {
                cutSafeOutput(outcome.output) + "\n[truncated]"
            } else {
                outcome.output
            }
            return ToolResult(
                name = spec.name,
                ok = outcome.ok,
                output = output,
                errorMessage = outcome.errorMessage,
            )
        }
    }

    private companion object {
        /** 单次远端调用输出上限。与 `AgentPolicy.maxReadToolOutputChars` 同量级。 */
        const val MAX_OUTPUT_CHARS = 16_000

        /** 截断委托共享 [safeCutChars]（不切断代理对；禁止本模块再写一份）。 */
        fun cutSafeOutput(text: String): String = safeCutChars(text, MAX_OUTPUT_CHARS)
    }
}
