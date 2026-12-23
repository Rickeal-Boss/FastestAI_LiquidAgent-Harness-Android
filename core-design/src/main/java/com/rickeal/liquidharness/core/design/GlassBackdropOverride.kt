package com.rickeal.liquidharness.core.design

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 「背景模糊」用户开关（UI-07）。
 *
 * 真实背景模糊是**最贵**的一项渲染开销：每个玻璃节点每帧都要离屏录制一次背景，
 * 再跑一次 Skia 高斯模糊（半径折算 42~120 px）。一屏十几个节点 × 60fps，
 * 中低端机会持续掉帧。所以它**必须**有一个用户能关掉它的入口 ——
 * 关掉后玻璃仍有底色渐变 + 内描边 + 边缘光，是观感降级，不是崩溃。
 *
 * ## 为什么这里是进程内的 object，而不是跟其它外观项一起进 `ThemeState`
 *
 * `ThemeState` 在 `:core-data`，本轮 UI 施工不越界改它（分工边界）。
 * 代价是这个开关**进程内有效、重启后回到默认 true**。
 *
 * W167 迁移落地：`:core-data` 的 `SettingsRepository.enableBackdropBlur`（DataStore 持久）
 * 是单一真值源；`:app` 启动读回灌本 override（首帧默认 true，读盘后切到持久档，与
 * glassPreset 同款双写语义），设置页写盘 + 直采回显。本 object 退化为**进程内即时生效**
 * 的中转，持久语义全在 DataStore。
 */
object GlassBackdropBlurOverride {
    /** 是否启用真实背景模糊。默认 true（保留液态玻璃的真实观感）。 */
    var enabled: Boolean by mutableStateOf(true)
        private set

    /**
     * 更新开关。
     *
     * ⚠️ 这个方法**不能**叫 `setEnabled` —— Kotlin 的 `var enabled` 在 JVM 上
     * 已经生成了 `setEnabled(Z)V`，同名方法会造成
     * "Platform declaration clash: same JVM signature" 编译错误（CI 实测踩到）。
     * 改名 `setBlurEnabled` 即可。
     */
    fun setBlurEnabled(value: Boolean) {
        enabled = value
    }
}
