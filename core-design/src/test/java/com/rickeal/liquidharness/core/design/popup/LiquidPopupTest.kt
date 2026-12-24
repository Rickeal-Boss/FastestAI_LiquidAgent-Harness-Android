package com.rickeal.liquidharness.core.design.popup

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import java.io.File
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [LiquidPopupProgress] 表驱动判据（W126 批A / ⑩；溢出菜单接线批补 P1 纯函数）。
 *
 * 钉的是纯函数与弹簧规格：contentAlpha 的端点 / 单调性 / smoothstep 中点、两轴弹簧
 * 的欠阻尼与刚度差（蛋形相位差的来源）、纵向先行量；接线批补 SCALE_FLOOR /
 * panelAlpha / pivotFractionOf（P1 坐标系修正的落点）/ 右对齐放置。绘制形态
 * （blob 观感）由真机逐帧截图判据负责，本类不冒充。
 */
class LiquidPopupTest {

    @Test
    fun contentAlphaIsZeroBeforeLateFadeStart() {
        assertEquals(0f, LiquidPopupProgress.contentAlpha(0f), 1e-6f)
        assertEquals(0f, LiquidPopupProgress.contentAlpha(LiquidPopupProgress.CONTENT_ALPHA_START), 1e-6f)
        // 起点之前（含负值钳制）一律透明。
        assertEquals(0f, LiquidPopupProgress.contentAlpha(-0.5f), 1e-6f)
    }

    @Test
    fun contentAlphaIsOneWhenScaleSettled() {
        assertEquals(1f, LiquidPopupProgress.contentAlpha(1f), 1e-6f)
        // 越界（弹簧过冲把 scale 推过 1）钳制在 1。
        assertEquals(1f, LiquidPopupProgress.contentAlpha(1.5f), 1e-6f)
    }

    @Test
    fun contentAlphaMidpointIsSmoothstepHalf() {
        val mid = (LiquidPopupProgress.CONTENT_ALPHA_START + 1f) / 2f
        assertEquals(0.5f, LiquidPopupProgress.contentAlpha(mid), 1e-4f)
    }

    @Test
    fun contentAlphaIsMonotonicNonDecreasing() {
        var prev = LiquidPopupProgress.contentAlpha(0f)
        var steps = 0
        var t = 0.05f
        while (t <= 1f) {
            val cur = LiquidPopupProgress.contentAlpha(t)
            assertTrue("contentAlpha must be non-decreasing at t=$t", cur >= prev - 1e-6f)
            prev = cur
            t += 0.05f
            steps++
        }
        assertTrue("sampling must cover the curve", steps >= 15)
    }

    @Test
    fun scaleYSpringIsUnderdampedAndStifferThanX() {
        val y = LiquidPopupProgress.scaleYSpec()
        val x = LiquidPopupProgress.scaleXSpec()
        // 欠阻尼 = 液体过冲的来源；阻尼 1 = 临界（无过冲）。
        assertTrue("scaleY must be underdamped", y.dampingRatio < 1f)
        assertTrue("scaleX must be underdamped", x.dampingRatio < 1f)
        // 纵向刚度更大 ⇒ 先到位，与先行量共同构成蛋形窗口。
        assertTrue("scaleY stiffness must exceed scaleX", y.stiffness > x.stiffness)
        assertEquals(0.7f, y.dampingRatio, 1e-6f)
    }

    @Test
    fun scaleYLeadIsPositiveButShort() {
        assertTrue(LiquidPopupProgress.SCALE_Y_LEAD_MS > 0)
        // 蓝本全程 ≈270ms：先行量必须是「相位差」而不是「第二拍」。
        assertTrue(LiquidPopupProgress.SCALE_Y_LEAD_MS < 120)
    }

    @Test
    fun dismissSpecIsShortCriticalTween() {
        val spec = LiquidPopupProgress.dismissSpec()
        assertEquals(180, spec.durationMillis)
        // 收回无过冲：FastOutSlowIn 端点值收敛到 1 且末端斜率为 0。
        assertEquals(1f, FastOutSlowInEasing.transform(1f), 1e-6f)
        assertTrue(abs(FastOutSlowInEasing.transform(0.9f) - 1f) < 0.05f)
    }

    // ── 溢出菜单接线批（P1 修正落点）────────────────────────────────────────

    @Test
    fun scaleFloorIsVisibleBlockBelowContentAlphaStart() {
        assertEquals(0.18f, LiquidPopupProgress.SCALE_FLOOR, 1e-6f)
        // 起跳块必须早于内容淡入：内容在 SCALE_FLOOR 时仍完全透明。
        assertTrue(
            "SCALE_FLOOR 必须 < CONTENT_ALPHA_START，否则首帧内容先于形出现",
            LiquidPopupProgress.SCALE_FLOOR < LiquidPopupProgress.CONTENT_ALPHA_START,
        )
    }

    @Test
    fun panelAlphaIsZeroAtFloorAndOneWhenSettled() {
        assertEquals(0f, LiquidPopupProgress.panelAlpha(LiquidPopupProgress.SCALE_FLOOR), 1e-6f)
        assertEquals(1f, LiquidPopupProgress.panelAlpha(1f), 1e-6f)
        // 越界钳制：过冲（>1）与异常值（<floor）都收敛到端点。
        assertEquals(1f, LiquidPopupProgress.panelAlpha(1.5f), 1e-6f)
        assertEquals(0f, LiquidPopupProgress.panelAlpha(0f), 1e-6f)
    }

    @Test
    fun pivotFractionOfFallsBackToCenterOnEmptyPanel() {
        // 首帧未布局（panelSize = 0）兜底中心，不得除零产生 NaN。
        val origin = LiquidPopupProgress.pivotFractionOf(
            anchor = Offset(100f, 100f),
            rootOrigin = Offset.Zero,
            panelOrigin = Offset.Zero,
            panelSize = Offset.Zero,
        )
        assertEquals(0.5f, origin.pivotFractionX, 1e-6f)
        assertEquals(0.5f, origin.pivotFractionY, 1e-6f)
    }

    @Test
    fun pivotFractionOfClampsOutsideAnchorToEdges() {
        // 锚点在面板左上外侧 → (0,0)；右下外侧 → (1,1)。贴边展开与历史行为一致。
        val tl = LiquidPopupProgress.pivotFractionOf(
            anchor = Offset(-50f, -50f),
            rootOrigin = Offset.Zero,
            panelOrigin = Offset(100f, 100f),
            panelSize = Offset(200f, 100f),
        )
        assertEquals(0f, tl.pivotFractionX, 1e-6f)
        assertEquals(0f, tl.pivotFractionY, 1e-6f)
        val br = LiquidPopupProgress.pivotFractionOf(
            anchor = Offset(500f, 400f),
            rootOrigin = Offset.Zero,
            panelOrigin = Offset(100f, 100f),
            panelSize = Offset(200f, 100f),
        )
        assertEquals(1f, br.pivotFractionX, 1e-6f)
        assertEquals(1f, br.pivotFractionY, 1e-6f)
    }

    @Test
    fun pivotFractionOfMapsAnchorInsidePanelLinearly() {
        // 面板 origin=(100,100)、尺寸 (200,100)：anchor=(200,150) → (0.5, 0.5)。
        val mid = LiquidPopupProgress.pivotFractionOf(
            anchor = Offset(200f, 150f),
            rootOrigin = Offset.Zero,
            panelOrigin = Offset(100f, 100f),
            panelSize = Offset(200f, 100f),
        )
        assertEquals(0.5f, mid.pivotFractionX, 1e-6f)
        assertEquals(0.5f, mid.pivotFractionY, 1e-6f)
        // 非零 rootOrigin 先平移锚点：rootOrigin=(50,50) → anchorInPopup=(150,100) → (0.25, 0)。
        val shifted = LiquidPopupProgress.pivotFractionOf(
            anchor = Offset(200f, 150f),
            rootOrigin = Offset(50f, 50f),
            panelOrigin = Offset(100f, 100f),
            panelSize = Offset(200f, 100f),
        )
        assertEquals(0.25f, shifted.pivotFractionX, 1e-6f)
        assertEquals(0f, shifted.pivotFractionY, 1e-6f)
    }

    @Test
    fun contentAlphaEndpointsHaveZeroSlope() {
        val start = LiquidPopupProgress.CONTENT_ALPHA_START
        val eps = 0.05f
        val nearStart = LiquidPopupProgress.contentAlpha(start + eps) - LiquidPopupProgress.contentAlpha(start)
        // smoothstep 端点斜率 0（实测增量 ≈0.017）；线性实现同处 = eps/(1-start) ≈ 0.077。
        assertTrue("start slope must be near zero (smoothstep)", nearStart < 0.03f)
        val nearEnd = LiquidPopupProgress.contentAlpha(1f) - LiquidPopupProgress.contentAlpha(1f - eps)
        assertTrue("end slope must be near zero (smoothstep)", nearEnd < 0.03f)
    }

    @Test
    fun placementOffsetTopEndAlignsRightEdgeBelowAnchor() {
        // TopEnd 基准边在 rootWidth：offset.x = anchor.x - rootWidth（负值把右缘拉回
        // anchor.x）；offset.y = anchor.y + gap（顶边 = 锚点下方 6dp）。
        val offset = LiquidPopupProgress.placementOffsetTopEnd(
            anchorX = 1000f,
            anchorY = 200f,
            rootWidthPx = 1080,
            panelWidthPx = 720,
            gapPx = 18f,
            marginPx = 48f,
        )
        assertEquals(-80, offset.x)
        assertEquals(218, offset.y)
    }

    @Test
    fun placementOffsetTopEndClampsLeftEdgeIntoMargin() {
        // W128 回归：anchorX=708 / 720px 面板（240dp@3x）原始左缘 = -12px ⇒ clamp 到 48px 边距。
        val offset = LiquidPopupProgress.placementOffsetTopEnd(
            anchorX = 708f,
            anchorY = 281f,
            rootWidthPx = 1080,
            panelWidthPx = 720,
            gapPx = 18f,
            marginPx = 48f,
        )
        assertEquals(48 - (1080 - 720), offset.x)
        assertEquals(299, offset.y)
    }

    // ── W140 D：附件菜单「向上展开」放置（BottomStart 基准）──────────────────

    @Test
    fun placementOffsetBottomStartAlignsLeftEdgeAboveAnchor() {
        // 左下锚点向上展开：x = anchorX（≥ margin 不夹）；y = anchorY − gap − panelHeight。
        val offset = LiquidPopupProgress.placementOffsetBottomStart(
            anchorX = 60f,
            anchorY = 2200f,
            rootWidthPx = 1080,
            panelWidthPx = 720,
            panelHeightPx = 300,
            gapPx = 18f,
            marginPx = 48f,
        )
        assertEquals(IntOffset(x = 60, y = 1882), offset)
    }

    @Test
    fun placementOffsetBottomStartClampsIntoMargins() {
        // 右缘越界：anchorX=1050 ⇒ x 夹到 1080 − 720 − 48 = 312；y 恒 = anchorY − gap − panelHeight。
        val right = LiquidPopupProgress.placementOffsetBottomStart(
            anchorX = 1050f, anchorY = 200f, rootWidthPx = 1080,
            panelWidthPx = 720, panelHeightPx = 100, gapPx = 10f, marginPx = 48f,
        )
        assertEquals(312, right.x)
        assertEquals(90, right.y)
        // 左缘越界：anchorX=10 ⇒ x 夹到 margin = 48。
        val left = LiquidPopupProgress.placementOffsetBottomStart(
            anchorX = 10f, anchorY = 200f, rootWidthPx = 1080,
            panelWidthPx = 720, panelHeightPx = 100, gapPx = 10f, marginPx = 48f,
        )
        assertEquals(48, left.x)
        // 退化（面板比可用宽还宽 ⇒ min > max）：x 保持 anchorX，不抛不夹。
        val degenerate = LiquidPopupProgress.placementOffsetBottomStart(
            anchorX = 60f, anchorY = 200f, rootWidthPx = 600,
            panelWidthPx = 720, panelHeightPx = 100, gapPx = 10f, marginPx = 48f,
        )
        assertEquals(60, degenerate.x)
        assertEquals(90, degenerate.y)
    }

    /** W141 P3：y 下界夹 margin —— 锚点靠顶 / 面板过高时不再把面板顶推出屏外（W141 P3-1）。 */
    @Test
    fun placementOffsetBottomStartClampsTopIntoMargin() {
        // 原始 y = 200 − 10 − 300 = −110 ⇒ 夹到 margin 48（宁可压住触发钮，不可裁掉条目）。
        val offset = LiquidPopupProgress.placementOffsetBottomStart(
            anchorX = 60f,
            anchorY = 200f,
            rootWidthPx = 1080,
            panelWidthPx = 720,
            panelHeightPx = 300,
            gapPx = 10f,
            marginPx = 48f,
        )
        assertEquals(60, offset.x)
        assertEquals(48, offset.y)
    }

    // ── W141 P3：resolveAnchoredOffset 的 placeAboveAnchor 分支与互斥语义 ──────────

    /** 面板尺寸已实测时必须走 BottomStart 向上放置（分支被改回 false ⇒ 落回 fallback ⇒ RED）。 */
    @Test
    fun resolveAnchoredOffsetPlacesAboveAnchorViaBottomStart() {
        val offset = resolveAnchoredOffset(
            anchor = Offset(60f, 2200f),
            rootOrigin = Offset.Zero,
            rootSize = IntSize(1080, 2400),
            panelSize = Offset(720f, 300f),
            placeAtAnchor = false,
            placeAboveAnchor = true,
            anchorGapPx = 18f,
            marginPx = 48f,
            fallback = IntOffset(999, 999),
        )
        assertEquals(IntOffset(60, 1882), offset)
    }

    /** 首帧/半实测（rootSize 零、panelSize 零或任一维 ≤0）必须回退 fallback（防半实测误放置）。 */
    @Test
    fun resolveAnchoredOffsetWaitsForBothPanelDimensions() {
        fun resolve(root: IntSize, panel: Offset) = resolveAnchoredOffset(
            anchor = Offset(60f, 2200f),
            rootOrigin = Offset.Zero,
            rootSize = root,
            panelSize = panel,
            placeAtAnchor = false,
            placeAboveAnchor = true,
            anchorGapPx = 18f,
            marginPx = 48f,
            fallback = IntOffset(999, 999),
        )
        assertEquals(IntOffset(999, 999), resolve(IntSize.Zero, Offset(720f, 300f)))
        assertEquals(IntOffset(999, 999), resolve(IntSize(1080, 2400), Offset.Zero))
        assertEquals(IntOffset(999, 999), resolve(IntSize(1080, 2400), Offset(720f, 0f)))
        assertEquals(IntOffset(999, 999), resolve(IntSize(1080, 2400), Offset(0f, 300f)))
    }

    @Test
    fun liquidPopupAnchorAndScaleAreReadOutsideComposition() {
        val rel = "src/main/java/com/rickeal/liquidharness/core/design/popup/LiquidPopup.kt"
        val source = listOf(File(rel), File("core-design/$rel")).firstOrNull { it.isFile }?.readText()
        assertNotNull("LiquidPopup.kt 不可达——不得静默跳过", source)
        val text = source!!
        assertTrue("anchor 参数必须为延迟 lambda", text.contains("anchor: () -> Offset"))
        val contentBody = text.substringAfter("private fun LiquidPopupContent(").substringBefore("internal fun resolveAnchoredOffset(")
        assertFalse("resolveAnchoredOffset 不得在组合期求值", contentBody.contains("val resolvedOffset:"))
        assertTrue(contentBody.contains(".offset {\n") && contentBody.substringAfter(".offset {").substringBefore(".onGloballyPositioned {").contains("anchor = anchor(),\n"))
        val firstLayer = contentBody.indexOf(".graphicsLayer {")
        val scaleVal = contentBody.indexOf("val scale = minOf(")
        assertTrue("scale 只能在 graphicsLayer 阶段读取，组合期不得 val scale 订阅 Animatable", firstLayer >= 0 && scaleVal > firstLayer)
        assertTrue(contentBody.contains("transformOrigin = LiquidPopupProgress.pivotFractionOf("))
        assertFalse("内层 contentAlpha 不得读组合期 scale", contentBody.contains("contentAlpha(scale)"))
    }

    /** placeAtAnchor 与 placeAboveAnchor 互斥：同时 true 直接 require 失败（W141 P3：不再静默取前者）。 */
    @Test
    fun resolveAnchoredOffsetRejectsMutuallyExclusiveModes() {
        var threw = false
        try {
            resolveAnchoredOffset(
                anchor = Offset(60f, 2200f),
                rootOrigin = Offset.Zero,
                rootSize = IntSize(1080, 2400),
                panelSize = Offset(720f, 300f),
                placeAtAnchor = true,
                placeAboveAnchor = true,
                anchorGapPx = 18f,
                marginPx = 48f,
                fallback = IntOffset(999, 999),
            )
        } catch (expected: IllegalArgumentException) {
            threw = true
        }
        assertTrue("同时传 placeAtAnchor 与 placeAboveAnchor 必须抛 IllegalArgumentException", threw)
    }
}
