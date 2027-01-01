package com.rickeal.liquidharness.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.data.EndpointSaveError
import com.rickeal.liquidharness.core.data.ProbeOutcome
import com.rickeal.liquidharness.core.design.GlassButton
import com.rickeal.liquidharness.core.design.GlassConfirmDialog
import com.rickeal.liquidharness.core.design.GlassIconButton
import com.rickeal.liquidharness.core.design.GlassMaterial
import com.rickeal.liquidharness.core.design.GlassScaffold
import com.rickeal.liquidharness.core.design.GlassSwitch
import com.rickeal.liquidharness.core.design.GlassTextField
import com.rickeal.liquidharness.core.design.GlassTint
import com.rickeal.liquidharness.core.design.GlassTopBar
import com.rickeal.liquidharness.core.design.LocalBottomBarOverlay
import com.rickeal.liquidharness.core.design.LocalGlassColors
import com.rickeal.liquidharness.core.design.TabDockButtonBottomMargin
import com.rickeal.liquidharness.core.design.TabDockButtonSize
import com.rickeal.liquidharness.core.model.RemoteEndpoint
import com.rickeal.liquidharness.core.model.UiPreset

/** 默认上下文窗口：与旧仓 / 服务端常见默认一致（32K）。 */
private const val DEFAULT_CONTEXT_LENGTH = 32_768

/** 端点编辑 / 新增页。密钥纪律：输入框永远密码态且已存密钥不回填（只提示「留空沿用」）；只有 API Key 一格用 M3 OutlinedTextField（GlassTextField 无 visualTransformation）。 */
@Composable
fun EndpointEditScreen(
    initial: RemoteEndpoint?,
    probing: Boolean,
    probeResult: ProbeOutcome?,
    saveError: EndpointSaveError?,
    deleteError: EndpointSaveError? = null,
    deleting: Boolean = false,
    hasStoredSecret: Boolean,
    onBack: () -> Unit,
    onSave: (RemoteEndpoint, String?) -> Unit,
    onTest: (RemoteEndpoint, String?) -> Unit,
    onDelete: (String) -> Unit,
) {
    val key = initial?.id ?: "new"
    var name by rememberSaveable(key) { mutableStateOf(initial?.name.orEmpty()) }
    var baseUrl by rememberSaveable(key) { mutableStateOf(initial?.baseUrl.orEmpty()) }
    var modelId by rememberSaveable(key) { mutableStateOf(initial?.modelId.orEmpty()) }
    var contextLength by rememberSaveable(key) {
        mutableStateOf((initial?.contextLength ?: DEFAULT_CONTEXT_LENGTH).toString())
    }
    var allowPrivate by rememberSaveable(key) {
        mutableStateOf(initial?.allowPrivateNetwork ?: false)
    }
    // ⚠️ API Key 不进 rememberSaveable：会进 onSaveInstanceState Bundle（外审 P1-1 点名的第六处泄漏面）。
    var apiKey by remember(key) { mutableStateOf("") }
    var pendingDelete by remember(key) { mutableStateOf(false) }

    // W8：高级配置草稿（用 remember 非 Saveable：旋转丢失可接受）；draft 以它为基底 copy。
    var advanced by remember(key) { mutableStateOf(initial ?: RemoteEndpoint(preset = UiPreset.CUSTOM)) }

    val draft = remember(initial, name, baseUrl, modelId, contextLength, allowPrivate, advanced) {
        advanced.copy(
            name = name.trim(),
            baseUrl = baseUrl.trim(),
            modelId = modelId.trim(),
            contextLength = contextLength.toIntOrNull() ?: DEFAULT_CONTEXT_LENGTH,
            allowPrivateNetwork = allowPrivate,
        )
    }
    val valid = name.isNotBlank() && baseUrl.isNotBlank() && modelId.isNotBlank()

    GlassScaffold(
        topBar = {
            GlassTopBar(
                title = stringResource(
                    if (initial == null) R.string.settings_add_endpoint else R.string.settings_edit_endpoint,
                ),
                modifier = Modifier.statusBarsPadding(),
                navigationIcon = {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.settings_back),
                        onClick = onBack,
                    )
                },
            )
        },
    ) { _ ->
        val scrollState = rememberScrollState()
        Column(
            modifier = endpointEditScrollModifier(scrollState),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LabeledField(
                label = stringResource(R.string.settings_endpoint_name),
                value = name,
                onValueChange = { name = it },
            )
            LabeledField(
                label = stringResource(R.string.settings_endpoint_base_url),
                value = baseUrl,
                onValueChange = { baseUrl = it },
                placeholder = "https://api.openai.com/v1",
            )
            LabeledField(
                label = stringResource(R.string.settings_endpoint_model),
                value = modelId,
                onValueChange = { modelId = it },
            )
            ApiKeyField(
                apiKey = apiKey,
                onApiKeyChange = { apiKey = it },
                hasStoredSecret = hasStoredSecret,
            )
            LabeledField(
                label = stringResource(R.string.settings_endpoint_context),
                value = contextLength,
                onValueChange = { contextLength = it.filter(Char::isDigit) },
                keyboardType = KeyboardType.Number,
            )
            PrivateNetworkRow(
                checked = allowPrivate,
                onCheckedChange = { allowPrivate = it },
            )
            AdvancedConfigSection(
                initial = advanced,
                onChange = { advanced = it },
            )
            EndpointActions(
                valid = valid,
                probing = probing,
                probeResult = probeResult,
                saveError = saveError,
                deleteError = deleteError,
                canDelete = initial != null,
                onSaveClick = { onSave(draft, apiKey.ifBlank { null }) },
                onTestClick = { onTest(draft, apiKey.ifBlank { null }) },
                onDeleteClick = { pendingDelete = true },
            )
        }
    }

    EndpointDeleteConfirm(initial, pendingDelete, { pendingDelete = false }, onDelete, deleting)
}

/**
 * 编辑屏滚动视口 modifier（W221 P2 真机拆分：EndpointEditScreen 原贴 G11 120 行顶）：
 * 键盘/导航栏 inset + 底部内缩收起态坞按钮占位（56dp + 10dp，内容不再渲染在按钮后面）
 * + 滚动 + 内容边距。scrollState 由调用方 remember（挂起点不在本函数）；
 * 本函数读 LocalBottomBarOverlay.current（CompositionLocal），故须 @Composable。
 */
@Composable
private fun endpointEditScrollModifier(scrollState: ScrollState): Modifier =
    Modifier
        .fillMaxSize()
        // 键盘升起时必须把可滚动视口压短（edge-to-edge 下系统不会自动顶）；先 ime 后 nav：ime 不含导航栏高度。
        .imePadding()
        .navigationBarsPadding()
        .padding(bottom = TabDockButtonSize + TabDockButtonBottomMargin)
        .verticalScroll(scrollState)
        .padding(horizontal = 14.dp, vertical = 12.dp)
        .padding(bottom = LocalBottomBarOverlay.current)

@Composable
private fun EndpointDeleteConfirm(
    initial: RemoteEndpoint?,
    pendingDelete: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    deleting: Boolean,
) {
    if (!pendingDelete || initial == null) return
    GlassConfirmDialog(
        title = stringResource(R.string.settings_endpoint_delete_title),
        message = stringResource(R.string.settings_endpoint_delete_message, initial.name),
        cancelText = stringResource(R.string.settings_action_cancel),
        confirmText = stringResource(R.string.settings_action_delete),
        onDismissRequest = onDismiss,
        // W182：只调 onConfirm（不得提前清 pendingDelete —— 那会卸载宿主、腰斩退场动画）。
        onConfirm = { onConfirm(initial.id) },
        // W185：删除在途禁用确认键（与列表页同款，防再次确认 ⇒ delete() 静默早退）。
        confirmEnabled = !deleting,
    )
}

@Composable
private fun LabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FieldLabel(label)
        GlassTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * API Key 一格：密码态 + 「已保存，留空沿用」提示。见 [EndpointEditScreen] 的 KDoc「密钥的显示纪律」——
 * 这一格刻意不用 `GlassTextField`。
 */
@Composable
private fun ApiKeyField(
    apiKey: String,
    onApiKeyChange: (String) -> Unit,
    hasStoredSecret: Boolean,
) {
    Column {
        FieldLabel(stringResource(R.string.settings_endpoint_key))
        OutlinedTextField(
            value = apiKey,
            onValueChange = onApiKeyChange,
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
        )
        if (hasStoredSecret && apiKey.isEmpty()) {
            Text(
                text = stringResource(R.string.settings_endpoint_key_kept),
                style = MaterialTheme.typography.labelSmall,
                color = LocalGlassColors.current.onGlassSubtle,
            )
        }
    }
}

@Composable
private fun PrivateNetworkRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.settings_endpoint_private),
            style = MaterialTheme.typography.bodyMedium,
            color = LocalGlassColors.current.onGlass,
            modifier = Modifier.weight(1f),
        )
        GlassSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** 校验提示 + 探测结果 + 保存 / 测试 / 删除。 */
@Composable
private fun EndpointActions(
    valid: Boolean,
    probing: Boolean,
    probeResult: ProbeOutcome?,
    saveError: EndpointSaveError?,
    deleteError: EndpointSaveError?,
    canDelete: Boolean,
    onSaveClick: () -> Unit,
    onTestClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val colors = LocalGlassColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!valid) {
            Text(
                text = stringResource(R.string.settings_required_hint),
                style = MaterialTheme.typography.bodySmall,
                color = colors.danger,
            )
        }
        // 保存失败必须压在这一屏：用户点完保存如果只看到「什么都没发生」，会以为已经存上了（UNSAFE_URL / SECRET_WRITE_FAILED 都是静默高危态）。
        saveError?.let { err ->
            Text(
                text = stringResource(
                    when (err) {
                        EndpointSaveError.UNSAFE_URL -> R.string.settings_save_error_unsafe_url
                        EndpointSaveError.SECRET_WRITE_FAILED ->
                            R.string.settings_save_error_secret_write_failed
                        EndpointSaveError.SAVE_FAILED -> R.string.settings_save_error_save_failed
                        // 仅删除链会抛（W183）；保存侧到不了这里，W185 给独立兜底文案——旧兜底「端点未保存」与删除链语义（端点仍在、密钥已丢）相反，防将来误接时误导。
                        EndpointSaveError.SECRET_RESTORE_FAILED -> R.string.settings_save_error_restore_failed
                        EndpointSaveError.ADVANCED_INVALID -> R.string.settings_save_error_advanced_invalid
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.danger,
            )
        }
        if (deleteError != null) {
            Text(
                text = stringResource(deleteErrorRes(deleteError)),
                style = MaterialTheme.typography.bodySmall,
                color = colors.danger,
            )
        }
        if (probing) {
            Text(
                text = stringResource(R.string.settings_testing),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onGlassMuted,
            )
        }
        probeResult?.let { outcome ->
            Text(
                text = if (outcome.ok) {
                    stringResource(R.string.settings_test_ok, outcome.latencyMillis.toInt())
                } else {
                    stringResource(R.string.settings_test_fail, outcome.detail)
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (outcome.ok) colors.accent else colors.danger,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassButton(
                text = stringResource(R.string.settings_action_save),
                tint = GlassTint.Accent,
                onClick = onSaveClick,
                enabled = valid,
            )
            GlassButton(
                text = stringResource(R.string.settings_action_test),
                onClick = onTestClick,
                enabled = valid && !probing,
                loading = probing,
                material = GlassMaterial.THIN,
            )
        }
        if (canDelete) {
            GlassButton(
                text = stringResource(R.string.settings_action_delete),
                tint = GlassTint.Danger,
                onClick = onDeleteClick,
                material = GlassMaterial.THIN,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = LocalGlassColors.current.onGlassMuted,
    )
}
