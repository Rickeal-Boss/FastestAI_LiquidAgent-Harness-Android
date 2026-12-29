package com.rickeal.liquidharness.core.overlay

import android.app.Activity
import android.view.WindowInsetsController
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.DRAWER_REVEAL_MERGE_WIDTH_DP
import com.rickeal.liquidharness.core.design.LocalDrawerRevealConvergeWindow
import com.rickeal.liquidharness.core.design.LocalDrawerRevealProgress
import com.rickeal.liquidharness.core.design.revealConvergeWindowP
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** 抽屉开合动画时长。v3 蓝本（相册左抽屉）：0.2-0.24s 平滑 ease、无弹性过冲、背后内容静止。 */
const val LIQUID_DRAWER_ANIM_MS = 220

/**
 * 抽屉宽度（300dp，与 M3 默认 360dp 同量级）。`public` 供 AppScaffold 同源换算背景模糊进度；
 * ⚠️ 不要改成 fillMaxWidth()（抽屉会占满整屏）。
 *
 * W203 腾挪：原于 :core-overlay 的 ConversationDrawer.kt，本壳层迁 :core-design 时随行
 * （core-design ↛ core-overlay，常量必须落在依赖上游；ConversationDrawer 经既有
 * core-overlay → core-design 边继续按同包名解析）。
 */
val DRAWER_WIDTH: Dp = 300.dp

/** 边缘起拖带宽度（dp）：W133 加宽到 64dp（扣系统手势区后仍 ≥40dp，见 [edgeSwipeUsablePx]）；W134 起 internal 供测试直读。 */
internal val EDGE_SWIPE_WIDTH = 64.dp

/** 系统手势排除区高度（dp，W134 P3-1）：顶部 200dp 矩形（平台每边上限，全高会被静默钳掉）。 */
internal val GESTURE_EXCLUSION_HEIGHT = 200.dp

/** 状态栏加深 scrim 峰值 alpha（W132 P2-3 / W134）：白图标对浅壁纸 1.82:1 → ≥4.5:1。 */
internal const val DRAWER_STATUS_BAR_SCRIM_ALPHA = 0.5f

/** 状态栏 scrim 爬满进度（W135 P2-1）：与 isOpen 切浅色图标的阈值（blurProgress 0.5）对齐。 */
internal const val DRAWER_STATUS_BAR_SCRIM_RAMP_END_P = 0.5f

/**
 * 状态栏加深 scrim 的进度曲线（W135 P2-1）：p ∈ [0, 0.5] 四次方爬到满值、之后保持。
 * 旧曲线 0.5×p 在图标切浅色（p>0.5）后只到 0.25（p=0.63 仅 2.86:1）；对齐后 p=0.5 即满值。
 * p∈(0.49,0.5) 帧级过渡带 3.94~4.47（W136 复算，<4.5、>3:1 非文本阈）。判据见 LiquidDrawerShellTest。
 */
internal fun drawerStatusBarScrimAlpha(progress: Float): Float {
    val ramp = (progress.coerceIn(0f, 1f) / DRAWER_STATUS_BAR_SCRIM_RAMP_END_P).coerceIn(0f, 1f)
    return DRAWER_STATUS_BAR_SCRIM_ALPHA * ramp * ramp * ramp * ramp
}

private fun convergeWindowFor(density: Density, screenWidthPx: Float, drawerWidthPx: Float): Float =
    revealConvergeWindowP(screenWidthPx, drawerWidthPx, with(density) { DRAWER_REVEAL_MERGE_WIDTH_DP.dp.toPx() })

/** 状态栏 scrim 底缘渐隐高度（dp）：状态栏实色、其下 12dp 线性让位。 */
private val STATUS_BAR_SCRIM_FADE_DP = 12.dp

/** 抽屉起拖判据（W133）：关闭态只认**按下点**在左缘带内；打开态全屏可拖回。 */
internal fun drawerDragStartsAt(downX: Float, edgePx: Float, isOpen: Boolean): Boolean =
    isOpen || downX < edgePx

/**
 * 手势方向锁（W134 P2-2）：横向累计越过 touchSlop 且 |dx| **严格大于** |dy| 才算横向起拖。
 * W133 只看 |dx| 累计 —— 斜向缓慢滚动会误触开抽屉并打断内容滚动（外审 P2-2）；纵向主导
 * 返回 false（未消费任何事件 ⇒ 列表照常滚）。纯函数供 JVM 钉，变异删方向比较 ⇒ 必红。
 */
internal fun drawerDragDirectionLocked(dxAccum: Float, dyAccum: Float, touchSlop: Float): Boolean =
    abs(dxAccum) >= touchSlop && abs(dxAccum) > abs(dyAccum)

/** 起拖带可用宽度（W134 P3-2 判据）：扣除系统手势区后仍须 ≥ 40dp，否则左滑失效复发。 */
internal fun edgeSwipeUsablePx(edgeSwipePx: Float, systemGesturePx: Float): Float =
    edgeSwipePx - systemGesturePx

/** 速度投掷系数：settle 目标 = 当前偏移 + velocity × 该系数（M3 同量级的手感）。 */
private const val VELOCITY_PROJECTION = 0.15f
private const val FLING_STALE_MS = 80L

/** 松手 settle 目标：位置 + 投掷速度×[VELOCITY_PROJECTION] 投影后过半判开（W168）。 */
internal fun drawerSettleTarget(base: Float, velocityPxPerS: Float, widthPx: Float): Float {
    val projected = base + velocityPxPerS * VELOCITY_PROJECTION
    return if (projected > -widthPx / 2f) 0f else -widthPx
}

/** 非抬手退出（upAtMs 小于 lastMoveAtMs）或距最后有效位移超 [FLING_STALE_MS] 时不投掷旧速度。 */
internal fun effectiveFlingVelocity(v: Float, lastMoveAtMs: Long, upAtMs: Long): Float =
    if (lastMoveAtMs <= 0L || upAtMs < lastMoveAtMs || upAtMs - lastMoveAtMs > FLING_STALE_MS) 0f else v

/**
 * 自绘抽屉的状态（W126 批C / ③）：偏移、开合、壳层模糊进度。
 *
 * 不用 M3 `ModalNavigationDrawer`：它不暴露动画 spec（v3 蓝本要「无过冲的短促滑入」），
 * 自绘壳把锚点偏移收进本类，动画/手势/进度一处管理。
 * `blurProgress` = 1 + offset/width（Closed 锚 −宽度、Open 锚 0），**NaN 兜 0** ——
 * 与旧壳 M3 未初始化时的兜底路径逐字节同语义，壳层换算零改动。
 */
@Stable
class LiquidDrawerState {

    /** 抽屉宽度（px），由壳层按 [DRAWER_WIDTH] 回填；0 = 未测量（W128：曾误接屏幕宽）。 */
    var widthPx: Float by mutableFloatStateOf(0f)
        internal set

    /** 当前锚点偏移：−widthPx（关）… 0（开）；NaN = 未初始化（首帧布局前）。 */
    var offset: Float by mutableFloatStateOf(Float.NaN)
        private set

    private val animGen = AtomicInteger(0)

    /** 抽屉是否处于「打开」（过半即算开 —— 与 M3 的 target 锚点语义一致）。 */
    val isOpen: Boolean
        get() {
            val o = offset
            return !o.isNaN() && widthPx > 0f && o > -widthPx / 2f
        }

    /** 壳层模糊进度 0..1（NaN 兜 0 —— 与旧壳换算逐字节同语义）。 */
    val blurProgress: Float
        get() {
            val o = offset
            return if (o.isNaN() || widthPx <= 0f) 0f else (1f + o / widthPx).coerceIn(0f, 1f)
        }

    /** scrim 透明度：跟手 0..1（W128：0.32→0.24，外审「右侧几乎全灰」回调）。 */
    val scrimAlpha: Float get() = 0.24f * blurProgress

    internal fun onWidthChanged(w: Float) {
        if (w <= 0f || widthPx == w) return
        val prev = widthPx
        widthPx = w
        // 首帧初始化到关闭锚；已初始化则按宽度比例重锚（0 仍 0、-prev → -w，半开保持半开）。
        offset = when {
            offset.isNaN() -> -w
            prev > 0f -> offset * (w / prev)
            else -> offset.coerceIn(-w, 0f)
        }
    }

    /** 跟手拖拽：直接写偏移（不动画）；用户手势优先，递增代次让进行中动画下一帧自退。 */
    internal fun dragBy(dx: Float) {
        animGen.incrementAndGet()
        val base = if (offset.isNaN()) -widthPx else offset
        offset = (base + dx).coerceIn(-widthPx, 0f)
    }

    /** 松手 settle：[drawerSettleTarget] 按位置 + 投掷速度判目标锚点，220ms ease 滑入/滑出（无过冲）。 */
    internal suspend fun settle(velocityPxPerS: Float) {
        val base = if (offset.isNaN()) -widthPx else offset
        animateTo(drawerSettleTarget(base, velocityPxPerS, widthPx))
    }

    /** 打开（AppScaffold 的菜单键 / 边缘手势语义）。 */
    suspend fun open() = animateTo(0f)

    /** 关闭（返回键 / 点 scrim / 选中会话行）。 */
    suspend fun close() = animateTo(-widthPx)

    /** 220ms ease 动画逐帧回写 offset（`withFrameNanos` 手动循环）；[animGen] 让旧动画立即退出。 */
    private suspend fun animateTo(target: Float) {
        val gen = animGen.incrementAndGet()
        val base = if (offset.isNaN()) -widthPx else offset
        val durationNs = LIQUID_DRAWER_ANIM_MS * 1_000_000L
        val startNs = withFrameNanos { it }
        while (true) {
            if (gen != animGen.get()) return
            val frameNs = withFrameNanos { it }
            if (gen != animGen.get()) return
            val played = frameNs - startNs
            val t = (played.toFloat() / durationNs).coerceIn(0f, 1f)
            offset = base + (target - base) * FastOutSlowInEasing.transform(t)
            if (t >= 1f) return
        }
    }
}

/** 记忆 [LiquidDrawerState]（壳层每组合一次一个实例）。 */
@Composable
fun rememberLiquidDrawerState(): LiquidDrawerState = remember { LiquidDrawerState() }

/**
 * ③ 自绘抽屉壳：左缘抽屉 + 跟手拖拽 + 220ms ease + scrim 渐入。根 Box 三层：内容（静止）、
 * scrim（点击关闭）、抽屉面板（offset 跟手/动画）。手势：按下点判左缘（[drawerDragStartsAt]）+
 * 方向锁（[drawerDragDirectionLocked]，纵向主导让给内容）+ 顶部 200dp 排除区（[GESTURE_EXCLUSION_HEIGHT]）。
 * 契约：开合走 [LiquidDrawerState.open]/[close]；模糊进度读 [LiquidDrawerState.blurProgress]；
 * `gesturesEnabled=false` 不挂手势（仍可 open）；可见窗经 [LocalDrawerRevealConvergeWindow] 下发。
 * W163：scrim/状态栏 alpha 与开合判定延后到 draw 阶段或 derivedStateOf —— 拖拽逐帧写 offset 只重绘不重组。
 */
@Composable
fun LiquidDrawerShell(
    state: LiquidDrawerState,
    gesturesEnabled: Boolean,
    drawerContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val edgeSwipePx = with(density) { EDGE_SWIPE_WIDTH.toPx() }
    // W128 P2-2：宽度 = 抽屉宽（DRAWER_WIDTH），不是壳层全屏根宽（曾把屏宽接成抽屉宽）。
    val drawerWidthPx = with(density) { DRAWER_WIDTH.toPx() }
    val convergeWindowP = convergeWindowFor(
        density, with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }, drawerWidthPx,
    )
    // W132 P2-3 / W134：状态栏区加深 scrim 的几何基准（状态栏实色 + 12dp 渐隐让位）。
    val statusBarPx = WindowInsets.statusBars.getTop(density)
    val scope = rememberCoroutineScope()

    // W131 P2：面板恒深色 ⇒ 过半开切浅色图标、关闭恢复随主题。W163：isOpen 走
    // derivedStateOf（翻转才失效），拖拽每帧写 offset 不再逐帧重组外壳。
    val darkTheme = isSystemInDarkTheme()
    val view = LocalView.current
    val drawerOpen by remember(state) { derivedStateOf { state.isOpen } }
    LaunchedEffect(drawerOpen, darkTheme) {
        syncDrawerStatusBarIcons(view, drawerOpen, darkTheme)
    }
    // scrim 是否在屏（W163）：derivedStateOf 只在 0↔正翻转时通知重组，拖拽中间帧不再逐帧失效。
    val scrimVisible by remember(state) { derivedStateOf { state.blurProgress > 0f } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { state.onWidthChanged(drawerWidthPx) }
            .drawerEdgeDragGestures(state, gesturesEnabled, edgeSwipePx) { velocity ->
                scope.launch { state.settle(velocity) }
            },
    ) {
        // W133：左缘带让给抽屉手势（系统返回手势区与起拖带重叠会「打架」）。透明节点只
        // 申报手势排除，不消费触摸、不参与绘制。W134 P3-1：收窄到顶部 200dp（平台每边
        // 排除上限）；起拖可用性主修复是按下点判据 + 64dp 带。
        if (gesturesEnabled) {
            Box(
                modifier = Modifier
                    .height(GESTURE_EXCLUSION_HEIGHT)
                    .width(EDGE_SWIPE_WIDTH)
                    .systemGestureExclusion(),
            )
        }
        // W130 / H 线：blurProgress 下发给内容树；闭包 draw 阶段现读，settle 反向自动倒放。
        CompositionLocalProvider(
            LocalDrawerRevealProgress provides remember(state) { { state.blurProgress } },
            LocalDrawerRevealConvergeWindow provides convergeWindowP,
        ) {
            content()
        }
        // scrim：随进度渐入。W163：可见性 derivedStateOf（0↔正翻转失效）、alpha draw 阶段读
        // —— 每帧写 offset 只重绘不重组（与 AppScaffold overlayBackdropBlur 同一约定）。
        if (scrimVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind { drawRect(Color.Black.copy(alpha = state.scrimAlpha)) }
                    .pointerInput(state.widthPx) {
                        detectTapGestures { scope.launch { state.close() } }
                    },
            )
            // W132 P2-3 / W134：状态栏区加深（白图标压浅壁纸 1.82:1 → ≥4.5:1）。
            StatusBarScrimOverlay(
                alpha = { drawerStatusBarScrimAlpha(state.blurProgress) },
                statusBarPx = statusBarPx,
                fadePx = with(density) { STATUS_BAR_SCRIM_FADE_DP.toPx() },
            )
        }
        // 抽屉面板：offset 跟手/动画；未初始化（NaN）时放在屏幕外，避免首帧闪现。
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .offset { IntOffset(state.offsetX().roundToInt(), 0) },
        ) {
            drawerContent()
        }
    }
}

private fun LiquidDrawerState.offsetX(): Float = if (offset.isNaN()) -widthPx else offset

/**
 * 左缘抽屉拖拽手势（守 G11）：按下点判边缘 + 方向锁 + dragBy + 带瞬时速度的 settle。
 * 判据见 [drawerDragStartsAt] / [drawerDragDirectionLocked] 与 LiquidDrawerShellTest。
 */
private fun Modifier.drawerEdgeDragGestures(
    state: LiquidDrawerState,
    gesturesEnabled: Boolean,
    edgeSwipePx: Float,
    onSettle: (Float) -> Unit,
): Modifier = pointerInput(gesturesEnabled, state.widthPx) {
    if (!gesturesEnabled || state.widthPx <= 0f) return@pointerInput
    val touchSlop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        // 按下点判边缘：start 已过 slop，读 down.x 才留得住起拖带。
        if (!drawerDragStartsAt(down.position.x, edgeSwipePx, state.isOpen)) {
            return@awaitEachGesture
        }
        var slopAccum = 0f
        var slopAccumY = 0f
        var dragging = false
        // W168 瞬时速度（px/s）+ W174 停顿时间窗衰减；精度对过半判定足够，无需 VelocityTracker。
        var lastMoveTime = 0L
        var lastMoveX = 0f
        var flingVelocityX = 0f
        var upAtMs = 0L
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) { upAtMs = change.uptimeMillis; break }
            val delta = change.positionChange()
            val dx = delta.x
            if (dx != 0f) {
                if (lastMoveTime > 0L) {
                    val dtMs = (change.uptimeMillis - lastMoveTime).coerceAtLeast(1L)
                    flingVelocityX = (change.position.x - lastMoveX) / dtMs * 1000f
                }
                lastMoveTime = change.uptimeMillis
                lastMoveX = change.position.x
            }
            if (!dragging) {
                slopAccum += dx
                slopAccumY += delta.y
                if (abs(slopAccum) >= touchSlop) {
                    // W134 P2-2 方向锁：纵向主导让给内容滚动（此处未消费任何事件）。
                    if (!drawerDragDirectionLocked(slopAccum, slopAccumY, touchSlop)) {
                        return@awaitEachGesture
                    }
                    if (change.isConsumed) break
                    dragging = true
                    change.consume()
                    state.dragBy(slopAccum)
                }
            } else {
                change.consume()
                state.dragBy(dx)
            }
        }
        if (dragging) onSettle(effectiveFlingVelocity(flingVelocityX, lastMoveTime, upAtMs))
    }
}

/**
 * 状态栏图标随抽屉开合切换（W131 P2）：面板恒深色，浅色主题下过半开切浅色图标、
 * 关闭恢复随主题。宿主非 Activity 或无 insetsController 时静默退化（不切图标）。
 */
private fun syncDrawerStatusBarIcons(view: android.view.View, isOpen: Boolean, darkTheme: Boolean) {
    val window = (view.context as? Activity)?.window ?: return
    val controller = window.insetsController ?: return
    controller.setSystemBarsAppearance(
        if (!darkTheme && !isOpen) WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS else 0,
        WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS,
    )
}

/**
 * 状态栏加深 scrim（W132 P2-3 / W134）：状态栏高度内实色、其下 [STATUS_BAR_SCRIM_FADE_DP]
 * 线性渐隐；画在 scrim 之上、面板之下 ⇒ 只加深右侧露带。W163：[alpha] 延迟读（draw 阶段求值），
 * Brush 进 remember、逐帧以 `drawRect(alpha = …)` 套印：零重组零分配。
 */
@Composable
private fun StatusBarScrimOverlay(alpha: () -> Float, statusBarPx: Int, fadePx: Float) {
    val barBoxPx = (statusBarPx + fadePx).coerceAtLeast(1f)
    val brush = remember(statusBarPx, fadePx) {
        Brush.verticalGradient(
            0f to Color.Black,
            (statusBarPx / barBoxPx).coerceIn(0f, 1f) to Color.Black,
            1f to Color.Transparent,
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(with(LocalDensity.current) { barBoxPx.toDp() })
            .drawBehind { drawRect(brush = brush, alpha = alpha()) },
    )
}
