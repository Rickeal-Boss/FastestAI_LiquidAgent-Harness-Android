package com.rickeal.liquidharness.feature.chat

import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.LandscapeContentMaxWidth
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * W140 A 横屏限宽判据（横屏 COMPACT 本机不可达 ⇒ JVM 判据兜底，真机档位登记「未定档」）：
 *  - 档位值钉死 [LandscapeContentMaxWidth] == 520dp（防随手漂移）；
 *  - 顶部页签条（AppScaffold）、空态卡（ChatMessageList）与输入栏（ChatInputBar）必须真的挂上该限宽。
 *
 * W141 P2（A×C 交叉）：ChatBottomArea 三段状态行（StatusLine / 用量 / 上下文 meter）原先
 * `fillMaxWidth` 贴屏幕右缘，与 520dp 居中输入栏错位 ⇒ 整个 `ChatBottomArea` 包进同一限宽列。
 *
 * 必红形态：删 `.widthIn(max = LandscapeContentMaxWidth)` 或换成 `widthIn(max = 999.dp)`
 * ⇒ `indexOf` 取不到 / 顺序失配 ⇒ 本条 RED。
 * 判别力边界：文本形态抓不到「等价重排」（如限宽改到外层容器），视觉效果由真机横屏截图验收兜底。
 */
class ChatContentWidthTest {

    /** Gradle 单测工作目录 = 模块目录；IDE 里可能是仓库根 —— 候选按序试，全不可达则判红。 */
    private fun readSource(vararg candidates: String): String {
        val file = candidates.map { File(it) }.firstOrNull { it.isFile }
        val source = assertNotNull(file, "${candidates.joinToString(" / ")} 源码不可达——本钉子不得静默跳过")
        return source.readText()
    }

    @Test
    fun landscapeContentMaxWidthPinned() {
        // 独立常量档：候选 480/520dp，当前裁定 520dp（钉死防漂移）。
        assertEquals(520.dp, LandscapeContentMaxWidth)
    }

    @Test
    fun topTabBarAndEmptyStateUseWidthLimit() {
        val appScaffold = readSource(
            "../app/src/main/java/com/rickeal/liquidharness/ui/AppScaffold.kt",
            "app/src/main/java/com/rickeal/liquidharness/ui/AppScaffold.kt",
        )
        val alignIdx = appScaffold.indexOf(".align(Alignment.TopCenter)")
        val widthIdx = appScaffold.indexOf(".widthIn(max = LandscapeContentMaxWidth)")
        val fillIdx = appScaffold.indexOf(".fillMaxWidth()")
        assertTrue(alignIdx > 0, "Top 页签条必须 align(Alignment.TopCenter)")
        assertTrue(widthIdx > alignIdx, "页签条限宽必须写在 .align(Alignment.TopCenter) 之后")
        assertTrue(fillIdx > widthIdx, "页签条限宽必须先于 .fillMaxWidth()（否则被外层 fill 拉满）")

        val chatList = readSource(
            "src/main/java/com/rickeal/liquidharness/feature/chat/ChatMessageList.kt",
            "feature-chat/src/main/java/com/rickeal/liquidharness/feature/chat/ChatMessageList.kt",
        )
        val emptyIdx = chatList.indexOf("GlassEmptyState(")
        assertTrue(emptyIdx > 0, "GlassEmptyState 调用必须存在")
        val emptyWidthIdx = chatList.indexOf("modifier = Modifier.widthIn(max = LandscapeContentMaxWidth)")
        assertTrue(emptyWidthIdx > emptyIdx, "空态卡限宽必须作为 modifier 传给 GlassEmptyState(")
    }

    /** W140 批3（A）：输入栏限宽（ChatInputBar 顶层 Column）+ ChatInputSlot 列水平居中。 */
    @Test
    fun inputBarUsesWidthLimitAndIsCentered() {
        val inputBar = readSource(
            "src/main/java/com/rickeal/liquidharness/feature/chat/ChatInputBar.kt",
            "feature-chat/src/main/java/com/rickeal/liquidharness/feature/chat/ChatInputBar.kt",
        )
        val columnIdx = inputBar.indexOf("Column(modifier = modifier")
        val widthIdx = inputBar.indexOf("widthIn(max = LandscapeContentMaxWidth)")
        assertTrue(columnIdx > 0, "ChatInputBar 顶层 Column 必须存在")
        assertTrue(widthIdx > columnIdx, "输入栏限宽必须挂在顶层 Column 上（widthIn(max = LandscapeContentMaxWidth)）")
        val slot = readSource(
            "src/main/java/com/rickeal/liquidharness/feature/chat/ChatInputSlot.kt",
            "feature-chat/src/main/java/com/rickeal/liquidharness/feature/chat/ChatInputSlot.kt",
        )
        assertTrue(
            slot.contains("horizontalAlignment = Alignment.CenterHorizontally"),
            "ChatInputSlot 的 Column 必须水平居中（限宽后居中，竖屏 360dp < 520 不变）",
        )
    }

    /** W141 P2：ChatBottomArea 三段状态行与输入栏共用同一 520dp 居中列（宽屏下 chip 不贴屏幕右缘）。 */
    @Test
    fun bottomStatusRowsShareWidthLimitColumn() {
        val slot = readSource(
            "src/main/java/com/rickeal/liquidharness/feature/chat/ChatInputSlot.kt",
            "feature-chat/src/main/java/com/rickeal/liquidharness/feature/chat/ChatInputSlot.kt",
        )
        val wrapIdx = slot.indexOf(
            "Column(modifier = Modifier.widthIn(max = LandscapeContentMaxWidth).fillMaxWidth())",
        )
        val bottomIdx = slot.indexOf("ChatBottomArea(")
        assertTrue(wrapIdx > 0, "ChatBottomArea 必须包在 520dp 限宽列内（删包层必红）")
        assertTrue(bottomIdx > wrapIdx, "ChatBottomArea 必须是该限宽列的子节点（改顺序必红）")
        assertTrue(
            slot.contains("horizontalAlignment = Alignment.CenterHorizontally"),
            "外层列必须水平居中（宽屏下 520dp 列居中；竖屏 360dp < 520 不变）",
        )
    }

    /** W142 F2：等待态秒数两位空格补位（9→" 9"）——位数进位时 chip 宽度不跳。删 `$2` 补位必红。 */
    @Test
    fun waitingStatusSecondsAreWidthPadded() {
        val strings = readSource(
            "src/main/res/values/strings.xml",
            "feature-chat/src/main/res/values/strings.xml",
        )
        assertTrue(
            strings.contains(">正在等待模型响应… %1\$2ds<"),
            "chat_status_waiting 秒数必须 %1\$2ds 空格补位到 2 位（逐秒跳宽 = chip 抖动根因）",
        )
    }

    /** W142 F2：等待文案用等宽数字（tnum）——个位/十位数字同宽，补位后总宽恒定。删 tnum 必红。 */
    @Test
    fun waitingStatusUsesTabularFigures() {
        val screen = readSource(
            "src/main/java/com/rickeal/liquidharness/feature/chat/ChatScreen.kt",
            "feature-chat/src/main/java/com/rickeal/liquidharness/feature/chat/ChatScreen.kt",
        )
        val statusIdx = screen.indexOf("private fun StatusLine")
        val tnumIdx = screen.indexOf("fontFeatureSettings = \"tnum\"")
        assertTrue(tnumIdx > statusIdx, "StatusLine 文本必须开 tnum 等宽数字（删 copy(fontFeatureSettings) 必红）")
        val usageIdx = screen.indexOf("state.usageLabel")
        assertTrue(
            usageIdx < 0 || screen.indexOf("fontFeatureSettings = \"tnum\"", usageIdx) < 0 ||
                screen.indexOf("fontFeatureSettings = \"tnum\"") == tnumIdx,
            "tnum 只加在 StatusLine（用量行不逐秒变化，不加）",
        )
    }

    /**
     * W142 F3：附件条删除钮必须半悬空在缩略图右上角（圆心落角上）。整钮叠在 TopEnd
     * 会盖住缩略图 / 附件名 chip 内容（外审「压角」）。删 offset 或改回纯 TopEnd 必红。
     */
    @Test
    fun attachmentDeleteButtonIsCornerBadge() {
        val bar = readSource(
            "src/main/java/com/rickeal/liquidharness/feature/chat/ChatInputBar.kt",
            "feature-chat/src/main/java/com/rickeal/liquidharness/feature/chat/ChatInputBar.kt",
        )
        val stripIdx = bar.indexOf("private fun AttachmentStrip")
        val offsetIdx = bar.indexOf(".offset(x = 8.dp, y = (-8.dp))")
        assertTrue(offsetIdx > stripIdx, "删除钮必须带 offset(x=8dp, y=-8dp) 半悬空（删 offset 必红）")
        val alignIdx = bar.indexOf("Alignment.TopEnd).offset", stripIdx)
        assertTrue(alignIdx > stripIdx, "删除钮必须仍锚 TopEnd 后再 offset（改锚点必红）")
        assertTrue(
            bar.contains("padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 6.dp)"),
            "附件条顶部必须留 10dp 让位（悬空半钮不得被裁/被压）",
        )
    }

    /**
     * W162：用量行与上下文行合并为同一右对齐 Row（用户点名排版优化——输入栏上方
     * 「状态 / 用量 / 上下文」三行竖排太占空间）。合并后最多两行：状态（有才出现）+ 用量·上下文。
     *
     * 必红形态：拆回两行（Row 里的 `spacedBy(8.dp, Alignment.End)` 或 `ChatContextMeter(` 调用
     * 被挪出 Row）⇒ indexOf 失配必红；`ChatContextMeter` 重新自带 `fillMaxWidth` 整行容器
     * （三行竖排回潮）同样必红。判别力边界：文本形态抓不到等价重排（如改用 Box 对齐），
     * 视觉效果由真机截图验收兜底。
     */
    @Test
    fun usageAndContextShareSingleRow() {
        val screen = readSource(
            "src/main/java/com/rickeal/liquidharness/feature/chat/ChatScreen.kt",
            "feature-chat/src/main/java/com/rickeal/liquidharness/feature/chat/ChatScreen.kt",
        )
        val areaIdx = screen.indexOf("internal fun ChatBottomArea")
        val inputIdx = screen.indexOf("ChatInputBar(", areaIdx)
        assertTrue(areaIdx > 0 && inputIdx > areaIdx, "ChatBottomArea 必须存在且先于 ChatInputBar 调用")
        val area = screen.substring(areaIdx, inputIdx)
        val rowIdx = area.indexOf("Arrangement.spacedBy(8.dp, Alignment.End)")
        assertTrue(rowIdx > 0, "用量与上下文必须合并进同一右对齐 Row（spacedBy(8.dp, End)）")
        assertTrue(area.indexOf("text = usage", rowIdx) > rowIdx, "用量 Text 必须在该 Row 内")
        assertTrue(area.indexOf("ChatContextMeter(", rowIdx) > rowIdx, "上下文 meter 必须在该 Row 内")
        assertTrue(
            area.indexOf("weight(1f, fill = false)", rowIdx) > rowIdx,
            "用量 Text 必须可收缩（weight fill=false + Ellipsis），cache 段最长时不挤掉上下文 chip",
        )
        val meter = readSource(
            "src/main/java/com/rickeal/liquidharness/feature/chat/ChatContextMeter.kt",
            "feature-chat/src/main/java/com/rickeal/liquidharness/feature/chat/ChatContextMeter.kt",
        )
        assertTrue(
            !meter.contains("fillMaxWidth"),
            "ChatContextMeter 不得再自带整行容器（fillMaxWidth = 三行竖排回潮）",
        )
    }
}
