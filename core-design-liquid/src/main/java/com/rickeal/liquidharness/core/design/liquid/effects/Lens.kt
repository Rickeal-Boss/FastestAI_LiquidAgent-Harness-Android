package com.rickeal.liquidharness.core.design.liquid.effects

import androidx.compose.ui.unit.LayoutDirection
import com.rickeal.liquidharness.core.design.liquid.BackdropEffectScope
import com.rickeal.liquidharness.core.design.liquid.RoundedRectRefractionShader
import com.rickeal.liquidharness.core.design.liquid.RoundedRectRefractionWithDispersionShader
import com.rickeal.liquidharness.core.design.liquid.internal.applyRuntimeShader
import com.rickeal.liquidharness.core.design.liquid.platform.isRuntimeShaderSupported
import java.util.concurrent.atomic.AtomicBoolean

/**
 * W41（W24-01）：折射着色器的 `normalize(size)` 在零尺寸/NaN 画布上会产出 NaN。
 * 展开动画首帧与 `Size(0,0)` 都走这里 ⇒ 退化成纯模糊是正确行为，而不是把 NaN 写进
 * AGSL uniform。抽成纯函数是为了让 JVM 单测能直接钉住「零尺寸必须被拒」。
 */
internal fun lensCanvasIsSafe(minDimension: Float): Boolean =
    minDimension.isFinite() && minDimension > 0f

/**
 * W73（W24-01 协作用例行为级升级）：折射路径的**单点决策** —— 参数与画布尺寸是否允许
 * 进入 AGSL 折射。W41 的两条前置守卫合并到这里，成为唯一判定实现：
 * 协作用例直接以数值样本驱动本函数（`Size(0,0)` / `Size(w,1)` / NaN / ±∞ / 负值），
 * 不再读源码文本 —— 旧形态 `guardCallSitePrecedesRefractionShader` 的 `indexOf` 匹配
 * 可被「`return` 换日志 / 改正向 `if`」绕过，且 `java.io.File` 依赖 Gradle 测试工作
 * 目录（跨 runner flaky），W43 已判其判别力有限。
 *
 * 调用点顺序由 [lens] 的结构保证：本函数为 false 时在 `obtainRuntimeShader` **之前**
 * return（NaN/零尺寸不进 AGSL `normalize`）；真机四态由 W69/W70/W72 判据级证据背书。
 */
internal fun lensApplyPlan(
    refractionHeight: Float,
    refractionAmount: Float,
    minDimension: Float,
): Boolean =
    refractionHeight > 0f && refractionAmount > 0f && lensCanvasIsSafe(minDimension)

/**
 * 液态玻璃的**折射（lens）**效果 —— 让"毛玻璃"变成"液态玻璃"的核心。
 *
 * 与 [blur] 的区别：
 *  - `blur` 只是把背景**糊掉**，是"磨砂玻璃"；
 *  - `lens` 按圆角矩形的 SDF 高度场**弯折**背景采样坐标，
 *    边缘形成厚度渐变的弯折带 —— 这才是 iOS 26 Liquid Glass 那种"果冻/水滴"观感。
 *
 * @param refractionHeight 折射带的像素高度（从边缘向内算）。典型 8~24 dp。
 * @param refractionAmount 折射强度（像素位移量）。典型 16~32 dp。越大越"鼓"。
 * @param depthEffect 是否叠加"向外凸"的深度感（沿中心方向的额外弯折）。
 * @param chromaticAberration 是否开启**色散**（RGB 分离 → 边缘彩虹色带）。
 *   这是"看起来真的像玻璃"的最强视觉信号，但开销约为纯折射的 7 倍（7 次采样）。
 *   建议只在大面积容器（Dialog / 卡片）开启，列表 item / Chip 关闭。
 *
 * 端口自 Kyant0 backdrop 库（Apache-2.0）。
 */
fun BackdropEffectScope.lens(
    refractionHeight: Float,
    refractionAmount: Float,
    depthEffect: Boolean = false,
    chromaticAberration: Boolean = false
) {
    if (!isRuntimeShaderSupported()) {
        // 复审成因 1（2026-09-26）：这是折射"消失"的最高频路径 —— API 31/32 设备
        // （Android 12/12L）无 AGSL，模糊正常、折射静默降级，此前连一行日志都没有。
        // 降级本身正确（低版本没得选），但必须留痕：后人真机排查"卡片怎么没折射"
        // 时，第一件事就该看这条日志，而不是从参数开始猜。
        if (refractionSkippedLogged.compareAndSet(false, true)) {
            android.util.Log.d(
                TAG,
                "lens: refraction skipped - device API ${android.os.Build.VERSION.SDK_INT} has no AGSL " +
                    "RuntimeShader (needs API 33+ / Android 13), degraded to blur-only. " +
                    "Not a parameter problem: refraction band / tint / intensity cannot bring it back."
            )
        }
        return
    }
    // W41（W24-01）：展开首帧 / 零尺寸画布不得进 AGSL normalize。
    // W73：参数与画布两条守卫收敛为单点决策 [lensApplyPlan]（行为级协作用例直接驱动它）。
    if (!lensApplyPlan(refractionHeight, refractionAmount, size.minDimension)) return

    if (padding > 0f) {
        padding = (padding - refractionHeight).coerceAtLeast(0f)
    }

    val cornerRadii = cornerRadii ?: return
    val shader =
        if (!chromaticAberration) {
            obtainRuntimeShader(
                "Refraction",
                RoundedRectRefractionShader
            )
        } else {
            obtainRuntimeShader(
                "RefractionWithDispersion",
                RoundedRectRefractionWithDispersionShader
            )
        }
    shader.apply {
        setFloatUniform("size", size.width, size.height)
        setFloatUniform("offset", -padding, -padding)
        setFloatUniform("cornerRadii", cornerRadii)
        setFloatUniform("refractionHeight", refractionHeight)
        setFloatUniform("refractionAmount", -refractionAmount)
        setFloatUniform("depthEffect", if (depthEffect) 1f else 0f)
        if (chromaticAberration) {
            setFloatUniform("chromaticAberration", 1f)
        }
    }
    renderEffect = renderEffect.applyRuntimeShader(shader, "content")
    // W75：成功路径一次性探针（不打参数/端点/凭据），只证明 AGSL 路径被行使。
    if (refractionActiveLogged.compareAndSet(false, true)) {
        android.util.Log.d(TAG, "lens refraction active: AGSL shader compiled and applied on API ${android.os.Build.VERSION.SDK_INT}")
    }
}

/**
 * 从当前 shape 提取四角半径（FloatArray: topLeft / topRight / bottomRight / bottomLeft）。
 *
 * 只支持 `AbsoluteRoundedCornerShape` 与 `CornerBasedShape`（Compose foundation 自带），
 * 返回 null 表示该形状不是圆角矩形 —— 此时 [lens] 直接跳过（不崩，退化为纯模糊）。
 *
 * 注：Kyant0 原版还支持 `com.kyant.shapes.RoundedRectangularShape`（第三方形状库），
 * 本项目按「禁止新增依赖」铁律不支持它。
 */
private val BackdropEffectScope.cornerRadii: FloatArray?
    get() = when (val shape = shape) {
        // 胶囊（Capsule）不是 CornerBasedShape，必须单独分支。
        // 少了这一支，所有胶囊控件的 lens 会静默跳过 —— 玻璃退回纯模糊，没有任何报错。
        com.rickeal.liquidharness.core.design.liquid.shapes.Capsule -> {
            val radius = com.rickeal.liquidharness.core.design.liquid.shapes.capsuleRadius(size)
            floatArrayOf(radius, radius, radius, radius)
        }

        is androidx.compose.foundation.shape.AbsoluteRoundedCornerShape -> {
            val size = size
            val maxRadius = size.minDimension / 2f
            val topLeft = shape.topStart.toPx(size, this)
            val topRight = shape.topEnd.toPx(size, this)
            val bottomRight = shape.bottomEnd.toPx(size, this)
            val bottomLeft = shape.bottomStart.toPx(size, this)
            floatArrayOf(
                topLeft.coerceAtMost(maxRadius),
                topRight.coerceAtMost(maxRadius),
                bottomRight.coerceAtMost(maxRadius),
                bottomLeft.coerceAtMost(maxRadius)
            )
        }

        is androidx.compose.foundation.shape.CornerBasedShape -> {
            val size = size
            val maxRadius = size.minDimension / 2f
            val isLtr = layoutDirection == LayoutDirection.Ltr
            // CornerBasedShape 内部字段是 topStart/topEnd/bottomStart/bottomEnd，
            // 但公开属性只有 topStart 等，AabsoluteRounded 才有 topLeft。
            // 这里用 topStart/topEnd/bottomStart/bottomEnd 做 RTL 映射。
            val topStart = shape.topStart.toPx(size, this)
            val topEnd = shape.topEnd.toPx(size, this)
            val bottomEnd = shape.bottomEnd.toPx(size, this)
            val bottomStart = shape.bottomStart.toPx(size, this)
            val topLeft = if (isLtr) topStart else topEnd
            val topRight = if (isLtr) topEnd else topStart
            val bottomLeft = if (isLtr) bottomStart else bottomEnd
            val bottomRight = if (isLtr) bottomEnd else bottomStart
            floatArrayOf(
                topLeft.coerceAtMost(maxRadius),
                topRight.coerceAtMost(maxRadius),
                bottomRight.coerceAtMost(maxRadius),
                bottomLeft.coerceAtMost(maxRadius)
            )
        }

        else -> {
            // 非圆角 shape 拿不到半径属合法降级；每进程只打一次 Log.d 留痕（proguard 无 Log.d 剥离规则，勿逐效果刷屏）。
            if (shapeSkipLogged.compareAndSet(false, true)) {
                android.util.Log.d(
                    TAG,
                    "lens: refraction skipped - shape=${shape::class.java.simpleName} is neither " +
                        "CornerBasedShape nor Capsule, so no corner radii; degraded to blur-only. " +
                        "To enable refraction for a custom Shape, add a branch in Lens.kt cornerRadii."
                )
            }
            null
        }
    }

/**
 * W75（W24-01 触发信号③）：成功路径一次性日志。现役只有降级路径打日志 ⇒
 * 「无降级」无法区分「shader 跑了」与「lens 未调用」（判据空转）。本探针在
 * shader 应用后打**一次**（AtomicBoolean 防逐帧刷屏），空命中 ⇒ RED。
 */
private val refractionActiveLogged = AtomicBoolean(false)
private val refractionSkippedLogged = AtomicBoolean(false)
private val shapeSkipLogged = AtomicBoolean(false)

/** 液态玻璃的诊断日志 tag。Log.d 在 release 不被 R8 剥离，降级日志一律靠上面的一次性闸防刷屏。 */
private const val TAG = "LiquidGlass"
