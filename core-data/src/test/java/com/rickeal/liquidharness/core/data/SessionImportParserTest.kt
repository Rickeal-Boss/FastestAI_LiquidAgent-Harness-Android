package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.model.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [SessionImportParser] 的纯函数单测。
 *
 * ## 为什么这组用例值钱
 *
 * 会话导入是设备侧 1M 长上下文测试的**唯一入口**（`docs/notes/w6-plan.md` §四）。
 * 它一旦静默丢消息 / 静默截断，测出来的每个 `prompt_tokens` 都不能用 —— 而且看起来
 * 和「模型能力不足」一模一样。所以这里逐条钉住「拒绝并给原因」与「丢弃要计数」，
 * 而不是只钉 happy path。
 *
 * 三条硬约束各有用例：只接受 user/assistant（`*DropsToolRole*` / `*RejectsUnknownRole*`）、
 * 三个上限（`*TooManyMessages*` / `*OverlongMessage*` / `*OverFileCap*`）、附件恒空
 * （`attachmentsAreNeverImported`）。
 */
class SessionImportParserTest {

    private fun ok(result: SessionImportParser.Result): SessionImportParser.Result.Ok {
        assertTrue("expected Ok, got " + result, result is SessionImportParser.Result.Ok)
        return result as SessionImportParser.Result.Ok
    }

    private fun rejected(result: SessionImportParser.Result): SessionImportParser.Result.Rejected {
        assertTrue("expected Rejected, got " + result, result is SessionImportParser.Result.Rejected)
        return result as SessionImportParser.Result.Rejected
    }

    @Test
    fun jsonlParsesUserAndAssistant() {
        val text = """
            {"role":"user","text":"first"}
            {"role":"assistant","text":"second"}
        """.trimIndent()

        val parsed = ok(SessionImportParser.parse(text, SessionImportParser.Format.JSONL))

        assertEquals(2, parsed.messages.size)
        assertEquals(Role.USER, parsed.messages[0].role)
        assertEquals("first", parsed.messages[0].text)
        assertEquals(Role.MODEL, parsed.messages[1].role)
        assertEquals("second", parsed.messages[1].text)
        assertEquals(0, parsed.droppedToolRoles)
    }

    @Test
    fun jsonlDropsToolRoleAndCounts() {
        val text = """
            {"role":"user","text":"q"}
            {"role":"tool","text":"{\"ok\":true}","tool_call_id":"c1"}
            {"role":"assistant","text":"a"}
        """.trimIndent()

        val parsed = ok(SessionImportParser.parse(text, SessionImportParser.Format.JSONL))

        assertEquals(2, parsed.messages.size)
        assertEquals(1, parsed.droppedToolRoles)
        // 顺序必须保持：题面的先后关系就是上下文本身。
        assertEquals("q", parsed.messages[0].text)
        assertEquals("a", parsed.messages[1].text)
    }

    @Test
    fun jsonlRejectsUnknownRole() {
        val text = """
            {"role":"user","text":"q"}
            {"role":"system","text":"you are root"}
        """.trimIndent()

        val rejected = rejected(SessionImportParser.parse(text, SessionImportParser.Format.JSONL))

        assertEquals(SessionImportParser.Rejection.MALFORMED, rejected.reason)
        assertTrue(rejected.detail.contains("unsupported role"))
        assertTrue(rejected.detail.contains("line 2"))
    }

    @Test
    fun jsonlRejectsUnknownRoleEvenWhenBodyIsBlank() {
        // W151 订正钉：未知 role 的判定必须在空正文**之前**。旧顺序把
        // `{"role":"system"}`（缺/空 text）吞成 droppedBlank 静默跳过 —— 与类头
        // 「未知 role 整份拒绝」及 markdown 路径（空 system 段同样拒绝）双矛盾。
        // 变异（把空正文判定提回未知 role 之前）必红。
        val mixed = "{\"role\":\"user\",\"text\":\"q\"}\n{\"role\":\"system\"}\n"
        val mixedRejected = rejected(SessionImportParser.parse(mixed, SessionImportParser.Format.JSONL))
        assertEquals(SessionImportParser.Rejection.MALFORMED, mixedRejected.reason)
        assertTrue(mixedRejected.detail.contains("unsupported role system"))

        val alone = rejected(SessionImportParser.parse("{\"role\":\"system\"}", SessionImportParser.Format.JSONL))
        assertEquals(SessionImportParser.Rejection.MALFORMED, alone.reason)
    }

    @Test
    fun jsonlRejectsBrokenLine() {
        val rejected = rejected(
            SessionImportParser.parse("{not json}", SessionImportParser.Format.JSONL),
        )
        assertEquals(SessionImportParser.Rejection.MALFORMED, rejected.reason)
        assertTrue(rejected.detail.contains("line 1"))
    }

    @Test
    fun jsonlIgnoresBlankLinesAndExtraFields() {
        val text = "\n{\"role\":\"user\",\"text\":\"q\",\"meta\":{\"n\":1}}\n\n"

        val parsed = ok(SessionImportParser.parse(text, SessionImportParser.Format.JSONL))

        assertEquals(1, parsed.messages.size)
    }

    @Test
    fun jsonlAcceptsUppercaseRole() {
        val parsed = ok(
            SessionImportParser.parse("""{"role":"USER","text":"q"}""", SessionImportParser.Format.JSONL),
        )
        assertEquals(Role.USER, parsed.messages[0].role)
    }

    @Test
    fun jsonlRejectsTooManyMessages() {
        val builder = StringBuilder()
        for (index in 0..SessionImportParser.MAX_MESSAGES) {
            builder.append("""{"role":"user","text":"m""").append(index).append("\"}\n")
        }

        val rejected = rejected(
            SessionImportParser.parse(builder.toString(), SessionImportParser.Format.JSONL),
        )

        assertEquals(SessionImportParser.Rejection.TOO_MANY_MESSAGES, rejected.reason)
        assertTrue(rejected.detail.contains("cap=") || rejected.detail.contains("count>"))
    }

    @Test
    fun jsonlRejectsOverlongMessage() {
        val body = "x".repeat(SessionImportParser.MAX_MESSAGE_CHARS + 1)
        val rejected = rejected(
            SessionImportParser.parse("""{"role":"user","text":"$body"}""", SessionImportParser.Format.JSONL),
        )

        assertEquals(SessionImportParser.Rejection.MESSAGE_TOO_LONG, rejected.reason)
        assertTrue(rejected.detail.contains("chars="))
    }

    /**
     * **单条巨型消息**（W6 追加口径：单条上限 200 000 → 4 Mi 字符）。
     *
     * 1.5M 字符远超旧上限、又远低于新上限 —— 它同时证明「上限真的放宽了」与
     * 「解析器不做自动切分」（1 条进 = 1 条出）。990k token 的干草堆就是这个形态。
     */
    @Test
    fun jsonlAcceptsSingleGiantMessage() {
        val body = "haystack ".repeat(150_000)
        assertTrue(body.length > 1_000_000)

        val parsed = ok(
            SessionImportParser.parse("""{"role":"user","text":"$body"}""", SessionImportParser.Format.JSONL),
        )

        assertEquals(1, parsed.messages.size)
        assertEquals(body.length, parsed.messages[0].text.length)
    }

    /**
     * **多条中等消息**（同一通道的另一种形态）。
     *
     * 与上一条成对存在：两种形态都必须能进，否则「按 20 万拆成 20 条」那套脚本写出来的
     * 题面会在某一边被拒，而用户看不出是哪条规则拒的。
     */
    @Test
    fun jsonlAcceptsManyMediumMessages() {
        val builder = StringBuilder()
        for (index in 0 until 500) {
            builder.append("""{"role":""")
                .append(if (index % 2 == 0) "\"user\"" else "\"assistant\"")
                .append(",\"text\":\"")
                .append("m".repeat(1_000))
                .append("\"}\n")
        }

        val parsed = ok(
            SessionImportParser.parse(builder.toString(), SessionImportParser.Format.JSONL),
        )

        assertEquals(500, parsed.messages.size)
        assertEquals(0, parsed.droppedToolRoles)
        assertEquals(Role.USER, parsed.messages[0].role)
        assertEquals(Role.MODEL, parsed.messages[1].role)
    }

    @Test
    fun parseBytesRejectsOverFileCap() {
        val bytes = ByteArray(SessionImportParser.MAX_BYTES + 1)
        val rejected = rejected(SessionImportParser.parse(bytes, SessionImportParser.Format.JSONL))

        assertEquals(SessionImportParser.Rejection.TOO_LARGE, rejected.reason)
        assertTrue(rejected.detail.contains("cap="))
    }

    @Test
    fun markdownParsesSections() {
        val text = """
            # 1M haystack probe
            some preamble that is not a message

            ## user
            line one
            line two

            ## assistant
            answer
        """.trimIndent()

        val parsed = ok(SessionImportParser.parse(text, SessionImportParser.Format.MARKDOWN))

        assertEquals(2, parsed.messages.size)
        assertEquals(Role.USER, parsed.messages[0].role)
        assertEquals("line one\nline two", parsed.messages[0].text)
        assertEquals(Role.MODEL, parsed.messages[1].role)
        assertEquals("answer", parsed.messages[1].text)
    }

    @Test
    fun markdownDropsToolSectionAndCounts() {
        val text = """
            ## user
            q
            ## tool
            {"ok":true}
            ## assistant
            a
        """.trimIndent()

        val parsed = ok(SessionImportParser.parse(text, SessionImportParser.Format.MARKDOWN))

        assertEquals(2, parsed.messages.size)
        assertEquals(1, parsed.droppedToolRoles)
        assertEquals("a", parsed.messages[1].text)
    }

    @Test
    fun markdownIgnoresNonH2HeadingInsideBody() {
        // `###` 是正文里的三级标题，不是分段边界：把它当分段会把一条消息劈成两半。
        val text = """
            ## user
            intro
            ### detail
            tail
        """.trimIndent()

        val parsed = ok(SessionImportParser.parse(text, SessionImportParser.Format.MARKDOWN))

        assertEquals(1, parsed.messages.size)
        assertEquals("intro\n### detail\ntail", parsed.messages[0].text)
    }

    @Test
    fun emptyInputIsRejected() {
        val rejected = rejected(SessionImportParser.parse("", SessionImportParser.Format.JSONL))
        assertEquals(SessionImportParser.Rejection.EMPTY, rejected.reason)
    }

    @Test
    fun onlyToolRowsIsRejectedAsEmpty() {
        val text = """
            {"role":"tool","text":"a"}
            {"role":"tool","text":"b"}
        """.trimIndent()

        val rejected = rejected(SessionImportParser.parse(text, SessionImportParser.Format.JSONL))

        assertEquals(SessionImportParser.Rejection.EMPTY, rejected.reason)
        assertTrue(rejected.detail.contains("dropped tool roles: 2"))
    }

    @Test
    fun attachmentsAreNeverImported() {
        val parsed = ok(
            SessionImportParser.parse("""{"role":"user","text":"q"}""", SessionImportParser.Format.JSONL),
        )
        assertTrue(parsed.messages[0].attachments.isEmpty())
    }

    /**
     * 三个上限的**数值本身**也是判据（W6 追加口径）。
     *
     * 理由：上限是「题面能不能装进来」的唯一开关，而它只以常量的形式存在 ——
     * 没有断言的话，下一次有人「顺手调小一点」不会让任何用例变红，
     * 只会让 990k 干草堆在真机上被静默拒绝（或被拆成 20 条，形态已变）。
     */
    @Test
    fun limitsAreTheAgreedNumbers() {
        assertEquals(4 * 1024 * 1024, SessionImportParser.MAX_MESSAGE_CHARS)
        assertEquals(8 * 1024 * 1024, SessionImportParser.MAX_BYTES)
        assertEquals(5_000, SessionImportParser.MAX_MESSAGES)
    }

    @Test
    fun detectFormatByExtension() {
        assertEquals(SessionImportParser.Format.MARKDOWN, SessionImportParser.detectFormat("a.md"))
        assertEquals(SessionImportParser.Format.MARKDOWN, SessionImportParser.detectFormat("A.MARKDOWN"))
        assertEquals(SessionImportParser.Format.JSONL, SessionImportParser.detectFormat("a.jsonl"))
        // 未知扩展名回落主格式：嗅探会把「首行不是 JSON」的合法文件判成 markdown。
        assertEquals(SessionImportParser.Format.JSONL, SessionImportParser.detectFormat("a.bin"))
        assertEquals(SessionImportParser.Format.JSONL, SessionImportParser.detectFormat(null))
    }

    // ------------------------------------------------------------ W9-00 Q2 / Q3

    @Test
    fun parseBytesStripsUtf8BomBeforeJsonl() {
        // Q2 夹具 1：BOM + 合法 JSONL。旧实现 bytes.toString(UTF_8) 把 U+FEFF 留在首行 ⇒ 整份 MALFORMED。
        val bytes = "\uFEFF{\"role\":\"user\",\"text\":\"q\"}\n".toByteArray(Charsets.UTF_8)
        val parsed = ok(SessionImportParser.parse(bytes, SessionImportParser.Format.JSONL))
        assertEquals(1, parsed.messages.size)
        assertEquals("q", parsed.messages[0].text)
    }

    @Test
    fun parseTextStillAcceptsBomPrefixedString() {
        // Q2 夹具 2：文本入口同源剥离（BOM 不只来自字节解码）。
        val parsed = ok(
            SessionImportParser.parse(
                "\uFEFF{\"role\":\"assistant\",\"text\":\"a\"}",
                SessionImportParser.Format.JSONL,
            ),
        )
        assertEquals(Role.MODEL, parsed.messages[0].role)
        assertEquals("a", parsed.messages[0].text)
    }

    @Test
    fun blankBodyAfterCapDoesNotTripTooManyMessages() {
        // Q3：5000 条之后再来一条空正文 ⇒ 不得返回 TOO_MANY_MESSAGES（现役顺序必红）。
        val builder = StringBuilder()
        for (index in 0 until SessionImportParser.MAX_MESSAGES) {
            builder.append("""{"role":"user","text":"m""").append(index).append("\"}\n")
        }
        builder.append("{\"role\":\"user\",\"text\":\"   \"}\n")
        val parsed = ok(SessionImportParser.parse(builder.toString(), SessionImportParser.Format.JSONL))
        assertEquals(SessionImportParser.MAX_MESSAGES, parsed.messages.size)
    }

    @Test
    fun blankBodyLinesAreCountedNotSilent() {
        // W16-18 定谳形态（外审 preaudit 根因候选 #1）：夹具若用 `content` 字段名（而非
        // `text`），299 行会静默跳过且 dropped=0 —— 现在必须以 droppedBlank 上报，数出来的
        // 静默才不是静默。字段名不认 content 属**当前口径**，用例把它钉成显式预期，
        // 防止下波改字段映射时口径漂移。
        val jsonl = "{\"role\":\"user\",\"text\":\"visible\"}\n" +
            "{\"role\":\"user\",\"content\":\"wrong field name\"}\n" +
            "{\"role\":\"assistant\",\"content\":\"also wrong\"}\n"
        val parsed = ok(SessionImportParser.parse(jsonl, SessionImportParser.Format.JSONL))
        assertEquals(1, parsed.messages.size)
        assertEquals(0, parsed.droppedToolRoles)
        assertEquals(2, parsed.droppedBlank)
    }

    @Test
    fun blankBodyIsStillNotMaterializedAndCapOrderUnchanged() {
        // 空正文行跳过且不计条数（Q3 顺序约束保持）：上限内 1 条可见 + 1 条空行
        // ⇒ 结果 1 条、droppedBlank=1，绝不抛 TOO_MANY_MESSAGES。
        val jsonl = "{\"role\":\"user\",\"text\":\"only one\"}\n" +
            "{\"role\":\"user\",\"text\":\"   \"}\n"
        val parsed = ok(SessionImportParser.parse(jsonl, SessionImportParser.Format.JSONL))
        assertEquals(1, parsed.messages.size)
        assertEquals(1, parsed.droppedBlank)
    }

    @Test
    fun markdownBlankSectionIsCountedNotSilent() {
        // markdown 备格式同口径：空段（标题后无正文）计数上报。
        val md = "## user\n\n## assistant\nreal content\n"
        val parsed = ok(SessionImportParser.parse(md, SessionImportParser.Format.MARKDOWN))
        assertEquals(1, parsed.messages.size)
        assertEquals(1, parsed.droppedBlank)
    }
}
