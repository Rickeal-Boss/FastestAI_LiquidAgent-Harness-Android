package com.rickeal.liquidharness.ui

import android.content.Context
import java.io.File

/**
 * 壳层宿主回调（W216）：:app 的符号经此注入 app-ui。
 * 为什么注入而不是搬走：:app → :app-ui 单向（G6 禁 `app-ui ↛ app`）；三个实现仍留 :app
 * （DiagnosticLogSink 被 w55 写点自检与 LiquidHarnessApplication 钉住，两个分享件同行）。
 */
class ShellCallbacks(
    /** 用量导出件系统分享（UsageShare.kt，:app）。 */
    val shareUsage: (Context, File) -> Unit,
    /** 诊断导出件系统分享（DiagnosticsShare.kt，:app）。 */
    val shareDiagnostics: (Context, File?) -> Unit,
    /** 探针 / 账本行白名单（DiagnosticLogSink.isProbeLine，:app）。 */
    val isProbeLine: (String) -> Boolean,
)
