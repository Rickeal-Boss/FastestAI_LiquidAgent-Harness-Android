package com.rickeal.liquidharness.core.design

import java.io.File
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * W136 P2-1（五份外审共识 P2）：照片壁纸护读 scrim 的 WCAG 模型判据。
 *
 * 背景：W135 把「任选图片设为壁纸」做成用户可达入口后，`WallpaperFade` 照片态整体
 * 跳过 + `GlassWallpaper`「不叠 scrim」的旧假设变成可达路径 —— 极端测试图上空态文字
 * 1.72:1、卡片文字 3.07~4.11:1（四份外审独立复算互证）。本判据钉修复后的模型下限：
 *  - 全局 scrim（GlassWallpaper 照片态）：主文本 ≥4.5:1（浅色最劣 = 纯黑底 4.57；
 *    深色最劣 = 纯白底 4.90）；
 *  - 卡片路径（scrim → 真实渐变玻璃底）：材质×预设六格全 ≥4.5:1（浅色纯黑最劣
 *    THIN/TRANSLUCENT 4.66；W138 C1 订正均匀 0.22 模型）；
 *  - 空态护读带（GlassEmptyState 照片态）：muted / subtle 文字 ≥4.5:1（极端档按双层）；
 *  - 设置页 WallpaperFade 照片态 plateau 0.72：标题联合对比 ≥4.5:1（模型 ≈13）；
 *  - 对话底栏裸压文本（W140 C 局部护读 chip 取代 W138 C2 全宽守底带）：≥4.5:1（浅 5.91 / 深 4.87）。
 *
 * W137（三席复审 C1）：测试图族扩到纯黑/纯白 —— 原「最劣样本过线即全样本过线」只在
 * W135 四色族（L∈[0.05,0.69]）内单调。复校结论：**深色** center 0.55 对纯白仅 3.85
 * ⇒ 提到 0.60（纯白 4.57 ✓ 入组）。
 *
 * W138（三席复审 C1/C2/P3-6）三处订正：
 *  - cream 误取 (247,243,232)，wallpaperSolid 实值 0xFFF6F1E4=(246,241,228) —— W137 的
 *    4.66/4.75 与外审复算的 4.63/4.95 全系此根因，订正后边缘纯黑 4.57；
 *  - 卡片填充改按**真实渐变底**建模（顶 glassTint@base → 底 glassTintElevated@base×0.72），
 *    浅色 center 0.40 → **0.46**（六格最劣 4.66；0.44 仅 4.40 不够）；
 *  - ⓒ 盘点结论修订：W137「裸压 scrim 文本不存在」**不成立** —— 对话底栏槽位的
 *    StatusLine / 用量 / 上下文 meter 即裸压（浅色 subtle 3.13 / 深色 2.47）；W138 曾挂
 *    全宽守底带，**W140 C 改为局部护读 chip**（photoGuardChip，本判据专测）；未来新增裸压文本场景须先过护读评估。
 *
 * 模型口径与 LiquidDrawerShellTest 同族（sRGB → 相对亮度 → (L1+0.05)/(L2+0.05)）。
 * 测试图为 W135 真机用极端条纹图实测像素（蓝 26,58,148 / 红 170,60,44 / 绿 108,133,73 /
 * 黄 249,214,70）+ 纯黑/纯白两端。
 *
 * W139（W136–W138 外审修复波）三处：
 *  - P2-1：照片态 ULTRA_THIN（0.09）玻璃上的弱文本（onGlassSubtle / onGlassMuted）在极端
 *    照片 + 通透档下仅 2.44~3.32（真机输入占位 3.35/2.56）⇒ `liquidGlass(photoGuard=true)`
 *    照片态护读实底（wallpaperSolid × wallpaperInputGuardAlpha 0.78/0.88）：最劣
 *    浅 subtle 5.83 / 深 subtle 4.85 ✓（photoGuardPlateKeepsUltraThinWeakTextAboveAa）；
 *  - P2-1 后半：卡片路径弱文本（muted 3.49~3.68 / subtle 2.56~3.16）**仍 <4.5** ⇒ W139
 *    登记 ⓓ 待字面；W141 用户裁决**杠杆① scrim center**（浅 0.46→0.67 / 深 0.60→0.90；
 *    报告给 ≥0.67/≥0.89，实跑 0.89 深 subtle 4.471 仍差 0.03 ⇒ 取满足 AA 的最小实值 0.90），
 *    复算浅 muted 5.71 / subtle 4.53、深 muted 7.41 / subtle 4.54 ✓ 销账
 *    （cardWeakTextOnPhotoGlassAboveAaAfterScrimCenterLever）；无实底 ULTRA_THIN 深色
 *    subtle 随之 4.53，负控改钉旧档 0.60 保判据非恒真；
 *  - P2-2：接线钉改**消费点钉**（删 drawRect / isDark 写死 / 删守底 / 改墙纸判定 必红）。
 */
class WallpaperScrimContrastTest {

    private fun srgbLin(v: Float): Float {
        val c = v / 255f
        return if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
    }

    private fun luminance(c: Triple<Float, Float, Float>): Float =
        0.2126f * srgbLin(c.first) + 0.7152f * srgbLin(c.second) + 0.0722f * srgbLin(c.third)

    private fun contrast(a: Triple<Float, Float, Float>, b: Triple<Float, Float, Float>): Float {
        val la = luminance(a)
        val lb = luminance(b)
        val hi = maxOf(la, lb)
        val lo = minOf(la, lb)
        return (hi + 0.05f) / (lo + 0.05f)
    }

    private fun blend(top: Triple<Float, Float, Float>, over: Triple<Float, Float, Float>, alpha: Float) =
        Triple(
            top.first * (1 - alpha) + over.first * alpha,
            top.second * (1 - alpha) + over.second * alpha,
            top.third * (1 - alpha) + over.third * alpha,
        )

    private fun textEff(fg: Triple<Float, Float, Float>, alpha: Float, bg: Triple<Float, Float, Float>) =
        blend(bg, fg, alpha)

    private fun rgb(r: Int, g: Int, b: Int) = Triple(r.toFloat(), g.toFloat(), b.toFloat())

    /**
     * W139 P2-1 模型：ULTRA_THIN（0.09）玻璃 + 极端条纹/纯黑白 + 三预设档 × 上下填充 ×
     * 可选照片态护读实底（[plateAlpha] = 0 即无实底）。返回最劣对比度。
     */
    private fun ultraThinWorst(
        stripes: List<Triple<Float, Float, Float>>,
        solid: Triple<Float, Float, Float>,
        scrim: Float,
        glassTop: Triple<Float, Float, Float>,
        glassBottom: Triple<Float, Float, Float>,
        fg: Triple<Float, Float, Float>,
        textAlpha: Float,
        plateAlpha: Float,
    ): Float {
        var worst = Float.MAX_VALUE
        for (stripe in stripes) {
            val under = blend(stripe, solid, scrim)
            for (k in listOf(0.8f, 1f, 1.25f)) {
                val base = 0.09f * k
                for (glass in listOf(
                    blend(under, glassTop, base),
                    blend(under, glassBottom, base * 0.72f),
                )) {
                    val bg = if (plateAlpha > 0f) blend(glass, solid, plateAlpha) else glass
                    val c = contrast(textEff(fg, textAlpha, bg), bg)
                    if (c < worst) worst = c
                }
            }
        }
        return worst
    }

    private fun readSource(vararg candidates: String): String {
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "源码不可达（已试 ${candidates.toList()}）—— 本钉子不得静默跳过")
        return source!!
    }

    private fun designSource(relative: String): String =
        readSource("src/main/java/com/rickeal/liquidharness/core/design/$relative", relative)

    private fun chatSource(relative: String): String =
        readSource("../feature-chat/$relative", "feature-chat/$relative")

    // ── 测试图实测像素（W135 真机帧）与配色单源 ──
    private val blue = rgb(26, 58, 148)
    private val red = rgb(170, 60, 44)
    private val green = rgb(108, 133, 73)
    private val yellow = rgb(249, 214, 70)
    private val cyan = rgb(30, 125, 105)
    private val cream = rgb(246, 241, 228)   // wallpaperSolid light 0xFFF6F1E4（W138 P3-6 订正）
    private val darkSolid = rgb(11, 16, 32)  // wallpaperSolid dark 0xFF0B1020
    private val glassTintLight = rgb(252, 252, 254) // glassTint light 0xFFFCFCFE
    private val glassTintElevatedLight = rgb(242, 243, 248) // glassTintElevated light 0xFFF2F3F8
    private val glassTintDark = rgb(21, 22, 28)     // glassTint dark（席2 实读）
    private val glassTintElevatedDark = rgb(34, 36, 46) // glassTintElevated dark 0xFF22242E
    private val ink = rgb(16, 18, 26)        // onGlass light 0xFF10121A
    private val white = rgb(244, 245, 250)   // onGlass dark 0xFFF4F5FA
    private val pureBlack = rgb(0, 0, 0)     // W137 C1：极端档
    private val pureWhite = rgb(255, 255, 255)

    /** W137 C1：档位按纯黑/纯白极端底复校；W141 ⓓ-1 杠杆①：center 提到 0.67/0.90。 */
    @Test
    fun scrimAlphasAreThemeAwarePinnedValues() {
        assertEquals(0.52f, wallpaperScrimEdgeAlpha(isDark = false), 0f)
        assertEquals(0.67f, wallpaperScrimCenterAlpha(isDark = false), 0f)
        assertEquals(0.62f, wallpaperScrimEdgeAlpha(isDark = true), 0f)
        assertEquals(0.90f, wallpaperScrimCenterAlpha(isDark = true), 0f)
    }

    /** 全局 scrim 中段谷值：主文本（onGlass 全不透明）在极端条纹上 ≥4.5:1。
     *  浅色不含纯黑裸文本档 —— 裸压文本仅对话底栏一处（W138 C2，由守底带专测覆盖）；
     *  深色含纯白档（0.90 → 13.07 ✓）。 */
    @Test
    fun globalScrimKeepsPrimaryTextAboveAaOnExtremeStripes() {
        for (stripe in listOf(blue, red, green)) {
            val bg = blend(stripe, cream, wallpaperScrimCenterAlpha(isDark = false))
            assertTrue(
                contrast(ink, bg) >= 4.5f,
                "浅色蓝/红/绿条纹主文本须 ≥4.5:1（$stripe 实际 ${contrast(ink, bg)}）",
            )
        }
        for (stripe in listOf(yellow, green, cyan, pureWhite)) {
            val bg = blend(stripe, darkSolid, wallpaperScrimCenterAlpha(isDark = true))
            assertTrue(
                contrast(white, bg) >= 4.5f,
                "深色亮条纹/纯白白文本须 ≥4.5:1（$stripe 实际 ${contrast(white, bg)}）",
            )
        }
        // 负控（W137 补浅色 / W138 P3-5 补深色）：删 scrim 后 1.85 / 1.09 < 4.5 ——
        // 判据非恒真、修复必要。
        assertTrue(
            contrast(ink, blue) < 4.5f,
            "无 scrim 蓝条须 <4.5:1（实际 ${contrast(ink, blue)}）—— 恒真则判据失效",
        )
        assertTrue(
            contrast(white, pureWhite) < 4.5f,
            "无 scrim 纯白底深色须 <4.5:1（实际 ${contrast(white, pureWhite)}）—— 恒真则判据失效",
        )
    }

    /**
     * 卡片路径：scrim → **真实渐变玻璃底**（顶 glassTint@base → 底 glassTintElevated@base×0.72，
     * LiquidGlassModifier 玻璃底色分支）之后主文本仍 ≥4.5:1。
     * W138 C1：W137 的均匀 tint@0.22 模型漏掉「卡底填充最薄」点 —— 浅色纯黑 0.40 仅
     * 4.22、TRANSLUCENT 档 3.94（破 4.5）⇒ center 提到 0.46，材质×预设六格全过。
     */
    @Test
    fun cardTextStaysAboveAaAfterGlassFill() {
        val materials = listOf("REGULAR" to 0.22f, "THIN" to 0.21f)
        val presets = listOf("TRANSLUCENT" to 0.8f, "BALANCED" to 1f, "RICH" to 1.25f)
        for (stripe in listOf(blue, red, green, pureBlack)) {
            for ((material, base) in materials) {
                for ((preset, k) in presets) {
                    val bg1 = blend(stripe, cream, wallpaperScrimCenterAlpha(isDark = false))
                    val top = blend(bg1, glassTintLight, base * k)
                    val bottom = blend(bg1, glassTintElevatedLight, base * k * 0.72f)
                    assertTrue(
                        contrast(ink, top) >= 4.5f && contrast(ink, bottom) >= 4.5f,
                        "浅色卡片主文本须 ≥4.5:1（$stripe/$material/$preset " +
                            "top=${contrast(ink, top)} bottom=${contrast(ink, bottom)}）",
                    )
                }
            }
        }
        for (stripe in listOf(yellow, green, cyan, pureWhite)) {
            for ((material, base) in materials) {
                for ((preset, k) in presets) {
                    val bg1 = blend(stripe, darkSolid, wallpaperScrimCenterAlpha(isDark = true))
                    val top = blend(bg1, glassTintDark, base * k)
                    val bottom = blend(bg1, glassTintElevatedDark, base * k * 0.72f)
                    assertTrue(
                        contrast(white, top) >= 4.5f && contrast(white, bottom) >= 4.5f,
                        "深色卡片白文本须 ≥4.5:1（$stripe/$material/$preset " +
                            "top=${contrast(white, top)} bottom=${contrast(white, bottom)}）",
                    )
                }
            }
        }
    }

    /**
     * 空态护读带：muted（0.80）与 subtle（0.70）文字在极端条纹上 ≥4.5:1。
     * alpha 常量与 GlassIndicators 同源（W137 Q1：堵「实现漂移判据不红」缝隙）。
     * 口径注明（W137 C2）：四色族取**单层弱口径**（只算 plate、不含全局 scrim）——
     * 护读带是独立于全局层的第二防线，全局 scrim 降低时空态判据不随之失效是有意设计。
     * W138 C4：纯黑/纯白极端档补**真实双层**口径（scrim center + plate）—— 单层下
     * 深色+纯白仅 4.37 会误红，实际渲染双层 4.84 ✓。
     */
    @Test
    fun emptyStatePlateKeepsMutedAndSubtleAboveAa() {
        val bg = blend(blue, cream, GLASS_EMPTY_STATE_PLATE_ALPHA_LIGHT)
        assertTrue(
            contrast(textEff(ink, 0.80f, bg), bg) >= 4.5f,
            "浅色护读带 muted 须 ≥4.5:1（实际 ${contrast(textEff(ink, 0.80f, bg), bg)}）",
        )
        assertTrue(
            contrast(textEff(ink, 0.70f, bg), bg) >= 4.5f,
            "浅色护读带 subtle 须 ≥4.5:1（实际 ${contrast(textEff(ink, 0.70f, bg), bg)}）",
        )
        val bgd = blend(yellow, darkSolid, GLASS_EMPTY_STATE_PLATE_ALPHA_DARK)
        assertTrue(
            contrast(textEff(white, 0.70f, bgd), bgd) >= 4.5f,
            "深色护读带 muted 须 ≥4.5:1（实际 ${contrast(textEff(white, 0.70f, bgd), bgd)}）",
        )
        assertTrue(
            contrast(textEff(white, 0.50f, bgd), bgd) >= 4.5f,
            "深色护读带 subtle 须 ≥4.5:1（实际 ${contrast(textEff(white, 0.50f, bgd), bgd)}）",
        )
        // W138 C4：极端档双层口径（真实渲染 = 全局 scrim + 护读带）。
        val bgBlack = blend(blend(pureBlack, cream, wallpaperScrimCenterAlpha(isDark = false)), cream, GLASS_EMPTY_STATE_PLATE_ALPHA_LIGHT)
        assertTrue(
            contrast(textEff(ink, 0.80f, bgBlack), bgBlack) >= 4.5f,
            "浅色纯黑双层 muted 须 ≥4.5:1（实际 ${contrast(textEff(ink, 0.80f, bgBlack), bgBlack)}）",
        )
        assertTrue(
            contrast(textEff(ink, 0.70f, bgBlack), bgBlack) >= 4.5f,
            "浅色纯黑双层 subtle 须 ≥4.5:1（实际 ${contrast(textEff(ink, 0.70f, bgBlack), bgBlack)}）",
        )
        val bgWhite = blend(blend(pureWhite, darkSolid, wallpaperScrimCenterAlpha(isDark = true)), darkSolid, GLASS_EMPTY_STATE_PLATE_ALPHA_DARK)
        assertTrue(
            contrast(textEff(white, 0.70f, bgWhite), bgWhite) >= 4.5f,
            "深色纯白双层 muted 须 ≥4.5:1（实际 ${contrast(textEff(white, 0.70f, bgWhite), bgWhite)}）",
        )
        assertTrue(
            contrast(textEff(white, 0.50f, bgWhite), bgWhite) >= 4.5f,
            "深色纯白双层 subtle 须 ≥4.5:1（实际 ${contrast(textEff(white, 0.50f, bgWhite), bgWhite)}）",
        )
    }

    /**
     * 设置页 WallpaperFade 照片态（plateau 0.72，叠加全局 scrim 顶/底 0.52）：
     * 折叠标题联合对比 ≥4.5:1（模型 ≈13）。常量值经源码钉防漂移（W138 上收
     * core-design WallpaperFade.kt 公开单源）。
     * 判别力注明（W137 C5）：数值断言对 plateau 本身不敏感（plateau=0 时下层 scrim
     * 单独已 6.61 ≥4.5）—— plateau 的防漂移由下方 contains 源码钉承担，本断言验证
     * 「联合路径达标」这一结果状态；tint alpha 对 card 断言同理（真实判别对象是 scrim）。
     */
    @Test
    fun settingsTitleFadePhotoPlateauKeepsTitleReadable() {
        val fade = designSource("WallpaperFade.kt")
        assertTrue(
            fade.contains("const val WALLPAPER_FADE_PHOTO_ALPHA = 0.72f"),
            "照片态 plateau 常量漂移必须同笔改本判据",
        )
        val photoAlpha = WALLPAPER_FADE_PHOTO_ALPHA
        for (stripe in listOf(blue, red, green)) {
            val bg1 = blend(stripe, cream, wallpaperScrimEdgeAlpha(isDark = false))
            val bg2 = blend(bg1, cream, photoAlpha)
            assertTrue(
                contrast(ink, bg2) >= 4.5f,
                "照片态标题联合对比须 ≥4.5:1（$stripe 实际 ${contrast(ink, bg2)}）",
            )
            // W137 C8：副标题（onGlassSubtle 0.70）同带判据。
            assertTrue(
                contrast(textEff(ink, 0.70f, bg2), bg2) >= 4.5f,
                "照片态副标题联合对比须 ≥4.5:1（$stripe 实际 ${contrast(textEff(ink, 0.70f, bg2), bg2)}）",
            )
        }
    }

    /**
     * W140 C（取代 W138 C2 全宽守底带 / W139 P3-3 渐隐）：对话底栏四处裸压文本（StatusLine /
     * 用量 / 上下文 meter / 附件名）改挂**局部护读 chip**（[photoGuardChip]：wallpaperSolid ×
     * wallpaperInputGuardAlpha 0.78/0.88，与守底带同源同值）—— 浅 5.91 / 深 4.87 ✓。
     * 全宽守底带已从 ChatInputSlot 移除（回归 `photoInputGuard` 消费 ⇒ 本条必红）。
     */
    @Test
    fun chatBottomChipsKeepBareTextAboveAa() {
        val slot = chatSource("src/main/java/com/rickeal/liquidharness/feature/chat/ChatInputSlot.kt")
        assertTrue(
            !slot.contains("photoInputGuard"),
            "全宽守底带已移除（W140 C：裸压文本改局部 chip）—— 回归必红",
        )
        val fade = designSource("WallpaperFade.kt")
        assertTrue(
            fade.contains("fun Modifier.photoGuardChip(horizontal: Dp = 8.dp, vertical: Dp = 2.dp)") &&
                fade.contains("if (LocalWallpaperImage.current == null) return this\n    val colors = LocalGlassColors.current") &&
                fade.contains("colors.wallpaperSolid.copy(alpha = wallpaperInputGuardAlpha(colors.isDark))") &&
                fade.contains("RoundedCornerShape(GlassDefaults.Tokens.radiusXs)") &&
                fade.contains(").padding(horizontal = horizontal, vertical = vertical)"),
            "photoGuardChip 必须：非照片态原样返回 + wallpaperSolid×wallpaperInputGuardAlpha + radiusXs 圆角 + 内边距收进修饰符",
        )
        // P2-1：全宽守底带函数已删（W140 C 后生产零调用）；P3-6：非照片态零内边距（early-return 先于 .padding）。
        assertTrue(
            !fade.contains("fun Modifier.photoInputGuard("),
            "死代码 photoInputGuard 已删（W140 C 移除守底带后零消费）—— 回归必红",
        )
        val chipStart = fade.indexOf("fun Modifier.photoGuardChip(")
        val chipEarlyReturn = fade.indexOf("if (LocalWallpaperImage.current == null) return this", chipStart)
        val chipPadding = fade.indexOf(").padding(horizontal = horizontal, vertical = vertical)", chipStart)
        assertTrue(
            chipStart > 0 && chipEarlyReturn > chipStart && chipPadding > chipEarlyReturn,
            "非照片态必须零绘制零内边距（early-return 先于 .padding）—— 默认壁纸态布局逐字节不变",
        )
        val screen = chatSource("src/main/java/com/rickeal/liquidharness/feature/chat/ChatScreen.kt")
        assertTrue(
            Regex("""photoGuardChip\(\)""").findAll(screen).count() >= 2,
            "ChatScreen 的 StatusLine 与用量两处裸压文本都必须挂 photoGuardChip（删任一 ⇒ 必红）",
        )
        assertTrue(
            Regex("""photoGuardChip\(\)""")
                .findAll(chatSource("src/main/java/com/rickeal/liquidharness/feature/chat/ChatContextMeter.kt"))
                .count() >= 1,
            "ChatContextMeter 必须挂 photoGuardChip",
        )
        assertTrue(
            chatSource("src/main/java/com/rickeal/liquidharness/feature/chat/ChatInputBar.kt")
                .contains("photoGuardChip(horizontal = 6.dp)"),
            "ChatInputBar 的附件名裸压文本必须挂 photoGuardChip(horizontal = 6.dp)",
        )
        val subtleLight = 0xB3 / 255f
        val mutedLight = 0xCC / 255f
        val subtleDark = 0x80 / 255f
        val mutedDark = 0xB3 / 255f
        val bgL = blend(
            blend(pureBlack, cream, wallpaperScrimEdgeAlpha(isDark = false)),
            cream,
            wallpaperInputGuardAlpha(isDark = false),
        )
        assertTrue(
            contrast(textEff(ink, subtleLight, bgL), bgL) >= 4.5f,
            "浅色 chip subtle 须 ≥4.5:1（实际 ${contrast(textEff(ink, subtleLight, bgL), bgL)}）",
        )
        assertTrue(
            contrast(textEff(ink, mutedLight, bgL), bgL) >= 4.5f,
            "浅色 chip muted 须 ≥4.5:1（实际 ${contrast(textEff(ink, mutedLight, bgL), bgL)}）",
        )
        val bgD = blend(
            blend(pureWhite, darkSolid, wallpaperScrimEdgeAlpha(isDark = true)),
            darkSolid,
            wallpaperInputGuardAlpha(isDark = true),
        )
        assertTrue(
            contrast(textEff(white, subtleDark, bgD), bgD) >= 4.5f,
            "深色 chip subtle 须 ≥4.5:1（实际 ${contrast(textEff(white, subtleDark, bgD), bgD)}）",
        )
        assertTrue(
            contrast(textEff(white, mutedDark, bgD), bgD) >= 4.5f,
            "深色 chip muted 须 ≥4.5:1（实际 ${contrast(textEff(white, mutedDark, bgD), bgD)}）",
        )
        // 负控：删 chip 后浅色 subtle 3.13 < 4.5 —— 判据非恒真。
        val bgNoGuard = blend(pureBlack, cream, wallpaperScrimEdgeAlpha(isDark = false))
        assertTrue(
            contrast(textEff(ink, subtleLight, bgNoGuard), bgNoGuard) < 4.5f,
            "无 chip 浅色 subtle 须 <4.5:1（实际 ${contrast(textEff(ink, subtleLight, bgNoGuard), bgNoGuard)}）",
        )
    }

    /** 源码形态钉（W139 P2-2 起 = **消费点钉**）：GlassWallpaper 照片分支必须真的消费主题
     * isDark、构建 scrim 并绘制；玻璃底色必须保持纵向渐变（C1 判据模型的形状依赖）；文字 alpha
     * 与 GlassColorScheme 现值耦合（W137 C4：scheme 漂移必红）；照片态护读实底必须实际绘制。 */
    @Test
    fun scrimWiringIsPinnedInSource() {
        val scaffold = designSource("GlassScaffold.kt")
        assertTrue(
            scaffold.contains("val isDark = LocalGlassColors.current.isDark") &&
                scaffold.contains("val scrim = if (backgroundImage != null)") &&
                scaffold.contains("scrim?.let(::drawRect)"),
            "GlassWallpaper 必须消费主题 isDark + 构建 + 实际绘制 scrim（删 drawRect / isDark 写死 false 必红）",
        )
        assertTrue(
            scaffold.contains("Brush.verticalGradient") &&
                scaffold.contains("wallpaperScrimEdgeAlpha(isDark)") &&
                scaffold.contains("wallpaperScrimCenterAlpha(isDark)"),
            "scrim 必须是主题感知垂直渐变（顶/底重、中间轻，alpha 由 isDark 分档）",
        )
        // W144 修复批拆分后玻璃底色渐变在 GlassRenderCache.kt（G10/G11 守门）。
        val brushSource = designSource("GlassRenderCache.kt")
        assertTrue(
            brushSource.contains("colors.glassTint.copy(alpha = baseAlpha)") &&
                brushSource.contains("glassTintElevated.copy(alpha = (baseAlpha * 0.72f)"),
            "玻璃底色必须保持纵向渐变（顶 glassTint@base → 底 glassTintElevated@base×0.72）" +
                "—— 卡片判据按此形状建模，改填充形状必须同笔改 cardTextStaysAboveAaAfterGlassFill",
        )
        // W139 P2-1：照片态护读实底 —— 判定（photoGuard && 照片态）/ 绘制期读 State（防
        // DrawBackdropElement.equals 跳过 update 停在首帧 null）/ 实际绘制 三重钉。
        // （photoGuard 实现未拆分，仍在 LiquidGlassModifier.kt。）
        val modifierSource = designSource("LiquidGlassModifier.kt")
        assertTrue(
            modifierSource.contains("val photoGuardState = photoGuardColorState(photoGuard, colors)") &&
                modifierSource.contains("private fun photoGuardColorState(enabled: Boolean, colors: GlassColorScheme) = rememberUpdatedState(") &&
                modifierSource.contains("if (enabled && LocalWallpaperImage.current != null)") &&
                modifierSource.contains("photoGuardColor = photoGuardState.value") &&
                modifierSource.contains("drawRoundRect(color = photoGuardColor, cornerRadius = corner)"),
            "照片态 ULTRA_THIN 护读实底必须实际绘制（删状态读取 / drawRoundRect 必红）",
        )
        // W141 P3：实底 alpha 必须取档位函数（改写死 0.5f 时模型判据用函数值算、发现不了 ⇒ 消费点钉）。
        assertTrue(
            modifierSource.contains(
                "colors.wallpaperSolid.copy(alpha = wallpaperInputGuardAlpha(colors.isDark))",
            ),
            "photoGuardColorState 的实底 alpha 必须取 wallpaperInputGuardAlpha(colors.isDark)（写死 0.5f 必红）",
        )
        val indicators = designSource("GlassIndicators.kt")
        assertTrue(
            indicators.contains("LocalWallpaperImage.current != null") &&
                indicators.contains("wallpaperSolid.copy(alpha = plateAlpha)"),
            "GlassEmptyState 照片态必须挂实底护读带（删带必红）",
        )
        assertTrue(
            indicators.contains("GLASS_EMPTY_STATE_PLATE_ALPHA_LIGHT = 0.78f") &&
                indicators.contains("GLASS_EMPTY_STATE_PLATE_ALPHA_DARK = 0.88f"),
            "护读带 alpha 常量漂移必须同笔改本判据（W137 Q1）",
        )
        val scheme = designSource("GlassColorScheme.kt")
        assertTrue(
            scheme.contains("onGlassMuted = Color(0xCC10121A)") &&
                scheme.contains("onGlassSubtle = Color(0xB310121A)") &&
                scheme.contains("onGlassMuted = Color(0xB3F4F5FA)") &&
                scheme.contains("onGlassSubtle = Color(0x80F4F5FA)"),
            "onGlass 文字 alpha 与本判据模型耦合，scheme 漂移必须同笔改（W137 C4）",
        )
    }

    /**
     * W139 P2-1：照片态 ULTRA_THIN（0.09）玻璃上的弱文本护读实底（`liquidGlass(photoGuard=true)`）。
     * 修复前（无实底，模型）：浅色纯黑 center subtle 2.89 / muted 3.32、深色纯白 center
     * subtle 2.44 / muted 3.28，全 <4.5（真机输入占位 3.35/2.56、W138 外审 P2-1）。
     * 修复后（wallpaperSolid × wallpaperInputGuardAlpha 叠在玻璃之上、内容之下）：
     * ULTRA_THIN 0.09 × 预设{0.8/1.0/1.25} × 上下填充 × 极端条纹/纯黑白最劣
     * 浅 subtle 6.14 / muted 8.48、深 subtle 4.96 / muted 8.66 ✓（W141 center 提档后复算）。
     */
    @Test
    fun photoGuardPlateKeepsUltraThinWeakTextAboveAa() {
        assertEquals(0.78f, WALLPAPER_INPUT_GUARD_ALPHA_LIGHT, 0f)
        assertEquals(0.88f, WALLPAPER_INPUT_GUARD_ALPHA_DARK, 0f)
        assertEquals(0.78f, wallpaperInputGuardAlpha(isDark = false), 0f)
        assertEquals(0.88f, wallpaperInputGuardAlpha(isDark = true), 0f)
        assertEquals(
            0.78f,
            GLASS_EMPTY_STATE_PLATE_ALPHA_LIGHT,
            0f,
            "W139 解耦：守底带常量与空态护读带各自建模（值可同、断言必须分别钉）",
        )
        assertEquals(0.88f, GLASS_EMPTY_STATE_PLATE_ALPHA_DARK, 0f)
        val lightStripes = listOf(blue, red, green, pureBlack)
        val darkStripes = listOf(yellow, green, cyan, pureWhite)
        val lightSubtle = ultraThinWorst(
            lightStripes, cream, wallpaperScrimCenterAlpha(false),
            glassTintLight, glassTintElevatedLight, ink, 0.70f, WALLPAPER_INPUT_GUARD_ALPHA_LIGHT,
        )
        val lightMuted = ultraThinWorst(
            lightStripes, cream, wallpaperScrimCenterAlpha(false),
            glassTintLight, glassTintElevatedLight, ink, 0.80f, WALLPAPER_INPUT_GUARD_ALPHA_LIGHT,
        )
        val darkSubtle = ultraThinWorst(
            darkStripes, darkSolid, wallpaperScrimCenterAlpha(true),
            glassTintDark, glassTintElevatedDark, white, 0.50f, WALLPAPER_INPUT_GUARD_ALPHA_DARK,
        )
        val darkMuted = ultraThinWorst(
            darkStripes, darkSolid, wallpaperScrimCenterAlpha(true),
            glassTintDark, glassTintElevatedDark, white, 0.70f, WALLPAPER_INPUT_GUARD_ALPHA_DARK,
        )
        assertTrue(lightSubtle >= 4.5f, "浅色 ULTRA_THIN 实底 subtle 须 ≥4.5:1（实际 $lightSubtle）")
        assertTrue(lightMuted >= 4.5f, "浅色 ULTRA_THIN 实底 muted 须 ≥4.5:1（实际 $lightMuted）")
        assertTrue(darkSubtle >= 4.5f, "深色 ULTRA_THIN 实底 subtle 须 ≥4.5:1（实际 $darkSubtle）")
        assertTrue(darkMuted >= 4.5f, "深色 ULTRA_THIN 实底 muted 须 ≥4.5:1（实际 $darkMuted）")
        // 负控①：无实底时浅色 subtle 4.35 <4.5（现役 0.67）—— 判据非恒真、实底必要；
        // 深色改钉**旧档 0.60**（W141 center 0.90 后无实底已 4.53，杠杆副作用如实登记）。
        val noPlateLight = ultraThinWorst(
            lightStripes, cream, wallpaperScrimCenterAlpha(false),
            glassTintLight, glassTintElevatedLight, ink, 0.70f, 0f,
        )
        val noPlateDark = ultraThinWorst(
            darkStripes, darkSolid, 0.60f,
            glassTintDark, glassTintElevatedDark, white, 0.50f, 0f,
        )
        assertTrue(noPlateLight < 4.5f, "无实底浅色 ULTRA_THIN subtle 须 <4.5:1（实际 $noPlateLight）—— 负控失效")
        assertTrue(
            noPlateDark < 4.5f,
            "无实底深色 ULTRA_THIN（旧档 0.60）须 <4.5:1（实际 $noPlateDark）—— 负控失效",
        )
        // 负控②：旧档 0.60 + 实底 alpha 降到 0.70（深色最劣）即破线 4.41 —— 钉住「深 0.88 不是随手填」。
        val thinPlate = ultraThinWorst(
            darkStripes, darkSolid, 0.60f,
            glassTintDark, glassTintElevatedDark, white, 0.50f, 0.70f,
        )
        assertTrue(
            thinPlate < 4.5f,
            "深色实底 0.70（旧档 0.60）须 <4.5:1（实际 $thinPlate）—— 0.88 的余量必须真实存在",
        )
        assertEquals(6.14f, lightSubtle, 0.02f, "浅色实底最劣值漂移须同笔订正 KDoc")
        assertEquals(4.96f, darkSubtle, 0.02f, "深色实底最劣值漂移须同笔订正 KDoc")
    }

    /**
     * W139 P2-1 后半 → W141 用户裁决（W139-ⓓ-1 杠杆①）：卡片路径弱文本原先 muted
     * 3.49~3.68 / subtle 2.56~3.16 <4.5；W141 把 scrim center 提到 **0.67/0.90**
     * （报告给 ≥0.67/≥0.89；实跑 0.89 深色 subtle 4.471 仍差 0.03 ⇒ 取满足 AA 的最小实值 0.90）。
     * 真实渐变底全矩阵（THIN 0.21 × 预设 0.8/1.0/1.25 × 极端条纹/纯黑纯白 × 上下填充）：
     * 浅 muted 5.71 / subtle 4.53、深 muted 7.41 / subtle 4.54 ✓ —— 改 ≥4.5 正控，ⓓ 销账。
     * 若日后调档使任一档 <4.5，本测试转红 ⇒ 同笔恢复档位或重开 ⓓ。
     */
    @Test
    fun cardWeakTextOnPhotoGlassAboveAaAfterScrimCenterLever() {
        fun cardWorst(
            stripes: List<Triple<Float, Float, Float>>,
            solid: Triple<Float, Float, Float>,
            scrim: Float,
            glassTop: Triple<Float, Float, Float>,
            glassElevated: Triple<Float, Float, Float>,
            fg: Triple<Float, Float, Float>,
            textAlpha: Float,
        ): Float {
            var worst = Float.MAX_VALUE
            for (stripe in stripes) {
                val bg1 = blend(stripe, solid, scrim)
                for (k in listOf(0.8f, 1f, 1.25f)) {
                    val top = blend(bg1, glassTop, 0.21f * k)
                    val bottom = blend(bg1, glassElevated, 0.21f * k * 0.72f)
                    for (bg in listOf(top, bottom)) {
                        val c = contrast(textEff(fg, textAlpha, bg), bg)
                        if (c < worst) worst = c
                    }
                }
            }
            return worst
        }
        val lightMuted = cardWorst(
            listOf(blue, red, green, pureBlack), cream, wallpaperScrimCenterAlpha(false),
            glassTintLight, glassTintElevatedLight, ink, 0.80f,
        )
        val lightSubtle = cardWorst(
            listOf(blue, red, green, pureBlack), cream, wallpaperScrimCenterAlpha(false),
            glassTintLight, glassTintElevatedLight, ink, 0.70f,
        )
        val darkMuted = cardWorst(
            listOf(yellow, green, cyan, pureWhite), darkSolid, wallpaperScrimCenterAlpha(true),
            glassTintDark, glassTintElevatedDark, white, 0.70f,
        )
        val darkSubtle = cardWorst(
            listOf(yellow, green, cyan, pureWhite), darkSolid, wallpaperScrimCenterAlpha(true),
            glassTintDark, glassTintElevatedDark, white, 0.50f,
        )
        assertTrue(
            lightMuted >= 4.5f && lightSubtle >= 4.5f && darkMuted >= 4.5f && darkSubtle >= 4.5f,
            "卡片弱文本须 ≥4.5（W141 center 0.67/0.90 已落地）：lightMuted=$lightMuted " +
                "lightSubtle=$lightSubtle darkMuted=$darkMuted darkSubtle=$darkSubtle",
        )
        assertEquals(5.71f, lightMuted, 0.02f, "浅 muted 模型值漂移（KDoc/ⓓ 销账同笔订正）")
        assertEquals(4.53f, lightSubtle, 0.02f, "浅 subtle 模型值漂移")
        assertEquals(7.41f, darkMuted, 0.02f, "深 muted 模型值漂移")
        assertEquals(4.54f, darkSubtle, 0.02f, "深 subtle 模型值漂移")
    }
}
