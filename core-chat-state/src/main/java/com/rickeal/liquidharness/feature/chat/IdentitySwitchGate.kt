package com.rickeal.liquidharness.feature.chat

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** 发送侧等待进行中身份切换的上限（ms）：超时退出本轮，不无限挂起。 */
internal const val IDENTITY_SWITCH_WAIT_MS = 5_000L

/**
 * 身份切换串行门（W174）：rotate / branch / restoreParent 共享一把 Mutex 与最新意图令牌。
 * 排队中的过期意图直接跳过；[run] 只包「落盘 + 提交内存 identity」，token.done 在提交后即释放，
 * 不等后续 MCP / 计划网络同步，避免发送与停止被远端超时绑架。被新意图取代的旧 token 立即放行其等待者，
 * 由发送侧紧随其后的 `runGate.isActive`（stop 后为 false）兜底退出。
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
