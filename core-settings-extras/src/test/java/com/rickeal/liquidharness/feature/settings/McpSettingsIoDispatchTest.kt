package com.rickeal.liquidharness.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * W156：设置页 MCP 操作的取表必须在 IO 调度器上（源码钉，与
 * `core-chat-state/McpSyncIoDispatchTest` 同型）。
 *
 * `ExtrasViewModel` 的 MCP 写操作（保存后同步 / 关闭下线 / 手动刷新 / 删除）原先在
 * 调用点直接 `container.toolRegistry()`——首次解析某 sid 会做 `mkdirs()` +
 * `getSystemService()`（阻塞，见 `AppContainer.toolRegistry` 的调用方纪律），而操作全在
 * `viewModelScope`（Main）。修复 = 四处调用统一收口到私有 `currentRegistry()`，
 * 内部 `withContext(Dispatchers.IO)`。
 *
 * 判据两条（各钉一个变异面）：
 * 1. `currentRegistry()` 的定义体必须是 `withContext(Dispatchers.IO) { container.toolRegistry() }`
 *    —— 删掉包裹（变异 A）⇒ 红；
 * 2. 全文件 `container.toolRegistry()` 直调恰好 **1** 处（即 helper 定义内）—— 任一调用点
 *    退回直调（变异 B）⇒ 计数变 2 ⇒ 红。
 */
class McpSettingsIoDispatchTest {

    @Test
    fun currentRegistryResolvesInsideIoDispatcher() {
        // 表达式函数体（单行 `= withContext(...) { ... }`）：花括号配平提取会丢掉
        // `withContext` 前缀（第一个 `{` 是 lambda 的），故按声明行整行钉。
        val source = readSource()
        val start = source.indexOf("private suspend fun currentRegistry")
        assertNotNull(
            "找不到「private suspend fun currentRegistry」（源码不可达或被改名）—— 本钉子不得静默跳过",
            start,
        )
        val decl = source.substring(start, source.indexOf('\n', start))
        assertTrue(
            "currentRegistry 必须形如 = withContext(Dispatchers.IO) { container.toolRegistry() }" +
                "（设置页 MCP 操作在 Main 上 mkdirs + getSystemService = 主线程阻塞 IO；" +
                "删包裹 = 变异 A 必红）",
            decl.contains("= withContext(Dispatchers.IO) { container.toolRegistry() }"),
        )
    }

    @Test
    fun noDirectToolRegistryCallOutsideTheHelper() {
        val source = readSource()
        val direct = "container.toolRegistry()".toRegex().findAll(source).count()
        assertEquals(
            "container.toolRegistry() 直调必须恰好 1 处（currentRegistry 定义内）；" +
                "任一调用点退回直调 = 变异 B 必红",
            1,
            direct,
        )
    }

    /** 跨模块源码读：候选含模块相对与仓根两种 cwd 口径（不因工作目录不同静默跳过）。 */
    private fun readSource(): String {
        val rel = "src/main/java/com/rickeal/liquidharness/feature/settings/ExtrasViewModel.kt"
        // W203 拆分：本测试随 ExtrasViewModel 迁 :core-settings-extras，仓根候选随之改前缀。
        val candidates = listOf(rel, "core-settings-extras/$rel")
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(
            "ExtrasViewModel.kt 源码不可达（已试 $candidates）—— 本钉子不得静默跳过",
            source,
        )
        return source!!
    }
}
