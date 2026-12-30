package com.rickeal.liquidharness.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * W212：破坏性确认弹窗清单判据（用户裁决 A）。
 *
 * 「破坏性动作必须有二次确认」是本仓硬纪律，但确认弹窗有两种形态：共享
 * `GlassConfirmDialog`（端点两屏 + 用量屏）与内联 `LiquidDialog`（记忆 / MCP / 沙箱三屏）。
 * 本钉子把**全树**的确认弹窗调用点钉成一份 6 项清单：
 * 新增破坏性弹窗而不登记 ⇒ 扫描差集非空即红；误用裸 `AlertDialog` 之类则会表现为
 * 扫描 A/B 集合缺项（清单项必须仍真实含对应弹窗调用）。
 *
 * 非删除型弹窗不得误伤：`ChatErrorPanel`（非弹窗）与 `SwitchDialogs`（非删除型）不在两个扫描面内。
 */
class DestructiveConfirmInventoryTest {

    /** 破坏性确认弹窗清单（用户裁决 A）：文件名 → 期望的弹窗形态标记。 */
    private val inventory = listOf(
        "EndpointListScreen.kt" to "GlassConfirmDialog",
        "EndpointEditScreen.kt" to "GlassConfirmDialog",
        "UsageScreen.kt" to "GlassConfirmDialog",
        "MemoryScreen.kt" to "LiquidDialog",
        "McpServerListScreen.kt" to "LiquidDialog",
        "SandboxFilesScreen.kt" to "LiquidDialog",
    )

    @Test
    fun destructiveConfirmDialogsAreAllRegisteredInTheInventory() {
        val root = repoRoot()
        val mainKtFiles = mainKotlinFiles(root)
        assertTrue("未找到任何 */src/main/**/*.kt（root=${root.absolutePath}）", mainKtFiles.isNotEmpty())

        // 扫描 A：共享 GlassConfirmDialog 调用点（排除组件自身定义）。
        val glassCallers = mainKtFiles
            .filter { it.name != "GlassConfirmDialog.kt" }
            .filter { it.readText().contains("GlassConfirmDialog(") }
            .map { it.name }
            .toSet()
        assertEquals(
            "共享 GlassConfirmDialog 的调用点必须恰为端点列表 / 端点编辑 / 用量三屏" +
                "（实测 $glassCallers）",
            setOf("EndpointListScreen.kt", "EndpointEditScreen.kt", "UsageScreen.kt"),
            glassCallers,
        )

        // 扫描 B：内联 LiquidDialog 删除确认（同文件含删除文案键）。
        val inlineDeleteDialogs = mainKtFiles
            .filter { f ->
                val src = f.readText()
                src.contains("LiquidDialog(") &&
                    (src.contains("settings_action_delete") || src.contains("sandbox_action_delete"))
            }
            .map { it.name }
            .toSet()
        assertEquals(
            "内联删除确认弹窗（LiquidDialog + 删除文案键）必须恰为记忆 / MCP / 沙箱三屏" +
                "（实测 $inlineDeleteDialogs）",
            setOf("MemoryScreen.kt", "McpServerListScreen.kt", "SandboxFilesScreen.kt"),
            inlineDeleteDialogs,
        )

        // 扫描 C：Material3 AlertDialog 绊线（W212 审查席要求）—— UsageScreen 病种不许复发。
        // 现役仅 AppNavHost（会话恢复/丢弃裁决，历史形态豁免）与 SwitchDialogs（切换确认，非删除型）。
        val alertCallers = mainKtFiles
            .filter { it.readText().contains("AlertDialog(") }
            .map { it.name }
            .toSet()
        assertEquals(
            "Material3 AlertDialog 只能留在白名单 {AppNavHost, SwitchDialogs}；新增破坏性弹窗须并入 " +
                "GlassConfirmDialog 并进清单（实测 $alertCallers）",
            setOf("AppNavHost.kt", "SwitchDialogs.kt"),
            alertCallers,
        )

        // 清单六项必须都真实存在且各自确实含对应弹窗调用。
        val byName = mainKtFiles.associateBy { it.name }
        for ((name, dialog) in inventory) {
            val file = byName[name]
            assertNotNull("清单项 $name 在 */src/main/**/*.kt 中不存在", file)
            assertTrue(
                "清单项 $name 必须确实含 $dialog( 调用",
                file!!.readText().contains("$dialog("),
            )
        }
        assertEquals("清单必须登记 6 项破坏性确认弹窗", 6, inventory.size)

        // 非删除型弹窗不得被误伤。
        assertTrue(
            "ChatErrorPanel（非弹窗）不得被扫描 A/B 命中",
            "ChatErrorPanel.kt" !in glassCallers && "ChatErrorPanel.kt" !in inlineDeleteDialogs,
        )
        assertTrue(
            "SwitchDialogs（非删除型）不得被扫描 A/B 命中",
            "SwitchDialogs.kt" !in glassCallers && "SwitchDialogs.kt" !in inlineDeleteDialogs,
        )
    }

    /** 仓根定位：cwd = feature-settings（`..`）或仓根（`.`）两种口径。 */
    private fun repoRoot(): File {
        val candidates = listOf(File(".."), File(".")).map { it.absoluteFile.normalize() }
        val root = candidates.firstOrNull { File(it, "settings.gradle.kts").isFile }
        assertNotNull("不能定位仓库根（settings.gradle.kts 不在 $candidates 中）", root)
        return root!!
    }

    /** 扫所有模块的 `src/main/**/*.kt`（跳过 build 目录）。 */
    private fun mainKotlinFiles(root: File): List<File> {
        val out = ArrayList<File>()
        root.listFiles()?.forEach { module ->
            val main = File(module, "src/main")
            if (module.isDirectory && module.name != "build" && main.isDirectory) {
                main.walkTopDown()
                    .filter { it.isFile && it.name.endsWith(".kt") }
                    .forEach { out.add(it) }
            }
        }
        return out
    }
}
