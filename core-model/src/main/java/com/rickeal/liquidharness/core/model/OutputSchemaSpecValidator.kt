package com.rickeal.liquidharness.core.model

/**
 * [OutputSchemaSpec] 的纯函数校验（W218）。两道消费口共用同一份：
 * - **adapter fail-closed**（`OutputSchemaBody.kt`）：非法 ⇒ 当作未设置，不发 `response_format`；
 * - **feature-settings 编辑器**（`OutputSchemaEditor.kt`）：保存前逐行跑，非法项就地报错不落盘。
 * 错误码是英文常量（`core-model` 不落中文，G16）；文案映射在 feature-settings 侧。
 * 字段名凭据词判红（`FIELD_NAME_CREDENTIALISH`，W219）：形态合法但带 `api_key` / `token` 等
 * 凭据词根的字段名会随 schema 上行、模型按 schema 回的 JSON 又经 displayOutput 上屏 ——
 * `SecretRedactor` 按键名语义脱敏，语义相撞会把上屏 JSON 打成 `***`，宁可让用户改名。
 * 独立成文件：`core-model` 单文件上限 300（G10），不与数据类挤一个文件。
 */

/** 校验错误码。`NAME_INVALID` / `TOO_MANY_FIELDS` 是 spec 级；其余可按字段行就地报错。 */
enum class OutputSchemaViolation {
    SPEC_NAME_INVALID,
    TOO_MANY_FIELDS,
    FIELD_NAME_INVALID,
    FIELD_NAME_CREDENTIALISH,
    FIELD_DUPLICATE,
    FIELD_TYPE_UNSUPPORTED,
    ENUM_INVALID,
}

/** v1 支持的四型（ARRAY / OBJECT 明确不支持，校验判红而非静默降级）。 */
val OUTPUT_SCHEMA_SUPPORTED_TYPES: List<ToolParamType> = listOf(
    ToolParamType.STRING,
    ToolParamType.INTEGER,
    ToolParamType.NUMBER,
    ToolParamType.BOOLEAN,
)

/** 字段数上限（strict schema 全必填，过长的字段表本身就是请求体炸弹）。 */
const val OUTPUT_SCHEMA_MAX_FIELDS = 64

/** spec 名与字段名共用的 ASCII 标识符形态：字母或下划线开头，共 1..64 位。 */
private val SCHEMA_IDENT_REGEX = Regex("^[A-Za-z_][A-Za-z0-9_]{0,63}$")

/**
 * 单字段校验（编辑器就地报错用）。`allFields` 用于重名判定 —— 重名是**跨行**约束，
 * 单看一行看不出来。@return 违规码；null = 该行合法。
 */
fun outputSchemaFieldViolation(
    field: OutputSchemaField,
    allFields: List<OutputSchemaField>,
): OutputSchemaViolation? {
    if (!SCHEMA_IDENT_REGEX.matches(field.name)) return OutputSchemaViolation.FIELD_NAME_INVALID
    // 判序：形态先于凭据词（空名 / 非法名仍走 FIELD_NAME_INVALID）；只管字段名，不管 spec.name。
    if (CREDENTIALISH_KEY_FRAGMENTS.any { field.name.lowercase().contains(it) }) return OutputSchemaViolation.FIELD_NAME_CREDENTIALISH
    if (allFields.count { it.name == field.name } > 1) return OutputSchemaViolation.FIELD_DUPLICATE
    if (field.type !in OUTPUT_SCHEMA_SUPPORTED_TYPES) return OutputSchemaViolation.FIELD_TYPE_UNSUPPORTED
    if (field.enumValues.isNotEmpty()) {
        if (field.type != ToolParamType.STRING) return OutputSchemaViolation.ENUM_INVALID
        if (field.enumValues.any { it.isBlank() }) return OutputSchemaViolation.ENUM_INVALID
        if (field.enumValues.size != field.enumValues.distinct().size) return OutputSchemaViolation.ENUM_INVALID
    }
    return null
}

/**
 * spec 级校验：name 形态 → 字段数上限 → 逐字段（含重名）。@return 首个违规；null = 合法。
 * adapter 侧的 fail-closed 判据另见 [OutputSchemaSpec.usableAsStructuredOutput]。
 */
fun validateOutputSchemaSpec(spec: OutputSchemaSpec): OutputSchemaViolation? {
    if (!SCHEMA_IDENT_REGEX.matches(spec.name)) return OutputSchemaViolation.SPEC_NAME_INVALID
    if (spec.fields.size > OUTPUT_SCHEMA_MAX_FIELDS) return OutputSchemaViolation.TOO_MANY_FIELDS
    for (field in spec.fields) {
        val violation = outputSchemaFieldViolation(field, spec.fields)
        if (violation != null) return violation
    }
    return null
}

/**
 * adapter 的 fail-closed 判据：**非空字段集 + 全 spec 合法**才可发 `json_schema`。
 * 空字段集按「未设置」处理（发了也是空 properties，徒增 400 面）。
 */
fun OutputSchemaSpec.usableAsStructuredOutput(): Boolean =
    fields.isNotEmpty() && validateOutputSchemaSpec(this) == null
