package com.rickeal.liquidharness.feature.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.GlassButton
import com.rickeal.liquidharness.core.design.GlassMaterial
import com.rickeal.liquidharness.core.design.GlassSegmented
import com.rickeal.liquidharness.core.design.GlassTextField
import com.rickeal.liquidharness.core.design.GlassTint
import com.rickeal.liquidharness.core.design.LiquidDialog
import com.rickeal.liquidharness.core.design.LocalGlassColors
import com.rickeal.liquidharness.core.design.motion.circularReveal
import com.rickeal.liquidharness.core.design.motion.rememberCircularRevealState
import com.rickeal.liquidharness.core.model.AgentMode

/**
 * 对话参数二级页（W100/批D）：模式轴 + 提示词模板。三段模式选择器此前压在输入框正上方
 * 与「发送前最需要看到的东西」争视觉带，而它是**低频设置** ⇒ 搬二级页，输入区只留只读徽标。
 * 模板是「快照」不是「实时」：本页编辑的是**下一段对话**的默认模板；当前会话用
 * `ConversationIdentity.promptTemplate` 建会话快照 —— system 段在 run 内必须字节稳定
 * （`AgentPromptComposer` A8），中途换模板 = 整段前缀按全价重算（页面须讲给用户听）。
 *
 * @param mode 当前会话模式（只读回显，切换立即生效）。
 * @param templateDraft 设置里的默认模板（本页编辑对象）。
 * @param onSaveTemplate 空串 = 恢复默认（写回 `DEFAULT_PROMPT_TEMPLATE`）。
 */
@Composable
internal fun ChatParamsSheet(
    visible: Boolean,
    mode: AgentMode,
    modeEnabled: Boolean,
    onPickMode: (AgentMode) -> Unit,
    templateDraft: String,
    onSaveTemplate: (String) -> Unit,
    defaultMode: AgentMode,
    onSetDefaultMode: ((AgentMode) -> Unit)?,
    onDismiss: () -> Unit,
) {
    if (!visible) return
    // 进场圆波形（F3 风格）：从右上角（顶栏入口的位置）圆形展开。
    // 只驱动 draw 失效，不参与重组 —— 见 `circularReveal` 的 KDoc。
    val reveal = rememberCircularRevealState()
    // 面板尺寸要等布局后才知道：原点取「右上角」（顶栏入口的位置）必须用实测宽高，
    // 不能写 Float.MAX_VALUE（maxRadius 会算出 Infinity ⇒ 动画等于没有）。
    var panel by remember { mutableStateOf(IntSize.Zero) }
    // W133 写法一：文字色就地读 LocalGlassColors.current（外层 val 求值于 overlay provider 外 ⇒ 浅色快照深墨字压深面板）；就地 current 落 provider 内拿白族 onOverlayMuted。
    // 草稿是本页局部状态：输入过程中不写盘，保存才落盘（与端点编辑同款）。
    // ⚠️ 必须声明在 LiquidDialog **之前**：actions 槽与 content 槽是两个独立 lambda，
    // 声明在 content 里会让保存读到入参旧值（W100 真机实摔：点保存后设置没变）。
    var draft by remember(templateDraft) { mutableStateOf(templateDraft) }
    LiquidDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.chat_params_title),
        subtitle = stringResource(R.string.chat_params_subtitle),
        actions = { dismiss ->
            GlassButton(
                text = stringResource(R.string.chat_params_reset),
                onClick = { onSaveTemplate("") },
                material = GlassMaterial.THIN,
            )
            GlassButton(
                text = stringResource(R.string.chat_params_save),
                tint = GlassTint.Accent,
                onClick = { onSaveTemplate(draft); dismiss() },
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { panel = it }
                .circularReveal(
                    progress = { reveal.progress.value },
                    origin = { Offset(panel.width.toFloat(), 0f) },
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LaunchedEffect(panel) {
                if (panel != IntSize.Zero) reveal.expand(Offset(panel.width.toFloat(), 0f))
            }
            Text(
                text = stringResource(R.string.chat_params_mode),
                style = MaterialTheme.typography.labelLarge,
                color = LocalGlassColors.current.onGlassMuted,
            )
            ModeSelector(current = mode, enabled = modeEnabled, onPick = onPickMode)
            if (onSetDefaultMode != null) {
                Text(
                    text = stringResource(R.string.chat_params_default_mode),
                    style = MaterialTheme.typography.labelLarge,
                    color = LocalGlassColors.current.onGlassMuted,
                )
                // W100/Q1-2：`setAgentMode` 此前全仓零调用点 ⇒ 默认模式恒 AGENT。
                // 这一行是它的唯一写入口（只影响之后的新对话）。
                ModeSelector(
                    current = defaultMode,
                    enabled = true,
                    onPick = onSetDefaultMode,
                )
            }
            Text(
                text = stringResource(R.string.chat_params_template_label),
                style = MaterialTheme.typography.labelLarge,
                color = LocalGlassColors.current.onGlassMuted,
            )
            GlassTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = stringResource(R.string.chat_params_template_placeholder),
                maxLines = 8,
            )
            Text(
                text = stringResource(R.string.chat_params_template_hint),
                style = MaterialTheme.typography.bodySmall,
                color = LocalGlassColors.current.onGlassMuted,
            )
        }
    }
}

/**
 * 模式选择器（W99 引入，W100 随参数页迁入本文件）。
 *
 * 三段用 [GlassSegmented] 而不是三个开关：模式是**互斥单值**，开关会允许
 * 「只读 + 执行同时成立」这种没有语义的状态。文案全部走 strings.xml（G16）。
 */
@Composable
internal fun ModeSelector(
    current: AgentMode,
    enabled: Boolean,
    onPick: (AgentMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val modes = AgentMode.values().toList()
    val labels = listOf(
        stringResource(R.string.chat_mode_ask),
        stringResource(R.string.chat_mode_plan),
        stringResource(R.string.chat_mode_agent),
    )
    GlassSegmented(
        items = labels,
        selectedIndex = modes.indexOf(current).coerceAtLeast(0),
        onSelected = { index -> modes.getOrNull(index)?.let(onPick) },
        modifier = modifier,
        enabled = enabled,
    )
}
