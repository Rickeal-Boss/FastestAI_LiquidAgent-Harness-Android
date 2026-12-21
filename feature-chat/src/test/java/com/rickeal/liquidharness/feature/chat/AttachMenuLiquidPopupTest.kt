package com.rickeal.liquidharness.feature.chat

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * W140 D：附件菜单换壳 [LiquidPopup]（向上展开）的**源码形态**判据 —— 与
 * PressOnlyZeroHitTest / CapExpandRowStructureTest 同族。
 *
 * 必红变异（各自一条）：
 *  - 任一形态锚点被删（`placeAboveAnchor = true` / `focusable = true` / `panelModifier` /
 *    `liquidTriggerFx` / `onGloballyPositioned` / `visible = expanded && items.isNotEmpty()`）⇒ RED；
 *  - 残留 `DropdownMenu` 旧壳 ⇒ 用例 1 RED；
 *  - `OverflowItem` 退回 `private`（附件菜单跨函数复用不到）⇒ 用例 1 RED；
 *  - 锚点改到点击时取一次（`onGloballyPositioned` 落到 `LiquidPopup(` 之后 / 删掉）⇒ 用例 2 RED。
 *
 * 判别力边界（如实声明）：文本形态抓不到「等价重排」与真实浮层观感；
 * 视觉 / 返回键 / 键盘弹起跟随由真机验收兜底。
 */
class AttachMenuLiquidPopupTest {

    /** Gradle 单测工作目录 = 模块目录；IDE 里可能是仓库根 —— 候选按序试，全不可达则判红。 */
    private fun readChatSource(relative: String): String {
        val file = listOf(File(relative), File("feature-chat/$relative")).firstOrNull { it.isFile }
        val source = assertNotNull(file, "$relative 源码不可达——本钉子不得静默跳过")
        return source.readText()
    }

    @Test
    fun attachMenuUsesLiquidPopupAndForbidsDropdownMenu() {
        val inputBar = readChatSource("src/main/java/com/rickeal/liquidharness/feature/chat/ChatInputBar.kt")
        assertTrue(inputBar.contains("LiquidPopup("), "附件菜单必须改用 LiquidPopup 壳")
        assertTrue(inputBar.contains("placeAboveAnchor = true"), "附件菜单必须向上展开（placeAboveAnchor）")
        assertTrue(inputBar.contains("focusable = true"), "附件菜单必须抢焦点（返回键先关菜单）")
        assertTrue(inputBar.contains("panelModifier = Modifier.width(240.dp)"), "面板宽 240dp（与溢出菜单同档）")
        assertTrue(inputBar.contains("liquidTriggerFx(active = expanded)"), "触发钮须挂开合反馈（W134/C1 同款）")
        assertTrue(inputBar.contains("onGloballyPositioned"), "锚点须由布局回调实测")
        assertFalse(inputBar.contains("DropdownMenu"), "不得再残留 M3 DropdownMenu 旧壳")
        val topBar = readChatSource("src/main/java/com/rickeal/liquidharness/feature/chat/ChatTopBar.kt")
        assertTrue(topBar.contains("internal fun OverflowItem("), "OverflowItem 须同包可见（附件菜单复用）")
    }

    @Test
    fun overflowItemsHaveButtonRole() {
        // W147-F1 a11y：溢出菜单条目 clickable 必须带 role = Role.Button（TalkBack 念「按钮」；
        // 与 ConversationDrawer.DrawerEntryRow 同一口径）。变异删 role 必红。
        val topBar = readChatSource("src/main/java/com/rickeal/liquidharness/feature/chat/ChatTopBar.kt")
        val fnIdx = topBar.indexOf("internal fun OverflowItem(")
        assertTrue(fnIdx > 0, "OverflowItem 必须存在")
        val nextFn = topBar.indexOf("private fun", fnIdx)
        val body = topBar.substring(fnIdx, if (nextFn > fnIdx) nextFn else topBar.length)
        assertTrue(
            body.contains("role = Role.Button"),
            "溢出菜单条目必须 clickable(role = Role.Button)（无 role = TalkBack 无角色必红）",
        )
    }

    @Test
    fun attachMenuSkipsPopupWhenEmptyAndKeepsAnchorUpdated() {
        val inputBar = readChatSource("src/main/java/com/rickeal/liquidharness/feature/chat/ChatInputBar.kt")
        assertTrue(inputBar.contains("visible = expanded && items.isNotEmpty()"), "空菜单不得弹出面板")
        assertTrue(inputBar.contains("onClick = { if (items.isNotEmpty()) onExpand() }"), "空菜单点击不得展开")
        assertTrue(inputBar.contains("chat_attach_locked"), "locked 态入口文案须保留（不静默隐藏入口）")
        val anchorIdx = inputBar.indexOf("onGloballyPositioned")
        val popupIdx = inputBar.indexOf("LiquidPopup(")
        assertTrue(anchorIdx > 0, "触发钮须 onGloballyPositioned 实测锚点")
        assertTrue(popupIdx > anchorIdx, "锚点更新须挂在触发钮 modifier 上、先于 LiquidPopup 调用")
    }
}
