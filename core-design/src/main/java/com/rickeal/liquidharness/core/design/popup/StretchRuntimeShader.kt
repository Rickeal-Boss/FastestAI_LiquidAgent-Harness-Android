package com.rickeal.liquidharness.core.design.popup

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import com.rickeal.liquidharness.core.design.liquid.platform.isRuntimeShaderSupported

/**
 * stretch_effect：Flutter 官方「液体拉伸」着色器的 AGSL 移植（W126 批A / ⑩ 基建）。
 *
 * ## 出处与许可
 *
 * 源自 **Flutter 官方 `stretch_effect.frag`**（Apache-2.0，与本仓同许可体系），
 * 由 W125 探路从 MIUI 相册（Flutter 混合壳）编译态 IPLR 二进制中**完整恢复**的 GLSL
 * （`_w125-ui-probe/apk-extract/stretch_effect.recovered.frag`），本文件是其 AGSL
 * 近逐字移植：算法（透视除法式弹性拉伸）一字未改，只做 GLSL→AGSL 语法翻译。
 *
 * ## 算法（保留原注释语义）
 *
 * 过滚动方向上做「压缩式拉伸」：`compress = 1/(1+|overscroll|)`，拉伸侧坐标按
 * `compress - ((1-t) / (1 + overscroll * mix(1, t, strength)))` 重映射 —— 越靠近
 * 拉伸边缘像素被拉得越长，另一侧保持不动；`u_interpolation_strength` 控制衰减的
 * 非线性程度。顶/底（x/y 两轴）各一份对称分支。
 *
 * ## AGSL 翻译对照
 *
 *  - `uniform sampler2D u_texture` → `uniform shader u_texture`；
 *  - `texture(u_texture, uv)` → `u_texture.eval(uv)`；
 *  - `in vec2 _fragCoord; out vec4 frag_color; void main()` → `half4 main(float2 fragCoord)`；
 *  - 恢复源里反编译器生成的 `do { ... } while(false)` / unreachable workaround 结构
 *    还原为直白的 if-else（语义逐分支等价，见恢复源逐行核对）。
 *
 * ## 已知边界（如实）
 *
 * 恢复源中 `u_max_stretch_intensity` **声明了但 main 里没有参与运算**（上层 Flutter
 * 可能以别的路径消费，或反编译丢失）——移植保留该 uniform 声明以维持接口完整，
 * 本仓调用方暂不设置它。
 *
 * minSdk 31 < AGSL 33：所有构造走 [obtain] 的空返回降级，调用方必须判 null
 * （门控谓词复用 `core-design-liquid` 的 public [isRuntimeShaderSupported]，不造第二套）。
 */
object StretchEffect {

    /** 拉伸方向：纵向过滚动（列表上下拖）或横向（抽屉边缘拖）。 */
    enum class Axis { VERTICAL, HORIZONTAL }

    const val UNIFORM_SIZE = "u_size"
    const val UNIFORM_OVERSCROLL_Y = "u_overscroll_y"
    const val UNIFORM_OVERSCROLL_X = "u_overscroll_x"
    const val UNIFORM_INTERPOLATION_STRENGTH = "u_interpolation_strength"
    const val UNIFORM_TEXTURE = "u_texture"
    const val UNIFORM_MAX_STRETCH_INTENSITY = "u_max_stretch_intensity"

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun obtain(): RuntimeShader? = if (isRuntimeShaderSupported()) RuntimeShader(AGSL) else null

    @ChecksSdkIntAtLeast(Build.VERSION_CODES.TIRAMISU)
    fun supported(): Boolean = isRuntimeShaderSupported()

    /**
     * AGSL 源码。`u_texture` 的内容 = 被拉伸的层（调用方把面板/列表录进 GraphicsLayer
     * 再作为 shader 输入）；坐标全部归一化到 0..1（`fragCoord / u_size`）。
     */
    val AGSL: String = """
        uniform float2 u_size;
        uniform float u_overscroll_y;
        uniform float u_overscroll_x;
        uniform float u_interpolation_strength;
        uniform shader u_texture;
        uniform float u_max_stretch_intensity;

        half4 main(float2 fragCoord) {
            float2 uv = fragCoord / u_size;
            float x = uv.x;
            float y = uv.y;
            bool vertical = u_overscroll_y != 0.0;
            float overscroll = vertical ? u_overscroll_y : u_overscroll_x;
            float compress = 1.0 / (1.0 + abs(overscroll));
            float compressMinusOne = compress - 1.0;
            float u = x;
            float v = y;
            if (!vertical) {
                if (overscroll > 0.0) {
                    if (x <= 1.0) {
                        float t = 1.0 - x;
                        u = compress - (t / (1.0 + (overscroll * mix(1.0, t, u_interpolation_strength))));
                    } else {
                        u = compressMinusOne + x;
                    }
                } else if (overscroll < 0.0) {
                    if (x >= 0.0) {
                        u = 1.0 - (compress - (x / (1.0 + ((-overscroll) * mix(1.0, x, u_interpolation_strength)))));
                    } else {
                        u = (1.0 - compress) + x;
                    }
                }
            } else {
                if (overscroll > 0.0) {
                    if (y <= 1.0) {
                        float t = 1.0 - y;
                        v = compress - (t / (1.0 + (overscroll * mix(1.0, t, u_interpolation_strength))));
                    } else {
                        v = compressMinusOne + y;
                    }
                } else if (overscroll < 0.0) {
                    if (y >= 0.0) {
                        v = 1.0 - (compress - (y / (1.0 + ((-overscroll) * mix(1.0, y, u_interpolation_strength)))));
                    } else {
                        v = (1.0 - compress) + y;
                    }
                }
            }
            return u_texture.eval(float2(u, 1.0 - v));
        }
    """.trimIndent()
}
