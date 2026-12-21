package com.rickeal.liquidharness.feature.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 系统分享的纯决策单测（JVM，不碰 Android）。
 *
 * 钉四件会**静默出错**的事：
 *  1. MIME 分档（md / html / 其余文本 / 未知）—— 报错 MIME 只是少个预览，但把二进制报成
 *     文本会让接收方按文本解码；
 *  2. 未知扩展名**不猜**，一律 `application/octet-stream`；
 *  3. 授权面（`grantRead` + `clipData`）恒为 `true` —— Android 10+ 少了 ClipData，
 *     「从 ClipData 取 URI」的接收方会读到空内容，界面上完全看不出来；
 *  4. 大小写不敏感 + 路径穿越形态的文件名不越权（`substringAfterLast` 语义）。
 *
 * `Intent` 构造不在覆盖范围内（不是纯的），由真机分享一跳核验。
 */
class SandboxShareTest {

    @Test
    fun markdownExtensionsMapToTextMarkdown() {
        assertEquals("text/markdown", sandboxMime("plan.md"))
        assertEquals("text/markdown", sandboxMime("plan.markdown"))
    }

    @Test
    fun htmlExtensionsMapToTextHtml() {
        assertEquals("text/html", sandboxMime("index.html"))
        assertEquals("text/html", sandboxMime("index.htm"))
    }

    @Test
    fun plainTextWhitelistMapsToTextPlain() {
        assertEquals("text/plain", sandboxMime("notes.txt"))
        assertEquals("text/plain", sandboxMime("data.json"))
        assertEquals("text/plain", sandboxMime("Main.kt"))
        assertEquals("text/plain", sandboxMime("run.log"))
        assertEquals("text/plain", sandboxMime("conf.properties"))
    }

    @Test
    fun unknownExtensionsFallBackToOctetStream() {
        assertEquals("application/octet-stream", sandboxMime("archive.bin"))
        assertEquals("application/octet-stream", sandboxMime("app.apk"))
        // 无扩展名：`substringAfterLast('.', "")` 给空串，不猜成文本。
        assertEquals("application/octet-stream", sandboxMime("noextension"))
    }

    @Test
    fun extensionMatchingIsCaseInsensitive() {
        assertEquals(sandboxMime("plan.md"), sandboxMime("PLAN.MD"))
        assertEquals(sandboxMime("index.html"), sandboxMime("INDEX.HTML"))
        assertEquals("text/markdown", sandboxMime("PLAN.MD"))
        assertEquals("text/html", sandboxMime("INDEX.HTML"))
    }

    @Test
    fun specAlwaysGrantsReadAndCarriesClipData() {
        val spec = sandboxShareSpec("plan.md")
        assertTrue(spec.grantRead)
        assertTrue(spec.clipData)
        assertEquals("text/markdown", spec.mime)
        // 二进制同样要授权面：不可预览不等于不可导出。
        val binary = sandboxShareSpec("archive.bin")
        assertTrue(binary.grantRead)
        assertTrue(binary.clipData)
        assertEquals("application/octet-stream", binary.mime)
    }

    @Test
    fun textWhitelistSharesOneSourceWithPreview() {
        // 同口径守卫：白名单每一项都必须「可预览」且「分享报文本 MIME」（md / html 报各自精确
        // MIME，其余报 text/plain）—— 从白名单删任一项，下面两条断言必红。
        TEXT_EXTENSIONS.forEach { ext ->
            val name = "f.$ext"
            assertTrue(".$ext 应可预览", isPreviewable(SandboxEntry(name, false, 0L, 0L)))
            assertTrue(".$ext 分享应报文本 MIME", sandboxMime(name).startsWith("text/"))
        }
        assertTrue(TEXT_EXTENSIONS.size >= 22)
        // 白名单外的扩展名不得被顺带报成文本（同口径的另一半）。
        listOf("png", "zip", "apk", "bin", "exe").forEach { ext ->
            assertFalse(".$ext 不应可预览", isPreviewable(SandboxEntry("f.$ext", false, 0L, 0L)))
            assertEquals("application/octet-stream", sandboxMime("f.$ext"))
        }
    }

    @Test
    fun traversalShapedNamesDoNotEscapeExtensionSemantics() {
        // 最后一个 '.' 之后为空 ⇒ 没有扩展名（`..` / `a/b.md/..` 都是）。
        assertEquals("application/octet-stream", sandboxMime(".."))
        assertEquals("application/octet-stream", sandboxMime("a/b.md/.."))
        // 路径分隔符不参与判定：只看最后一个 '.' 之后那一段，不因目录名带 `.md` 而误判。
        assertEquals("text/markdown", sandboxMime("a/b.md"))
        assertEquals("text/html", sandboxMime("a/b.HTML"))
        assertEquals("application/octet-stream", sandboxMime("a.md/b"))
    }
}