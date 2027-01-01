package com.rickeal.liquidharness.core.engine.provider

import com.rickeal.liquidharness.core.model.OutputSchemaField
import com.rickeal.liquidharness.core.model.RemoteEndpoint
import com.rickeal.liquidharness.core.model.usableAsStructuredOutput
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * W218 结构化输出（`response_format: json_schema + strict`）的请求体构造。单独成文件：
 * `OpenAiCompatibleAdapter.kt` 已 455/500 行，余量不足以内联（G10 触顶先拆、不调上限）。
 *
 * 前提与边界（与 `OutputSchemaSpec.kt` 的类头 KDoc 同源，此处只列实现面）：
 * - 仅 `OPENAI_COMPATIBLE` 族消费；能力声明位在 UI 侧（`supportsOpenAiAdvanced`），
 *   adapter **不做探测请求**；
 * - **fail-closed**：spec 缺失 / 非法 / 字段集为空 ⇒ 当作未设置，回落 `jsonMode` 或不发；
 * - `strict` 恒显式 `true`，schema 的 `required` 覆盖全部字段 + `additionalProperties:false`
 *   （strict 模式的硬性要求，缺一条服务端直接 400）；
 * - `tools` 在场时 `json_schema` 与 `json_object` 两种形态**都让路**（都强制模型只输出
 *   JSON，与 `tool_calls` 协议冲突；W11-04 同款裁决），`tools` / `tool_choice` 照发。
 */

/**
 * `response_format` 总入口：spec 合法 ⇒ `json_schema`（优先于 `jsonMode`）；
 * 否则 `jsonMode` ⇒ `json_object`（W218 前的现役字节，逐字节不变）；都没有 ⇒ null（不发）。
 */
internal fun responseFormatObject(endpoint: RemoteEndpoint): JsonObject? {
    val spec = endpoint.outputSchema
    if (spec != null && spec.usableAsStructuredOutput()) {
        return buildJsonObject {
            put("type", "json_schema")
            put(
                "json_schema",
                buildJsonObject {
                    put("name", spec.name)
                    put("strict", true)
                    put("schema", outputSchemaObject(spec.fields))
                },
            )
        }
    }
    if (endpoint.jsonMode) {
        return buildJsonObject { put("type", "json_object") }
    }
    return null
}

/** strict schema 本体：`{type:object, properties:{…}, required:[全部字段], additionalProperties:false}`。 */
internal fun outputSchemaObject(fields: List<OutputSchemaField>): JsonObject = buildJsonObject {
    put("type", "object")
    put(
        "properties",
        buildJsonObject {
            for (field in fields) {
                put(
                    field.name,
                    buildJsonObject {
                        put("type", field.type.jsonName)
                        put("description", field.description)
                        if (field.enumValues.isNotEmpty()) {
                            put("enum", buildJsonArray { field.enumValues.forEach { add(it) } })
                        }
                    },
                )
            }
        },
    )
    put("required", buildJsonArray { fields.forEach { add(it.name) } })
    put("additionalProperties", false)
}
