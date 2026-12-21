package com.rickeal.liquidharness.core.design.liquid

import java.io.File
import kotlin.test.assertTrue
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.Test

/**
 * W132 柔光波「预算按 **inflate 后**的阴影层尺寸判」回归锚（探路件 §八·2-6）：
 *
 * v1 缺陷：[ShadowNode] 只按**节点尺寸**调 [GlassLayerBudget.allows]，节点本身在预算内、
 * 外扩（`maxR×4 + offset`，halo 半径更大后外扩随之放大）后可能超 4096 / 4M——层分配
 * 失败真机整块黑。W132 起预算判 `size + pad`（inflate 后）。
 *
 * 本件钉 [GlassLayerBudget] 的纯函数边界 + **调用点源码形态**（W134 P3-5 补：
 * 纯函数侧测不出「调用点判的是节点尺寸还是 inflate 后尺寸」—— W132 的现场变异
 * （改回节点尺寸）全模块绿即此空转；源码形态钉补位，变异改回
 * `allows(size.width, size.height)` ⇒ 本件红）。
 */
class GlassLayerBudgetInflateTest {

    @Test
    fun normalButtonInflatedStaysWithinBudget() {
        // 常规按钮 48dp@3x + REGULAR halo 8dp@3x 外扩，远在预算内（正控：判据非「永远拒绝」）。
        val pad = 8f * 3f * 4f
        assertTrue(GlassLayerBudget.allows(48f * 3f + pad, 48f * 3f + pad))
    }

    @Test
    fun longBubbleNodePassesButInflatedFails() {
        // 长气泡：节点 2200×900（1.98M px²）在 4M 内；inflate（+10dp@3x×4 = +120px）
        // 后 2320×1020 ≈ 2.37M 仍在内 —— 换更极端的 2400×1500（3.6M 在内、inflate 后超）。
        val w = 2400f
        val h = 1500f
        assertTrue(w * h <= GlassLayerBudget.MAX_AREA_PX, "节点本身在预算内（正控前提）")
        val pad = 10f * 3f * 4f
        assertTrue(
            !GlassLayerBudget.allows(w + pad, h + pad),
            "inflate 后超 4M 必须拒绝（v2 缺陷回归锚）",
        )
    }

    @Test
    fun oversizedDimensionStillRejected() {
        // 单边 4096 上限不因 inflate 判定而放宽：节点 4000px 在单边内，
        // inflate（+10dp@3x×4 = +120px）后 4120 > 4096 须拒绝。
        val pad = 10f * 3f * 4f
        assertTrue(GlassLayerBudget.allows(4000f, 100f), "节点单边 <4096 在预算内")
        assertTrue(!GlassLayerBudget.allows(4000f + pad, 100f + pad), "inflate 后单边越界须拒绝")
    }

    @Test
    fun shadowModifierBudgetJudgesInflatedSize() {
        // W134 P3-5（W132 遗留）：预算调用点必须判 **inflate 后**尺寸。
        // 旧 KDoc 声称由「GlassGlowCallSitesTest 源码形态判据」补位，但该件从未存在
        // （全仓仅此注释命中）⇒ 判据空转。本条补上真实钉子。
        val source = listOf(
            File("src/main/java/com/rickeal/liquidharness/core/design/liquid/shadow/ShadowModifier.kt"),
            File("core-design-liquid/src/main/java/com/rickeal/liquidharness/core/design/liquid/shadow/ShadowModifier.kt"),
        ).firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "ShadowModifier.kt 源码不可达——本钉子不得静默跳过")
        assertTrue(
            source!!.contains("GlassLayerBudget.allows(size.width + padX, size.height + padY)"),
            "预算必须按 inflate 后尺寸判（allows(size.width + padX, size.height + padY)）",
        )
        assertFalse(
            source.contains("allows(size.width, size.height)"),
            "v1 缺陷形态（只判节点尺寸）不得复活",
        )
    }
}
