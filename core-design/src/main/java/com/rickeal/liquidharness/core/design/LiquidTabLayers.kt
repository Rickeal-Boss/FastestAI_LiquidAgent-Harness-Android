package com.rickeal.liquidharness.core.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.rickeal.liquidharness.core.design.liquid.Backdrop
import com.rickeal.liquidharness.core.design.liquid.backdrops.LayerBackdrop
import com.rickeal.liquidharness.core.design.liquid.backdrops.layerBackdrop
import com.rickeal.liquidharness.core.design.liquid.backdrops.rememberCombinedBackdrop
import com.rickeal.liquidharness.core.design.liquid.drawBackdrop
import com.rickeal.liquidharness.core.design.liquid.effects.blur
import com.rickeal.liquidharness.core.design.liquid.effects.lens
import com.rickeal.liquidharness.core.design.liquid.effects.vibrancy
import com.rickeal.liquidharness.core.design.liquid.highlight.Highlight
import com.rickeal.liquidharness.core.design.liquid.interactive.DampedDragAnimation
import com.rickeal.liquidharness.core.design.liquid.interactive.InteractiveHighlight
import com.rickeal.liquidharness.core.design.liquid.shapes.Capsule
import com.rickeal.liquidharness.core.design.liquid.shadow.InnerShadow
import kotlinx.coroutines.CoroutineScope
import kotlin.math.roundToInt

/** ⑧ 底缘 rim 柔化半径（起步值，真机校准）：下偏 [InnerShadow] 压暗底缘内侧。 */
internal val RIM_SOFTEN_RADIUS = 8.dp

/** ⑧ 底缘 rim 柔化强度（起步值，真机校准）。 */
internal const val RIM_SOFTEN_ALPHA = 0.5f

/** 按压高光（白色径向）：中心跟随胶囊当前位置；reduceMotion 进 remember key。 */
@Composable
internal fun rememberTabHighlight(
    animationScope: CoroutineScope,
    reduceMotion: Boolean,
    dampedDragAnimation: DampedDragAnimation,
    tabsCount: Int,
    isLtr: Boolean,
    tabWidthState: MutableFloatState,
): InteractiveHighlight = remember(animationScope, reduceMotion) {
    InteractiveHighlight(
        animationScope = animationScope,
        reduceMotion = reduceMotion,
        position = { size, _ ->
            // 与胶囊 translationX 同一套钳制（见 CapsuleLayer 的 renderValue 注释）。
            val v = dampedDragAnimation.value.coerceIn(0f, (tabsCount - 1).toFloat())
            Offset(
                if (isLtr) {
                    (v + 0.5f) * tabWidthState.floatValue
                } else {
                    size.width - (v + 0.5f) * tabWidthState.floatValue
                },
                size.height / 2f,
            )
        },
    )
}

/**
 * 拖动期可见行高亮跟随胶囊当前位置（非拖动期恒等 currentIndex，derivedStateOf 只在
 * roundToInt 跨格时变化）。有意引入的拖动期视觉变更（「双重叠加态」回归的修复）。
 */
@Composable
internal fun rememberTabHighlightIndex(
    dampedDragAnimation: DampedDragAnimation,
    currentIndex: () -> Int,
    tabsCount: Int,
): State<Int> = remember(dampedDragAnimation) {
    derivedStateOf {
        if (dampedDragAnimation.isDragging) {
            dampedDragAnimation.value.roundToInt().coerceIn(0, tabsCount - 1)
        } else {
            currentIndex()
        }
    }
}

/**
 * 两行（可见 / 回显）共用页签内容：回显行全格参与折射缩放；可见行仅「选中格且胶囊压在其上」
 * （2026-09-26 裁定：其余格恒不缩放）。
 */
@Composable
internal fun RowScope.LiquidTabRowContent(
    tabs: List<TabSpec>,
    highlightIndex: () -> Int,
    currentIndex: () -> Int,
    compactTabs: Boolean,
    isEchoRow: Boolean,
    onTabClick: (Int) -> Unit,
) {
    tabs.forEachIndexed { index, tab ->
        LiquidBottomTab(
            tab = tab,
            selected = index == highlightIndex(),
            // onSelected 在用户动作位点直发（非收集器）——见收集器处注释。
            // 点当前页签时 currentIndex 不变、onSelected 照发，由调用方的
            // "destination != selected" 守卫去重。
            onClick = { onTabClick(index) },
            showLabel = !compactTabs,
            scaleWithPress = if (isEchoRow) {
                true
            } else {
                // 注册条件 = 真选中格 **且** 胶囊压在其上（非拖动时
                // highlightIndex == currentIndex，按压选中页签即成立）；
                // 拖动经过未选中格 ⇒ 不缩放（黑色内容恒定，2026-09-26 裁定）。
                index == currentIndex() && index == highlightIndex()
            },
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * 第 1 层：滑动指示面板（玻璃条）—— Row + Capsule + vibrancy/blur(8)/lens(24,24)。
 * ⑧ 底缘 rim 柔化见 [RIM_SOFTEN_RADIUS]（起步值，真机校准）。
 */
@Composable
internal fun LiquidTabPanelLayer(
    tabsContent: @Composable RowScope.(Boolean) -> Unit,
    dampedDragAnimation: DampedDragAnimation,
    wallpaperBackdrop: Backdrop,
    config: GlassConfig,
    thick: GlassMaterialSpec,
    colors: GlassColorScheme,
    interactiveHighlight: InteractiveHighlight,
) {
    // W128：三档预设（通透/均衡/浓郁）必须在页签面板上生效 —— blur/lens 同口径乘算。
    val preset = GlassPresetOverride.preset
    CompositionLocalProvider(
        LocalLiquidBottomTabScale provides { registered ->
            if (registered) {
                lerp(1f, 1.2f, dampedDragAnimation.pressProgress) *
                    dampedDragAnimation.scaleY
            } else {
                1f
            }
        }
    ) {
        Row(
            Modifier
                // 无障碍分组：TalkBack 把整行当一组页签播报，配合每个页签的 selected
                // 才有「第 N 项，已选中，共 M 项」的语义。
                .selectableGroup()
                .drawBackdrop(
                    backdrop = wallpaperBackdrop,
                    shape = { Capsule },
                    effects = {
                        if (config.enableBackdropBlur) {
                            vibrancy(saturation = TabVibrancySaturation)
                            blur(8f.dp.toPx() * preset.blurK)
                            lens(
                                refractionHeight = 24f.dp.toPx() * preset.refractionK,
                                refractionAmount = 24f.dp.toPx() * preset.refractionK,
                            )
                        }
                    },
                    layerBlock = {
                        // 按压时整条面板微微放大（相对宽度归一化，避免宽屏拉过头）。
                        val progress = dampedDragAnimation.pressProgress
                        val scale = lerp(1f, 1f + 16f.dp.toPx() / size.width, progress)
                        scaleX = scale
                        scaleY = scale
                    },
                    // W132 柔光波：底栏面板补显式双层影（PANEL 档，accent 蓝低 α halo）——
                    // 此前本层无 shadow 参数，靠默认缺席（无影）。
                    shadow = { glassPanelShadow(colors, 1f) },
                    onDrawSurface = {
                        if (config.enableBackdropBlur) {
                            // 正常路径：THICK 底色纵向渐变（W125：两端补亮/暗档 ⇒ 栏内有可见梯度）。
                            // W128：再叠一次 alphaK ⇒ 通透 0.23 / 均衡 0.36 / 浓郁 0.56，三档通透率可辨。
                            // ⚠️ 二次乘算为**有意**（W128 派单卡明写「底色 alpha ×alphaK²」）：
                            // thick = GlassMaterials.of(THICK) 出口已乘过一次 alphaK，此处再乘是
                            // 页签层专属的通透率放大；改 GlassMaterials.of() 或预设 alphaK 会双倍
                            // 变化 —— GlassMaterialPresetTest 只测 of() 出口，本层无独立 JVM 判据。
                            val baseAlpha = thick.backgroundAlpha * preset.alphaK
                            drawRect(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.10f),
                                        colors.glassTint.copy(alpha = baseAlpha),
                                        colors.glassTintElevated
                                            .copy(alpha = (baseAlpha * 0.72f).coerceIn(0f, 1f)),
                                        Color.Black.copy(alpha = 0.06f),
                                    ),
                                    startY = 0f,
                                    endY = size.height,
                                )
                            )
                        } else {
                            // 退化路径（背景模糊关）：常驻底色，不读任何动画状态 ——
                            // 与 liquidGlass 门面「底色 + 高光」的退化承诺对齐。
                            drawRect(colors.glassTint.copy(alpha = thick.backgroundAlpha * 0.8f))
                        }
                    },
                    // ⑧ 底缘 rim 柔化（下偏内阴影压暗底缘内侧，起步值真机校准）。
                    innerShadow = {
                        InnerShadow(
                            radius = RIM_SOFTEN_RADIUS,
                            offset = DpOffset(0f.dp, RIM_SOFTEN_RADIUS),
                            alpha = RIM_SOFTEN_ALPHA,
                        )
                    },
                )
                .then(interactiveHighlight.modifier)
                .height(TabBarHeight)
                .fillMaxWidth()
                .padding(
                    // ⚠️ 纵向必须**推导**，不能写 TabPad：内容高 = TabBarHeight − 2×纵向内边距
                    // 必须恒等于 TabCapsuleHeight（第 2/3 层就是按它显式定高的）。用 * 0.5f
                    // 而非 Dp.div(Int)：Dp.times(Float) 是确定存在的运算符，编译风险为零。
                    horizontal = TabPad,
                    vertical = (TabBarHeight - TabCapsuleHeight) * 0.5f,
                ),
            verticalAlignment = Alignment.CenterVertically,
            content = { tabsContent(false) },
        )
    }
}

/**
 * 第 2 层：隐形回显行（alpha(0f) 不可见，被 layerBackdrop 录入 tabsBackdrop 并 tint 成
 * 强调色，作为第 3 层折射素材）；纯 drawWithContent，零指针事件。
 */
@Composable
internal fun LiquidTabEchoLayer(
    tabsContent: @Composable RowScope.(Boolean) -> Unit,
    dampedDragAnimation: DampedDragAnimation,
    wallpaperBackdrop: Backdrop,
    tabsBackdrop: LayerBackdrop,
    config: GlassConfig,
    thick: GlassMaterialSpec,
    colors: GlassColorScheme,
    interactiveHighlight: InteractiveHighlight,
) {
    val preset = GlassPresetOverride.preset
    CompositionLocalProvider(
        // 签名随 (Boolean) -> Float 走：回显行所有格统一按 1.2p 缩放
        //（不管 selected —— 回显行本来就是折射素材，行为逐帧不变）。
        LocalLiquidBottomTabScale provides { _ ->
            lerp(1f, 1.2f, dampedDragAnimation.pressProgress)
        }
    ) {
        Row(
            Modifier
                // 回显行不参与无障碍 / 触摸（真实交互在第 1 层与第 3 层）。
                .clearAndSetSemantics {}
                // alpha(0f) 挂在 layerBackdrop **之前**：录制时拿到的是不透明内容，
                // 上屏时整层透明 —— "屏幕上看不见、玻璃里看得见"。
                .alpha(0f)
                .layerBackdrop(tabsBackdrop)
                .drawBackdrop(
                    backdrop = wallpaperBackdrop,
                    shape = { Capsule },
                    effects = {
                        val progress = dampedDragAnimation.pressProgress
                        if (config.enableBackdropBlur) {
                            vibrancy(saturation = TabVibrancySaturation)
                            blur(8f.dp.toPx() * preset.blurK)
                            lens(
                                refractionHeight = 24f.dp.toPx() * progress * preset.refractionK,
                                refractionAmount = 24f.dp.toPx() * progress * preset.refractionK,
                            )
                        }
                    },
                    highlight = {
                        if (config.enableBackdropBlur) {
                            val progress = dampedDragAnimation.pressProgress
                            Highlight.Default.copy(alpha = progress)
                        } else {
                            // 退化路径：高光是门面退化承诺的一半，不能被 progress=0 关死。
                            Highlight.Default
                        }
                    },
                    onDrawSurface = {
                        if (config.enableBackdropBlur) {
                            // 同上：alphaK² 二次乘算为有意（见本文件上方正常路径注释）。
                            val baseAlpha = thick.backgroundAlpha * preset.alphaK
                            drawRect(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        colors.glassTint.copy(alpha = baseAlpha),
                                        colors.glassTintElevated
                                            .copy(alpha = (baseAlpha * 0.72f).coerceIn(0f, 1f)),
                                    ),
                                    startY = 0f,
                                    endY = size.height,
                                )
                            )
                        } else {
                            // 退化路径：常驻底色，不读任何动画状态。
                            drawRect(colors.glassTint.copy(alpha = thick.backgroundAlpha * 0.8f))
                        }
                    },
                )
                .then(interactiveHighlight.modifier)
                .height(TabCapsuleHeight)
                .fillMaxWidth()
                .padding(horizontal = TabPad)
                // 整层 tint 成强调色：胶囊折射看到的"发光页签"就是这层染色的内容。
                .graphicsLayer(colorFilter = ColorFilter.tint(colors.accent)),
            verticalAlignment = Alignment.CenterVertically,
            content = { tabsContent(true) },
        )
    }
}

/**
 * 第 3 层：滑动指示胶囊 —— 只挂按压高光手势（拖动在静态宿主）；背景 = 壁纸 + 回显行，
 * 唯一开色散层；layerBlock 按压缩放（速度各向异性）；正常路径不叠 THICK 底色，
 * 退化路径走常驻底色 + accent 描边。
 */
@Composable
internal fun LiquidTabCapsuleLayer(
    tabsCount: Int,
    isLtr: Boolean,
    tabWidthState: MutableFloatState,
    dampedDragAnimation: DampedDragAnimation,
    wallpaperBackdrop: Backdrop,
    tabsBackdrop: LayerBackdrop,
    config: GlassConfig,
    thick: GlassMaterialSpec,
    colors: GlassColorScheme,
    interactiveHighlight: InteractiveHighlight,
) {
    Box(
        Modifier
            .padding(horizontal = TabPad)
            .graphicsLayer {
                // 渲染值钳制（2026-09-24 Wave 6）：把 value 限回页签区间再参与定位。
                // TabSwitch 改临界阻尼后弹簧本身不再过冲，这是**防御层**——将来若有人把
                // 规格改回欠阻尼，钳制保证胶囊永不画出玻璃条两端。正常路径恒等变换，零开销。
                val renderValue = dampedDragAnimation.value
                    .coerceIn(0f, (tabsCount - 1).toFloat())
                translationX =
                    if (isLtr) {
                        renderValue * tabWidthState.floatValue
                    } else {
                        size.width - (renderValue + 1f) * tabWidthState.floatValue
                    }
            }
            // ⚠️ 这里**只保留** interactiveHighlight.gestureModifier（按压高光）——拖动手势
            // 已迁到静态宿主。高光手势留在胶囊上是**有意的**：胶囊当前所在格 = 旧实现的
            // 抓取区域，保证"按当前页签才出高光"与旧行为一致。
            .then(interactiveHighlight.gestureModifier)
            .drawBackdrop(
                backdrop = rememberCombinedBackdrop(wallpaperBackdrop, tabsBackdrop),
                shape = { Capsule },
                effects = {
                    val progress = dampedDragAnimation.pressProgress
                    if (config.enableBackdropBlur) {
                        val refractionK = GlassPresetOverride.preset.refractionK
                        lens(
                            refractionHeight = 10f.dp.toPx() * progress * refractionK,
                            refractionAmount = 14f.dp.toPx() * progress * refractionK,
                            chromaticAberration = true,
                        )
                    }
                },
                highlight = {
                    if (config.enableBackdropBlur) {
                        val progress = dampedDragAnimation.pressProgress
                        Highlight.Default.copy(alpha = progress)
                    } else {
                        // 退化路径：高光常驻，不随按压（与回显行同一处理）。
                        Highlight.Default
                    }
                },
                shadow = {
                    // W132 柔光波：指示胶囊改静态双层（SEGMENT 档），不再按压才出影
                    //（裁决 ⑧；按压高光/缩放/折射反馈保持原样）。
                    glassSegmentedShadow(colors, 1f)
                },
                innerShadow = {
                    val progress = dampedDragAnimation.pressProgress
                    InnerShadow(radius = 8f.dp * progress, alpha = progress)
                },
                layerBlock = {
                    // 速度各向异性：拖得快沿运动方向拉长、垂直方向压扁。
                    scaleX = dampedDragAnimation.scaleX
                    scaleY = dampedDragAnimation.scaleY
                    val velocity = dampedDragAnimation.velocity / 10f
                    scaleX /= 1f - (velocity * 0.75f).coerceIn(-0.2f, 0.2f)
                    scaleY *= 1f - (velocity * 0.25f).coerceIn(-0.2f, 0.2f)
                },
                onDrawSurface = {
                    val progress = dampedDragAnimation.pressProgress
                    if (config.enableBackdropBlur) {
                        drawRect(
                            if (colors.isDark) {
                                Color.White.copy(alpha = 0.10f)
                            } else {
                                Color.Black.copy(alpha = 0.10f)
                            },
                            alpha = 1f - progress,
                        )
                        drawRect(Color.Black.copy(alpha = 0.03f * progress))
                    } else {
                        // 退化路径：常驻底色 + accent 描边（不依赖折射链，不读 pressProgress）。
                        drawRect(colors.glassTint.copy(alpha = thick.backgroundAlpha * 0.8f))
                        val capsuleRadius = minOf(size.width, size.height) / 2f
                        drawRoundRect(
                            color = colors.accent.copy(alpha = 0.35f),
                            cornerRadius = CornerRadius(capsuleRadius, capsuleRadius),
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                },
            )
            .height(TabCapsuleHeight)
            .fillMaxWidth(1f / tabsCount),
    )
}
