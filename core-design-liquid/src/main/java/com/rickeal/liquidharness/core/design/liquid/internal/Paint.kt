package com.rickeal.liquidharness.core.design.liquid.internal

import android.graphics.BlurMaskFilter
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Paint
import com.rickeal.liquidharness.core.design.liquid.platform.RuntimeShader
import com.rickeal.liquidharness.core.design.liquid.platform.asAndroidRuntimeShader
import kotlin.math.roundToInt

private const val BLUR_FILTER_CACHE_MAX = 64

/** 0.25px 量化半径 → 不可变 [BlurMaskFilter]；跨 Paint 共享，省掉每帧 Skia native 分配。 */
private val blurFilterCache = HashMap<Int, BlurMaskFilter>()

/**
 * `Paint.blur` —— 在 Compose Paint 上应用 Skia 模糊 mask filter。
 * Compose Paint 没有公开 maskFilter，需要经 `asFrameworkPaint()` 拿到底层 Skia paint。
 *
 * 端口自 Kyant0 backdrop 库（Apache-2.0）。
 */
internal fun Paint.blur(radius: Float) {
    this.asFrameworkPaint().maskFilter =
        if (radius > 0f) {
            val key = (radius * 4f).roundToInt().coerceAtLeast(1)
            val cached = blurFilterCache[key]
            if (cached != null) {
                cached
            } else {
                if (blurFilterCache.size >= BLUR_FILTER_CACHE_MAX) blurFilterCache.clear()
                BlurMaskFilter(key / 4f, BlurMaskFilter.Blur.NORMAL).also {
                    blurFilterCache[key] = it
                }
            }
        } else {
            null
        }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal fun Paint.setRuntimeShader(runtimeShader: RuntimeShader?) {
    this.asFrameworkPaint().shader = runtimeShader?.asAndroidRuntimeShader()
}
