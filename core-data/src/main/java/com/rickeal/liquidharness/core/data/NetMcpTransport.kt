package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.mcp.McpProtocol
import com.rickeal.liquidharness.core.mcp.McpTransport
import com.rickeal.liquidharness.core.mcp.TransportResponse
import com.rickeal.liquidharness.core.net.BoundedRead
import com.rickeal.liquidharness.core.net.HttpTransport
import com.rickeal.liquidharness.core.net.UnsafeUrlException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InterruptedIOException
import java.util.concurrent.atomic.AtomicReference

/**
 * MCP 的 HTTP 传输，复用 `:core-net` 的 [HttpTransport]。
 *
 * ## 为什么不在 `:core-mcp` 里自己建 OkHttp（W3 的架构裁决）
 *
 * arch-guard G1 规定「网络栈只允许出现在 core-net/」。这条规则不是洁癖：
 * 两套 OkHttp 实例意味着**两套代理配置、两套 DNS 闸、两套超时策略**。
 * 旧仓真实事故就是「模型请求走代理正常、工具请求不走代理全超时」，
 * 而日志上两件事都只是「网络错误」。
 *
 * 复用之后，MCP 与 LLM 请求共享连接池与代理设置 —— 诊断只需看一处。
 *
 * ## 与 SSE 的关系
 *
 * `HttpTransport.post` 返回的是 [com.rickeal.liquidharness.core.net.SseStream]，
 * 它按「响应头已到」建模。MCP 的一问一答只需要把 body 一次读完，
 * 所以这里直接读字节流 —— 同一套传输，两种消费方式。
 */
class NetMcpTransport(
    private val http: HttpTransport,
) : McpTransport {

    override suspend fun post(
        url: String,
        headers: Map<String, String>,
        body: String,
        sessionId: String?,
        allowPrivateNetwork: Boolean,
    ): TransportResponse = withContext(Dispatchers.IO) {
        // W191：协程取消联动 OkHttp call.cancel() —— 否则阻塞 execute 在取消/超时后仍挂到 60s 并占住 refresh Mutex。
        val callCancel = AtomicReference<(() -> Unit)?>(null)
        // 用父 Job 的子 watcher（同 RemoteLlmEngine W86：Job.invokeOnCompletion 非 onCancelling 会等块结束才回调，与阻塞 execute 死锁）。
        val parent = currentCoroutineContext()[Job]
        val cancelWatcher = parent?.let { owner ->
            CoroutineScope(owner).launch(start = CoroutineStart.UNDISPATCHED) {
                try {
                    awaitCancellation()
                } finally {
                    if (!owner.isActive) callCancel.getAndSet(null)?.invoke()
                }
            }
        }
        try {
            val stream = http.post(url, mergedHeaders(headers, sessionId), body, allowPrivateNetwork) { cancel ->
                callCancel.set(cancel)
                if (parent != null && !parent.isActive) callCancel.getAndSet(null)?.invoke()
            }
            stream.use {
                // W77（外审 F-02）：读取时就限长，不能先 readBytes() 全量入内存再截断。
                // 超限按 413 + ASCII 原因码返回，由协议层当失败处理。
                val bounded = BoundedRead.utf8(it.byteStream(), MAX_BODY_BYTES)
                TransportResponse(
                    status = if (bounded.truncated) 413 else it.statusCode,
                    body = if (bounded.truncated) RESPONSE_TOO_LARGE else bounded.text,
                    contentType = it.contentType.orEmpty(),
                    sessionId = it.header(McpProtocol.SESSION_HEADER),
                )
            }
        } catch (c: CancellationException) {
            throw c
        } catch (e: UnsafeUrlException) {
            // W54 · P1-1：`HttpTransport.post` 的字面量闸拒了这次请求。
            // 必须与真正的传输错误分开：旧实现一律折成 `transport_error`，
            // 用户看到的是「网络不好」，而真相是「这个 URL 被安全策略拒绝」。
            TransportResponse(status = 0, body = "blocked_unsafe_url:" + e.reason.name)
        } catch (e: Exception) {
            // status=0 = 没拿到 HTTP 响应。超时与其它传输错误分开，UI 才能给出可行动的提示。
            TransportResponse(
                status = 0,
                body = if (e is InterruptedIOException) "timeout" else "transport_error",
            )
        } finally {
            cancelWatcher?.cancel()
            callCancel.set(null)
        }
    }

    /** 默认头铺底，调用方同名头（大小写不敏感）覆盖，最后追加 session。 */
    private fun mergedHeaders(headers: Map<String, String>, sessionId: String?): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        out["Content-Type"] = JSON_CONTENT_TYPE
        out["Accept"] = ACCEPT
        for ((name, value) in headers) {
            val existing = out.keys.firstOrNull { it.equals(name, ignoreCase = true) }
            if (existing != null) out.remove(existing)
            out[name] = value
        }
        if (!sessionId.isNullOrBlank()) out[McpProtocol.SESSION_HEADER] = sessionId
        return out
    }

    private companion object {
        const val JSON_CONTENT_TYPE = "application/json; charset=utf-8"
        const val ACCEPT = "application/json, text/event-stream"
        const val MAX_BODY_BYTES = 2 * 1024 * 1024
        const val RESPONSE_TOO_LARGE = "response_too_large"
    }
}
