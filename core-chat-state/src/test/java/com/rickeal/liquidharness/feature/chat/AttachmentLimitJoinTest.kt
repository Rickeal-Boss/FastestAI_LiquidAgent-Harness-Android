package com.rickeal.liquidharness.feature.chat

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * W177：附件超上限（[MAX_ATTACHMENTS] = 4）必须给用户可见错误（源码钉）。
 *
 * ## 为什么只能是源码钉
 *
 * `ConversationOps` 需要 `AppContainer`（Android Context / Keystore / 文件目录），JVM 侧
 * 无法实例化（见 `AutoCompactDiagnosticsTest` 类头）；`add` 还是 private，唯一入口
 * `attachImage` / `attachText` 依赖 `AttachmentImporter`（Android URI 解析）。
 * 按仓内源码钉惯例（`McpSyncIoDispatchTest` 同款）：钉 `add` 函数体内的「超限 ⇒
 * `errorMessage = ATTACHMENT_LIMIT`」判定与 ChatErrorPanel / strings.xml 的映射闭环。
 * 变异（超限分支回到静默丢弃 `it`）⇒ 本钉必红。
 *
 * ## 防的失真
 *
 * 修前超限分支直接 `it`（丢弃第 5 张图、无提示无账）——「点了没反应」类缺陷，
 * 与 W125 P3-3（菜单出现但点击静默早退）同型。上限 4 条的理由不变：
 * 单次请求的附件 token 不得吃掉正文预算。
 */
class AttachmentLimitJoinTest {

    @Test
    fun overLimitAttachmentSetsVisibleErrorInsteadOfSilentDrop() {
        val body = functionBody("private fun add")
        assertTrue(
            "add 的超限分支必须置 errorMessage = ATTACHMENT_LIMIT（静默丢弃 = 点了没反应；" +
                "回到 it = 变异必红）",
            body.contains("errorMessage = ATTACHMENT_LIMIT"),
        )
        assertTrue(
            "超限判定必须以 MAX_ATTACHMENTS 为界（上限常量不得被绕开）",
            body.contains("MAX_ATTACHMENTS"),
        )
    }

    /** 错误码常量存在且为固定 ASCII 码（ChatErrorPanel when 的 key，字面量漂移 = 永远走 generic）。 */
    @Test
    fun attachmentLimitConstantIsStableAsciiCode() {
        val vm = readSource("core-chat-state/src/main/java/com/rickeal/liquidharness/feature/chat/ChatViewModel.kt")
        assertTrue(
            "ATTACHMENT_LIMIT 常量必须定义在 ChatViewModel.kt（与 NO_ENDPOINT 同区）",
            vm.contains("const val ATTACHMENT_LIMIT = \"attachment limit reached\""),
        )
    }

    /** UI 映射闭环：ChatErrorPanel when 分支 + strings.xml 文案，缺一则错误码上屏成原始 ASCII。 */
    @Test
    fun errorPanelMapsAttachmentLimitToLocalisedCopy() {
        val panel = readSource("feature-chat/src/main/java/com/rickeal/liquidharness/feature/chat/ChatErrorPanel.kt")
        assertTrue(
            "ChatErrorPanel 必须映射 ATTACHMENT_LIMIT 到 chat_error_attachment_limit",
            panel.contains("ATTACHMENT_LIMIT -> stringResource(R.string.chat_error_attachment_limit)"),
        )
        val strings = readSource("feature-chat/src/main/res/values/strings.xml")
        assertTrue(
            "strings.xml 必须提供 chat_error_attachment_limit 文案",
            strings.contains("chat_error_attachment_limit"),
        )
    }

    private fun functionBody(header: String): String {
        val source = readSource("core-chat-state/src/main/java/com/rickeal/liquidharness/feature/chat/ConversationOps.kt")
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

    /**
     * 跨模块源码读：路径一律**仓根相对**；测试 JVM 的 cwd 可能是模块目录（补 `../`）
     * 或仓根（原样）。两种口径都试，全不命中才失败（本钉子不得静默跳过）。
     */
    private fun readSource(rel: String): String {
        val candidates = listOf("../$rel", rel)
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull("源码不可达（已试 $candidates）—— 本钉子不得静默跳过", source)
        return source!!
    }
}
