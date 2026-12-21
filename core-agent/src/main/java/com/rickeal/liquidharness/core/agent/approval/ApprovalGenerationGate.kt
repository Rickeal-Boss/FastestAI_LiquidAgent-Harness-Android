package com.rickeal.liquidharness.core.agent.approval

/**
 * 对话内「运行代次 + 审批归属」的纯状态机（W77，外审 F-01）。
 *
 * 真实时序：旧 run 已请求审批、`newConversation()` 已清空 UI，旧审批回调随后才
 * 落到主线程。若回调只看自己捕获的代次，新会话会冒出一张旧卡；用户点
 * 「本会话允许」还可能把授权写进刚换掉的缓存。
 *
 * 本类把「接受回调 / 归属清理」集中到一处：
 * - [newConversation] 与 [stop] 都使旧审批不再被接受；
 * - [startRun] 只由真正发出的新一轮调用；
 * - [finishApproval] 只清理**自己那张**卡，旧 finally 不可能抹掉新卡。
 *
 * 不持协程句柄，JVM 单测可直接行使；`CompletableDeferred` 仍归 ViewModel。
 */
class ApprovalGenerationGate {

    private var generation: Int = 0
    private var accepting: Boolean = false
    private var pendingCallId: String? = null

    fun currentGeneration(): Int = generation

    /** 开新对话：旧代次立即失效，且旧审批归属被清空。 */
    fun newConversation(): Int {
        accepting = false
        pendingCallId = null
        generation += 1
        return generation
    }

    /** 发出新一轮：只有这里重新打开审批入口。 */
    fun startRun(): Int {
        accepting = true
        pendingCallId = null
        generation += 1
        return generation
    }

    /** 停止当前 run：不再接受该 run 的审批回调；返回停止时是否确有一张未决卡。 */
    fun stop(): Boolean {
        val hadPending = pendingCallId != null
        accepting = false
        pendingCallId = null
        return hadPending
    }

    fun isCurrent(token: Int): Boolean = token == generation

    /** 当前代次且仍在接受工作（stop 后为 false，终态回写仍可用 [isCurrent]）。 */
    fun isActive(token: Int): Boolean = accepting && token == generation

    /** 返回 false ⇒ 调用方必须抛取消，不得写 UI，也不得让内核写会话授权缓存。 */
    fun beginApproval(token: Int, callId: String): Boolean {
        if (!accepting || token != generation) return false
        if (pendingCallId != null) return false
        pendingCallId = callId
        return true
    }

    /** 只在自己的代次且 callId 仍是当前挂起项时清理；旧 finally 迟到不会清新卡。 */
    fun finishApproval(token: Int, callId: String): Boolean {
        if (token != generation || pendingCallId != callId) return false
        pendingCallId = null
        return true
    }

    /** 用户点掉当前卡：仅 callId 与当前挂起项一致才清；旧卡点击不得消费新卡。 */
    fun resolveCurrent(token: Int, callId: String): Boolean {
        if (token != generation || pendingCallId != callId) return false
        pendingCallId = null
        return true
    }
}
