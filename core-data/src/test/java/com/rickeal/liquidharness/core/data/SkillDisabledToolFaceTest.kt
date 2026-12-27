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

    /**
     * W194：停用集合的读取口径唯一化 —— 四处消费点（提示词段 / 工具面装配 / `@`·`/` 引用白名单 /
     * 技能页列表）必须同走 `disabledSkillSet()`，全仓 main 源集只允许 helper 自身出现一次
     * `disabledSkills.first()`（W193 报「两处实现」，W194 实测四处，feature-skills 也直读）。
     */
    @Test
    fun disabledSkillSetIsSingleSourceForAllConsumers() {
        var dir: java.io.File? = java.io.File("").absoluteFile
        while (dir != null && !java.io.File(dir, "settings.gradle.kts").isFile) dir = dir.parentFile
        val root = dir ?: throw AssertionError("找不到仓库根（settings.gradle.kts 不可达）")
        val consumers = listOf(
            "core-data/src/main/java/com/rickeal/liquidharness/core/data/PromptContextAssembler.kt" to "settings.disabledSkillSet()",
            "core-data/src/main/java/com/rickeal/liquidharness/core/data/AppContainer.kt" to "settings.disabledSkillSet()",
            "core-chat-state/src/main/java/com/rickeal/liquidharness/feature/chat/ChatSkillInput.kt" to "container.settings.disabledSkillSet()",
            "feature-skills/src/main/java/com/rickeal/liquidharness/feature/skills/SkillViewModel.kt" to "container.settings.disabledSkillSet()",
        )
        consumers.forEach { (rel, call) ->
            val text = java.io.File(root, rel).takeIf { it.isFile }?.readText()
                ?: throw AssertionError("$rel 不可达")
            // 钉调用形态（不是桶名字串）：helper 定义行 `fun SettingsRepository.disabledSkillSet()` 不得冒充消费点。
            assertTrue(text.contains(call), "$rel 必须经 $call 读停用集合")
        }
        var directReads = 0
        root.listFiles { f -> f.isDirectory && java.io.File(f, "build.gradle.kts").isFile }
            ?.asSequence()
            ?.flatMap { m -> m.walkTopDown().onEnter { sub -> sub.name != "build" && sub.name != ".gradle" }.filter { f -> f.isFile && f.extension == "kt" && f.invariantSeparatorsPath.contains("/src/main/") } }
            ?.forEach { f -> directReads += Regex("""disabledSkills\.first\(\)""").findAll(f.readText()).count() }
        assertEquals(1, directReads, "disabledSkills.first() 只允许 helper 定义处出现一次（其余一律走 disabledSkillSet()）")
    }
}
