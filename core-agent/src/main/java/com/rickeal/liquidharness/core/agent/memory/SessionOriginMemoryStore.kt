package com.rickeal.liquidharness.core.agent.memory

/**
 * 会话级沉淀授权（W204）：给 per-session 记忆实例补 conversationId 溯源。
 *
 * ## 为什么包一层（W201 观察②）
 *
 * `memory_write` 工具只传 title + content（`MemoryStore.upsert` 第三参默认 ""），
 * 模型写的每条记忆 conversationId 恒为空串 —— 「这条记忆是哪次对话写的」追溯通道
 * 实际未开。本层在 upsert 时用 [origin] 的返回值**覆写** conversationId，其余方法纯委托；
 * 入参第三参被 wrapper 忽略（一律覆写 origin()）；数据层另有「空入参保留既有来源」语义（W205）。
 *
 * ## 为什么是供给函数而不是构造期快照
 *
 * per-session 工具表按 sandboxId 做 LRU 缓存、跨 run 复用：分支 / 换会话后同一
 * sandboxId 拿到的是**同一个** wrapper。构造期快照会把首条会话的 id 永久钉在
 * wrapper 上，旧表跨分支全部串台；[origin] 在每次写入时刻读取，自然跟到当前会话。
 *
 * ## 边界：只包 per-session 实例
 *
 * 设置页走全局实例（`container.memory`）不经此层 —— 设置页编辑是用户显式动作、
 * 无 run 上下文，conversationId 维持空串（`MemoryEntry.conversationId` 的「空 = 未知」
 * 语义不变）。两路写同一 `memory.json`、共用同一把 mutex，互不冲突。
 */
class SessionOriginMemoryStore(
    private val inner: MemoryStore,
    private val origin: () -> String,
) : MemoryStore {

    override suspend fun all(): List<MemoryEntry> = inner.all()

    override suspend fun upsert(
        title: String,
        content: String,
        conversationId: String,
    ): MemoryEntry = inner.upsert(title, content, origin())

    override suspend fun delete(title: String): Boolean = inner.delete(title)

    override suspend fun search(query: String, limit: Int): List<MemoryEntry> = inner.search(query, limit)
}

/**
 * 当前 run 的会话来源持有者（W204，进程一个实例，随 `AppContainer` 持有）。
 *
 * 写读两端：`ChatViewModel.runOnce` 在身份快照后写入本 run 的 conversationId；
 * [SessionOriginMemoryStore] 的 origin 供给函数在写入时刻读取。「读取到的即本 run
 * 的会话」依赖两个前提（W205 · ⓓ-④ 登记）：
 * (a) 单活跃 run —— `startRun()` 只换代次不 cancel，`stop()` / `newConversation()` 才 cancel；
 * (b) memory_write 一律走审批且 `beginApproval` 只认当代次（跨 run 交错窗口被间接封住）；
 * (c) origin() 在 run 内非空 —— 数据层「空入参保留既有来源」（W205）遇空 origin 会让新写入
 *     沿用旧条目的 conversationId（静默归属旧会话）；runOnce 身份快照后写 32 位 hex 保证非空。
 * ⓓ-① 扩免审面前提 (b) 失效时，须改为 runIdentity 快照经 TurnContext 注入。
 * 非 `@Volatile`：写读两端都经协程切换（自带 happens-before），单写点单读链安全。
 */
class MemoryOrigin {
    var conversationId: String = ""
}
