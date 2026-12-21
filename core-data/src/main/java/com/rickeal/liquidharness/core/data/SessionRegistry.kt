package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.agent.tool.ToolRegistry

/**
 * per-session 工具根缓存（canonical #4：切会话 = 换工具根）。
 *
 * ## 为什么必须缓存，不能每次 run 现造
 *
 * [ToolRegistry] 里挂着 MCP 动态注册的工具（会话首帧 `syncMcpTools` 下发）。每个 run
 * 现造一张空表等于把 MCP 工具面在每个新 run 里抹掉一次。更重要的是**同 [sandboxId] 必须是
 * 同一个实例**：分支链共享沙箱（`branch()` 沿用父 sid），工具面也就该共享 —— 否则父子
 * 两个对话对「同一批 MCP 工具」的启用态会分家。
 *
 * ## 隔离
 *
 * 不同 [sandboxId] 得到不同实例，且 [builder] 为每个 sid 建各自的文件根
 * （`sandboxes/<sid>/workspace`）—— 会话 A 的 `file_write` 永远不会落到会话 B 的目录。
 *
 * ## sid 白名单 fail-closed
 *
 * [sandboxId] 会拼进目录名，必须过 [SANDBOX_ID]（`^[A-Za-z0-9_-]{1,64}$`）。`newId()` 产出
 * 32 位 hex 必然合规；任何含 `/`、`\`、`..`、`%`、NUL 或长度越界的 id 一律抛
 * [IllegalArgumentException]，且**在 builder 之前**抛 —— 不给「穿越到别的会话目录」留任何方言。
 *
 * ## 有界：LRU，不是只增不减（W100）
 *
 * 每次「新对话」都换新 sandboxId。无界缓存会让每个会话留一张 [ToolRegistry]（含工具实例、
 * 记忆 store、文件句柄）到进程结束 —— 长进程里是单调增长。这里用 access-order
 * [LinkedHashMap] 做 LRU：超过 [maxSessions] 逐出最久未用的那张表。
 *
 * **逐出的代价要写清**：被逐出的会话下次 [forSession] 会得到一张**只有内置工具**的新表，
 * MCP 工具需由 `syncMcpTools` 重放（会话首帧动作，可在任何 run 前重入）。32 个会话
 * 远超一次真机验收的用量，正常使用下逐出不发生；它是兜底，不是常态路径。
 *
 * ## 并发：为什么是锁而不是 `Mutex`，以及 builder 在锁外
 *
 * [builder] 体内没有挂起点（`mkdirs()` / `getSystemService()` 都是阻塞调用），[forSession]
 * 因此**不是 suspend**。这一点由调用点钉死：`:app` 的 `container::toolRegistry` 绑定的是
 * `() -> ToolRegistry`，改成 suspend 会连带打断工具页 / 设置页的 MCP 同步。
 *
 * W100 起 [builder] 在**锁外**求值（此前在 `getOrPut` 的锁内）：`mkdirs()` 这类阻塞 IO
 * 放在临界区里，会让「并发首建两个不同 sid」互相排队。代价是同 sid 的并发首建**可能多建
 * 一份**（输家的实例被丢弃）—— builder 只做 `mkdirs()` 与对象构造，没有可观测副作用，
 * 所以这是可接受的取舍；取用结果仍是唯一的（二次锁内 `getOrPut` 保证）。
 */
class SessionRegistry(
    private val builder: (sandboxId: String) -> ToolRegistry,
    private val maxSessions: Int = DEFAULT_MAX_SESSIONS,
) {

    init {
        require(maxSessions > 0) { "maxSessions must be positive" }
    }

    /**
     * access-order + `removeEldestEntry`：一次读写就把该会话移到队尾，超限从队首逐出。
     * 全部访问都在 `synchronized(cache)` 内（`LinkedHashMap` 非线程安全）。
     */
    private val cache = object : LinkedHashMap<String, ToolRegistry>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ToolRegistry>): Boolean =
            size > maxSessions
    }

    /** @throws IllegalArgumentException sandboxId 不合白名单（fail-closed，不落目录、不调 builder）。 */
    fun forSession(sandboxId: String): ToolRegistry {
        require(SANDBOX_ID.matches(sandboxId)) { "invalid sandbox id" }
        // 快路径：锁内只做一次查表（access-order 会顺手把它移到队尾）。
        synchronized(cache) { cache[sandboxId] }?.let { return it }
        // 慢路径：阻塞 IO 在锁外。并发首建同 sid 时可能多建一份，见类头「并发」。
        val built = builder(sandboxId)
        return synchronized(cache) { cache.getOrPut(sandboxId) { built } }
    }

    /** 已缓存的会话数（诊断与单测用）。 */
    val size: Int get() = synchronized(cache) { cache.size }

    companion object {
        /**
         * 缓存上限。32 = 「一次真机验收最多开过多少个会话」的量级留 4 倍余量；
         * 触到这个数说明用户开了极多会话，此时逐出比无限增长安全（内存 / 句柄优先）。
         */
        const val DEFAULT_MAX_SESSIONS: Int = 32
    }
}
