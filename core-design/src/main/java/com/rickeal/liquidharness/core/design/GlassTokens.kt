package com.rickeal.liquidharness.core.design

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 设计令牌。所有尺寸/圆角/描边都从这里取，禁止在 UI 里写魔法数字。
 */
@Immutable
data class GlassTokens(
    // ---- 圆角（连续曲率阶梯；W79 各档约 −15% 收敛，radiusFull 不动）----
    val radiusXs: Dp = 7.dp,
    val radiusSm: Dp = 12.dp,
    /** W125 UI 波观感微调：原值 16.dp → 20.dp（非胶囊面板档；radiusFull / radiusXs / Sm 不动）。 */
    val radiusMd: Dp = 20.dp,
    /** W125 UI 波观感微调：原值 24.dp → 28.dp（胶囊圆角 = 宽/2 已几何上限，radiusFull 不动）。 */
    val radiusLg: Dp = 28.dp,
    val radiusXl: Dp = 30.dp,
    val radiusFull: Dp = 999.dp,
    // ---- 描边 / 高光 ----
    val highlightStrokeWidth: Dp = 1.5.dp,
    /**
     * 方向性边缘光的光源方位角（度，屏幕坐标系：0° = 正右，90° = 正下，顺时针）。
     * 45° 表示光从左上方射入 —— 玻璃的左上边缘最亮，右下边缘最暗。
     */
    val specularAngle: Float = 45f,
    // ---- 模糊 / 折射 ----
    /** 真实背景模糊的兜底半径（玻璃节点用材质自带的 blurRadius） */
    val blurRadius: Dp = 28.dp,
    // ---- 阴影 ----
    val shadowElevation: Dp = 8.dp,
    // ---- 间距 ----
    val gapSm: Dp = 8.dp,
    val gapMd: Dp = 12.dp,
    /**
     * 卡片↔卡片之间的列表间距（W79）。
     *
     * 刻意**不复用 [gapSm]**：`gapSm`（8dp）34 个消费点里 31 个是**卡内** `Spacer` /
     * `padding`，改它的值会把卡内行距一起放大（与「只放大卡片间距」的需求直接相反）。
     */
    val cardGap: Dp = 14.dp,
    // ---- 控件尺寸 ----
    val minTouchTarget: Dp = 48.dp,
    val topBarHeight: Dp = 56.dp,
    val bottomBarHeight: Dp = 56.dp,
    val fabSize: Dp = 56.dp,
)

object GlassDefaults {
    val Tokens = GlassTokens()

    /**
     * 大圆角（= `GlassTokens.radiusLg`）—— **getter 派生，非独立字面量**（W81 审查 G-6）。
     *
     * 历史：此前这里是独立的 `24.dp` 字面量，与 [GlassTokens.radiusLg] 构成「改一处
     * 必须同改另一处」的人肉双源（W79 同步 28 → 24 就是这样两处手工对齐的）。现改为
     * 派生：数值不变，但从此只有 radiusLg 一个事实源，同屏两种曲率的回归路径被消除。
     */
    val RadiusLg: Dp get() = Tokens.radiusLg
    val ContentPadding = 16.dp
}
