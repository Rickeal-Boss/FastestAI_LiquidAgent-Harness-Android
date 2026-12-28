package com.rickeal.liquidharness.core.design

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W200：缩略图进程级 LRU 缓存。
 *
 * 行为测钉 LRU 语义（驱逐最久未使用、get 刷新新鲜度、覆盖不增条目）；
 * 源码钉 [GlassImageThumb] 的 produceState 必须先查缓存再走 IO 解码 —— 缓存接入被删掉后
 * 滚动回看图片气泡会退回「每次组合都重新解码」，且无任何编译期信号。
 */
class ThumbnailMemoryCacheTest {

    @Test
    fun getMissesThenHitsAfterPut() {
        val cache = ThumbnailMemoryCache<String>(4)
        assertNull(cache.get("a"))
        cache.put("a", "va")
        assertEquals("va", cache.get("a"))
        assertEquals(1, cache.size())
    }

    @Test
    fun evictsTheLeastRecentlyUsedEntry() {
        val cache = ThumbnailMemoryCache<String>(2)
        cache.put("a", "va")
        cache.put("b", "vb")
        // 访问 a ⇒ b 成为最久未使用。
        assertEquals("va", cache.get("a"))
        cache.put("c", "vc")
        assertNull("b 应被驱逐（LRU）", cache.get("b"))
        assertEquals("va", cache.get("a"))
        assertEquals("vc", cache.get("c"))
        assertEquals(2, cache.size())
    }

    @Test
    fun putOverTheSameKeyDoesNotGrowTheCache() {
        val cache = ThumbnailMemoryCache<String>(2)
        cache.put("a", "v1")
        cache.put("a", "v2")
        assertEquals("v2", cache.get("a"))
        assertEquals(1, cache.size())
    }

    @Test
    fun entryCapIsRespectedUnderBulkInserts() {
        val cache = ThumbnailMemoryCache<String>(8)
        (1..100).forEach { cache.put("k$it", "v$it") }
        assertEquals(8, cache.size())
        // 最后写入的 8 个必须都在（k93..k100）。
        (93..100).forEach { assertEquals("v$it", cache.get("k$it")) }
    }

    /**
     * 源码钉：GlassImageThumb 的 produceState 必须先查 [thumbnailCache]（命中直接上屏），
     * 未命中才 `withContext(Dispatchers.IO)` 解码并回填。
     * 必红变异：把 `val cached = thumbnailCache.get(uri)` 起的命中分支删掉 / 恢复成
     * `value = withContext(Dispatchers.IO) { … }` 直通形态 ⇒ 本测试红。
     */
    @Test
    fun glassImageThumbConsultsTheCacheBeforeDecoding() {
        val candidates = listOf(
            "src/main/java/com/rickeal/liquidharness/core/design/GlassImageThumb.kt",
            "../core-design/src/main/java/com/rickeal/liquidharness/core/design/GlassImageThumb.kt",
        )
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull("GlassImageThumb.kt 源码不可达（已试 $candidates）—— 本钉子不得静默跳过", source)
        val body = source!!

        val getAt = body.indexOf("thumbnailCache.get(uri)")
        val ioAt = body.indexOf("withContext(Dispatchers.IO)")
        assertTrue("produceState 内必须先查 thumbnailCache", getAt >= 0)
        assertTrue("未命中分支必须走 withContext(Dispatchers.IO) 解码，且缓存查询在前", ioAt > getAt)
        assertTrue("解码结果必须回填缓存", body.contains("thumbnailCache.put(uri, decoded)"))
        assertTrue(
            "命中路径不得再走 IO 解码（直通形态 = 缓存未接入）",
            !Regex("value\\s*=\\s*withContext\\(Dispatchers\\.IO\\)").containsMatchIn(body),
        )
        assertTrue(
            "缓存条目上限必须显式登记",
            body.contains("THUMBNAIL_CACHE_ENTRIES"),
        )
    }

    /**
     * W201（外审 P3-2）：条目上限必须有**值上界**判据 —— 只有「存在性」钉时，把 32 改成
     * 100000 全测仍绿（q2 探针），低端机内存压力失去约束（320px RGB_565 ≈200KB/张，
     * 64 条 ≈12.8MB 是登记过的量级上限）。必红变异：32 → 100000 ⇒ 本钉红。
     */
    @Test
    fun thumbnailCacheEntryCapIsBounded() {
        val candidates = listOf(
            "src/main/java/com/rickeal/liquidharness/core/design/GlassImageThumb.kt",
            "../core-design/src/main/java/com/rickeal/liquidharness/core/design/GlassImageThumb.kt",
        )
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull("GlassImageThumb.kt 源码不可达（已试 $candidates）—— 本钉子不得静默跳过", source)
        val m = Regex("THUMBNAIL_CACHE_ENTRIES\\s*=\\s*([0-9]+)").find(source!!)
        assertNotNull("必须以 `THUMBNAIL_CACHE_ENTRIES = <N>` 常量形态登记条目上限", m)
        val cap = m!!.groupValues[1].toInt()
        assertTrue("缩略图缓存条目上限必须在 1..64（实测 $cap）", cap in 1..64)
    }
}
