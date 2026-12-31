package com.rickeal.liquidharness.feature.tools

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * W213：沙箱页删除在途守卫的**源码形态判据**（MCP / 记忆 / 端点两屏同型收口）。
 *
 * `acted` 守卫只防「退场动画期间二次点击」，不防「IO 慢于动画时弹窗已关、重开弹窗再点确认
 * ⇒ delete() 静默早退」。修复 = [SandboxFilesViewModel.delete] 置 `deleting` 在途位
 * （try/finally 收口，viewModelScope 取消也复位）+ 删除确认键 `enabled = !state.deleting` 禁用。
 *
 * 必红变异：
 *  - VM 侧删掉 `deleting = true` 置位或 finally 复位 ⇒ 对应断言 RED；
 *  - 确认键删 `enabled = !state.deleting` ⇒ 计数 RED。
 */
class SandboxDeleteGuardTest {

    @Test
    fun sandboxViewModelMaintainsDeletingFlagThroughDelete() {
        val dataLayer = readModuleSource(
            "src/main/java/com/rickeal/liquidharness/feature/tools/SandboxFiles.kt",
            "feature-tools/src/main/java/com/rickeal/liquidharness/feature/tools/SandboxFiles.kt",
        )
        assertTrue(
            "SandboxUiState 必须声明 deleting 在途位（默认 false）",
            dataLayer.contains("val deleting: Boolean = false"),
        )
        val body = bodyOf(dataLayer, "fun delete(node: SandboxTreeNode)")
        assertTrue(
            "delete 必须先置 deleting = true",
            body.contains("_state.update { it.copy(deleting = true) }"),
        )
        assertTrue(
            "delete 必须 try/finally 收口（viewModelScope 取消也复位）",
            body.contains("} finally {") && body.contains("_state.update { it.copy(deleting = false) }"),
        )
        val openIdx = body.indexOf("try {")
        val finallyIdx = body.indexOf("} finally {")
        assertTrue(
            "delete 的 finally 必须包住删除主体（try 在前、finally 在后）[$openIdx,$finallyIdx]",
            openIdx in 0 until finallyIdx,
        )
    }

    /** W214：delete 前必须有在途互斥早退，且早退先于置位（防连点 / 重开弹窗二次确认）。 */
    @Test
    fun sandboxDeleteIsInFlightGuarded() {
        val dataLayer = readModuleSource(
            "src/main/java/com/rickeal/liquidharness/feature/tools/SandboxFiles.kt",
            "feature-tools/src/main/java/com/rickeal/liquidharness/feature/tools/SandboxFiles.kt",
        )
        val body = bodyOf(dataLayer, "fun delete(node: SandboxTreeNode)")
        assertTrue(
            "delete 必须含在途互斥早退",
            body.contains("if (_state.value.deleting) return@launch"),
        )
        val guardIdx = body.indexOf("if (_state.value.deleting) return@launch")
        val setIdx = body.indexOf("_state.update { it.copy(deleting = true) }")
        assertTrue(
            "delete 的在途早退必须先于置位 [$guardIdx,$setIdx]",
            guardIdx in 0 until setIdx,
        )
    }

    @Test
    fun sandboxScreenDisablesDeleteConfirmWhileDeleting() {
        val screen = readModuleSource(
            "src/main/java/com/rickeal/liquidharness/feature/tools/SandboxFilesScreen.kt",
            "feature-tools/src/main/java/com/rickeal/liquidharness/feature/tools/SandboxFilesScreen.kt",
        )
        val gated = screen.split("enabled = !state.deleting").size - 1
        assertTrue(
            "删除确认键必须按 state.deleting 禁用（恰 1 处，实测 $gated）",
            gated == 1,
        )
    }

    /** 花括号配平提取函数体（ExtrasDeleteGuardTest 同款；声明行末个 '{' 为起点）。 */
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
