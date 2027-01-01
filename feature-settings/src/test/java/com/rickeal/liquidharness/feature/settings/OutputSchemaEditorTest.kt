package com.rickeal.liquidharness.feature.settings

import com.rickeal.liquidharness.core.model.OutputSchemaField
import com.rickeal.liquidharness.core.model.OutputSchemaViolation
import com.rickeal.liquidharness.core.model.ToolParamType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * W218 字段编辑器的纯逻辑单测（CSV 解析 / 草稿落盘形态 / 就地校验 / 错误文案映射）。
 * Compose 部分不在 JVM 单测范围（与模块内其它 UI 文件同口径）；这些顶层函数与
 * core-model 的校验器共用同一份判据（编辑器不是第二套规则）。
 */
class OutputSchemaEditorTest {

    private fun draft(
        name: String,
        type: ToolParamType = ToolParamType.STRING,
        enumCsv: String = "",
    ) = OutputSchemaFieldDraft(name = name, type = type, enumCsv = enumCsv)

    @Test
    fun parseEnumCsvSplitsTrimsAndDropsBlankSegments() {
        assertEquals(listOf("a", "b", "c"), parseEnumCsv("a, b,,c,"))
        assertEquals(emptyList(), parseEnumCsv(""))
        assertEquals(emptyList(), parseEnumCsv(" , , "))
    }

    /** 重复值必须保留给校验报错，不得在解析层静默去重（去重 = 把错误吞掉）。 */
    @Test
    fun parseEnumCsvKeepsDuplicatesForValidation() {
        assertEquals(listOf("a", "a"), parseEnumCsv("a,a"))
    }

    /** enum 只在 STRING 型落盘；其它型即使留着 CSV 原文也不进字段（切型不丢字、落盘不夹带）。 */
    @Test
    fun toFieldParsesEnumOnlyForStringType() {
        val asString = draft("status", enumCsv = "a, b").toField()
        assertEquals(listOf("a", "b"), asString.enumValues)

        val asIntDraft = draft("n", type = ToolParamType.INTEGER, enumCsv = "1, 2")
        val asInt = asIntDraft.toField()
        assertTrue(asInt.enumValues.isEmpty(), "非 STRING 型不得夹带 enumValues")
        assertEquals("1, 2", asIntDraft.enumCsv, "草稿原文保留（切回 STRING 不丢字）")
    }

    /** 既有 spec → 草稿 → 字段的往返不丢信息（name / type / description / enum）。 */
    @Test
    fun fieldDraftRoundTripPreservesData() {
        val field = OutputSchemaField(
            name = "status",
            type = ToolParamType.STRING,
            description = "state",
            enumValues = listOf("ok", "fail"),
        )
        val loaded = OutputSchemaFieldDraft(
            name = field.name,
            type = field.type,
            description = field.description,
            enumCsv = field.enumValues.joinToString(", "),
        )
        assertEquals(field, loaded.toField())
    }

    @Test
    fun draftViolationCatchesNameDuplicateTypeAndEnum() {
        val good = draft("field_a")
        assertNull(draftFieldViolation(good, listOf(good)), "合法行必须放行")
        assertEquals(
            OutputSchemaViolation.FIELD_NAME_INVALID,
            draftFieldViolation(draft("1bad"), listOf(draft("1bad"))),
        )
        assertEquals(
            OutputSchemaViolation.FIELD_DUPLICATE,
            draftFieldViolation(good, listOf(good, good)),
        )
        assertEquals(
            OutputSchemaViolation.FIELD_TYPE_UNSUPPORTED,
            draftFieldViolation(
                draft("x", type = ToolParamType.ARRAY),
                listOf(draft("x", type = ToolParamType.ARRAY)),
            ),
        )
        // 非 STRING 型的草稿在 toField() 已丢 enum（CSV 原文保留但不落盘），编辑器路径
        // 触不到 ENUM_INVALID 的「非 STRING 带 enum」分支 —— 那是数据级防线（手改 JSON），
        // 由 core-model 的 OutputSchemaSpecTest 覆盖；编辑器路径能触到的是「重复值」。
        assertEquals(
            OutputSchemaViolation.ENUM_INVALID,
            draftFieldViolation(draft("x", enumCsv = "a,a"), listOf(draft("x", enumCsv = "a,a"))),
        )
    }

    /** 违规码 → 文案资源全表：六个码各自映射且互不相同（防「两种错误共用一句文案」）。 */
    @Test
    fun violationResCoversAllViolationsDistinctly() {
        val mapped = OutputSchemaViolation.entries.map { violationRes(it) }
        assertEquals(OutputSchemaViolation.entries.size, mapped.distinct().size, "映射必须两两不同")
        assertTrue(mapped.all { it != 0 }, "资源 id 必须真实存在（0 = 悬空引用）")
    }
}
