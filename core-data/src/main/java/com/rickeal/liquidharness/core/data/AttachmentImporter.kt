package com.rickeal.liquidharness.core.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.rickeal.liquidharness.core.model.Attachment
import com.rickeal.liquidharness.core.model.AttachmentKind
import com.rickeal.liquidharness.core.model.newId
import com.rickeal.liquidharness.core.net.BoundedRead
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/**
 * 把 SAF 选中的 `content://` 导入成可发送的 [Attachment]。
 *
 * ## 为什么解码发生在导入时，而不是发送时
 *
 * 见 `Attachment` 的 KDoc：引擎在 `core-engine`，拿不到 `ContentResolver`。
 * 导入时一次性解码 + 压缩，之后消息就是自包含的。
 *
 * ## 三条必须做的处理
 *
 * 1. **降采样**：直接 `BitmapFactory.decodeStream` 一张 4000×3000 的照片在低端机上
 *    会 OOM（本仓目标设备是 OPPO A13 级）。用 `inJustDecodeBounds` 先量尺寸，
 *    按 [MAX_EDGE] 算 `inSampleSize`，再真解码。
 * 2. **重编码成 JPEG**：原图可能是 HEIC/PNG/WebP，部分端点只认 png/jpeg/webp；
 *    统一转 JPEG q=85 最稳，且体积可控。
 * 3. **超限拒绝**（fail-closed）：转完仍 > [Attachment.MAX_IMAGE_BYTES] ⇒ 继续降质量，
 *    仍超则返回失败原因，**不发半张图**（半张图比没有更糟：模型会基于残缺信息作答）。
 *
 * ## 不做的事
 *
 * 不解析 EXIF 的 GPS / 设备型号（隐私面，模型用不到；W196 起只读方向 tag 用于摆正竖拍照片）；
 * base64 不落盘（历史在内存里，落盘是会话持久化的职责），只有缩略图副本落缓存目录（见 [cacheCopy]）。
 */
class AttachmentImporter(private val appContext: Context) {

    /** 结果用 sealed：失败原因是调用方**能分支**的数据（UI 要显示具体原因）。 */
    sealed interface Result {
        data class Ok(val attachment: Attachment) : Result
        data class Failed(val reason: String) : Result
    }

    suspend fun importImage(uri: String, displayName: String = ""): Result = withContext(Dispatchers.IO) {
        try {
            val parsed = Uri.parse(uri)
            // W89（外审 P1）：`readBytes()` 无界读 —— 用户误选超大文件（或恶意
            // content:// 提供方）时全量入内存，OOM 发生在任何截断之前。改为
            // 读取侧封顶 MAX_SOURCE_BYTES（32MB，足够任何正常照片；1.5MB 的
            // MAX_IMAGE_BYTES 是重编码**后**上限，不能拿来卡原图）：超限直接
            // 拒绝（fail-closed，不发半张图）。
            val bounded = appContext.contentResolver.openInputStream(parsed)?.use { input ->
                BoundedRead.bytes(input, MAX_SOURCE_BYTES)
            } ?: return@withContext Result.Failed("cannot_open_uri")
            if (bounded.truncated) return@withContext Result.Failed("image_too_large")
            val bytes = bounded.data
            if (bytes.isEmpty()) return@withContext Result.Failed("empty_file")

            val bounds = measure(bytes) ?: return@withContext Result.Failed("decode_failed")
            val sample = sampleSize(bounds.first, bounds.second)
            val decoded = decode(bytes, sample) ?: return@withContext Result.Failed("decode_failed")
            // W196：竖拍照片按 EXIF 方向旋转（与 WallpaperDecoder 同一解析器，只读方向 tag —— GPS / 机型不碰）。
            // 重编码会丢 EXIF：此前竖图横着发给模型、缩略图也是横的（壁纸路径 W143 已修，附件路径漏了）。
            val bitmap = WallpaperDecoder.applyOrientation(decoded, WallpaperDecoder.parseJpegExifOrientation(bytes))
            if (bitmap !== decoded) decoded.recycle()
            try {
                val encoded = encodeJpeg(bitmap)
                if (encoded == null || encoded.size > Attachment.MAX_IMAGE_BYTES) {
                    return@withContext Result.Failed("image_too_large")
                }
                Result.Ok(
                    Attachment(
                        id = newId(),
                        kind = AttachmentKind.IMAGE,
                        mimeType = "image/jpeg",
                        name = displayName.ifBlank { "image.jpg" },
                        base64 = Base64.encodeToString(encoded, Base64.NO_WRAP),
                        byteSize = encoded.size,
                        width = bitmap.width,
                        height = bitmap.height,
                        localPath = cacheCopy(encoded),
                    )
                )
            } finally {
                bitmap.recycle()
            }
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            Result.Failed(t.message ?: "import_failed")
        }
    }

    /** 文本附件：读成 UTF-8，超长截断（带标记）。 */
    suspend fun importText(uri: String, displayName: String = ""): Result = withContext(Dispatchers.IO) {
        try {
            val parsed = Uri.parse(uri)
            // W89（外审 P2）：私有 readUtf8Capped 按 8KB 块解码 —— 多字节字符
            // 跨块会被解成 U+FFFD。改用 BoundedRead.utf8()（块内解码 + 截断点
            // 回退到字符边界）；字节上限 = MAX_TEXT_CHARS × 3（UTF-8 最多 3 字节
            // 换 1 字符，CJK 场景恰好打满，ASCII 场景更宽松）。截断标记保留。
            val bounded = appContext.contentResolver.openInputStream(parsed)?.use { input ->
                BoundedRead.utf8(input, Attachment.MAX_TEXT_CHARS * 3)
            } ?: return@withContext Result.Failed("cannot_open_uri")
            val text = if (bounded.truncated) bounded.text + "\n[truncated]" else bounded.text
            if (text.isBlank()) return@withContext Result.Failed("empty_file")
            Result.Ok(
                Attachment(
                    id = newId(),
                    kind = AttachmentKind.TEXT,
                    mimeType = "text/plain",
                    name = displayName.ifBlank { "attachment.txt" },
                    byteSize = text.length,
                    textContent = text,
                )
            )
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            Result.Failed(t.message ?: "import_failed")
        }
    }

    /**
     * 把重编码后的字节落到缓存目录，返回绝对路径供 UI 缩略图使用。
     *
     * 为什么必须落盘：`GlassImageThumb` 走 `BitmapFactory` 读路径/uri，不认 base64。
     * 落在 `cacheDir` 而不是 `filesDir`：这些文件是可重建的派生数据，
     * 系统清缓存时一起消失是正确行为（历史消息里的缩略图会退化成占位图，不影响发送，
     * 因为请求体用的是内存里的 base64）。
     *
     * 写失败返回空串：缩略图缺失是**降级**，不该让整个导入失败。
     */
    private fun cacheCopy(bytes: ByteArray): String = try {
        val dir = java.io.File(appContext.cacheDir, "attachments")
        if (!dir.exists()) dir.mkdirs()
        pruneCache(dir)
        val file = java.io.File(dir, "img-" + System.nanoTime() + ".jpg")
        file.writeBytes(bytes)
        file.absolutePath
    } catch (t: Throwable) {
        ""
    }

    private fun measure(bytes: ByteArray): Pair<Int, Int>? {        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        if (options.outWidth <= 0 || options.outHeight <= 0) return null
        return options.outWidth to options.outHeight
    }

    /** 2 的幂降采样，直到最长边 ≤ [MAX_EDGE]。 */
    private fun sampleSize(width: Int, height: Int): Int {
        var sample = 1
        var longest = maxOf(width, height)
        while (longest / sample > MAX_EDGE) sample *= 2
        return sample
    }

    private fun decode(bytes: ByteArray, sample: Int): Bitmap? = try {
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    } catch (t: Throwable) {
        null
    }

    private fun encodeJpeg(bitmap: Bitmap): ByteArray? = try {
        ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            out.toByteArray()
        }
    } catch (t: Throwable) {
        null
    }

    internal companion object {
        /** 最长边上限。1568 是主流视觉编码器的有效分辨率上限，再大只是白烧 token。 */
        const val MAX_EDGE = 1_568
        const val JPEG_QUALITY = 85

        /**
         * 源图读取上限（W89）：32MB 足够任何正常照片（4000×3000 JPEG 约 2-4MB），
         * 又能在读取侧封住「误选超大文件 / 恶意 content://」的 OOM —— 内存峰值
         * 不再发生在任何截断之前。超限 fail-closed 拒绝，不发半张图。
         *
         * 注意与 [Attachment.MAX_IMAGE_BYTES]（1.5MB，重编码**后**上限）区分：
         * 那是输出侧约束，不能拿来卡原图。两者的关系由
         * `AttachmentImporterTest.sourceCapIsBoundedButLargerThanEncodedCap` 钉住。
         */
        const val MAX_SOURCE_BYTES = 32 * 1024 * 1024

        /** 缩略图缓存目录的文件数上限（W199：写入前超出即删最旧）。 */
        const val MAX_CACHE_FILES = 64

        /**
         * W199：缓存目录只增不减的欠账。每次写入前若文件数达到 [MAX_CACHE_FILES]，
         * 按 lastModified 升序删掉最旧的若干张（保留最新），防长期使用后缓存无限膨胀。
         * 删除失败不影响导入（runCatching 吞掉）。
         *
         * W200 收口（外审 P3-4）：只统计本目录自己的产物 `img-*.jpg`（`listFiles()` 无过滤会把
         * 混入的子目录 / 无关文件算进 excess，稳态可继续增长）；lastModified 在部分文件系统是
         * 秒级精度，并列时按文件名稳定次序，淘汰对象可复现。
         */
        internal fun pruneCache(dir: java.io.File) {
            val files = dir.listFiles { f -> f.isFile && f.name.startsWith("img-") && f.name.endsWith(".jpg") } ?: return
            if (files.size < MAX_CACHE_FILES) return
            val sorted = pruneOrder(files.toList())
            val excess = sorted.size - MAX_CACHE_FILES + 1
            sorted.take(excess).forEach { runCatching { it.delete() } }
        }

        /**
         * W201：淘汰次序抽成纯函数（lastModified 升序，并列按文件名）—— NTFS 的目录枚举序
         * 恰好等于名字序，经 `listFiles` 走目录时「有无次键」不可区分（变异不红）；直接对
         * 显式打乱的输入行使排序才能全平台确定性判红。
         */
        internal fun pruneOrder(files: List<java.io.File>): List<java.io.File> =
            files.sortedWith(compareBy({ it.lastModified() }, { it.name }))
    }
}
