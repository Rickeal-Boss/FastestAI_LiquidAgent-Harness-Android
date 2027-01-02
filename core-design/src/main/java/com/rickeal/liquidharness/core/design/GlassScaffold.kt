package com.rickeal.liquidharness.core.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.liquid.LocalBackdrop
import com.rickeal.liquidharness.core.design.liquid.backdrops.layerBackdrop
import com.rickeal.liquidharness.core.design.liquid.backdrops.rememberLayerBackdrop
import kotlin.math.roundToInt

/**
 * 自定义壁纸图层（Wave 9 需求 3b）：app 层（LiquidAgentApp）按 DataStore 路径解码后
 * 在根组合 provide，7 个业务屏的 [GlassScaffold] 经默认参数取用 —— feature 屏的
 * 签名与调用点零改动。null = 使用程序化壁纸（三色渐变 + 光斑场）。
 *
 * 用 [staticCompositionLocalOf]：换壁纸整个生命周期只发生两三次（选图 / 恢复默认 /
 * 冷启动），「值变化 → 整棵子树重组」的代价可以接受，换来的是读取处零开销。
 * 解码缓存刻意放在 app 根组合的 `remember` 里，不做进程级单例 —— 组合销毁后
 * Bitmap 交给 GC，泄漏面更小。
 */
val LocalWallpaperImage: ProvidableCompositionLocal<ImageBitmap?> =
    staticCompositionLocalOf { null }

/**
 * W136（P2-2 壁纸状态机）：自定义壁纸**解码进行中**标记。app 根组合在
 * `LaunchedEffect` 解码窗口内置 true —— 没有它，「uri 已写盘但位图未就绪」的窗口期
 * 会被消费方（设置页壁纸行）误读成「解码失败」。
 */
val LocalWallpaperDecoding: ProvidableCompositionLocal<Boolean> =
    staticCompositionLocalOf { false }

/**
 * 底部悬浮坞的**占位高度**（2026-09-26「Tab 悬浮叠层」需求）。
 *
 * app 层把页签从独立布局槽改为**悬浮叠层**（Box 覆盖在 NavHost 之上，对齐参考设计的
 * "页签叠在页面上"形态）后，页面内容会延伸到页签区域底下 —— 本地值告诉各屏底部要让
 * 出多少。单值 **84dp** = 条高 64 + 上下 padding 10×2（锚定 [LiquidBottomTabs] 面板的
 * 实际组成，改那边必须同步 app 层提供点）；宽屏（GlassNavRail）/ 顶部条形态无底栏坞，
 * provide 默认 0.dp；[GlassScaffold] 内部也用它抬升 FAB / snackbar 槽位。
 *
 * 两种合法消费槽位（按槽位分工，**同槽不得混用叠加 / 双算**；两槽可同页并存）：
 *  ① **滚动内边距槽**（contentPadding / 尾部 padding，在滚动容器**之内**，读本值 84dp）：
 *     末尾条目能滚出玻璃条，玻璃底下透出滚过的内容与壁纸（refraction 实时跟随，叠层保留）——
 *     现役各列表页的 contentPadding 尾留白用这个；
 *  ② **视口内缩槽**（挂在滚动容器自身的 padding 上，W222 统一口径，读 [TabDockCollapsedOverlay] 66dp）：
 *     收起态玻璃单钮是实心、不透内容，末卡行内控件（删除钮 / 开关）不许渲染在它后面 ——
 *     列表页视口统一读 [TabDockCollapsedOverlay]（收起态专用，与本案 84dp 面板带分态分工）。
 */
val LocalBottomBarOverlay: ProvidableCompositionLocal<Dp> =
    staticCompositionLocalOf { 0.dp }

/**
 * 坞**收起态**视口让位（W222 单源化）：`TabDockButtonSize + TabDockButtonBottomMargin`
 * （56 + 10 = 66dp，锚定 TabDockHost 单钮实占位；单源派生，改任一基础常量本值自动跟随）。
 *
 * 双态双语义契约（与 [LocalBottomBarOverlay] 交叉引用）：
 *  - 收起态 = 玻璃**单钮**（实心、不透内容）⇒ 消费在**滚动容器视口**上（padding 挂在
 *    verticalScroll / LazyColumn 之前）：内容不渲染在按钮后面，末卡控件滚到底天然露出；
 *  - 展开态 = 玻璃**面板条**（透出滚过的内容，叠层语义）⇒ 由 [LocalBottomBarOverlay]
 *    （84dp）在**滚动内边距**上让位 —— 面板带不读本常量；本常量也不覆盖面板（展开态
 *    视口只内缩到单钮线，面板带与本值的 18dp 差值按叠层由玻璃折射穿过，真机批验收项）。
 *
 * W222 起列表页视口内缩统一读本常量（设置 / 技能 / 用量 / MCP 两页 / 记忆 / 工具 /
 * 沙箱 / 端点两页）；DiagnosticsScreen（外层 padding=overlay 形态本就对）与
 * ChatInputSlot（自有贴坞插值）除外。
 */
val TabDockCollapsedOverlay = TabDockButtonSize + TabDockButtonBottomMargin

/**
 * 顶部悬浮页签条的**占位高度**（W89：横屏手机的一级导航改成顶部横条）。
 *
 * 与 [LocalBottomBarOverlay] 同族、方向相反：app 层 `MainShell` 在
 * `WindowSizeClass.tabBarPlacement() == Top` 时 provide 该高度，其余形态 provide
 * 默认 0.dp。当前取值 **72dp** = 条高 64 + 上下外层内边距 4×2（底部条是 84dp =
 * 64 + 10×2）。两处数值必须与 `GlassNavBar` 的 `verticalPadding` **手工同源**，
 * 改任一侧必须同步另一侧 —— 横屏只压内边距、不动 64dp 条高，是因为 344dp 的窗口
 * 高度里 84dp 会把空态挤掉半屏（真机实测），而 64dp 的条高是形态本身。
 *
 * 消费方式与底部条**刻意不同**：底部条是"内容从玻璃底下穿过"，所以只加在
 * **滚动内边距**上；顶部条则直接把 `GlassScaffold` 的整列下移（顶栏与内容一起），
 * 理由是横屏高度本就紧张（308dp），再让内容钻到条下面会让首条消息被永久遮住一截，
 * 且顶部条没有"滚出去"的出路。
 */
val LocalTopBarOverlay: ProvidableCompositionLocal<Dp> =
    staticCompositionLocalOf { 0.dp }

/**
 * 玻璃骨架。壁纸铺底 → 顶栏 → 内容 → 底栏 → FAB / Snackbar 浮层。
 * 刻意不用 material3 的 Scaffold：我们需要壁纸贯穿整个层级，且 inset 由调用方决定。
 *
 * 壁纸那一层经 [layerBackdrop] 录制进 LayerBackdrop 的 GraphicsLayer 并通过
 * `LocalBackdrop` 下发 —— 这是所有玻璃节点（`liquidGlass`）「真实背景模糊 /
 * 折射」的唯一来源（旧的玻璃背景录制实现已随死代码清理移除）。
 *
 * [wallpaperImage] 是自定义壁纸的显式覆盖点：默认取 [LocalWallpaperImage]（app 根
 * 组合下发），透传给默认的 [GlassWallpaper]。传 null 强制用程序化壁纸（预览场景）。
 * 注意默认 wallpaper lambda 引用了前置参数 —— Kotlin 允许默认值引用排在它之前的参数，
 * 这正是「参数透传」与「调用点零改动」能同时成立的原因。
 */
@Composable
fun GlassScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    wallpaperImage: ImageBitmap? = LocalWallpaperImage.current,
    wallpaper: @Composable () -> Unit = {
        GlassWallpaper(modifier = Modifier.fillMaxSize(), backgroundImage = wallpaperImage)
    },
    contentWindowInsets: WindowInsets = WindowInsets(0, 0, 0, 0),
    content: @Composable (PaddingValues) -> Unit,
) {
    // 新液态玻璃引擎的背景源：壁纸被录进 LayerBackdrop 的 GraphicsLayer，
    // 所有 drawBackdrop 节点（即 liquidGlass）从这里取背景做模糊/折射。
    // 不下发它玻璃就拿不到壁纸，会退化成「无背景的纯色半透明面板」。
    val layerBackdrop = rememberLayerBackdrop()
    // 悬浮页签占位（COMPACT 下 84dp，见 LocalBottomBarOverlay KDoc）：
    // 抬升 FAB / snackbar 槽位 + 下发 content 的默认 bottom padding。
    val overlay = LocalBottomBarOverlay.current
    // 顶部页签条占位（W89，横屏手机）：整列下移，见 LocalTopBarOverlay KDoc。
    val topOverlay = LocalTopBarOverlay.current
    // 键盘可见性：只服务 snackbar 槽位（状态卡不能被 IME 盖住，见下方 Box 的注释）。
    // 必须先把 WindowInsets 实例取出来，再在 derivedStateOf 的普通 lambda 里读 getBottom
    // —— `WindowInsets.ime` 是 @Composable @ReadOnlyComposable，直接放进 lambda 会编不过。
    val density = LocalDensity.current
    val imeInsets = WindowInsets.ime
    val imeVisible by remember(imeInsets, density) {
        derivedStateOf { imeInsets.getBottom(density) > 0 }
    }
    CompositionLocalProvider(
        LocalBackdrop provides layerBackdrop,
    ) {
        Box(modifier = modifier.fillMaxSize()) {
            // 壁纸层：内容录制进背景图层，供玻璃节点取用（本身观感不变）。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(layerBackdrop),
            ) {
                wallpaper()
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topOverlay)
                    .windowInsetsPadding(contentWindowInsets),
            ) {
                topBar()
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    content(PaddingValues(bottom = overlay))
                }
                bottomBar()
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    // 三键导航下导航栏高 48dp，只靠 20.dp 的 bottom padding 会让 FAB
                    // 约 28dp 落进导航栏区域：视觉上被压住，点击也容易被导航栏吃掉。
                    // navigationBarsPadding() 必须在 .padding(...) 之前 —— 先让出系统
                    // 导航区，再在剩余空间里加设计给的 20dp 边距。
                    // + overlay：悬浮页签占位（2026-09-26）—— FAB 不再压在页签底下。
                    .navigationBarsPadding()
                    .padding(end = 20.dp, bottom = 20.dp + overlay)
                    .windowInsetsPadding(contentWindowInsets),
            ) {
                floatingActionButton()
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    // 键盘弹起时状态卡必须跟着上浮（2026-10-30 真机实测缺陷）：
                    // 原先只有 `padding(bottom = 104.dp + overlay)`，而 104+84dp 的落点
                    // 在键盘区域**之内** ⇒ 错误卡被 IME 完全盖住。真机现场：发送一个
                    // 会 302 的请求，uiautomator 里能读到「本次请求失败：…(HTTP 302)」，
                    // 但截图上一个字都看不见 —— 用户会以为「点了发送什么都没发生」。
                    // 键盘可见时改垫 12dp（贴在键盘上沿），不再叠加页签占位：
                    // 页签此时已被键盘完全遮住，再垫 84dp 只会让卡片飘在半空。
                    .padding(bottom = if (imeVisible) 12.dp else 104.dp + overlay)
                    .imePadding(),
            ) {
                snackbarHost()
            }
        }
    }
}

/**
 * 程序化壁纸：**纯色底**（2026-09-26 用户需求：默认只米白色）。必须铺满 Scaffold 底层。
 *
 * [backgroundImage] 非空时**完全替换**背景（同日需求：照片不再与光斑层混合）：
 * 画照片本身 + 一层主题感知的**护读 scrim**（W136 P2-1，五份外审共识：照片壁纸可由
 * 用户任选后，「文字可读性交给照片本身」不再成立 —— 极端测试图上空态文字 1.72:1、
 * 卡片文字 3.07~4.11:1）。scrim 取 [wallpaperSolid] 同源色，顶/底重、中间轻：
 * 数值见 [wallpaperScrimEdgeAlpha] / [wallpaperScrimCenterAlpha]
 * （WCAG 模型判据见 WallpaperScrimContrastTest，含纯黑/纯白极端档）。
 * 照片层依旧在 `layerBackdrop` 录制范围内，玻璃节点的模糊/折射照常取到它。
 * drawImage 是 [androidx.compose.ui.graphics.drawscope.DrawScope] 的**成员函数**，
 * 在 DrawWithContent 的接收者作用域内直接可用，无需 import。
 *
 * ⚠️ 历史申报：旧实现 = 三色渐变 + 7 色光斑场（供折射"内容"）+ 照片模式的
 * scrim 罩层。用户裁定光斑彩色背景整体去除、默认只米白 —— 光斑层不再恢复；
 * W136 的 scrim 是**护读下限**（可读性），不是装饰层，与旧色温层动机不同。
 * [solidColor] 独立成参数（默认按深浅色取米白 / 深底），预览或特殊容器可覆盖。
 */

/**
 * 照片态护读 scrim：顶/底峰值 alpha（深浅色分档，WCAG 模型判据钉值）。
 * W137（三席复审 C1）：档位按**纯黑/纯白极端底**复校。W138（三席复审 P3-6）：
 * W137 记「浅色 4.66」系 cream 误取 (247,243,232) —— wallpaperSolid 实值
 * 0xFFF6F1E4=(246,241,228)，订正后浅色 0.52 对纯黑底 ink **4.57:1**（0.50 仅 4.27）；
 * 深色 0.62 对纯白底白字 **4.90:1**。
 */
internal fun wallpaperScrimEdgeAlpha(isDark: Boolean): Float = if (isDark) 0.62f else 0.52f

/**
 * 照片态护读 scrim：中间谷值 alpha（容器路径主文本 ≥4.5:1 的最低档）。
 * W138（三席复审 C1）：浅色 0.40→**0.46**（真实渐变卡底六格最劣 4.66）、深色 0.55→0.60。
 * W141（用户字面裁决 W139-ⓓ-1 杠杆①）：卡片路径弱文本 muted/subtle 仍 <4.5 ⇒ center
 * **浅 0.46→0.67 / 深 0.60→0.90**（报告给 ≥0.67/≥0.89；实跑 0.89 深色 subtle 4.471 仍差
 * 0.03 ⇒ 取满足 AA 的最小实值 0.90）。复算六格卡底最劣：浅 muted 5.71 / subtle 4.53、
 * 深 muted 7.41 / subtle 4.54 ✓，ⓓ 销账（cardWeakText... 改 ≥4.5 正控）。
 * 副作用（如实登记）：无实底 ULTRA_THIN 深色 subtle 4.53 —— photoGuard 实底仍在，
 * 「无实底」负控改钉旧档 0.60（保判据非恒真），见 WallpaperScrimContrastTest。
 */
internal fun wallpaperScrimCenterAlpha(isDark: Boolean): Float = if (isDark) 0.90f else 0.67f

@Composable
fun GlassWallpaper(
    modifier: Modifier = Modifier,
    backgroundImage: ImageBitmap? = null,
    // W131：默认色收敛到 GlassColorScheme.wallpaperSolid 单源（浅 #F6F1E4 / 深 #0B1020，
    // 与旧 if/else 逐字节同值）—— 设置页渐隐层取同一字段，渐隐带与壁纸无缝。
    solidColor: Color = LocalGlassColors.current.wallpaperSolid,
) {
    val isDark = LocalGlassColors.current.isDark
    Box(
        modifier = modifier
            .drawWithCache {
                // W137（三席复审 U1）：scrim Brush 在 cache 阶段构建一次 —— 放在
                // onDrawBehind 内会每帧分配 ~8-10 个对象（照片态全屏每帧都画，
                // 60fps 下 ≈500 对象/秒稳态 GC 压力）。isDark/solidColor 是组合期
                // 捕获值，主题切换 → 重组 → modifier 新实例 → cache 重建，正确性不变。
                val scrim = if (backgroundImage != null) {
                    Brush.verticalGradient(
                        0f to solidColor.copy(alpha = wallpaperScrimEdgeAlpha(isDark)),
                        0.5f to solidColor.copy(alpha = wallpaperScrimCenterAlpha(isDark)),
                        1f to solidColor.copy(alpha = wallpaperScrimEdgeAlpha(isDark)),
                    )
                } else {
                    null
                }
                // W138（三席复审 U5）：dstSize 一并提进 cache 阶段 —— 放 onDrawBehind 内
                // 每帧分配 IntSize（照片态全屏 60fps 稳态 GC 压力，与 scrim Brush 同理）。
                val dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
                onDrawBehind {
                    if (backgroundImage != null) {
                        // 照片层直接铺满画布（dstSize 显式拉伸 —— 不裁剪，与旧行为
                        // 一致；导入时降采样已按屏幕最长边归一）。
                        drawImage(
                            image = backgroundImage,
                            dstOffset = IntOffset.Zero,
                            dstSize = dstSize,
                            filterQuality = FilterQuality.Medium,
                        )
                        // W136 P2-1 护读 scrim：与照片无关的中性渐变（顶/底重、中间轻），
                        // 单源取 wallpaperSolid —— 深色主题压暗、浅色主题提亮。
                        // W138（三席复审 P3-3/U6）：构建条件与判空同源，去掉 `!!`。
                        scrim?.let(::drawRect)
                    } else {
                        drawRect(solidColor)
                    }
                }
            },
    )
}
