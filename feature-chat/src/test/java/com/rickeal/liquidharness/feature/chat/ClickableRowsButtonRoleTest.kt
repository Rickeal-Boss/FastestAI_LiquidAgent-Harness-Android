package com.rickeal.liquidharness.feature.chat

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * W148-F1 a11y 收尾：其余可点击文本行必须带 `role = Role.Button`（W147-F1 同类——
 * SkillMentionPanel / OverflowItem 已修，本波补完气泡操作行 / 工具轨迹组卡 / 端点抽屉四行，
 * 与 ConversationDrawer.DrawerEntryRow 同一口径）。与 AttachMenuLiquidPopupTest 同族源码钉。
 *
 * 必红变异（各自一条）：对应文件任一 `role = Role.Button` 被删 ⇒ 计数不等于期望 ⇒ RED。
 * 判别力边界（如实声明）：文本形态抓不到「等价重排」；TalkBack 实听由真机验收兜底
 * （本机无 TalkBack 环境，⛔vacuous 如实记）。
 */
class ClickableRowsButtonRoleTest {

    /** Gradle 单测工作目录 = 模块目录；IDE 里可能是仓库根 —— 候选按序试，全不可达则判红。 */
    private fun countButtonRoles(fileName: String, needle: String = "role = Role.Button"): Int {
        val relative = "src/main/java/com/rickeal/liquidharness/feature/chat/$fileName"
        // W203 拆分：ToolTraceGroup.kt 迁 :core-settings-extras 同款诊断域模块 :core-diagnostics
        //（包名保留 feature.chat）⇒ 候选补新模块两种 cwd 口径。
        val file = listOf(
            File(relative),
            File("feature-chat/$relative"),
            File("../core-diagnostics/$relative"),
            File("core-diagnostics/$relative"),
        ).firstOrNull { it.isFile }
        val source = assertNotNull(file, "$fileName 源码不可达——本钉子不得静默跳过")
        return needle.toRegex().findAll(source.readText()).count()
    }

    @Test
    fun bubbleCopyActionHasButtonRole() {
        // ChatBubble.kt 唯一 clickable = BubbleCopyAction（复制 / 检查 JSON 共用）。
        // 本文件 core.model.Role（对话角色）已被占用 ⇒ compose Role 以 A11yRole 别名导入。
        assertEquals(1, countButtonRoles("ChatBubble.kt", "role = A11yRole.Button"))
    }

    @Test
    fun traceGroupCardHasButtonRole() {
        // ToolTraceGroup.kt 唯一 clickable = ChatTraceGroupCard（展开/收起组卡）。
        assertEquals(1, countButtonRoles("ToolTraceGroup.kt"))
    }

    @Test
    fun endpointSheetRowsHaveButtonRole() {
        // ModelEndpointSheet.kt 四处：EndpointRow / ConfigEntryRow / CapExpandRow 头行 / 档位行。
        assertEquals(4, countButtonRoles("ModelEndpointSheet.kt"))
    }
}
