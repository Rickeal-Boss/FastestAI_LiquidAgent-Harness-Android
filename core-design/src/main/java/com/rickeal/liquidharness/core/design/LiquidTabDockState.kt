package com.rickeal.liquidharness.core.design

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.popup.LiquidPopupProgress
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** ④ 页签坞三相位：收起（单按钮）/ 展开中（双向过渡）/ 面板（不自动收起）。 */
enum class TabDockPhase {
    Collapsed,
    Expanding,
    Expanded,
}

/** 相位推导纯函数：进度贴下沿且目标非展开 ⇒ 收起；贴上沿且目标展开 ⇒ 面板；其余 Expanding。 */
fun dockPhase(expanded: Boolean, progress: Float): TabDockPhase {
    val settled = progress.coerceIn(0f, 1f)
    return when {
        settled <= 0f && !expanded -> TabDockPhase.Collapsed
        settled >= 1f && expanded -> TabDockPhase.Expanded
        else -> TabDockPhase.Expanding
    }
}

/**
 * ④ Tab 单按钮收口三态机（W127 / B 线）：两次点击切页（展开一次、选页一次），
 * 选完即收 / 点外或滑动收起；形变复用 ⑩ [LiquidPopupProgress]（纵向先行 40ms 蛋形、
 * 收回两轴同步 tween180）。
 * 并发：取消上一拍 leadJob 防「展开→立即收起」横轴回马一枪；reduceMotion snap 直达。
 * 组合期读取面（phase/active）走 derivedStateOf（动画窗口内恒 Expanding/true），
 * 几何路径 layout{}/graphicsLayer 现读不变。
 */
class LiquidTabDockState {

    /** 目标态（动画可能在途，见 [phase]）。 */
    var expanded: Boolean by mutableStateOf(false)
        private set

    private val scaleAnimY = Animatable(0f)
    private val scaleAnimX = Animatable(0f)

    /** 纵向先行 Job（取消纪律见类 KDoc）。 */
    private var leadJob: Job? = null

    /** 双轴最小值：0f = 完全收起、1f = 完全展开（越界过冲由调用方钳制）。 */
    val progress: Float get() = minOf(scaleAnimY.value, scaleAnimX.value)

    /** 双轴当前值（宿主 graphicsLayer 消费；两轴不同步窗口 = 蛋形来源）。 */
    val axisY: Float get() = scaleAnimY.value
    val axisX: Float get() = scaleAnimX.value

    /** 当前相位（派生，见 [dockPhase]；derivedStateOf ⇒ 动画窗口内恒为 Expanding，宿主仅首末两拍重组）。 */
    val phase: TabDockPhase by derivedStateOf { dockPhase(expanded, progress) }

    /** 是否占用返回键 / 点外捕获层（derivedStateOf）。 */
    val active: Boolean by derivedStateOf { expanded || progress > 0f }

    /** 切到目标态；reduceMotion = true 时两轴 snap 到位（无障碍）。 */
    suspend fun setExpanded(newExpanded: Boolean, reduceMotion: Boolean) {
        expanded = newExpanded
        leadJob?.cancel()
        val target = if (newExpanded) 1f else 0f
        if (reduceMotion) {
            scaleAnimY.snapTo(target)
            scaleAnimX.snapTo(target)
            return
        }
        coroutineScope {
            if (newExpanded) {
                launch { scaleAnimY.animateTo(1f, LiquidPopupProgress.scaleYSpec()) }
                leadJob = launch {
                    delay(LiquidPopupProgress.SCALE_Y_LEAD_MS.toLong())
                    launch { scaleAnimX.animateTo(1f, LiquidPopupProgress.scaleXSpec()) }
                }
            } else {
                launch { scaleAnimY.animateTo(0f, LiquidPopupProgress.dismissSpec()) }
                launch { scaleAnimX.animateTo(0f, LiquidPopupProgress.dismissSpec()) }
            }
        }
    }

    /** 便捷方法：切到展开（等价 [setExpanded]`(true, …)`）。 */
    suspend fun expand(reduceMotion: Boolean) = setExpanded(true, reduceMotion)

    /** 便捷方法：收起（点外 / 滑动内容 / 选完页签后由宿主调用）。 */
    suspend fun collapse(reduceMotion: Boolean) = setExpanded(false, reduceMotion)
}

/**
 * 坞按钮直径 —— 与输入胶囊等高 56dp（[GlassTokens.bottomBarHeight]），收起态三线（上沿/中心/底缘）
 * 全对齐，≥ `minTouchTarget` 48dp 纪律。
 *
 * W131：按钮实尺寸由 `TabDockHost` 显式传 `size = TabDockButtonSize` 绑定本常量（app 模块形态判据
 * 收口双源）——不再吃 `GlassIconButton` 默认值。改本值须同步让位量（AppScaffold 读本常量）。
 */
val TabDockButtonSize = 56.dp
/** 坞按钮距导航栏上沿的底距（W129：TabDockHost 与输入栏贴底对齐共用）。 */
val TabDockButtonBottomMargin = 10.dp

@Composable
fun rememberLiquidTabDockState(): LiquidTabDockState = remember { LiquidTabDockState() }

/** 输入栏左缘让位量下发通道（收起让出 [TabDockButtonSize]，展开归零；默认 null = 无坞）。 */
val LocalDockLeadingInset = compositionLocalOf<(() -> Float)?> { null }
/** 坞展开进度下发表（W129：输入栏底垫随 progress 从贴按钮底抬到让出面板；null = 无坞）。 */
val LocalDockProgress = compositionLocalOf<(() -> Float)?> { null }

/** W129 输入栏底垫插值（px）：收起贴坞按钮底、展开让出坞面板带；progress 钳 0..1、结果非负。 */
fun dockBottomReservePx(collapsedPx: Float, expandedPx: Float, progress: Float): Int =
    (collapsedPx + (expandedPx - collapsedPx) * progress.coerceIn(0f, 1f)).roundToInt().coerceAtLeast(0)

/** W140 B：输入栏左缘让位量（px）—— IME 弹起（键盘盖住坞按钮）时归零，否则原量取整、负值钳 0。 */
fun dockLeadingOffsetPx(rawInsetPx: Float, imeVisible: Boolean): Int =
    if (imeVisible) 0 else rawInsetPx.toInt().coerceAtLeast(0)

/**
 * 把 [LocalDockLeadingInset] 施加到本节点（`layout{}` 测量阶段现读闭包，不重组调用方）。
 * W140 B：IME 可见（键盘盖住坞按钮）⇒ 左缘让位归零（[dockLeadingOffsetPx]），
 * 与 `ChatInputSlot` 纵向底垫在 IME 可见时归零对称。
 */
@Composable
fun Modifier.dockLeadingInset(): Modifier {
    val provider = LocalDockLeadingInset.current
    if (provider == null) return this
    val density = LocalDensity.current
    val imeInsets = WindowInsets.ime
    val imeVisible by remember(imeInsets, density) {
        derivedStateOf { imeInsets.getBottom(density) > 0 }
    }
    return layout { measurable, constraints ->
        val insetPx = dockLeadingOffsetPx(provider(), imeVisible)
        val available = (constraints.maxWidth - insetPx).coerceAtLeast(0)
        val placeable = measurable.measure(
            constraints.copy(minWidth = available, maxWidth = available),
        )
        layout(constraints.maxWidth, placeable.height) {
            placeable.place(insetPx, 0)
        }
    }
}
