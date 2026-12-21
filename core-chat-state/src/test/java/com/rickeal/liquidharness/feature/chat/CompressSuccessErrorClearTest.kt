package com.rickeal.liquidharness.feature.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * W123（W122 外审 F1）：成功压缩的**条件清错**判据。
 *
 * 防的失真：`compressContext` 成功路径把 `errorMessage` 无条件置 `null` ⇒ 压缩协程
 * 执行窗口内其他路径（`run failed` 固定摘要等）设置的错误被一并抹掉，用户看到的
 * 错误条「凭空消失」。修复 = 只清本路径留下的两码（noop 提示 / 端点缺失）。
 *
 * `ConversationOps` 本体需要 `AppContainer`（Android Context / Keystore）⇒ 判据落在
 * 被调纯函数 [errorAfterCompressSuccess] 上（写点与判定同文件，拼接漂移会同时改两处）。
 */
class CompressSuccessErrorClearTest {

    @Test
    fun clearsStaleNoopErrorOnSuccess() {
        assertNull(errorAfterCompressSuccess(MANUAL_COMPRESS_NOOP))
    }

    @Test
    fun clearsMissingEndpointErrorOnSuccess() {
        assertNull(errorAfterCompressSuccess(NO_ENDPOINT))
    }

    @Test
    fun keepsUnrelatedErrorOnSuccess() {
        val unrelated = "run failed: endpoint 500"
        assertEquals(unrelated, errorAfterCompressSuccess(unrelated))
    }

    @Test
    fun nullStaysNull() {
        assertNull(errorAfterCompressSuccess(null))
    }

    /** noop 常量契约：清错判定与上屏文案映射共用同一字面量（漂移即两处同时失配）。 */
    @Test
    fun noopConstantIsStableContract() {
        assertNotNull(MANUAL_COMPRESS_NOOP)
        assertEquals("manual compress: nothing to drop", MANUAL_COMPRESS_NOOP)
    }
}
