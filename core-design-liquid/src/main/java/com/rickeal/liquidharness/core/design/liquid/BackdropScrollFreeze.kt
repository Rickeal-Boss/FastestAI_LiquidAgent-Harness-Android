package com.rickeal.liquidharness.core.design.liquid

import androidx.compose.ui.unit.IntSize
import kotlin.math.abs

/**
 * 滚动/流式生长期间玻璃背景的**冻结窗口**（W159 滚动 + W160 流式，真机 gfxinfo 驱动，
 * 判据见 [DrawBackdropFreezeTest]、实测见 `docs/handoff-20261223-wave159.md`）。
 *
 * 滚动中每帧位置变化、流式中每次换行长高都会 bump backdropStamp ⇒ 每帧全量
 * 「重录 backdrop + RenderEffect 链合成」。真机剖析：慢帧 p90≈40ms 的 UI 线程段
 * <1ms、39-44ms 全在 RenderThread（GPU 侧玻璃链）；blur（THIN 8dp）低通下窗口内
 * 错位/缩放不可辨，停止后重录一次恢复——窗口内 GPU 每帧只剩「贴缓存层」。
 *
 * **窗口取值（W160 修订）**：流式换行节奏 ≈500ms/次（真机 iv 间隔实测），窗口必须
 * 大于事件间隔才能在事件稀疏场景持续冻结——90ms 时每次换行后必然超时解冻重录
 * （复测 p90 仍 40ms 坐实），600ms 覆盖节奏 ⇒ 流式全程零重录、结束后一次。滚动中
 * 变化每帧到达，窗口只影响停止后恢复对齐的时延（平滑渐变背景下不可辨）。
 *
 * 三条不冻结：**首帧**（无旧层可贴）、**尺寸增量超容差**（键盘弹起等大幅长高必须
 * 立刻重录）、**窗口超时**（解冻重录对齐壁纸）；按压等 effects 走 `effectDirty` 不受影响。
 */
internal const val BACKDROP_FREEZE_WINDOW_MS = 600L

/**
 * 冻结可贴旧层的**尺寸增量容差**（dp）：换行一次 ≈16~24dp，键盘 ≳250dp。按「距上次
 * **录制**的累计增量」判（`layer.size` 即录制尺寸），累计超容差才重录重置基线——
 * 长回答流式的重录从「每次换行」降为「每容差一段」；容差内拉伸贴图（糊化下不可辨）。
 */
internal const val BACKDROP_FREEZE_SIZE_TOLERANCE_DP = 32f

/** 冻结判定（纯函数，JVM 真值表判据 [DrawBackdropFreezeTest]）；`freezeWindowMs <= 0` = 关闭。 */
internal fun shouldFreezeBackdropRecord(
    hasRecordedLayer: Boolean,
    sizeDeltaWithinTolerance: Boolean,
    msSinceLastLayoutChange: Long,
    freezeWindowMs: Long,
): Boolean {
    if (!hasRecordedLayer || !sizeDeltaWithinTolerance) return false
    if (freezeWindowMs <= 0L) return false
    return msSinceLastLayoutChange in 0 until freezeWindowMs
}

/** 尺寸增量是否在冻结容差内（纯函数；宽高增量都 ≤ 容差才可贴旧层拉伸）。 */
internal fun withinFreezeSizeTolerance(target: IntSize, recorded: IntSize, tolerancePx: Float): Boolean =
    abs(target.width - recorded.width) <= tolerancePx &&
        abs(target.height - recorded.height) <= tolerancePx
