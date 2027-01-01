package com.rickeal.liquidharness.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.GlassButton
import com.rickeal.liquidharness.core.design.GlassChip
import com.rickeal.liquidharness.core.design.GlassMaterial
import com.rickeal.liquidharness.core.design.GlassSettingRow
import com.rickeal.liquidharness.core.design.GlassTextField
import com.rickeal.liquidharness.core.design.GlassTint
import com.rickeal.liquidharness.core.design.LiquidDialog
import com.rickeal.liquidharness.core.design.LocalGlassColors
import com.rickeal.liquidharness.core.model.OUTPUT_SCHEMA_MAX_FIELDS
import com.rickeal.liquidharness.core.model.OUTPUT_SCHEMA_SUPPORTED_TYPES
import com.rickeal.liquidharness.core.model.OutputSchemaField
import com.rickeal.liquidharness.core.model.OutputSchemaSpec
import com.rickeal.liquidharness.core.model.OutputSchemaViolation
import com.rickeal.liquidharness.core.model.ToolParamType
import com.rickeal.liquidharness.core.model.outputSchemaFieldViolation
import com.rickeal.liquidharness.core.model.validateOutputSchemaSpec

/**
 * W218 结构化输出的字段编辑器（v1 最小可用，**零自由文本 JSON**）。单独成文件：
 * `EndpointAdvancedConfig.kt` 已 233/500 行，编辑器放进来会顶到上限（G10 触顶先拆）。
 *
 * 每字段：名称（ASCII 标识符）/ 类型（四选一芯片）/ 说明（可空）/ 枚举值（仅 STRING，
 * 逗号分隔，可空）；支持增删。**没有「可选字段」概念**（strict 模式全必填）。
 * 保存时过 core-model 的纯函数校验（[validateOutputSchemaSpec]），非法项就地报错不落盘。
 * 弹窗走 [LiquidDialog]（玻璃系；M3 AlertDialog 有白名单绊线，见 DestructiveConfirmInventoryTest）。
 * 中文只进 strings_advanced.xml（G16）；纯逻辑（CSV 解析 / 校验映射）是顶层非 Compose 函数，
 * 由 `OutputSchemaEditorTest` 在 JVM 上行使。
 */

/** 一行字段草稿。enum 以 **CSV 原文**持有（切型不丢字），仅 STRING 型落盘时解析。 */
internal data class OutputSchemaFieldDraft(
    val name: String = "",
    val type: ToolParamType = ToolParamType.STRING,
    val description: String = "",
    val enumCsv: String = "",
) {
    fun toField(): OutputSchemaField = OutputSchemaField(
        name = name.trim(),
        type = type,
        description = description.trim(),
        enumValues = if (type == ToolParamType.STRING) parseEnumCsv(enumCsv) else emptyList(),
    )
}

/** 「a, b,,c」⇒ [a, b, c]（trim、丢空段）。**不去重** —— 重复是校验错误，不静默吞。 */
internal fun parseEnumCsv(raw: String): List<String> =
    raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }

/** 单行草稿的就地校验（保存前逐行跑）；null = 该行合法。重名靠 `all` 跨行判定。 */
internal fun draftFieldViolation(
    draft: OutputSchemaFieldDraft,
    all: List<OutputSchemaFieldDraft>,
): OutputSchemaViolation? = outputSchemaFieldViolation(draft.toField(), all.map { it.toField() })

/** 违规码 → 文案资源。全表映射（六个码互不相同），由单测钉住。 */
internal fun violationRes(violation: OutputSchemaViolation): Int = when (violation) {
    OutputSchemaViolation.SPEC_NAME_INVALID -> R.string.adv_schema_err_spec_name
    OutputSchemaViolation.TOO_MANY_FIELDS -> R.string.adv_schema_err_too_many
    OutputSchemaViolation.FIELD_NAME_INVALID -> R.string.adv_schema_err_name
    OutputSchemaViolation.FIELD_NAME_CREDENTIALISH -> R.string.adv_schema_err_credentialish
    OutputSchemaViolation.FIELD_DUPLICATE -> R.string.adv_schema_err_duplicate
    OutputSchemaViolation.FIELD_TYPE_UNSUPPORTED -> R.string.adv_schema_err_type
    OutputSchemaViolation.ENUM_INVALID -> R.string.adv_schema_err_enum
}

/** 「Schema 字段（N）· 编辑」入口行（既有 GlassSettingRow 风格，右侧默认箭头）。 */
@Composable
internal fun OutputSchemaEditorRow(count: Int, onClick: () -> Unit) {
    GlassSettingRow(
        title = stringResource(R.string.adv_schema_fields_row, count),
        onClick = onClick,
    )
}

/** 字段编辑对话框。每次打开重建状态（条件组合，remember 即可，无需 Saveable）。 */
@Composable
internal fun OutputSchemaEditorDialog(
    initial: OutputSchemaSpec?,
    onDismiss: () -> Unit,
    onSaved: (OutputSchemaSpec) -> Unit,
) {
    val drafts = remember {
        mutableStateListOf<OutputSchemaFieldDraft>().apply {
            initial?.fields?.let { fields ->
                addAll(
                    fields.map {
                        OutputSchemaFieldDraft(
                            name = it.name,
                            type = it.type,
                            description = it.description,
                            enumCsv = it.enumValues.joinToString(", "),
                        )
                    },
                )
            }
        }
    }
    var rowErrors by remember { mutableStateOf<Map<Int, OutputSchemaViolation>>(emptyMap()) }
    var topErrorRes by remember { mutableStateOf<Int?>(null) }

    /** 校验 + 组装；null = 有违规（已写进 rowErrors / topErrorRes 就地显示），调用方不得关对话框。 */
    fun save(): OutputSchemaSpec? {
        val rowViolations = drafts.mapIndexedNotNull { index, draft ->
            draftFieldViolation(draft, drafts)?.let { index to it }
        }.toMap()
        rowErrors = rowViolations
        // v1 不开放 name 编辑：原值合法则保留，否则回落默认 —— 避免手改坏 name 的
        // endpoints.json 在编辑器里永远存不了（name 不是本对话框可修的字段）。
        // 静默回落为有意行为（W219 评估）：回落本身已把坏 name 修好；而上屏通道撑不过
        // dismiss —— topErrorRes 随对话框关闭消失，模块内无 Snackbar，提示无落点。
        val name = initial?.name
            ?.takeIf { validateOutputSchemaSpec(OutputSchemaSpec(name = it)) == null }
            ?: OutputSchemaSpec().name
        val spec = OutputSchemaSpec(name = name, fields = drafts.map { it.toField() })
        val whole = validateOutputSchemaSpec(spec)
        topErrorRes = whole?.let { violationRes(it) }
        return if (rowViolations.isEmpty() && whole == null) spec else null
    }

    LiquidDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.adv_schema_editor_title),
        actions = { dismiss ->
            // W174/W175 纪律：先 dismiss() 播退场动画再回调，acted 守卫挡退场期二次点击。
            var acted by remember { mutableStateOf(false) }
            GlassButton(
                text = stringResource(R.string.settings_action_cancel),
                onClick = { if (!acted) { acted = true; dismiss(); onDismiss() } },
                material = GlassMaterial.THIN,
            )
            GlassButton(
                text = stringResource(R.string.adv_schema_save),
                tint = GlassTint.Accent,
                enabled = drafts.isNotEmpty(),
                onClick = {
                    if (acted) return@GlassButton
                    // W218 真机：必须**先校验再关**——旧序先 dismiss() 再 save()，非法输入时对话框
                    // 直接消失、零报错、草稿丢失（「就地报错不落盘」未兑现）。
                    val spec = save() ?: return@GlassButton
                    acted = true
                    dismiss()
                    onSaved(spec)
                },
            )
        },
    ) {
        // ⚠️ 不得再套 verticalScroll：LiquidDialog 的内容区自带滚动，嵌套滚动容器会被以无限高
        // 度测量 ⇒ `Vertically scrollable component was measured with an infinity maximum height`
        // 直接 FATAL（W218 真机打开本对话框即崩）。字段多时由对话框自身滚动承载。
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            topErrorRes?.let { res ->
                Text(
                    text = stringResource(res),
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalGlassColors.current.tintPair(GlassTint.Danger).second,
                )
            }
            drafts.forEachIndexed { index, draft ->
                FieldDraftRow(
                    draft = draft,
                    violation = rowErrors[index],
                    canRemove = drafts.size > 1,
                    onDraftChange = { drafts[index] = it },
                    onRemove = { drafts.removeAt(index) },
                )
            }
            GlassButton(
                text = stringResource(R.string.adv_schema_add_field),
                material = GlassMaterial.THIN,
                enabled = drafts.size < OUTPUT_SCHEMA_MAX_FIELDS,
                onClick = { drafts.add(OutputSchemaFieldDraft()) },
            )
        }
    }
}

/** 一行字段：名称 + 移除 / 就地错误 / 四型芯片 / 说明 / 枚举 CSV（仅 STRING 显示）。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FieldDraftRow(
    draft: OutputSchemaFieldDraft,
    violation: OutputSchemaViolation?,
    canRemove: Boolean,
    onDraftChange: (OutputSchemaFieldDraft) -> Unit,
    onRemove: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            GlassTextField(
                value = draft.name,
                onValueChange = { onDraftChange(draft.copy(name = it)) },
                placeholder = stringResource(R.string.adv_schema_field_name),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            if (canRemove) {
                GlassButton(
                    text = stringResource(R.string.adv_schema_remove_field),
                    material = GlassMaterial.THIN,
                    onClick = onRemove,
                )
            }
        }
        violation?.let {
            Text(
                text = stringResource(violationRes(it)),
                style = MaterialTheme.typography.labelSmall,
                color = LocalGlassColors.current.tintPair(GlassTint.Danger).second,
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OUTPUT_SCHEMA_SUPPORTED_TYPES.forEach { type ->
                GlassChip(
                    text = type.jsonName,
                    selected = draft.type == type,
                    onClick = { onDraftChange(draft.copy(type = type)) },
                )
            }
        }
        GlassTextField(
            value = draft.description,
            onValueChange = { onDraftChange(draft.copy(description = it)) },
            placeholder = stringResource(R.string.adv_schema_field_desc),
            singleLine = true,
        )
        if (draft.type == ToolParamType.STRING) {
            GlassTextField(
                value = draft.enumCsv,
                onValueChange = { onDraftChange(draft.copy(enumCsv = it)) },
                placeholder = stringResource(R.string.adv_schema_field_enum),
                singleLine = true,
            )
        }
    }
}
