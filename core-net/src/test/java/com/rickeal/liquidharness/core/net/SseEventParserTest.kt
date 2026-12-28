package com.rickeal.liquidharness.core.net

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * SSE 字节级分帧的单测。
 *
 * 这些用例全部对应真实踩过的缺陷形态，不是「覆盖率凑数」：
 * 跨 chunk 汉字截断、多行 data、[DONE] 后的垃圾字节、两种换行。
 */
class SseEventParserTest {

    @Test
    fun unboundedUnterminatedFrameFailsAtTheConfiguredLimit() {
        val parser = SseEventParser(maxFrameBytes = 32)

        assertFailsWith<SseFrameTooLargeException> {
            parser.feed(ByteArray(33) { 'a'.code.toByte() })
        }
    }

    @Test
    fun frameWithinTheLimitStillParses() {
        val parser = SseEventParser(maxFrameBytes = 64)
        val events = parser.feed("data: ok\n\n".toByteArray())
        assertEquals("ok", events.single().data)
    }

    /**
     * W196（F-A6）：流首 UTF-8 BOM。Java 解码器不剥 BOM，首帧字段名会变成 `\uFEFFdata` ⇒ 无 data ⇒
     * 首帧被静默丢弃（短回答只剩 `[DONE]` ⇒ `engine:no-events`）。
     * 必红变异：`decodeFrame` 里的 `.removePrefix("\uFEFF")` 删掉 ⇒ 本用例红。
     */
    @Test
    fun leadingUtf8BomDoesNotDropTheFirstFrame() {
        val parser = SseEventParser()
        val bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())

        val events = parser.feed(bom + "data: ok\n\n".toByteArray(Charsets.UTF_8))

        assertEquals("ok", events.single().data)
    }

    /**
     * 上限是**单帧**字节数，不是单次 feed 的字节数（W78 外审 P2-2）。
     *
     * 一个 chunk 里两帧的字节总和超过上限、但任一单帧都在上限内 ⇒ 必须两帧都产出、
     * 不得抛 `SseFrameTooLargeException`。旧实现把整个 chunk 一次 append 进缓冲，
     * 于是「完整小帧 + 下一帧开头」也会提前抛 —— 判据与 KDoc 口径不符。
     */
    @Test
    fun chunkHoldingTwoFramesDoesNotTripThePerFrameLimit() {
        val chunk = ("data: aaa\n\n" + "data: bbb\n\n").toByteArray(Charsets.UTF_8)
        // 上限小于两帧总和（22），大于任一单帧（11）：只有按帧而不是按 chunk 计量才不抛。
        val parser = SseEventParser(maxFrameBytes = chunk.size - 1)

        val events = parser.feed(chunk)

        assertEquals(2, events.size)
        assertEquals("aaa", events[0].data)
        assertEquals("bbb", events[1].data)
    }

    /**
     * W80：CRLF 结束分隔符是 **4 字节**，不是 2 字节。
     *
     * 上限 32 时：内容 28（`data: ` 6 + 22）+ `\r\n\r\n` 4 = 32 ⇒ 必须解析；
     * 内容 29（33 字节）⇒ 必须抛。旧 KDoc 写「最多 2 字节」，据此推算的边界会差 2 字节
     * （会把「内容 30 / 31」也当成放得下，实际实现判超限）。
     */
    @Test
    fun crlfSeparatorCostsFourBytesAgainstTheFrameLimit() {
        val exactly = SseEventParser(maxFrameBytes = 32)
        val payload = "a".repeat(22)
        val events = exactly.feed(("data: $payload\r\n\r\n").toByteArray(Charsets.UTF_8))
        assertEquals(payload, events.single().data)

        val overflow = SseEventParser(maxFrameBytes = 32)
        assertFailsWith<SseFrameTooLargeException> {
            overflow.feed(("data: ${"a".repeat(23)}\r\n\r\n").toByteArray(Charsets.UTF_8))
        }
    }

    /** 用例 ①：一个汉字被切在两个 chunk 之间 ⇒ 不得出现 U+FFFD。 */
    @Test
    fun chineseCharSplitAcrossChunksHasNoReplacementChar() {
        val frame = """data: {"text":"中文测试"}""" + "\n\n"
        val bytes = frame.toByteArray(Charsets.UTF_8)

        // 切点落在「中」这个 3 字节字符的中间。
        val prefixBytes = frame.substring(0, frame.indexOf('中')).toByteArray(Charsets.UTF_8).size
        val splitAt = prefixBytes + 1

        val parser = SseEventParser()
        val first = parser.feed(bytes, 0, splitAt)
        val second = parser.feed(bytes, splitAt, bytes.size - splitAt)

        assertTrue(first.isEmpty(), "半个字符不得产出帧")
        assertEquals(1, second.size)
        assertEquals("""{"text":"中文测试"}""", second[0].data)
        assertFalse(second[0].data.contains('\uFFFD'))
    }

    /** 用例 ②：`data:` 跨 3 行 ⇒ 用 \n 拼接。 */
    @Test
    fun multiLineDataIsJoinedWithNewline() {
        val parser = SseEventParser()
        val events = parser.feed("data: line1\ndata: line2\ndata: line3\n\n".toByteArray(Charsets.UTF_8))

        assertEquals(1, events.size)
        assertEquals("line1\nline2\nline3", events[0].data)
    }

    /** 用例 ③：`[DONE]` 之后不再产生事件，后续垃圾字节不抛异常。 */
    @Test
    fun doneMarkerTerminatesAndSwallowsTrailingGarbage() {
        val parser = SseEventParser()

        val done = parser.feed("data: [DONE]\n\n".toByteArray(Charsets.UTF_8))
        assertEquals(1, done.size)
        assertEquals("[DONE]", done[0].data)
        assertTrue(parser.isTerminated)

        // 半截 JSON、心跳、随机二进制都必须被静默丢弃。
        assertTrue(parser.feed("data: {\"broken".toByteArray(Charsets.UTF_8)).isEmpty())
        assertTrue(parser.feed(byteArrayOf(0x00, 0x7F, 0xFF.toByte())).isEmpty())
        assertTrue(parser.feed("\n\n\n".toByteArray(Charsets.UTF_8)).isEmpty())
        assertTrue(parser.finish().isEmpty())
    }

    /** 用例 ④：`\r\n\r\n` 与 `\n\n` 都支持，且混用时也不串帧。 */
    @Test
    fun supportsBothLfAndCrlfFrameTerminators() {
        val parser = SseEventParser()
        val events = parser.feed(
            "data: one\r\n\r\ndata: two\n\ndata: three\r\n\n".toByteArray(Charsets.UTF_8)
        )

        assertEquals(3, events.size)
        assertEquals("one", events[0].data)
        assertEquals("two", events[1].data)
        assertEquals("three", events[2].data)
    }

    /** 注释行（`: ping`）是心跳，整行丢弃，不得产出一个空 data 帧。 */
    @Test
    fun commentLinesAreIgnored() {
        val parser = SseEventParser()
        val events = parser.feed(": ping\n\ndata: real\n\n".toByteArray(Charsets.UTF_8))

        assertEquals(1, events.size)
        assertEquals("real", events[0].data)
    }

    /** `event:` / `id:` / `retry:` 字段按规范解析，且冒号后只剥一个空格。 */
    @Test
    fun namedFieldsAreParsed() {
        val parser = SseEventParser()
        val events = parser.feed(
            "event: content_block_delta\nid: 42\nretry: 3000\ndata:  two-spaces\n\n"
                .toByteArray(Charsets.UTF_8)
        )

        assertEquals(1, events.size)
        assertEquals("content_block_delta", events[0].event)
        assertEquals("42", events[0].id)
        assertEquals(3000L, events[0].retryMillis)
        assertEquals(" two-spaces", events[0].data)
    }

    /** 流末尾没有空行时，finish() 必须把残留字节当最后一帧，不能丢。 */
    @Test
    fun finishEmitsTrailingFrameWithoutBlankLine() {
        val parser = SseEventParser()
        assertTrue(parser.feed("data: tail".toByteArray(Charsets.UTF_8)).isEmpty())

        val tail = parser.finish()
        assertEquals(1, tail.size)
        assertEquals("tail", tail[0].data)
    }

    /** 孤立 \r 在缓冲末尾时不能立刻判帧（可能是 \r\n 的前半），等下一块再判。 */
    @Test
    fun loneCarriageReturnAtChunkBoundaryWaitsForMoreBytes() {
        val parser = SseEventParser()
        assertTrue(parser.feed("data: x\r".toByteArray(Charsets.UTF_8)).isEmpty())

        val events = parser.feed("\n\r\n".toByteArray(Charsets.UTF_8))
        assertEquals(1, events.size)
        assertEquals("x", events[0].data)
    }

    /** 没有 data 字段的帧（只有注释 / 只有 event）不产出事件。 */
    @Test
    fun frameWithoutDataProducesNothing() {
        val parser = SseEventParser()
        assertTrue(parser.feed("event: ping\n\n".toByteArray(Charsets.UTF_8)).isEmpty())
        assertTrue(parser.feed(": keep-alive\n\n".toByteArray(Charsets.UTF_8)).isEmpty())
        // `data:` 后为空值是合法事件（data 为空串），不是「无 data 字段」。
        val emptyData = parser.feed("data: \n\n".toByteArray(Charsets.UTF_8))
        assertEquals(1, emptyData.size)
        assertEquals("", emptyData[0].data)
        assertNull(emptyData[0].event)
    }

    /**
     * W198：游标化（`start` 偏移替代每帧 consume 整缓冲 arraycopy）后的正确性回归。
     * 场景：一个 chunk = 完整帧 + 半截帧（走 drain 后 start>0 留着活数据），随后继续喂
     * 长帧直到触发缓冲回收/扩容 —— 所有帧必须仍逐字正确、无丢失无重排。
     * 仅正控（行为等价优化，无独立必红变异）——如实申报。
     */
    @Test
    fun cursorAdvanceWithLiveRemainderKeepsAllFramesExact() {
        val parser = SseEventParser()
        val head = "data: first\n\n" + "data: second"
        val events = parser.feed(head.toByteArray(Charsets.UTF_8)).toMutableList()
        assertEquals("first", events.single().data)

        // 半截帧续完（走压缩路径前的常态）。
        events += parser.feed(" done\n\n".toByteArray(Charsets.UTF_8))
        assertEquals("second done", events.last().data)

        // 长帧跨越缓冲边界（> 8 KiB 初始容量），触发 append 回收/扩容分支。
        val longData = "x".repeat(20_000)
        val longFrame = "data: $longData\n\n"
        val ev = parser.feed(longFrame.toByteArray(Charsets.UTF_8))
        assertEquals(1, ev.size)
        assertEquals(longData, ev.single().data)
    }

    /**
     * W200（外审 P3-2）：append 的已消费前缀回收分支（`if (start > 0)` 一次 arraycopy）必须被行使，
     * 且缓冲容量不得因回收缺失而翻倍。
     *
     * 上条用例在第二帧收尾后 `start` 已归零，随后的 20 KB 长帧只走扩容 —— 回收分支零覆盖
     * （外审 q3 探针 GREEN）。本用例构造「首段 = 100 个完整小帧 + 一段不完整大帧，活跃字节
     * 顶到上限」：drain 后 `start = s > 0` 且 `size = 上限 - 尾差`，续喂剩余字节即触发回收。
     * 必红变异：删掉 append 里 `if (start > 0) { … }` 回收块 ⇒ 走扩容、容量翻倍 ⇒
     * 末尾容量断言红（行为仍正确，这正是 W198 内存回收半边可静默回退的原因，必须用容量钉住）。
     */
    @Test
    fun appendRecyclesConsumedPrefixAndKeepsCapacityWithinTheFrameLimit() {
        val limit = SseEventParser.DEFAULT_MAX_FRAME_BYTES
        val small = (1..100).joinToString("") { "data: s$it\n\n" }
        val s = small.toByteArray(Charsets.UTF_8).size
        // 大帧 payload = 上限 - 小帧总字节 - "data: "(6) - "\n\n"(2)；留 k 个 a 到第二段喂。
        val payload = limit - s - 8
        val k = 64
        val head = small + "data: " + "a".repeat(payload - k)

        val parser = SseEventParser()
        val first = parser.feed(head.toByteArray(Charsets.UTF_8))
        assertEquals(100, first.size)
        // 首段后活跃字节 = 上限 - 尾差（半截大帧），容量已扩到上限（2 的幂）。
        assertEquals(limit, parser.bufferCapacity)

        val second = parser.feed(("a".repeat(k) + "\n\n" + "data: B\n\n").toByteArray(Charsets.UTF_8))
        assertEquals(2, second.size)
        assertEquals("a".repeat(payload), second[0].data)
        assertEquals("B", second[1].data)
        assertTrue(
            parser.bufferCapacity <= limit,
            "append 回收必须让缓冲容量保持 ≤ maxFrameBytes（删回收块 ⇒ 容量翻倍到 ${parser.bufferCapacity}）⇒ 本断言红",
        )
    }
}
