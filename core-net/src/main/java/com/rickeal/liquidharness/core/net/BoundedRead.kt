package com.rickeal.liquidharness.core.net

import java.io.InputStream

/** 有界读取结果。[truncated] = 源中仍有未读字节。 */
data class BoundedText(val text: String, val truncated: Boolean)

/**
 * 有界字节读取结果（W89）。[data] 长度恒 ≤ maxBytes；[truncated] = 源中仍有未读字节。
 *
 * 内部数组容量可能大于 [size]（探测字节 + 倍增预留），一律以 [size] 为准取可见区。
 */
class BoundedBytes internal constructor(
    internal val buffer: ByteArray,
    val size: Int,
    val truncated: Boolean,
) {
    /** 可见区字节（≤ maxBytes）。 */
    val data: ByteArray get() = buffer.copyOf(size)
}

/**
 * 有界 UTF-8 读取（W77，外审 F-02）。
 *
 * 错误体与 MCP 响应过去用 `readBytes()` / `body.string()` 全量入内存后再截断：
 * 恶意或异常网关返回超大 body 时，内存峰值发生在截断**之前**，截断只是事后装饰。
 * 本实现最多读 [maxBytes] + 1 字节，用多读 1 字节判断是否真的超限。
 */
object BoundedRead {

    fun utf8(input: InputStream, maxBytes: Int): BoundedText {
        val b = bytes(input, maxBytes)
        // 只有真截断才回退边界：未截断时末尾半个字符说明**源本身**是坏 UTF-8，
        // 让解码器给出 U+FFFD 才是诚实的结果（静默丢字节会把源缺陷藏起来）。
        val end = if (b.truncated) charBoundary(b.buffer, b.size) else b.size
        return BoundedText(String(b.buffer, 0, end, Charsets.UTF_8), b.truncated)
    }

    /**
     * 有界字节读取（W89，外审 P1：importImage 无界 `readBytes()` OOM）。
     *
     * 与 [utf8] 同一实现核心：最多读 [maxBytes] + 1 字节，用多读 1 字节判断
     * 是否真的超限；调用方拿到 [BoundedBytes] 后可自行解码（图片走
     * `BitmapFactory.decodeByteArray`，不必先 `readBytes()` 全量入内存）。
     */
    fun bytes(input: InputStream, maxBytes: Int): BoundedBytes {
        require(maxBytes >= 0) { "maxBytes must be non-negative" }
        // +1 只用于探测「还有后续」，不会把整个流读进来；maxBytes 为 Int.MAX 时退回上限。
        val cap = if (maxBytes == Int.MAX_VALUE) Int.MAX_VALUE else maxBytes + 1
        var out = ByteArray(minOf(cap, 8 * 1024))
        var total = 0
        while (total < cap) {
            if (total == out.size) {
                // Long 乘 2 后夹回 Int，避免极值 maxBytes 下溢出成负数。
                val grown = minOf(cap.toLong(), out.size.toLong() * 2L).toInt()
                out = out.copyOf(grown)
            }
            val read = input.read(out, total, out.size - total)
            if (read < 0) break
            total += read
        }
        val truncated = total > maxBytes
        val visible = minOf(total, maxBytes)
        return BoundedBytes(out, visible, truncated)
    }

    /**
     * 把截断点回退到合法 UTF-8 字符边界（最多回退 3 字节）。
     *
     * `maxBytes` 落在 3 字节汉字中间时，直接 `String(out, 0, visible)` 会把半个字符
     * 解成 U+FFFD —— 用户看到的是「网关返回乱码」，实际是截断位置问题（W78 外审 P2-3）。
     *
     * 判定只看 lead byte 的**期望长度**：找到「含 `end-1` 的字符」的 lead（往前最多 3 个
     * 续字节，第 4 步只为看见 4 字节字符的 lead），再看 `lead + expected <= end` 是否成立；
     * 不成立说明字符被截断，从它的 lead 起整段丢弃 —— 半个字符不产出，也就不产出替换符。
     */
    private fun charBoundary(bytes: ByteArray, end: Int): Int {
        for (back in 1..4) {
            val start = end - back
            if (start < 0) return 0
            val b = bytes[start].toInt() and 0xFF
            if (b and 0xC0 == 0x80) continue // 续字节 10xxxxxx：继续往前找 lead
            val expected = when {
                b and 0xE0 == 0xC0 -> 2
                b and 0xF0 == 0xE0 -> 3
                b and 0xF8 == 0xF0 -> 4
                // ASCII 或非法 lead（如 0xFF）：按 1 处理 —— 原样保留，让解码器如实报错。
                else -> 1
            }
            return if (start + expected <= end) end else start
        }
        return maxOf(end - 3, 0) // 连续 4 个续字节 = 源本身已是坏 UTF-8；回退仍不超过 3
    }
}
