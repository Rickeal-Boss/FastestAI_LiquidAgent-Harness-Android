package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.agent.skill.SkillBody
import com.rickeal.liquidharness.core.agent.skill.SkillCatalog
import com.rickeal.liquidharness.core.agent.skill.SkillMeta
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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
}
