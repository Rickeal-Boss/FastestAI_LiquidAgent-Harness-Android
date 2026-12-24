package com.rickeal.liquidharness.core.design.liquid

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * W173 F1：Paint.blur 的每帧 native BlurMaskFilter 分配必须改为按量化半径复用的有界缓存。
 *
 * 根因：玻璃节点按压 / 拖动 / 流式每帧重绘 2~3 次，Paint.kt:19 每次
 * `BlurMaskFilter(radius, Blur.NORMAL)` 都建一个 Skia native 对象，一屏几十节点 ⇒
 * 每帧数十~上百 native 分配；HighlightModifier 的 `prevStyle` 只写不读是未落地缓存残留。
 * 判据为源码钉（JVM 单测不能直接构造 android.graphics.BlurMaskFilter）：
 * 缓存容器 / 64 上限 / 0.25px 量化 / 命中直返 / 仅未命中构造 / radius<=0 不缓存。
 *
 * 必红变异：删缓存或回到无条件 `BlurMaskFilter(radius, ...)` ⇒ 本测试红。
 * 判别力边界：文本形态抓不到等价重排；native 分配数由真机帧率/GPU 分配计数兜底。
 */
class PaintBlurCacheTest {

    private fun readSource(): String {
        val candidates = listOf(
            "src/main/java/com/rickeal/liquidharness/core/design/liquid/internal/Paint.kt",
            "../core-design-liquid/src/main/java/com/rickeal/liquidharness/core/design/liquid/internal/Paint.kt",
        )
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "Paint.kt 源码不可达（已试 $candidates）—— 本钉子不得静默跳过")
        return source
    }

    @Test
    fun blurReusesBoundedQuantizedMaskFilterCache() {
        val source = readSource()
        assertTrue(
            source.contains("private val blurFilterCache = HashMap<Int, BlurMaskFilter>()"),
            "必须存在按量化半径复用的 BlurMaskFilter 缓存容器",
        )
        assertTrue(
            source.contains("BLUR_FILTER_CACHE_MAX = 64") &&
                source.contains("if (blurFilterCache.size >= BLUR_FILTER_CACHE_MAX) blurFilterCache.clear()"),
            "缓存必须有界（64）且触顶清空，避免半径连续变化时无上限增长",
        )
        assertTrue(
            source.contains("val key = (radius * 4f).roundToInt().coerceAtLeast(1)"),
            "半径必须按 0.25px 量化且保底 >0（BlurMaskFilter 拒绝 radius<=0）",
        )
        assertTrue(
            Regex("val cached = blurFilterCache\\[key\\]\\s+if \\(cached != null\\)\\s*\\{\\s*cached\\s*\\}\\s*else\\s*\\{")
                .containsMatchIn(source),
            "命中分支必须直接复用缓存值，未命中分支才构造新 filter",
        )
        assertEquals(
            1,
            Regex("BlurMaskFilter\\(").findAll(source).count(),
            "BlurMaskFilter( 构造必须且只能出现在缓存未命中分支",
        )
        assertTrue(
            source.contains("BlurMaskFilter(key / 4f, BlurMaskFilter.Blur.NORMAL)"),
            "未命中分支必须用量化后的 key 构建 filter 并写回缓存",
        )
        assertTrue(
            source.contains("if (radius > 0f)") &&
                Regex("\\} else \\{\\s*null\\s*\\}").containsMatchIn(source),
            "radius <= 0f 仍返回 null 且不入缓存",
        )
    }
}
