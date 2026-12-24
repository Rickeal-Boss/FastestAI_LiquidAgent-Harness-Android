package com.rickeal.liquidharness.core.net

import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * `Retry-After` 秒值乘法溢出判据（W173 F2）。
 *
 * 旧实现 `(seconds * 1000L).coerceIn(0L, MAX_RETRY_AFTER_MILLIS)` 先无界乘法：
 * `9223372036854776L * 1000L` 溢出成 `3526752`（≈3.5s）⇒ 服务端要求等 60s 上限时
 * 客户端立刻重试。修复为先夹持秒数再乘。
 */
class RetryAfterOverflowTest {

    private fun stream(retryAfter: String): SseStream {
        val request = Request.Builder().url("http://127.0.0.1/v1").build()
        val response = Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(429)
            .message("Too Many Requests")
            .header("Retry-After", retryAfter)
            .build()
        return SseStream(HttpTransport.defaultClient().newCall(request), response)
    }

    @Test
    fun oversizedAndNegativeRetryAfterSecondsAreClampedBeforeMultiplication() {
        assertEquals(SseStream.MAX_RETRY_AFTER_MILLIS, stream("9223372036854776").parseRetryAfter("9223372036854776"))
        assertEquals(SseStream.MAX_RETRY_AFTER_MILLIS, stream("9223372036854775807").retryAfterMillis)
        assertEquals(0L, stream("-1").parseRetryAfter("-1"))
        assertEquals(7_000L, stream("7").parseRetryAfter("7"))
    }
}
