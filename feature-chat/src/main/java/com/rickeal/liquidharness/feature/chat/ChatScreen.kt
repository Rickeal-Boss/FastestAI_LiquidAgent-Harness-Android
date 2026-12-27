package com.rickeal.liquidharness.feature.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.agent.approval.ToolApprovalDecision
import com.rickeal.liquidharness.core.design.GlassButton
import com.rickeal.liquidharness.core.design.GlassMaterial
import com.rickeal.liquidharness.core.design.GlassPresetOverride
import com.rickeal.liquidharness.core.design.GlassTextField
import com.rickeal.liquidharness.core.design.GlassScaffold
import com.rickeal.liquidharness.core.design.GlassTint
import com.rickeal.liquidharness.core.design.LiquidDialog
import com.rickeal.liquidharness.core.design.LocalGlassColors
import com.rickeal.liquidharness.core.design.LocalGlassConfig
import com.rickeal.liquidharness.core.design.liquid.backdrops.layerBackdrop
import com.rickeal.liquidharness.core.design.liquid.backdrops.rememberLayerBackdrop
import com.rickeal.liquidharness.core.design.liquid.effects.ProgressiveVeil
import com.rickeal.liquidharness.core.design.liquid.effects.ProgressiveVeilDefaults
import com.rickeal.liquidharness.core.design.photoGuardChip
import com.rickeal.liquidharness.core.model.AgentMode
import com.rickeal.liquidharness.core.chat.ChatStatus
import com.rickeal.liquidharness.core.chat.ChatUiState
import com.rickeal.liquidharness.core.chat.waitingSeconds
import kotlinx.coroutines.delay

/**
 * 对话页。**无状态 + 回调**（状态由 [ChatUiState] 传入 ⇒ Preview / 测试无需 ViewModel / 网络）。
 * 骨架 = [GlassScaffold]：顶栏 → 列表 → 输入区；回调 null = 宿主不提供、不渲染。
 * 授权卡「本会话」= 本段对话（跨 run，新对话才清空）；本屏只送点击，裁决语义在内核侧。
 */
@Composable
fun ChatScreen(
    state: ChatUiState,
    onInputChange: (String) -> Unit,
    onSend: () -> Boolean,
    onStop: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissError: () -> Unit,
    onResolveApproval: (Int, String, ToolApprovalDecision) -> Unit,
    modifier: Modifier = Modifier,
    onNewConversation: (() -> Unit)? = null,
    onOpenDrawer: (() -> Unit)? = null,
    onOpenSandbox: (() -> Unit)? = null,
    onPickImage: (() -> Unit)? = null,
    onPickText: (() -> Unit)? = null,
    onRemoveAttachment: ((String) -> Unit)? = null,
    onCompressContext: ((String) -> Unit)? = null,
    onUndoCompress: (() -> Unit)? = null,
    /** W8：定稿气泡 Markdown 渲染开关（由 AppNavHost 从 DataStore 读入，不进 ChatUiState）。 */
    renderMarkdown: Boolean = false,
    /** W8（NEW-D）：端点未声明图片输入 ⇒ 输入栏保留禁用态入口（点击无操作 + 无障碍原因）。 */
    imageInputLocked: Boolean = false,
    /** W16 后用户追加：可被 `@`/`/` 引用的 skill 名（AppNavHost 从 ChatViewModel.skillNames 读入）。 */
    skillNames: List<String> = emptyList(),
    /** W99：会话模式切换（Ask / Plan / Agent）。null = 宿主不提供该能力，不渲染参数入口。 */
    onModeChange: ((AgentMode) -> Unit)? = null,
    /** W100/批D：提示词模板保存（空串 = 恢复默认）。null = 宿主不提供能力，不出「对话参数」入口。 */
    onSaveTemplate: ((String) -> Unit)? = null,
    /** W100/批D：设置里的默认模板（参数页的编辑对象，由 AppNavHost 从 DataStore 读入）。 */
    templateDraft: String = "",
    /** W100/Q1-2：新对话默认模式（`SettingsRepository.agentMode`）与其唯一写入口。 */
    defaultMode: AgentMode = AgentMode.AGENT,
    onSetDefaultMode: ((AgentMode) -> Unit)? = null,
    /** W110 批4：从当前对话分支。null = 宿主不提供该能力。 */
    onBranchConversation: (() -> Unit)? = null,
    /** W123：回到父对话（单向门收口）。null = 无可回退父对话 ⇒ 不渲染菜单项。 */
    onReturnToParent: (() -> Unit)? = null,
    /** W129：模型端点抽屉入口已上移到顶栏 Liquid 标题胶囊。null = 宿主不提供。 */
    onOpenEndpointPicker: (() -> Unit)? = null,
) {
    // 两个弹层开关都是纯 UI 状态（不进 ChatUiState），不影响任何业务判定。
    var confirmCompress by remember { mutableStateOf(false) }
    var showParams by remember { mutableStateOf(false) }
    val openParams: (() -> Unit)? =
        if (onModeChange != null && onSaveTemplate != null) { { showParams = true } } else null
    GlassScaffold(
        modifier = modifier,
        topBar = {
            ChatTopBar(
                title = stringResource(R.string.chat_title),
                subtitle = state.endpointLabel ?: stringResource(R.string.chat_subtitle_empty),
                isStreaming = state.isStreaming,
                round = state.round,
                maxRounds = state.maxRounds,
                onNewConversation = onNewConversation?.takeIf { !state.identitySwitching },
                onOpenDrawer = onOpenDrawer,
                onOpenSandbox = onOpenSandbox,
                // 入口非空才渲染菜单项；点击只开确认框，压缩在确认之后。
                onCompressContext = onCompressContext?.let { { confirmCompress = true } },
                compressEnabled = !state.isStreaming,
                onOpenParams = openParams,
                // W185（P3-3）：身份切换在途三类入口传 null（前门本会静默早退；与发送键禁用/状态行同刻）。
                onBranch = onBranchConversation?.takeIf { !state.identitySwitching },
                onReturnToParent = onReturnToParent?.takeIf { !state.identitySwitching },
                onOpenEndpointPicker = onOpenEndpointPicker,
            )
        },
        bottomBar = {
            ChatBottomSlot(
                state = state,
                onInputChange = onInputChange,
                onSend = onSend,
                onStop = onStop,
                onPickImage = onPickImage,
                onPickText = onPickText,
                onRemoveAttachment = onRemoveAttachment,
                renderMarkdown = renderMarkdown,
                imageInputLocked = imageInputLocked,
                skillNames = skillNames,
            )
        },
        snackbarHost = {
            ChatStatusColumn(
                state = state,
                onDismissError = onDismissError,
                onDecision = onResolveApproval,
                onStopRun = onStop, // W123/B10：审批卡「停止运行」与底栏停止同一入口（底栏键被卡盖住）
            )
        },
    ) { _ ->
        // GlassScaffold 的 padding 只带「悬浮页签占位」；本屏没有页签，
        // 内容由 Column 的 weight 撑满，故不透传（旧仓同一处置）。
        ChatVeiledMessageList(
            state = state,
            onOpenSettings = onOpenSettings,
            onUndoCompress = onUndoCompress,
            renderMarkdown = renderMarkdown,
        )
    }

    CompressConfirmDialogHost(
        visible = confirmCompress,
        onCompressContext = onCompressContext,
        onDismiss = { confirmCompress = false },
    )

    // W100/批D：模式轴 + 提示词模板的二级页（挂载抽到独立 composable，守 G11 方法体积）。
    ChatParamsSheetHost(
        visible = showParams,
        state = state,
        onModeChange = onModeChange,
        onSaveTemplate = onSaveTemplate,
        templateDraft = templateDraft,
        defaultMode = defaultMode,
        onSetDefaultMode = onSetDefaultMode,
        onDismiss = { showParams = false },
    )
}

/**
 * 消息列表 + 顶栏下缘的渐进式微模糊遮盖（W125 批2 / ⑨⑪；独立 composable 守 G11）。
 * 背景源必须是**消息列表自己**的 `LayerBackdrop`；遮盖带是叠加兄弟不改布局。面积守卫：
 * 视口全尺寸（平板≈410 万 px²）会超 `GlassLayerBudget` ⇒ `veilOn` 假时两者都不发射。
 */
@Composable
private fun ChatVeiledMessageList(
    state: ChatUiState,
    onOpenSettings: () -> Unit,
    onUndoCompress: (() -> Unit)?,
    renderMarkdown: Boolean,
) {
    val contentBackdrop = rememberLayerBackdrop()
    var veilBudgetOk by remember { mutableStateOf(false) } // 布尔相等写不触发 IME 动画期重组
    // 沿用现役降级路径（设置页「背景模糊」开关），不新造 IME 专用开关；再与面积守卫同门。
    val veilOn = LocalGlassConfig.current.enableBackdropBlur && veilBudgetOk
    Box(modifier = Modifier.fillMaxSize().onSizeChanged { veilBudgetOk = veilBudgetAllows(it) }) {
        ChatMessageList(
            bubbles = state.bubbles,
            streaming = state.streaming,
            toolTraces = state.toolTraces,
            isStreaming = state.isStreaming,
            hasEndpoint = state.endpointLabel != null,
            onOpenSettings = onOpenSettings,
            compression = state.compression,
            onUndoCompress = onUndoCompress,
            renderMarkdown = renderMarkdown,
            modifier = if (veilOn) Modifier.layerBackdrop(contentBackdrop) else Modifier,
        )
        // W126 批D：veil 参数族随玻璃预设档乘算（blurK / alphaK；VeilHeight 是几何不乘）。
        // BALANCED 全 1.0 = W125 标定值零回归；档位写 GlassPresetOverride（设置页双写）。
        val veilPreset = GlassPresetOverride.preset
        ProgressiveVeil(
            modifier = Modifier.align(Alignment.TopCenter),
            backdrop = contentBackdrop,
            tint = LocalGlassColors.current.glassTint,
            blurMax = ProgressiveVeilDefaults.BlurMax * veilPreset.blurK,
            tintAlpha = ProgressiveVeilDefaults.TintAlpha * veilPreset.alphaK,
            enabled = veilOn,
        )
    }
}

/**
 * 内容录制层是否仍在玻璃图层预算内（W126 批E 起 internal：判据 [VeilBudgetAllowsTest] 直测）。
 * 镜像自 `core-design-liquid` 的 `GlassLayerBudget`（4096 / 4_000_000L；internal 不可跨模块）⇒ 两处手工同源；零/未知尺寸返回 **false**。
 */
internal fun veilBudgetAllows(size: IntSize): Boolean {
    if (size.width <= 0 || size.height <= 0) return false
    if (size.width > 4096 || size.height > 4096) return false
    return size.width.toLong() * size.height.toLong() <= 4_000_000L
}

/** 对话参数二级页挂载点（抽方法守 G11：「宿主给没给能力」与开关映射是纯 UI 逻辑）。 */
@Composable
private fun ChatParamsSheetHost(
    visible: Boolean,
    state: ChatUiState,
    onModeChange: ((AgentMode) -> Unit)?,
    onSaveTemplate: ((String) -> Unit)?,
    templateDraft: String,
    defaultMode: AgentMode,
    onSetDefaultMode: ((AgentMode) -> Unit)?,
    onDismiss: () -> Unit,
) {
    if (onModeChange == null || onSaveTemplate == null) return
    ChatParamsSheet(
        visible = visible,
        mode = state.mode,
        modeEnabled = !state.isStreaming,
        onPickMode = onModeChange,
        templateDraft = templateDraft,
        onSaveTemplate = onSaveTemplate,
        defaultMode = defaultMode,
        onSetDefaultMode = onSetDefaultMode,
        onDismiss = onDismiss,
    )
}

/** 压缩确认框挂载点（抽方法守 G11：「是否渲染」与「确认后清标记」是纯 UI 逻辑）。 */
@Composable
private fun CompressConfirmDialogHost(
    visible: Boolean,
    onCompressContext: ((String) -> Unit)?,
    onDismiss: () -> Unit,
) {
    if (!visible || onCompressContext == null) return
    var acted by remember { mutableStateOf(false) }
    CompressConfirmDialog(
        onDismiss = onDismiss,
        onConfirm = { focus ->
            if (!acted) { acted = true; onCompressContext(focus) }
        },
    )
}

/**
 * 手动压缩的二次确认框。**必须写代价**：最老一段 history 被拿掉 ⇒ 下一次请求前缀从第一个
 * 字节就变 ⇒ 缓存整段重建、账单更贵；对模型不可逆（撤销能还原历史，已发生费用不退）。
 * `/compact [focus]`（W100/批D）：可选压缩重点，只进尾部摘要注记，不改算法与切点。
 */
@Composable
private fun CompressConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    // W100/批D：`/compact [focus]` —— 可选的压缩重点，只进尾部摘要注记，不改算法与切点。
    var focus by remember { mutableStateOf("") }
    LiquidDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.chat_compress_title),
        subtitle = stringResource(R.string.chat_compress_warning),
        actions = { dismiss ->
            GlassButton(
                text = stringResource(R.string.chat_compress_cancel),
                onClick = dismiss,
                material = GlassMaterial.THIN,
            )
            GlassButton(
                text = stringResource(R.string.chat_compress_confirm),
                tint = GlassTint.Accent,
                onClick = {
                    dismiss()
                    onConfirm(focus)
                },
            )
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.chat_compress_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalGlassColors.current.onGlassSubtle,
                )
                GlassTextField(
                    value = focus,
                    onValueChange = { focus = it },
                    placeholder = stringResource(R.string.chat_compress_focus_placeholder),
                    maxLines = 2,
                )
            }
        },
    )
}

/** 底部输入区（W101 外提，G11）：计划块 + 输入栏同槽；计划常驻在输入框上方（被聊天顶走就失去意义）。 */
@Composable
private fun ChatBottomSlot(
    state: ChatUiState,
    onInputChange: (String) -> Unit,
    onSend: () -> Boolean,
    onStop: () -> Unit,
    onPickImage: (() -> Unit)?,
    onPickText: (() -> Unit)?,
    onRemoveAttachment: ((String) -> Unit)?,
    renderMarkdown: Boolean,
    imageInputLocked: Boolean,
    skillNames: List<String>,
) {
    Column {
        PlanProgress(plan = state.plan)
        ChatInputSlot(
            state = state,
            onInputChange = onInputChange,
            onSend = onSend,
            onStop = onStop,
            onPickImage = onPickImage,
            onPickText = onPickText,
            onRemoveAttachment = onRemoveAttachment,
            renderMarkdown = renderMarkdown,
            imageInputLocked = imageInputLocked,
            skillNames = skillNames,
        )
    }
}

/** 输入区上方那一行状态提示：六种状态共用同一渲染槽（叠两行时用户不知该看哪行，槽高也会跳）；W140 C 局部护读 chip。 */
@Composable
private fun StatusLine(status: ChatStatus) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(end = 20.dp),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Text(
            text = when (status) {
                ChatStatus.RETRYING -> stringResource(R.string.chat_status_retrying)
                ChatStatus.WAITING_FIRST_BYTE -> waitingStatusText()
                ChatStatus.CANCELLED_EMPTY -> stringResource(R.string.chat_status_cancelled)
                ChatStatus.TRUNCATED -> stringResource(R.string.chat_status_truncated)
                ChatStatus.FILTERED -> stringResource(R.string.chat_status_filtered)
                ChatStatus.SWITCHING_IDENTITY -> stringResource(R.string.chat_status_switching)
            },
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = LocalGlassColors.current.onGlassSubtle,
            textAlign = TextAlign.End,
            modifier = Modifier.photoGuardChip(),
        )
    }
}

/**
 * 「正在等待模型响应… Ns」。秒数**在 UI 侧**每秒跳：不进 `ChatUiState`（会给归约器加时间
 * 维度，而它现在是纯函数、事件序列可任意重放）。离开等待态 ⇒ 组合销毁 ⇒ 归零，下一轮从 0 数。
 * 更快的跳动只是耗电，更慢会让「卡住」看起来像「没在计时」。
 */
@Composable
private fun waitingStatusText(): String {
    var elapsedMillis by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(WAITING_TICK_MILLIS)
            elapsedMillis += WAITING_TICK_MILLIS
        }
    }
    return stringResource(R.string.chat_status_waiting, waitingSeconds(elapsedMillis))
}

private const val WAITING_TICK_MILLIS = 1_000L

/** W165：大字体放下用量行回退两行——fontScale 超阈后上下文 chip 自身可吃掉大半行宽，用量只剩开头几个字符（命中率也被截掉）。 */
internal const val USAGE_ROW_STACK_FONT_SCALE = 1.3f

/** W165 纯函数：fontScale 超阈 ⇒ 用量与上下文分两行右对齐；默认字号仍 W162 单行合并。 */
internal fun usageRowStacks(fontScale: Float): Boolean = fontScale > USAGE_ROW_STACK_FONT_SCALE

/** 用量标签本体（单行省略 + 玻璃护读 chip）；W165 起由单行/大字体两行两路复用（Row 内可收缩，两行时按内容取宽）。 */
@Composable
private fun UsageLabel(usage: String, modifier: Modifier = Modifier) {
    Text(
        text = usage,
        style = MaterialTheme.typography.labelSmall,
        color = LocalGlassColors.current.onGlassSubtle,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.photoGuardChip(),
    )
}

/** 输入区上方的「状态 → 用量+上下文（同一行）→ 输入栏」三段（抽出来守 G11）。顺序有语义：状态最上（最需要被看见）、用量与上下文共用一行贴着输入栏（W162：三行竖排太占空间，合并为一行右对齐；W165：大字体回退两行）。 */
@Composable
internal fun ChatBottomArea(
    state: ChatUiState,
    onInputChange: (String) -> Unit,
    onSend: () -> Boolean,
    onStop: () -> Unit,
    onPickImage: (() -> Unit)?,
    onPickText: (() -> Unit)?,
    onRemoveAttachment: ((String) -> Unit)?,
    renderMarkdown: Boolean,
    imageInputLocked: Boolean,
    skillNames: List<String>,
) {
    // W183：切换态优先于归约器 status（在途窗口内迟到终态 status 不得盖住「正在切换会话…」，
    // 否则发送键已禁用而状态行还是旧文案，可见反馈自相矛盾）。
    val status = if (state.identitySwitching) ChatStatus.SWITCHING_IDENTITY else state.status
    if (status != null) {
        StatusLine(status)
    }
    val usage = state.usageLabel
    val showUsage = !usage.isNullOrBlank()
    val showContext = state.contextTokens > 0 && state.contextLimit > 0
    if (showUsage || showContext) {
        if (usageRowStacks(LocalDensity.current.fontScale)) {
            // W165：大字体（≳1.5x）下单行会让用量被上下文 chip 挤到只剩「2.5…」⇒ 回退两行右对齐，
            // 各自独占整行（命中率前置的收益在大字体下同样成立）。
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.End,
            ) {
                if (showUsage) UsageLabel(usage)
                if (showContext) ChatContextMeter(state.contextTokens, state.contextLimit)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // weight(fill=false)：内容超宽时收缩省略（cache 段最长时也不挤掉上下文 chip），
                // 内容窄时按内容取宽、剩余空间仍归 Arrangement.End 右对齐。
                if (showUsage) UsageLabel(usage, Modifier.weight(1f, fill = false))
                if (showContext) ChatContextMeter(state.contextTokens, state.contextLimit)
            }
        }
    }
    // W144-F2：skill 选中回填移入 ChatInputBar（消费本地打字态，不读 VM 旧值 ——
    // 打字未同步时选 skill 不丢字）。这里只透传 name。
    ChatInputBar(
        draft = state.input,
        onDraftChange = onInputChange,
        onSend = onSend,
        onStop = onStop,
        isStreaming = state.isStreaming,
        canSendBase = !state.isStreaming && !state.identitySwitching && state.endpointLabel != null,
        attachments = state.attachments,
        onPickImage = onPickImage,
        onPickText = onPickText,
        onRemoveAttachment = onRemoveAttachment,
        imageInputLocked = imageInputLocked,
        skillNames = skillNames,
        inputEpoch = state.inputEpoch,
    )
}
