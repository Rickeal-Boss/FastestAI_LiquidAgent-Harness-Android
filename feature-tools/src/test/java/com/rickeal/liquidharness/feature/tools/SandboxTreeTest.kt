package com.rickeal.liquidharness.feature.tools

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 树状浏览的**纯逻辑**单测（JVM，不碰 Android、不碰文件系统）。
 *
 * 钉的是三件会**静默出错**、且出错后肉眼很难发现的事：
 *  1. 扁平化顺序（父在子前、子紧跟父、缩进深度）—— 顺序错了树只是「看起来怪」，
 *     同名的两层文件会出现在一起，用户会删错/分享错；
 *  2. 触顶截断（300 与 301 只差一行提示，但遍历要不要提前停是性能边界）；
 *  3. MIME 映射（报成 `text/plain` 会让接收方按文本解码二进制）。
 *
 * 不在这里测的：`listDir`（依赖真实文件系统的 canonical / 符号链接语义，Windows 上跑
 * 符号链接用例会假红 —— 与 [SandboxFilesTest] 的取舍同源）、ViewModel 的协程与真实 IO。
 */
class SandboxTreeTest {

    @Test
    fun flattenRootKeepsListDirOrderAtDepthZero() {
        // 传入顺序 = listDir 的顺序（目录在前、名字升序）：flattenTree 只展开、不再排序。
        val root = listOf(dir("2026"), dir("notes"), file("a.log"), file("z.txt"))
        val (nodes, capped) = flattenTree(root, emptyMap(), emptySet())

        assertEquals(
            listOf(listOf("2026"), listOf("notes"), listOf("a.log"), listOf("z.txt")),
            nodes.map { it.path },
        )
        assertEquals(listOf(0, 0, 0, 0), nodes.map { it.depth })
        assertFalse(nodes.any { it.expanded })
        assertFalse(capped)
    }

    @Test
    fun flattenExpandedDirPutsChildrenRightAfterParent() {
        val root = listOf(dir("notes"), file("readme.md"))
        val children = mapOf(
            listOf("notes") to listOf(file("plan.md"), file("todo.txt")),
        )
        val (nodes, _) = flattenTree(root, children, setOf(listOf("notes")))

        assertEquals(
            listOf(
                listOf("notes"),
                listOf("notes", "plan.md"),
                listOf("notes", "todo.txt"),
                listOf("readme.md"),
            ),
            nodes.map { it.path },
        )
        assertEquals(listOf(0, 1, 1, 0), nodes.map { it.depth })
        assertTrue(nodes.first().expanded)
    }

    @Test
    fun collapseHidesChildrenButKeepsCachedLayer() {
        val root = listOf(dir("notes"))
        val cached = mapOf(listOf("notes") to listOf(file("plan.md")))

        val (expandedNodes, _) = flattenTree(root, cached, setOf(listOf("notes")))
        assertEquals(2, expandedNodes.size)

        val (collapsedNodes, _) = flattenTree(root, cached, emptySet())
        assertEquals(listOf(listOf("notes")), collapsedNodes.map { it.path })
        assertFalse(collapsedNodes.single().expanded)

        // 折叠只从 expanded 集合里移除、不清 children ⇒ 再次展开不必重读盘。
        assertFalse(needsLoad(cached, listOf("notes")))
        assertTrue(needsLoad(emptyMap(), listOf("notes")))
    }

    @Test
    fun flattenNestedExpansionIsDepthFirst() {
        val root = listOf(dir("a"), file("z.txt"))
        val children = mapOf(
            listOf("a") to listOf(dir("b")),
            listOf("a", "b") to listOf(file("c.txt")),
        )
        val (nodes, _) = flattenTree(root, children, setOf(listOf("a"), listOf("a", "b")))

        assertEquals(
            listOf(
                listOf("a"),
                listOf("a", "b"),
                listOf("a", "b", "c.txt"),
                listOf("z.txt"),
            ),
            nodes.map { it.path },
        )
        assertEquals(listOf(0, 1, 2, 0), nodes.map { it.depth })
    }

    @Test
    fun flattenCapTruncatesAndFlags() {
        val root = (1..MAX_VISIBLE_NODES + 1).map { file("f$it.txt") }
        val (nodes, capped) = flattenTree(root, emptyMap(), emptySet())

        assertEquals(MAX_VISIBLE_NODES, nodes.size)
        assertTrue(capped)
    }

    @Test
    fun flattenExactCapIsNotTruncated() {
        val root = (1..MAX_VISIBLE_NODES).map { file("f$it.txt") }
        val (nodes, capped) = flattenTree(root, emptyMap(), emptySet())

        assertEquals(MAX_VISIBLE_NODES, nodes.size)
        assertFalse(capped)
    }

    @Test
    fun flattenCapCountsNestedChildren() {
        // cap=3：a 与它的两个孩子正好占满 ⇒ 根层的 x.txt / y.txt 被截断。
        val root = listOf(dir("a"), file("x.txt"), file("y.txt"))
        val children = mapOf(listOf("a") to listOf(file("1.txt"), file("2.txt")))
        val (nodes, capped) = flattenTree(root, children, setOf(listOf("a")), cap = 3)

        assertEquals(
            listOf(listOf("a"), listOf("a", "1.txt"), listOf("a", "2.txt")),
            nodes.map { it.path },
        )
        assertTrue(capped)
    }

    @Test
    fun flattenEmptyExpandedDirHasNoChildren() {
        val root = listOf(dir("empty"))
        val children = mapOf(listOf("empty") to emptyList<SandboxEntry>())
        val (nodes, capped) = flattenTree(root, children, setOf(listOf("empty")))

        assertEquals(listOf(listOf("empty")), nodes.map { it.path })
        assertTrue(nodes.single().expanded)
        assertFalse(capped)
    }

    @Test
    fun sandboxMimeMapsTextExtensions() {
        assertEquals("text/html", sandboxMime("index.html"))
        assertEquals("text/html", sandboxMime("INDEX.HTM"))
        assertEquals("text/markdown", sandboxMime("README.md"))
        assertEquals("text/markdown", sandboxMime("notes.markdown"))
        assertEquals("text/plain", sandboxMime("run.log"))
        assertEquals("text/plain", sandboxMime("DATA.JSON"))
    }

    @Test
    fun sandboxMimeFallsBackToOctetStream() {
        assertEquals("application/octet-stream", sandboxMime("photo.png"))
        assertEquals("application/octet-stream", sandboxMime("archive.zip"))
        assertEquals("application/octet-stream", sandboxMime("noextension"))
        assertEquals("application/octet-stream", sandboxMime("trailing."))
    }

    /**
     * W91 审查 P2-10：上限常量本身要有锚 —— 只断言「cap 参数生效」时把常量改成
     * 0/1 两条截断用例仍绿；这里直接钉 300（改常量 ⇒ 本用例红）。
     */
    @Test
    fun maxVisibleNodeBudgetIs300() {
        assertEquals(300, MAX_VISIBLE_NODES)
    }

    /**
     * W91 审查 P1（判据面）：`needsLoad` 对**深层未缓存路径**必须为 true
     * （缓存语义只按整条相对路径判，不能只看父级）。
     */
    @Test
    fun needsLoadIsTrueForUncachedDeepPath() {
        val cached = mapOf(listOf("a") to listOf(file("x.txt")))
        assertFalse(needsLoad(cached, listOf("a")))
        assertTrue(needsLoad(cached, listOf("a", "b")))
        assertTrue(needsLoad(cached, listOf("z")))
    }

    /**
     * W175：LazyColumn 的节点 key 与哨兵 key 必须命名空间隔离 —— 同名文件（`__error__` /
     * `__capped__`）撞 key 会让 LazyColumn 直接抛重复 key 异常。
     */
    @Test
    fun sandboxKeysDoNotCollideWithSentinelItems() {
        assertNotEquals(SANDBOX_ERROR_ITEM_KEY, sandboxNodeKey(listOf("__error__")))
        assertNotEquals(SANDBOX_CAPPED_ITEM_KEY, sandboxNodeKey(listOf("__capped__")))
        assertEquals("node:a/b", sandboxNodeKey(listOf("a", "b")))

        val rel = "src/main/java/com/rickeal/liquidharness/feature/tools/SandboxFilesScreen.kt"
        val source = listOf(File(rel), File("feature-tools/$rel")).firstOrNull { it.isFile }?.readText()
        assertNotNull("SandboxFilesScreen.kt 源码不可达——不得静默跳过", source)
        assertFalse(source!!.contains("item(key = \"__error__\")"))
        assertFalse(source.contains("item(key = \"__capped__\")"))
        assertTrue(source.contains("key = { sandboxNodeKey(it.path) }"))
    }

    private fun dir(name: String): SandboxEntry =
        SandboxEntry(name, isDirectory = true, sizeBytes = 0L, lastModifiedMillis = 0L)

    private fun file(name: String): SandboxEntry =
        SandboxEntry(name, isDirectory = false, sizeBytes = 1L, lastModifiedMillis = 0L)
}
