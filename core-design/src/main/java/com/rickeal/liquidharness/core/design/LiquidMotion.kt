package com.rickeal.liquidharness.core.design

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable

/**
 * 液态弹簧规格。禁止线性 Tween —— 所有状态切换都必须有回弹。
 *
 * ## 与 Material 3 Expressive 的对齐
 *
 * M3E 的核心主张是「动效即表达」：用**弹簧**而非缓动曲线，让 UI 有物理感和个性。
 * 本文件按 M3E 的 motion scheme 调整了默认参数：
 *  - `Default`：对应 M3E `MotionScheme.expressive()` 的标准弹簧 —— 中低刚度 + 微欠阻尼，
 *    切换时有一点点过冲，是"有生命"的来源。
 *  - `Gentle`：对应 M3E 的 **spatial** 慢速档，用于大位移（页面切换 / 底部 sheet）。
 *  - `Snappy`：对应 M3E 的 **effects** 快速档，用于微小的即时反馈（按压 / 选中）。
 *
 * 依赖层面：BOM 2026.02.00 锁 material3 = 1.4.0，M3E 已在该版本稳定，
 * 因此**无需升级依赖**（升级会违反 libs.versions.toml 的版本锁定铁律）。
 * 这里用纯 Compose 的 spring() 复刻 M3E 的手感，避免依赖 alpha API。
 */
@Immutable
data class LiquidMotionSpec(
    val stiffness: Float = Spring.StiffnessMediumLow,
    val dampingRatio: Float = 0.82f,
    val pressScale: Float = 0.965f,
    val hoverScale: Float = 1.02f,
    val enterDurationMillis: Int = 420,
    val exitDurationMillis: Int = 240,
)

object LiquidMotion {
    val Default = LiquidMotionSpec()

    /**
     * `reduceMotion` 专用：**近瞬时到位**（≈30ms），语义是**去掉动画**而不是放慢动画。
     *
     * 判据与踩过的坑：`LiquidAgentTheme` 曾把 `reduceMotion = true` 映射到一个
     * `StiffnessVeryLow` 档（= 50，而 `Default` 是 400）⇒ 用户打开「减少动效」后所有读
     * `LocalLiquidMotion` 的路径（GlassSurface 按压、LiquidDialog 进场、GlassSegmented
     * 选中缩放、GlassTextField 聚焦、OverlayBackdropBlur）**慢了 8 倍**。
     * 本仓早有正确写法的先例：`OverlayBackdropBlur.kt` 在 reduceMotion 下直接
     * `snapTo(target)`、`LiquidAgentApp` 用 `tween(if (reduceMotion) 0 else ...)`。
     *
     * 取 `stiffness = 1e5f` + `DampingRatioNoBouncy`（临界阻尼）：ω ≈ 316 rad/s，
     * 感知收敛 ≈1~2 帧（≈30ms），既不会出现"跳变"的观感断裂，也不会被用户感知为动画。
     * **不要**调低这个刚度去"柔化"reduceMotion —— 那等于把语义再改回"放慢"。
     */
    val Instant = LiquidMotionSpec(
        stiffness = 100_000f,
        dampingRatio = Spring.DampingRatioNoBouncy,
    )

    /** M3E effects 档：小反馈用，快而弹。 */
    val Snappy = LiquidMotionSpec(stiffness = Spring.StiffnessMedium, dampingRatio = 0.68f)

    /**
     * 页签"点击切换"的胶囊滑动规格（[LiquidBottomTabs] 指示胶囊 / [GlassSegmented]）。
     *
     * **2026-09-24 真机修正（Wave 6，对齐上游）**：此前为"看得见的液态滑动"取
     * `stiffness=400 / ζ=0.8`（慢 + 略欠阻尼），真机录屏实证两个病理：
     *  1. **不跟手** —— 慢弹簧让胶囊滞后选中态一整拍（录屏 4.893s 帧：选中"设置"、
     *     胶囊还停在"记忆"）；
     *  2. **漂移越界** —— ζ=0.8 的过冲在快速连点（方向反复反转）下被放大，胶囊
     *     冲出玻璃条两端边界（录屏 6.060s / 6.193s 帧）。
     *
     * 上游 Kyant0 `DampedDragAnimation` 的 `valueAnimationSpec` 是
     * `spring(dampingRatio = 1f, stiffness = 1000f)`：临界阻尼、无过冲、感知收敛
     * ≈120ms——"液态感"来自**速度各向异性拉伸与按压缩放**（那两处上游与我们一致），
     * 而不是慢弹簧。本规格与其完全对齐；胶囊先于 ~300ms 的 NavHost 内容过渡到位，
     * 指示器快于内容层是正确的次序（点哪儿、哪儿先亮）。
     */
    val TabSwitch = LiquidMotionSpec(
        stiffness = 1000f,
        dampingRatio = Spring.DampingRatioNoBouncy,
    )

    /**
     * 页签("**慢速**换页")的胶囊滑动规格 —— W130 新设，仅 [LiquidTabDragHost] 的
     * 页切换同步路径（`TabSelectionSyncEffects`）使用，与 [TabSwitch] **并存而非替换**
     * （[GlassSegmented] 等页内控件保持快档，避免连坐）。
     *
     * **2026-12-16 W130 对 Wave 6 决议的反转（留证）**：[TabSwitch] 的临界 1000f
     * （≈120ms 收敛）是 2026-09-24 真机修正的产物 —— 当时页转场 260ms，「胶囊先于
     * 内容到位、指示器快于内容层」是对的次序。W130 把 NavHost 页转场放慢到 1:1
     * 整页平移 400ms（[AppNavigation]），慢胶囊（≈320ms 收敛）与慢页同窗滑行成为
     * 新的正确次序 —— 移动的玻璃窗采样「壁纸 + accent 回显」，折射/回显位移终于
     * 有时间被看见。两条 Wave 6 病理的**不复发条件**：
     *  1. **漂移越界** —— 本规格临界阻尼（再慢也无过冲），且 [LiquidTabLayers] 的
     *     `renderValue.coerceIn(0, tabsCount-1)` 防御层仍在；
     *  2. **不跟手** —— 该病理只适用于跟手场景（拖动路径走 [DampedDragAnimation]
     *     的临界快弹簧、松手默认快档不变）；本路径是离散换页，无跟手语义。
     * 详见仓外探路件 `_w130-page-slide-probe/W130-平移翻页与慢速Tab玻璃滑动_探路件.md`
     * §三·2 / §四 R2。改回 TabSwitch 或换欠阻尼 ⇒ 视觉慢扫被过冲毁掉，且断绝
     * 与慢页的同窗节奏 —— 判据（LiquidMotionTabGlideTest）钉死临界阻尼 + 慢档域。
     */
    val TabGlide = LiquidMotionSpec(
        stiffness = 150f,
        dampingRatio = Spring.DampingRatioNoBouncy,
    )

    fun floatSpring(spec: LiquidMotionSpec = Default): SpringSpec<Float> = spring(
        dampingRatio = spec.dampingRatio,
        stiffness = spec.stiffness,
    )
}
