package com.rickeal.liquidharness.core.net

import java.io.ByteArrayInputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** 错误体 / MCP 响应的读取上限：限制必须在读取侧生效。 */
class BoundedReadTest {

    @Test
    fun readsAtMostTheLimitPlusOneByteToDetectOverflow() {
        val input = ByteArrayInputStream("0123456789".toByteArray())
        var bytesRead = 0
        val counting = object : java.io.InputStream() {
            override fun read(): Int = input.read().also { if (it >= 0) bytesRead += 1 }
            override fun read(b: ByteArray, off: Int, len: Int): Int =
                input.read(b, off, len).also { if (it > 0) bytesRead += it }
        }

        val result = BoundedRead.utf8(counting, 4)

        assertEquals("0123", result.text)
        assertTrue(result.truncated)
        assertEquals(5, bytesRead)
    }

    /**
     * 截断点落在 3 字节汉字中间时必须回退到字符边界（W78 外审 P2-3）。
     *
     * 直接按字节切会把这半个汉字解成 U+FFFD，用户看到的是「网关返回乱码」而实际是
     * 截断位置问题。这里 maxBytes=3：'a' 'b' + 「中」的 lead byte（0xE4）共 3 字节。
     */
    @Test
    fun cutInsideAThreeByteCharDropsThePartialCharInsteadOfEmittingReplacement() {
        val source = "ab\u4e2d".toByteArray(Charsets.UTF_8) // 2 + 3 字节

        val result = BoundedRead.utf8(ByteArrayInputStream(source), 3)

        assertEquals("ab", result.text)
        assertFalse(result.text.contains('\uFFFD'))
        assertTrue(result.truncated)
    }

    @Test
    fun shortBodyIsNotMarkedTruncated() {
        val result = BoundedRead.utf8(ByteArrayInputStream("ok".toByteArray()), 8)
        assertEquals("ok", result.text)
        assertFalse(result.truncated)
    }

    // ---- W89：字节维重载（importImage 无界 readBytes() OOM 的修复面）----

    @Test
    fun bytesReadsAtMostTheLimitPlusOneByteToDetectOverflow() {
        val input = ByteArrayInputStream("0123456789".toByteArray())
        var bytesRead = 0
        val counting = object : java.io.InputStream() {
            override fun read(): Int = input.read().also { if (it >= 0) bytesRead += 1 }
            override fun read(b: ByteArray, off: Int, len: Int): Int =
                input.read(b, off, len).also { if (it > 0) bytesRead += it }
        }

        val result = BoundedRead.bytes(counting, 4)

        assertEquals(4, result.size)
        assertTrue(result.truncated)
        assertEquals(5, bytesRead)
    }

    @Test
    fun bytesShortBodyIsNotMarkedTruncatedAndDataMatches() {
        val result = BoundedRead.bytes(
            ByteArrayInputStream("abc".toByteArray()), 8)
        assertEquals(3, result.size)
        assertFalse(result.truncated)
        assertEquals(listOf<Byte>(97, 98, 99), result.data.toList())
    }

    @Test
    fun bytesDataLengthNeverExceedsLimit() {
        // 恶意/异常超大源：读取侧封顶，内存峰值发生在截断之前的问题被根治。
        val huge = ByteArray(1024 * 1024) { 0x41 }
        val result = BoundedRead.bytes(ByteArrayInputStream(huge), 64)
        assertEquals(64, result.data.size)
        assertTrue(result.truncated)
    }
}
