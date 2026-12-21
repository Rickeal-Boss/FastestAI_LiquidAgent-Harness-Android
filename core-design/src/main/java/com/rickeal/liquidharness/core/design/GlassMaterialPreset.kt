package com.rickeal.liquidharness.core.design

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 玻璃质感三预设档（W126 批D / ⑦ 用户字面：「玻璃参数使用三个预设档可供调节
 * （通透/均衡/浓郁）」）。
 *
 * ## 设计：乘算因子，不是第二张参数表
 *
 * `GlassMaterials` 五档 spec 是 W125 刚标定过的真值（真机反馈调出来的），再造一张
 * 3×5 的表会产生第二真值源。这里只给**每档一组乘算因子**，在 `GlassMaterials.of()`
 * 出口统一乘算 + coerce 安全区间：BALANCED 全 1.0 = 现值**零回归**，两档极端在真机
 * 上一个方向调（通透 = 更透更折射，浓郁 = 更糊更实）。
 *
 * ## 传递：进程级 override（GlassBackdropBlurOverride 同款）
 *
 * `GlassMaterials.of()` 是全仓消费玻璃 spec 的唯一出口（W125 五档就定义在那里），
 * 在出口乘算 = 调用点零改动。持久化走 `SettingsRepository.glassPreset`（DataStore），
 * 启动时由 `:app` 读回灌 override；进程内切换由设置页直写 override（立即生效）。
 * 重启后未及读盘的首帧是 BALANCED（默认档），读盘后切到持久档 —— 与
 * `GlassBackdropBlurOverride` 的「进程内有效」语义同款，代价如实登记。
 */
enum class GlassMaterialPreset(
    val blurK: Float,
    val refractionK: Float,
    val alphaK: Float,
    val borderK: Float,
) {
    /** 通透：更薄 + 折射更显（blur 降、refraction 升）。 */
    TRANSLUCENT(blurK = 0.7f, refractionK = 1.25f, alphaK = 0.8f, borderK = 0.9f),

    /** 均衡：全 1.0 = W125 标定值，默认档（零回归）。 */
    BALANCED(blurK = 1f, refractionK = 1f, alphaK = 1f, borderK = 1f),

    /** 浓郁：更糊 + 更实（blur 升、底色加厚、折射略收）。 */
    RICH(blurK = 1.35f, refractionK = 0.85f, alphaK = 1.25f, borderK = 1.1f);

    companion object {
        /** DataStore 存储形态（字符串枚举名）。非法值回落 BALANCED。 */
        fun fromStorage(raw: String?): GlassMaterialPreset =
            entries.firstOrNull { it.name == raw } ?: BALANCED
    }
}

/**
 * 预设档的进程级 override（结构照 `GlassBackdropBlurOverride`：mutableStateOf +
 * 显式 setter，不叫 setEnabled 以避 JVM 签名冲突 —— 那次 CI 实测踩过的坑）。
 */
object GlassPresetOverride {

    /** 当前档。默认 BALANCED（= W125 现值，首帧零回归）。 */
    var preset: GlassMaterialPreset by mutableStateOf(GlassMaterialPreset.BALANCED)
        private set

    fun apply(value: GlassMaterialPreset) {
        preset = value
    }
}
