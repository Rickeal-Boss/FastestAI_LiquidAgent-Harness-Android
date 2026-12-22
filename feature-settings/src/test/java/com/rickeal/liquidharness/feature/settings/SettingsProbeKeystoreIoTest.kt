package com.rickeal.liquidharness.feature.settings

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * W157：端点「测试连接」的已存密钥回读必须在 IO 调度器上（源码钉）。
 *
 * ## 为什么只能是源码钉
 *
 * `SettingsViewModel` 需要 `AppContainer`（Android Context / Keystore / DataStore），
 * JVM 侧无法实例化；「Keystore 解密落在哪个调度器」也无法在 JVM 上可靠构造——按仓内
 * 源码钉惯例（W155 `McpClient` @Volatile 钉、W156 `McpSyncIoDispatchTest` 同款）：
 * 钉 `test` **函数体内**的调用形态——`container.secrets.read(endpoint.id)` 必须被
 * `withContext(Dispatchers.IO) { }` 包住。变异（去掉包裹、解密回到调用方线程）⇒ 必红。
 *
 * ## 防的失真
 *
 * `EndpointSecretStore.read` 是阻塞 Keystore 解密（R11：冷启几百毫秒，其 KDoc 自证
 * 「不该出现在渲染路径」），而 `test()` 在 `viewModelScope`（Main）上跑——点「测试连接」
 * 时主线程做解密 + 文件读，表现为按钮点下后整页卡住。`probe.test` 内部自切 IO，
 * 唯独取钥这一步漏包（W157 修复面；全库唯一 `secrets.read` 调用点）。
 */
class SettingsProbeKeystoreIoTest {

    @Test
    fun testResolvesStoredKeyInsideIoDispatcher() {
        val body = functionBody("fun test(endpoint: RemoteEndpoint, apiKey: String?)")
        assertTrue(
            "test 的 secrets.read 回读必须在 withContext(Dispatchers.IO) 内" +
                "（点「测试连接」在 Main 上做 Keystore 解密 = 主线程阻塞几百毫秒；" +
                "去掉包裹 = 变异必红）",
            body.contains("withContext(Dispatchers.IO) { container.secrets.read(endpoint.id) }"),
        )
    }

    /**
     * 截取从 [header] 起的整个函数体（花括号配平）。
     * 只在函数体区域内匹配：KDoc 或其它函数里的同形字符串不得让钉子恒真。
     */
    private fun functionBody(header: String): String {
        val source = readSource()
        val start = source.indexOf(header)
        assertNotNull(
            "找不到「$header」（源码不可达或被改名）—— 本钉子不得静默跳过",
            start,
        )
        val open = source.indexOf('{', start)
        assertNotNull("「$header」后找不到函数体", open)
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
        val rel = "src/main/java/com/rickeal/liquidharness/feature/settings/SettingsViewModel.kt"
        val candidates = listOf(rel, "feature-settings/$rel")
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(
            "SettingsViewModel.kt 源码不可达（已试 $candidates）—— 本钉子不得静默跳过",
            source,
        )
        return source!!
    }
}
