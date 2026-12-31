package com.rickeal.liquidharness.feature.settings

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * W135（探路件需求①②）：自定义壁纸与设置页负载优化的**接线形态**判据。
 *
 * 两条都是「代码写对了但没接上」会静默失效的形状：
 *  - 壁纸：根组合 provide 了 LocalWallpaperImage，但外壳兜底 GlassWallpaper 不透传 ⇒
 *    转场帧露默认壁纸；设置页不挂 WallpaperRows ⇒ 无入口；
 *  - W136 P2-2：解码窗口期不置 LocalWallpaperDecoding ⇒ 「读取中」被误报成失败；
 *  - W136 P2-1：WallpaperFade 照片态整体跳过 ⇒ W131 P1/P2 防叠印/防压字回归；
 *  - W136 P2-3：O1（frozen = !isScrollInProgress）已回退（零收益 + 静止期冻旧帧），
 *    负控钉防无代际方案时悄悄接回。
 */
class WallpaperWiringTest {

    private fun readSource(vararg candidates: String): String {
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "源码不可达（已试 ${candidates.toList()}）—— 本钉子不得静默跳过")
        return source!!
    }

    private fun appSource(relative: String): String =
        readSource("../app-ui/$relative", "app-ui/$relative")

    private fun settingsSource(relative: String): String =
        readSource(relative, "feature-settings/$relative")

    private fun designSource(relative: String): String =
        readSource(
            "../core-design/src/main/java/com/rickeal/liquidharness/core/design/$relative",
            "core-design/src/main/java/com/rickeal/liquidharness/core/design/$relative",
        )

    private fun chatSource(relative: String): String =
        readSource(
            "../feature-chat/src/main/java/com/rickeal/liquidharness/feature/chat/$relative",
            "feature-chat/src/main/java/com/rickeal/liquidharness/feature/chat/$relative",
        )

    @Test
    fun harnessAppProvidesDecodedWallpaperImage() {
        val source = appSource("src/main/java/com/rickeal/liquidharness/ui/HarnessApp.kt")
        assertTrue(source.contains("LocalWallpaperImage provides wallpaper"), "根组合必须 provide LocalWallpaperImage")
        assertTrue(source.contains("WallpaperDecoder.decode("), "壁纸必须经 WallpaperDecoder 降采样解码")
        assertTrue(source.contains("container.settings.wallpaperUri"), "壁纸 uri 单一真值源 = DataStore")
        // W136 P2-2：解码窗口期必须区分「读取中 / 失败」；W137（三席复审 U3/Q2）：
        // decoding 改组合期派生态 —— 命令式置位在 uri 写盘帧与冷启动首帧各有一帧
        // 「失败」误报（hasWallpaper=true, decoding=false, applied=false 命中 failed）。
        assertTrue(
            source.contains("LocalWallpaperDecoding provides decoding"),
            "根组合必须 provide LocalWallpaperDecoding（否则读取中误报失败）",
        )
        assertTrue(
            source.contains("val decoding = wallpaperUri.isNotBlank() && decodedUri != wallpaperUri"),
            "decoding 必须为组合期派生态（decodedUri 落后于 uri 即读取中，无帧隙）",
        )
        // W139 P2-2：消费点钉 —— 删 `decodedUri = …` 写回会令 decoding 恒 true（副标题永停读取中），
        // W138 的声明级钉对此全绿 ⇒ 必须钉实际赋值。
        assertTrue(
            source.contains("decodedUri = wallpaperUri.ifBlank { \"\" }"),
            "解码窗口关闭必须写回 decodedUri（删该赋值 = decoding 恒 true，必红）",
        )
        assertFalse(
            source.contains("wallpaperDecoding"),
            "不得回退命令式 wallpaperDecoding 置位（W137 派生形态已消一帧闪现）",
        )
    }

    @Test
    fun appScaffoldFallbackWallpaperPassesBackgroundImage() {
        val source = appSource("src/main/java/com/rickeal/liquidharness/ui/AppScaffold.kt")
        assertTrue(
            source.contains("backgroundImage = LocalWallpaperImage.current"),
            "外壳兜底 GlassWallpaper 必须透传 backgroundImage（否则转场帧露默认壁纸）",
        )
    }

    @Test
    fun settingsScreenWiresWallpaperRowsAndPhotoFade() {
        val screen = settingsSource("src/main/java/com/rickeal/liquidharness/feature/settings/SettingsScreen.kt")
        assertTrue(screen.contains("WallpaperRows("), "外观组必须挂 WallpaperRows 入口")
        // W136 P2-1：照片态不再整体跳过（跳过 = W131 P1/P2 回归）⇒ 钉 plateau 常量 + 无早退。
        // W138：WallpaperFade 上收 core-design 公开单源（对话守底带同族），钉随实现走。
        val fade = designSource("WallpaperFade.kt")
        assertFalse(
            fade.contains("if (LocalWallpaperImage.current != null) return"),
            "WallpaperFade 不得恢复照片态整体跳过（防叠印/防压字回归）",
        )
        assertTrue(
            fade.contains("const val WALLPAPER_FADE_PHOTO_ALPHA = 0.72f") && fade.contains("WALLPAPER_FADE_PHOTO_ALPHA"),
            "照片态渐隐必须走半透明 plateau（实底带压照片的代价由透明度换掉）",
        )
        // W139 P2-2：消费点钉 —— W138 的「声明级」钉在 `val color = base`（照片分支失效）下仍绿。
        assertTrue(
            fade.contains("val photo = LocalWallpaperImage.current != null") &&
                fade.contains("val color = if (photo) base.copy(alpha = WALLPAPER_FADE_PHOTO_ALPHA) else base"),
            "WallpaperFade 照片态分支必须真的消费 photo 与 plateau（照片分支改回 else base 必红）",
        )
        assertTrue(
            screen.contains("WallpaperFade(") && fade.contains("fun WallpaperFade("),
            "设置页必须挂 WallpaperFade（顶部标题区 + 底部坞带）",
        )
        val route = settingsSource("src/main/java/com/rickeal/liquidharness/feature/settings/SettingsRoute.kt")
        assertTrue(
            route.contains("container.settings.wallpaperUri.collectAsStateWithLifecycle("),
            "SettingsRoute 必须从 DataStore 回显壁纸 uri",
        )
        assertTrue(route.contains("onPickWallpaper = viewModel::setWallpaperUri"), "选图回调必须接写盘")
        val rows = settingsSource("src/main/java/com/rickeal/liquidharness/feature/settings/WallpaperRows.kt")
        assertTrue(rows.contains("takePersistableUriPermission("), "SAF 选图必须申请持久读权限")
        assertTrue(rows.contains("ActivityResultContracts.OpenDocument()"), "必须走 SAF OpenDocument（零权限弹窗）")
        assertTrue(
            rows.contains("wallpaperSubtitleRes("),
            "副标题必须走四态纯函数（W136 P2-2：读取中 ≠ 失败）",
        )
        // W139 P2-2：消费点钉 —— `decoding = false`（解码窗口重新误报失败）曾对 W138 声明级钉全绿。
        assertTrue(
            rows.contains("decoding = LocalWallpaperDecoding.current"),
            "副标题必须消费 LocalWallpaperDecoding（decoding 写死 false 必红）",
        )
        // W137（三席复审 U4）：换图 / 恢复默认必须释放旧持久授权（系统 128/512 上限，
        // 只取不还 → 耗尽后重启静默失效且无法自愈）。
        assertTrue(
            rows.contains("releasePersistableUriPermission("),
            "旧 uri 持久授权必须释放（防授权累积耗尽）",
        )
        // W138（三席复审 U1/P2-1）+ W139 P2-2：release 必须在 take **之前**，且钉成
        // 「调用计数 + 区间形态」—— W138 的裸 `indexOf("releaseOldGrant()")` 被函数定义自身的
        // 同名字串满足：两处调用一起删掉、只留死函数定义时不等式仍为 true（全绿）。
        val defCount = Regex("""fun releaseOldGrant\(\)""").findAll(rows).count()
        val callCount = Regex("""releaseOldGrant\(\)""").findAll(rows).count() - defCount
        assertEquals(1, defCount, "releaseOldGrant 定义必须恰 1 处")
        assertEquals(2, callCount, "releaseOldGrant 调用必须恰 2 处（选图回调 + 恢复默认行）—— 删任一调用必红")
        val launcherStart = rows.indexOf("rememberLauncherForActivityResult(")
        val takeIdx = rows.indexOf("takePersistableUriPermission(")
        assertTrue(launcherStart in 0 until takeIdx, "锚点自检：launcher 必须在 takePersistableUriPermission 之前")
        assertTrue(
            rows.substring(launcherStart, takeIdx).contains("releaseOldGrant()"),
            "launcher 内 releaseOldGrant() 必须先于 takePersistableUriPermission（区间钉：顺序颠倒必红）",
        )
        assertTrue(
            rows.contains("onClick = { releaseOldGrant(); onClearWallpaper() }"),
            "恢复默认行必须调用 releaseOldGrant()（残留旧授权 = 128 上限累积）",
        )
        // W144-F2（U8 销账）：release / take 失败不得完全静默 —— runCatching 必须接
        // onFailure log（授权泄漏可排查）；「容忍已失效」语义不变（异常照吞只留痕）。
        assertTrue(
            rows.contains(".onFailure { e ->") &&
                rows.contains("releasePersistableUriPermission failed:"),
            "releaseOldGrant 失败必须落 log（runCatching 裸吞 = U8 回归必红）",
        )
        assertTrue(
            rows.contains("takePersistableUriPermission failed:"),
            "take 失败必须落 log（provider 不支持持久授权时静默降级 = 排查失明）",
        )
    }

    /** W140 C（取代 W138 C2 / W139 P3-3 的全宽守底带）：对话底栏四处裸压文本改挂局部护读 chip
     * （photoGuardChip，wallpaperSolid × wallpaperInputGuardAlpha）—— 全宽守底带与旧照片接线已从
     * ChatInputSlot 移除。 */
    @Test
    fun chatBottomBareTextChipsWired() {
        val slot = chatSource("ChatInputSlot.kt")
        assertTrue(
            !slot.contains("photoInputGuard") &&
                !slot.contains("photoGuardChip") &&
                !slot.contains("LocalWallpaperImage"),
            "ChatInputSlot 的全宽守底带与旧照片接线必须已移除（W140 C：裸压文本改局部 chip）",
        )
        val fade = designSource("WallpaperFade.kt")
        assertTrue(
            fade.contains("fun Modifier.photoGuardChip(horizontal: Dp = 8.dp, vertical: Dp = 2.dp)") &&
                fade.contains("wallpaperInputGuardAlpha(colors.isDark)") &&
                !fade.contains("fun Modifier.photoInputGuard("),
            "WallpaperFade 必须提供 photoGuardChip 并消费 isDark（alpha 写死 / 死代码回归必红）",
        )
        val screen = chatSource("ChatScreen.kt")
        assertTrue(
            Regex("""photoGuardChip\(\)""").findAll(screen).count() >= 2,
            "ChatScreen 的 StatusLine / 用量两处裸压文本必须挂 photoGuardChip（删任一必红）",
        )
        assertTrue(
            Regex("""photoGuardChip\(\)""").findAll(chatSource("ChatContextMeter.kt")).count() >= 1,
            "ChatContextMeter 必须挂 photoGuardChip",
        )
        assertTrue(
            chatSource("ChatInputBar.kt").contains("photoGuardChip(horizontal = 6.dp)"),
            "ChatInputBar 的附件名裸压文本必须挂 photoGuardChip(horizontal = 6.dp)",
        )
    }

    /** W139 P2-2（P3-1 报告）：横屏 COMPACT 档 —— `if (compactHeight) 1f else 0.7f` 写成 0.7f 曾全绿。 */
    @Test
    fun chatMessageListCompactHeightBranchPinnedInSource() {
        val list = chatSource("ChatMessageList.kt")
        assertTrue(
            list.contains("val compactHeight = rememberWindowSizeClass().height == WindowHeightClass.COMPACT") &&
                list.contains("if (compactHeight) 1f else 0.7f") &&
                list.contains("verticalPadding = if (compactHeight) 16.dp else 40.dp"),
            "横屏 COMPACT 空态满高 1f + 16dp 内边距必须被消费（改回 0.7f / 40dp 必红）",
        )
    }

    /** W139 P2-1 / W141 P2：照片态 ULTRA_THIN 弱文本面必须传 `photoGuard = true`（删任一处
     * 实底 = 该面弱文本回到 2.44~3.32:1）。七个消费面逐一钉死（W141 补 ChatTopBar 第 7 面）。 */
    @Test
    fun ultraThinWeakTextSurfacesUsePhotoGuard() {
        val checks = listOf(
            "GlassChip.kt" to designSource("GlassChip.kt"),
            "GlassTextField.kt" to designSource("GlassTextField.kt"),
            "GlassTopBar.kt" to designSource("GlassTopBar.kt"),
            "GlassSurface.kt" to designSource("GlassSurface.kt"),
            "ChatInputBar.kt" to chatSource("ChatInputBar.kt"),
            "ChatTopBar.kt" to chatSource("ChatTopBar.kt"),
            "AppNavigationBars.kt" to readSource(
                "../core-overlay/src/main/java/com/rickeal/liquidharness/core/overlay/AppNavigationBars.kt",
                "core-overlay/src/main/java/com/rickeal/liquidharness/core/overlay/AppNavigationBars.kt",
            ),
        )
        for ((name, src) in checks) {
            assertTrue(
                src.contains("photoGuard = true") || src.contains("photoGuard = !selected"),
                "$name 的 ULTRA_THIN 弱文本面必须传 photoGuard（删实底必红）",
            )
        }
        // W141 P2（第 7 面）：流式轮次指示胶囊 label 用 onGlassSubtle，photoGuard 必须挂在
        // 同一条 .liquidGlass(ULTRA_THIN…) 链上（只在文件别处传 true = 该胶囊仍裸奔 ⇒ 必红）。
        val topBar = chatSource("ChatTopBar.kt")
        val indicatorIdx = topBar.indexOf(
            "GlassThinkingIndicator(label = stringResource(R.string.chat_round_indicator",
        )
        val glassIdx = topBar.lastIndexOf(".liquidGlass(", indicatorIdx)
        assertTrue(indicatorIdx > 0, "ChatTopBar 流式轮次指示胶囊调用必须存在")
        assertTrue(glassIdx in 0 until indicatorIdx, "轮次胶囊必须在 GlassThinkingIndicator 前挂 .liquidGlass(…)")
        assertTrue(
            topBar.substring(glassIdx, indicatorIdx).contains("photoGuard = true"),
            "ChatTopBar 流式轮次胶囊必须传 photoGuard = true（删该参数 = 第 7 面弱文本裸奔必红）",
        )
        assertTrue(
            designSource("GlassSurface.kt").contains("photoGuard = photoGuard"),
            "LiquidGlassSurface 必须把 photoGuard 透传给 liquidGlass（漏透传 = 附件条实底失效）",
        )
        assertTrue(
            designSource("LiquidGlassModifier.kt").contains("drawRoundRect(color = photoGuardColor, cornerRadius = corner)"),
            "liquidGlass 必须真的绘制照片态护读实底（删 drawRoundRect 必红）",
        )
    }

    /** W136 P2-3 负控：O1 已回退 —— 无内容代际方案不得悄悄接回 frozen（静止期冻旧帧）。 */
    @Test
    fun settingsScreenDoesNotReintroduceFrozenWithoutGenerationKey() {
        val screen = settingsSource("src/main/java/com/rickeal/liquidharness/feature/settings/SettingsScreen.kt")
        assertFalse(
            screen.contains("frozen = !scrollState.isScrollInProgress"),
            "O1 已回退：frozen 接线不得在无内容代际失效方案时回归（W135 P2-A 静止期冻旧帧）",
        )
        val veil = readSource(
            "../core-design-liquid/src/main/java/com/rickeal/liquidharness/core/design/liquid/effects/ProgressiveVeil.kt",
            "core-design-liquid/src/main/java/com/rickeal/liquidharness/core/design/liquid/effects/ProgressiveVeil.kt",
        )
        assertTrue(
            veil.contains("重放帧的失效条件只有尺寸变化"),
            "ProgressiveVeil KDoc 必须如实记载 frozen 的旧帧风险（W136 订正）",
        )
    }

    /** W136 P2-2：副标题四态状态机（默认 / 读取中 / 已应用 / 失败），行为级纯函数判据。 */
    @Test
    fun wallpaperSubtitleStateMachineCoversAllFourStates() {
        assertEquals(
            R.string.settings_wallpaper_default,
            wallpaperSubtitleRes(hasWallpaper = false, decoding = false, applied = false),
            "无壁纸 ⇒ 默认文案",
        )
        assertEquals(
            R.string.settings_wallpaper_reading,
            wallpaperSubtitleRes(hasWallpaper = true, decoding = true, applied = false),
            "uri 已写盘、解码进行中 ⇒ 读取中（不得误报失败）",
        )
        assertEquals(
            R.string.settings_wallpaper_applied,
            wallpaperSubtitleRes(hasWallpaper = true, decoding = false, applied = true),
            "解码完成 ⇒ 已应用",
        )
        assertEquals(
            R.string.settings_wallpaper_failed,
            wallpaperSubtitleRes(hasWallpaper = true, decoding = false, applied = false),
            "解码结束仍无位图 ⇒ 失败",
        )
        // 读取中优先于 applied（解码新图期间不闪「已应用」）。
        assertEquals(
            R.string.settings_wallpaper_reading,
            wallpaperSubtitleRes(hasWallpaper = true, decoding = true, applied = true),
            "decoding 优先级高于 applied",
        )
    }
}
