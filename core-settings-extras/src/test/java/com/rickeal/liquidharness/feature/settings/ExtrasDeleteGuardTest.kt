package com.rickeal.liquidharness.feature.settings

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * W213：Extras 两个子屏（MCP 列表 / 记忆）删除在途守卫的**源码形态判据**（W185 端点两屏同型收口）。
 *
 * `acted` 守卫只防「退场动画期间二次点击」，不防「IO 慢于动画时弹窗已关、重开弹窗再点确认
 * ⇒ delete() 静默早退」。修复 = ViewModel 置 `deleting` 在途位（try/finally 收口，viewModelScope
 * 取消也复位）+ 子屏删除确认键 `enabled = !deleting` 禁用。
 *
 * 必红变异：
 *  - VM 侧删掉 `deleting = true` 置位或 finally 复位 ⇒ 对应断言 RED；
 *  - 任一子屏确认键删 `enabled = !deleting` ⇒ 计数 RED。
 */
class ExtrasDeleteGuardTest {

    @Test
    fun extrasViewModelMaintainsDeletingFlagInBothDeletePaths() {
        val vm = readModuleSource(
            "src/main/java/com/rickeal/liquidharness/feature/settings/ExtrasViewModel.kt",
            "core-settings-extras/src/main/java/com/rickeal/liquidharness/feature/settings/ExtrasViewModel.kt",
        )
        assertTrue(
            "ExtrasUiState 必须声明 deleting 在途位（默认 false）",
            vm.contains("val deleting: Boolean = false"),
        )
        // 两条删除路径都必须有「置位 → try → finally 复位」形态（各恰一处，防只收口一条路径）。
        for (header in listOf("fun deleteMcp(id: String)", "fun deleteMemory(title: String)")) {
            val body = bodyOf(vm, header)
            assertTrue(
                "$header 必须先置 deleting = true",
                body.contains("_state.update { it.copy(deleting = true) }"),
            )
            assertTrue(
                "$header 必须 try/finally 收口（viewModelScope 取消也复位）",
                body.contains("} finally {") && body.contains("_state.update { it.copy(deleting = false) }"),
            )
            val openIdx = body.indexOf("try {")
            val finallyIdx = body.indexOf("} finally {")
            assertTrue(
                "$header 的 finally 必须包住删除主体（try 在前、finally 在后）[$openIdx,$finallyIdx]",
                openIdx in 0 until finallyIdx,
            )
        }
    }

    @Test
    fun bothScreensDisableDeleteConfirmWhileDeleting() {
        // 两个子屏各恰 1 处 `enabled = !deleting`（删除确认键）；多一处少一处都红。
        for (name in listOf("McpServerListScreen.kt", "MemoryScreen.kt")) {
            val screen = readModuleSource(
                "src/main/java/com/rickeal/liquidharness/feature/settings/$name",
                "core-settings-extras/src/main/java/com/rickeal/liquidharness/feature/settings/$name",
            )
            assertTrue(
                "$name 必须声明 deleting 参数（路由透传入口）",
                screen.contains("deleting: Boolean = false"),
            )
            val gated = screen.split("enabled = !deleting").size - 1
            assertTrue(
                "$name 删除确认键必须按 deleting 禁用（恰 1 处，实测 $gated）",
                gated == 1,
            )
        }
        val route = readModuleSource(
            "src/main/java/com/rickeal/liquidharness/feature/settings/SettingsRoute.kt",
            "feature-settings/src/main/java/com/rickeal/liquidharness/feature/settings/SettingsRoute.kt",
            "../feature-settings/src/main/java/com/rickeal/liquidharness/feature/settings/SettingsRoute.kt",
        )
        // 路由必须把 state.deleting 透传给两个子屏（各 1 处，缺一 = 守卫失明）。
        val wired = Regex("deleting = state\\.deleting,").findAll(route).count()
        assertTrue(
            "SettingsRoute 必须把 state.deleting 透传给 McpServerListScreen 与 MemoryScreen（2 处，实测 $wired）",
            wired >= 2,
        )
    }

    /** 花括号配平提取函数体（W185 判据同款；声明行末个 '{' 为起点）。 */
    private fun bodyOf(source: String, header: String): String {
        val start = source.indexOf(header)
        assertTrue("找不到「$header」—— 本钉子不得静默跳过", start >= 0)
        val lineEnd = source.indexOf('\n', start).let { if (it < 0) source.length else it }
        val open = source.lastIndexOf('{', lineEnd)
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
        throw AssertionError("「$header」函数体未闭合")
    }

    /** 跨模块源码读：候选含模块相对与仓根两种 cwd 口径（不因工作目录不同静默跳过）。 */
    private fun readModuleSource(vararg candidates: String): String {
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull("源码不可达（已试 ${candidates.toList()}）—— 本钉子不得静默跳过", source)
        return source!!
    }
}
