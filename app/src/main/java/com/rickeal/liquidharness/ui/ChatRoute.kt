package com.rickeal.liquidharness.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rickeal.liquidharness.core.data.AppContainer
import com.rickeal.liquidharness.core.overlay.LocalDrawerNewConversationTick
import com.rickeal.liquidharness.core.model.ChatMessage
import com.rickeal.liquidharness.feature.chat.ChatScreen
import com.rickeal.liquidharness.feature.chat.ChatViewModel
import com.rickeal.liquidharness.feature.chat.rememberFilePicker
import com.rickeal.liquidharness.feature.chat.rememberImagePicker
import com.rickeal.liquidharness.feature.chat.ModelEndpointSheet
import com.rickeal.liquidharness.core.data.SettingsRepository
import com.rickeal.liquidharness.core.model.AgentMode

@Composable
internal fun ChatRoute(
    container: AppContainer,
    onOpenSettings: () -> Unit,
    onOpenSandbox: () -> Unit,
    onOpenDrawer: () -> Unit,
    pendingImport: MutableState<List<ChatMessage>?>,
) {
    val viewModel: ChatViewModel = viewModel(factory = ChatViewModel.Factory(container))
    val state by viewModel.state.collectAsStateWithLifecycle()
    // W16 后用户追加：对话框 `/` 指令与 `@` 引用以手动触发 skill（下拉列表数据源）。
    val skillNames by viewModel.skillNames.collectAsStateWithLifecycle()
    // W123：存在可回退父对话才出「回到父对话」菜单项（null = 不渲染，见 ChatTopBar 纪律）。
    val canReturnToParent by viewModel.canReturnToParent.collectAsStateWithLifecycle()

    // 从设置页返回时端点可能变了，必须重读 —— 否则顶栏显示旧模型而请求已用新端点发出。W196：技能名同理（技能页新建 / 停用后 `/`、`@` 白名单跟着更新）。
    LaunchedEffect(Unit) { viewModel.refreshEndpoint(); viewModel.refreshSkillNames() }
    // W196（C2）：抽屉「新建对话」信号（外壳下发的计数）。基线取进入组合时的值 ⇒ 重入对话页不重复触发。
    val drawerNewTick = LocalDrawerNewConversationTick.current
    var handledDrawerTick by remember { mutableIntStateOf(drawerNewTick) }
    LaunchedEffect(drawerNewTick) {
        if (drawerNewTick != handledDrawerTick) { handledDrawerTick = drawerNewTick; viewModel.newConversation() }
    }

    // 消费会话导入。**先取快照再清空**：`importConversation` 会重置整个 state，若先清信箱再读，遇到重组时序问题就会导入一份空列表（= 清空当前对话）。W186：切换在途被丢弃（返回 false）时保留待导，switching 收口后 LaunchedEffect 重启重试。
    val imported = pendingImport.value
    val switching = state.identitySwitching
    LaunchedEffect(imported, switching) {
        if (imported == null || switching) return@LaunchedEffect
        if (viewModel.importConversation(imported)) pendingImport.value = null
    }

    // SAF 图片/文本选择器：回调只把 uri 交给 ViewModel —— 解码在 AttachmentImporter（IO 线程）。
    val pickImage = com.rickeal.liquidharness.feature.chat.rememberImagePicker { uri, name ->
        viewModel.attachImage(uri, name)
    }
    val pickText = com.rickeal.liquidharness.feature.chat.rememberFilePicker { uri, name ->
        viewModel.attachText(uri, name)
    }

    // W8：Markdown 渲染开关。单一真值源 = DataStore，直接 collect 下传（不进 ChatUiState）。
    val renderMarkdown = container.settings.markdownRender.collectAsStateWithLifecycle(
        com.rickeal.liquidharness.core.data.SettingsRepository.DEFAULT_MARKDOWN_RENDER,
    )
    // W8（NEW-D）：图片入口闸门 —— 端点声明支持图片输入才接回调；未启用时保留禁用态入口 + 无障碍原因（W9-01 P1-3：能力位直接 collect 活跃端点流，落盘即更新）。
    // W100/批D：模板与默认模式同理 —— 单一真值源 = DataStore，直接 collect 下传不进 ChatUiState。
    val promptTemplate = container.settings.promptTemplate.collectAsStateWithLifecycle(
        com.rickeal.liquidharness.core.data.SettingsRepository.DEFAULT_PROMPT_TEMPLATE,
    )
    // W100/Q1-2：默认模式的**唯一写入口**（`setAgentMode` 此前全仓 0 调用者）。
    val defaultMode = container.settings.agentMode.collectAsStateWithLifecycle(com.rickeal.liquidharness.core.model.AgentMode.AGENT)
    val endpointGate by container.activeEndpointFlow.collectAsStateWithLifecycle(null)
    val visionEnabled = endpointGate?.supportsVision == true
    // W126 批B（①）：模型端点抽屉（输入栏下角徽标入口；sheet 挂在路由层，container 在此）。
    var showEndpointSheet by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    ChatScreen(
        state = state,
        onInputChange = viewModel::onInputChange,
        onSend = viewModel::send,
        onStop = viewModel::stop,
        onOpenSettings = onOpenSettings,
        onDismissError = viewModel::dismissError,
        // 授权卡的三个键：裁决经 CompletableDeferred 回传给内核（见 resolveApproval）。
        onResolveApproval = viewModel::resolveApproval,
        onOpenDrawer = onOpenDrawer,
        onOpenSandbox = onOpenSandbox,
        onNewConversation = { viewModel.newConversation() },
        // W110 批4：分支入口（溢出菜单；新会话 id + 同 sandboxId）。
        onBranchConversation = viewModel::branchConversation,
        // W123：回到父对话（分支单向门收口；仅存在父链接时渲染）。
        onReturnToParent = if (canReturnToParent) viewModel::returnToParent else null,
        onPickImage = if (visionEnabled) pickImage else null,
        onPickText = pickText,
        onRemoveAttachment = viewModel::removeAttachment,
        imageInputLocked = !visionEnabled,
        renderMarkdown = renderMarkdown.value,
        // 手动压缩（W6）：入口 → 二次确认（ChatScreen 里）→ ViewModel 压缩。
        onCompressContext = viewModel::compressContext,
        onUndoCompress = viewModel::undoCompress,
        // W16 后用户追加：对话框 `/` 指令与 `@` 引用以手动触发 skill。
        skillNames = skillNames,
        // W99：会话模式切换（只读 / 计划 / 执行）；切换只改下一次发送的工具面。W100/批D：模式选择器与模板一起搬进「对话参数」二级页。
        onModeChange = viewModel::setMode,
        onSaveTemplate = viewModel::saveTemplate,
        templateDraft = promptTemplate.value,
        defaultMode = defaultMode.value,
        // W101/P1-2：走 ViewModel 的写口 —— 它同时刷新 `defaultMode` 缓存并写盘（此前直写 DataStore，`newConversation()` 读到的仍是 init 时的旧值）。
        onSetDefaultMode = viewModel::setDefaultMode,
        // W129：端点抽屉入口改到顶栏 Liquid 标题胶囊（ChatTopBar）。
        onOpenEndpointPicker = { showEndpointSheet = true },
    )
    if (showEndpointSheet) {
        ModelEndpointSheet(
            container = container,
            visible = showEndpointSheet,
            onDismiss = { showEndpointSheet = false },
            onOpenSettings = onOpenSettings,
            // W128 P1-1：端点/窗口档位写盘后刷新 ChatViewModel（顶栏 / 徽标 / contextLimit）。
            onEndpointChanged = { scope.launch { viewModel.refreshEndpoint() } },
        )
    }
}

