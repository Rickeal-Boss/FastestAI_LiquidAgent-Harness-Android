package com.rickeal.liquidharness.core.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * 抽屉滑出时顶栏「四按钮 + 胶囊」的模糊消隐（W130 / H 线）。
 *
 * ## 需求与蓝本
 *
 * 滑动进入会话管理页（抽屉）时顶栏播放参考视频的模糊消隐动画：**开始滑动即播，
 * 放开即恢复**。参考视频逐帧拆解（27 帧）：原位重度高斯模糊（ghost 中心位移
 * ≈10-15px ≈ 4-6dp 轻微下沉）+ 淡出（亮像素塌缩到 ≈9%，残像 ≈0.1-0.2）+
 * 左→右错峰（级差 ≈1-2 帧）。
 *
 * ## 为什么是「进度驱动」而不是「触发式动画」
 *
 * 进度源 [com.rickeal.liquidharness.core.overlay.LiquidDrawerState.blurProgress]
 * 本就逐帧跟手（NaN 兜 0），松手 settle 220ms 逐帧回落 ⇒ **「放开即恢复」零额外
 * 代码**（settle 反向动画自动倒放消隐）；☰ 键 open() 走同一曲线（手势/按键两路径
 * 天然一致）。改触发式动画（Animatable 两段）反而与「跟手」语义脱节（+60~80 行）。
 *
 * ## 性能纪律（同 OverlayBackdropBlur / InnerShadowModifier 范式）
 *
 * 1. 进度只在 **draw 阶段**读（graphicsLayer block），绝不在组合期读 —— 否则每帧
 *    重组宿主；本 modifier 与 [Modifier.dockLeadingInset] / GlassTopBar 的
 *    collapseProgress 同属「闭包现读」一族。
 * 2. **零进度零成本**：p ≤ 0 时 `renderEffect = null`、alpha/位移归零，只多一个
 *    空跑的 graphicsLayer block（无 provider 时 modifier 原样返回 this）。
 * 3. **同一量化半径复用同一个 [BlurEffect] 实例**（RenderEffect 是引用比较，
 *    每帧新建「数值相同」的实例会触发图层重建）—— 半径按 0.5dp 台阶量化，
 *    级跳不可辨（与 OverlayBackdropBlur 的 0.25px 台阶同口径）。
 *
 * reduceMotion：消隐是**跟手映射**（同抽屉本体拖拽），非自主动画，豁免成立；
 * 本 modifier 不读 reduceMotion、也不因它短路。
 *
 * 真机判据（T1-T6，留 merge 批）与参数族校准起步值见 W129 顶栏消隐探路件。
 * minSdk 31 ⇒ `RenderEffect` 恒可用（`GlassConfig` / `LiquidGlassCapabilities`
 * 已载明），本件不加 SDK 门控。
 *
 * ## W134：横向汇聚 + 可见窗映射 + 胶囊融合（两份外审 P1-1 的修复）
 *
 * W133 用户订正 W129：顶栏「四按钮 + 胶囊」横向往中间靠拢，**完全融合为一个居中小
 * 胶囊**。W133 的实现有两道没对齐的窗（外审独立复算一致）：
 *  1. **可见窗**：抽屉右缘 p≈0.6 盖住屏幕中心，而汇聚线性映射到 p=1 才到终点 ⇒
 *     融合态在真机不可见。修复：[revealConvergeProgress] 把全局 p 压进
 *     [DRAWER_REVEAL_CONVERGE_WINDOW_P]（0.55）可见窗；
 *  2. **形态**：p=1 三段只是中心对齐，宽度不一（nav ≈48dp / actions ≈160dp /
 *     胶囊 56dp）且 alpha 全在 0.15 地板 ⇒ 不是「一个小胶囊」。修复：
 *     nav/actions 带 [drawerReveal] 的 `convergeFade`（[revealConvergeFadeOut]）
 *     在收束点前淡出，标题文字走 [drawerRevealContentFade] 渐隐，终态 = 一枚干净的
 *     56dp 居中玻璃胶囊（[revealTopBarGeometry] 的几何解，DrawerRevealTest 钉
 *     p=0 等价旧 Row / 可见窗终点三段中心重合 / 单调）。
 */

/** 抽屉滑出进度下发通道（0..1；null = 宿主不提供 ⇒ [drawerReveal] 原样零成本）。 */
val LocalDrawerRevealProgress = compositionLocalOf<(() -> Float)?> { null }

/**
 * 汇聚可见窗下发通道（全局 p 坐标，W135）：抽屉壳按实际屏宽 / 抽屉宽 / 胶囊宽推导后
 * 下发；未提供时回落参考机型推导值 [DRAWER_REVEAL_CONVERGE_WINDOW_P]。
 */
val LocalDrawerRevealConvergeWindow = compositionLocalOf { DRAWER_REVEAL_CONVERGE_WINDOW_P }

// ---- 参数族（真机校准起步值；改值须同步 DrawerRevealTest 断言与探路件记录） ----
/** 完全消隐时的高斯模糊半径（dp）。 */
const val DRAWER_REVEAL_MAX_BLUR_DP = 9f
/** 完全消隐时的残像 alpha（≈ 参考视频 f26 的 9% 亮像素残留）。 */
const val DRAWER_REVEAL_ALPHA_FLOOR = 0.15f
/** 消隐下沉量（dp；参考视频 ghost 中心向下漂移）。 */
const val DRAWER_REVEAL_DRIFT_DP = 4f
/** 段间错峰步进（每段比前一段晚 STAGGER 的进度窗开始消隐）。 */
const val DRAWER_REVEAL_STAGGER = 0.12f
/** BlurEffect 半径量化台阶（dp）。 */
const val DRAWER_REVEAL_BLUR_STEP_DP = 0.5f
/** 汇聚终点：完整融合后的居中小胶囊宽度（dp，W133 用户订正 W129 语义）。 */
const val DRAWER_REVEAL_MERGE_WIDTH_DP = 56f

/**
 * 汇聚**可见窗**（W134 P1-1）：几何汇聚必须在全局 reveal p 到达该值前完成。
 *
 * W135 P2-3：改按「胶囊左缘」推导（W134 的 0.55 按屏幕中心推导，p=0.55 时融合胶囊
 * 左缘已被抽屉盖住 39px）。抽屉右缘 x = p×drawerWidthPx；融合胶囊（宽 mergeW、
 * 水平居中）左缘 x = (screenWidthPx − mergeW)/2 ⇒ 相遇点 = 左缘 / 抽屉宽。参考机型
 * 1080px 屏 / 900px 抽屉 / 168px 胶囊 ⇒ ≈0.5067；窄屏窗口更早、宽屏更晚（自适应）。
 * 宿主经 [LocalDrawerRevealConvergeWindow] 下发实测值；本常量为参考机型推导值 +
 * 无宿主时的回落默认。
 */
fun revealConvergeWindowP(
    screenWidthPx: Float,
    drawerWidthPx: Float,
    mergeWidthPx: Float,
): Float {
    if (drawerWidthPx <= 0f) return 1f
    val capsuleLeft = (screenWidthPx - mergeWidthPx) / 2f
    return (capsuleLeft / drawerWidthPx).coerceIn(0.05f, 1f)
}

/** 参考机型（1080px 屏 / 900px 抽屉 / 168px 胶囊）可见窗 ≈0.5067（W135：_前值 0.55）。 */
val DRAWER_REVEAL_CONVERGE_WINDOW_P: Float = revealConvergeWindowP(1080f, 900f, 168f)

/** 汇聚末段淡出的起始进度（q 坐标，W134）：此前不淡出，之后线性淡出到 q=1 全隐。 */
const val DRAWER_REVEAL_CONVERGE_FADE_START = 0.6f

/**
 * 汇聚**可见窗映射**（W134 P1-1 / W135 P2-3）：把全局 reveal p 压进可见窗 ——
 * q = p / windowP。q=0 原位、p 达到可见窗即 q=1（融合完成），之后保持 1。
 */
fun revealConvergeProgress(
    reveal: Float,
    windowP: Float = DRAWER_REVEAL_CONVERGE_WINDOW_P,
): Float = (reveal.coerceIn(0f, 1f) / windowP.coerceAtLeast(0.05f)).coerceIn(0f, 1f)

/** 标题文字可见度（W135）：q=0 全显、可见窗终点全隐（1 − 汇聚淡出）。 */
fun drawerRevealContentAlpha(
    reveal: Float,
    windowP: Float = DRAWER_REVEAL_CONVERGE_WINDOW_P,
): Float = 1f - revealConvergeFadeOut(revealConvergeProgress(reveal, windowP))

/**
 * 汇聚末段淡出（W134）：q ≤ [DRAWER_REVEAL_CONVERGE_FADE_START] 恒 0（不淡出），
 * q=1 恒 1（全隐），中间线性。nav/actions 几何汇聚到位的同时淡出 ⇒ 终态只剩标题
 * 小胶囊（「完全融合」），而不是三个不同宽度的半透明控件叠在中心。
 */
fun revealConvergeFadeOut(progress: Float): Float {
    val q = progress.coerceIn(0f, 1f)
    if (q <= DRAWER_REVEAL_CONVERGE_FADE_START) return 0f
    return ((q - DRAWER_REVEAL_CONVERGE_FADE_START) / (1f - DRAWER_REVEAL_CONVERGE_FADE_START))
        .coerceIn(0f, 1f)
}

/**
 * 顶栏三段汇聚的**几何解**（W134 P3-3：把 RevealTopBarRow 的布局算式抽成可测纯函数）。
 *
 * 输入行宽 [w]、两侧段宽 [navW]/[actW]、段间 [gap]、段存在性与融合宽 [mergeW]（px），
 * 输出三段左缘 x 与标题宽 titleW。判据面（DrawerRevealTest）：
 *  - progress=0 与旧 Row（spacedBy 8dp + weight(1f)）**逐项等价**；
 *  - progress=可见窗终点（[DRAWER_REVEAL_CONVERGE_WINDOW_P]）三段中心重合、
 *    titleW = mergeW —— 「可见窗内完成融合」；
 *  - 各字段对 progress 单调。
 */
data class RevealTopBarGeometry(
    val navX: Float,
    val titleX: Float,
    val actionsX: Float,
    val titleW: Int,
)

fun revealTopBarGeometry(
    w: Int,
    navW: Int,
    actW: Int,
    gap: Int,
    hasNav: Boolean,
    hasActions: Boolean,
    mergeW: Int,
    progress: Float,
    windowP: Float = DRAWER_REVEAL_CONVERGE_WINDOW_P,
): RevealTopBarGeometry {
    val q = revealConvergeProgress(progress, windowP)
    val gaps = gap * ((if (hasNav) 1 else 0) + (if (hasActions) 1 else 0))
    val naturalTitleW = (w - navW - actW - gaps).coerceAtLeast(0)
    val titleW = revealConvergeWidth(
        naturalTitleW.toFloat(),
        mergeW.coerceAtMost(naturalTitleW).toFloat(),
        q,
    ).roundToInt()
    val cx = w / 2f
    return RevealTopBarGeometry(
        navX = revealConvergeX(0f, cx - navW / 2f, q),
        titleX = revealConvergeX((navW + (if (hasNav) gap else 0)).toFloat(), cx - titleW / 2f, q),
        actionsX = revealConvergeX((w - actW).toFloat(), cx - actW / 2f, q),
        titleW = titleW,
    )
}

/**
 * 错峰映射纯函数：把整条消隐进度 [reveal] 映射到第 [index] / 共 [count] 段的进度。
 *
 * - `count <= 1` 恒等退化（整条统一消隐，无错峰）；
 * - p=0 全段 0；**count ≤ 8 时** p=1 全段 1（末段尾窗恰好贴满 1）；
 * - ⚠️ count ≥ 9 时 span 被 `coerceAtLeast(STAGGER)` 托底，末段在 p=1 只能到
 *   `(1 − (count−1)·STAGGER)/span`（count=9 ≈ 0.33、count=10 = 0）—— 错峰模型
 *   在段数过多时数学上不可能全段贴满 1。现役 revealCount=3（导航/标题/actions）
 *   恒在安全区；复用到更多段时须先改错峰模型（DrawerRevealTest 钉了 count=9/10 边界）。
 * - index 越大越滞后（左→右级联）；对 [reveal] 单调。
 */
fun revealElementProgress(reveal: Float, index: Int, count: Int): Float {
    val r = reveal.coerceIn(0f, 1f)
    if (count <= 1) return r
    val span = (1f - DRAWER_REVEAL_STAGGER * (count - 1)).coerceAtLeast(DRAWER_REVEAL_STAGGER)
    return ((r - index * DRAWER_REVEAL_STAGGER) / span).coerceIn(0f, 1f)
}

/**
 * 汇聚横移纯函数（W133 用户订正 W129）：段左缘从 [fromX] 线性移到中心对齐位
 * [targetX]；p=0 原位、p=1 中心（越界钳到端点）。W134 起入参是**可见窗映射后**的
 * q（[revealConvergeProgress]），全局 reveal p 不再直接进几何。
 */
fun revealConvergeX(fromX: Float, targetX: Float, progress: Float): Float =
    fromX + (targetX - fromX) * progress.coerceIn(0f, 1f)

/**
 * 汇聚宽度纯函数（W133）：标题胶囊从 [fromWidth] 收窄到 [mergedWidth]（目标不超过原宽，
 * 防倒挂放大）；p=0 原宽、p=1 小胶囊，对 p 单调不增。
 */
fun revealConvergeWidth(fromWidth: Float, mergedWidth: Float, progress: Float): Float {
    val p = progress.coerceIn(0f, 1f)
    val target = mergedWidth.coerceAtMost(fromWidth)
    return fromWidth + (target - fromWidth) * p
}

/**
 * 样式映射纯函数：段消隐进度 [progress] →（模糊半径 px / alpha / 下沉 px）。
 *
 * p=0 锐利原样 (0, 1, 0)；p=1 全隐（[DRAWER_REVEAL_MAX_BLUR_DP]、
 * [DRAWER_REVEAL_ALPHA_FLOOR]、[DRAWER_REVEAL_DRIFT_DP]）；各分量对 p 单调，
 * 线性插值（进度即跟手量，不做缓动—— easing 属抽屉本体 settle 的职责）。
 */
fun revealStyleOf(progress: Float, maxBlurPx: Float, driftPx: Float): DrawerRevealStyle {
    val p = progress.coerceIn(0f, 1f)
    return DrawerRevealStyle(
        blurPx = maxBlurPx * p,
        alpha = 1f - (1f - DRAWER_REVEAL_ALPHA_FLOOR) * p,
        driftY = driftPx * p,
    )
}

/** 消隐样式（blurPx / alpha / driftY），由 [revealStyleOf] 映射、[drawerReveal] 消费。 */
data class DrawerRevealStyle(val blurPx: Float, val alpha: Float, val driftY: Float)

/**
 * BlurEffect 实例缓存：同一量化半径复用同一 [RenderEffect]（引用比较，
 * 每帧新建同值实例会触发图层重建）。半径按 [DRAWER_REVEAL_BLUR_STEP_DP] 台阶量化。
 */
class DrawerRevealBlurCache {
    private var lastRadiusPx: Float = Float.NaN
    private var cached: RenderEffect? = null

    /** 返回模糊半径 [blurPx] 对应的量化后 effect；返回 null = 不挂 effect（含零/亚台阶半径）。 */
    fun effect(blurPx: Float, stepPx: Float): RenderEffect? {
        val stepped = (blurPx / stepPx).roundToInt() * stepPx
        if (stepped <= 0f) return null
        if (stepped != lastRadiusPx) {
            lastRadiusPx = stepped
            // TileMode.Clamp：图层模糊到边缘时按边缘像素外推，不出「四周一圈半透明」
            // 脏边（与 liquid/effects/Blur.kt、ProgressiveVeil 同口径）。
            cached = BlurEffect(null, stepped, stepped, TileMode.Clamp)
        }
        return cached
    }
}

/**
 * 把 [LocalDrawerRevealProgress] 施加到本节点（graphicsLayer draw 阶段现读闭包，零重组）。
 *
 * - 无 provider（非抽屉宿主）⇒ 原样返回 this；
 * - 有 provider：读 `provider()` 现算段进度 → alpha / 下沉 / renderEffect；
 * - p ≤ 0 时三值归零（`renderEffect = null`）；
 * - [convergeFade] = true（W134：nav/actions 这类**几何汇聚段**）在收束点前额外淡出到
 *   0（[revealConvergeFadeOut]）—— 终态只剩标题小胶囊，「完全融合」；标题段不用
 *   本参数（胶囊是终态可见物）。
 *
 * @param index 本段在整条中的序号（0 起，用于错峰）
 * @param count 整条段数（1 = 整条统一消隐）
 */
@Composable
fun Modifier.drawerReveal(
    index: Int = 0,
    count: Int = 1,
    convergeFade: Boolean = false,
): Modifier {
    val provider = LocalDrawerRevealProgress.current
    if (provider == null) return this
    val windowP = LocalDrawerRevealConvergeWindow.current
    val cache = remember { DrawerRevealBlurCache() }
    return graphicsLayer {
        val raw = provider()
        val p = revealElementProgress(raw, index, count)
        if (p <= 0f) {
            alpha = 1f
            translationY = 0f
            renderEffect = null
        } else {
            val style = revealStyleOf(
                p,
                DRAWER_REVEAL_MAX_BLUR_DP.dp.toPx(),
                DRAWER_REVEAL_DRIFT_DP.dp.toPx(),
            )
            alpha = style.alpha
            translationY = style.driftY
            renderEffect = cache.effect(style.blurPx, DRAWER_REVEAL_BLUR_STEP_DP.dp.toPx())
        }
        if (convergeFade) {
            alpha *= 1f - revealConvergeFadeOut(revealConvergeProgress(raw, windowP))
        }
    }
}

/**
 * 汇聚末段**内容**淡出（W134）：标题文字随胶囊收窄渐隐，终态只剩干净的小胶囊玻璃
 * （56dp 居中）。与 [drawerReveal] 的消隐错峰无关（不模糊、不下沉、只淡出），读同一
 * provider；无 provider（非抽屉宿主）⇒ 原样返回 this。
 */
@Composable
fun Modifier.drawerRevealContentFade(): Modifier {
    val provider = LocalDrawerRevealProgress.current
    if (provider == null) return this
    val windowP = LocalDrawerRevealConvergeWindow.current
    return graphicsLayer {
        alpha = drawerRevealContentAlpha(provider(), windowP)
    }
}
