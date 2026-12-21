package com.rickeal.liquidharness.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.liquid.effects.VeilEdge

/**
 * 照片态渐隐 plateau alpha。W138 自 feature-settings **上收 core-design 公开单源**：
 * 设置页渐隐层与照片态护读常量同族，常量分居两模块必漂移。
 * 默认壁纸态恒 1.0 实底无缝；判据钉值见 WallpaperScrimContrastTest / WallpaperWiringTest。
 */
const val WALLPAPER_FADE_PHOTO_ALPHA = 0.72f

/**
 * 照片态护读实底 alpha（浅/深）—— W139 与空态护读带常量**解耦**（各自建模/各自钉值，
 * 报告 P3-1 的耦合面）：两者叠在不同 scrim 档位（护读实底在 edge 0.52/0.62 之上，
 * 空态护读带在 center 0.67/0.90 之上），任一侧调档不再连带改另一侧判据。
 */
const val WALLPAPER_INPUT_GUARD_ALPHA_LIGHT = 0.78f
const val WALLPAPER_INPUT_GUARD_ALPHA_DARK = 0.88f

/**
 * 照片态护读 alpha（浅 0.78 / 深 0.88，W139 起独立常量）。现役双消费方：
 * ① `liquidGlass(photoGuard = true)` 照片态 ULTRA_THIN 护读实底（W139 P2-1）——
 * 模型最劣（center 0.67/0.90 × 通透档 × 纯黑/纯白）浅 subtle 6.14 / 深 subtle 4.96 ✓；
 * ② `Modifier.photoGuardChip()` 局部护读小底（W140 C 四处：StatusLine / 用量 /
 * 上下文 meter / 附件名）—— 底栏裸压文本模型 浅 5.91 / 深 4.87 ✓。
 * 深色 subtle 0x80 在 plateau 0.72 上恰贴线 4.50（0.74 留余）⇒ 取 0.78/0.88 留余。
 */
fun wallpaperInputGuardAlpha(isDark: Boolean): Float =
    if (isDark) WALLPAPER_INPUT_GUARD_ALPHA_DARK else WALLPAPER_INPUT_GUARD_ALPHA_LIGHT

/**
 * W140 C：照片态**局部护读 chip** —— 对话页底栏四处裸压文本（StatusLine / 用量 /
 * 上下文 meter / 附件名）由全宽守底带改为随内容收口的圆角小底（wallpaperSolid ×
 * [wallpaperInputGuardAlpha]，与 W139 守底带同源同值，模型 5.91/4.87 沿用）。
 * 非照片态返回原 Modifier（**零绘制、零内边距** ⇒ 默认壁纸态与原布局逐字节一致）；
 * 照片态底色 + [horizontal]×[vertical] 内边距一起收进本修饰符；圆角 radiusXs（7dp）。
 */
@Composable
fun Modifier.photoGuardChip(horizontal: Dp = 8.dp, vertical: Dp = 2.dp): Modifier {
    if (LocalWallpaperImage.current == null) return this
    val colors = LocalGlassColors.current
    return background(
        colors.wallpaperSolid.copy(alpha = wallpaperInputGuardAlpha(colors.isDark)),
        RoundedCornerShape(GlassDefaults.Tokens.radiusXs),
    ).padding(horizontal = horizontal, vertical = vertical)
}

/**
 * W131 P1/P2：壁纸同色渐隐层（W138 自 SettingsScreen 上收，签名不变、调用点零改动）。
 * 顶部 = 折叠标题区实底（滚动内容在标题下淡出，不再叠字）；底部 = 坞带实底（滚动正文
 * 进坞带前淡出，悬浮钮不再压字）。纯装饰不拦手势（无 pointerInput，触摸穿透）。
 * 颜色取 [GlassColorScheme.wallpaperSolid] 与 GlassWallpaper 单源，渐隐带与壁纸无缝。
 *
 * W136 P2-1：照片壁纸不再整体跳过 —— 照片态改用半透明 plateau（[WALLPAPER_FADE_PHOTO_ALPHA]）
 * 发射同一渐隐：实底带压照片的观感代价由透明度换掉，护读能力保留（标题联合对比 ≈13:1）。
 */
@Composable
fun WallpaperFade(
    edge: VeilEdge,
    height: Dp,
    fadeTail: Dp,
    modifier: Modifier = Modifier,
) {
    val photo = LocalWallpaperImage.current != null
    val base = LocalGlassColors.current.wallpaperSolid
    val color = if (photo) base.copy(alpha = WALLPAPER_FADE_PHOTO_ALPHA) else base
    val plateau = if (edge == VeilEdge.Top) height - fadeTail else fadeTail
    val stops = if (edge == VeilEdge.Top) {
        arrayOf(0f to color, (plateau / height) to color, 1f to color.copy(alpha = 0f))
    } else {
        arrayOf(0f to color.copy(alpha = 0f), (plateau / height) to color, 1f to color)
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .background(Brush.verticalGradient(*stops)),
    )
}
