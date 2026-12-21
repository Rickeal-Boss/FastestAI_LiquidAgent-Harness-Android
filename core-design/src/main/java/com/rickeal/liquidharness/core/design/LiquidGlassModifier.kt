package com.rickeal.liquidharness.core.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import com.rickeal.liquidharness.core.design.liquid.BackdropEffectScope
import com.rickeal.liquidharness.core.design.liquid.EmptyBackdrop
import com.rickeal.liquidharness.core.design.liquid.LocalBackdrop
import com.rickeal.liquidharness.core.design.liquid.drawBackdrop
import com.rickeal.liquidharness.core.design.liquid.effects.blur
import com.rickeal.liquidharness.core.design.liquid.effects.lens
import com.rickeal.liquidharness.core.design.liquid.effects.vibrancy
import com.rickeal.liquidharness.core.design.liquid.highlight.Highlight
import com.rickeal.liquidharness.core.design.liquid.highlight.HighlightStyle
import com.rickeal.liquidharness.core.design.liquid.platform.LiquidGlassCapabilities
import com.rickeal.liquidharness.core.design.liquid.shadow.InnerShadow
import com.rickeal.liquidharness.core.design.liquid.shadow.Shadow
import com.rickeal.liquidharness.core.design.liquid.shapes.Capsule
import kotlin.random.Random

/**
 * vibrancy 的饱和度系数。
 * Kyant0 默认 1.5，但我们的壁纸是浅色渐变 + 光斑（不是照片），
 * 1.5 会把浅色推成荧光色。降到 1.22 —— 提鲜但不失真。
 *
 * 全仓只有这一份（`LiquidBottomTabs.kt` 用的是同一个字面量，但它自带在 KDoc 里说明；
 * 同包再声明一份 internal 同名常量会直接编译冲突）。
 */
private const val VibrancySaturation = 1.22f

/** 玻璃本体噪点数量（与旧 buildNoisePoints 一致）。 */
private const val NOISE_POINT_COUNT = 150

/**
 * 染色玻璃填充 alpha **上限**（W132 用户裁决 → W135 柔光波 ⑥ 通透感重定）：
 * **跳过**材质 `backgroundAlpha`（含预设档 alphaK）—— 染色底不随材质厚薄/三预设档
 * 洗成粉彩（行为入判据钉）；仍乘 `safeIntensity`（全局「玻璃质感强度」滑条对染色件
 * 照常生效）。`tint` 自带更低 alpha 时按自带值（GlassChip 淡染 0.20 走此径，见
 * drawGlassSurface 的 `minOf`），不透明容器色（GlassButton tintPair）按本上限填充。
 * 0.92 → **0.88**（柔光波 ⑥）：染色底改纵向渐变（顶 +8% 白 / 底 −8% 黑，
 * [tintLighten]/[tintDarken]）后重算六组三端对比度全档 ≥4.61，钉值见 GlassTintPairTest。
 */
internal const val GLASS_TINT_FILL_ALPHA = 0.88f

/**
 * 染色玻璃**禁用态**填充强度（W131 P2）：GlassButton/GlassIconButton 禁用时
 * `intensity` 降到本值 ⇒ 填充 alpha = 0.88 × 0.6 = 0.528，视觉上「褪色」表意。
 * 内容色**不能**跟着降 alpha（旧走 onGlassSubtle：浅 4.29:1 / 深 2.66:1 双双跌破
 * 阈值，深色连 3:1 都不到）—— 禁用染色按钮的内容色改走 onGlass（浅=墨字 / 深=白字，
 * 双主题 × 三角色复合全档 ≥4.5，GlassTintPairTest 禁用态判据钉值）。
 * 判据引用本常量算复合底色 —— 改值即判红。
 */
internal const val GLASS_TINT_DISABLED_INTENSITY = 0.6f

/**
 * **液态玻璃主入口**（新引擎）。
 *
 * 四层绘制顺序（这是"像液态玻璃"的必要条件，缺一层就退回磨砂塑料观感）：
 *  1. **背景**：由 [LocalBackdrop] 提供的壁纸，先过 `vibrancy` 提鲜 → `blur` 磨平 →
 *     `lens` **折射**（按圆角矩形 SDF 弯折采样坐标，边缘形成厚度渐变带）
 *  2. **玻璃本体**（onDrawSurface）：半透明底色渐变 + 噪点，压在背景之上
 *  3. **内容**（drawContent）：文本 / 图标，**永远清晰**，不被模糊
 *  4. **前景**：AGSL 方向性高光 + 内描边 + 内阴影
 *
 * 与之对比，旧实现只有「blur + 多遍同心描边假高光」，没有折射也没有色散 ——
 * 这就是"和液态玻璃完全没法沾边"的根因。
 *
 * @param refraction 是否开启折射。这是液态玻璃的核心，默认开。
 *   API 31~32（无 AGSL）自动降级为纯 blur，不崩。
 * @param dispersion 是否开启**色散**（RGB 分离 → 边缘彩虹色带）。
 *   默认**关**：色散是"这真的是玻璃"的最强视觉信号，Kyant0 在 Tabs / Slider /
 *   Toggle 上都开了，但一次要 **7 次采样**（约 7 倍开销）。默认开等于"没显式传就
 *   悄悄吃掉 7 倍"，只有**小面积**控件扛得住 —— 大面积容器与列表 item 一律关。
 *   需要色散的极小控件显式传 `true`（Slider / Switch 的 thumb 不走本参数，它们直接
 *   在 `effects {}` 里写 `lens(..., chromaticAberration = true)`）。
 * @param pressProgress 按压进度 0~1 的**取值函数**。这是"液态"手感的关键一半 ——
 *   静态看是玻璃，**按下去会变实**（模糊减弱、折射增强、高光变亮），
 *   对应 Kyant0 各组件里 `blur(8f.dp * (1f - progress))` + `lens(... * progress)` 的写法。
 *   默认 `{ 0f }` 表示无按压。
 *
 *   ⚠️ **必须是 lambda，不能是 Float**：按压进度来自 `Animatable.value` /
 *   `animateFloatAsState`，都是 snapshot state。如果在**调用点**直接读成 Float，
 *   就是**组合期订阅** —— 按下/拖拽动画每帧会重组整个 composable（顶栏里
 *   还有标题 + 多个 action 图标）。lambda 让我们把读取推迟到 `effects {}` /
 *   `highlight {}` 的**绘制期**，每帧只失效绘制，不重组。
 *   调用点写法：`pressProgress = { interactiveHighlight.pressProgress }`。
 * @param shapeOverride 形状覆盖。默认按 [cornerRadius] 生成对称圆角矩形；
 *   需要非对称圆角（如底部 sheet 只有上方两角圆）时显式传入。
 * @param capsule 用**胶囊**（[Capsule]）代替圆角矩形。
 *   Kyant0 的所有交互组件都是胶囊，这是 iOS Liquid Glass 的标志性轮廓。
 * @param blurRadius 覆盖材质的背景模糊半径。传 null 用材质自带值。
 * @param refractionHeight / [refractionAmount] 覆盖材质的折射参数。传 null 用材质自带值。
 *   Kyant0 是**逐组件**调的（Button 12/24、Slider 10/14、Toggle 5/10、Tabs 24/24），
 *   全局固定一个值是"看着不像"的原因之一。
 * @param layerBlock **跟手形变**。iOS Liquid Glass 的标志性观感是"胶囊 + 按下去会跟着手指
 *   位移/拉伸"。它直接透传给 `drawBackdrop`，在玻璃节点的最外层 `graphicsLayer` 上生效，
 *   所以位移/缩放会连内容一起动（文本不会被单独拉扯）。
 *   见 `liquid/interactive/DampedDragAnimation` 与 `InteractiveHighlight`。
 * @param overlayPanel 覆盖层面板模式（默认 **false**）。传 true 的场合：
 *   **表面恒深色的覆盖层面板** —— 左侧抽屉、工作区面板、推理参数 sheet。
 *   这些面板在浅色主题下也渲染为深灰板（THICK 玻璃 + 内 scrim + 平台 dim），
 *   常态白描边（glassBorderTop × borderAlpha，THICK = 0.72）叠在深色面板上
 *   像"贴上去的白色框"，把面板从内容里隔开。true 时：内描边顶色压到
 *   borderAlpha × 0.34、底色 × 0.5（柔化边缘峰值），高光 alpha 再乘 0.35
 *   （压制边缘方向性白光）—— 面板边缘与面板同族，不再有"白框"隔开感。
 *   默认 false：非覆盖层组件（按钮 / 卡片 / 气泡 / 页签）需要原版高白光边，
 *   那是液态玻璃观感的组成部分，不能被一并压暗 ⇒ 70+ 既有调用点零行为变化。
 * @param tint 染色玻璃底色（W132）。null（默认）= 现役中性玻璃，零回归。
 *   非空时填充换成该色（alpha 上限 [GLASS_TINT_FILL_ALPHA]，自带更低 alpha
 *   如 GlassChip 淡染 0.20 按自带值；**跳过**材质 backgroundAlpha
 *   含三预设档 alphaK —— 染色底不随材质厚薄/预设档洗成粉彩），模糊/折射/描边/
 *   高光/噪点全保留（「全量保留 Liquid glass」裁决）：彩色的是玻璃，不是塑料。
 *   调色板走 [GlassColorScheme.tintPair]（容器色按 WCAG 复合对比度反推，
 *   不复用语义色 —— 语义色直接当染料复合后跌破 4.5:1）。
 * @param glow 柔光双层影开关（W132 柔光波，默认 **true** = 按钮/胶囊/卡片/气泡/
 *   抽屉全自动继承双层光）；false = 回落单层 `spec.shadowElevation` 旧影
 *   （排除项：设置行 / 附件条等，见探路件 §3.2 范围表）。
 * @param glowTier 显式柔光档位覆盖（CARD/BUBBLE）；null = 按材质 shadowElevation 映射。
 * @param photoGuard 照片态护读实底（W139 P2-1，默认 **false**）。true = 仅当
 *   [LocalWallpaperImage] 非空（照片壁纸态）时，在玻璃底色之上、内容之下叠一层
 *   [GlassColorScheme.wallpaperSolid] × [wallpaperInputGuardAlpha] 实底（与对话守底带同源）：
 *   ULTRA_THIN（0.09）玻璃上的 onGlassSubtle / onGlassMuted 文本在极端照片 + 通透档下
 *   仅 2.44~3.32:1（真机 2.56~3.35）⇒ 实底后模型最劣 4.85（深）/ 5.83（浅）✓。
 *   只给含弱文本的 ULTRA_THIN 面传 true（输入/顶栏胶囊、未选 chip、输入框、附件条、
 *   导航项）；默认壁纸态零绘制（alpha=0）。
 */
@Composable
fun Modifier.liquidGlass(
    material: GlassMaterial = GlassMaterial.REGULAR,
    cornerRadius: Dp = GlassDefaults.RadiusLg,
    capsule: Boolean = false,
    intensity: Float = 1f,
    noise: Boolean = true,
    specular: Boolean = true,
    refraction: Boolean = true,
    dispersion: Boolean = false,
    blurRadius: Dp? = null,
    refractionHeight: Dp? = null,
    refractionAmount: Dp? = null,
    pressProgress: () -> Float = { 0f },
    shapeOverride: Shape? = null,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
    overlayPanel: Boolean = false,
    tint: Color? = null,
    glow: Boolean = true,
    glowTier: GlassGlowTier? = null,
    photoGuard: Boolean = false,
): Modifier {
    val tokens = LocalGlassTokens.current
    val colors = LocalGlassColors.current
    val config = LocalGlassConfig.current
    val backdrop = LocalBackdrop.current

    val spec = GlassMaterials.of(material)
    // 注意：remember 必须无条件调用（条件性 remember 会让重组时的缓存行为不确定），
    // 所以先无条件算出默认形状，再用 ?: 选择覆盖值。
    val defaultShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val shape = shapeOverride ?: if (capsule) Capsule else defaultShape
    // ⚠️ 刻意**不**在这里读 pressProgress：那会让调用点所在的 composable 在组合期
    // 订阅动画状态，按下/拖拽时每帧重组。读取放在下面 effects / highlight 的
    // 绘制期 lambda 里，每帧只失效绘制。
    // 逐组件覆盖优先，其次用材质自带值。
    // 折射参数全局固定一个值是"看着不像"的原因之一：Kyant0 是 Button 12/24、
    // Slider 10/14、Toggle 5/10、Tabs 24/24，各不一样。
    val effectiveBlur = blurRadius ?: spec.blurRadius
    val effectiveRefractionHeight = refractionHeight ?: spec.refractionHeight
    val effectiveRefractionAmount = refractionAmount ?: spec.refractionAmount
    val safeIntensity = (intensity * config.intensity).coerceIn(0f, 1.5f)
    val enableBackdrop = config.enableBackdropBlur
    // 折射依赖 AGSL（API 33+）；API 31~32 自动退回纯模糊，绝不硬上。
    val enableRefraction = refraction && enableBackdrop && LiquidGlassCapabilities.hasRuntimeShader
    val enableDispersion = dispersion && enableRefraction
    val enableNoise = noise && config.enableNoise
    val enableSpecular = specular && config.enableSpecular
    // 关掉「背景模糊」时**连背景都不采样**（而不是采样但不过滤）——
    // 否则玻璃会像素级透出壁纸，观感上等于玻璃消失了。
    // 这与旧引擎（enableBackdropBlur=false → 背景 Modifier 为空）语义一致，
    // 也是 UI-07 那个性能开关能被用户关掉的前提。
    val effectiveBackdrop = if (enableBackdrop) backdrop else EmptyBackdrop

    val noisePoints = rememberNoisePoints()
    // W145-F2：噪点 Path 构建缓存（组合期 remember，仅尺寸变化才重建；draw 期零分配）。
    val noisePathCache = remember { NoisePathCache() }
    // W139 P2-1：照片态护读实底 State（绘制期读，见 photoGuardColorState KDoc）。
    val photoGuardState = photoGuardColorState(photoGuard, colors)

    // W144-F1：effects 指纹 + 双 Brush 组合期缓存（实现见 GlassRenderCache.kt）——
    // 打字等纯 content 重组时 key 不变 ⇒ RenderEffect 链不重建；Brush 不每帧新建。
    val effectsKey = rememberGlassEffectsKey(
        enableBackdrop, enableRefraction, enableDispersion,
        effectiveBlur, effectiveRefractionHeight, effectiveRefractionAmount, safeIntensity,
    )
    val (surfaceFill, borderBrush) =
        rememberGlassBrushes(spec, colors, material, safeIntensity, tint, overlayPanel)

    // 柔光双层影（W132）：组合期值包 State 绘制期读 .value（ShadowElement.equals 恒等会冻结
    // 直接捕获值）；外提 helper 守 G11。
    val glowShadowState = rememberGlassShadowState(
        spec, colors, tint, safeIntensity, glow, glowTier,
    )

    return this.drawBackdrop(
        backdrop = effectiveBackdrop,
        shape = { shape },
        effects = {
            glassEffects(enableBackdrop, enableRefraction, enableDispersion,
                effectiveBlur, effectiveRefractionHeight, effectiveRefractionAmount,
                safeIntensity, pressProgress)
        },
        highlight = {
            glassHighlight(enableSpecular, pressProgress, tokens, colors,
                spec, safeIntensity, overlayPanel)
        },
        shadow = { glowShadowState() },
        innerShadow = { glassInnerShadow(tokens = tokens, colors = colors) },
        onDrawSurface = {
            drawGlassSurface(
                fillBrush = surfaceFill,
                enableNoise = enableNoise,
                noisePoints = noisePoints,
                noisePathCache = noisePathCache,
                noiseColor = colors.glassSpecular,
                noiseAlpha = (spec.noiseAlpha * safeIntensity).coerceIn(0f, 1f),
                cornerRadius = cornerRadius,
                capsule = capsule,
                photoGuardColor = photoGuardState.value,
            )
        },
        onDrawFront = {
            drawGlassBorder(
                borderBrush = borderBrush,
                tokens = tokens,
                cornerRadius = cornerRadius,
                capsule = capsule,
            )
        },
        layerBlock = layerBlock,
        effectsKey = effectsKey
    )
}

/**
 * W139 P2-1：照片态护读实底色 State（ULTRA_THIN 弱文本面）——
 * 仅 `photoGuard=true && LocalWallpaperImage 非空` 时给出 `wallpaperSolid × wallpaperInputGuardAlpha`。
 * 必须经 [rememberUpdatedState] 在**绘制期**读 `.value`：DrawBackdropElement.equals 只比
 * backdrop/exportedBackdrop ⇒ 重组不一定触发 update，直接捕获会停在首帧的 null（真机实测
 * 照片态实底不出现）；state 读在 draw 期登记 ⇒ 值变即失效重绘（与 pressProgress 同款）。
 */
@Composable
private fun photoGuardColorState(enabled: Boolean, colors: GlassColorScheme) = rememberUpdatedState(
    if (enabled && LocalWallpaperImage.current != null) colors.wallpaperSolid.copy(alpha = wallpaperInputGuardAlpha(colors.isDark)) else null,
)

/**
 * 玻璃本体（底色 / 描边）绘制用的圆角半径（px）。
 *
 * 胶囊形状必须走 `min(w, h) / 2` 分支 —— 用 [cornerRadius] 画的话，
 * 玻璃底色会是一个圆角矩形，而外层的 clip 是胶囊，四角就会露出没被填满的空隙。
 */
private fun glassCornerRadiusPx(size: Size, cornerRadiusPx: Float, capsule: Boolean): Float {
    val maxRadius = minOf(size.width, size.height) / 2f
    return if (capsule) {
        maxRadius.coerceAtLeast(0f)
    } else {
        cornerRadiusPx.coerceAtMost(maxRadius).coerceAtLeast(0f)
    }
}

/**
 * 液态按压反馈：按下时整体缩放到 pressScale 再回弹。
 * 与 `liquidGlass` 组合使用即可获得 iOS 26/27 的"果冻"手感。
 *
 * ## 三个刻意的写法（W88 订正）
 *
 * 1. **不 `by` 委托**：`by` 会在**组合期**把 State 读成 Float ⇒ 按压动画每帧重组整条
 *    modifier 链（连带调用方的 content）。这里持有 State，把 `.value` 的读取推迟到
 *    `graphicsLayer {}` 的绘制期 lambda ⇒ 每帧只失效绘制。与 `GlassSurface.kt:99-107`
 *    的既有纪律同款（那里写着「刻意不用 by 委托」，本文件此前是反例）。
 * 2. **`visibilityThreshold = 0.001f`**：`animateFloatAsState` 的 Float 默认阈值是 0.01，
 *    而本动画的量程只有 `1 - pressScale ≈ 0.035` ⇒ 最后约 29% 的行程会被阈值直接截断
 *    （表现为"回弹尾巴被砍掉一截"，真机上比数字更难察觉）。缩小到 0.001 即完整收敛。
 * 3. **按下与松开共用一条弹簧是有意的**：松手即回弹是需求本身（果冻手感的来源），
 *    不是"忘了分开两档"。不要改成按下快、松手慢的两段式 —— 那会让松手像"泄气"。
 */
@Composable
fun Modifier.liquidPress(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
): Modifier {
    val motion = LocalLiquidMotion.current
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (enabled && pressed) motion.pressScale else 1f,
        animationSpec = LiquidMotion.floatSpring(motion),
        visibilityThreshold = PRESS_VISIBILITY_THRESHOLD,
        label = "liquidPress",
    )
    return this.graphicsLayer {
        // 绘制期取值（不是组合期的 Float）：每帧只失效绘制，不重组。
        val s = scale.value
        scaleX = s
        scaleY = s
    }
}

/**
 * 按压缩放动画的收敛阈值（见 [liquidPress] 的 KDoc 第 2 条）。
 * 0.001 相对 0.035 的量程 ≈ 2.9% ⇒ 视觉上完整收敛，又不会为了追最后一位小数多跑几帧。
 */
private const val PRESS_VISIBILITY_THRESHOLD = 0.001f

/**
 * [liquidGlass] 的高光配方（外提，行数闸门 G11）。逐字等价于原内联 lambda：
 * `enabled == false` ⇒ null（不画高光）。
 */
private fun glassHighlight(
    enabled: Boolean,
    pressProgress: () -> Float,
    tokens: GlassTokens,
    colors: GlassColorScheme,
    spec: GlassMaterialSpec,
    safeIntensity: Float,
    overlayPanel: Boolean,
): Highlight? = if (!enabled) {
    null
} else {
    // 同 effects：绘制期读取。
    val press = pressProgress().coerceIn(0f, 1f)
    Highlight(
        // 按压时高光带变宽变亮 —— 玻璃被压时边缘反射更强
        width = tokens.highlightStrokeWidth * (1f + press * 0.6f),
        alpha = 1f,
        style = HighlightStyle.DefaultStyle.copy(
            color = colors.glassSpecular.copy(
                // 覆盖层面板再乘 0.35：深色面板上的方向性白光会勾勒出
                // "白框"边缘（与内描边同源），面板模式一并柔化。
                alpha = (
                    spec.specularAlpha * safeIntensity *
                        if (overlayPanel) 0.35f else 1f
                    ).coerceIn(0f, 1f)
            ),
            angle = tokens.specularAngle
        )
    )
}

/**
 * [liquidGlass] 的玻璃底色 + 噪点（外提，行数闸门 G11）：W144-F1 Brush 缓存传入，
 * W145-F2 噪点走复用 [noisePathCache] + drawPath（draw 期零分配）。
 */
private fun DrawScope.drawGlassSurface(
    fillBrush: Brush,
    enableNoise: Boolean,
    noisePoints: List<Offset>,
    noisePathCache: NoisePathCache,
    noiseColor: Color,
    noiseAlpha: Float,
    cornerRadius: Dp,
    capsule: Boolean,
    photoGuardColor: Color? = null,
) {
    val radiusPx = glassCornerRadiusPx(size, cornerRadius.toPx(), capsule)
    val corner = CornerRadius(radiusPx, radiusPx)
    drawRoundRect(brush = fillBrush, cornerRadius = corner)

    // W139 P2-1：照片态 ULTRA_THIN 护读实底（叠在玻璃底色之上、内容/描边之下）——
    // 删本块 ⇒ 弱文本回到 2.44~3.32:1（判据负控 + 矩阵必红）。
    if (photoGuardColor != null) {
        drawRoundRect(color = photoGuardColor, cornerRadius = corner)
    }

    // 噪点微纹理：消除大面积纯色的"塑料感"（坐标为缓存好的归一化值，乘以实际 size）。
    // W145-F2：Path 缓存复用 + drawPath —— draw 期零分配（原 map 每帧 151 分配）。
    if (enableNoise) {
        drawPath(
            path = noisePathCache.path(noisePoints, size),
            color = noiseColor,
            alpha = noiseAlpha,
            style = NOISE_STROKE,
        )
    }
}

/**
 * [liquidGlass] 的内描边（外提，行数闸门 G11）。逐字等价于原 `onDrawFront`；
 * W144-F1 起渐变 Brush 由组合期缓存传入（borderBrush），draw 期零 native 分配。
 */
private fun DrawScope.drawGlassBorder(
    borderBrush: Brush,
    tokens: GlassTokens,
    cornerRadius: Dp,
    capsule: Boolean,
) {
    // 内描边：顶亮底暗
    val strokeWidthPx = tokens.highlightStrokeWidth.toPx().coerceAtLeast(0.5f)
    val halfStroke = strokeWidthPx * 0.5f
    val radiusPx = glassCornerRadiusPx(size, cornerRadius.toPx(), capsule)
    drawRoundRect(
        brush = borderBrush,
        topLeft = androidx.compose.ui.geometry.Offset(halfStroke, halfStroke),
        size = androidx.compose.ui.geometry.Size(
            width = (size.width - strokeWidthPx).coerceAtLeast(0f),
            height = (size.height - strokeWidthPx).coerceAtLeast(0f),
        ),
        cornerRadius = CornerRadius(
            x = (radiusPx - halfStroke).coerceAtLeast(0f),
            y = (radiusPx - halfStroke).coerceAtLeast(0f),
        ),
        style = Stroke(width = strokeWidthPx),
    )
}

/**
 * [liquidGlass] 的模糊 / 折射 / vibrancy（外提，行数闸门 G11）。逐字等价于原 `effects`。
 */
private fun BackdropEffectScope.glassEffects(
    enableBackdrop: Boolean,
    enableRefraction: Boolean,
    enableDispersion: Boolean,
    effectiveBlur: Dp,
    effectiveRefractionHeight: Dp,
    effectiveRefractionAmount: Dp,
    safeIntensity: Float,
    pressProgress: () -> Float,
) {
    // 绘制期读取：每帧只失效绘制，不触发重组。
    val press = pressProgress().coerceIn(0f, 1f)
    if (enableBackdrop) {
        // vibrancy：把玻璃"吸走"的饱和度拉回来，iOS 26 Liquid Glass 标配
        vibrancy(saturation = VibrancySaturation)
        // 按压时**减弱**模糊：玻璃被按"实"了，对应 Kyant0 的
        // `blur(8f.dp * (1f - progress))`。物理直觉：越实的东西越不需要磨砂。
        // ⚠️ 全局强度接线（2026-09-26 用户需求）：模糊与折射是"玻璃质感"最直观的
        // 两项，此前 safeIntensity 只乘 alpha（底色/描边/噪点/高光），设置页滑
        // 「玻璃质感强度」时磨砂与折射纹丝不动 —— 被真机感知成"只调了背景壁纸"。
        // 现在两项都乘 safeIntensity（0.5~1.5）：调低 = 更透更薄，调高 = 更磨砂更弯折。
        blur(effectiveBlur.toPx() * safeIntensity * (1f - press * 0.7f))
        if (enableRefraction) {
            // 按压时**增强**折射：对应 Kyant0 的 `lens(... * progress)`。
            // 越用力按，玻璃形变越明显 —— 这是"液态"手感的核心。
            lens(
                refractionHeight = effectiveRefractionHeight.toPx() *
                    safeIntensity * (1f + press * 0.4f),
                refractionAmount = effectiveRefractionAmount.toPx() *
                    safeIntensity * (1f + press * 0.25f),
                chromaticAberration = enableDispersion
            )
        }
    }
}

/**
 * 噪点坐标缓存（外部审查报告1-A9）：旧实现 onDrawSurface 每帧
 * buildNoisePoints(150) —— 每帧 × 每个玻璃节点新建 Random 并分配 150 个 Offset。
 * liquidGlass 是 @Composable 工厂，remember 缓存 150 对**归一化**坐标（0..1），
 * 绘制时再乘以实际 size。
 * 等价性论证：与旧 buildNoisePoints 用同一个 Random(2026) 种子、按完全相同的
 * 调用顺序（先 x 后 y 交替 nextFloat）生成 —— 与现状像素级一致。
 * （W132 柔光波从 [liquidGlass] 体外提，守 G11 方法体积。）
 */
@Composable
private fun rememberNoisePoints(): List<Offset> = remember {
    val random = Random(2026)
    List(NOISE_POINT_COUNT) { Offset(random.nextFloat(), random.nextFloat()) }
}

/** W145-F2：噪点路径描边样式（常量复用，draw 期零分配）。 */
private val NOISE_STROKE = Stroke(width = 1.5f, cap = StrokeCap.Round)

/**
 * W145-F2：噪点 Path 构建缓存（liquidGlass 组合期 remember 一份）。旧实现每帧 map 151 分配
 * （List + 150 装箱 Offset）；现仅尺寸变化时重建 Path，draw 期 drawPath 零分配。
 * 圆点 = 极短线段 + Round cap（与旧 drawPoints(strokeWidth=1.5f, Round) 同观感）。
 */
internal class NoisePathCache {
    private var cachedSize: IntSize = IntSize.Zero
    private var cachedPoints: List<Offset>? = null
    private val path = Path()

    fun path(points: List<Offset>, size: Size): Path {
        val intSize = IntSize(size.width.toInt(), size.height.toInt())
        if (cachedPoints === points && cachedSize == intSize) return path
        path.reset()
        for (point in points) {
            val x = point.x * size.width
            val y = point.y * size.height
            path.moveTo(x, y)
            path.lineTo(x + 0.01f, y)
        }
        cachedPoints = points
        cachedSize = intSize
        return path
    }
}

/**
 * [liquidGlass] 的柔光双层影（外提，行数闸门 G11 + 热更护栏）：
 * `ShadowElement.equals` 恒等（Compose 1.10.3 NodeChain 复用不调 update）会让
 * lambda 直接捕获的组合期值冻结 —— 主题切换 / 染色 tint / 禁用 0.6 强度 /
 * 质感滑条全部不热更。这里用 [rememberUpdatedState] 包一层，绘制期读 `.value`
 * 拿最新值（同 [glassInnerShadow] 的输入、不同时机的读法）。
 * `glow == false`（排除项）回落旧单层 `spec.shadowElevation` 影，零回归。
 */
@Composable
private fun rememberGlassShadowState(
    spec: GlassMaterialSpec,
    colors: GlassColorScheme,
    tint: Color?,
    safeIntensity: Float,
    glow: Boolean,
    glowTier: GlassGlowTier?,
): () -> Shadow {
    val specState = rememberUpdatedState(spec)
    val colorsState = rememberUpdatedState(colors)
    val tintState = rememberUpdatedState(tint)
    val intensityState = rememberUpdatedState(safeIntensity)
    val glowState = rememberUpdatedState(glow)
    val tierState = rememberUpdatedState(glowTier)
    return {
        if (glowState.value) {
            glassShadow(
                spec = specState.value,
                colors = colorsState.value,
                tint = tintState.value,
                intensity = intensityState.value,
                tier = tierState.value,
            )
        } else {
            Shadow(
                radius = specState.value.shadowElevation,
                color = colorsState.value.glassShadow,
            )
        }
    }
}

/** [liquidGlass] 的内阴影（外提，行数闸门 G11）。 */
private fun glassInnerShadow(tokens: GlassTokens, colors: GlassColorScheme): InnerShadow =
    InnerShadow(
        radius = tokens.radiusSm,
        color = colors.glassShadow,
        alpha = 0.5f
    )
