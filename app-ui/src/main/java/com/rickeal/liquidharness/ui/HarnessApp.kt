package com.rickeal.liquidharness.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rickeal.liquidharness.core.data.AppContainer
import com.rickeal.liquidharness.core.data.WallpaperDecoder
import com.rickeal.liquidharness.core.design.LocalOverlayBlurState
import com.rickeal.liquidharness.core.design.LocalWallpaperDecoding
import com.rickeal.liquidharness.core.design.LocalWallpaperImage
import com.rickeal.liquidharness.core.design.OverlayBlurState
import kotlin.math.max

/** 应用导航壳：主题内下发覆盖层模糊登记表（抽屉/对话框共用，draw 期读配色）。壁纸：DataStore uri →
 * [WallpaperDecoder] 解码 → [LocalWallpaperImage]（空 uri/失败 = null，fail-soft 回落默认）。W137：
 * 「解码中」= 派生态 `decodedUri != wallpaperUri`——命令式置位在 uri 写盘帧与冷启动首帧各有一帧「失败」
 * 误报（三席复审 U3/Q2），派生归零。 */
@Composable
fun HarnessApp(container: AppContainer, callbacks: ShellCallbacks) {
    val overlayBlurState = remember { OverlayBlurState() }
    val wallpaperUri by container.settings.wallpaperUri.collectAsStateWithLifecycle("")
    var wallpaper by remember { mutableStateOf<ImageBitmap?>(null) }
    var decodedUri by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val density = LocalDensity.current
    val cfg = LocalConfiguration.current
    val maxEdgePx = with(density) { max(cfg.screenWidthDp, cfg.screenHeightDp).dp.toPx() }.toInt()
    // decoding 在组合期派生（无帧隙）；解码失败也记 decodedUri ⇒ failed 态只报一次。
    val decoding = wallpaperUri.isNotBlank() && decodedUri != wallpaperUri
    LaunchedEffect(wallpaperUri, maxEdgePx) {
        wallpaper = if (wallpaperUri.isBlank()) null
        else WallpaperDecoder.decode(context, wallpaperUri, maxEdgePx)?.asImageBitmap()
        decodedUri = wallpaperUri.ifBlank { "" }
    }
    CompositionLocalProvider(
        LocalOverlayBlurState provides overlayBlurState,
        LocalWallpaperImage provides wallpaper,
        LocalWallpaperDecoding provides decoding,
    ) {
        AppScaffold(container, callbacks)
    }
}
