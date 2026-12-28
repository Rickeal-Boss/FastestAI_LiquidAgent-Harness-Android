package com.rickeal.liquidharness.core.design

/**
 * 缩略图的进程级 LRU 内存缓存（W200）。
 *
 * 动机：`GlassImageThumb` 的 `produceState` 只按 uri 记忆在**单次组合**里，LazyColumn 滑出
 * 屏幕的 item 销毁后滑回来要重新走 IO 解码（`BitmapFactory` + mark/reset 两遍）。图片气泡多的
 * 会话来回滚动时，重复解码直接吃 IO 与主线程 bitmap 上传。缓存后二次进入组合零解码。
 *
 * 为什么不用 `android.util.LruCache`：本模块测试源集是纯 JVM（无 Robolectric），`android.util`
 * 在 JVM 上不可用。本类只依赖 `LinkedHashMap`（accessOrder=true 即 LRU 语义），可直接行为测；
 * 条目数上限而非字节上限 —— 缩略图统一 320px / RGB_565（≈200KB/张），条目数即字节上界。
 *
 * uri → bitmap 的映射是稳定的：缓存文件名 `img-<nanoTime>.jpg` 一次性写入后不变；
 * 文件被系统清理后 `decodeThumbnail` 返回 null（占位图），缓存中的旧条目反而让最近
 * 看过的缩略图仍可显示，无一致性问题。
 */
class ThumbnailMemoryCache<V>(private val maxEntries: Int) {

    init {
        require(maxEntries > 0) { "maxEntries must be positive" }
    }

    private val map = object : LinkedHashMap<String, V>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, V>): Boolean =
            size > maxEntries
    }

    /** 命中返回缓存值（并刷新为最近使用），未命中返回 null。 */
    @Synchronized
    fun get(key: String): V? = map[key]

    /** 写入并按 [maxEntries] 驱逐最久未使用的条目。 */
    @Synchronized
    fun put(key: String, value: V) {
        map[key] = value
    }

    /** 当前条目数（测试与诊断用）。 */
    @Synchronized
    fun size(): Int = map.size
}
