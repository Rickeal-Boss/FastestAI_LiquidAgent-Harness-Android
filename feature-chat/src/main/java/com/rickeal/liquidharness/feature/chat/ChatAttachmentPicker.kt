package com.rickeal.liquidharness.feature.chat

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** 选中后查展示名用的一次性作用域（进程级：不随组合离场取消；结果交给 ViewModel 的 `viewModelScope`）。 */
private val pickerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

/** 日志 tag（W200：onPicked 回调失败不再静默，只记异常类型不记 message —— message 可能含 uri）。 */
private const val TAG = "ChatAttachmentPicker"

/**
 * 附件选择（图片 / 音频 / 文本）。W6 已接线（`ChatMessage.attachments` / `ChatHistoryMapper` /
 * `ChatViewModel.attachImage` / `OpenAiCompatibleAdapter.contentElement` 均有生产消费点）；
 * `AppNavHost` 用 `rememberImagePicker` 接 SAF 回调，入口禁用是 `supportsVision` 闸门态。
 * 系统 `OpenDocument`（SAF）零权限弹窗，读权限绑定接收方 Activity 生命周期（导入后 URI 即失效）；
 * 缩略图由 `GlassImageThumb` 采样解码（不引 Coil）。
 */
@Composable
fun rememberImagePicker(onPicked: (uri: String, name: String) -> Unit): () -> Unit =
    rememberDocumentPicker(mimeTypes = arrayOf("image/*"), onPicked = onPicked)

/**
 * 文本 / Markdown 文件选择。MIME 只给 `text/plain` + `text/markdown`：**不加**
 * `application/octet-stream`，那等于放开所有二进制文件，与「只收 txt / md」的需求相反。
 */
@Composable
fun rememberFilePicker(onPicked: (uri: String, name: String) -> Unit): () -> Unit =
    rememberDocumentPicker(
        mimeTypes = arrayOf("text/plain", "text/markdown"),
        onPicked = onPicked,
    )

@Composable
private fun rememberDocumentPicker(
    mimeTypes: Array<String>,
    onPicked: (uri: String, name: String) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            // W196：不申请持久读授权 —— 导入后 URI 即失效，而持久授权每次占一个名额（全应用上限 512）
            // 且从不释放。DISPLAY_NAME 是跨进程 query（可达数百毫秒）⇒ 挂进程级作用域（组合级会在
            // 重建 / 旋转里被取消）。本协程体无挂起点（CE 无来源）；将来插入挂起点须前置 catch 重抛。
            pickerScope.launch {
                runCatching { onPicked(uri.toString(), displayName(context.applicationContext, uri)) }
                    .onFailure { Log.w(TAG, "attachment callback failed: ${it.javaClass.simpleName}") }
            }
        }
    }
    // mimeTypes 是数组：用内容拼 key，避免每次重组都重建 lambda 触发多余的 launch。
    return remember(launcher, mimeTypes.contentToString()) {
        { launcher.launch(mimeTypes) }
    }
}

/**
 * 取展示名。SAF 的 document URI（`content://…/document/1000010056`）拿 `lastPathSegment` 只会得到
 * `document:1000010056` —— 真机上附件 chip 就是一串数字。先问 provider 的 `DISPLAY_NAME`，
 * 查不到再回退路径末段。回退值刻意是空串而不是某个中文占位：调用方（W6 的 chip）自己决定
 * 怎么兜底，本文件保持无文案（守卫 G16）。
 */
private fun displayName(context: Context, uri: Uri): String {
    runCatching {
        context.contentResolver
            .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) {
                        val name = cursor.getString(index)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
    }
    return uri.lastPathSegment.orEmpty().substringAfterLast('/')
}
