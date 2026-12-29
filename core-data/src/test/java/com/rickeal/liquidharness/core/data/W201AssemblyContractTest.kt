package com.rickeal.liquidharness.core.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W201 装配级契约：记忆 md **单一全局视图**的生产装配形态钉（W201 外审 P2-1 / q1 探针）。
 *
 * `sharedTruthSourceProducesSingleMarkdownView` 钉的是 `FileMemoryStore` 的行为形状（测试自构
 * 「同 jsonFiles + 同 mutex + 同 md」），不读 AppContainer；`sweepLegacyMemoryMirrorsDeletesOnlyTheMirrors`
 * 直调函数，不验证谁调它。本类钉**生产装配本身**——三处任一回退（全局实例 md 改走沙箱、
 * per-session md 改走沙箱、清扫调用被删），1648 判据 + 29 守卫仍全绿，而旧版每沙箱
 * memory.md 镜像复活并随备份/换机外带。形态参照 [W191AssemblyContractTest] 的 readSource 钉。
 */
class W201AssemblyContractTest {

    @Test
    fun memoryMarkdownIsWiredToSingleGlobalFileInBothInstances() {
        val appSrc = readSource("core-data/src/main/java/com/rickeal/liquidharness/core/data/AppContainer.kt")
        val wired = "markdownFile = memoryMarkdownFile"
        val count = appSrc.split(wired).size - 1
        assertEquals(
            "全局实例与 per-session 实例必须同指全局 memoryMarkdownFile（回退任一处即旧镜像复活）",
            2,
            count,
        )
    }

    @Test
    fun legacySandboxMarkdownMirrorsAreSweptAtToolAssembly() {
        val appSrc = readSource("core-data/src/main/java/com/rickeal/liquidharness/core/data/AppContainer.kt")
        assertTrue(
            "buildTools 必须幂等清扫旧版每沙箱 memory.md 镜像（防旧记忆内容随备份/换机静默外带）",
            appSrc.contains("sweepLegacyMemoryMirrors(File(dataDir, \"sandboxes\"))"),
        )
    }

    /**
     * W202（外审 P3）：清扫失败必须可见。KDoc 承诺「防旧记忆外带」—— listFiles null 静默
     * 跳过或 delete() 失败被忽略时该承诺静默失效且无信号。行为测受 Windows 目录权限语义
     * 不可靠限制，本钉以源码形态承重（断言返回值判定 + WARN 账在位），变异去掉判定即红。
     * W205 订正（报告2 P3-4）：null 判定必须带 `sandboxesRoot.exists()` 前提 —— 目录不存在
     * （首装正常态）静默；存在但 listFiles null（真 IO 失败）才 WARN，并补 WARN 完整消息钉。
     */
    @Test
    fun legacyMirrorSweepSurfacesDeletionFailure() {
        val src = readSource("core-data/src/main/java/com/rickeal/liquidharness/core/data/FileMemoryStore.kt")
        assertTrue(
            "sweep 必须以「dirs == null && sandboxesRoot.exists()」判定（目录不存在=首装静默；存在但 null=真失败）",
            src.contains("if (dirs == null && sandboxesRoot.exists()) {"),
        )
        assertTrue(
            "null 分支 WARN 必须携带完整消息（listFiles returned null）",
            src.contains("AgentLogStore.warn(\"legacy memory mirror sweep failed: listFiles returned null\")"),
        )
        assertTrue(
            "sweep 必须判定 delete() 返回值（失败落 WARN 账，防静默失效）",
            src.contains("if (!File(dir, \"memory.md\").delete()) {") &&
                src.contains("AgentLogStore.warn(\"legacy memory mirror sweep failed: \""),
        )
    }

    private fun readSource(rel: String): String {
        val candidates = listOf(File(rel), File("../$rel"))
        val f = candidates.firstOrNull { it.isFile } ?: throw AssertionError("源码不可达：$rel")
        return f.readText()
    }
}
