package com.rickeal.liquidharness.feature.chat

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * W170：流式跟随的目标 index 必须用**计算值**，不得读 `layoutInfo.totalItemsCount`。
 *
 * 真机坐实的首帧缺陷：`LaunchedEffect(isStreaming, streamingLength)` 首跑发生在
 * streaming item 刚进组合、布局尚未跑的窗口 —— `layoutInfo.totalItemsCount` 还是
 * 旧值（不含 streaming item）⇒ 首帧 scrollToItem 滚到旧最后一项，流式气泡落在
 * 视口外，要等 120ms 后第一次 flush 才自愈（用户感知：点发送后不贴底、再跳一下）。
 *
 * 修复：streaming item 恒为 LazyColumn 最后一个 item（divider + visible 之后），
 * index 在组合期即可计算，不依赖布局快照。
 *
 * 必红变异：把 `dividerItems + visible.size` 换回 `layoutInfo.totalItemsCount - 1`
 * ⇒ 正控红；删除 `visible` 的 remember（有压缩区时每次 flush 重跑 filterIndexed）
 * ⇒ 形态断言红。
 *
 * 判别力边界（如实声明）：文本形态抓不到「等价重排」；行为面由真机判据兜底
 * （点发送后首帧流式气泡必须可见，无需等第一次 flush）。
 */
class ChatStreamingFollowTest {

    private fun readSource(): String {
        val candidates = listOf(
            "src/main/java/com/rickeal/liquidharness/feature/chat/ChatMessageList.kt",
            "feature-chat/src/main/java/com/rickeal/liquidharness/feature/chat/ChatMessageList.kt",
        )
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "ChatMessageList.kt 源码不可达（已试 $candidates）—— 本钉子不得静默跳过")
        return source!!
    }

    @Test
    fun streamingFollowUsesComputedIndexNotLayoutSnapshot() {
        val source = readSource()
        // 正控：流式跟随块必须存在，且目标 index 是计算值（streaming item 恒在最后）。
        val followIdx = source.indexOf("LaunchedEffect(isStreaming, streamingLength)")
        assertTrue(followIdx > 0, "流式跟随 LaunchedEffect 必须存在")
        val block = source.substring(followIdx)
        assertTrue(
            block.contains("val targetIndex = dividerItems + visible.size"),
            "流式跟随必须用计算 index（dividerItems + visible.size）；读 layoutInfo 首帧不贴底",
        )
        // 负控：布局快照读法不得复活（旧实现首帧滚到旧最后一项）。
        assertFalse(
            block.contains("layoutInfo.totalItemsCount"),
            "流式跟随不得读 layoutInfo.totalItemsCount（布局未完成时是旧值 ⇒ 首帧不贴底）",
        )
        // 滚动必须是瞬时 scrollToItem（animateScrollToItem 会在 120ms flush 下堆一串取消的动画）。
        assertTrue(
            block.contains("scrollToItem(targetIndex, scrollOffset = SCROLL_TO_TAIL_SLACK)"),
            "流式跟随必须用瞬时 scrollToItem + SCROLL_TO_TAIL_SLACK",
        )
        assertTrue(block.contains("if (!atBottom || listState.isScrollInProgress) return@LaunchedEffect"), "用户拖拽/fling 在途时流式 flush 不得抢 scroll MutateMutex")
    }

    @Test
    fun visibleFilterIsMemoized() {
        val source = readSource()
        // 正控：压缩区过滤必须 remember（有压缩区时每 120ms flush 重组都重跑 filterIndexed）。
        assertTrue(
            source.contains("remember(bubbles, droppedRange, compressedExpanded)"),
            "visible 过滤必须 remember(bubbles, droppedRange, compressedExpanded)",
        )
        // 负控：组合体内裸 filterIndexed 不得复活。
        assertFalse(
            source.contains("val visible = if (droppedRange"),
            "visible 不得在组合体内裸计算（无 remember = 每次 flush 重跑 filterIndexed）",
        )
    }
}
