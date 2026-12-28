package com.rickeal.liquidharness

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import com.rickeal.liquidharness.core.data.DiagnosticsFormat
import java.io.File

/**
 * W99 诊断产物的系统分享（`ACTION_SEND` + FileProvider）。
 *
 * ## 为什么这一段留在 `:app`、而格式与收集在 `:core-data`
 *
 * 生成器需要白名单谓词（`DiagnosticLogSink.isProbeLine`，`:app` 内 `internal`），
 * 分享面需要 `Context` / `Intent`。两者都不该进 `:core-data`；格式与过滤是纯逻辑，
 * 放 `:core-data` 才能被 JVM 单测直接钉（`DiagnosticsExporterTest`）。
 *
 * ## 授权面为什么必须带 `ClipData`
 *
 * Android 10+ 接收方读 `content://` 需要 `ClipData` 承载临时授权，只给 intent flag
 * 会读空。真值源收口在 [DiagnosticsShareAuth]，判据钉在那里（改 false ⇒ 单测红）——
 * 与 `feature-tools/SandboxShareAuth` 同口径，但那是另一个模块的符号，本模块不反向引用。
 */
internal object DiagnosticsShareAuth {

    const val GRANT_READ = true

    const val CLIP_DATA = true

    /** provider authority 后缀。必须与 `AndroidManifest.xml` 的 `${applicationId}.sandbox` 对齐。 */
    const val AUTHORITY_SUFFIX = ".sandbox"
}

/** 分享 intent 的纯决策（JVM 单测可钉；`Intent` 构造留在 [shareDiagnostics]）。 */
internal data class DiagnosticsShareSpec(
    val mime: String,
    val grantRead: Boolean,
    val clipData: Boolean,
)

internal fun diagnosticsShareSpec(): DiagnosticsShareSpec = DiagnosticsShareSpec(
    mime = DiagnosticsFormat.MIME,
    grantRead = DiagnosticsShareAuth.GRANT_READ,
    clipData = DiagnosticsShareAuth.CLIP_DATA,
)

/**
 * 用系统分享面板导出产物。失败**不静默**（不在白名单子树 / 没有接收方）。
 *
 * FileProvider 登记 `harness/sandboxes/`、`harness/workspace/`、`harness/diagnostics/`
 * 三棵子树（W101 起），`harness/logs/` 不在表内 ⇒ 对原始账行取 URI 直接抛 `IllegalArgumentException`。
 */
internal fun shareDiagnostics(context: Context, file: File?) {
    if (file == null) return warnShareFailed(context)
    val uri = runCatching {
        FileProvider.getUriForFile(
            context,
            context.packageName + DiagnosticsShareAuth.AUTHORITY_SUFFIX,
            file,
        )
    }.getOrElse {
        warnShareFailed(context)
        return
    }
    val spec = diagnosticsShareSpec()
    val send = Intent(Intent.ACTION_SEND).apply {
        type = spec.mime
        putExtra(Intent.EXTRA_STREAM, uri)
        if (spec.clipData) setClipData(ClipData.newUri(context.contentResolver, null, uri))
        if (spec.grantRead) addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(
        send,
        context.getString(R.string.diagnostics_share_title),
    ).apply { addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    runCatching { context.startActivity(chooser) }.onFailure { warnShareFailed(context) }
}

private fun warnShareFailed(context: Context) {
    Toast.makeText(
        context,
        R.string.diagnostics_share_failed,
        Toast.LENGTH_SHORT,
    ).show()
}
