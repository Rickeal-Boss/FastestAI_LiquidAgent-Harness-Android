package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.model.Attachment
import com.rickeal.liquidharness.core.net.BoundedRead
import java.io.ByteArrayInputStream
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * W89（外审 P1/P2）：附件导入的读取面上限。
 *
 * `AttachmentImporter` 依赖 Android `ContentResolver`，JVM 单测造不出来（本仓无
 * Robolectric）—— 有界读的**行为**由 `core-net` 的 `BoundedReadTest` 钉住；本类
 * 只钉「上限策略」这条纯逻辑不变量：源图读取上限必须封顶、且必须显著大于重编码
 * 后的输出上限（否则正常照片会被误拒）。
 */
class AttachmentImporterTest {

    @Test
    fun sourceCapIsBoundedButLargerThanEncodedCap() {
        // 输出侧：重编码后 JPEG 上限 1.5MB。
        val encodedCap = Attachment.MAX_IMAGE_BYTES
        // 输入侧：源图读取上限 32MB —— 有界（防 OOM）但足够任何正常照片。
        val sourceCap = AttachmentImporter.MAX_SOURCE_BYTES

        assertTrue(sourceCap > encodedCap,
            "源图上限必须大于编码后上限，否则正常照片被误拒")
        assertEquals(32 * 1024 * 1024, sourceCap)
        assertTrue(sourceCap <= 64 * 1024 * 1024,
            "源图上限必须有界（≤64MB），不得退化成无界读")
    }

    @Test
    fun typicalPhotoPassesSourceCapButHugeFileIsTruncated() {
        val sourceCap = AttachmentImporter.MAX_SOURCE_BYTES

        // 4000×3000 JPEG 约 3MB：远低于源上限 ⇒ 不截断（正常路径）。
        val typicalPhoto = ByteArray(3 * 1024 * 1024) { 0x42 }
        val ok = BoundedRead.bytes(ByteArrayInputStream(typicalPhoto), sourceCap)
        assertFalse(ok.truncated, "3MB 正常照片不得被判超限")
        assertEquals(typicalPhoto.size, ok.size)

        // 超过源上限（32MB + 1B）⇒ 截断 ⇒ 调用方 fail-closed 拒绝。
        val tooBig = ByteArray(sourceCap + 1) { 0x43 }
        val rejected = BoundedRead.bytes(ByteArrayInputStream(tooBig), sourceCap)
        assertTrue(rejected.truncated, "超过源上限必须被截断")
        assertEquals(sourceCap, rejected.size, "截断后可见区恒 = 上限")
    }

    /**
     * W196（F-C1）：图片附件按 EXIF 方向摆正（源码钉）。
     *
     * 竖拍照片以 orientation=6 存储；`BitmapFactory` 不应用 EXIF，重编码又丢 EXIF ⇒ 此前竖图横着
     * 发给模型、缩略图也是横的。壁纸路径 W143 已修（`WallpaperDecoderTest` 钉住解析与几何变换的
     * 纯函数），附件路径漏了。`AttachmentImporter` 依赖 Android `BitmapFactory`，JVM 只能钉接线。
     * 必红变异：删掉 `applyOrientation(...)` 一行 ⇒ 本用例红。
     */
    @Test
    fun importImageAppliesExifOrientation() {
        val source = sequenceOf("AttachmentImporter.kt", "src/main/java/com/rickeal/liquidharness/core/data/AttachmentImporter.kt")
            .map { File(it) }.firstOrNull { it.isFile }?.readText()
            ?: throw AssertionError("AttachmentImporter.kt 不可达（源码钉不得静默跳过）")
        val start = source.indexOf("suspend fun importImage(")
        assertTrue(start >= 0, "找不到 importImage")
        val body = source.substring(start, source.indexOf("suspend fun importText(").takeIf { it > start } ?: source.length)
        assertTrue(body.contains("WallpaperDecoder.applyOrientation(decoded, WallpaperDecoder.parseJpegExifOrientation(bytes))"),
            "解码后必须按 EXIF 方向旋转（方向取自同一份源字节）")
    }

    /**
     * W199：附件缩略图缓存目录只增不减（每次 image 导入落一张 img-*.jpg，永不清理）。
     * 超过 [AttachmentImporter.MAX_CACHE_FILES] 后，写入前按 lastModified 升序删最旧。
     * 必红变异：删掉 `pruneCache(dir)` 调用 / 把 excess 算成 0（不删）⇒ 本用例红。
     */
    @Test
    fun cacheDirectoryIsPrunedToTheCap() {
        val dir = java.nio.file.Files.createTempDirectory("attach-cache").toFile()
        try {
            repeat(AttachmentImporter.MAX_CACHE_FILES + 5) { i ->
                val f = File(dir, "img-$i.jpg")
                f.writeBytes(ByteArray(1))
                f.setLastModified(1_000_000L + i)
            }
            AttachmentImporter.pruneCache(dir)
            val left = dir.listFiles()?.sortedBy { it.lastModified() } ?: emptyList()
            assertEquals(AttachmentImporter.MAX_CACHE_FILES - 1, left.size,
                "写前清理后应留出 1 个位置（= MAX - 1）")
            assertTrue(left.none { it.name == "img-0.jpg" }, "最旧的必须被删")
            assertTrue(left.any { it.name == "img-${AttachmentImporter.MAX_CACHE_FILES + 4}.jpg" }, "最新的必须保留")
        } finally {
            dir.deleteRecursively()
        }
    }

    /** W199：cacheCopy 必须真的调用 pruneCache（源码钉，防实测用例与接线脱节）。 */
    @Test
    fun cacheCopyCallsThePrune() {
        val source = sequenceOf(
            "AttachmentImporter.kt",
            "src/main/java/com/rickeal/liquidharness/core/data/AttachmentImporter.kt",
            "../core-data/src/main/java/com/rickeal/liquidharness/core/data/AttachmentImporter.kt",
        ).map { File(it) }.firstOrNull { it.isFile }?.readText()
            ?: throw AssertionError("AttachmentImporter.kt 不可达（源码钉不得静默跳过）")
        val start = source.indexOf("private fun cacheCopy(")
        assertTrue(start >= 0, "找不到 cacheCopy")
        val body = source.substring(start, source.indexOf("private fun measure(", start).takeIf { it > start } ?: source.length)
        assertTrue(body.contains("pruneCache(dir)"), "cacheCopy 写入前必须调 pruneCache（否则缓存无上限）")
    }

    /**
     * W200（外审 P3-4）：pruneCache 只统计本目录自己的产物 `img-*.jpg` —— 混入的子目录 /
     * 无关文件不计进 excess，也不会被误删（无过滤时 excess 按总数算，稳态可继续增长）。
     * 必红变异：把 `listFiles { … }` 的过滤谓词去掉（退回 `listFiles()`）⇒ 本用例红。
     */
    @Test
    fun pruneCountsOnlyItsOwnImageFiles() {
        val dir = java.nio.file.Files.createTempDirectory("attach-cache-mixed").toFile()
        try {
            // 64 张自己的产物（达到上限）+ 10 个无关文件 + 1 个子目录。
            repeat(AttachmentImporter.MAX_CACHE_FILES) { i ->
                val f = File(dir, "img-$i.jpg")
                f.writeBytes(ByteArray(1))
                f.setLastModified(1_000_000L + i)
            }
            repeat(10) { i ->
                val f = File(dir, "other-$i.txt")
                f.writeBytes(ByteArray(1))
                f.setLastModified(2_000_000L + i) // 比 img 都新：无过滤时会被当「最新」保留、img 多删
            }
            File(dir, "subdir").mkdirs()

            AttachmentImporter.pruneCache(dir)

            val left = dir.listFiles()?.map { it.name } ?: emptyList()
            assertEquals(AttachmentImporter.MAX_CACHE_FILES - 1,
                left.count { it.startsWith("img-") && it.endsWith(".jpg") },
            "自己的产物按上限清理")
            repeat(10) { i ->
                assertTrue("other-$i.txt" in left, "无关文件不得被误删")
            }
            assertTrue("subdir" in left, "子目录不得被误删")
        } finally {
            dir.deleteRecursively()
        }
    }

    /**
     * W201（外审 P3-3 残余）：lastModified 并列时按文件名稳定次序 —— 淘汰对象必须可复现。
     * 直接对**显式打乱**的输入行使 [AttachmentImporter.pruneOrder]：NTFS 目录枚举序恰好
     * 等于名字序，经 `listFiles` 走 pruneCache 时「有无次键」不可区分（变异不红），
     * 纯函数入口才能全平台确定性判红。必红变异：pruneOrder 去掉 `{ it.name }` 次键 ⇒ 红。
     */
    @Test
    fun pruneCacheBreaksLastModifiedTiesByName() {
        val dir = java.nio.file.Files.createTempDirectory("attach-cache-tie").toFile()
        try {
            val sameMillis = 1_777_000_000L
            val files = (0 until AttachmentImporter.MAX_CACHE_FILES).map { i ->
                File(dir, "img-%02d.jpg".format(i)).apply {
                    writeBytes(ByteArray(1))
                    setLastModified(sameMillis) // 全部同一毫秒：构造并列
                }
            }
            // reversed()：输入序与名字序完全相反 —— 无次键时第一元素是 img-63，必红。
            val ordered = AttachmentImporter.pruneOrder(files.reversed())
            assertEquals("img-00.jpg", ordered.first().name, "并列时按文件名升序：img-00 必须排最前（先被淘汰）")
            assertEquals(AttachmentImporter.MAX_CACHE_FILES, ordered.size)
            // 正控：目录路径端到端仍淘汰 img-00（与 pruneOrder 同一次序）。
            AttachmentImporter.pruneCache(dir)
            val left = dir.listFiles()?.map { it.name } ?: emptyList()
            assertEquals(AttachmentImporter.MAX_CACHE_FILES - 1, left.size)
            assertTrue("img-00.jpg" !in left, "端到端：img-00 必须先删")
            assertTrue(
                "img-%02d.jpg".format(AttachmentImporter.MAX_CACHE_FILES - 1) in left,
                "文件名最大的必须保留",
            )
        } finally {
            dir.deleteRecursively()
        }
    }
}
