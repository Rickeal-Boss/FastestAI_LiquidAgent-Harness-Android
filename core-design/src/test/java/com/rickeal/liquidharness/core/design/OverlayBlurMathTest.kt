package com.rickeal.liquidharness.core.design

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * 覆盖层模糊管线的**纯数学**部分单测（W89）。
 *
 * 为什么这两条值得钉住：它们决定「背景模糊在动画中途会不会闪一下」，
 * 而这类缺陷**没有任何报错**、也不影响功能，只能靠真机逐帧看或靠单测。
 * W89 的真机取证（10s 慢拖 + 逐帧截图）证明旧实现在 `p<1` 全程重画内容，
 * 既产生"双重曝光"观感，又每帧多付 ~17ms（`gfxinfo` 50th 36ms → 关掉总闸 19ms）。
 *
 * 本测试只覆盖不依赖 Compose / Android 的判据；像素级结论以真机 `gfxinfo` 为准。
 */
class OverlayBlurMathTest {

    // ── coverThresholdOf ────────────────────────────────────────────────────

    @Test
    fun `覆盖阈值随半径增大而变小`() {
        // 同一缩放比下：半径越大，同样比例的 p 已经糊得越厉害 ⇒ 可以更早用缩略图替代内容。
        val scale = 0.237f
        val small = coverThresholdOf(scale, 15f)
        val large = coverThresholdOf(scale, 120f)
        assertTrue(large < small, "半径 120px 的阈值($large) 应小于 15px 的($small)")
    }

    @Test
    fun `覆盖阈值按 1-s`() {
        // 推导：(1/scale)/radiusPx 夹在 [0.03, 0.35]。
        // 默认档：scale = 256/1080 ≈ 0.237（256px 缩略图 / 1080px 物理宽）、
        // radius = 20dp × 3 = 60px（GlassConfig.overlayBlurRadius 默认 20f）
        // ⇒ (1/0.237)/60 ≈ 0.070 —— 即"交叉淡入只占前 ~7% 的进度"。
        // 旧注释写 19dp/57px/7.4% 是过时值，一并订正。
        val v = coverThresholdOf(0.237f, 60f)
        assertEquals(0.070f, v, 0.004f)
    }

    @Test
    fun `覆盖阈值在退化输入下夹到上界`() {
        // 半径为 0 / 缩放为 0 时不能返回 0 或 NaN：那会让"内容绘制"永远不被跳过
        // （0 阈值 ⇒ 除零）或让 alpha 恒为 1（一开就跳变）。
        assertEquals(0.35f, coverThresholdOf(0.237f, 0f))
        assertEquals(0.35f, coverThresholdOf(0f, 57f))
        // 极小半径 ⇒ 夹到上界，而不是算出一个 >1 的阈值。
        assertEquals(0.35f, coverThresholdOf(0.237f, 1f))
        // 极大半径 ⇒ 夹到下界，而不是 0。
        assertEquals(0.03f, coverThresholdOf(0.237f, 100_000f))
    }

    // ── thumbnailCoverAlpha ─────────────────────────────────────────────────

    @Test
    fun `不透明度两端精确`() {
        val cover = 0.074f
        assertEquals(0f, thumbnailCoverAlpha(0f, cover))
        // p 达到阈值即完全盖住 —— 之后必须严格为 1，否则会一直重画内容（性能回归）。
        assertEquals(1f, thumbnailCoverAlpha(cover, cover))
        assertEquals(1f, thumbnailCoverAlpha(1f, cover))
    }

    @Test
    fun `不透明度在区间内单调不减`() {
        val cover = 0.074f
        var prev = -1f
        var p = 0f
        while (p <= 0.2f) {
            val a = thumbnailCoverAlpha(p, cover)
            assertTrue(a >= prev, "p=$p 处 alpha 回退了（$prev → $a）")
            assertTrue(a in 0f..1f, "p=$p 处 alpha 越界：$a")
            prev = a
            p += 0.002f
        }
    }

    @Test
    fun `阈值为零时直接全覆盖`() {
        // coverFrom ≤ 0 属退化输入（半径 0 的档位）：不能除零成 NaN。
        assertEquals(1f, thumbnailCoverAlpha(0.5f, 0f))
        assertEquals(1f, thumbnailCoverAlpha(0.5f, -1f))
    }

    // ── foregroundRepaintEnabled（W132 / D 线顶栏消隐修复）──────────────────

    @Test
    fun `cover满格后抽屉前景重绘不得关闭`() {
        // 根因锚点：cover==1 时真实内容被缩略图跳过、顶栏被冻结在首帧 —— 这正是必须
        // 重绘的时刻。把实现改成 reveal>0 && cover < 1（缺陷版）⇒ 本断言立刻红。
        assertTrue(foregroundRepaintEnabled(true, 1f, 1f))
        // cover=0：原路径 if(cover<1) drawContent() 已经画过顶栏，补绘属重复绘制（零成本纪律）。
        assertFalse(foregroundRepaintEnabled(true, 1f, 0f))
        // 无 provider（单测 / preview）：原序零改动。
        assertFalse(foregroundRepaintEnabled(false, 1f, 1f))
        // reveal=0：对话框/面板驱动（抽屉没动）—— 不能把清晰顶栏画到糊背景上，守 W89。
        assertFalse(foregroundRepaintEnabled(true, 0f, 1f))
    }

    @Test
    fun `cover未满格不得补绘`() {
        // W133 P2-1：cover∈(0,1) 时原路径 if(cover<1f) 已画过内容 ⇒ 补绘 = 双重叠画。
        assertFalse(foregroundRepaintEnabled(true, 1f, 0.5f))
        assertFalse(foregroundRepaintEnabled(true, 1f, 0.999f))
        assertFalse(foregroundRepaintEnabled(true, 0.5f, 0.3f))
        // 满格 + 极小 reveal 仍必须重绘（顶栏被冻结的首帧时刻）。
        assertTrue(foregroundRepaintEnabled(true, 0.01f, 1f))
    }

    // ── bandFadeAlpha（W134 P2-1 条带底缘渐隐）────────────────────────────────

    @Test
    fun `条带底缘渐隐两端精确且单调衰减`() {
        // W133 真机实测：clipRect 硬切在条带底缘（y≈306..310）留 5px 亮带（Δ≈6.8~20）。
        // 修复 = 条带最下方 12dp 渐隐区：清晰内容线性让位给缩略图，底缘无硬切。
        val fadeTop = 268f
        val bandBottom = 304f
        // 端点：渐隐区顶全清晰、底缘全让位。
        assertEquals(1f, bandFadeAlpha(fadeTop, fadeTop, bandBottom), 1e-6f)
        assertEquals(0f, bandFadeAlpha(bandBottom, fadeTop, bandBottom), 1e-6f)
        // 区间内单调不减（y 越大 alpha 越小）+ 中点线性半程。
        assertEquals(0.5f, bandFadeAlpha((fadeTop + bandBottom) / 2f, fadeTop, bandBottom), 1e-5f)
        var prev = 1.1f
        var y = fadeTop
        while (y <= bandBottom) {
            val a = bandFadeAlpha(y, fadeTop, bandBottom)
            assertTrue(a <= prev, "y=$y 处 alpha 必须单调衰减（$prev → $a）")
            assertTrue(a in 0f..1f, "y=$y 处 alpha 越界：$a")
            prev = a
            y += 1f
        }
        // 渐隐区外的越界输入钳到端点（条带上部 / 底缘以下）。
        assertEquals(1f, bandFadeAlpha(0f, fadeTop, bandBottom), 1e-6f)
        assertEquals(0f, bandFadeAlpha(bandBottom + 40f, fadeTop, bandBottom), 1e-6f)
    }

    @Test
    fun `渐隐区退化时归零不除零`() {
        // fadeTop ≥ bandBottom（条带比渐隐区还矮的极端配置）：不能除零成 NaN。
        assertEquals(0f, bandFadeAlpha(100f, 304f, 304f), 0f)
        assertEquals(0f, bandFadeAlpha(100f, 320f, 304f), 0f)
    }

    // ── W135：条带渐隐生产接线 + 色标纯函数（P2-2）────────────────────────────

    @Test
    fun `条带渐隐色标由纯函数生成且退化安全`() {
        // 生产常量 TOP_BAR_BAND_FADE_DP（12dp @3x = 36px）与判据同源。
        assertTrue(TOP_BAR_BAND_FADE_DP > 0f, "渐隐区高度必须为正；改 0 即退回 W133 硬切")
        val band = 900f
        val fadeTop = band - TOP_BAR_BAND_FADE_DP * 3f
        val stops = bandFadeStops(fadeTop, band)
        assertEquals(3, stops.size)
        assertEquals(0f, stops[0], 0f)
        assertEquals(1f, stops[2], 0f)
        assertEquals(fadeTop / band, stops[1], 1e-4f)
        // 色阶与 bandFadeAlpha 同源：顶 1、渐隐区顶 1、底缘 0（生产直接消费这三值）。
        assertEquals(1f, bandFadeAlpha(0f, fadeTop, band), 1e-5f)
        assertEquals(1f, bandFadeAlpha(fadeTop, fadeTop, band), 1e-5f)
        assertEquals(0f, bandFadeAlpha(band, fadeTop, band), 1e-5f)
        // 退化（渐隐区 ≥ 条带 / 条带高 ≤ 0）：三段色标仍非降序、色阶全 0（全让位给缩略图）。
        for (degenerate in listOf(
            bandFadeStops(band, band),
            bandFadeStops(band + 10f, band),
            bandFadeStops(0f, 0f),
        )) {
            assertEquals(3, degenerate.size)
            assertTrue(degenerate[0] <= degenerate[1] && degenerate[1] <= degenerate[2])
            assertEquals(0f, degenerate.first(), 0f)
            assertEquals(1f, degenerate.last(), 0f)
        }
        assertEquals(0f, bandFadeAlpha(0f, band, band), 0f)
    }

    @Test
    fun `条带渐隐生产实现消费同源纯函数且保留DstIn离屏合成`() {
        // 源码形态钉（W135 P2-2 / 外审变异 m2·m13）：改渐变末色、退回裸 clipRect 硬切、
        // 删调用点 —— 任一都必须让本条变红。区间钉在 repaintTopBarBand 函数体内。
        val source = listOf(
            File("src/main/java/com/rickeal/liquidharness/core/design/OverlayBackdropBlur.kt"),
            File("core-design/src/main/java/com/rickeal/liquidharness/core/design/OverlayBackdropBlur.kt"),
        ).firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "OverlayBackdropBlur.kt 源码不可达——本钉子不得静默跳过")
        val fn = source!!.indexOf("private fun ContentDrawScope.repaintTopBarBand(")
        assertTrue(fn > 0, "锚点自检：repaintTopBarBand 必须存在")
        val end = source.indexOf("\n}", fn).let { if (it > fn) it else source.length }
        val region = source.substring(fn, end)
        assertTrue(region.contains("bandFadeAlpha("), "repaintTopBarBand 必须消费 bandFadeAlpha")
        assertTrue(region.contains("bandFadeStops("), "repaintTopBarBand 必须消费 bandFadeStops")
        assertTrue(
            region.contains("Color.Black.copy(alpha = bandFadeAlpha("),
            "渐隐色阶必须由 bandFadeAlpha 生成（退回全黑常量 ⇒ 硬切）",
        )
        assertTrue(region.contains("saveLayer("), "条带重绘必须走 saveLayer 离屏合成")
        assertTrue(region.contains("BlendMode.DstIn"), "渐隐必须走 DstIn 遮罩")
        val call = source.indexOf("repaintTopBarBand(bandMask, topBarBandPx, fadePx)")
        assertTrue(call > 0 && call != fn, "drawWithContent 覆盖分支必须调用 repaintTopBarBand(bandMask, topBarBandPx, fadePx)")
        // W196：掩码 / saveLayer 空 Paint 必须复用（逐帧重建被 BandMaskCache 取代）
        assertTrue(region.contains("BandMaskCache"), "repaintTopBarBand 必须走 BandMaskCache 复用掩码")
    }
}
