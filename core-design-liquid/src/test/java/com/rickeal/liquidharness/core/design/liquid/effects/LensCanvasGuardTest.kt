package com.rickeal.liquidharness.core.design.liquid.effects

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * W41（W24-01）：折射着色器的零尺寸守卫。
 *
 * `expandVertically` 首帧会给出 0 高度；若把 `Size(0,0)` 送进 AGSL 的 `normalize`，
 * 得到 NaN 采样坐标 ⇒ 展开区域可能整块黑/花屏。
 *
 * W73（W50 裁决条件第二项）：协作用例**升级为行为级** —— 旧形态
 * `guardCallSitePrecedesRefractionShader` 用 `indexOf` 读源码文本 + `java.io.File`
 * 相对路径，W43 复核实证两类缺陷：①「`return` 换成日志 / 改正向 `if (safe) { … }`」
 * 后文本与顺序仍可满足而语义已失效；② 相对路径依赖 Gradle 测试工作目录，跨 runner
 * flaky。本版改为：数值样本直接驱动**生产单点决策** [lensApplyPlan]（它同时合并了
 * W41 的参数守卫与画布守卫），采样集覆盖台账点名的 `Size(0,0)` / `Size(w,1)` 两形态
 * 以及 NaN / ±∞ / 负值。每条判据都有独立必红变异（见各用例 KDoc 与
 * `evidence/raw/w73/mutation_*`）。
 */
class LensCanvasGuardTest {

    // ── 行为级判据 1：不安全画布（零尺寸 / 非有限）必须被拒绝 ─────────────────

    @Test
    fun zeroAndNonFiniteSizesAreRejected() {
        // Size(0,0) 与单边 0：minDimension = 0
        assertFalse(lensApplyPlan(16f, 24f, 0f), "零高度首帧必须退化成纯模糊")
        // 负尺寸：minDimension < 0
        assertFalse(lensApplyPlan(16f, 24f, -1f), "负尺寸不是有效画布")
        // NaN：minDimension = NaN（长度比较恒 false，必须由 isFinite 拒）
        assertFalse(lensApplyPlan(16f, 24f, Float.NaN), "NaN 不得进 shader uniform")
        // ±∞：minDimension = ∞（∞ > 0 恒 true，只能由 isFinite 拒）
        assertFalse(lensApplyPlan(16f, 24f, Float.POSITIVE_INFINITY), "∞ 不得进 shader uniform")
        assertFalse(lensApplyPlan(16f, 24f, Float.NEGATIVE_INFINITY))
    }

    // ── 行为级判据 2：合法画布不得被过宽拒绝（含台账 Size(w,1) 样本） ─────────

    @Test
    fun finitePositiveSizeIsAccepted() {
        assertTrue(lensApplyPlan(16f, 24f, 1f), "1px 是有效画布（Size(w,1)），守卫不得过宽")
        assertTrue(lensApplyPlan(16f, 24f, 200f))
    }

    // ── 行为级判据 3：参数守卫（W41 合并进单点决策的另一半）──────────────────

    @Test
    fun nonPositiveRefractionParamsAreRejected() {
        assertFalse(lensApplyPlan(0f, 24f, 200f), "refractionHeight = 0 无从折射")
        assertFalse(lensApplyPlan(-1f, 24f, 200f))
        assertFalse(lensApplyPlan(16f, 0f, 200f), "refractionAmount = 0 无从折射")
        assertFalse(lensApplyPlan(16f, -1f, 200f))
        // W74（外审 P2-5 采样缺口）：参数自身为 NaN 时 `NaN > 0f == false` 必须走安全侧，
        // 不能只测 minDimension 的 NaN。仍属同一 @Test，计数不变。
        assertFalse(lensApplyPlan(Float.NaN, 24f, 200f), "refractionHeight = NaN 必须被拒")
        assertFalse(lensApplyPlan(16f, Float.NaN, 200f), "refractionAmount = NaN 必须被拒")
    }

    /**
     * 调用点钉子（与 G22/G23 同类的**源码形态**判据，不是行为判据）：
     * [lensApplyPlan] 的判定必须发生在 `obtainRuntimeShader`（AGSL 构造）**之前** ——
     * 删掉消费行、或把消费挪到 shader 构造之后 ⇒ 本条 RED。
     *
     * 判别力边界（如实声明）：文本形态抓不到「消费了但漏写 `return`」这种语义无效化
     * —— 该形态由单点决策结构（`lensApplyPlan` 是唯一守卫实现）+ code review 兜底；
     * 行为面由本类前三条用例 + W69/W70/W72 真机判据级证据共同背书。
     *
     * 路径解析：Gradle 单测的工作目录是模块目录（`core-design/`），IDE 里可能是仓库根
     * —— 两个候选都试，避免 W43 指出的单一路径 flaky。
     */
    @Test
    fun lensConsumesPlanBeforeShaderConstruction() {
        val rel = "src/main/java/com/rickeal/liquidharness/core/design/liquid/effects/Lens.kt"
        // W87 结构专波（C1）：本测试随 Lens.kt 迁入 :core-design-liquid，
        // 仓库根候选从 core-design/ 改为 core-design-liquid/。
        val candidates = listOf(File(rel), File("core-design-liquid/$rel"))
        val source = candidates.firstOrNull { it.isFile }?.readText()
        assertNotNull(
            source,
            "Lens.kt 源码不可达（已试 ${candidates.joinToString { it.path }}）——" +
                "本钉子必须能读到源码，不得静默跳过"
        )
        val plan = source.indexOf("if (!lensApplyPlan(refractionHeight, refractionAmount, size.minDimension)) return")
        val shader = source.indexOf("obtainRuntimeShader(")
        assertTrue(plan >= 0, "Lens.kt 必须消费 lensApplyPlan；删消费行 ⇒ 本条必红")
        assertTrue(shader >= 0, "锚点自检：shader 构造点必须存在，否则本用例失去判别力")
        assertTrue(plan < shader, "单点决策必须在 shader 构造之前，否则 NaN 已进 AGSL")
        val apiSkip = source.indexOf("refractionSkippedLogged.compareAndSet(false, true)")
        val apiLog = source.indexOf("lens: refraction skipped - device API")
        assertTrue(apiSkip >= 0 && apiSkip > source.indexOf("if (!isRuntimeShaderSupported())") && apiSkip < apiLog, "API<33 降级日志必须在一次性 compareAndSet 门内（防逐帧刷屏）")
        val shapeSkip = source.indexOf("shapeSkipLogged.compareAndSet(false, true)")
        val shapeLog = source.indexOf("lens: refraction skipped - shape=")
        assertTrue(shapeSkip > 0 && shapeSkip < shapeLog, "非圆角 shape 降级日志必须同样有一次性门")
        assertFalse(source.contains("topStart to topEnd"), "圆角映射不得再分配 Pair（用普通 val）")
    }
}
