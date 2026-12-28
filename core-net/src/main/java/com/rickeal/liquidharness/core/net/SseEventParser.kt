package com.rickeal.liquidharness.core.net

import java.io.InputStream

/**
 * 一帧 SSE。
 *
 * [data] 已按规范把多行 `data:` 用 `\n` 拼好。**它已经是解码后的字符串** ——
 * 解码时机是「整帧字节齐全之后」，这是本类存在的全部理由。
 */
data class SseEvent(
    val data: String,
    val event: String? = null,
    val id: String? = null,
    val retryMillis: Long? = null,
)

/**
 * SSE 字节级分帧器。
 *
 * ## 为什么必须字节级
 *
 * 一个汉字在 UTF-8 里是 3 字节。TCP chunk 边界是任意的，所以
 * 「中」「文」之间被切开是**常态而不是异常**。若用 `BufferedReader.readLine()`
 * 逐行解码，被切开的半个字符会被解码器替换成 U+FFFD（`�`）且**不可恢复** ——
 * 上层看到的是「模型输出了乱码」，而实际是传输层缺陷。
 * 因此本类的顺序是：**先按字节切帧 → 整帧齐全 → 再一次性 UTF-8 解码**。
 *
 * ## 支持的分帧形态
 *
 * - `\n\n`、`\r\n\r\n`、`\r\n\n`、`\n\r\n`（混合换行）、`\r\r`；
 * - 帧内字段行 `field: value`，冒号后**一个**可选空格按规范剥掉；
 * - `data:` 多行 ⇒ 用 `\n` 拼接（不是空格，也不是直接相连）；
 * - `:` 开头的行是注释 / 心跳，整行丢弃；
 * - 未知字段忽略（规范要求）；
 * - 流末尾没有空行时，[finish] 把残留字节当最后一帧处理。
 *
 * ## `[DONE]` 之后
 *
 * [closeOnDone] 为 true（默认）时，收到 `data: [DONE]` 后立即置 [isTerminated]，
 * **之后喂进来的任何字节都被丢弃且不抛异常**。现实动因：部分代理在 `[DONE]`
 * 之后仍会发 keep-alive 或半截 JSON，若继续解析会把垃圾当事件。
 *
 * 非线程安全：一个实例只服务一条流，在同一个线程上 feed。
 */
class SseEventParser(
    private val closeOnDone: Boolean = true,
    /**
     * 单帧字节上限。W77：持续不闭合的流不得让缓冲无界增长。
     * 它是**帧**的上限而非单次 [feed] 入参的上限 —— 切段逻辑见 [feed]。
     *
     * W79 口径钉死（W80 订正字节数）：这里的「帧」= **帧内容 + 结束分隔空行**，即
     * [append] 断言的活跃字节数（`size - start`，W198 游标化后有效数据 = `buf[start until size]`）。
     * 分隔符最坏情况是 **4 字节**（`\r\n\r\n`；`\n\n` 2 字节、
     * `\r\n\n` / `\n\r\n` 3 字节）。所以一条内容恰好 N 字节的帧，在 `N + 4 > 上限` 时会判超限；
     * 反过来说上限内最多能放 `上限 - 4` 字节的内容。这是**有意的保守**，避免把无界流放到
     * 上限 + 4 才熔断。正常帧（KB 级）距 1 MiB 上限极远，仅人工构造的极边界受影响。
     */
    private val maxFrameBytes: Int = DEFAULT_MAX_FRAME_BYTES,
) {

    init {
        require(maxFrameBytes > 0) { "maxFrameBytes must be positive" }
    }

    private var buf: ByteArray = ByteArray(INITIAL_CAPACITY)
    /** W198：已消费前缀的游标（有效数据 = buf[start until size]）——
     *  替代每帧 consume 的整缓冲 arraycopy（一个 chunk 内含多帧时原为 O(n²) 复制）。 */
    private var start: Int = 0
    private var size: Int = 0

    /** W200：仅供本模块单测断言回收分支（`buf` 容量不得因回收缺失而翻倍）。 */
    internal val bufferCapacity: Int get() = buf.size

    var isTerminated: Boolean = false
        private set

    /**
     * 喂入一段字节，返回**因此凑齐**的所有完整帧。
     * @param length 默认整块；允许调用方复用大缓冲区只喂有效长度。
     *
     * 上限是**单帧**字节数，不是单次 [feed] 的字节数：因此这里分段喂入 —— 每次只
     * append 到「剩余额度」（`maxFrameBytes - (size - start)`，W198 游标化后按活跃字节计），
     * append 后立刻 drain 出帧，消费掉的字节让活跃字节数下降，下一段才有额度继续。
     * 一个 chunk 里含多个帧（甚至「完整小帧 + 下一帧开头」）因此不会被误判超限（W78 外审 P2-2）。
     * 只有「缓冲已满且这一段内凑不出任何帧」才抛 [SseFrameTooLargeException]。
     */
    fun feed(chunk: ByteArray, offset: Int = 0, length: Int = chunk.size): List<SseEvent> {
        if (isTerminated || length <= 0) return emptyList()
        val out = ArrayList<SseEvent>(4)
        var fed = 0
        while (fed < length && !isTerminated) {
            val segment = minOf(maxFrameBytes - (size - start), length - fed)
            // 额度为 0 ⇒ 缓冲里这一帧已经顶到上限、drain 又取不出完整帧 ⇒ 真的超限。
            if (segment <= 0) throw SseFrameTooLargeException(maxFrameBytes)
            append(chunk, offset + fed, segment)
            fed += segment
            drainTo(out)
        }
        return out
    }

    /** 把缓冲里所有已齐的帧取到 [out]；遇到 `[DONE]` 置终止并丢弃其后字节。 */
    private fun drainTo(out: MutableList<SseEvent>) {
        while (!isTerminated) {
            val frame = extractFrame() ?: break
            val event = decodeFrame(frame) ?: continue
            out.add(event)
            if (closeOnDone && event.data.trim() == DONE_MARKER) {
                isTerminated = true
                start = 0
                size = 0
                break
            }
        }
    }

    /**
     * 流结束时调用：把残留字节当最后一帧（服务端没发结尾空行的情况）。
     * 已终止或缓冲为空 ⇒ 返回空列表。
     */
    fun finish(): List<SseEvent> {
        if (isTerminated || size == start) return emptyList()
        val frame = buf.copyOfRange(start, size)
        start = 0
        size = 0
        val event = decodeFrame(frame) ?: return emptyList()
        val out = ArrayList<SseEvent>(1)
        out.add(event)
        if (closeOnDone && event.data.trim() == DONE_MARKER) isTerminated = true
        return out
    }

    // ---------------------------------------------------------------- 分帧

    /**
     * 从缓冲头部切出一帧。
     *
     * 扫到「空行」即一帧结束：空行 = 当前行长度为 0，即换行符紧跟在上一行的换行符之后。
     * 帧内容不含任何行尾换行符。
     *
     * @return 帧字节；缓冲里还没有完整帧（或尾部是孤立的 `\r`，可能是 `\r\n` 的前半）返回 null。
     */
    private fun extractFrame(): ByteArray? {
        var lineStart = start
        var prevTerminatorLength = 0
        var i = start
        while (i < size) {
            val terminatorLength: Int = when (buf[i].toInt()) {
                CR -> {
                    // 孤立 \r 在缓冲末尾：无法判断是不是 \r\n 的前半，等下一块。
                    if (i + 1 >= size) return null
                    if (buf[i + 1].toInt() == LF) 2 else 1
                }
                LF -> 1
                else -> {
                    i++
                    continue
                }
            }
            if (i == lineStart) {
                // 空行 ⇒ 帧边界。帧尾要退掉上一行的换行符。
                val frameEnd = (lineStart - prevTerminatorLength).coerceAtLeast(start)
                val frame = buf.copyOfRange(start, frameEnd)
                consume(i + terminatorLength - start)
                return frame
            }
            prevTerminatorLength = terminatorLength
            i += terminatorLength
            lineStart = i
        }
        return null
    }

    // ---------------------------------------------------------------- 解码

    private fun decodeFrame(frame: ByteArray): SseEvent? {
        if (frame.isEmpty()) return null
        // 🔴 整帧齐全之后才解码 —— 这是跨 chunk UTF-8 不被截断的唯一保证点。
        // W196：剥流首 UTF-8 BOM —— Java 解码器不剥，首帧字段名会变成 `\uFEFFdata` ⇒ 无 data ⇒ 首帧被静默丢弃。
        val text = String(frame, Charsets.UTF_8).removePrefix("\uFEFF")
        var eventName: String? = null
        var id: String? = null
        var retryMillis: Long? = null
        val data = StringBuilder()
        var hasData = false
        for (line in text.split("\r\n", "\n", "\r")) {
            if (line.isEmpty()) continue
            if (line[0] == ':') continue // 注释 / 心跳
            val colon = line.indexOf(':')
            val field: String
            var value: String
            if (colon < 0) {
                field = line
                value = ""
            } else {
                field = line.substring(0, colon)
                value = line.substring(colon + 1)
                if (value.startsWith(" ")) value = value.substring(1)
            }
            when (field) {
                "data" -> {
                    if (hasData) data.append('\n')
                    data.append(value)
                    hasData = true
                }
                "event" -> eventName = value
                // 规范：id 里含 NUL 时忽略该字段。
                "id" -> if (!value.contains('\u0000')) id = value
                "retry" -> retryMillis = value.trim().toLongOrNull()
                else -> Unit
            }
        }
        if (!hasData) return null
        return SseEvent(data = data.toString(), event = eventName, id = id, retryMillis = retryMillis)
    }

    // ---------------------------------------------------------------- 缓冲

    private fun append(chunk: ByteArray, offset: Int, length: Int) {
        // 段长断言：feed() 已按「剩余额度」切段，这里的 length 永远 ≤ maxFrameBytes - (size - start)。
        if (length > maxFrameBytes - (size - start)) {
            throw SseFrameTooLargeException(maxFrameBytes)
        }
        if (size + length > buf.size) {
            // W198：容量不够时先回收已消费前缀（游标化后唯一需要搬移的时机），再决定扩容。
            if (start > 0) {
                val live = size - start
                System.arraycopy(buf, start, buf, 0, live)
                start = 0
                size = live
            }
            if (size + length > buf.size) {
                var capacity = buf.size
                while (capacity < size + length) capacity = capacity shl 1
                buf = buf.copyOf(capacity)
            }
        }
        System.arraycopy(chunk, offset, buf, size, length)
        size += length
    }

    private fun consume(count: Int) {
        if (count <= 0) return
        start += count
        if (start >= size) {
            start = 0
            size = 0
        }
    }

    companion object {
        const val DONE_MARKER: String = "[DONE]"

        private const val INITIAL_CAPACITY = 8 * 1024
        /** 1 MiB：远大于任何正常单帧，又足以在小内存设备上阻止恶意流撑爆堆。 */
        const val DEFAULT_MAX_FRAME_BYTES: Int = 1024 * 1024
        private const val CR = 0x0D
        private const val LF = 0x0A

        /**
         * 便捷入口：从一个输入流持续解析。
         *
         * **不关闭** [input] —— 流的生命周期归调用方（`SseStream.close()`）。
         * 序列在 EOF 或 `[DONE]` 时结束；若最后没有空行，用 [finish] 补一帧。
         */
        fun parse(input: InputStream, closeOnDone: Boolean = true): Sequence<SseEvent> = sequence {
            val parser = SseEventParser(closeOnDone)
            val chunk = ByteArray(8 * 1024)
            while (!parser.isTerminated) {
                val read = input.read(chunk)
                if (read < 0) break
                for (event in parser.feed(chunk, 0, read)) yield(event)
            }
            if (!parser.isTerminated) {
                for (event in parser.finish()) yield(event)
            }
        }
    }
}

/** 单帧超过上限：协议级失败，调用方不得当普通 EOF 静默收尾。 */
class SseFrameTooLargeException(limit: Int) :
    IllegalStateException("SSE frame exceeds $limit bytes")
