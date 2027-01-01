package com.rickeal.liquidharness.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * W218 结构化输出声明的纯函数校验真值表 + 持久化兼容（老 `endpoints.json` 无 `outputSchema`）。
 * 序列化 / 反序列化都走仓内 [AgentJson] 实例（ignoreUnknownKeys + explicitNulls=false
 * 是前后兼容的唯一支点，与 `ConversationIdTest` 同款口径）。
 */
class OutputSchemaSpecTest {

    private fun field(
        name: String = "alpha",
        type: ToolParamType = ToolParamType.STRING,
        enumValues: List<String> = emptyList(),
    ) = OutputSchemaField(name = name, type = type, description = "d", enumValues = enumValues)

    // ------------------------------------------------------------ 校验真值表

    @Test
    fun validSpecPasses() {
        assertNull(
            validateOutputSchemaSpec(
                OutputSchemaSpec(fields = listOf(field("a"), field("b", ToolParamType.INTEGER))),
            ),
        )
        assertTrue(OutputSchemaSpec(fields = listOf(field("a"))).usableAsStructuredOutput())
    }

    /** spec 名：`^[A-Za-z_][A-Za-z0-9_]{0,63}$`，越界即 SPEC_NAME_INVALID。 */
    @Test
    fun specNameIsStrictlyValidated() {
        assertNull(validateOutputSchemaSpec(OutputSchemaSpec(name = "_x9")))
        assertNull(validateOutputSchemaSpec(OutputSchemaSpec(name = "a".repeat(64))))
        for (bad in listOf("", "9x", "a-b", "a b", "a".repeat(65), "字段")) {
            assertEquals(
                OutputSchemaViolation.SPEC_NAME_INVALID,
                validateOutputSchemaSpec(OutputSchemaSpec(name = bad)),
                "name=$bad 必须判 SPEC_NAME_INVALID",
            )
        }
    }

    /** 字段名非空（首字符类要求至少 1 位）、唯一、同形态；重名是跨行约束。 */
    @Test
    fun fieldNamesAreValidatedAndUnique() {
        assertEquals(
            OutputSchemaViolation.FIELD_NAME_INVALID,
            validateOutputSchemaSpec(OutputSchemaSpec(fields = listOf(field("")))),
        )
        assertEquals(
            OutputSchemaViolation.FIELD_NAME_INVALID,
            validateOutputSchemaSpec(OutputSchemaSpec(fields = listOf(field("a-b")))),
        )
        assertEquals(
            OutputSchemaViolation.FIELD_NAME_INVALID,
            validateOutputSchemaSpec(OutputSchemaSpec(fields = listOf(field("a".repeat(65))))),
        )
        assertEquals(
            OutputSchemaViolation.FIELD_DUPLICATE,
            validateOutputSchemaSpec(OutputSchemaSpec(fields = listOf(field("a"), field("a")))),
        )
    }

    /**
     * 字段名凭据词判红（W219）：形态合法但含 `apikey` / `secret` / `password` / `token` 词根的
     * 字段名判 [OutputSchemaViolation.FIELD_NAME_CREDENTIALISH] —— 字段名随 schema 上行，
     * 模型按 schema 回的 JSON 经 displayOutput 上屏时会被 `SecretRedactor` 按键名语义打码。
     * `token_count` 含 `token` **会**判红，这是有意的保守面：宁可让用户改名 `usage_count`，
     * 也不让脱敏器把上屏 JSON 打成 `***`。
     * 判序：形态先于凭据词 —— `1abc` 仍判 FIELD_NAME_INVALID；`1api_key` 两条都犯，判 INVALID。
     */
    @Test
    fun credentialishFieldNamesAreRejected() {
        for (name in listOf("api_key", "secret", "user_password", "authToken", "token_count")) {
            assertEquals(
                OutputSchemaViolation.FIELD_NAME_CREDENTIALISH,
                validateOutputSchemaSpec(OutputSchemaSpec(fields = listOf(field(name)))),
                "name=$name 必须判 FIELD_NAME_CREDENTIALISH",
            )
        }
        for (name in listOf("answer", "total_count")) {
            assertNull(
                validateOutputSchemaSpec(OutputSchemaSpec(fields = listOf(field(name)))),
                "name=$name 不含凭据词根，必须放行",
            )
        }
        assertEquals(
            OutputSchemaViolation.FIELD_NAME_INVALID,
            validateOutputSchemaSpec(OutputSchemaSpec(fields = listOf(field("1abc")))),
        )
        assertEquals(
            OutputSchemaViolation.FIELD_NAME_INVALID,
            validateOutputSchemaSpec(OutputSchemaSpec(fields = listOf(field("1api_key")))),
        )
    }

    /** 字段数上限 64：恰好 64 合法，65 判红。 */
    @Test
    fun tooManyFieldsIsRejected() {
        val many = (1..OUTPUT_SCHEMA_MAX_FIELDS).map { field("f$it") }
        assertNull(validateOutputSchemaSpec(OutputSchemaSpec(fields = many)))
        val over = (1..OUTPUT_SCHEMA_MAX_FIELDS + 1).map { field("f$it") }
        assertEquals(
            OutputSchemaViolation.TOO_MANY_FIELDS,
            validateOutputSchemaSpec(OutputSchemaSpec(fields = over)),
        )
    }

    /** v1 只支持四标量型；ARRAY / OBJECT 判红而非静默降级。 */
    @Test
    fun onlyFourScalarTypesAreSupported() {
        for (type in OUTPUT_SCHEMA_SUPPORTED_TYPES) {
            assertNull(
                validateOutputSchemaSpec(OutputSchemaSpec(fields = listOf(field("x", type)))),
                "type=$type 必须合法",
            )
        }
        assertEquals(
            OutputSchemaViolation.FIELD_TYPE_UNSUPPORTED,
            validateOutputSchemaSpec(OutputSchemaSpec(fields = listOf(field("x", ToolParamType.ARRAY)))),
        )
        assertEquals(
            OutputSchemaViolation.FIELD_TYPE_UNSUPPORTED,
            validateOutputSchemaSpec(OutputSchemaSpec(fields = listOf(field("x", ToolParamType.OBJECT)))),
        )
    }

    /** enum 仅 STRING 可用；值须非空、去重。 */
    @Test
    fun enumOnlyForStringAndMustBeNonBlankDeduped() {
        assertNull(
            validateOutputSchemaSpec(OutputSchemaSpec(fields = listOf(field("s", enumValues = listOf("a", "b"))))),
        )
        assertEquals(
            OutputSchemaViolation.ENUM_INVALID,
            validateOutputSchemaSpec(
                OutputSchemaSpec(fields = listOf(field("i", ToolParamType.INTEGER, listOf("1")))),
            ),
        )
        assertEquals(
            OutputSchemaViolation.ENUM_INVALID,
            validateOutputSchemaSpec(
                OutputSchemaSpec(fields = listOf(field("s", enumValues = listOf("a", "a")))),
            ),
        )
        assertEquals(
            OutputSchemaViolation.ENUM_INVALID,
            validateOutputSchemaSpec(
                OutputSchemaSpec(fields = listOf(field("s", enumValues = listOf("a", " ")))),
            ),
        )
    }

    // ------------------------------------------------------------ fail-closed 派生

    /** adapter 的 fail-closed 判据：空字段集 / 非法 spec 都不可发 `json_schema`。 */
    @Test
    fun usableAsStructuredOutputIsFailClosed() {
        assertFalse(
            OutputSchemaSpec(fields = emptyList()).usableAsStructuredOutput(),
            "空字段集 = 未设置（发了也是空 properties）",
        )
        assertFalse(
            OutputSchemaSpec(fields = listOf(field("a-b"))).usableAsStructuredOutput(),
            "非法 spec 不可用",
        )
        assertTrue(OutputSchemaSpec(fields = listOf(field("ok"))).usableAsStructuredOutput())
    }

    // ------------------------------------------------------------ 持久化兼容

    /**
     * 老 `endpoints.json`（W218 之前落盘，无 `outputSchema` 键）必须照常反序列化，
     * 且 `outputSchema == null`（fail-closed，不发 response_format）。
     */
    @Test
    fun legacyEndpointJsonDeserializesWithNullOutputSchema() {
        val legacy = """{"id":"ep-1","name":"p","baseUrl":"https://api.example.com/v1","modelId":"m","jsonMode":true}"""
        val endpoint = AgentJson.json.decodeFromString(RemoteEndpoint.serializer(), legacy)
        assertNull(endpoint.outputSchema)
        assertTrue(endpoint.jsonMode, "老字段不受新字段影响")
    }

    /** 有 schema 的端点必须无损往返；null 不写出（explicitNulls=false）。 */
    @Test
    fun outputSchemaRoundTripsThroughAgentJson() {
        val spec = OutputSchemaSpec(
            name = "harness_output",
            fields = listOf(
                OutputSchemaField("status", ToolParamType.STRING, "state", listOf("ok", "fail")),
                OutputSchemaField("count", ToolParamType.INTEGER, "n"),
            ),
        )
        val endpoint = RemoteEndpoint(
            id = "ep-2",
            baseUrl = "https://api.example.com/v1",
            modelId = "m",
            outputSchema = spec,
        )
        val encoded = AgentJson.json.encodeToString(RemoteEndpoint.serializer(), endpoint)
        assertTrue(encoded.contains("outputSchema"), "序列化必须写出 outputSchema")
        val decoded = AgentJson.json.decodeFromString(RemoteEndpoint.serializer(), encoded)
        assertEquals(spec, decoded.outputSchema)

        val nullEncoded = AgentJson.json.encodeToString(
            RemoteEndpoint.serializer(),
            endpoint.copy(outputSchema = null),
        )
        assertTrue(!nullEncoded.contains("outputSchema"), "explicitNulls=false：null 字段不写出")
    }
}
