package com.rickeal.liquidharness.feature.chat

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * W196（F-C3）：附件选择器不再占用**持久 URI 授权**（源码钉）。
 *
 * 修前每次选图 / 选文本都 `takePersistableUriPermission` 且全仓无释放：持久授权共享一个上限
 * （512），而附件导入在选中后立即完成、此后 URI 不再被引用 —— 纯粹在消耗壁纸那条「重启后
 * 仍要读」的路径的名额，耗尽后壁纸的 take 被 `runCatching` 吞成静默失效。
 * 同时 `DISPLAY_NAME` 的跨进程 query 从 ActivityResult 回调（主线程）挪到 IO。
 *
 * JVM 无 Compose / ActivityResult 环境，按仓内源码钉惯例；方向对照钉住壁纸路径仍 take。
 * 必红变异：把 `takePersistableUriPermission` 加回本文件 / 把 `displayName` 挪回回调同步调用 ⇒ 必红。
 */
class AttachmentPickerGrantTest {

    @Test
    fun attachmentPickerTakesNoPersistableGrantAndResolvesNameOffMainThread() {
        val picker = read("src/main/java/com/rickeal/liquidharness/feature/chat/ChatAttachmentPicker.kt", "feature-chat")
        assertFalse(picker.contains("takePersistableUriPermission"),
            "附件导入后 URI 即失效，不得 take 持久授权")
        assertTrue(picker.contains("pickerScope.launch {"), "查展示名必须离开回调（主线程）")
        assertTrue(picker.contains("runCatching { onPicked("), "回调必须包异常兜底（W197：query 抛异常不得静默丢附件）")
        assertTrue(picker.contains(".onFailure { Log.w(TAG,"), "兜底失败必须打日志（W200：静默失败不可诊断；只记异常类型不记 message）")
        assertTrue(picker.contains("Dispatchers.IO"), "一次性作用域必须落在 IO 调度器")
        assertTrue(!picker.contains("rememberCoroutineScope"), "不得回退成组合级作用域（重建 / 旋转会取消，附件静默丢失）")

        // 方向对照：壁纸确实需要持久授权（重启后仍要读）—— 本判据没有把「take 持久授权」整体判死。
        val wallpaper = read("src/main/java/com/rickeal/liquidharness/feature/settings/WallpaperRows.kt", "feature-settings")
        assertTrue(wallpaper.contains("takePersistableUriPermission"), "壁纸路径的持久授权必须保留")
    }

    private fun read(rel: String, module: String): String {
        val source = listOf(File(rel), File("$module/$rel"), File("../$module/$rel"))
            .firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "$rel 不可达——本钉子不得静默跳过")
        return source!!
    }
}
