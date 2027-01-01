package com.rickeal.liquidharness.core.design.liquid

import androidx.compose.ui.unit.IntSize
import kotlin.math.abs

/**
 * 滚动/流式生长期间玻璃背景的**冻结窗口**（W159/W160 真机 gfxinfo 驱动；判据 [DrawBackdropFreezeTest]，
 * 实测 `docs/handoff-20261223-wave160.md`）。滚动每帧位移、流式换行长高 bump stamp ⇒ 每帧全量重录+合成；
 * blur（THIN 8dp）低通下错位/缩放不可辨。窗口 600ms > 换行节奏 ≈500ms；容差 32dp 覆盖单次换行而排除
 * 键盘（≳250dp）：**容差段内零重录、超容差有界周期重录，结束后一次重录**。三条不冻结：首帧 / 超容差 /
 * 超窗；按压等 effects 走 `effectDirty` 不受冻结影响。
 */
internal const val BACKDROP_FREEZE_WINDOW_MS = 600L
/** 尺寸增量容差（dp）：按距上次**录制**的累计增量判（`layer.size`），超容差才重录重置基线。 */
internal const val BACKDROP_FREEZE_SIZE_TOLERANCE_DP = 32f
/** 冻结判定（纯函数，JVM 真值表判据 [DrawBackdropFreezeTest]）；`freezeWindowMs <= 0` = 关闭；`freezeEnabled = false` = 逐节点短路（W219：任意其余输入恒不冻）。 */
internal fun shouldFreezeBackdropRecord(
    freezeEnabled: Boolean = true,
    hasRecordedLayer: Boolean,
    sizeDeltaWithinTolerance: Boolean,
    msSinceLastLayoutChange: Long,
    freezeWindowMs: Long,
): Boolean {
    if (!freezeEnabled) return false
    if (!hasRecordedLayer || !sizeDeltaWithinTolerance) return false
    if (freezeWindowMs <= 0L) return false
    return msSinceLastLayoutChange in 0 until freezeWindowMs
}
/** 尺寸增量是否在冻结容差内（纯函数；宽高增量都 ≤ 容差才可贴旧层拉伸）。 */
internal fun withinFreezeSizeTolerance(target: IntSize, recorded: IntSize, tolerancePx: Float): Boolean =
    abs(target.width - recorded.width) <= tolerancePx &&
        abs(target.height - recorded.height) <= tolerancePx
/** 冻结窗内合成门：空层必合成；`effectDirty`（按压等 observed 变化）绕过冻结，只有纯布局驱动才被拦。 */
internal fun shouldResynthesizeEffect(
    outBlank: Boolean, effectDirty: Boolean, frozen: Boolean, needsResynthesize: Boolean,
): Boolean = outBlank || ((effectDirty || !frozen) && needsResynthesize)
/** W165：冻结帧重合成时源层未重录（仍是旧尺寸）⇒ 须按 target/源层 左上轴拉伸铺满，否则新长出的带没有 backdrop。 */
internal fun shouldStretchFrozenSource(frozen: Boolean, source: IntSize, target: IntSize): Boolean =
    frozen && source != target && source.width > 0 && source.height > 0
