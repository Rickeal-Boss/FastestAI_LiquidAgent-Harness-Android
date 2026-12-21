package com.rickeal.liquidharness.core.design

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [DrawerReveal] 纯逻辑判据（W130 / H 线）。
 *
 * 钉四件事（探路件 §七·1）：R1 错峰映射边界（p=0 全 0 / p=1 全 1 / index 越大越滞后 /
 * 单调）、R2 样式映射边界（端点值 + 单调）、R3 零进度零成本语义（量化缓存：零半径
 * 不挂 effect、同台阶复用实例）、R4 count=1 退化恒等。
 *
 * 不冒充的部分（如实）：graphicsLayer draw 阶段行为（逐帧现读闭包、renderEffect
 * 挂载、嵌套玻璃无伪影）无 JVM 帧时钟不可测，由 merge 批真机判据 T1-T6 负责。
 */
class DrawerRevealTest {

    /** R1：错峰映射边界 —— p=0 全段 0；p=1 全段 1（末段尾窗恰好贴满 1）。 */
    @Test
    fun revealElementProgressBoundaries() {
        for (i in 0..2) {
            assertEquals("p=0 must map every segment to 0 (index=$i)", 0f, revealElementProgress(0f, i, 3), 0f)
            assertEquals("p=1 must map every segment to 1 (index=$i)", 1f, revealElementProgress(1f, i, 3), 1e-5f)
        }
        // 越界（拖拽过冲 / 负抖动）钳制到端点。
        assertEquals(0f, revealElementProgress(-0.5f, 1, 3), 0f)
        assertEquals(1f, revealElementProgress(1.5f, 2, 3), 1e-5f)
    }

    /** R1：index 越大越滞后（中段 0.5 处恰为半程）；对 reveal 单调。 */
    @Test
    fun revealElementProgressStaggerOrdering() {
        val mid = revealElementProgress(0.5f, 1, 3)
        assertEquals("middle segment sits at half progress when reveal=0.5", 0.5f, mid, 1e-5f)
        assertTrue("index 0 must lead at reveal=0.5", revealElementProgress(0.5f, 0, 3) > mid)
        assertTrue("index 2 must lag at reveal=0.5", revealElementProgress(0.5f, 2, 3) < mid)
        var prev = -1f
        var r = 0f
        while (r <= 1f) {
            val v = revealElementProgress(r, 1, 3)
            assertTrue("must be monotone in reveal at r=$r", v >= prev)
            prev = v
            r += 0.05f
        }
    }

    /** R2：样式映射边界 —— p=0 锐利原样、p=1 全隐（参数族上界）；各分量单调。 */
    @Test
    fun revealStyleOfEndpointsAndMonotone() {
        val zero = revealStyleOf(0f, maxBlurPx = 27f, driftPx = 12f)
        assertEquals(0f, zero.blurPx, 0f)
        assertEquals(1f, zero.alpha, 0f)
        assertEquals(0f, zero.driftY, 0f)
        val full = revealStyleOf(1f, maxBlurPx = 27f, driftPx = 12f)
        assertEquals(27f, full.blurPx, 0f)
        assertEquals(DRAWER_REVEAL_ALPHA_FLOOR, full.alpha, 1e-5f)
        assertEquals(12f, full.driftY, 0f)
        // 越界钳制到端点。
        assertEquals(1f, revealStyleOf(-1f, 27f, 12f).alpha, 0f)
        assertEquals(27f, revealStyleOf(2f, 27f, 12f).blurPx, 0f)
        // 单调：alpha 递减、模糊半径与下沉递增（跟手映射不做缓动）。
        var prevAlpha = 2f
        var prevBlur = -1f
        var p = 0f
        while (p <= 1f) {
            val s = revealStyleOf(p, 27f, 12f)
            assertTrue("alpha must be monotone decreasing at p=$p", s.alpha <= prevAlpha)
            assertTrue("blur must be monotone increasing at p=$p", s.blurPx >= prevBlur)
            prevAlpha = s.alpha
            prevBlur = s.blurPx
            p += 0.05f
        }
    }

    /** R3：零进度零成本 + 量化缓存语义（同台阶复用实例、亚台阶归零不挂 effect）。 */
    @Test
    fun blurCacheZeroCostAndQuantization() {
        val cache = DrawerRevealBlurCache()
        // 零 / 负半径不挂 effect（renderEffect = null 的纯函数侧形态）。
        assertNull("zero radius must not produce an effect", cache.effect(0f, stepPx = 1f))
        assertNull("negative radius must not produce an effect", cache.effect(-1f, stepPx = 1f))
        // 同一台阶级半径复用同一 RenderEffect 实例（RenderEffect 引用比较：
        // 每帧新建同值实例会触发图层重建 —— 见 DrawerReveal KDoc 性能纪律 3）。
        val a = cache.effect(6.3f, stepPx = 1f)
        val b = cache.effect(6.4f, stepPx = 1f)
        assertNotNull(a)
        assertNotNull(b)
        assertTrue("same stepped radius must reuse the same instance", a === b)
        // 不同台阶构建新实例。
        val c = cache.effect(8.6f, stepPx = 1f)
        assertTrue("a different stepped radius must build a new instance", c !== a)
        // 低于一个台阶的半径量化到 0 ⇒ 不挂 effect。
        assertNull("sub-step radius must quantify to zero (no effect)", cache.effect(0.3f, stepPx = 1f))
    }

    /** R4：count=1 退化恒等（整条统一消隐、无错峰）；count<=0 同样退化。 */
    @Test
    fun singleSegmentIsIdentity() {
        var r = 0f
        while (r <= 1f) {
            assertEquals("count=1 must be identity at r=$r", r.coerceIn(0f, 1f), revealElementProgress(r, 0, 1), 1e-5f)
            r += 0.1f
        }
        assertEquals(0.5f, revealElementProgress(0.5f, 0, 0), 1e-5f)
    }

    /**
     * R1 边界补充（W131 P3）：count ≥ 9 时 span 被 `coerceAtLeast(STAGGER)` 托底，
     * p=1 **不可能**全段 1（count=9 末段 ≈0.33、count=10 末段 = 0）—— 错峰模型在
     * 段数过多时数学上到不了满进度。本条把真实边界钉住：现役 revealCount=3 恒在
     * 安全区（p=1 全段 1），复用到更多段时须先改错峰模型（KDoc 已限定 count ≤ 8）。
     */
    @Test
    fun revealElementProgressCountNineBoundaryIsHonest() {
        // count=9：span = 1 − 0.12×8 = 0.04 → 托底 0.12；末段 p=1 = 0.04/0.12 ≈ 0.333。
        assertEquals(0.3333f, revealElementProgress(1f, 8, 9), 1e-3f)
        // count=10：末段 p=1 = (1 − 1.08)/0.12 < 0 ⇒ 钳到 0（完全消隐不到）。
        assertEquals(0f, revealElementProgress(1f, 9, 10), 0f)
        // 现役 count=3 不受影响：p=1 全段 1。
        for (i in 0..2) {
            assertEquals(1f, revealElementProgress(1f, i, 3), 1e-5f)
        }
    }

    /** W133：汇聚横移端点 + 越界钳制 + 单调（段左缘从 from 线性移到中心对齐位 target）。 */
    @Test
    fun revealConvergeXEndpointsMonotoneAndClamped() {
        val from = 100f
        val target = 480f
        assertEquals("p=0 must stay at from", from, revealConvergeX(from, target, 0f), 0f)
        assertEquals("p=1 must reach target", target, revealConvergeX(from, target, 1f), 1e-4f)
        assertEquals("p<0 must clamp to from", from, revealConvergeX(from, target, -0.5f), 0f)
        assertEquals("p>1 must clamp to target", target, revealConvergeX(from, target, 1.5f), 1e-4f)
        assertEquals("p=0.5 must be the linear midpoint", 290f, revealConvergeX(from, target, 0.5f), 1e-3f)
        var prev = Float.NEGATIVE_INFINITY
        var p = 0f
        while (p <= 1f) {
            val v = revealConvergeX(from, target, p)
            assertTrue("must be monotone increasing in p at p=$p", v >= prev)
            prev = v
            p += 0.05f
        }
    }

    /** W133：标题胶囊收窄到融合宽（p=0 原宽、p=1 56dp、单调不增；倒挂输入不得反向放大）。 */
    @Test
    fun revealConvergeWidthShrinksToMergedCapsule() {
        assertEquals("W133 融合终点宽 = 56dp", 56f, DRAWER_REVEAL_MERGE_WIDTH_DP, 0f)
        assertEquals("p=0 must keep the natural width", 800f, revealConvergeWidth(800f, 56f, 0f), 0f)
        assertEquals("p=1 must shrink to the merged capsule", 56f, revealConvergeWidth(800f, 56f, 1f), 1e-4f)
        assertEquals("p=0.5 must be the linear midpoint", 428f, revealConvergeWidth(800f, 56f, 0.5f), 1e-3f)
        // mergedWidth > fromWidth（布局异常）时目标按 ≤ 原宽收紧：不得反向放大。
        assertEquals("merged > from must not inflate the capsule", 800f, revealConvergeWidth(800f, 900f, 1f), 0f)
        // 越界进度钳到端点。
        assertEquals(800f, revealConvergeWidth(800f, 56f, -1f), 0f)
        assertEquals(56f, revealConvergeWidth(800f, 56f, 2f), 1e-4f)
        var prev = Float.MAX_VALUE
        var p = 0f
        while (p <= 1f) {
            val v = revealConvergeWidth(800f, 56f, p)
            assertTrue("must be monotone non-increasing at p=$p", v <= prev)
            prev = v
            p += 0.05f
        }
    }

    // ── W134：可见窗映射 + 几何解 + 收束淡出（两份外审 P1-1 / P3-3 的判据面）────

    /**
     * W135 P2-3（外审 P2-C）：可见窗改按「胶囊左缘」推导并随屏宽自适应 —— 独立规格锚
     * （不复用被测常量）：参考机型 1080px 屏 / 900px 抽屉 / 168px 胶囊 ⇒ (540−84)/900
     * ≈ 0.5067。旧值 0.55 按屏幕中心推导（p=0.55 时胶囊左缘已被抽屉盖住 39px）。
     */
    @Test
    fun convergeWindowDerivedFromCapsuleLeftEdgeAcrossScreens() {
        val reference = revealConvergeWindowP(1080f, 900f, 168f)
        assertEquals(0.5067f, reference, 1e-3f)
        assertEquals("默认常量必须等于参考机型推导值", reference, DRAWER_REVEAL_CONVERGE_WINDOW_P, 1e-5f)
        assertTrue("可见窗必须早于旧 0.55（整枚胶囊可见）", reference < 0.55f)
        // 不同屏宽：窗口随屏宽自适应；各自可见窗终点处胶囊左缘 ≥ 抽屉右缘（整枚可见）。
        for (screenW in listOf(720f, 1080f, 1440f, 1800f)) {
            val win = revealConvergeWindowP(screenW, 900f, 168f)
            assertEquals((screenW - 168f) / 2f / 900f, win, 1e-5f)
            val capsuleLeftPx = (screenW - 168f) / 2f
            assertTrue(
                "屏幕 $screenW：胶囊左缘须 ≥ 抽屉右缘（${capsuleLeftPx} ≥ ${win * 900f}）",
                capsuleLeftPx >= win * 900f - 0.01f,
            )
            // 几何终点：行宽 = 屏宽 − 2×24（顶栏左右 padding），胶囊收窄到 168 且中心对齐。
            // 仅对顶栏自然标题宽 ≥ 融合宽的屏做几何断言（720px 屏 nav+actions+gap 已占满行宽，
            // title 自然宽为 0 —— 属另一形态，不在本判据射程内）。
            val rowW = (screenW - 48f).toInt()
            val naturalTitleW = rowW - 144 - 480 - 48
            if (naturalTitleW >= 168) {
                val g = revealTopBarGeometry(
                    w = rowW, navW = 144, actW = 480, gap = 24,
                    hasNav = true, hasActions = true, mergeW = 168,
                    progress = win, windowP = win,
                )
                assertEquals("屏幕 $screenW：可见窗终点标题宽 = 融合宽", 168, g.titleW)
                assertTrue(
                    "屏幕 $screenW：胶囊左缘（屏幕坐标）须 ≥ 抽屉右缘",
                    24f + g.titleX >= win * 900f - 1f,
                )
            }
        }
        // 退化输入：抽屉宽 ≤ 0 ⇒ 不提前收束（返回 1f）。
        assertEquals(1f, revealConvergeWindowP(1080f, 0f, 168f), 0f)
    }

    /**
     * W136 P3（外审两报告同指）：极窄屏 / 超宽胶囊下可见窗被钳到下限 0.05 ——
     * 「整枚可见」保证在钳制区失效，属显式登记的边界；同时钉 progress 的除法守卫
     * 与窗口下限**同源**（W136 把 0.01 统一到 0.05，消灭两处兜底口径差）。
     */
    @Test
    fun convergeWindowClampFloorMatchesProgressGuard() {
        // capsuleLeft 为负（融合宽 > 屏宽）⇒ 钳到下限 0.05，不为负。
        assertEquals(0.05f, revealConvergeWindowP(100f, 900f, 168f), 1e-6f)
        assertEquals(0.05f, revealConvergeWindowP(0f, 900f, 168f), 1e-6f)
        // 守卫同源：windowP 恰为下限 0.05 时，reveal=0.05 即融合完成；半窗 = 半程。
        assertEquals(1f, revealConvergeProgress(0.05f, 0.05f), 1e-6f)
        assertEquals(0.6f, revealConvergeProgress(0.03f, 0.05f), 1e-6f)
        // 低于下限的 windowP（宿主绕过钳制直传）也按 0.05 兜底，不会除出 >1 的 q。
        assertEquals(1f, revealConvergeProgress(0.05f, 0.001f), 1e-6f)
        assertEquals(0.5f, revealConvergeProgress(0.025f, 0.001f), 1e-6f)
    }

    /**
     * 可见窗映射：p=0 → q=0；p 到达可见窗（按胶囊左缘推导，≈0.507）即 q=1（融合完成）；
     * 之后保持 1。显式传 window 参（不复用被测常量作 oracle）。
     */
    @Test
    fun convergeProgressCompressesIntoVisibleWindow() {
        val window = (1080f - 168f) / 2f / 900f
        assertEquals("p=0 must map to q=0", 0f, revealConvergeProgress(0f, window), 0f)
        assertEquals(
            "p at the visible window must be fully converged",
            1f, revealConvergeProgress(window, window), 1e-5f,
        )
        assertEquals("beyond the window stays converged", 1f, revealConvergeProgress(1f, window), 1e-5f)
        assertEquals("negative clamps to 0", 0f, revealConvergeProgress(-0.2f, window), 0f)
        // 半窗 = 半程（线性压缩）。
        assertEquals(0.5f, revealConvergeProgress(window / 2f, window), 1e-5f)
        // 参口化：换一个窗口（0.3）同样在窗口处收敛到 1 ⇒ 不是写死常量。
        assertEquals(1f, revealConvergeProgress(0.3f, 0.3f), 1e-5f)
        var prev = -1f
        var p = 0f
        while (p <= 1f) {
            val q = revealConvergeProgress(p, window)
            assertTrue("must be monotone at p=$p", q >= prev)
            prev = q
            p += 0.02f
        }
    }

    /**
     * 几何解 p=0 与旧 Row（spacedBy 8dp + weight(1f)）**逐项等价**（W134 P2-2：
     * 「p=0 等价旧 Row」从 KDoc 声称升级为行为判据）。几何取外审复算同款：
     * w=1032、nav 144、actions 480、gap 24 ⇒ naturalTitleW = 360。
     */
    @Test
    fun geometryAtZeroEqualsLegacyRow() {
        val g = revealTopBarGeometry(
            w = 1032, navW = 144, actW = 480, gap = 24,
            hasNav = true, hasActions = true, mergeW = 168, progress = 0f,
        )
        assertEquals("nav 段原位 x=0", 0f, g.navX, 0f)
        assertEquals("标题段原位 x=navW+gap", 168f, g.titleX, 0f)
        assertEquals("actions 段原位 x=w-actW", 552f, g.actionsX, 0f)
        assertEquals("标题自然宽 = weight(1f) 分到的 360", 360, g.titleW)
        // 只有一侧段时同样等价（无 nav：标题 x=0；无 actions：标题吃满余宽）。
        val noNav = revealTopBarGeometry(
            w = 1032, navW = 0, actW = 480, gap = 24,
            hasNav = false, hasActions = true, mergeW = 168, progress = 0f,
        )
        assertEquals(0f, noNav.titleX, 0f)
        assertEquals(1032 - 480 - 24, noNav.titleW)
    }

    /**
     * 几何解在**可见窗终点**完成融合：三段中心全部重合到 w/2、标题宽 = 融合宽。
     * 这是用户字面「完全融合为一个居中小胶囊」的判据面 —— W133 的实现（全局线性）
     * 在 p≈0.507 处三段中心分散 ≈264px，本断言必红。窗口用独立推导值（不引被测常量）。
     */
    @Test
    fun geometryMergesAtVisibleWindowEnd() {
        val w = 1032
        val window = (1080f - 168f) / 2f / 900f
        val g = revealTopBarGeometry(
            w = w, navW = 144, actW = 480, gap = 24,
            hasNav = true, hasActions = true, mergeW = 168,
            progress = window, windowP = window,
        )
        assertEquals("可见窗终点标题宽 = 融合宽", 168, g.titleW)
        val cx = w / 2f
        assertEquals("nav 中心重合", cx, g.navX + 144f / 2f, 1e-3f)
        assertEquals("标题中心重合", cx, g.titleX + g.titleW / 2f, 1e-3f)
        assertEquals("actions 中心重合", cx, g.actionsX + 480f / 2f, 1e-3f)
        // 中段进度单调推进（不回退、不跳变）。
        var prevNav = Float.NEGATIVE_INFINITY
        var prevTitleW = Int.MAX_VALUE
        var p = 0f
        while (p <= window + 1e-4f) {
            val cur = revealTopBarGeometry(
                w = w, navW = 144, actW = 480, gap = 24,
                hasNav = true, hasActions = true, mergeW = 168, progress = p, windowP = window,
            )
            assertTrue("navX must be monotone at p=$p", cur.navX >= prevNav)
            assertTrue("titleW must be monotone non-increasing at p=$p", cur.titleW <= prevTitleW)
            prevNav = cur.navX
            prevTitleW = cur.titleW
            p += 0.02f
        }
    }

    /** 标题文字可见度（W135）：q=0 全显、可见窗终点全隐、起点后单调下降（行为判据）。 */
    @Test
    fun drawerRevealContentAlphaFadesTitleWithinVisibleWindow() {
        val window = (1080f - 168f) / 2f / 900f
        assertEquals("p=0 标题全显", 1f, drawerRevealContentAlpha(0f, window), 1e-5f)
        assertEquals("可见窗终点标题全隐", 0f, drawerRevealContentAlpha(window, window), 1e-5f)
        val fadeStartP = window * DRAWER_REVEAL_CONVERGE_FADE_START
        assertEquals("淡出起点前保持全显", 1f, drawerRevealContentAlpha(fadeStartP, window), 1e-4f)
        var prev = 1.1f
        var p = 0f
        while (p <= window + 1e-4f) {
            val a = drawerRevealContentAlpha(p, window)
            assertTrue("标题可见度对 p 单调不增（p=$p）", a <= prev + 1e-6f)
            assertTrue(a in 0f..1f)
            prev = a
            p += 0.01f
        }
    }

    /**
     * 接线钉（W135，杀外审变异 m9 / 窗口不传）：标题淡出函数体必须消费纯函数
     * drawerRevealContentAlpha；汇聚淡出必须把 windowP 传入 revealConvergeProgress；
     * 宿主窗口从 CompositionLocal 读（不是写死常量）。
     */
    @Test
    fun revealWiringPinsProgressWindowAndContentAlphaHelper() {
        val revealSrc = listOf(
            File("src/main/java/com/rickeal/liquidharness/core/design/DrawerReveal.kt"),
            File("core-design/src/main/java/com/rickeal/liquidharness/core/design/DrawerReveal.kt"),
        ).firstOrNull { it.isFile }?.readText()
        assertNotNull("DrawerReveal.kt 源码不可达——本钉子不得静默跳过", revealSrc)
        val src = revealSrc!!
        val fadeFn = src.indexOf("fun Modifier.drawerRevealContentFade()")
        assertTrue("锚点自检：drawerRevealContentFade 必须存在", fadeFn > 0)
        assertTrue(
            "标题淡出必须消费 drawerRevealContentAlpha（改成 alpha = 1f ⇒ 本条红）",
            src.substring(fadeFn).contains("alpha = drawerRevealContentAlpha("),
        )
        assertTrue(
            "汇聚淡出必须把 windowP 传入可见窗映射",
            src.contains("revealConvergeFadeOut(revealConvergeProgress(raw, windowP))"),
        )
        assertTrue(
            "宿主可见窗必须经 CompositionLocal 下发（而非只读常量）",
            src.contains("LocalDrawerRevealConvergeWindow.current"),
        )
    }

    /** 收束淡出：起点前恒 0、q=1 恒 1、中间线性单调（nav/actions 融合进胶囊的判据面）。 */
    @Test
    fun convergeFadeOutStartsLateAndCompletesAtOne() {
        assertEquals("q=0 不淡出", 0f, revealConvergeFadeOut(0f), 0f)
        assertEquals(
            "淡出起点前恒 0", 0f, revealConvergeFadeOut(DRAWER_REVEAL_CONVERGE_FADE_START), 0f,
        )
        assertEquals("q=1 全隐", 1f, revealConvergeFadeOut(1f), 1e-5f)
        assertEquals("越界钳到全隐", 1f, revealConvergeFadeOut(1.5f), 1e-5f)
        // 中点 = 线性半程。
        val mid = (DRAWER_REVEAL_CONVERGE_FADE_START + 1f) / 2f
        assertEquals(0.5f, revealConvergeFadeOut(mid), 1e-4f)
        var prev = -1f
        var q = 0f
        while (q <= 1f) {
            val v = revealConvergeFadeOut(q)
            assertTrue("must be monotone at q=$q", v >= prev)
            prev = v
            q += 0.02f
        }
    }
}
