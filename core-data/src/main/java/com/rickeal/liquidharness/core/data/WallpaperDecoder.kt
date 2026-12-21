package com.rickeal.liquidharness.core.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * W135（探路件需求①）：自定义壁纸解码（SAF uri → 降采样 [Bitmap]）。
 *
 * 护栏：源图大小侧 [MAX_SOURCE_BYTES] 封顶（fail-closed，防误选超大文件 OOM）+
 * `inJustDecodeBounds` 量尺 + 2 的幂降采样。归一边取**屏幕物理最长边**（壁纸全屏铺满，
 * 不是附件的 1568 token 口径）。失败返回 null（调用方 fail-soft 回落默认壁纸）。
 *
 * W142 性能（ⓒ-2 销账）：不再把整图读进内存中转（峰值 = 源字节 ≤32MB + 位图）。
 * W143 bug（ⓒ-2 EXIF 销账）：自解析 JPEG EXIF 方向（tag 0x0112，不引依赖），解码后按
 * 方向旋转 —— 竖拍照片（orientation=6）此前横竖颠倒；非 JPEG / 无 EXIF / 解析失败一律
 * 1（不旋转）。读取通道 = **单 fd**（`openFileDescriptor` + `FileChannel.position(0)` +
 * `decodeFileDescriptor` ×2）：测机 provider 对同一 uri 连续开流第二次起返回 null
 * （真机实摔），单 fd 绕开且省 pipe 拷贝。截断段保守放弃（错旋比不旋更糟）。
 */
object WallpaperDecoder {
    /** 源图读取上限：与附件导入同一 32MB 封顶（正常照片 2–4MB，远低于上限）。 */
    const val MAX_SOURCE_BYTES = 32 * 1024 * 1024

    /** EXIF 探测头长度：APP1/IFD0 在文件头部，64KB 覆盖常规相机写入。 */
    private const val EXIF_PROBE_BYTES = 64 * 1024

    /**
     * 2 的幂降采样：直到最长边 ≤ [maxEdgePx]。纯函数供 JVM 单测（WallpaperDecoderTest）。
     */
    internal fun sampleSize(width: Int, height: Int, maxEdgePx: Int): Int {
        if (maxEdgePx <= 0) return 1
        val edge = maxEdgePx.coerceAtLeast(1)
        var sample = 1
        val longest = maxOf(width, height)
        while (longest / sample > edge) sample *= 2
        return sample
    }

    /**
     * JPEG EXIF 方向自解析（W143，ⓒ-2 销账）：读源图头部字节，遍历 JPEG 段找 APP1
     * 「Exif\0\0」→ TIFF IFD0 → tag `0x0112`（SHORT）。返回 1..8，非 JPEG / 无 EXIF /
     * 任何解析失败一律 1（不旋转）。纯函数供 JVM 判据（变异必红）。
     */
    internal fun parseJpegExifOrientation(head: ByteArray): Int {
        if (head.size < 4 || head[0] != 0xFF.toByte() || head[1] != 0xD8.toByte()) return 1
        var i = 2
        while (i + 4 <= head.size) {
            if (head[i] != 0xFF.toByte()) return 1
            val marker = head[i + 1].toInt() and 0xFF
            if (marker == 0x01 || marker in 0xD0..0xD7 || marker == 0xD8) { i += 2; continue }
            if (marker == 0xD9 || marker == 0xDA) return 1 // EOI/SOS：EXIF 段必在之前
            val len = ((head[i + 2].toInt() and 0xFF) shl 8) or (head[i + 3].toInt() and 0xFF)
            if (len < 2) return 1
            val dataStart = i + 4
            val dataEnd = dataStart + len - 2
            if (dataEnd > head.size || dataEnd < dataStart) return 1 // 段截断：保守放弃
            if (marker == 0xE1 && isExifHeader(head, dataStart, dataEnd)) {
                parseTiffOrientation(head, dataStart + 6, dataEnd)?.let { return it }
            }
            i = dataEnd
        }
        return 1
    }

    private fun isExifHeader(b: ByteArray, start: Int, end: Int): Boolean {
        if (start + 6 > end) return false
        val magic = intArrayOf(0x45, 0x78, 0x69, 0x66, 0x00, 0x00) // "Exif\0\0"
        for (k in 0..5) if (b[start + k].toInt() != magic[k]) return false
        return true
    }

    /** TIFF IFD0 → orientation；解析失败返回 null（调用方回落 1）。 */
    private fun parseTiffOrientation(b: ByteArray, start: Int, end: Int): Int? {
        if (start + 8 > end) return null
        val bigEndian = when {
            b[start].toInt() == 0x49 && b[start + 1].toInt() == 0x49 -> false // "II"
            b[start].toInt() == 0x4D && b[start + 1].toInt() == 0x4D -> true  // "MM"
            else -> return null
        }
        if (u16(b, start + 2, bigEndian) != 0x2A) return null
        // W145：IFD offset 必须落在 TIFF 头之后且在探测窗口内（负向/正向越界否则抛异常 ⇒ 整图解码失败）。
        val ifdOffset = u32(b, start + 4, bigEndian)
        if (ifdOffset < 8L || ifdOffset + 2L > (end - start).toLong()) return null
        val ifd = start + ifdOffset.toInt()
        if (ifd + 2 > end) return null
        val count = u16(b, ifd, bigEndian)
        var p = ifd + 2
        repeat(count) {
            if (p + 12 > end) return null
            val tag = u16(b, p, bigEndian)
            val type = u16(b, p + 2, bigEndian)
            if (tag == 0x0112 && type == 3) {
                val v = u16(b, p + 8, bigEndian) // SHORT 内联值
                return if (v in 1..8) v else 1
            }
            p += 12
        }
        return null
    }

    private fun u16(b: ByteArray, off: Int, big: Boolean): Int =
        if (big) ((b[off].toInt() and 0xFF) shl 8) or (b[off + 1].toInt() and 0xFF)
        else ((b[off + 1].toInt() and 0xFF) shl 8) or (b[off].toInt() and 0xFF)

    private fun u32(b: ByteArray, off: Int, big: Boolean): Long {
        var v = 0L
        for (k in 0..3) {
            val byte = b[off + if (big) k else 3 - k].toInt() and 0xFF
            v = (v shl 8) or byte.toLong()
        }
        return v
    }

    /** W145：EXIF 1..8 几何变换规格（纯值，JVM 直测）：先旋转，再按 (scaleX, scaleY) 镜像。 */
    internal data class OrientationTransform(val rotateDegrees: Int, val scaleX: Float, val scaleY: Float)

    internal fun orientationTransform(orientation: Int): OrientationTransform = when (orientation) {
        2 -> OrientationTransform(0, -1f, 1f)
        3 -> OrientationTransform(180, 1f, 1f)
        4 -> OrientationTransform(0, 1f, -1f)
        5 -> OrientationTransform(90, -1f, 1f)
        6 -> OrientationTransform(90, 1f, 1f)
        7 -> OrientationTransform(90, 1f, -1f)
        8 -> OrientationTransform(270, 1f, 1f)
        else -> OrientationTransform(0, 1f, 1f)
    }

    /** EXIF 1..8 → Matrix 变换（与 androidx.exifinterface 语义一致）；1/越界原样返回。 */
    internal fun applyOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        if (orientation <= 1 || orientation > 8) return bitmap
        val transform = orientationTransform(orientation)
        val matrix = Matrix()
        if (transform.rotateDegrees != 0) matrix.setRotate(transform.rotateDegrees.toFloat())
        if (transform.scaleX != 1f || transform.scaleY != 1f) {
            matrix.postScale(transform.scaleX, transform.scaleY)
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun readHead(input: java.io.InputStream, head: ByteArray) {
        var off = 0
        while (off < head.size) {
            val n = input.read(head, off, head.size - off)
            if (n < 0) break
            off += n
        }
    }

    /** 解码失败（不可读 / 非图 / 超限）返回 null —— 调用方回落默认壁纸；失败原因必须落 log（fail-soft ≠ 静默）。 */
    suspend fun decode(context: Context, uri: String, maxEdgePx: Int): Bitmap? =
        withContext(Dispatchers.IO) {
            fun fail(reason: String): Bitmap? {
                android.util.Log.w("WallpaperDecoder", "decode failed: $reason")
                return null
            }
            try {
                val parsed = Uri.parse(uri)
                // W143：单 fd 完成全部读取（EXIF 头 + 量尺 + 实解）—— 测机 provider 对
                // 同一 uri 连续开流第二次起返回 null（真机实摔），fd + lseek 绕开。
                val pfd = context.contentResolver.openFileDescriptor(parsed, "r")
                    ?: return@withContext fail("openFileDescriptor=null uri=$parsed")
                pfd.use {
                    if (pfd.statSize > MAX_SOURCE_BYTES) return@withContext fail("source>32MB")
                    val fd = pfd.fileDescriptor
                    // FileChannel.position(0) = lseek 归零（android.os.Os 不在编译 SDK 面）。
                    val stream = java.io.FileInputStream(fd)
                    val channel = stream.channel
                    val head = ByteArray(EXIF_PROBE_BYTES)
                    channel.position(0)
                    readHead(stream, head)
                    val orientation = parseJpegExifOrientation(head)
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    channel.position(0)
                    BitmapFactory.decodeFileDescriptor(fd, null, bounds)
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                        stream.close()
                        return@withContext fail("bounds=${bounds.outWidth}x${bounds.outHeight} not-an-image")
                    }
                    val options = BitmapFactory.Options().apply {
                        inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxEdgePx)
                    }
                    channel.position(0)
                    val decoded = BitmapFactory.decodeFileDescriptor(fd, null, options)
                    stream.close()
                    decoded ?: return@withContext fail("decodeFileDescriptor=null")
                    applyOrientation(decoded, orientation)
                }
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                fail("${t.javaClass.simpleName}: ${t.message}")
            }
        }
}
