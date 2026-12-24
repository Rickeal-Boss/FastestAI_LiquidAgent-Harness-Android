package com.rickeal.liquidharness.feature.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.GlassBubble
import com.rickeal.liquidharness.core.design.GlassButton
import com.rickeal.liquidharness.core.design.GlassCard
import com.rickeal.liquidharness.core.design.GlassEmptyState
import com.rickeal.liquidharness.core.design.GlassEmptyStateAction
import com.rickeal.liquidharness.core.design.GlassMaterial
import com.rickeal.liquidharness.core.design.LandscapeContentMaxWidth
import com.rickeal.liquidharness.core.design.LocalGlassColors
import com.rickeal.liquidharness.core.design.LocalGlassTokens
import com.rickeal.liquidharness.core.design.WindowHeightClass
import com.rickeal.liquidharness.core.design.rememberWindowSizeClass
import com.rickeal.liquidharness.core.model.Role
import com.rickeal.liquidharness.core.chat.ChatBubble
import com.rickeal.liquidharness.core.chat.ChatUiState
import com.rickeal.liquidharness.core.chat.SessionCompression
import com.rickeal.liquidharness.core.chat.StreamingState
import com.rickeal.liquidharness.core.chat.ToolTrace

/** `scrollToItem` 的 scrollOffset 松量：足够大把列表顶到底（防最新 token 被顶出屏外）。 */
private const val SCROLL_TO_TAIL_SLACK = 1_000_000

/**
 * 消息列表：空态 → 已定稿气泡 →（流式）工具轨迹 + 在途气泡；手动压缩区（W6）顶部插分隔卡、默认收起。
 * 滚动跟随：仅贴底时跟随（derivedStateOf 判定）。
 */
@Composable
fun ChatMessageList(
    bubbles: List<ChatBubble>,
    streaming: StreamingState,
    toolTraces: List<ToolTrace>,
    isStreaming: Boolean,
    hasEndpoint: Boolean,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    compression: SessionCompression? = null,
    onUndoCompress: (() -> Unit)? = null,
    /** W8：定稿气泡是否走 Markdown 渲染（false = 纯文本，现役行为）。单一真值源 = DataStore。 */
    renderMarkdown: Boolean = false,
) {
    val tokens = LocalGlassTokens.current
    val atBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()
            lastVisible == null || lastVisible.index >= info.totalItemsCount - 2
        }
    }
    // 思考块展开态是纯 UI 状态（不进 ChatUiState）：不影响业务判定，进状态机徒增字段。
    val expandedThinking = remember { mutableStateMapOf<String, Boolean>() }
    // 压缩区默认收起；压缩状态一变（新的压缩 / 撤销）就回到默认态。
    var compressedExpanded by remember(compression) { mutableStateOf(false) }
    val cutIndex = remember(bubbles, compression) {
        compression?.let { c -> bubbles.indexOfFirst { it.id == c.droppedFromId } } ?: -1
    }
    // W10/S3：收起视图 = 头锚 + 压缩区之后的气泡（压缩区段隐藏），头锚保序 ⇒ 前缀缓存命中。🔸 R2 待办：分隔卡在列表顶部、与压缩边界错位；改位会把本函数推过 G11（120 行）⇒ 触顶先下沉、UX 顺延。
    val droppedRange = remember(bubbles, compression) {
        compression?.let { c ->
            val from = bubbles.indexOfFirst { it.id == c.droppedFromId }
            val to = bubbles.indexOfFirst { it.id == c.droppedToId }
            if (from < 0 || to < 0 || to < from) null else from..to
        }
    }
    // 分隔卡占一个 item，所有「第几个 item」的换算都要带上它。
    val dividerItems = if (cutIndex >= 0) 1 else 0
    // W170：压缩区过滤 remember —— 每次流式 flush 重组不再重跑 filterIndexed。
    val visible = remember(bubbles, droppedRange, compressedExpanded) {
        if (droppedRange != null && !compressedExpanded) {
            bubbles.filterIndexed { index, _ -> index !in droppedRange }
        } else {
            bubbles
        }
    }
    val streamingLength = streaming.text.length + streaming.reasoning.length

    LaunchedEffect(bubbles.size) {
        val last = bubbles.lastOrNull() ?: return@LaunchedEffect
        val index = visible.lastIndex + dividerItems
        if (index < 0) return@LaunchedEffect
        if (atBottom || last.role == Role.USER) {
            listState.animateScrollToItem(index, scrollOffset = SCROLL_TO_TAIL_SLACK)
        }
    }

    // 流式跟随用瞬时 scrollToItem（flush 120ms 下动画会互相取消）。W170：目标 index 用计算值，
    // 不读布局快照 —— 流式首帧布局未跑，旧值会滚到旧尾项，要等首次 flush 才自愈。
    LaunchedEffect(isStreaming, streamingLength) {
        if (!isStreaming) return@LaunchedEffect
        if (!atBottom || listState.isScrollInProgress) return@LaunchedEffect
        val targetIndex = dividerItems + visible.size
        listState.scrollToItem(targetIndex, scrollOffset = SCROLL_TO_TAIL_SLACK)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(tokens.cardGap),
    ) {
        if (bubbles.isEmpty() && !isStreaming) {
            item(key = "empty") {
                // fillParentMaxHeight 只能在 LazyItemScope 解析 —— item 作用域拼好再下传；W137 U2：横屏（视口 ≈216dp）0.7 档仅 ≈151dp 容不下空态 ⇒ 按钮被裁，改满高 1f。
                val compactHeight = rememberWindowSizeClass().height == WindowHeightClass.COMPACT
                EmptyChat(
                    hasEndpoint = hasEndpoint,
                    onOpenSettings = onOpenSettings,
                    compactHeight = compactHeight,
                    modifier = Modifier.fillParentMaxHeight(if (compactHeight) 1f else 0.7f),
                )
            }
        }
        if (cutIndex >= 0) {
            item(key = "compressed") {
                CompressedDivider(
                    count = compression?.droppedBubbleCount ?: 0,
                    savingTokens = compression?.savingTokens ?: 0,
                    expanded = compressedExpanded,
                    onToggle = { compressedExpanded = !compressedExpanded },
                    onUndo = onUndoCompress,
                )
            }
        }
        items(
            items = visible,
            key = { it.id },
            contentType = { if (it.role == Role.USER) 0 else 1 },
        ) { bubble ->
            ChatBubbleRow(
                bubble = bubble,
                thinkingExpanded = expandedThinking[bubble.id] == true,
                onToggleThinking = {
                    expandedThinking[bubble.id] = expandedThinking[bubble.id] != true
                },
                renderMarkdown = renderMarkdown,
            )
        }
        if (isStreaming) {
            item(key = "streaming", contentType = 1) {
                StreamingTurn(streaming = streaming, toolTraces = toolTraces)
            }
        }
    }
}

/** 手动压缩分隔卡：已压缩 N 条 + 展开/收起 + 撤销。GlassCard(THIN) 而非气泡 —— 它是元信息（一段历史移出请求体），视觉必须更轻，否则用户以为模型说了这句话。 */
@Composable
private fun CompressedDivider(
    count: Int,
    savingTokens: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onUndo: (() -> Unit)?,
) {
    val colors = LocalGlassColors.current
    val tokens = LocalGlassTokens.current
    GlassCard(
        material = GlassMaterial.THIN,
        cornerRadius = tokens.radiusMd,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.chat_compress_separator, count),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onGlassMuted,
            )
            if (savingTokens > 0) {
                Text(
                    text = stringResource(R.string.chat_compress_saving, savingTokens),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onGlassSubtle,
                )
            }
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(tokens.gapSm),
            ) {
                GlassButton(
                    text = stringResource(
                        if (expanded) R.string.chat_compress_collapse else R.string.chat_compress_expand,
                    ),
                    onClick = onToggle,
                    material = GlassMaterial.THIN,
                )
                if (onUndo != null) {
                    GlassButton(
                        text = stringResource(R.string.chat_compress_undo),
                        onClick = onUndo,
                        material = GlassMaterial.THIN,
                    )
                }
            }
        }
    }
}

/** 在途轮次：工具轨迹 + 流式气泡（连续已完结轨迹折叠成组；RUNNING / FAILED 永远独立）。 */
@Composable
private fun StreamingTurn(streaming: StreamingState, toolTraces: List<ToolTrace>) {
    var thinkingExpanded by remember { mutableStateOf(false) }
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val renderItems = rememberTraceRenderItems(toolTraces)
        for (renderItem in renderItems) {
            when (renderItem) {
                is ToolTraceOrGroup.Group -> {
                    val group = renderItem.group
                    ChatTraceGroupCard(
                        group = group,
                        expanded = expandedGroups[group.id] == true,
                        onToggle = { expandedGroups[group.id] = expandedGroups[group.id] != true },
                    )
                }
                is ToolTraceOrGroup.Single -> ChatToolCard(trace = renderItem.trace)
            }
        }
        GlassBubble(
            text = streaming.text,
            isUser = false,
            thinking = streaming.reasoning.ifBlank { null },
            thinkingExpanded = thinkingExpanded,
            onToggleThinking = { thinkingExpanded = !thinkingExpanded },
            isStreaming = true,
        )
    }
}

/** 空态：竖屏视口高 0.7 居中；横屏 COMPACT 满高 + 16dp 档（W137，契约兑现：组件 KDoc 声明的横屏档）。 */
@Composable
private fun EmptyChat(
    hasEndpoint: Boolean,
    onOpenSettings: () -> Unit,
    compactHeight: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        GlassEmptyState(
            modifier = Modifier.widthIn(max = LandscapeContentMaxWidth),
            title = stringResource(
                if (hasEndpoint) R.string.chat_start_title else R.string.chat_empty_title,
            ),
            subtitle = stringResource(
                if (hasEndpoint) R.string.chat_start_body else R.string.chat_empty_body,
            ),
            verticalPadding = if (compactHeight) 16.dp else 40.dp,
            actions = if (hasEndpoint) emptyList() else listOf(
                GlassEmptyStateAction(
                    label = stringResource(R.string.chat_empty_action),
                    onClick = onOpenSettings,
                ),
            ),
        )
    }
}
