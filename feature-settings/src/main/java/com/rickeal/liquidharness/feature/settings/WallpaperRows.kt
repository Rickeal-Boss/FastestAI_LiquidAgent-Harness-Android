package com.rickeal.liquidharness.feature.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.GlassSettingRow
import com.rickeal.liquidharness.core.design.LocalWallpaperDecoding
import com.rickeal.liquidharness.core.design.LocalWallpaperImage

/**
 * W135（探路件需求①）：外观组「自定义壁纸」两行 —— 选图（SAF OpenDocument 选 image 类
 * MIME + takePersistableUriPermission）+ 恢复默认（仅已设置时显示）。
 *
 * 单一真值源 = DataStore（[wallpaperUri] 由 SettingsRoute collect 注入）；副标题四态由
 * [wallpaperSubtitleRes] 派生。W136 P2-2（外审共识）：旧三态把「uri 已写盘但位图未就绪」
 * 的解码窗口误报成「无法读取所选图片，已回落默认壁纸」—— 读取中是独立状态，不是失败。
 */

/** 壁纸行副标题四态（纯函数供 JVM 判据）：默认 / 读取中 / 已应用 / 失败。 */
internal fun wallpaperSubtitleRes(
    hasWallpaper: Boolean,
    decoding: Boolean,
    applied: Boolean,
): Int = when {
    !hasWallpaper -> R.string.settings_wallpaper_default
    decoding -> R.string.settings_wallpaper_reading
    applied -> R.string.settings_wallpaper_applied
    else -> R.string.settings_wallpaper_failed
}

@Composable
internal fun WallpaperRows(
    wallpaperUri: String,
    onPickWallpaper: (String) -> Unit,
    onClearWallpaper: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    // W137（三席复审 U4）：持久授权按系统上限累积（API≤29 128 个 / 30+ 512 个），只取不还
    // 会在耗尽后 take 抛 SecurityException 被 runCatching 吞掉 ⇒ 重启后静默失效且无法自愈。
    // 换图 / 恢复默认前先释放旧 uri 的持久授权（容忍已失效）。
    // W144-F2（U8 销账）：release 失败不再完全静默 —— 落一行 log（授权泄漏可排查）；
    // 「容忍已失效」语义不变（SecurityException 照常吞，只是留痕）。
    fun releaseOldGrant() {
        if (wallpaperUri.isBlank()) return
        runCatching {
            context.contentResolver.releasePersistableUriPermission(
                android.net.Uri.parse(wallpaperUri),
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }.onFailure { e ->
            android.util.Log.w("WallpaperRows", "releasePersistableUriPermission failed: ${e.javaClass.simpleName}")
        }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        // W138（三席复审 U1/P2-1）：release 必须在 take **之前** —— ① 已耗尽设备先腾名额
        // 再取（否则 take 抛 SecurityException 被吞、release 后置无法自愈）；② 重选同一张
        // 图（SAF 返回同一 uri）时 take→release 净效果会把刚取的授权释放掉，重启后解码
        // 失败。release 容忍已失效（runCatching）。
        releaseOldGrant()
        // 持久读权限（重启后仍可读）。ⓒ 如实：个别 provider 不支持持久授权时 runCatching
        // 降级为当次可读 —— 重启后解码会失败（副标题如实显示失败态，可「恢复默认」退出），
        // 不静默伪装成功。W144-F2（U8 同族）：失败落 log。
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }.onFailure { e ->
            android.util.Log.w("WallpaperRows", "takePersistableUriPermission failed: ${e.javaClass.simpleName}")
        }
        onPickWallpaper(uri.toString())
    }
    val hasWallpaper = wallpaperUri.isNotBlank()
    val subtitle = stringResource(
        wallpaperSubtitleRes(
            hasWallpaper = hasWallpaper,
            decoding = LocalWallpaperDecoding.current,
            applied = LocalWallpaperImage.current != null,
        ),
    )
    Column(modifier = modifier) {
        GlassSettingRow(
            title = stringResource(R.string.settings_wallpaper_title),
            subtitle = subtitle,
            onClick = { launcher.launch(arrayOf("image/*")) },
        )
        if (hasWallpaper) {
            GlassSettingRow(
                title = stringResource(R.string.settings_wallpaper_reset),
                modifier = Modifier.padding(top = 8.dp),
                onClick = { releaseOldGrant(); onClearWallpaper() },
            )
        }
    }
}
