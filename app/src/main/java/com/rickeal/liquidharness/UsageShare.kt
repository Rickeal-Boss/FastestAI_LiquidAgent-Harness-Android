package com.rickeal.liquidharness

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import com.rickeal.liquidharness.core.data.UsageExportFormat
import java.io.File

/**
 * W210：Token 用量导出件的系统分享（形态同 [shareDiagnostics]；FileProvider 用同一棵
 * `harness/diagnostics/` 子树白名单，见 `file_paths.xml`）。失败不静默（Toast）。
 */
internal fun shareUsage(context: Context, file: File) {
    val uri = runCatching {
        FileProvider.getUriForFile(
            context,
            context.packageName + DiagnosticsShareAuth.AUTHORITY_SUFFIX,
            file,
        )
    }.getOrNull()
    if (uri == null) {
        warnUsageShareFailed(context)
        return
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        type = UsageExportFormat.MIME
        putExtra(Intent.EXTRA_STREAM, uri)
        setClipData(ClipData.newUri(context.contentResolver, null, uri))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(
        send,
        context.getString(R.string.usage_share_title),
    ).apply { addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    runCatching { context.startActivity(chooser) }.onFailure { warnUsageShareFailed(context) }
}

private fun warnUsageShareFailed(context: Context) {
    Toast.makeText(context, R.string.usage_share_failed, Toast.LENGTH_SHORT).show()
}
