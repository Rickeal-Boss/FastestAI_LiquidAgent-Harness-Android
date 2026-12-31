package com.rickeal.liquidharness.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
 *
 * W215 P3-1 收口：扫描 B 由「两个固定文案键」泛化到「delete 语义文案键（资源键或字面量）」，
 * 新文件内联 `LiquidDialog` + 新 delete 文案键（第三种形态）不再漏扫；扫描 C 由文件集合改为
 * 每文件调用点计数（AppNavHost ×1 / SwitchDialogs ×2），白名单文件新增第二个调用点即判红。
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

    /** 扫描 B 泛化谓词之一：delete 语义资源键（如 `R.string.settings_foo_delete_title`）。 */
    private val deleteKeyRegex =
        Regex("""R\.string\.[A-Za-z0-9_]*delete[A-Za-z0-9_]*""", RegexOption.IGNORE_CASE)

    /** 扫描 B 泛化谓词之二：含 delete 的字符串字面量（硬编码文案形态）。 */
    private val deleteLiteralRegex =
        Regex("\"[^\"]*delete[^\"]*\"", RegexOption.IGNORE_CASE)

    /** 扫描 C 调用点匹配器：每次 `AlertDialog(` 出现计 1。 */
    private val alertDialogCallRegex = Regex("""AlertDialog\(""")

    /**
     * 扫描 B 泛化命中：文件含 `LiquidDialog(` 调用且含 delete 语义文案键（不限旧的两个固定键）。
     * 只认资源键引用与字符串字面量，不认注释/标识符 —— 共享组件 `GlassConfirmDialog.kt`
     * 仅在 KDoc 里出现 `delete()` 字样，不应命中；调用方另按文件名排除该组件本体。
     */
    private fun scanBHit(src: String): Boolean =
        src.contains("LiquidDialog(") &&
            (deleteKeyRegex.containsMatchIn(src) || deleteLiteralRegex.containsMatchIn(src))

    /** 扫描 B 命中文件集合：排除共享对话框组件本体 `GlassConfirmDialog.kt`。 */
    private fun inlineDeleteDialogNames(files: List<File>): Set<String> =
        files
            .filter { it.name != "GlassConfirmDialog.kt" && scanBHit(it.readText()) }
            .map { it.name }
            .toSet()

    /** 扫描 C 调用点计数：同文件多个 `AlertDialog(` 调用点会叠加。 */
    private fun alertDialogCallCount(src: String): Int =
        alertDialogCallRegex.findAll(src).count()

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

        // 扫描 B：内联 LiquidDialog 删除确认（W215 泛化：含 LiquidDialog( 且含 delete 语义文案键，
        // 排除共享组件本体 GlassConfirmDialog.kt —— 其 delete 仅在 KDoc 注释里）。
        val inlineDeleteDialogs = inlineDeleteDialogNames(mainKtFiles)
        assertEquals(
            "内联删除确认弹窗（LiquidDialog + delete 语义文案键）必须恰为记忆 / MCP / 沙箱三屏" +
                "（实测 $inlineDeleteDialogs）",
            setOf("MemoryScreen.kt", "McpServerListScreen.kt", "SandboxFilesScreen.kt"),
            inlineDeleteDialogs,
        )

        // 扫描 C：Material3 AlertDialog 绊线（W212 审查席要求；W215 改按调用点计数）——
        // UsageScreen 病种不许复发，白名单文件新增第二个调用点同样判红。
        // 现役白名单：AppNavHost（1 处，会话恢复/丢弃裁决，历史形态豁免）、
        // SwitchDialogs（2 处，切换确认，非删除型）。
        val alertCallCounts = mainKtFiles
            .map { it.name to alertDialogCallCount(it.readText()) }
            .filter { it.second > 0 }
            .toMap()
        assertEquals(
            "Material3 AlertDialog 只能留在白名单 {AppNavHost×1, SwitchDialogs×2} 且调用点计数须钉死；" +
                "新增破坏性弹窗须并入 GlassConfirmDialog 并进清单（实测 $alertCallCounts）",
            mapOf("AppNavHost.kt" to 1, "SwitchDialogs.kt" to 2),
            alertCallCounts,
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

    @Test
    fun scanBGeneralizesToThirdFormDeleteCopyKey() {
        // 正控：新文件内联 LiquidDialog + 未登记的新 delete 文案键（第三种形态）必须命中。
        val thirdForm = """
            LiquidDialog(
                onDismissRequest = { pending = null },
                title = stringResource(R.string.settings_widget_delete_title),
                subtitle = stringResource(R.string.settings_widget_delete_message),
                confirmText = stringResource(R.string.settings_widget_delete_confirm),
            )
        """.trimIndent()
        assertTrue("新 delete 文案键的 LiquidDialog 文件必须被扫描 B 命中", scanBHit(thirdForm))

        // 正控：硬编码 delete 字面量同样命中。
        assertTrue(
            "含 delete 字面量的 LiquidDialog 文件必须被扫描 B 命中",
            scanBHit("""LiquidDialog(title = "Delete this item?")"""),
        )

        // 负控：LiquidDialog + 非删除文案键不得命中。
        assertFalse(
            "不含 delete 语义的 LiquidDialog 文件不得被扫描 B 命中",
            scanBHit("""LiquidDialog(title = stringResource(R.string.settings_mcp_save_title))"""),
        )

        // 负控：共享组件本体形态（delete 只出现在 KDoc 注释 / 标识符里）不得命中。
        assertFalse(
            "KDoc 里的 delete() 字样不得触发扫描 B",
            scanBHit("""/** 删除在途：delete() 静默早退 */ LiquidDialog(onDismissRequest = {})"""),
        )
    }

    @Test
    fun scanCPinsAlertDialogCallCounts() {
        // 正控：每个 AlertDialog( 调用点各计 1，同文件多调用点叠加。
        assertEquals(0, alertDialogCallCount("GlassConfirmDialog(onConfirm = {})"))
        assertEquals(1, alertDialogCallCount("AlertDialog(onDismissRequest = {})"))
        assertEquals(2, alertDialogCallCount("AlertDialog(a)\nAlertDialog(b)"))

        // 负控：向白名单文件注入第二个调用点 ⇒ 计数 2 ≠ AppNavHost 基线 1，主断言必红。
        val injected = "AlertDialog(onDismissRequest = {})\nAlertDialog(onDismissRequest = {})"
        assertTrue(
            "白名单文件新增第二调用点必须计数超基线（AppNavHost 基线 1）",
            alertDialogCallCount(injected) != 1,
        )

        // 真树实算：钉住现役每文件调用点计数（AppNavHost=1 / SwitchDialogs=2）。
        val byName = mainKotlinFiles(repoRoot()).associateBy { it.name }
        assertNotNull("AppNavHost.kt 必须存在", byName["AppNavHost.kt"])
        assertNotNull("SwitchDialogs.kt 必须存在", byName["SwitchDialogs.kt"])
        assertEquals(1, alertDialogCallCount(byName.getValue("AppNavHost.kt").readText()))
        assertEquals(2, alertDialogCallCount(byName.getValue("SwitchDialogs.kt").readText()))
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
