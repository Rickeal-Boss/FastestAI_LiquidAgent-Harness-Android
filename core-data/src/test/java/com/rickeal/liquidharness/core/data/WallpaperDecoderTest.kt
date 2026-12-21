package com.rickeal.liquidharness.core.data

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * W135（探路件需求①）：自定义壁纸解码的纯逻辑判据。
 *
 * `WallpaperDecoder.decode` 依赖 Android `ContentResolver` / `BitmapFactory`（本仓无
 * Robolectric），端到端由真机行使；本类钉「降采样策略」与「源图封顶」两条纯逻辑不变量
 * —— 它们错了会表现为 OOM 或糊化，没有编译错误。
 *
 * W136 P3（外审变异实测盲区 m19/m20）：现场变异「接受被截断的 >32MB 源」与「解码异常
 * 改 throw」均判绿 —— 两条 fail-soft 护栏此前无判据。行为级不可 JVM 直测 ⇒ 源码形态钉
 * （同 [WallpaperWiringTest] 口径）：删护栏 / 改抛异常必红。
 */
class WallpaperDecoderTest {

    private fun readSource(vararg candidates: String): String {
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "源码不可达（已试 ${candidates.toList()}）—— 本钉子不得静默跳过")
        return source!!
    }

    @Test
    fun sampleSizeHalvesUntilLongestEdgeFitsScreen() {
        // 4000×3000 @1080 屏：4000/2=2000>1080 ⇒ sample=2；4000/4=1000≤1080 ⇒ 4。
        assertEquals(4, WallpaperDecoder.sampleSize(4000, 3000, 1080))
        // 已不大于屏幕最长边：不降采样。
        assertEquals(1, WallpaperDecoder.sampleSize(1000, 800, 1080))
        // 3000×2000 @1080：3000/2=1500>1080 ⇒ 4。
        assertEquals(4, WallpaperDecoder.sampleSize(3000, 2000, 1080))
        // 退化 maxEdge ≤0 兜 1：至少 sample=1，不除零/不死循环。
        assertEquals(1, WallpaperDecoder.sampleSize(100, 100, 0))
        // 不变量：结果恒为 2 的幂，且降采样后最长边 ≤ maxEdge（若原图已更小则保持 1）。
        for ((w, h) in listOf(4000 to 3000, 1080 to 2400, 8000 to 6000, 1920 to 1080, 400 to 300)) {
            val s = WallpaperDecoder.sampleSize(w, h, 1080)
            assertTrue(s >= 1 && (s and (s - 1)) == 0, "sample 必须是 2 的幂（$w×$h ⇒ $s）")
            assertTrue(maxOf(w, h) / s <= 1080, "降采样后最长边必须 ≤ 屏幕最长边（$w×$h ⇒ $s）")
        }
    }

    @Test
    fun sourceCapMatchesAttachmentGuard() {
        // 与 AttachmentImporter 同一条 32MB 封顶（不另立第二套口径）。
        assertEquals(AttachmentImporter.MAX_SOURCE_BYTES, WallpaperDecoder.MAX_SOURCE_BYTES)
        assertTrue(WallpaperDecoder.MAX_SOURCE_BYTES <= 64 * 1024 * 1024, "源图读取上限必须有界")
    }

    @Test
    fun decodeFailSoftBranchesArePinnedInSource() {
        val source = readSource(
            "src/main/java/com/rickeal/liquidharness/core/data/WallpaperDecoder.kt",
            "../core-data/src/main/java/com/rickeal/liquidharness/core/data/WallpaperDecoder.kt",
        )
        // 护栏 1：源流打不开 ⇒ null（不是抛异常；W143 起统一走 fail() 带原因落 log）。
        assertTrue(
            source.contains("?: return@withContext fail("),
            "源流不可读必须 fail-soft 返回 null（并落原因 log）",
        )
        // 护栏 2（m19 / W143 单 fd 口径）：>32MB 源经 fd statSize 预检拒绝（fail-closed）。
        assertTrue(
            source.contains("return@withContext fail(\"source>32MB\")"),
            "超 32MB 源必须 fail-closed 返回 null（变异「接受超大源」必红）",
        )
        assertTrue(
            source.contains("statSize > MAX_SOURCE_BYTES"),
            "大小预检必须读 fd statSize 与 32MB 上限比对（删预检必红）",
        )
        // 护栏 3：空源 / 非图 ⇒ bounds 量尺为 0 ⇒ null。
        assertTrue(
            source.contains("if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {"),
            "空源/非图必须返回 null（量尺护栏）",
        )
        // 护栏 4（m20）：其余异常统一 catch → fail log（fail-soft）；CancellationException 单独放行。
        assertTrue(
            source.contains("t.javaClass.simpleName"),
            "解码异常必须 catch → fail 落原因（静默吞掉必红）",
        )
        assertTrue(
            source.contains("catch (c: CancellationException) {") && source.contains("throw c"),
            "取消必须透传（不能被 fail-soft 吞掉）",
        )
        // W136 P3：死常量 FALLBACK_MAX_EDGE_PX 已删 —— 不许复活（无调用点的常量是假 API）。
        assertTrue(
            !source.contains("FALLBACK_MAX_EDGE_PX"),
            "FALLBACK_MAX_EDGE_PX 死常量已删，不得复活",
        )
    }

    // ---- W143 EXIF 判据（ⓒ-2 销账）：JPEG 头字节构造 ----

    private fun be16(v: Int) = byteArrayOf(((v shr 8) and 0xFF).toByte(), (v and 0xFF).toByte())
    private fun le16(v: Int) = byteArrayOf((v and 0xFF).toByte(), ((v shr 8) and 0xFF).toByte())
    private fun be32(v: Int) = byteArrayOf(
        ((v shr 24) and 0xFF).toByte(), ((v shr 16) and 0xFF).toByte(),
        ((v shr 8) and 0xFF).toByte(), (v and 0xFF).toByte(),
    )
    private fun le32(v: Int) = byteArrayOf(
        (v and 0xFF).toByte(), ((v shr 8) and 0xFF).toByte(),
        ((v shr 16) and 0xFF).toByte(), ((v shr 24) and 0xFF).toByte(),
    )

    /** 最小 JPEG：SOI + APP1(Exif + TIFF IFD0 单 entry orientation) + SOS。 */
    private fun jpegWithExif(orientation: Int, bigEndian: Boolean = false): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        out.write(0xFF); out.write(0xD8) // SOI
        val tiff = java.io.ByteArrayOutputStream()
        tiff.write(if (bigEndian) 0x4D else 0x49); tiff.write(if (bigEndian) 0x4D else 0x49)
        val w16 = { v: Int -> if (bigEndian) be16(v) else le16(v) }
        val w32 = { v: Int -> if (bigEndian) be32(v) else le32(v) }
        tiff.write(w16(0x2A)); tiff.write(w32(8)) // magic + IFD0 offset
        tiff.write(w16(1)) // 1 entry
        tiff.write(w16(0x0112)); tiff.write(w16(3)); tiff.write(w32(1)) // tag/type/count
        tiff.write(w16(orientation)); tiff.write(0); tiff.write(0) // SHORT 内联值
        tiff.write(w32(0)) // next IFD
        val t = tiff.toByteArray()
        out.write(0xFF); out.write(0xE1) // APP1
        out.write(be16(t.size + 8))
        out.write(byteArrayOf(0x45, 0x78, 0x69, 0x66, 0, 0)) // "Exif\0\0"
        out.write(t)
        out.write(0xFF); out.write(0xDA) // SOS
        return out.toByteArray()
    }

    /** W143：EXIF 方向解析（ⓒ-2 销账）—— 竖拍 orientation=6 必须读出 6（大小端各测）。 */
    @Test
    fun exifOrientationIsParsedFromJpegHead() {
        assertEquals(6, WallpaperDecoder.parseJpegExifOrientation(jpegWithExif(6)))
        assertEquals(6, WallpaperDecoder.parseJpegExifOrientation(jpegWithExif(6, bigEndian = true)))
        assertEquals(8, WallpaperDecoder.parseJpegExifOrientation(jpegWithExif(8)))
        assertEquals(1, WallpaperDecoder.parseJpegExifOrientation(jpegWithExif(1)))
    }

    /** W143 负控：非 JPEG / 无 EXIF / 越界值 / 段截断 一律 1（不旋转，保守放弃）。 */
    @Test
    fun exifOrientationFallsBackToOneOnMalformedInput() {
        // PNG 头（非 JPEG）。
        assertEquals(1, WallpaperDecoder.parseJpegExifOrientation(
            byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)))
        // JPEG 但 EXIF 段在 SOS 之后（解析器在 SOS 处停）。
        val noExif = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xDA.toByte())
        assertEquals(1, WallpaperDecoder.parseJpegExifOrientation(noExif))
        // 越界 orientation（9..）回落 1。
        assertEquals(1, WallpaperDecoder.parseJpegExifOrientation(jpegWithExif(9)))
        // APP1 段声明长于头部字节（截断）⇒ 保守放弃。
        assertEquals(1, WallpaperDecoder.parseJpegExifOrientation(jpegWithExif(6).copyOf(24)))
        // W145：IFD0 offset 越界（正向溢出 / 负向）必须保守返回 1，不得抛异常打断解码。
        for (badOffset in intArrayOf(0x7FFFFFF0, -1, 0x7FFF, 4, 0)) {
            val bytes = jpegWithExif(6).copyOf()
            // TIFF 起点 = SOI(2) + APP1 marker(2) + len(2) + "Exif\0\0"(6) = 12；offset 字段在 TIFF+4。
            val off = 12 + 4
            bytes[off] = (badOffset and 0xFF).toByte()
            bytes[off + 1] = ((badOffset shr 8) and 0xFF).toByte()
            bytes[off + 2] = ((badOffset shr 16) and 0xFF).toByte()
            bytes[off + 3] = ((badOffset shr 24) and 0xFF).toByte()
            assertEquals(1, WallpaperDecoder.parseJpegExifOrientation(bytes), "越界 IFD offset=$badOffset 必须回落 1")
        }
    }

    /** W145：EXIF 1..8 变换规格纯函数（JVM 可测，钉住 applyOrientation 的几何语义）。 */
    @Test
    fun orientationTransformCoversAllEightValues() {
        assertEquals(WallpaperDecoder.OrientationTransform(0, 1f, 1f), WallpaperDecoder.orientationTransform(1))
        assertEquals(WallpaperDecoder.OrientationTransform(0, -1f, 1f), WallpaperDecoder.orientationTransform(2))
        assertEquals(WallpaperDecoder.OrientationTransform(180, 1f, 1f), WallpaperDecoder.orientationTransform(3))
        assertEquals(WallpaperDecoder.OrientationTransform(0, 1f, -1f), WallpaperDecoder.orientationTransform(4))
        assertEquals(WallpaperDecoder.OrientationTransform(90, -1f, 1f), WallpaperDecoder.orientationTransform(5))
        assertEquals(WallpaperDecoder.OrientationTransform(90, 1f, 1f), WallpaperDecoder.orientationTransform(6))
        assertEquals(WallpaperDecoder.OrientationTransform(90, 1f, -1f), WallpaperDecoder.orientationTransform(7))
        assertEquals(WallpaperDecoder.OrientationTransform(270, 1f, 1f), WallpaperDecoder.orientationTransform(8))
        // 越界（0 / 9）恒等。
        assertEquals(WallpaperDecoder.OrientationTransform(0, 1f, 1f), WallpaperDecoder.orientationTransform(0))
        assertEquals(WallpaperDecoder.OrientationTransform(0, 1f, 1f), WallpaperDecoder.orientationTransform(9))
        // 源码钉：applyOrientation 必须消费规格 + 按旋转/镜像装配（不得退回逐档 when 旁路）。
        val source = readSource(
            "src/main/java/com/rickeal/liquidharness/core/data/WallpaperDecoder.kt",
            "../core-data/src/main/java/com/rickeal/liquidharness/core/data/WallpaperDecoder.kt",
        )
        val apply = source.indexOf("internal fun applyOrientation(")
        assertTrue(apply > 0, "applyOrientation 必须存在")
        val nextFn = source.indexOf("private fun", apply + 10)
        val body = source.substring(apply, if (nextFn > apply) nextFn else source.length)
        assertTrue(body.contains("orientationTransform(orientation)"), "applyOrientation 必须消费纯变换规格")
        val rotIdx = body.indexOf("matrix.setRotate(transform.rotateDegrees.toFloat())")
        val scaleIdx = body.indexOf("matrix.postScale(transform.scaleX, transform.scaleY)")
        assertTrue(
            rotIdx > 0 && scaleIdx > rotIdx,
            "必须先 setRotate 再 postScale（错序 = 5/7 档镜像轴反；只查子串不查先后必漏）",
        )
        assertTrue(
            body.indexOf("Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)") > scaleIdx,
            "矩阵必须实际用于 createBitmap（装配不消费 = 旋转无效）",
        )
    }

    /** W143 源码钉：decode 必须接 EXIF 探测 + 方向旋转（删任一环节必红）。 */
    @Test
    fun exifRotationIsWiredIntoDecode() {
        val source = readSource(
            "src/main/java/com/rickeal/liquidharness/core/data/WallpaperDecoder.kt",
            "../core-data/src/main/java/com/rickeal/liquidharness/core/data/WallpaperDecoder.kt",
        )
        assertTrue(source.contains("parseJpegExifOrientation(head)"), "decode 必须用头部字节解析 EXIF 方向")
        assertTrue(source.contains("applyOrientation(decoded, orientation)"), "解码结果必须按方向旋转")
        assertTrue(source.contains("EXIF_PROBE_BYTES"), "EXIF 探测头长度常量必须存在")
    }

    @Test
    fun decodeReadsViaSingleFileDescriptor() {
        val source = readSource(
            "src/main/java/com/rickeal/liquidharness/core/data/WallpaperDecoder.kt",
            "../core-data/src/main/java/com/rickeal/liquidharness/core/data/WallpaperDecoder.kt",
        )
        assertTrue(
            source.contains("openFileDescriptor") && source.contains("statSize"),
            "必须先 openFileDescriptor 预检源图大小（无全量字节可查）",
        )
        // W143：单 fd 通道（真机实摔——测机 provider 对同一 uri 连续开流第二次起
        // 返回 null）⇒ 必须用 FileChannel.position 归零 + decodeFileDescriptor，禁开流。
        assertEquals(2, Regex("decodeFileDescriptor\\(fd").findAll(source).count(), "必须恰两次 decodeFileDescriptor 调用（量尺 + 实解）")
        assertEquals(3, Regex("channel\\.position\\(0\\)").findAll(source).count(), "每次解码前必须 position(0) 归零（EXIF 头 / 量尺 / 实解）")
        assertTrue(
            !source.contains("openInputStream") && !source.contains("decodeStream"),
            "不得退回 openInputStream / decodeStream（测机连续开流失败）",
        )
        assertTrue(
            !source.contains("decodeByteArray") && !source.contains("BoundedRead"),
            "不得复活 decodeByteArray / BoundedRead 的全量 byte[] 中转（峰值内存根因）",
        )
        assertTrue(
            source.contains("inJustDecodeBounds = true") && source.contains("inSampleSize = sampleSize("),
            "量尺 + 2 的幂降采样护栏必须保留",
        )
    }
}
