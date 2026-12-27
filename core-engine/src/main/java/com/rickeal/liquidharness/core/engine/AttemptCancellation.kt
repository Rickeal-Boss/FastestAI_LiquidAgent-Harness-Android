package com.rickeal.liquidharness.core.engine

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 一次 **run** 的取消闸（跨该 run 内的所有尝试）。
 *
 * `RemoteLlmEngine.stop()` 过去只能关闭已拿到响应头的 `SseStream`；DNS / TLS /
 * 等待响应头期间 `activeStream` 仍是 null，停止按钮对在途 `Call` 无能为力。
 *
 * 本类把「创建 Call 时的 cancel 句柄」提前登记下来，并封住三个竞争窗口：
 * - stop 早于登记 ⇒ 登记时立即 cancel，不让请求真的发出去；
 * - 登记早于 stop ⇒ stop 直接 cancel 当前 Call；
 * - stop 早于 flow 开始 collect ⇒ 取消态只在 run 起点复位，不会被 `generate()` 的
 *   flow 体抹掉。这一窗口由 `RemoteLlmEngine.beginRun()` 在 run 登记点调用而封住
 *   （W78 外审 P1-3：复位原先写在 flow 体首行，「run 已登记、flow 尚未 collect」之间
 *   到达的 stop 会被抹成「没停」）。
 *
 * [resetForNewRun] **只在一次 run 开始时调用一次**（由 `RemoteLlmEngine.beginRun()`
 * 触发），**重试不复位** —— 这样 stop 能跨重试生效：stop 之后的下一次尝试在登记时
 * 直接拿到「已停止」，不会在被掐断后又被重发一次。
 *
 * 「跨重试生效」由「retry 不复位 + register 见 stopped 立即 cancel」实现，两级判据：
 * - **类级行为级**：`AttemptCancellationTest.stopDuringAnAttemptCancelsEveryLaterRegistrationUntilRunStart`
 *   （stop 后下一次 register 立即被取消；`resetForNewRun` 后不粘滞）；
 * - **引擎级端到端**：`RemoteLlmEngineBackoffStopTest`（首 attempt 429 + `Retry-After: 60`，
 *   退避窗口内 `stop()` ⇒ 服务端只收 1 次请求、2s 内 `Finished(CANCELLED)`）。
 *
 * 注意：本类覆盖「创建 Call 时」与「重试退避等待期」两个窗口（W80 增加后者），
 * 两者缺一都会让「停止」在某一段里不收敛。
 */
internal class AttemptCancellation {

    private val lock = Any()
    private var cancelAction: (() -> Unit)? = null
    private var stopped: Boolean = false

    /**
     * W80：退避等待的打断信号。`Retry-After` 上限 60s，旧实现 `delay(backoff)` 让
     * 「停止」在 429 场景下等满一个退避周期。与 [stopped] 同生命周期：只在 run 起点重建。
     *
     * W82（外审 A-16 复核）：引用本身 `@Volatile`（保证重建后的引用对等待方可见），
     * [CompletableDeferred] 自身线程安全 ⇒ [awaitStopDuringBackoff] 在锁外 `await()` 合法。
     * W173 F4：[cancel] 必须在锁内捕获本引用、锁外 complete，避免旧 cancel 跨复位完成新 run 的信号。
     */
    @Volatile
    private var stopSignal = CompletableDeferred<Unit>()

    /** 一次 run 开始时清掉上一次 run 的取消态与句柄。重试路径**不得**调用。 */
    fun resetForNewRun() {
        synchronized(lock) {
            stopped = false
            cancelAction = null
            stopSignal = CompletableDeferred()
        }
    }

    fun register(action: () -> Unit) {
        val invokeNow = synchronized(lock) {
            if (stopped) {
                true
            } else {
                cancelAction = action
                false
            }
        }
        if (invokeNow) action()
    }

    fun cancel() {
        val (action, signal) = synchronized(lock) {
            stopped = true
            val signal = stopSignal
            cancelAction.also { cancelAction = null } to signal
        }
        // 信号在锁内捕获、锁外完成：即便 resetForNewRun 在释放锁后立刻换引用，
        // 本 cancel 也只能完成旧 run 的信号，绝不把停止态泄漏到下一 run。
        signal.complete(Unit)
        action?.invoke()
    }

    /**
     * 只取消在途 Call：**不置 [stopped]、不触发 [stopSignal]**（W196）。collect 被取消而 run 仍在继续时
     * （摘要超时回落 L1、首字节看门狗后的内核级重试）走这里 —— 此前走 [cancel]，粘滞的停止态让本 run
     * 后续请求在 [register] 时即被取消，误报 `network error`（[resetForNewRun] 每 run 只调一次）。
     * 用户停止仍只走 [cancel]：跨重试粘滞是「停止」的语义，不是「取消一次 collect」的语义。
     */
    fun cancelInFlight() {
        val action = synchronized(lock) { cancelAction.also { cancelAction = null } }
        action?.invoke()
    }

    /**
     * 退避等待：返回 true = 本 run 已被 stop（含等待前就已停止）。
     *
     * `timeoutMillis <= 0` 时**不**依赖 `withTimeoutOrNull(0)` 的实现细节（它可能不执行 block），
     * 直接查 [stopped]，避免「Retry-After: 0」把停止吞掉。
     */
    suspend fun awaitStopDuringBackoff(timeoutMillis: Long): Boolean {
        if (timeoutMillis <= 0L) return synchronized(lock) { stopped }
        return withTimeoutOrNull(timeoutMillis) { stopSignal.await() } != null
    }
}
