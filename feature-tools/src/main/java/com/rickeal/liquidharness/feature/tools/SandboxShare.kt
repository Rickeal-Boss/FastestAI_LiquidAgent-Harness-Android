package com.rickeal.liquidharness.feature.tools

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

/**
 * 沙箱文件的**系统分享**（`ACTION_SEND` + `FileProvider`）。
 *
 * ## 为什么是「分享」而不是「打开」
 *
 * W91 用户裁决：把文件导出去看（发给别的 App / 存到网盘）比在应用内假装一个阅读器更实用。
 * `ACTION_VIEW` 要求目标 App 声明能处理该 MIME，沙箱里什么二进制都有，`ACTION_SEND`
 * 的兼容面大得多；代价是「打开」这件事交给了接收方，本模块不解释内容。
 *
 * ## 边界（为什么敢把 `content://` 交出去）
 *
 * provider 的 paths 登记了**三棵子树**（W101 起）：`harness/sandboxes/`（会话沙箱，
 * 本页分享的文件取自其中的 `<sid>/workspace/` 层）、`harness/workspace/`（W3 早期
 * 全局工作区，历史数据仍在）与 `harness/diagnostics/`（W99 诊断脱敏导出件，由
 * `:app` 生成）。白名单比「只暴露 workspace 与 diagnostics」的旧口径宽一棵
 * `sandboxes/` —— 它同时覆盖 `<sid>/` 层（plan.json 所在；旧版每沙箱 memory.md
 * 镜像已被 W201 清扫，记忆 md 现为全局 `harness/memory.md`，不在任何分享子树内），
 * 但生产代码只从 workspace 层取文件，**没有任何调用点拼 `<sid>/` 层的 URI**；
 * `secrets/`、`logs/`（原始账行）、datastore 都不在表内 ⇒ [FileProvider.getUriForFile]
 * 对它们直接抛 `IllegalArgumentException`，**这一刻越界就失败了**，不会出现
 * 「分享键把 API Key 发出去」。URI 是**临时**授权（`FLAG_GRANT_READ_URI_PERMISSION`），
 * 接收方只读、且只在这一跳有效。
 *
 * ## authority 为什么是运行时拼的
 *
 * manifest 里写的是 `${applicationId}.sandbox`：debug 变体的 `applicationId` 带
 * `.debug` 后缀，库模块里写死 `com.rickeal.liquidharness.sandbox` 会在 debug 包上
 * 直接 `IllegalArgumentException`（provider 找不到）。`context.packageName` 与
 * `${applicationId}` 在运行时同源，拼出来才对。
 */

/** provider authority 后缀。必须与 `AndroidManifest.xml` 的 `${applicationId}.sandbox` 对齐。 */
private const val AUTHORITY_SUFFIX = ".sandbox"

/** 只给「确实是 HTML / Markdown」的扩展名更精确的 MIME；其余文本一律 `text/plain`。 */
private val HTML_EXTENSIONS = setOf("html", "htm")
private val MARKDOWN_EXTENSIONS = setOf("md", "markdown")

/**
 * 扩展名 → MIME。未知一律 `application/octet-stream`，**不猜**。
 *
 * 猜错 MIME 的代价不对称：把二进制报成 `text/plain` 会让接收方按文本解码（乱码、甚至
 * 触发某些编辑器的「修复」写回），把文本报成 `octet-stream` 只是少一个预览。
 * 文本判定复用预览白名单 [TEXT_EXTENSIONS]，两个出口对「什么是文本」必须同口径。
 */
internal fun sandboxMime(name: String): String {
    val ext = name.substringAfterLast('.', "").lowercase()
    return when {
        ext in HTML_EXTENSIONS -> "text/html"
        ext in MARKDOWN_EXTENSIONS -> "text/markdown"
        ext in TEXT_EXTENSIONS -> "text/plain"
        else -> "application/octet-stream"
    }
}

/**
 * 分享 intent 的**纯决策**：MIME + 授权面。
 *
 * 抽出来只为把「报什么 MIME / 给不给读权 / 要不要 ClipData」这三件会**静默出错**的事
 * 钉在 JVM 单测里（[SandboxShareTest]）：`Intent` 不是纯的，构造留在 [shareSandboxFile]。
 *
 * 授权面收口在 [SandboxShareAuth] 常量、且 [SandboxShareSpec] 的两个位**必填**：
 * Android 10+ 接收方要读 `content://` 需要 `ClipData` 承载授权，只给 intent flag 会读空。
 * 调用方无法「顺手省略」；把常量改成 false（变异）⇒ 授权面那条单测必红（不是恒真式）。
 */
internal data class SandboxShareSpec(
    val mime: String,
    val grantRead: Boolean,
    val clipData: Boolean,
)

/** 分享授权面的唯一真值源。**判据钉在这里**：改成 false ⇒ 单测必红。 */
internal object SandboxShareAuth {
    const val GRANT_READ = true
    const val CLIP_DATA = true
}

/** 文件名 → 分享决策。纯函数：不碰 `Context` / `Intent`。 */
internal fun sandboxShareSpec(name: String): SandboxShareSpec =
    SandboxShareSpec(
        mime = sandboxMime(name),
        grantRead = SandboxShareAuth.GRANT_READ,
        clipData = SandboxShareAuth.CLIP_DATA,
    )

/**
 * 用系统分享面板导出 [file]。
 *
 * 失败（文件不在 provider 登记的子树里 / 设备没有可接收的 App）⇒ Toast 提示，
 * **不静默**：点了分享什么都没发生，用户只会以为键坏了。
 */
internal fun shareSandboxFile(context: Context, file: File?) {
    // W91 审查 P1-1：fileFor 越界（符号链接走出沙箱）返回 null 时**不得静默** ——
    // 与「点了分享没反应」同一个坏形态；统一走失败 Toast。
    val target = file ?: return warnShareFailed(context)
    val uri = runCatching {
        FileProvider.getUriForFile(context, context.packageName + AUTHORITY_SUFFIX, target)
    }.getOrElse {
        warnShareFailed(context)
        return
    }
    val spec = sandboxShareSpec(target.name)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = spec.mime
        putExtra(Intent.EXTRA_STREAM, uri)
        // W92 P2-1：ClipData 是 Android 10+ 的授权载体。label 传 null —— 文件名可能带隐私。
        if (spec.clipData) {
            setClipData(ClipData.newUri(context.contentResolver, null, uri))
        }
        if (spec.grantRead) addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    // 选择器本身也带 GRANT 位：部分接收方是从 chooser 那一跳拿的 URI。
    val chooser = Intent.createChooser(
        send,
        context.getString(R.string.sandbox_share_title),
    ).apply { addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    // 没有 Activity 能接时 startActivity 抛 ActivityNotFoundException；
    // 非 Activity Context 少了 NEW_TASK 抛的是 AndroidRuntimeException —— 两者都在这里兜住。
    runCatching { context.startActivity(chooser) }.onFailure { warnShareFailed(context) }
}

private fun warnShareFailed(context: Context) {
    Toast.makeText(context, R.string.sandbox_shared_failed, Toast.LENGTH_SHORT).show()
}
