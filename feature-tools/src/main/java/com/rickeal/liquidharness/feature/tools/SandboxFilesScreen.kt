package com.rickeal.liquidharness.feature.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.GlassButton
import com.rickeal.liquidharness.core.design.GlassEmptyState
import com.rickeal.liquidharness.core.design.GlassEmptyStateAction
import com.rickeal.liquidharness.core.design.GlassIconButton
import com.rickeal.liquidharness.core.design.GlassMaterial
import com.rickeal.liquidharness.core.design.GlassScaffold
import com.rickeal.liquidharness.core.design.GlassSettingRow
import com.rickeal.liquidharness.core.design.GlassTint
import com.rickeal.liquidharness.core.design.GlassTopBar
import com.rickeal.liquidharness.core.design.LiquidDialog
import com.rickeal.liquidharness.core.design.LocalBottomBarOverlay
import com.rickeal.liquidharness.core.design.LocalGlassColors
import com.rickeal.liquidharness.core.design.LocalGlassTokens
import com.rickeal.liquidharness.core.design.TabDockCollapsedOverlay

/** 错误横幅的 LazyColumn key：与节点路径命名空间隔离（`node:` 前缀），防撞 key 崩溃。 */
internal const val SANDBOX_ERROR_ITEM_KEY = "__sentinel:error__"

/** 触顶提示的 LazyColumn key（同上，命名空间隔离）。 */
internal const val SANDBOX_CAPPED_ITEM_KEY = "__sentinel:capped__"

/** 节点行 key：路径唯一且不与哨兵项相撞（同名文件在不同目录也不撞）。 */
internal fun sandboxNodeKey(path: List<String>): String = "node:" + path.joinToString("/")

/**
 * 沙箱文件子页（W91 起是**树状懒加载**，取代逐层下钻）。为什么从「一层一页」改成树：
 * 逐层下钻看一个深层文件的代价是「进去 4 次、回来 4 次」，而模型写出的路径本来就是一次给全的
 * （`notes/2026/11/plan.md`）；树把「找文件」变成一次滚动，且**展开才读盘**——宽目录不会因为
 * 画出来就变慢（懒加载的 key 集合在 [SandboxFilesViewModel]）。
 * 相对旧仓删掉的东西：`FileProvider` + `ACTION_VIEW`「打开」出口（W91 只做 `ACTION_SEND` 分享，
 * 用户手动导出，仍不引入「点开就交给外部 App」的默认行为）；`SandboxFileScanner` / 旧仓
 * `SandboxFilesViewModel`（core-data，本仓没有这套扫描器且本波禁止改 core-data ⇒ 列目录就近落在
 * [SandboxFiles.kt] 的 `listDir`）；面包屑与「返回上一层」（树里位置由缩进表达，系统返回=退出该页）。
 * 新增：**删除**（必须过二次确认弹层）与**分享**（目录行不分享：没有「分享一棵树」的语义）。
 * 无状态：可见节点与动作全走参数；只有「待删除项」是局部 UI 状态。
 * @param onToggle 目录行的展开 / 折叠（文件行调用是 no-op，ViewModel 侧也拒绝）；@param onPreview
 *   文本文件的应用内预览（不可预览的文件整行不可点）；@param onDelete 已过二次确认的删除
 *   （删除**目录**时要求它已经空了，非空删除会失败并报错）；@param onShare 目录行不提供（行尾没有分享键），
 *   文件行一律可分享——包括不可预览的二进制。
 */
@Composable
fun SandboxFilesScreen(
    state: SandboxUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onToggle: (SandboxTreeNode) -> Unit,
    onPreview: (SandboxTreeNode) -> Unit,
    onDelete: (SandboxTreeNode) -> Unit,
    onShare: (SandboxTreeNode) -> Unit,
    onDismissPreview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingDelete by remember { mutableStateOf<SandboxTreeNode?>(null) }

    GlassScaffold(
        modifier = modifier,
        topBar = {
            GlassTopBar(
                title = stringResource(R.string.sandbox_title),
                subtitle = sandboxSubtitle(state),
                modifier = Modifier.statusBarsPadding(),
                navigationIcon = {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.sandbox_back),
                        onClick = onBack,
                    )
                },
            )
        },
    ) { _ ->
        SandboxFilesBody(
            state = state,
            onRefresh = onRefresh,
            onToggle = onToggle,
            onPreview = onPreview,
            onShare = onShare,
            onRequestDelete = { pendingDelete = it },
        )
    }

    val target = pendingDelete
    if (target != null) {
        LiquidDialog(
            onDismissRequest = { pendingDelete = null },
            title = stringResource(R.string.sandbox_delete_title),
            // 用**相对路径**而不是单个名字：树里同名的 `plan.md` 可以出现在多个目录，
            // 只说名字等于让用户在不知道删哪一个的情况下点「删除」。
            subtitle = stringResource(
                R.string.sandbox_delete_message,
                target.path.joinToString("/"),
            ),
            actions = { dismiss ->
                var acted by remember(target) { mutableStateOf(false) }
                GlassButton(
                    text = stringResource(R.string.sandbox_action_cancel),
                    // W183：取消键同置 acted 守卫（退场动画期不得改点确认，与共享弹窗同款）。
                    onClick = { if (!acted) { acted = true; dismiss() } },
                    material = GlassMaterial.THIN,
                )
                GlassButton(
                    text = stringResource(R.string.sandbox_action_delete),
                    tint = GlassTint.Danger,
                    // W213：删除在途禁用确认键（与端点两屏 confirmEnabled = !deleting 同型收口）。
                    enabled = !state.deleting,
                    onClick = {
                        if (!acted) {
                            acted = true
                            dismiss()
                            onDelete(target)
                        }
                    },
                )
            },
            content = {},
        )
    }

    val preview = state.preview
    if (preview != null) {
        SandboxPreviewDialog(preview = preview, onDismiss = onDismissPreview)
    }
}

/**
 * 内容块：错误 / 加载 / 空态 + 可见节点列表（+ 截断提示）。用 [LazyColumn] 而不是
 * `verticalScroll` 的 Column：树可能一次摊出 300 行，全量组合会在展开一个大目录时明显卡顿；
 * LazyColumn 只组合屏幕内的行。从 [SandboxFilesScreen] 原位抽出只为守 G11（方法 ≤120 行），没有别的分层含义。
 */
@Composable
private fun SandboxFilesBody(
    state: SandboxUiState,
    onRefresh: () -> Unit,
    onToggle: (SandboxTreeNode) -> Unit,
    onPreview: (SandboxTreeNode) -> Unit,
    onShare: (SandboxTreeNode) -> Unit,
    onRequestDelete: (SandboxTreeNode) -> Unit,
) {
    val colors = LocalGlassColors.current
    val tokens = LocalGlassTokens.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            // W222：视口底边内缩收起态坞按钮占位（TabDockCollapsedOverlay = 56+10）——末行操作
            // 不再渲染在实心按钮后面，滚到底天然露出（挂滚动容器之外；展开态面板带按叠层穿过）。
            .padding(bottom = TabDockCollapsedOverlay),
        // 底部两份让位：悬浮页签（overlay）+ 本页内边距，顺序与其它子页一致。
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = 12.dp,
            bottom = 12.dp + LocalBottomBarOverlay.current,
        ),
        verticalArrangement = Arrangement.spacedBy(tokens.cardGap),
    ) {
        val error = state.error
        // W91 审查 P2-3：错误改为**列表顶部 inline 横幅**，树照常渲染 ——
        // 删非空目录失败时旧实现会把整棵树换成空态（展开态与滚动位置全丢）。
        if (error != null) {
            item(key = SANDBOX_ERROR_ITEM_KEY) {
                GlassEmptyState(
                    title = stringResource(errorTitle(error)),
                    subtitle = stringResource(errorHint(error)),
                    actions = listOf(
                        GlassEmptyStateAction(
                            label = stringResource(R.string.sandbox_retry),
                            onClick = onRefresh,
                        )
                    ),
                )
            }
        }
        if (state.nodes.isEmpty()) {
            when {
                state.loading -> item {
                    GlassEmptyState(title = stringResource(R.string.sandbox_loading))
                }
                // 有错误时上方横幅已说明原因，不再叠一个「沙箱还没有文件」的假空态。
                error != null -> Unit
                else -> item {
                    // 树只有根层空态：目录空只可能是「展开了一个空目录」，那时父行自己就在屏幕上，
                    // 不需要再给一句「点左上角返回」（那句话在树里已经不成立了）。
                    GlassEmptyState(
                        title = stringResource(R.string.sandbox_empty_root),
                        subtitle = stringResource(R.string.sandbox_empty_hint_root),
                    )
                }
            }
        } else {
            items(state.nodes, key = { sandboxNodeKey(it.path) }) { node ->
                SandboxTreeRow(
                    node = node,
                    onToggle = onToggle,
                    onPreview = onPreview,
                    onShare = onShare,
                    onRequestDelete = { onRequestDelete(node) },
                )
            }
            if (state.capped) {
                item(key = SANDBOX_CAPPED_ITEM_KEY) {
                    Text(
                        text = stringResource(R.string.sandbox_node_cap, MAX_VISIBLE_NODES),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onGlassSubtle,
                    )
                }
            }
        }
    }
}

/**
 * 树里的一行。目录：整行点击 = 展开 / 折叠；行尾箭头同语义（两个都留，是因为「点整行」在长标题上
 * 更容易命中，而箭头明确告诉用户「这里可以展开」）。文本文件：整行点击 → 应用内预览。
 * 其它（二进制 / 白名单外）：**整行不可点**，但行尾**有分享键**——不可预览不等于不可导出。
 * 缩进用 `padding(start = depth * 14.dp)` 作用在整行外层（含行尾动作键）：只缩进标题会让深层行的
 * 动作键比标题更靠左，视觉上一行会被拆成两块。
 */
@Composable
private fun SandboxTreeRow(
    node: SandboxTreeNode,
    onToggle: (SandboxTreeNode) -> Unit,
    onPreview: (SandboxTreeNode) -> Unit,
    onShare: (SandboxTreeNode) -> Unit,
    onRequestDelete: () -> Unit,
) {
    val entry = node.entry
    val onClickAction: (() -> Unit)? = when {
        entry.isDirectory -> ({ onToggle(node) })
        isPreviewable(entry) -> ({ onPreview(node) })
        else -> null
    }
    // W91 审查 P2-7：缩进设上限 —— 深树（node_modules 式）每层 14dp 会把文件名挤没；
    // 6 层之后不再加深（层级仍由展开/折叠表达）。
    Box(modifier = Modifier.padding(start = (minOf(node.depth, 6) * 14).dp)) {
        GlassSettingRow(
            title = entry.name,
            subtitle = if (entry.isDirectory) {
                stringResource(R.string.sandbox_directory)
            } else {
                stringResource(
                    R.string.sandbox_file_meta,
                    formatBytes(entry.sizeBytes),
                    formatTime(entry.lastModifiedMillis),
                )
            },
            onClick = onClickAction,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (entry.isDirectory) {
                        GlassIconButton(
                            icon = if (node.expanded) {
                                Icons.Filled.ExpandMore
                            } else {
                                Icons.Filled.ChevronRight
                            },
                            contentDescription = stringResource(
                                if (node.expanded) {
                                    R.string.sandbox_collapse
                                } else {
                                    R.string.sandbox_expand
                                }
                            ),
                            onClick = { onToggle(node) },
                            size = 36.dp,
                            iconSize = 16.dp,
                            contentPadding = PaddingValues(10.dp),
                        )
                    } else {
                        GlassIconButton(
                            icon = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.sandbox_share),
                            onClick = { onShare(node) },
                            size = 36.dp,
                            iconSize = 16.dp,
                            contentPadding = PaddingValues(10.dp),
                        )
                    }
                    GlassIconButton(
                        icon = Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.sandbox_action_delete),
                        onClick = onRequestDelete,
                        size = 36.dp,
                        iconSize = 16.dp,
                        contentPadding = PaddingValues(10.dp),
                    )
                }
            },
        )
    }
}

/**
 * 应用内预览弹层。
 *
 * 长文本限高滚动：弹窗不是阅读器，8000 字符一次性铺开会把动作区顶出视野。
 * 二进制 / 读不出来的文件只给一句说明 + 关闭，不给假入口。
 */
@Composable
private fun SandboxPreviewDialog(preview: SandboxPreview, onDismiss: () -> Unit) {
    val colors = LocalGlassColors.current
    LiquidDialog(
        onDismissRequest = onDismiss,
        title = preview.name,
        subtitle = formatBytes(preview.sizeBytes) + " · " + formatTime(preview.lastModifiedMillis),
        actions = { dismiss ->
            GlassButton(
                text = stringResource(R.string.sandbox_preview_close),
                onClick = dismiss,
                material = GlassMaterial.THIN,
            )
        },
        content = {
            Column(modifier = Modifier.fillMaxWidth()) {
                val text = preview.text
                if (text == null) {
                    Text(
                        text = stringResource(R.string.sandbox_preview_binary),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onGlassSubtle,
                    )
                } else {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onGlass,
                        modifier = Modifier
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                    )
                    if (preview.truncated) {
                        Text(
                            text = stringResource(
                                R.string.sandbox_preview_truncated,
                                PREVIEW_LIMIT_CHARS,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onGlassSubtle,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }
        },
    )
}

/** 副标题：计数口径是**可见节点**（不是整棵树），触顶时另有一行提示说明「还有更多」。 */
@Composable
private fun sandboxSubtitle(state: SandboxUiState): String = when {
    state.loading -> stringResource(R.string.sandbox_loading)
    else -> stringResource(R.string.sandbox_subtitle_tree, state.nodes.size)
}

private fun errorTitle(error: SandboxError): Int = when (error) {
    SandboxError.READ -> R.string.sandbox_error_read
    SandboxError.DELETE -> R.string.sandbox_error_delete
}

private fun errorHint(error: SandboxError): Int = when (error) {
    SandboxError.READ -> R.string.sandbox_error_read_hint
    SandboxError.DELETE -> R.string.sandbox_error_delete_hint
}
