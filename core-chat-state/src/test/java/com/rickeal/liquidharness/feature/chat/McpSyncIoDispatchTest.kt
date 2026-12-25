package com.rickeal.liquidharness.feature.chat

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * W156：MCP 同步的注册表解析必须在 IO 调度器上（源码钉）。
 *
 * ## 为什么只能是源码钉
 *
 * `ConversationOps` 需要 `AppContainer`（Android Context / Keystore / 文件目录），JVM 侧
 * 无法实例化（见 `AutoCompactDiagnosticsTest` 类头）；「解析落在哪个调度器」也无法在
 * JVM 上可靠构造——本模块测试源集没有 `kotlinx-coroutines-test`。按仓内源码钉惯例
 * （W155 `McpClient` @Volatile 钉同款）：钉 `syncMcpTools` **函数体内**的调用形态——
 * `container.toolRegistry(sandboxId)` 必须被 `withContext(Dispatchers.IO) { }` 包住。
 * 变异（去掉包裹、解析回到调用方线程）⇒ 本钉必红。
 *
 * ## 防的失真
 *
 * `toolRegistry(sandboxId)` 首次解析某 sid 会做 `workspace.mkdirs()` +
 * `getSystemService()`（阻塞，见 `AppContainer.toolRegistry` KDoc 的调用方纪律），
 * 而 `syncMcpTools` 的三处调用点全在 `viewModelScope`（Main）：冷启 init / 每次新对话 /
 * 逐出后首条 run 都在主线程做这两件事。同文件 `syncPlanMirror` 与
 * `AppContainer.agentRunnerFor` 对同型调用早已包 IO，唯独此处漏包（W156 修复面）。
 */
class McpSyncIoDispatchTest {

    @Test
    fun syncMcpToolsResolvesRegistryInsideIoDispatcher() {
        val body = functionBody("override suspend fun syncMcpTools")
        assertTrue(
            "syncMcpTools 的 toolRegistry 解析必须在 withContext(Dispatchers.IO) 内" +
                "（冷启/每次新对话在 Main 上 mkdirs + getSystemService = 主线程阻塞 IO；" +
                "去掉包裹 = 变异必红）",
            body.contains("withContext(Dispatchers.IO) { container.toolRegistry(sandboxId) }"),
        )
    }

    /**
     * W177：压缩计算必须落在 `Dispatchers.Default`（源码钉，同上理由）。
     *
     * `compressBubbles` 是纯 CPU 字符遍历（map/flatMap/TokenEstimator），长对话可达
     * 百 ms 级；`autoCompactOnSettled`（run settled 瞬间）与 `compressContext`（点按钮）
     * 都在 `viewModelScope`（Main.immediate）上跑，不切线程 = 点压缩 / 流式结束卡帧。
     * W173 的 `bubbles` 引用身份守卫正是为挂起点设计的，切线程不破坏其语义。
     *
     * W180（P3-2）：旧钉只查函数体含 `withContext(Dispatchers.Default) {` 子串 ⇒ 把
     * `compressBubbles` 挪出块外、另加无关 `withContext` 假包装仍全绿。现把块内必须含
     * `compressBubbles(` 绑死（花括号配平取块）。
     */
    @Test
    fun compressBubblesRunsOutsideMainThread() {
        val auto = functionBody("fun autoCompactOnSettled")
        assertCompressesInsideDefaultBlock(
            auto,
            "autoCompactOnSettled 的 compressBubbles 必须在 withContext(Dispatchers.Default) 块内" +
                "（长对话百 ms 级 CPU 在 Main.immediate = settled 瞬间卡帧；去包裹/挪出块 = 变异必红）",
        )
        val manual = functionBody("fun compressContext")
        assertCompressesInsideDefaultBlock(
            manual,
            "compressContext 的 compressBubbles 必须在 withContext(Dispatchers.Default) 块内" +
                "（点压缩按钮卡帧；去包裹/挪出块 = 变异必红）",
        )
        assertTrue(
            "压缩路径不得用 runBlocking 同步占住 Main",
            !auto.contains("runBlocking") && !manual.contains("runBlocking"),
        )
    }

    /**
     * 取 `withContext(Dispatchers.Default) { ... }` 的真实花括号块，要求块内调用 `compressBubbles(`。
     * W182：`indexOf` 的 `Int` 不能用 `assertNotNull`（-1 装箱恒非 null）；并校验
     * ① 块非空且不是整段函数体（防 `indexOf('{', -1)` 回退取到函数体头部）② 函数体内
     * 所有 `compressBubbles(` 都在块内（防「去壳 + 块外调用」/「留壳 + 块外真调用」）。
     */
    private fun assertCompressesInsideDefaultBlock(body: String, message: String) {
        val needle = "withContext(Dispatchers.Default) {"
        val start = body.indexOf(needle)
        assertTrue("$message：找不到 $needle（start=$start）", start >= 0)
        val open = body.indexOf('{', start)
        assertTrue("$message：$needle 后找不到块起点", open > start)
        var depth = 0
        var block: String? = null
        for (i in open until body.length) {
            when (body[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) {
                        block = body.substring(open, i + 1)
                        break
                    }
                }
            }
        }
        assertNotNull("$message（withContext 花括号未配平）", block)
        val call = "compressBubbles("
        assertTrue("$message（块内实际：${block!!.trim().take(80)}）", block.contains(call))
        assertTrue("$message：块不得是整段函数体（剥壳后退化形态会命中）", block.length < body.length)
        val all = Regex(Regex.escape(call)).findAll(body).count()
        val inside = Regex(Regex.escape(call)).findAll(block).count()
        assertTrue("$message：函数体内 $call 共 $all 处，块内仅 $inside 处（块外调用不得放过）", all == inside && inside > 0)
    }

    /**
     * 截取从 [header] 起的整个函数体（花括号配平）。
     * 只在函数体区域内匹配：KDoc 或其它函数里的同形字符串不得让钉子恒真。
     */
    private fun functionBody(header: String): String {
        val source = readSource()
        val start = source.indexOf(header)
        assertTrue("找不到「$header」（源码不可达或被改名）—— 本钉子不得静默跳过（start=$start）", start >= 0)
        val open = source.indexOf('{', start)
        assertTrue("「$header」后找不到函数体（open=$open）", open > start)
        var depth = 0
        for (i in open until source.length) {
            when (source[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return source.substring(open, i + 1)
                }
            }
        }
        throw AssertionError("「$header」函数体未闭合（花括号不配平）")
    }

    /** 跨模块源码读：候选含模块相对与仓根两种 cwd 口径（不因工作目录不同静默跳过）。 */
    private fun readSource(): String {
        val rel = "src/main/java/com/rickeal/liquidharness/feature/chat/ConversationOps.kt"
        val candidates = listOf(rel, "core-chat-state/$rel")
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(
            "ConversationOps.kt 源码不可达（已试 $candidates）—— 本钉子不得静默跳过",
            source,
        )
        return source!!
    }
}
