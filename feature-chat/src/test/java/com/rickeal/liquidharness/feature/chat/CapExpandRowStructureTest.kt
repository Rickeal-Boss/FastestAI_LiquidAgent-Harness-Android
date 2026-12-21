package com.rickeal.liquidharness.feature.chat

import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test

/**
 * W134/A′ 端点弹窗「上下文档位行内展开」的**源码形态**判据 —— 与
 * [PressOnlyZeroHitTest]、core-design 的 GlassSplitStructureTest 同族。
 *
 * 必红变异（各自一条）：
 *  - 删 `animateContentSize`（展开/收起瞬变）⇒ 用例 2 RED；
 *  - 删 chevron `rotationZ` 与展开态的绑定（箭头不转）⇒ 用例 2 RED；
 *  - 一段删 CapExpandRow、档位平铺退回二段 ⇒ 用例 1/2 RED（负控：二段 ConfigSection
 *    不得再含档位平铺循环）。
 *
 * 判别力边界（如实声明）：文本形态抓不到「等价重排」（如把展开行外提进别的文件）；
 * 语义面由 code review 与真机判据兜底（真机归主批：展开跟手 / ✓ 即时移动 / 箭头旋转）。
 */
class CapExpandRowStructureTest {

    /** Gradle 单测工作目录 = 模块目录；IDE 里可能是仓库根 —— 两个候选都试。 */
    private fun readSource(relative: String): String {
        val candidates = listOf(File(relative), File("feature-chat/$relative"))
        val source = candidates.firstOrNull { it.isFile }?.readText()
        assertTrue(source != null, "$relative 源码不可达——本钉子不得静默跳过")
        return source!!
    }

    private fun readModuleSource(moduleDir: String, relative: String): String {
        val candidates = listOf(File("../$moduleDir/$relative"), File("$moduleDir/$relative"))
        val source = candidates.firstOrNull { it.isFile }?.readText()
        assertTrue(source != null, "$moduleDir/$relative 源码不可达——本钉子不得静默跳过")
        return source!!
    }

    @Test
    fun capExpandRowLivesInEndpointsSectionAndConfigKeepsThinkingOnly() {
        val source = readSource("src/main/java/com/rickeal/liquidharness/feature/chat/ModelEndpointSheet.kt")
        val capRow = source.indexOf("private fun CapExpandRow(")
        val configSection = source.indexOf("private fun ConfigSection(")
        assertTrue(capRow > 0, "CapExpandRow 必须存在（内联档位行是 A′ 的落点）")
        assertTrue(configSection > capRow, "锚点自检：ConfigSection 定义须在 CapExpandRow 之后")

        // 正控：一段（SECTION_ENDPOINTS 分支）必须调用 CapExpandRow。
        val endpointsRegion = source.substring(source.indexOf("if (section == SECTION_ENDPOINTS)"), configSection)
        assertTrue(
            endpointsRegion.contains("CapExpandRow("),
            "一段必须调用 CapExpandRow（内联展开落点）",
        )

        // 负控：二段 ConfigSection 函数体内不得再含档位平铺循环。
        val configBody = source.substring(configSection)
        val configEnd = configBody.indexOf("\n}\n")
        val configRegion = if (configEnd > 0) configBody.substring(0, configEnd) else configBody
        assertFalse(
            configRegion.contains("CAP_PRESETS"),
            "二段不得再含档位平铺（CAP_PRESETS 已下沉一段内联行）；退回平铺 ⇒ 本条必红",
        )
    }

    @Test
    fun expandAnimationAndChevronRotationAreBoundToExpanded() {
        val source = readSource("src/main/java/com/rickeal/liquidharness/feature/chat/ModelEndpointSheet.kt")
        val capRow = source.indexOf("private fun CapExpandRow(")
        assertTrue(capRow > 0, "锚点自检：CapExpandRow 必须存在")
        val body = source.substring(capRow)
        val bodyEnd = body.indexOf("\n}\n")
        val region = if (bodyEnd > 0) body.substring(0, bodyEnd) else body

        // animateContentSize：同面板撑开（删 ⇒ 瞬变，与视频范式矛盾）。
        assertTrue(
            region.contains("animateContentSize("),
            "展开容器必须 animateContentSize（高度动画）",
        )
        // 箭头 rotationZ 绑定 animateFloatAsState(expanded)：> → ^（−90°）。
        val arrowIdx = region.indexOf("animateFloatAsState(")
        assertTrue(arrowIdx > 0, "箭头旋转必须由 animateFloatAsState 驱动")
        assertTrue(
            region.contains("rotationZ = arrow") && region.contains("-90f"),
            "箭头 graphicsLayer rotationZ 必须绑定 expanded 的 -90°/0° 两态",
        )
        // 展开态驱动档位行（if (expanded) 内含 CAP_PRESETS 循环）。
        val expandedIdx = region.indexOf("if (expanded)")
        assertTrue(expandedIdx > arrowIdx, "展开态分支必须存在且在动画状态之后")
        assertTrue(
            region.indexOf("CAP_PRESETS") > expandedIdx,
            "档位行循环必须在 if (expanded) 分支内（收起态不渲染）",
        )
    }

    @Test
    fun expandedCapCollapsesEndpointRowsToKeepConfigEntryReachable() {
        // W133 P2：展开态 6 档把「模型配置 >」推出视口（小屏）；展开时收起端点行，
        // 收起态端点行照常全在。「模型配置」常显、不被门吞。
        val source = readSource("src/main/java/com/rickeal/liquidharness/feature/chat/ModelEndpointSheet.kt")
        val sectionIdx = source.indexOf("if (section == SECTION_ENDPOINTS) {")
        val capRowIdx = source.indexOf("CapExpandRow(", sectionIdx)
        assertTrue(sectionIdx > 0, "锚点自检：一段分支必须存在")
        assertTrue(capRowIdx > sectionIdx, "锚点自检：一段内必须调用 CapExpandRow")
        val region = source.substring(sectionIdx, capRowIdx)
        val gateIdx = region.indexOf("if (!capExpanded)")
        assertTrue(gateIdx >= 0, "展开态必须用 if (!capExpanded) 收起端点行")
        assertTrue(
            region.indexOf("EndpointRow(") > gateIdx,
            "EndpointRow( 必须在 !capExpanded 门之内（删门 ⇒ 本条红）",
        )
        val configIdx = source.indexOf("ConfigEntryRow(", capRowIdx)
        assertTrue(
            configIdx > capRowIdx,
            "ConfigEntryRow( 仍在 CapExpandRow 之后常显（把门套到它上面 ⇒ 本条红）",
        )
    }

    @Test
    fun capLabelMappingStaysInFeatureModuleMirrorContract() {
        // G6 镜像契约不变：capLabel 仍在本文件、CAP_PRESETS 仍唯一定义于此。
        val source = readSource("src/main/java/com/rickeal/liquidharness/feature/chat/ModelEndpointSheet.kt")
        assertEquals(
            1,
            source.split("val CAP_PRESETS").size - 1,
            "CAP_PRESETS 唯一定义点（G6 镜像契约）",
        )
        // settings 模块不再有平铺入口（W129 已移除；本波不再回写）。
        val settingsHits = listOf(
            File("../feature-settings/src/main"),
            File("feature-settings/src/main"),
        ).firstOrNull { it.isDirectory }?.walkTopDown()?.filter { it.extension == "kt" }
            ?.flatMap { it.readLines() }
            ?.count { it.contains("CAP_PRESETS") } ?: 0
        assertEquals(
            0,
            settingsHits,
            "feature-settings 不得引入 CAP_PRESETS（档位预设唯一在 feature-chat）",
        )
    }
}
