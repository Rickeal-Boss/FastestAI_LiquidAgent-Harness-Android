package com.rickeal.liquidharness.core.design

import com.rickeal.liquidharness.core.design.popup.LiquidPopupProgress
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.Test

/**
 * W134/C1 触发钮动效（`liquidTriggerFx`）的判据 —— 纯函数 + 源码形态两族。
 *
 * 各自的必红变异：
 *  - [triggerHaloAlpha] 改峰位 / 峰值（如改写 4·p·(1−p) 为 p）⇒ 端点/峰值/单峰用例 RED；
 *  - [TriggerFxSpec.spec] 改回快档（stiffness 越界）或欠阻尼 ⇒ spec 用例 RED；
 *  - `liquidTriggerFx` 删 graphicsLayer 绑定 / 删 drawWithContent 高光 / 删 reduceMotion
 *    分支 ⇒ 形态用例 RED；
 *  - LiquidPopup 的入场位移（W134/C2）删 translationY 绑定 ⇒ 形态用例 RED。
 *
 * 判别力边界（如实声明）：文本形态抓不到「等价重排」（如把高光挪到别的修饰符）；
 * 语义面由 code review 与真机判据兜底（真机归主批）。
 */
class GlassTriggerFxTest {

    /** Gradle 单测工作目录 = 模块目录；IDE 里可能是仓库根 —— 两个候选都试。 */
    private fun readSource(relative: String): String {
        val candidates = listOf(File(relative), File("core-design/$relative"))
        val source = candidates.firstOrNull { it.isFile }?.readText()
        assertNotNull(
            source,
            "$relative 源码不可达（已试 ${candidates.joinToString { it.path }}）——" +
                "本钉子必须能读到源码，不得静默跳过",
        )
        return source!!
    }

    // ---- 纯函数：高光曲线 ----

    @Test
    fun haloAlphaEndpointsAndPeakArePinned() {
        assertEquals(0f, triggerHaloAlpha(0f), "p=0 时高光必须为 0（入场前无高光）")
        assertEquals(0f, triggerHaloAlpha(1f), "p=1 时高光必须为 0（扫过完成归零）")
        assertEquals(
            TriggerFxSpec.HALO_PEAK,
            triggerHaloAlpha(0.5f),
            "p=0.5 必须是峰值（两端正零、单峰）",
        )
        // 偏峰验证：0.25 与 0.75 对称同值（单峰对称曲线的必要性质）。
        assertEquals(
            triggerHaloAlpha(0.25f),
            triggerHaloAlpha(0.75f),
            "单峰对称：p=0.25 与 0.75 同值",
        )
    }

    @Test
    fun haloAlphaIsClampedAndSinglePeaked() {
        assertTrue(triggerHaloAlpha(-0.5f) == 0f, "负进度夹到 0")
        assertTrue(triggerHaloAlpha(1.5f) == 0f, "超界进度夹到 1 后归零")
        // 全程采样：单调升到 0.5 后单调降（单峰，无第二峰）。
        val samples = (0..20).map { triggerHaloAlpha(it / 20f) }
        val peakIdx = samples.indices.maxBy { samples[it] }
        assertEquals(10, peakIdx, "峰必须出现在中点索引 10（p=0.5）")
        for (i in 0 until peakIdx) {
            assertTrue(samples[i] <= samples[i + 1], "上升段必须单调不减（i=$i）")
        }
        for (i in peakIdx until samples.lastIndex) {
            assertTrue(samples[i] >= samples[i + 1], "下降段必须单调不增（i=$i）")
        }
    }

    // ---- 纯函数：弹簧规格 ----

    @Test
    fun triggerSpecIsCriticallyDampedWithinStiffnessBand() {
        val spec = TriggerFxSpec.spec()
        assertEquals(
            1f,
            spec.dampingRatio,
            "必须临界阻尼（DampingRatioNoBouncy）—— 过冲会让锚点产生视觉抖动",
        )
        assertTrue(
            spec.stiffness in 150f..350f,
            "刚度须在慢档域 [150,350]（实际 ${spec.stiffness}），防退化成快档",
        )
    }

    // ---- 源码形态：liquidTriggerFx 绑定 ----

    @Test
    fun liquidTriggerFxBindsGraphicsLayerHaloAndReduceMotion() {
        val source = readSource("src/main/java/com/rickeal/liquidharness/core/design/GlassTriggerFx.kt")
        assertTrue(
            source.contains("fun Modifier.liquidTriggerFx(active: Boolean): Modifier"),
            "公开修饰符签名必须存在（调用点钉子的前提）",
        )
        val modifierBody = source.substringAfter("fun Modifier.liquidTriggerFx(active: Boolean): Modifier")
        assertTrue(
            modifierBody.contains("scaleX = 1f + TriggerFxSpec.SCALE_DELTA * progress") &&
                modifierBody.contains("scaleY = 1f + TriggerFxSpec.SCALE_DELTA * progress"),
            "graphicsLayer 必须把 scaleX/scaleY 绑定到 active 进度（删绑定 ⇒ 必红）",
        )
        assertTrue(
            modifierBody.contains("translationY = TriggerFxSpec.DRIFT_DP.toPx() * progress"),
            "位移轴必须绑定 progress",
        )
        assertTrue(
            modifierBody.contains("onDrawWithContent") &&
                modifierBody.indexOf("Brush.verticalGradient") < modifierBody.indexOf("onDrawWithContent") &&
                modifierBody.contains("drawRect(brush = halo, alpha = alpha)"),
            "高光 Brush 必须在 drawWithCache 预建、onDrawWithContent 中以 alpha 套印（删缓存或挪进 draw 块 ⇒ 必红）",
        )
        assertTrue(
            modifierBody.contains("snap()"),
            "reduceMotion 必须走 snap 直达（无障碍纪律）",
        )
    }

    @Test
    fun chatTopBarOverflowTriggerWearsTheFx() {
        // 调用点钉子（同 GlassTintCallSitesTest 读跨模块源码的约定）。
        val candidates = listOf(
            File("../feature-chat/src/main/java/com/rickeal/liquidharness/feature/chat/ChatTopBar.kt"),
            File("feature-chat/src/main/java/com/rickeal/liquidharness/feature/chat/ChatTopBar.kt"),
        )
        val source = candidates.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "ChatTopBar 源码不可达——本钉子不得静默跳过")
        assertTrue(
            source.contains(".liquidTriggerFx(active = expanded)"),
            "顶栏 ⋮ 触发钮必须施加 liquidTriggerFx（active 绑定 expanded）",
        )
    }

    // ---- 源码形态：C2 入场位移 ----

    @Test
    fun popupPanelHasEntryTranslationAxis() {
        val source = readSource("src/main/java/com/rickeal/liquidharness/core/design/popup/LiquidPopup.kt")
        val entryTranslationY = source.indexOf("fun entryTranslationY(")
        assertTrue(entryTranslationY > 0, "entryTranslationY 纯函数必须存在")
        // 纯函数钉端点语义：scale=1 → 0；scale=SCALE_FLOOR → driftPx 全量。
        assertEquals(
            0f,
            LiquidPopupProgress.entryTranslationY(1f, 24f),
            "scale=1（展开完成）位移必须归 0",
        )
        assertEquals(
            24f,
            LiquidPopupProgress.entryTranslationY(LiquidPopupProgress.SCALE_FLOOR, 24f),
            "scale=SCALE_FLOOR（起跳下限）必须吃满位移量",
        )
        val panelLayer = source.indexOf("translationY = LiquidPopupProgress.entryTranslationY")
        assertTrue(
            panelLayer > entryTranslationY,
            "面板 graphicsLayer 必须调用 entryTranslationY（删位移轴 ⇒ 必红）",
        )
    }
}
