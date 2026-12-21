package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.model.Attachment
import com.rickeal.liquidharness.core.net.BoundedRead
import java.io.ByteArrayInputStream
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
}
