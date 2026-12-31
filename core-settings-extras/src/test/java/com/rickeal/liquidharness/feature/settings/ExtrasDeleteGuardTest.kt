package com.rickeal.liquidharness.feature.settings

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * W213/W214：Extras 两个子屏（MCP 列表 / 记忆）删除在途守卫的**源码形态判据**（W185 端点两屏同型收口）。
 *
 * `acted` 守卫只防「退场动画期间二次点击」，不防「IO 慢于动画时弹窗已关、重开弹窗再点确认
 * ⇒ delete() 静默早退」。修复 = ViewModel 置在途位（W214：拆成 deletingMcp / deletingMemory 两路
 * 分位并加在途互斥早退；try/finally 收口，viewModelScope 取消也复位）+ 子屏删除确认键
 * `enabled = !deleting` 禁用。
 *
 * 必红变异：
 *  - VM 侧删掉置位 / finally 复位 / 在途早退，或回退共用 deleting 位 ⇒ 对应断言 RED；
 *  - 任一子屏确认键删 `enabled = !deleting` ⇒ 计数 RED；
 *  - 路由任一路回退为 state.deleting ⇒ 按调用块切片断言 RED（全文计数已废除）。
 */
class ExtrasDeleteGuardTest {

    @Test
    fun extrasViewModelMaintainsDeletingFlagInBothDeletePaths() {
        val vm = readModuleSource(
            "src/main/java/com/rickeal/liquidharness/feature/settings/ExtrasViewModel.kt",
            "core-settings-extras/src/main/java/com/rickeal/liquidharness/feature/settings/ExtrasViewModel.kt",
        )
        assertTrue(
            "ExtrasUiState 必须声明 deletingMcp 在途位（默认 false）",
            vm.contains("val deletingMcp: Boolean = false"),
        )
        assertTrue(
            "ExtrasUiState 必须声明 deletingMemory 在途位（默认 false）",
            vm.contains("val deletingMemory: Boolean = false"),
        )
        // 两条删除路径都必须有「置位 → try → finally 复位」形态（各恰一处，防只收口一条路径）。
        for ((header, flag) in listOf(
            "fun deleteMcp(id: String)" to "deletingMcp",
            "fun deleteMemory(title: String)" to "deletingMemory",
        )) {
            val body = bodyOf(vm, header)
            assertTrue(
                "$header 必须先置 $flag = true",
                body.contains("_state.update { it.copy($flag = true) }"),
            )
            assertTrue(
                "$header 必须 try/finally 收口（viewModelScope 取消也复位）",
                body.contains("} finally {") && body.contains("_state.update { it.copy($flag = false) }"),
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
    fun deletePathsUseSeparateInFlightFlags() {
        val vm = readModuleSource(
            "src/main/java/com/rickeal/liquidharness/feature/settings/ExtrasViewModel.kt",
            "core-settings-extras/src/main/java/com/rickeal/liquidharness/feature/settings/ExtrasViewModel.kt",
        )
        assertTrue(
            "W214：ExtrasUiState 必须有 MCP 独立在途位 deletingMcp",
            vm.contains("val deletingMcp: Boolean = false"),
        )
        assertTrue(
            "W214：ExtrasUiState 必须有记忆独立在途位 deletingMemory",
            vm.contains("val deletingMemory: Boolean = false"),
        )
        assertTrue(
            "W214：共用位 deleting 必须已拆分（不得残留 val deleting: Boolean = false）",
            !vm.contains("val deleting: Boolean = false"),
        )
        val mcp = bodyOf(vm, "fun deleteMcp(id: String)")
        val memory = bodyOf(vm, "fun deleteMemory(title: String)")
        // 两路各自「在途互斥早退先于置位」；早退挪到置位后就恒真、删除永久早退。
        assertTrue(
            "deleteMcp 必须含在途互斥早退",
            mcp.contains("if (_state.value.deletingMcp) return@launch"),
        )
        val mcpGuardIdx = mcp.indexOf("if (_state.value.deletingMcp) return@launch")
        val mcpSetIdx = mcp.indexOf("_state.update { it.copy(deletingMcp = true) }")
        assertTrue(
            "deleteMcp 的在途早退必须先于置位 [$mcpGuardIdx,$mcpSetIdx]",
            mcpGuardIdx in 0 until mcpSetIdx,
        )
        assertTrue(
            "deleteMemory 必须含在途互斥早退",
            memory.contains("if (_state.value.deletingMemory) return@launch"),
        )
        val memGuardIdx = memory.indexOf("if (_state.value.deletingMemory) return@launch")
        val memSetIdx = memory.indexOf("_state.update { it.copy(deletingMemory = true) }")
        assertTrue(
            "deleteMemory 的在途早退必须先于置位 [$memGuardIdx,$memSetIdx]",
            memGuardIdx in 0 until memSetIdx,
        )
        // 两函数体互不引用对方字段（防回退共用位）。
        assertTrue("deleteMcp 不得引用 deletingMemory（防回退共用位）", !mcp.contains("deletingMemory"))
        assertTrue("deleteMemory 不得引用 deletingMcp（防回退共用位）", !memory.contains("deletingMcp"))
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
        val route = readRouteSource()
        // W214：路由按 composable 调用块切片（全文计数会被另一条透传掩盖，删一路仍绿）。
        val mcpCall = callArgsOf(route, "McpServerListScreen")
        assertTrue(
            "McpServerListScreen 调用块必须透传 deleting = state.deletingMcp,",
            mcpCall.contains("deleting = state.deletingMcp,"),
        )
        val memoryCall = callArgsOf(route, "MemoryScreen")
        assertTrue(
            "MemoryScreen 调用块必须透传 deleting = state.deletingMemory,",
            memoryCall.contains("deleting = state.deletingMemory,"),
        )
    }

    @Test
    fun routePassesDeletingFlagsPerScreen() {
        val route = readRouteSource()
        val mcpCall = callArgsOf(route, "McpServerListScreen")
        val memoryCall = callArgsOf(route, "MemoryScreen")
        assertTrue(
            "McpServerListScreen 调用块必须透传 deleting = state.deletingMcp,",
            mcpCall.contains("deleting = state.deletingMcp,"),
        )
        assertTrue(
            "MemoryScreen 调用块必须透传 deleting = state.deletingMemory,",
            memoryCall.contains("deleting = state.deletingMemory,"),
        )
        assertTrue(
            "McpServerListScreen 调用块不得透传共用位 state.deleting",
            !mcpCall.contains("deleting = state.deleting,"),
        )
        assertTrue(
            "MemoryScreen 调用块不得透传共用位 state.deleting",
            !memoryCall.contains("deleting = state.deleting,"),
        )
        // 共用位 state.deleting 只留给 EndpointEditScreen（SettingsViewModel 的 state）1 处。
        val legacy = Regex("deleting = state\\.deleting,").findAll(route).count()
        assertTrue(
            "state.deleting 透传只应剩 EndpointEditScreen 1 处（实测 $legacy）",
            legacy == 1,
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

    /** W214：圆括号配平提取 composable 调用的整段实参文本（`callee(` 起点到配平 `)`）。 */
    private fun callArgsOf(source: String, callee: String): String {
        val marker = "$callee("
        val start = source.indexOf(marker)
        assertTrue("找不到「$marker」调用—— 本钉子不得静默跳过", start >= 0)
        val open = start + callee.length
        var depth = 0
        for (i in open until source.length) {
            when (source[i]) {
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth == 0) return source.substring(open, i + 1)
                }
            }
        }
        throw AssertionError("「$marker」调用实参未闭合")
    }

    private fun readRouteSource(): String = readModuleSource(
        "src/main/java/com/rickeal/liquidharness/feature/settings/SettingsRoute.kt",
        "feature-settings/src/main/java/com/rickeal/liquidharness/feature/settings/SettingsRoute.kt",
        "../feature-settings/src/main/java/com/rickeal/liquidharness/feature/settings/SettingsRoute.kt",
    )

    /** 跨模块源码读：候选含模块相对与仓根两种 cwd 口径（不因工作目录不同静默跳过）。 */
    private fun readModuleSource(vararg candidates: String): String {
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull("源码不可达（已试 ${candidates.toList()}）—— 本钉子不得静默跳过", source)
        return source!!
    }
}
