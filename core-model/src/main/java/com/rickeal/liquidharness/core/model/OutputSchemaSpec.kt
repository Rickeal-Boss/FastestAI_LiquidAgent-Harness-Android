package com.rickeal.liquidharness.core.model

import kotlinx.serialization.Serializable

/**
 * 结构化输出字段（W218）。v1 只支持四种标量类型（[OUTPUT_SCHEMA_SUPPORTED_TYPES]），
 * enum 仅 [ToolParamType.STRING] 可用 —— 数组 / 对象 / 嵌套 schema 是 v2 的事，v1 不摆假能力。
 * 字段在 strict 模式下**全部必填**（`required` 覆盖全部字段），没有「可选字段」概念。
 */
@Serializable
data class OutputSchemaField(
    /** ASCII 标识符：`^[A-Za-z_][A-Za-z0-9_]{0,63}$`（`OutputSchemaSpecValidator` 钉死）。 */
    val name: String,
    val type: ToolParamType = ToolParamType.STRING,
    /** 透传进 schema 的 `description`，可为空串。 */
    val description: String = "",
    /** 仅 STRING 型可用；须非空、去重（校验见 [outputSchemaFieldViolation]）。 */
    val enumValues: List<String> = emptyList(),
)

/**
 * 结构化输出声明（W218）：端点级开关，线上形态是请求体的
 * `response_format: {"type":"json_schema","json_schema":{name, strict:true, schema}}`。
 * 由 `core-engine` 的 `OpenAiCompatibleAdapter`（经 `OutputSchemaBody.kt`）消费。
 *
 * 前提与已知边界（v1 口径，台账须登记）：
 * - **仅 [ProviderKind.OPENAI_COMPATIBLE] 族消费**：Anthropic / Gemini adapter 不读本字段；
 *   UI 侧能力声明位 = `supportsOpenAiAdvanced`（协议族判定），**不做探测请求**。
 * - **默认 fail-closed**：`null` = 未设置，不发 `response_format`；spec 非法在 adapter 侧
 *   同样当作未设置（校验见 [validateOutputSchemaSpec]，不静默改请求）。
 * - `strict:true` 的服务端语义：约束只覆盖「完成的、非拒绝的」输出；`refusal` 通道
 *   v1 **不解析**（decodeEvent 不动）。
 * - `max_tokens` 截断仍由 `finish_reason=length` → `FinishReason.LENGTH` 承重，
 *   schema 不改变截断判据。
 * - 首次带新 schema 的请求服务端有额外处理延迟；**不计入**超时判据（超时阈值不为此调整）。
 * - 部分兼容端点可能 200 但**静默不约束**（不校验 schema 也不报错）—— v1 不做探测，
 *   该失效只能靠上游 JSON 校验发现。
 * - 带 schema 的请求**不属零留存**：schema 会随请求被服务端按普通请求留存。
 * - 字段名可含 `token` / `key` 等词：守卫 G17 查的是 `@Serializable` 属性名、不受影响；
 *   用户输入面由 `FIELD_NAME_CREDENTIALISH` 判红（W219，见 `OutputSchemaSpecValidator` ——
 *   凭据语义字段名上屏会被脱敏器按键名语义打码）。
 */
@Serializable
data class OutputSchemaSpec(
    /** 线上 `json_schema.name`；默认值即 v1 唯一入口，UI 不开放编辑。 */
    val name: String = "harness_output",
    val fields: List<OutputSchemaField> = emptyList(),
)
