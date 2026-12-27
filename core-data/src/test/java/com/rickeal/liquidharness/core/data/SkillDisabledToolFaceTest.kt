package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.agent.skill.SkillBody
import com.rickeal.liquidharness.core.agent.skill.SkillCatalog
import com.rickeal.liquidharness.core.agent.skill.SkillMeta
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** W192 · H-5：停用技能对 skill_list / skill_load / skill_search 的工具面同样不可见（与提示词同一真值源）。 */
class SkillDisabledToolFaceTest {

    private class FakeCatalog : SkillCatalog {
        override suspend fun list(): List<SkillMeta> =
            listOf(SkillMeta("on-skill", "d"), SkillMeta("off-skill", "d"))

        override suspend fun load(name: String): SkillBody? =
            if (name == "on-skill" || name == "off-skill") SkillBody(SkillMeta(name, "d"), "body-" + name) else null

        override suspend fun search(query: String): List<SkillMeta> = list()
    }

    @Test
    fun disabledSkillIsInvisibleToToolFace() = runBlocking {
        val filtered = DisabledFilteringCatalog(FakeCatalog()) { setOf("off-skill") }
        assertEquals(listOf("on-skill"), filtered.list().map { it.name })
        assertNull(filtered.load("off-skill"))
        assertEquals("body-on-skill", filtered.load("on-skill")?.body)
        assertEquals(listOf("on-skill"), filtered.search("").map { it.name })
    }

    /**
     * W193 · P3-2 p2（装配源钉）：上测承重 `DisabledFilteringCatalog` 自身行为；
     * 本条承重 `AppContainer.buildTools` 真的把过滤包装注入了 `skillTools`（回到未过滤目录即红）。
     */
    @Test
    fun appContainerWiresDisabledFilteringIntoSkillTools() {
        val rel = "core-data/src/main/java/com/rickeal/liquidharness/core/data/AppContainer.kt"
        val src = listOf(java.io.File(rel), java.io.File("../$rel"))
            .firstOrNull { it.isFile }?.readText()
            ?: throw AssertionError("AppContainer.kt 不可达：$rel")
        val idx = src.indexOf("tools.skillTools(")
        assertTrue(idx >= 0, "AppContainer.buildTools 必须调用 skillTools(（索引 $idx）")
        val arg = src.substring(idx + "tools.skillTools(".length).trimStart()
        assertTrue(
            arg.startsWith("DisabledFilteringCatalog(skills)"),
            "skillTools 首参必须是 DisabledFilteringCatalog(skills)（停用技能不进工具面），实际：${arg.take(70)}",
        )
    }
}
