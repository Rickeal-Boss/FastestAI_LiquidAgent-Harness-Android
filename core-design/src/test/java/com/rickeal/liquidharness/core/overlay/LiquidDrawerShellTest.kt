package com.rickeal.liquidharness.core.overlay

import java.io.File
import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [LiquidDrawerState] 纯逻辑判据（W126 批C / ③）。
 *
 * 钉三件事：模糊进度换算与旧壳**逐字节同语义**（NaN 兜 0 / coerce 0..1）、isOpen 的
 * 过半判定、scrim 随进度渐入。拖拽手感与动画时长由真机判据负责，本类不冒充。
 */
class LiquidDrawerShellTest {

    private fun stateOf(width: Float, offset: Float): LiquidDrawerState =
        LiquidDrawerState().apply {
            onWidthChanged(width)
            dragBy(offset + width) // 从 -width 拖到目标 offset（offset+width ≥ 0 时向右拖）
        }

    @Test
    fun blurProgressIsZeroWhenUninitialized() {
        val state = LiquidDrawerState()
        // 首帧布局前：offset NaN ⇒ 兜 0（与旧壳 M3 currentOffset NaN 兜 0 同语义）。
        assertEquals(0f, state.blurProgress, 1e-6f)
        assertFalse(state.isOpen)
    }

    @Test
    fun blurProgressIsOneWhenFullyOpen() {
        val state = stateOf(width = 900f, offset = 0f)
        assertEquals(1f, state.blurProgress, 1e-6f)
        assertTrue(state.isOpen)
    }

    @Test
    fun blurProgressIsZeroWhenFullyClosed() {
        val state = stateOf(width = 900f, offset = -900f)
        assertEquals(0f, state.blurProgress, 1e-6f)
        assertFalse(state.isOpen)
    }

    @Test
    fun blurProgressFollowsOffsetLinearly() {
        val state = stateOf(width = 900f, offset = -450f)
        assertEquals(0.5f, state.blurProgress, 1e-4f)
    }

    @Test
    fun isOpenIsHalfWidthThreshold() {
        // 过半（-450 > -450 为假，-449 > -450 为真）：阈值语义 = 严格大于中点。
        assertFalse(stateOf(width = 900f, offset = -450f).isOpen)
        assertTrue(stateOf(width = 900f, offset = -449f).isOpen)
    }

    @Test
    fun scrimAlphaIsTwentyFourPercentOfProgress() {
        val open = stateOf(width = 900f, offset = 0f)
        assertEquals(0.24f, open.scrimAlpha, 1e-6f)
        val half = stateOf(width = 900f, offset = -450f)
        assertEquals(0.12f, half.scrimAlpha, 1e-4f)
    }

    @Test
    fun dragByClampsToAnchors() {
        val state = LiquidDrawerState().apply { onWidthChanged(900f) }
        // 关闭态向左拖：钳在 -width。
        state.dragBy(-500f)
        assertEquals(-900f, state.offset, 1e-6f)
        // 打开态向右拖：钳在 0。
        state.dragBy(2500f)
        assertEquals(0f, state.offset, 1e-6f)
    }

    @Test
    fun widthChangeKeepsOffsetAnchored() {
        val state = LiquidDrawerState().apply { onWidthChanged(900f) }
        assertEquals(-900f, state.offset, 1e-6f)
        // 宽度变化（旋转 / 分屏）：按比例重锚（关闭仍贴 -w，半开保持半开）。
        state.onWidthChanged(1200f)
        assertEquals(-1200f, state.offset, 1e-6f)
        state.dragBy(600f) // -1200 → -600（半开）
        assertEquals(-600f, state.offset, 1e-4f)
        state.onWidthChanged(800f)
        assertEquals(-400f, state.offset, 1e-4f)
    }

    @Test
    fun animDurationMatchesReferenceMeasurement() {
        // v3 蓝本 0.2-0.24s：220ms 落在区间内。
        assertTrue(LIQUID_DRAWER_ANIM_MS in 200..240)
    }

    @Test
    fun drawerDragStartsAtUsesDownPositionNotPostSlopPosition() {
        assertTrue(drawerDragStartsAt(0f, 120f, isOpen = false))
        assertTrue(drawerDragStartsAt(119f, 120f, isOpen = false))
        assertFalse(drawerDragStartsAt(120f, 120f, isOpen = false))
        assertFalse(drawerDragStartsAt(900f, 120f, isOpen = false))
        // 打开态：全屏任意起点可拖回。
        assertTrue(drawerDragStartsAt(900f, 120f, isOpen = true))
    }

    /**
     * W175：用户手势（dragBy）必须递增 animGen 让进行中动画自退；animateTo 每帧取到帧时间后、
     * 写 offset 前必须复检代次（否则一帧迟到回写会把拖拽位置拽回去）。
     */
    @Test
    fun dragByCancelsInFlightAnimation() {
        val source = listOf(
            File("src/main/java/com/rickeal/liquidharness/core/overlay/LiquidDrawerShell.kt"),
            File("core-overlay/src/main/java/com/rickeal/liquidharness/core/overlay/LiquidDrawerShell.kt"),
        ).firstOrNull { it.isFile }?.readText()
        assertNotNull("LiquidDrawerShell.kt 源码不可达——本钉子不得静默跳过", source)
        val text = source!!
        val dragBody = text.substringAfter("internal fun dragBy(dx: Float)").substringBefore("\n    }")
        assertTrue("dragBy 必须递增 animGen 让旧动画自退", dragBody.contains("animGen.incrementAndGet()"))
        val animBody = text
            .substringAfter("private suspend fun animateTo(target: Float)")
            .substringBefore("\n    }")
        val frameLine = "val frameNs = withFrameNanos { it }"
        val frameIdx = animBody.indexOf(frameLine)
        assertTrue("animateTo 必须先取帧时间再复检代次", frameIdx >= 0)
        val afterFrame = animBody.substring(frameIdx + frameLine.length)
        val recheckIdx = afterFrame.indexOf("if (gen != animGen.get()) return")
        val playedIdx = afterFrame.indexOf("val played = frameNs - startNs")
        assertTrue("取帧后必须立刻复检代次（删该行必红）", recheckIdx in 0 until playedIdx)
    }

    @Test
    fun drawerEdgeGestureUsesDownPositionAndExcludesSystemBackZone() {
        val source = listOf(
            File("src/main/java/com/rickeal/liquidharness/core/overlay/LiquidDrawerShell.kt"),
            File("core-overlay/src/main/java/com/rickeal/liquidharness/core/overlay/LiquidDrawerShell.kt"),
        ).firstOrNull { it.isFile }?.readText()
        assertNotNull("LiquidDrawerShell.kt 源码不可达——本钉子不得静默跳过", source)
        val text = source!!
        assertTrue("起拖判据必须读按下点", text.contains("drawerDragStartsAt(down.position.x, edgeSwipePx, state.isOpen)"))
        assertFalse("旧后-slop start.x 判据不得复活", text.contains("start.x < edgeSwipePx"))
        // W135（外审 R1 P2-B）：排除区钉到接线形态（改回 fillMaxHeight 必红，不再只查字符串存在）。
        val normalized = text.replace(Regex("\\s+"), " ")
        assertTrue(
            "左缘排除区必须显式钉 .height(GESTURE_EXCLUSION_HEIGHT) 接线（200dp 顶部矩形）",
            normalized.contains(".height(GESTURE_EXCLUSION_HEIGHT) .width(EDGE_SWIPE_WIDTH) .systemGestureExclusion()"),
        )
        assertTrue(
            "排除区高度须 ≤ 平台每边上限 200dp（现值 ${GESTURE_EXCLUSION_HEIGHT.value}dp）",
            GESTURE_EXCLUSION_HEIGHT.value in 1f..200f,
        )
        assertTrue("手势主体须 awaitFirstDown 拿按下点", text.contains("awaitFirstDown(requireUnconsumed = false)"))
        assertTrue(
            "起拖必须过方向锁（W134 P2-2：斜向滚动让给内容）",
            text.contains("drawerDragDirectionLocked(slopAccum, slopAccumY, touchSlop)"),
        )
        // W135（外审 R1 P2-4）：状态栏 scrim 的生产接线钉（删 StatusBarScrimOverlay 调用必红）。
        // W163 订正锚：alpha 改为延迟读 lambda（draw 阶段求值）——驱动函数与调用点都不得丢。
        assertTrue(
            "状态栏 scrim 必须由 drawerStatusBarScrimAlpha 驱动且保留 StatusBarScrimOverlay 调用",
            normalized.contains(
                "StatusBarScrimOverlay( alpha = { drawerStatusBarScrimAlpha(state.blurProgress) }, statusBarPx = statusBarPx,",
            ),
        )
        assertFalse(
            "旧线性曲线 0.5×p 不得复活（切浅色图标时仅 0.25 ⇒ 中途 2.86:1）",
            text.contains("DRAWER_STATUS_BAR_SCRIM_ALPHA * state.blurProgress"),
        )
        // W163：拖拽逐帧性能钉 —— scrim alpha 必须在 draw 阶段读（drawBehind），
        // 不得回到组合期 `.background(color)`（每帧写 offset 会逐帧重组外壳）。
        assertTrue(
            "scrim alpha 必须在 draw 阶段读（drawBehind + state.scrimAlpha）",
            normalized.contains(".fillMaxSize() .drawBehind { drawRect(Color.Black.copy(alpha = state.scrimAlpha)) }"),
        )
        assertFalse(
            "scrim 不得回到组合期 background 读 alpha（逐帧重组外壳）",
            text.contains(".background(Color.Black.copy(alpha = state.scrimAlpha))"),
        )
        // W163：可见性与图标切换判定必须走 derivedStateOf（布尔翻转才失效，中间帧不重组）。
        assertTrue(
            "scrim 可见性必须 derivedStateOf { state.blurProgress > 0f }",
            text.contains("derivedStateOf { state.blurProgress > 0f }"),
        )
        assertTrue(
            "状态栏图标切换判定必须 derivedStateOf { state.isOpen }（直接读逐帧重组）",
            text.contains("derivedStateOf { state.isOpen }"),
        )
        // W163：状态栏 scrim 的 Brush 必须 remember（渐变形状固定，alpha 用 drawRect 参数套印）。
        assertTrue(
            "状态栏 scrim Brush 必须 remember 且 drawRect 以 alpha 参数套印",
            text.contains("drawRect(brush = brush, alpha = alpha())"),
        )
        // W165（W163 判据缺口收口）：只钉声明不够——消费点回退（声明留着、直读回来）必须红。
        assertTrue(
            "scrimVisible 必须真被 if 消费（保留声明改回 if (state.blurProgress > 0f) = 逐帧重组回流）",
            normalized.contains("if (scrimVisible) {"),
        )
        assertFalse(
            "scrim 可见性不得在组合期直读 blurProgress",
            text.contains("if (state.blurProgress > 0f)"),
        )
        assertTrue(
            "图标切换效应必须消费 drawerOpen（LaunchedEffect(drawerOpen, darkTheme)）",
            normalized.contains("LaunchedEffect(drawerOpen, darkTheme)"),
        )
        assertFalse(
            "图标切换效应启动键不得直读 state.isOpen",
            text.contains("LaunchedEffect(state.isOpen"),
        )
        assertTrue(
            "状态栏 scrim Brush 必须 remember(statusBarPx, fadePx)（逐帧零分配）",
            normalized.contains("val brush = remember(statusBarPx, fadePx) {"),
        )
    }

    /** W165（W163-F4 判据缺口）：AppScaffold.DrawerBackHandler 的 derivedStateOf 消费点钉死——直读回退必红。 */
    @Test
    fun drawerBackHandlerUsesDerivedStateOf() {
        val source = listOf(
            File("../app-ui/src/main/java/com/rickeal/liquidharness/ui/AppScaffold.kt"),
            File("app-ui/src/main/java/com/rickeal/liquidharness/ui/AppScaffold.kt"),
        ).firstOrNull { it.isFile }?.readText()
        assertNotNull("AppScaffold.kt 源码不可达——本钉子不得静默跳过", source)
        val text = source!!
        val fnIdx = text.indexOf("private fun DrawerBackHandler(")
        assertTrue("DrawerBackHandler 必须存在", fnIdx > 0)
        val body = text.substring(fnIdx)
        assertTrue(
            "DrawerBackHandler 的 drawerOpen 必须走 derivedStateOf { drawerState.isOpen }",
            body.contains("val drawerOpen by remember(drawerState) { derivedStateOf { drawerState.isOpen } }"),
        )
        assertTrue("开抽屉返回键必须消费派生值 drawerOpen", body.contains("BackHandler(enabled = drawerOpen) {"))
        assertTrue("两段式返回必须消费派生值 !drawerOpen", body.contains("BackHandler(enabled = !drawerOpen, onBack = onTwoStageBack)"))
        assertFalse("组合期直读 drawerState.isOpen 不得复活（拖拽逐帧重组两个 BackHandler）", body.contains("enabled = drawerState.isOpen"))
    }

    // ── W134：方向锁 / 可用带 / 状态栏对比度 ─────────────────────────────────

    /**
     * W168：settle 目标判定必须消费投掷速度——位置 + velocity×系数 投影后过半判开。
     * 此前 onSettle 恒传 0 速度，速度投影是死代码：快速轻扫（位移小、速度大）只按
     * 松手位置弹回。变异 m1（投影删掉、projected=base）⇒ 速度场景红；变异 m2
     * （调用点回退常量 0）⇒ 源码钉红（见 [drawerSettleReceivesTrackedVelocity]）。
     */
    @Test
    fun drawerSettleTargetUsesVelocityProjection() {
        val width = 900f
        val mid = -width / 2f
        // 位置略不过半（-460）+ 向右投掷速度 2000px/s：投影 -460+300=-160 > -450 ⇒ 开。
        assertEquals(0f, drawerSettleTarget(-460f, 2000f, width), 1e-4f)
        // 同位置向左投掷：投影更负 ⇒ 关。
        assertEquals(-width, drawerSettleTarget(-460f, -2000f, width), 1e-4f)
        // 速度 0 退化为纯位置判定（W168 前唯一在跑的路径，保持兼容）。
        assertEquals(-width, drawerSettleTarget(-460f, 0f, width), 1e-4f)
        assertEquals(0f, drawerSettleTarget(-440f, 0f, width), 1e-4f)
        // 边界：投影恰好落在中点不判开（严格大于，与 isOpen 同语义）。
        assertEquals(-width, drawerSettleTarget(mid - 300f, 2000f, width), 1e-4f)
        assertTrue(drawerSettleTarget(mid - 299f, 2000f, width) == 0f)
    }

    /**
     * W168 接线钉：onSettle 必须带手势循环实测的 fling 速度，settle 调用点必须消费它。
     * 回退常量 0（W168 前形态）⇒ 本条红。
     */
    @Test
    fun effectiveFlingVelocityDecaysAfterPauseOrNonRelease() {
        assertEquals(2000f, effectiveFlingVelocity(2000f, 1000L, 1040L), 1e-4f)
        assertEquals(2000f, effectiveFlingVelocity(2000f, 1000L, 1080L), 1e-4f)
        assertEquals(0f, effectiveFlingVelocity(2000f, 1000L, 1081L), 1e-4f)
        assertEquals(0f, effectiveFlingVelocity(2000f, 1000L, 0L), 1e-4f)
        assertEquals(0f, effectiveFlingVelocity(2000f, 0L, 1040L), 1e-4f)
        assertEquals(2000f, effectiveFlingVelocity(2000f, 1000L, 1000L), 1e-4f)
    }

    @Test
    fun flingTimestampUpdatesOnlyInsideNonZeroDxBlock() {
        val rel = "src/main/java/com/rickeal/liquidharness/core/overlay/LiquidDrawerShell.kt"
        val text = listOf(File(rel), File("core-overlay/$rel")).firstOrNull { it.isFile }?.readText()
        assertNotNull(text)
        val start = text!!.indexOf("if (dx != 0f) {")
        assertTrue("必须有 dx != 0f 过滤块（停顿零位移事件不得刷新时间戳）", start >= 0)
        val block = text.substring(start, text.indexOf("\n            }", start))
        assertTrue("lastMoveTime 更新必须包在 dx != 0f 内", block.contains("lastMoveTime = change.uptimeMillis"))
        assertTrue("lastMoveX 更新必须包在 dx != 0f 内", block.contains("lastMoveX = change.position.x"))
        assertTrue(text.contains("if (!change.pressed) { upAtMs = change.uptimeMillis; break }"))
    }

    @Test
    fun drawerSettleReceivesTrackedVelocity() {
        val source = listOf(
            File("src/main/java/com/rickeal/liquidharness/core/overlay/LiquidDrawerShell.kt"),
            File("core-overlay/src/main/java/com/rickeal/liquidharness/core/overlay/LiquidDrawerShell.kt"),
        ).firstOrNull { it.isFile }?.readText()
        assertNotNull("LiquidDrawerShell.kt 源码不可达——本钉子不得静默跳过", source)
        val text = source!!
        val normalized = text.replace(Regex("\\s+"), " ")
        // 手势循环必须有速度估计（最近一次 move 的瞬时速度）并在松手时传入 onSettle。
        assertTrue(
            "拖拽循环必须估计 fling 速度（flingVelocityX）",
            text.contains("flingVelocityX = (change.position.x - lastMoveX) / dtMs * 1000f"),
        )
        assertTrue(
            "松手必须把实测速度传给 onSettle（不得回退常量 0）",
            normalized.contains("if (dragging) onSettle(effectiveFlingVelocity(flingVelocityX, lastMoveTime, upAtMs))"),
        )
        assertFalse("onSettle 不得回退无参形态", text.contains("if (dragging) onSettle()"))
        // settle 调用点必须消费速度参数（不得写死 0f）。
        assertTrue(
            "settle 调用必须消费 onSettle 的速度参数",
            normalized.contains("scope.launch { state.settle(velocity) }"),
        )
        assertFalse("settle 调用不得写死 0f 速度", text.contains("state.settle(0f)"))
        // settle 本体必须经 drawerSettleTarget 判目标（纯函数判据的唯一消费点）。
        assertTrue(
            "settle 目标必须经 drawerSettleTarget（速度投影唯一执行点）",
            text.contains("animateTo(drawerSettleTarget(base, velocityPxPerS, widthPx))"),
        )
    }

    /**
     * 方向锁（W134 P2-2）：横向累计越过 touchSlop 且 |dx| 严格大于 |dy| 才起拖。
     * 斜向缓慢滚动（dx 持续小正值、累计过 slop）在旧实现（W133）会误触开抽屉并打断
     * 内容滚动 —— 本判据把「横向主导」钉成行为；变异删 `abs(dxAccum) > abs(dyAccum)` ⇒ 红。
     */
    @Test
    fun drawerDragDirectionLockRequiresHorizontalDominance() {
        val slop = 42f
        // 横向主导：起拖。
        assertTrue(drawerDragDirectionLocked(50f, 10f, slop))
        assertTrue(drawerDragDirectionLocked(-50f, -10f, slop))
        // 纵向主导 / 等量 / 横向未越 slop：不起拖（让给内容滚动）。
        assertFalse("纵向主导不得起拖", drawerDragDirectionLocked(50f, 60f, slop))
        assertFalse("等量位移不得起拖（严格大于）", drawerDragDirectionLocked(50f, 50f, slop))
        assertFalse("横向未越 slop 不得起拖", drawerDragDirectionLocked(40f, 0f, slop))
        // 负向（左拖）同样适用。
        assertTrue(drawerDragDirectionLocked(-60f, 5f, slop))
        assertFalse(drawerDragDirectionLocked(-30f, -80f, slop))
    }

    /**
     * 起拖带可用宽度（W134 P3-2）：64dp 带扣除系统手势区 24dp 后仍 ≥ 40dp。
     * W133 的修复正题是「带要够宽」，此前无任何判据 —— 变异 EDGE_SWIPE_WIDTH 40dp
     * （可用 16dp）⇒ 本条红，用户报告的「左滑拖动抽屉失效」复发会被 CI 拦住。
     */
    @Test
    fun edgeSwipeBandKeepsFortyDpUsableAfterSystemGestureZone() {
        val systemGestureDp = 24f
        assertEquals(
            "判据函数本身 = 边缘带 − 系统手势区",
            EDGE_SWIPE_WIDTH.value - systemGestureDp,
            edgeSwipeUsablePx(EDGE_SWIPE_WIDTH.value, systemGestureDp),
            1e-4f,
        )
        assertTrue(
            "64dp 带扣除系统手势区后须 ≥40dp 可用（实际 ${edgeSwipeUsablePx(EDGE_SWIPE_WIDTH.value, systemGestureDp)}dp）",
            edgeSwipeUsablePx(EDGE_SWIPE_WIDTH.value, systemGestureDp) >= 40f,
        )
        // 负控：W133 之前的 40dp 带只剩 16dp —— 低于阈值（证明阈值有判别力）。
        assertTrue(edgeSwipeUsablePx(40f, systemGestureDp) < 40f)
    }

    // ---- WCAG 2.x（测试侧纯函数，同 GlassTintPairTest 口径）----

    private fun channel(v: Float): Float =
        if (v <= 0.03928f) v / 12.92f else ((v + 0.055f) / 1.055f).pow(2.4f)

    private fun luminance(c: Color): Float =
        0.2126f * channel(c.red) + 0.7152f * channel(c.green) + 0.0722f * channel(c.blue)

    private fun contrast(a: Color, b: Color): Float {
        val lighter = maxOf(luminance(a), luminance(b))
        val darker = minOf(luminance(a), luminance(b))
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    /** 黑色 overlay 叠底：结果 = 底色 × (1 − alpha)。 */
    private fun overBlack(base: Color, alpha: Float): Color = Color(
        red = base.red * (1f - alpha),
        green = base.green * (1f - alpha),
        blue = base.blue * (1f - alpha),
    )

    /**
     * 状态栏对比度（W132 P2-3 遗留 / W134 修复）：抽屉全开时右侧露带 = 浅壁纸
     * (247,243,232) × shell scrim 0.24 ≈ (188,185,176)，白状态栏图标 (244,244,243)
     * 对比 1.82:1（W133 图片复核实测）。状态栏 scrim [DRAWER_STATUS_BAR_SCRIM_ALPHA]
     * 后 ≈(94,93,88) ⇒ ≥4.5:1；负控 = 无状态栏 scrim 的旧态 1.82 < 4.5（证明修复必要）。
     * 变异 alpha 0.5 → 0.2 ⇒ 本条红。
     */
    @Test
    fun statusBarScrimRestoresWhiteIconContrastOnLightWallpaper() {
        val wallpaper = Color(247f / 255f, 243f / 255f, 232f / 255f)
        val icon = Color(244f / 255f, 244f / 255f, 243f / 255f)
        val withShellScrim = overBlack(wallpaper, 0.24f)
        val withStatusBarScrim = overBlack(withShellScrim, DRAWER_STATUS_BAR_SCRIM_ALPHA)
        assertEquals(
            "旧态（无状态栏 scrim）对比度须 ≈1.82（W133 图片复核实测值）",
            1.82f, contrast(icon, withShellScrim), 0.06f,
        )
        assertTrue(
            "状态栏 scrim 后白图标须 ≥4.5:1（实际 ${contrast(icon, withStatusBarScrim)}）",
            contrast(icon, withStatusBarScrim) >= 4.5f,
        )
    }

    /**
     * W135 P2-1（外审三报告共识）：图标在 isOpen（blurProgress 越过 0.5）即切浅色，
     * 而旧曲线 0.5×p 此刻只到 0.25 ⇒ p=0.63 实测 2.86:1。修复 = scrim 曲线与切换点
     * 对齐：p∈[0,0.5] 四次方爬到满值、之后保持。
     * W136 P2-4（外审复算订正）：isOpen 在 p **>** 0.5 才切浅色 ⇒ 白图标断言点集从
     * 0.51 起（旧点集在 p=0.5 用白图标验，该帧实际深图标 3.94:1）；深图标断言止于
     * 0.48。p∈(0.49,0.5) 为帧级过渡带（深图标 3.94~4.47，<4.5、>3:1 非文本阈，
     * 连续曲线无法同时满足深/浅双 4.5）—— 显式断言登记，不掩盖。
     */
    @Test
    fun statusBarScrimMidProgressKeepsWhiteIconContrastAfterIconSwitch() {
        val wallpaper = Color(247f / 255f, 243f / 255f, 232f / 255f)
        val icon = Color(244f / 255f, 244f / 255f, 243f / 255f)
        // 曲线端点：p=0 → 0，p=0.5（图标切换点）→ 满值 0.5，之后保持。
        assertEquals(0f, drawerStatusBarScrimAlpha(0f), 0f)
        assertEquals(DRAWER_STATUS_BAR_SCRIM_ALPHA, drawerStatusBarScrimAlpha(0.5f), 1e-5f)
        assertEquals(DRAWER_STATUS_BAR_SCRIM_ALPHA, drawerStatusBarScrimAlpha(1f), 1e-5f)
        assertEquals("scrim 爬满点必须与图标切换点对齐", 0.5f, DRAWER_STATUS_BAR_SCRIM_RAMP_END_P, 0f)
        // 切浅色后（p > 0.5）中途各点白图标对比 ≥4.5:1（旧曲线在 0.63 只有 2.86:1）。
        for (p in listOf(0.51f, 0.63f, 0.7f, 0.85f, 1f)) {
            val base = overBlack(overBlack(wallpaper, 0.24f * p), drawerStatusBarScrimAlpha(p))
            val ratio = contrast(icon, base)
            assertTrue("p=$p 白图标对比须 ≥4.5:1（实际 $ratio）", ratio >= 4.5f)
        }
        // 切浅色前（深色图标期）：scrim 尚未压低背景 —— p ≤ 0.48 暗图标对比仍 ≥4.5:1。
        for (p in listOf(0f, 0.2f, 0.4f, 0.45f, 0.48f)) {
            val base = overBlack(overBlack(wallpaper, 0.24f * p), drawerStatusBarScrimAlpha(p))
            assertTrue("p=$p 深色图标对比须 ≥4.5:1（实际 ${contrast(Color.Black, base)}）", contrast(Color.Black, base) >= 4.5f)
        }
        // W136 P2-4 边界帧：p=0.5 该帧 isOpen 仍未成立（>0.5 才切）⇒ 实际深图标
        // 3.94:1（<4.5、>3:1 非文本阈）。帧级过渡带如实登记，不以白图标断言掩盖。
        val p05 = overBlack(overBlack(wallpaper, 0.24f * 0.5f), drawerStatusBarScrimAlpha(0.5f))
        assertEquals("p=0.5 深图标过渡带下界（W136 复算）", 3.94f, contrast(Color.Black, p05), 0.04f)
        assertTrue("过渡带须高于非文本 3:1", contrast(Color.Black, p05) >= 3f)
        // 负控：旧曲线 0.5×p 在 p=0.63 的判据模型复算 ≈3.01:1（真机 converge_mid2 像素实测
        // 2.86:1，底色取样微差），仍低于 4.5 阈值 —— 证明修复必要、判据有判别力。
        val oldBase = overBlack(overBlack(wallpaper, 0.24f * 0.63f), 0.5f * 0.63f)
        assertEquals("旧曲线负控 ≈3.01:1（模型复算）", 3.01f, contrast(icon, oldBase), 0.06f)
        assertTrue("旧曲线必低于 4.5 阈值", contrast(icon, oldBase) < 4.5f)
    }
}
