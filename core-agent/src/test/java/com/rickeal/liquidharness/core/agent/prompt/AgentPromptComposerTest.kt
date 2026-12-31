package com.rickeal.liquidharness.core.agent.prompt

import com.rickeal.liquidharness.core.agent.AgentRequest
import com.rickeal.liquidharness.core.agent.context.PrefixSegmentKind
import com.rickeal.liquidharness.core.model.AgentMode
import com.rickeal.liquidharness.core.model.RemoteEndpoint
import com.rickeal.liquidharness.core.model.ToolSpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 提示词组装单测。
 *
 * 三条硬判据（`00-brief.md` A8 + A6）：
 * 1. 段顺序固定，**停止条件恒在末尾**（尾部权重最高，是让模型「自己会停」的主要手段）；
 * 2. `skillsSection` 为空 ⇒ 技能段**完全不出现**（空段会白占 token 且改字节）；
 * 3. 技能正文（二级披露）永远不进 system —— 本类的入参只有 tier-1 元数据。
 */
class AgentPromptComposerTest {

    private fun request(
        systemInstruction: String = "",
        skillsSection: String = "",
        memoryText: String? = null,
        mode: AgentMode = AgentMode.AGENT,
    ): AgentRequest = AgentRequest(
        endpoint = RemoteEndpoint(),
        systemInstruction = systemInstruction,
        skillsSection = skillsSection,
        memoryText = memoryText,
        mode = mode,
    )

    private fun tool(name: String): ToolSpec = ToolSpec(name = name, description = "d")

    @Test
    fun stopConditionsIsAlwaysTheLastSection() {
        val sections = AgentPromptComposer.sections(request(systemInstruction = "be brief"), emptyList())

        assertEquals(AgentPromptComposer.STOP_CONDITIONS, sections.last())
    }

    @Test
    fun stopConditionsIsLastEvenWithEveryOptionalSection() {
        val sections = AgentPromptComposer.sections(
            request(systemInstruction = "be brief", skillsSection = "- pdf: read pdf", memoryText = "- user likes kotlin"),
            listOf(tool("memory_write")),
        )

        assertEquals(AgentPromptComposer.STOP_CONDITIONS, sections.last())
        assertTrue(sections.size >= 5)
    }

    @Test
    fun skillsSectionIsAbsentWhenEmpty() {
        val sections = AgentPromptComposer.sections(request(skillsSection = ""), emptyList())
        val text = AgentPromptComposer.compose(request(skillsSection = ""), emptyList())

        assertFalse(sections.any { it.startsWith(AgentPromptComposer.SKILLS_SECTION_PREFIX) })
        assertFalse(text.contains(AgentPromptComposer.SKILLS_SECTION_PREFIX))
    }

    @Test
    fun sectionsFollowDocumentedOrder() {
        val sections = AgentPromptComposer.sections(
            request(systemInstruction = "be brief", skillsSection = "- pdf: read pdf", memoryText = "- memo"),
            listOf(tool("memory_write")),
        )

        // W99：模式段恒在首位（默认 AGENT），其后才是人格 / 工具护栏 / 技能 / 记忆 / 停止条件。
        assertEquals(AgentPromptComposer.MODE_AGENT, sections[0])
        assertEquals("be brief", sections[1])
        assertEquals(AgentPromptComposer.TOOL_GUARDRAILS, sections[2])
        assertTrue(sections[3].startsWith(AgentPromptComposer.SKILLS_SECTION_PREFIX))
        assertTrue(sections[4].startsWith(AgentPromptComposer.MEMORY_SECTION_PREFIX))
        assertEquals(AgentPromptComposer.MEMORY_MAINTENANCE, sections[5])
        assertEquals(AgentPromptComposer.STOP_CONDITIONS, sections[6])
    }

    /** W99：模式段必须**跟着请求走**，且三态互不相同。变异：哪个分支返回常量 ⇒ 必红。 */
    @Test
    fun modeSectionReflectsRequestedMode() {
        assertEquals(
            AgentPromptComposer.MODE_ASK,
            AgentPromptComposer.sections(request(mode = AgentMode.ASK), emptyList()).first(),
        )
        assertEquals(
            AgentPromptComposer.MODE_PLAN,
            AgentPromptComposer.sections(request(mode = AgentMode.PLAN), emptyList()).first(),
        )
        assertEquals(
            AgentPromptComposer.MODE_AGENT,
            AgentPromptComposer.sections(request(mode = AgentMode.AGENT), emptyList()).first(),
        )
        assertFalse(AgentPromptComposer.MODE_ASK == AgentPromptComposer.MODE_PLAN)
    }

    /**
     * W102：AGENT 段必须点名计划工具。
     *
     * 计划工具在 AGENT 面**也在**工具表里（`AGENT -> true`），但 W101 的执行段只说
     * 「可用请求里给的工具」——模型从 PLAN 切到 AGENT 后不主动 `plan_update`，
     * 计划块停在「全 PENDING」。这条断言把「引导句在」变成判据：删掉那句就红。
     */
    @Test
    fun agentModeSectionTellsModelToKeepPlanCurrent() {
        assertTrue(AgentPromptComposer.MODE_AGENT.contains("plan_update"))
        // 只该在 AGENT 段出现：ASK 是只读（计划工具不下发），PLAN 段用自己的措辞。
        assertFalse(AgentPromptComposer.MODE_ASK.contains("plan_update"))
    }

    @Test
    fun toolGuardrailsOnlyAppearWhenToolsExist() {
        val withoutTools = AgentPromptComposer.sections(request(), emptyList())
        val withTools = AgentPromptComposer.sections(request(), listOf(tool("calculator")))

        assertFalse(withoutTools.contains(AgentPromptComposer.TOOL_GUARDRAILS))
        assertTrue(withTools.contains(AgentPromptComposer.TOOL_GUARDRAILS))
    }

    @Test
    fun memoryMaintenanceIsGatedOnMemoryWriteTool() {
        val withoutMemoryTool = AgentPromptComposer.sections(request(), listOf(tool("calculator")))
        val withMemoryTool = AgentPromptComposer.sections(request(), listOf(tool("memory_write")))

        assertFalse(withoutMemoryTool.contains(AgentPromptComposer.MEMORY_MAINTENANCE))
        assertTrue(withMemoryTool.contains(AgentPromptComposer.MEMORY_MAINTENANCE))
    }

    /**
     * W201 外审 q3（绿探针转红）：第 3 条「更正驱动即时记忆」是行为承诺（调研报告缺口④），
     * 之前只靠全 ASCII 判据间接存在——删掉该行全测仍绿。钉精确子串防重构静默丢失。
     */
    @Test
    fun memoryMaintenanceCarriesCorrectionDrivenRule() {
        assertTrue(
            AgentPromptComposer.MEMORY_MAINTENANCE.contains(
                "When the user corrects you or states a durable preference, remember it immediately with memory_write",
            ),
            "MEMORY_MAINTENANCE 必须保留第 3 条：用户纠正/持久偏好立即 memory_write（不等任务结束）",
        )
    }

    /**
     * W216：memory_write 每次调用都要审批卡（W201 移出免审集），且第 1 条「结束前写」与
     * 第 3 条「立即写」叠加会让单任务多次弹卡。第 3 条补「合并成少量调用」指引（提示词
     * 批量化，不改审批模型）—— 删掉这句全测仍绿，钉精确子串防静默丢失。
     */
    @Test
    fun memoryMaintenanceCarriesApprovalBatchingGuidance() {
        assertTrue(
            AgentPromptComposer.MEMORY_MAINTENANCE.contains(
                "Each memory_write call asks the user for approval",
            ),
            "MEMORY_MAINTENANCE 第 3 条必须带审批提示：每次 memory_write 都要用户批准",
        )
        assertTrue(
            AgentPromptComposer.MEMORY_MAINTENANCE.contains(
                "group the durable facts of this task into as few calls as possible (prefer one) and do not write the same fact twice",
            ),
            "MEMORY_MAINTENANCE 第 3 条必须带合并/不重复指引（prefer one）",
        )
    }

    /**
     * W204：第 4 条「压缩前沉淀」是行为承诺 —— 长会话/部分内容被压缩后那段就再也读不到，
     * 模型必须尽早把持久事实蒸馏进记忆。此前只靠全 ASCII 判据间接存在，删掉该行全测仍绿。
     * 钉精确子串防重构静默丢失（同上条第 3 条钉）。
     */
    @Test
    fun memoryMaintenanceCarriesCompressAwayConsolidationRule() {
        assertTrue(
            AgentPromptComposer.MEMORY_MAINTENANCE.contains(
                "When this conversation is long or parts of it have been compressed away, consolidate durable facts into memory early",
            ),
            "MEMORY_MAINTENANCE 必须保留第 4 条：会话长/部分被压缩时尽早把持久事实蒸馏进记忆",
        )
    }

    @Test
    fun composeJoinsSectionsWithBlankLine() {
        val text = AgentPromptComposer.compose(request(systemInstruction = "be brief"), emptyList())

        // W99：模式段在前（默认 AGENT），空工具面 ⇒ 无工具护栏段。
        assertEquals(
            AgentPromptComposer.MODE_AGENT + "\n\n" + "be brief\n\n" + AgentPromptComposer.STOP_CONDITIONS,
            text,
        )
    }

    @Test
    fun promptTextHasNoNonAsciiCharacters() {
        // 守卫 N3（中文硬编码棘轮）基线为 0：core-* 的字符串字面量必须是 ASCII。
        // 这条测试是「改文案时手滑粘了中文」的机械兜底。
        val all = AgentPromptComposer.compose(
            request(systemInstruction = "x", skillsSection = "- s: d", memoryText = "- m"),
            listOf(tool("memory_write")),
        )
        assertTrue(all.all { it.code in 0x09..0x7E || it == '\n' })
    }

    // ── W4：分段版本 ────────────────────────────────────────────────────────

    /** 判据 A2：段序只有一份定义 —— `sections()` 是 `sectionsTyped()` 的投影。 */
    @Test
    fun sectionsIsTheProjectionOfSectionsTyped() {
        val req = request(systemInstruction = "be brief", skillsSection = "- pdf: read pdf", memoryText = "- memo")
        val tools = listOf(tool("memory_write"))

        assertEquals(
            AgentPromptComposer.sectionsTyped(req, tools).map { it.text },
            AgentPromptComposer.sections(req, tools),
        )
        // 委托的尽头仍是同一条 system 文本（否则指纹与线上字节会分叉）。
        assertEquals(
            AgentPromptComposer.sectionsTyped(req, tools).joinToString("\n\n") { it.text },
            AgentPromptComposer.compose(req, tools),
        )
    }

    /** 技能段必须能**单独定位**（指纹要回答「是技能变了还是人格变了」）。 */
    @Test
    fun skillsSectionIsTheOnlySectionTypedAsSkills() {
        val sections = AgentPromptComposer.sectionsTyped(
            request(systemInstruction = "be brief", skillsSection = "- pdf: read pdf", memoryText = "- memo"),
            listOf(tool("memory_write")),
        )

        val skills = sections.filter { it.kind == PrefixSegmentKind.SKILLS }
        assertEquals(1, skills.size)
        assertTrue(skills.single().text.startsWith(AgentPromptComposer.SKILLS_SECTION_PREFIX))
        // 其余段全部归 SYSTEM（本波不做更细的分段，理由见 PromptPrefix.kt）。
        assertTrue(sections.filter { it.kind == PrefixSegmentKind.SYSTEM }.size == sections.size - 1)
    }

    /** 空段**不出现**（既省 token，也让「有没有这一段」在指纹里可分辨）。 */
    @Test
    fun sectionsTypedOmitsEmptyOptionalSections() {
        val sections = AgentPromptComposer.sectionsTyped(request(), emptyList())

        // W99：默认请求也恒有模式段 ⇒ 空请求 = 模式段 + 停止条件两段（其余可选项仍缺席）。
        assertEquals(2, sections.size)
        assertEquals(AgentPromptComposer.MODE_AGENT, sections[0].text)
        assertEquals(AgentPromptComposer.STOP_CONDITIONS, sections[1].text)
        assertTrue(sections.none { it.kind == PrefixSegmentKind.SKILLS })
    }

    /**
     * W110 批2 段门控：计划段只在 `plan_set` 在工具面上时出现。
     *
     * ASK 模式下计划工具被 `allowedSpecs` 收窄掉 ⇒ 提示词里不能出现「keep it current with
     * plan_update」这类指向不存在工具的指令（与 TOOL_GUARDRAILS 不写「上面列出的工具」同纪律）。
     */
    @Test
    fun planSectionOmittedWhenPlanToolsNotOffered() {
        val planSection = "[CURRENT PLAN] 1. [pending] a"
        val readOnlyTool = ToolSpec(name = "file_read", description = "read", category = "file")
        val withPlanTool = ToolSpec(name = "plan_set", description = "plan", category = "plan")

        val askLike = AgentPromptComposer.sectionsTyped(
            request().copy(planSection = planSection), listOf(readOnlyTool),
        )
        val planLike = AgentPromptComposer.sectionsTyped(
            request().copy(planSection = planSection), listOf(readOnlyTool, withPlanTool),
        )

        assertTrue(askLike.none { it.text == planSection })
        assertTrue(planLike.any { it.text == planSection })
    }
}
