package com.rickeal.liquidharness.feature.chat

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/** 发送侧等待进行中身份切换的上限（ms）：超时退出本轮，不无限挂起。 */
internal const val IDENTITY_SWITCH_WAIT_MS = 5_000L

/** 新会话身份落盘失败（磁盘满 / IO 错）。与 [RUN_SETUP_FAILED]（请求未启动）区分，不指向「检查端点」。 */
const val IDENTITY_SAVE_FAILED = "identity save failed"

/** 等待身份切换收口超时：发送已被接受但本轮放弃，提示用户重试而不是静默吞掉。 */
const val IDENTITY_SWITCH_TIMEOUT = "identity switch timeout"

/**
 * 身份切换串行门（W174）：rotate / branch / restoreParent 共享一把 Mutex 与最新意图令牌。
 * 排队中的过期意图直接跳过；[run] 只包「落盘 + 提交内存 identity」，token.done 在提交后即释放，
 * 不等后续 MCP / 计划网络同步，避免发送与停止被远端超时绑架。被新意图取代的旧 token 立即放行其等待者，
 * 由发送侧紧随其后的 `runGate.isActive`（stop 后为 false）兜底退出。
 *
 * ## 契约：拨代次入口必须 begin（W176）
 *
 * 每个「让发送侧等待」的身份切换入口（rotate / branch / restoreParent）都必须先 [begin] 拿新令牌
 * 再 [run]：[currentDone] 指向**最新**令牌的 done，若某入口只推进状态不 begin，等待者会挂在
 * 永不完成的旧 Deferred 上，只能靠 [awaitCurrent] 超时兜底（每轮发送白等 5s）。新增拨代次入口
 * 时必须遵守本契约；纯词法顺序钉抓不到「漏 begin」的回归，靠本 KDoc + code review 把关。
 *
 * W187（外审 P3-3）契约顺序：入口必须**先**置 `identitySwitching = true` 再调 [begin]（窗口内
 * [isSwitching] 真而 flag 假会让被丢弃的导入永不重试，永久挂起）；由 `IdentitySwitchOrderTest` 源码钉住。
 */
internal class IdentitySwitchGate {
    class Token internal constructor(val id: Long) {
        val done: CompletableDeferred<Unit> = CompletableDeferred()
    }

    private val lock = Any()
    private val mutex = Mutex()
    private var nextId = 0L
    private var latest: Token = Token(0L).also { it.done.complete(Unit) }

    fun begin(): Token = synchronized(lock) {
        latest.done.complete(Unit)
        Token(++nextId).also { latest = it }
    }

    fun currentDone(): CompletableDeferred<Unit> = synchronized(lock) { latest.done }

    /** W180：最新令牌未收口 = 切换在途（发送入口据此拒绝；被取代的旧令牌不阻塞，新令牌收口即放行）。 */
    fun isSwitching(): Boolean = synchronized(lock) { !latest.done.isCompleted }

    /**
     * 等待当前身份切换收口（发送侧专用；W176 从 `runOnce` 内联的 `withTimeoutOrNull` 外提为
     * 可单测函数）。true = 已收口（或本就无切换在途）；false = 超时（发送侧据此置可见错误并
     * 放弃本轮，不得静默）。被新意图取代时 [begin] 会 complete 旧令牌 ⇒ 等待者立即返回 true，
     * 由发送侧紧随其后的 runGate 复检兜底退出。
     */
    suspend fun awaitCurrent(timeoutMs: Long = IDENTITY_SWITCH_WAIT_MS): Boolean =
        withTimeoutOrNull(timeoutMs) { currentDone().await() } != null

    suspend fun <T> run(token: Token, action: suspend () -> T): T? {
        try {
            mutex.withLock {
                if (token.id != synchronized(lock) { latest.id }) return null
                return action()
            }
        } finally {
            token.done.complete(Unit)
        }
    }
}
