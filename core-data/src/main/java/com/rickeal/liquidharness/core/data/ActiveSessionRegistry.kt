package com.rickeal.liquidharness.core.data

import kotlinx.coroutines.CompletableDeferred

/**
 * B8：「当前会话」→ 工具表的严格解析器（canonical #4 的取用侧）。
 *
 * ## 为什么指针与建表必须拆开
 *
 * 会话切换跑在 `viewModelScope`（Main），建表却要 `mkdirs()` + `getSystemService()`（阻塞
 * IO）。切会话直接建表就是主线程 IO；把拨指针推迟到磁盘写（挂起）之后，「切完会话先开
 * 工具页」会读到上一会话的工具面 —— 这正是 B8 要堵的窗口。本类把动作拆成两半：
 *  - [activate]：一次 `@Volatile` 写，零 IO —— 会话层在**身份切换的同一单线程时刻**调用；
 *  - [current] / [forSession]：取用时才按指针解析（可能建表，调用方须在 IO 线程）。
 *
 * 严格性由此成立：拨指针与身份切换之间没有挂起点，工具页读到的 sid 永远等于已切换完成的
 * 当前身份，旧会话的表不会泄漏。sid 白名单在解析侧 fail-closed（`SessionRegistry.forSession`），
 * 指针本身不校验 —— 写坏只会在读时抛，不落目录。
 *
 * W115（外审 EXT-A P2-1 + EXT-C P1-1 收口）：[forSession] **只解析、不拨指针** —— 指针唯一
 * 写口是 [activate]（会话层身份切换同刻调用）。带旧 sid 的在途 IO 回调（runner 构建 / 计划
 * 镜像刷新 / MCP 同步）恢复执行时，不得把指针拨回旧会话；它们解析旧 sid 得到旧表是**期望
 * 行为**（run 侧本就操作发起时的沙箱），但不得污染「当前会话」指针。
 *
 * W117（外审 EXT-H §三 收口）：指针初值 `default`、唯一写口是 [activate]（会话层
 * bootstrap / rotate / branch 经 `container.activateSession` 拨动），而 `ChatViewModel`
 * 启动时才 bootstrap —— 冷启后极快点进工具页，bootstrap 仍挂起在磁盘读取上时会读到
 * `default` 的表并留下一个 default 沙箱目录。工具页取表前必须先等「身份拨定
 * （[activate]）或引导收口（[settle]）」二者之一：首次 [activate] 即开闸（幂等，
 * rotate / branch 重复 complete 无副作用）；[settle] 供 bootstrap 的 finally 兜底 ——
 * 引导抛异常时工具页不得永久挂起，退化为读 `default` 表 = 旧行为。
 *
 * 泛型只为 JVM 判据（字符串替身）；生产装配只认 `ToolRegistry`。
 */
internal class ActiveSessionRegistry<T>(private val resolve: (sandboxId: String) -> T) {

    @Volatile private var active: String = DEFAULT_SANDBOX_ID

    /** W117 冷启门闩：activate 或 settle 二者之一发生前保持未完成（见类 KDoc）。 */
    private val settled = CompletableDeferred<Unit>()

    /** 会话身份切换时拨指针（同步、非阻塞）。 */
    fun activate(sandboxId: String) {
        active = sandboxId
        settled.complete(Unit)
    }

    /** 带 sid 取用（run / MCP 同步路径）：**只解析、不拨指针**（W115：旧 sid 在途回调不得污染指针）。 */
    fun forSession(sandboxId: String): T = resolve(sandboxId)

    /** 工具页读口：按当前指针**现取**，不缓存解析结果。 */
    fun current(): T = resolve(active)

    /** 当前会话沙箱 id（`activeSandboxRoot` 等指针读者共用）。 */
    val activeSandboxId: String get() = active

    /**
     * W117：引导收口开闸（bootstrap 的 finally 兜底）—— 引导抛异常时工具页不得永久挂起，
     * 退化为读 `default` 表 = 旧行为。幂等：重复 complete 无副作用。
     */
    fun settle() {
        settled.complete(Unit)
    }

    /** W117：等「身份拨定（[activate]）或引导收口（[settle]）」二者之一，再放行取表。 */
    suspend fun awaitSettled() = settled.await()

    /**
     * W119（外审 P1-1 收口）：等「身份拨定或引导收口」后**一次**读值 —— 生产唯一实现。
     * `AppContainer.toolRegistryWhenReady` / `activeSandboxRootWhenReady` 共用本方法；
     * JVM 判据直接行使本符号，删掉 [awaitSettled] 后未开闸读取次数变 1 ⇒ 必红。
     */
    suspend fun <R> readWhenSettled(read: () -> R): R {
        awaitSettled()
        return read()
    }

    companion object {
        /** 会话层首次拨指针前的兜底（与旧 `activeSandboxId` 初值一致）。 */
        const val DEFAULT_SANDBOX_ID: String = "default"
    }
}
