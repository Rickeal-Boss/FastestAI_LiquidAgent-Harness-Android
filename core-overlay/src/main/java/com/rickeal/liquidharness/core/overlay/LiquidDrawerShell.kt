package com.rickeal.liquidharness.core.overlay

import android.app.Activity
import android.view.WindowInsetsController
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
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
 * 边缘起拖带宽度（dp）：W133 加宽到 64dp（扣系统手势区 ~24dp 后仍 ~40dp 可用，
 * [edgeSwipeUsablePx] 判据钉住）。W134 起 internal 供测试直读。
 */
internal val EDGE_SWIPE_WIDTH = 64.dp

/**
 * 系统手势排除区高度（dp，W134 P3-1）：显式申报顶部 200dp 矩形（平台每边上限；
 * 全高申报会被静默钳掉）。效果随系统而异，主修复 = 按下点判据 + 64dp 带。
 */
internal val GESTURE_EXCLUSION_HEIGHT = 200.dp

/**
 * 状态栏加深 scrim 峰值 alpha（W132 P2-3 / W134）：全开时右侧露带白图标 1.82:1 →
 * ≥4.5:1；面板画在本层之后 ⇒ 只加深右侧露带。
 */
internal const val DRAWER_STATUS_BAR_SCRIM_ALPHA = 0.5f

/** 状态栏 scrim 爬满进度（W135 P2-1）：与 isOpen 切浅色图标的阈值（blurProgress 0.5）对齐。 */
internal const val DRAWER_STATUS_BAR_SCRIM_RAMP_END_P = 0.5f

/**
 * 状态栏加深 scrim 的进度曲线（W135 P2-1）：p ∈ [0, 0.5] 按四次方爬到满值、之后保持。
 * 旧曲线 0.5×p 在切浅色图标（p>0.5）时只到 0.25 ⇒ p=0.63 白图标压半暗壁纸仅 2.86:1；
 * 对齐后 p=0.5 即满值（≥4.5:1），p=0.5..1 白图标全程达标；四次方让 p<0.5（深色图标
 * 期）背景保持足够亮（p≤0.48 暗图标仍 ≥4.5:1；仅 p∈(0.49,0.5) 切换前一帧级过渡带
 * 3.94~4.47 —— W136 复算订正旧值 4.2~4.47，<4.5、仍高于非文本 3:1；isOpen 在
 * p>0.5 才切浅色，p=0.5 该帧仍是深图标）。判据见 LiquidDrawerShellTest。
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
 * W133 的重写只看 |dx| 累计 —— 斜向缓慢滚动（dx 持续小正值）会累计过 slop、误触开抽屉
 * 并打断内容滚动（外审 P2-2）。纵向主导时返回 false，调用方放弃手势（未消费任何事件
 * ⇒ 列表照常滚）。抽成纯函数供 JVM 钉（LiquidDrawerShellTest），变异删方向比较 ⇒ 必红。
 */
internal fun drawerDragDirectionLocked(dxAccum: Float, dyAccum: Float, touchSlop: Float): Boolean =
    abs(dxAccum) >= touchSlop && abs(dxAccum) > abs(dyAccum)

/**
 * 起拖带可用宽度（W134 P3-2 判据）：扣除系统手势区后仍须 ≥ 40dp 可起拖，
 * 否则「左滑拖动抽屉失效」复发（W133 实测 40dp 带只剩 ~15dp 可用）。
 */
internal fun edgeSwipeUsablePx(edgeSwipePx: Float, systemGesturePx: Float): Float =
    edgeSwipePx - systemGesturePx

/** 速度投掷系数：settle 目标 = 当前偏移 + velocity × 该系数（M3 同量级的手感）。 */
private const val VELOCITY_PROJECTION = 0.15f

/**
 * 自绘抽屉的状态（W126 批C / ③）：偏移、开合、壳层模糊进度。
 *
 * ## 为什么不用 M3 `ModalNavigationDrawer`
 *
 * M3 `rememberDrawerState` 不暴露动画 spec，0.2-0.24s 的平滑 ease 无法挂上去
 * （v3 蓝本的关键就是「无过冲的短促滑入」，M3 默认弹簧会晃）。自绘壳把锚点偏移
 * 收进本类，动画/手势/进度一处管理。
 *
 * ## 与旧壳的语义同源
 *
 * `blurProgress` 保持 AppScaffold 旧换算的语义：Closed 锚 = −宽度、Open 锚 = 0 ⇒
 * progress = 1 + offset/width，**NaN 兜 0**（旧壳 M3 锚点未初始化时 currentOffset
 * 是 NaN；本类首帧布局前 offset 也是 NaN，同一兜底路径，壳层换算零改动）。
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

    /** 跟手拖拽：直接写偏移（不动画）。 */
    internal fun dragBy(dx: Float) {
        val base = if (offset.isNaN()) -widthPx else offset
        offset = (base + dx).coerceIn(-widthPx, 0f)
    }

    /** 松手 settle：按位置判定目标锚点，220ms ease 滑入/滑出（无过冲）。 */
    internal suspend fun settle(velocityPxPerS: Float) {
        val base = if (offset.isNaN()) -widthPx else offset
        val projected = base + velocityPxPerS * VELOCITY_PROJECTION
        val target = if (projected > -widthPx / 2f) 0f else -widthPx
        animateTo(target)
    }

    /** 打开（AppScaffold 的菜单键 / 边缘手势语义）。 */
    suspend fun open() = animateTo(0f)

    /** 关闭（返回键 / 点 scrim / 选中会话行）。 */
    suspend fun close() = animateTo(-widthPx)

    /**
     * 220ms ease 动画，逐帧回写 offset（壳层模糊进度 / scrim 跟随）。
     *
     * 用 `withFrameNanos` 手动循环而不是 `Animatable.animateTo`：动画期间 offset 必须
     * 每帧可读（模糊进度逐帧跟手），而当前 Compose 版本的 animateTo 不带逐帧回调；
     * [animGen] 让新动画启动时旧循环立即退出（快速连点不叠加）。
     */
    private suspend fun animateTo(target: Float) {
        val gen = animGen.incrementAndGet()
        val base = if (offset.isNaN()) -widthPx else offset
        val durationNs = LIQUID_DRAWER_ANIM_MS * 1_000_000L
        val startNs = withFrameNanos { it }
        while (true) {
            if (gen != animGen.get()) return
            val played = withFrameNanos { it } - startNs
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
 * scrim 之上另有状态栏加深层（[DRAWER_STATUS_BAR_SCRIM_ALPHA]*[drawerStatusBarScrimAlpha]）。
 * 契约：开合走 [LiquidDrawerState.open]/[close]；模糊进度读 [LiquidDrawerState.blurProgress]；
 * `gesturesEnabled=false` 不挂手势（仍可 open）；可见窗经 [LocalDrawerRevealConvergeWindow] 下发。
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

    // W131 P2：面板恒深色 ⇒ 过半开切浅色图标、关闭恢复随主题（syncDrawerStatusBarIcons）。
    val darkTheme = isSystemInDarkTheme()
    val view = LocalView.current
    LaunchedEffect(state.isOpen, darkTheme) {
        syncDrawerStatusBarIcons(view, state.isOpen, darkTheme)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { state.onWidthChanged(drawerWidthPx) }
            .pointerInput(gesturesEnabled, state.widthPx) {
                if (!gesturesEnabled || state.widthPx <= 0f) return@pointerInput
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    // W133 真机修复：边缘判据必须读**按下点** —— detectHorizontalDragGestures 的
                    // onDragStart.start 已越过 touchSlop（≈+32px），40dp 起拖带被吃掉一小半；
                    // 再叠加系统返回手势区（真机 down.x≤70px 被系统截走）⇒ 左缘拖拽几乎不可用。
                    if (!drawerDragStartsAt(down.position.x, edgeSwipePx, state.isOpen)) {
                        return@awaitEachGesture
                    }
                    var slopAccum = 0f
                    var slopAccumY = 0f
                    var dragging = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val delta = change.positionChange()
                        val dx = delta.x
                        if (!dragging) {
                            slopAccum += dx
                            slopAccumY += delta.y
                            if (abs(slopAccum) >= touchSlop) {
                                // W134 P2-2 方向锁：纵向主导的斜向滚动让给内容滚动 ——
                                // 此处**未消费**任何事件，列表照常响应；旧实现（W133）只看
                                // |dx| 累计，斜向缓慢滚动会误触开抽屉并打断内容滚动。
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
                    if (dragging) scope.launch { state.settle(0f) }
                }
            },
    ) {
        // W133：左缘带让给抽屉手势 —— 系统返回手势区与 40dp 起拖带重叠会「打架」（真机
        // down.x≤70px 被系统截走）。透明节点只申报手势排除，不消费触摸、不参与绘制。
        // W134 P3-1：收窄到顶部 200dp（平台每边排除上限，全高申报被静默钳掉且真机实测
        // 中段不生效）—— 诚实形态；起拖可用性主修复是按下点判据 + 64dp 带。
        if (gesturesEnabled) {
            Box(
                modifier = Modifier
                    .height(GESTURE_EXCLUSION_HEIGHT)
                    .width(EDGE_SWIPE_WIDTH)
                    .systemGestureExclusion(),
            )
        }
        // W130 / H 线：把 blurProgress 下发给内容树（顶栏 drawerReveal 消费用）。
        // 闭包逐帧现读（draw 阶段），settle 反向动画 ⇒ 消隐自动倒放（放开即恢复）。
        CompositionLocalProvider(
            LocalDrawerRevealProgress provides remember(state) { { state.blurProgress } },
            LocalDrawerRevealConvergeWindow provides convergeWindowP,
        ) {
            content()
        }
        // scrim：随进度渐入（旧壳 M3 是恒定 32% —— 渐入是 v3「平滑滑入」的一部分）。
        if (state.blurProgress > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = state.scrimAlpha))
                    .pointerInput(state.widthPx) {
                        detectTapGestures { scope.launch { state.close() } }
                    },
            )
            // W132 P2-3 / W134：状态栏区加深（白图标压浅壁纸 1.82:1 → ≥4.5:1）。
            StatusBarScrimOverlay(
                alpha = drawerStatusBarScrimAlpha(state.blurProgress),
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
 * 状态栏图标随抽屉开合切换（W131 P2）：抽屉面板恒深色，浅色主题下过半开切浅色图标、
 * 关闭恢复随主题。与 MainActivity.SyncSystemBarIcons 同一语义
 * （APPEARANCE_LIGHT_STATUS_BARS）；minSdk 31 直接用框架 API，不引 androidx.core。
 * 宿主非 Activity（preview / 单测）或无 insetsController 时静默退化（不切图标）。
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
 * 状态栏加深 scrim（W132 P2-3 遗留 / W134 修复）：抽屉打开时状态栏白图标压右侧露带的
 * 浅壁纸仅 1.82:1（外审像素实测）。状态栏高度内实色加深、其下 [STATUS_BAR_SCRIM_FADE_DP]
 * 线性渐隐让位。画在 scrim 之上、抽屉面板之下 ⇒ 左半被深色面板盖住，只有右侧露带被加深；
 * 随 [alpha]（∝ blurProgress）渐入。对比度判据见 LiquidDrawerShellTest（含 1.82 负控）。
 */
@Composable
private fun StatusBarScrimOverlay(alpha: Float, statusBarPx: Int, fadePx: Float) {
    val barBoxPx = (statusBarPx + fadePx).coerceAtLeast(1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(with(LocalDensity.current) { barBoxPx.toDp() })
            .background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = alpha),
                    (statusBarPx / barBoxPx).coerceIn(0f, 1f) to Color.Black.copy(alpha = alpha),
                    1f to Color.Transparent,
                ),
            ),
    )
}
