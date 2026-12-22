package com.rickeal.liquidharness.core.design.liquid

/**
 * 滚动/位移期间玻璃背景的**冻结窗口**（W159，真机 gfxinfo 驱动，判据见
 * [DrawBackdropFreezeTest]、实测见 `docs/handoff-20261223-wave159.md`）。
 *
 * 滚动中每帧位置变化 ⇒ `onGloballyPositioned` bump backdropStamp ⇒ 每帧全量
 * 「重录 backdrop + RenderEffect 链合成」。真机逐帧剖析：慢帧 p90≈40ms 的 UI 线程段
 * 合计 <1ms，39-44ms 全在 RenderThread（GPU 侧玻璃链）；「通透」档对照 p90 29ms
 * 坐实 blur 半径-成本关系。而 blur（THIN 档 8dp）是低通滤波：滚动中玻璃透出的
 * 壁纸错位在糊化下不可辨，**停止 90ms 后重录一次即恢复**——滚动期间 GPU 每帧
 * 只剩「贴缓存层」。
 *
 * 三条不冻结：**首帧**（无旧层可贴）、**尺寸变化**（贴错尺寸旧层会拉伸错位，
 * 键盘弹起/气泡长高必须立刻重录）、**窗口超时**（解冻重录对齐壁纸）。
 * 按压等 effects 链变化走 `effectDirty`，不受本窗口影响。
 */
internal const val BACKDROP_FREEZE_WINDOW_MS = 90L

/**
 * 滚动冻结判定（纯函数，JVM 真值表判据 [DrawBackdropFreezeTest]）。
 * `freezeWindowMs <= 0` = 永不冻结（开关关闭语义）。
 */
internal fun shouldFreezeBackdropRecord(
    hasRecordedLayer: Boolean,
    sizeUnchanged: Boolean,
    msSinceLastMove: Long,
    freezeWindowMs: Long,
): Boolean {
    if (!hasRecordedLayer || !sizeUnchanged) return false
    if (freezeWindowMs <= 0L) return false
    return msSinceLastMove in 0 until freezeWindowMs
}
