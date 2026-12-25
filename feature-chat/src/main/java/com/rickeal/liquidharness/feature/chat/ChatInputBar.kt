package com.rickeal.liquidharness.feature.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.rickeal.liquidharness.core.agent.skill.SkillMention
import com.rickeal.liquidharness.core.design.GlassBottomBar
import com.rickeal.liquidharness.core.design.GlassDefaults
import com.rickeal.liquidharness.core.design.GlassIconButton
import com.rickeal.liquidharness.core.design.GlassImageThumb
import com.rickeal.liquidharness.core.design.GlassMaterial
import com.rickeal.liquidharness.core.design.LandscapeContentMaxWidth
import com.rickeal.liquidharness.core.design.LiquidGlassSurface
import com.rickeal.liquidharness.core.design.LocalGlassColors
import com.rickeal.liquidharness.core.design.LocalGlassTokens
import com.rickeal.liquidharness.core.design.dockLeadingInset
import com.rickeal.liquidharness.core.design.liquidGlass
import com.rickeal.liquidharness.core.design.liquidTriggerFx
import com.rickeal.liquidharness.core.design.photoGuardChip
import com.rickeal.liquidharness.core.design.popup.LiquidPopup
import com.rickeal.liquidharness.core.model.Attachment
import com.rickeal.liquidharness.core.model.AttachmentKind
import com.rickeal.liquidharness.core.model.safeCutChars

/** W144-F2 发送可用性本地派生（JVM 判据直测）：端点+非流式为基座，文本非空或有附件即亮。 */
internal fun canSendLocally(canSendBase: Boolean, text: String, hasAttachments: Boolean): Boolean =
    canSendBase && (text.isNotBlank() || hasAttachments)

/** W154-F1（W140-ⓓ-1）：输入框高度上限（≈6 行 bodyMedium）。超出内部滚动，底栏高度恒定。 */
private val InputFieldMaxHeight = 160.dp

/**
 * W154-F1：多行草稿的滚动状态 + 贴底跟随（独立 composable 守 G11）。
 *
 * 内容高度变化（maxValue 更新）即滚到底 —— 逐键文本效应里直接 `scrollTo(maxValue)`
 * 读到旧几何（scrollTo(0) 假跟随），且逐键重启会取消挂起的滚动（真机实摔）；
 * 这里与文本效应解耦，由 maxValue 驱动。用户拖离底部即停跟随、
 * 拖回底部恢复（编辑前文时不抢滚动位置）。
 */
@Composable
private fun rememberFollowScrollState(): ScrollState {
    val inputScroll = rememberScrollState()
    var followInputScroll by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        snapshotFlow { inputScroll.maxValue }.collect { max ->
            if (followInputScroll) inputScroll.scrollTo(max)
        }
    }
    LaunchedEffect(Unit) {
        snapshotFlow { Pair(inputScroll.value, inputScroll.maxValue) }.collect { (value, max) ->
            if (inputScroll.isScrollInProgress) followInputScroll = value >= max - 2
        }
    }
    return inputScroll
}

/** 附件「+」入口（有图片 / 文本入口或锁定态才渲染）。独立 composable 守 G11。 */
@Composable
private fun AttachMenuEntry(
    expanded: MutableState<Boolean>,
    locked: Boolean,
    onPickImage: (() -> Unit)?,
    onPickText: (() -> Unit)?,
) {
    if (onPickImage == null && onPickText == null && !locked) return
    AttachMenu(
        expanded = expanded.value,
        locked = locked,
        onExpand = { expanded.value = true },
        onDismiss = { expanded.value = false },
        onPickImage = onPickImage,
        onPickText = onPickText,
    )
}

/** 底部输入栏：THICK 浮玻璃底栏 + ULTRA_THIN 输入框 + 附件入口 + skill 引用下拉；④（W127）左缘随页签坞联动让位（[dockLeadingInset]），Rail / 预览原样全宽；@param canSendBase 非流式且已配置端点（文本非空由本地 [text] 派生，见 W144-F2）。 */
@Composable
internal fun ChatInputBar(
    draft: String,
    onDraftChange: (String) -> Unit,
    onSend: () -> Boolean,
    onStop: () -> Unit,
    isStreaming: Boolean,
    canSendBase: Boolean,
    modifier: Modifier = Modifier,
    attachments: List<Attachment> = emptyList(),
    onPickImage: (() -> Unit)? = null,
    /** 文本 / Markdown 附件入口（SAF `text/plain` + `text/markdown`）；null = 宿主不提供。 */
    onPickText: (() -> Unit)? = null,
    onRemoveAttachment: ((String) -> Unit)? = null,
    /** W8：端点未声明图片输入 ⇒ 保留禁用态入口（不静默隐藏，W7 真机现状回归）。 */
    imageInputLocked: Boolean = false,
    /** W16：可被 `@`/`/` 引用的 skill 名；非空即启用面板（W144-F2 起回填在本地处理）。 */
    skillNames: List<String> = emptyList(),
    /** W152-F1：会话上下文代次（新对话/分支/导入自增）——本地草稿据此重置，覆盖「空→空」重置不回填。 */
    inputEpoch: Int = 0,
) {
    val colors = LocalGlassColors.current
    val tokens = LocalGlassTokens.current
    // W144-F2 打字本地态：每键 0 次 VM 写（整页重组是打字 p90 主因）；VM 只在发送/失焦同步。
    // W153：rememberSaveable —— 旋转（Activity 重建）与切页签（SaveableStateHolder）后恢复本地草稿。
    var text by rememberSaveable(inputEpoch) { mutableStateOf(draft) }
    val latestDraft by rememberUpdatedState(draft)
    var draftSynced by remember(inputEpoch) { mutableStateOf(false) }
    var skillMenuDismissed by remember { mutableStateOf(false) }
    LaunchedEffect(text) { skillMenuDismissed = false } // W145：dismiss 重置挂本地 text（打字期 draft 不变，原 draft 键效应不重启）
    LaunchedEffect(draft, inputEpoch) {
        if (!draftSynced && draft.isEmpty() && text.isNotEmpty()) {
            onDraftChange(text) // W161：进程重建后 VM 新建 draft 为空；回写恢复草稿，不用空 draft 覆盖 saveable 值
        } else if (draft != text) {
            text = draft
        }
        draftSynced = true
    }
    val inputInteraction = remember { MutableInteractionSource() }
    val inputFocused by inputInteraction.collectIsFocusedAsState()
    LaunchedEffect(inputFocused) {
        if (!inputFocused && text != latestDraft) onDraftChange(text)
    }
    // W153：销毁前兜底同步（切页签时失焦效应随组合取消，时序不保证）；先写 VM，恢复后 draft == text，
    // 回填效应不会用旧 draft 覆盖恢复出的本地草稿。经 rememberUpdatedState 读当前值，不吃首帧旧 State。
    val latestText by rememberUpdatedState(text)
    DisposableEffect(Unit) {
        onDispose { if (latestText != latestDraft) onDraftChange(latestText) }
    }
    val canSendNow = canSendLocally(canSendBase, text, attachments.isNotEmpty()) // 本地派生：基座（端点+非流式）+ 本地即时值，不等 VM 回写
    val attachMenuExpanded = remember { mutableStateOf(false) }
    // 输入框实测高度（px）：面板贴输入框上方；初值 40dp（非 0，防首帧盖住输入框）。
    val inputMinHeightPx = with(LocalDensity.current) { 40.dp.toPx() }.toInt()
    var inputHeightPx by remember { mutableIntStateOf(inputMinHeightPx) }
    // W154-F1：多行草稿高度封顶 + 内部滚动（W140-ⓓ-1）；贴底跟随逻辑见 rememberFollowScrollState。
    val inputScroll = rememberFollowScrollState()
    Column(modifier = modifier.widthIn(max = LandscapeContentMaxWidth).fillMaxWidth()) {
        if (attachments.isNotEmpty()) {
            AttachmentStrip(
                attachments = attachments,
                onRemove = onRemoveAttachment,
            )
        }
        GlassBottomBar(modifier = Modifier.fillMaxWidth().dockLeadingInset()) {
            AttachMenuEntry(attachMenuExpanded, imageInputLocked, onPickImage, onPickText)
            Box(
                modifier = Modifier
                    .onSizeChanged { inputHeightPx = it.height }
                    .weight(1f)
                    .heightIn(min = 40.dp, max = InputFieldMaxHeight)
                    .padding(horizontal = 6.dp)
                    .liquidGlass(
                        material = GlassMaterial.ULTRA_THIN,
                        cornerRadius = tokens.radiusMd,
                        // 色散显式关（7 次采样逐帧重绘最贵）；W139 P2-1：照片态占位弱文本护读实底。
                        dispersion = false,
                        photoGuard = true,
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (text.isEmpty()) {
                    Text(
                        text = stringResource(R.string.chat_input_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onGlassSubtle,
                    )
                }
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    // W145-F1 文本层隔离：打字/光标失效只重录本层，不上溯重录玻璃层（record = backdrop 贴图+噪点+描边全量）。
                    // W154-F1：verticalScroll —— 高度封顶后超出部分在框内滚动（光标入视口由 bring-into-view 传播）。
                    modifier = Modifier.fillMaxWidth().graphicsLayer { }.verticalScroll(inputScroll),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onGlass),
                    cursorBrush = SolidColor(colors.accent),
                    interactionSource = inputInteraction,
                    decorationBox = { innerTextField -> innerTextField() },
                )
                if (skillNames.isNotEmpty()) {
                    // 选中回填：本地立即生效 + 同步 VM（applySkillPick 消费本地 text，不读 VM 旧值丢字）。
                    SkillMentionPanel(
                        text, skillNames, skillMenuDismissed,
                        { skillMenuDismissed = true },
                        { name ->
                            val newText = SkillMention.applySkillPick(text, name)
                            text = newText
                            onDraftChange(newText)
                        },
                        inputHeightPx,
                    )
                }
            }
            SendButton(
                isStreaming = isStreaming,
                enabled = canSendNow,
                onSend = {
                    if (text != latestDraft) onDraftChange(text)
                    // W152：仅发送被接受才清本地（false = 被拒，保留草稿不丢字）；置空紧跟 onSend 收敛 W146 失焦竞争。
                    if (onSend()) text = ""
                },
                onStop = onStop,
            )
        }
    }
}

/** 附件「+」与玻璃 blob 弹出菜单（图片/文本；W140 D LiquidPopup 向上展开）。独立成函数守 G11。 */
@Composable
private fun AttachMenu(
    expanded: Boolean,
    locked: Boolean,
    onExpand: () -> Unit,
    onDismiss: () -> Unit,
    onPickImage: (() -> Unit)?,
    onPickText: (() -> Unit)?,
) {
    val colors = LocalGlassColors.current
    val view = LocalView.current
    val items = listOfNotNull(
        onPickImage?.let { R.string.chat_action_attach_image to it },
        onPickText?.let { R.string.chat_action_attach_text to it },
    )
    // 锚点 = 触发钮屏幕坐标（每次布局回调更新：键盘开合/输入栏下落菜单跟随不悬空）。
    var anchor by remember { mutableStateOf(Offset.Zero) }
    Box {
        GlassIconButton(
            icon = Icons.Filled.Add,
            contentDescription = stringResource(if (locked) R.string.chat_attach_locked else R.string.chat_action_attach),
            onClick = { if (items.isNotEmpty()) onExpand() },
            size = 40.dp,
            iconSize = 20.dp,
            contentColor = if (locked) colors.onGlassSubtle else colors.onGlass,
            modifier = Modifier
                .onGloballyPositioned { coords ->
                    val bounds = coords.boundsInWindow()
                    val loc = IntArray(2)
                    view.getLocationOnScreen(loc)
                    anchor = Offset(loc[0] + bounds.left, loc[1] + bounds.top)
                }
                .liquidTriggerFx(active = expanded),
        )
        LiquidPopup(
            visible = expanded && items.isNotEmpty(),
            anchor = { anchor },
            onDismiss = onDismiss,
            focusable = true,
            placeAboveAnchor = true,
            panelModifier = Modifier.width(240.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth().clickable(interactionSource = null, indication = null, onClick = {})) { // 占住面板点击：点条目空隙不穿透到收起层（同 ChatTopBar 溢出菜单）
                for ((label, pick) in items) {
                    OverflowItem(stringResource(label), onDismiss = onDismiss, action = pick)
                }
            }
        }
    }
}

/** skill 引用面板（W125）：非模态玻璃 `Popup`（focusable=false，点外收起、不抢焦点）；[SkillMention.isTrigger] / query trimStart().drop(1) / take(8) / max 220dp 逐字保留。 */
@Composable
private fun SkillMentionPanel(
    draft: String, skillNames: List<String>, dismissed: Boolean,
    onDismiss: () -> Unit, onPickSkill: (String) -> Unit, anchorHeightPx: Int,
) {
    if (!SkillMention.isTrigger(draft)) return
    val query = draft.trimStart().drop(1)
    val matched = skillNames.filter { it.contains(query, ignoreCase = true) }
    if (matched.isEmpty() || dismissed) return
    Popup( // 面板贴输入框**上方**（BottomStart + -高度 = 底边对齐输入框顶边），不盖住输入框
        alignment = Alignment.BottomStart,
        offset = IntOffset(0, -anchorHeightPx),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = false),
    ) {
        // REGULAR：介于底栏（THICK）与输入框（ULTRA_THIN）之间不与底栏糊成一片；非胶囊 ⇒ capsule = false、圆角 radiusLg；W128 宽 264dp（280 时右缘贴屏裁角）+ 实底（退化玻璃 0.22 透字）。
        LiquidGlassSurface(
            modifier = Modifier
                .padding(bottom = 8.dp)
                .width(256.dp)
                .background(
                    LocalGlassColors.current.glassTint.copy(alpha = 0.96f),
                    RoundedCornerShape(GlassDefaults.RadiusLg),
                ),
            material = GlassMaterial.REGULAR,
            cornerRadius = GlassDefaults.RadiusLg,
            capsule = false,
            contentPadding = PaddingValues(vertical = 6.dp),
        ) {
            // heightIn(max = 220.dp) 逐字保留；verticalScroll 补回 M3 菜单自带的滚动（8 项会超上限）。
            Column(modifier = Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
                for (name in matched.take(8)) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalGlassColors.current.onGlass,
                        modifier = Modifier.fillMaxWidth()
                            .clickable(role = Role.Button) { onPickSkill(name) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }
}

/** 待发送附件缩略条：仅图片有缩略图；56dp 方 + 右上删除键（比输入栏矮，不顶键盘）。 */
@Composable
private fun AttachmentStrip(
    attachments: List<Attachment>,
    onRemove: ((String) -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        for (attachment in attachments) {
            Box(modifier = Modifier.size(56.dp)) {
                if (attachment.kind == AttachmentKind.IMAGE && attachment.localPath.isNotBlank()) {
                    GlassImageThumb(
                        uri = attachment.localPath,
                        modifier = Modifier.size(56.dp),
                        contentDescription = attachment.name,
                    )
                } else {
                    Text(
                        text = safeCutChars(attachment.name, 8),
                        style = MaterialTheme.typography.labelSmall,
                        color = LocalGlassColors.current.onGlassSubtle,
                        modifier = Modifier.align(Alignment.Center).photoGuardChip(horizontal = 6.dp),
                    )
                }
                if (onRemove != null) {
                    GlassIconButton(
                        icon = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.chat_action_remove_attachment),
                        onClick = { onRemove(attachment.id) },
                        modifier = Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-8.dp)), // W142 F3：圆心落右上角半悬空
                        size = 20.dp,
                        iconSize = 12.dp,
                        contentPadding = PaddingValues(2.dp),
                    )
                }
            }
        }
    }
}

/** 发送 / 停止二合一：containerColor 非空自动关玻璃；流式中恒可点（停止随时可用）。 */
@Composable
private fun SendButton(
    isStreaming: Boolean,
    enabled: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
) {
    val colors = LocalGlassColors.current
    val active = if (isStreaming) true else enabled
    GlassIconButton(
        icon = if (isStreaming) Icons.Filled.Stop else Icons.Filled.ArrowUpward,
        contentDescription = stringResource(
            if (isStreaming) R.string.chat_action_stop else R.string.chat_action_send,
        ),
        onClick = { if (isStreaming) onStop() else onSend() },
        enabled = active,
        containerColor = if (active) colors.accent else colors.accentMuted,
        contentColor = colors.onAccent,
    )
}
