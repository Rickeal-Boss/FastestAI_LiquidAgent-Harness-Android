package com.rickeal.liquidharness.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * W131 源码形态判据：坞收起态按钮的实尺寸必须显式绑定 `TabDockButtonSize` 常量，
 * 不得回退吃 `GlassIconButton` 组件默认值（48dp）。
 *
 * 背景（W131 探路件双源隐患）：现役按钮直径 = 组件默认 48dp，让位量读 `TabDockButtonSize` 常量 48dp，
 * 二者只是 coincidence 一致 —— 任何人单独改其一（改组件默认值 / 改常量）都会让让位量与实尺寸错位，
 * 且当时无任何判据报警。W131 把按钮显式绑定常量后，由本判据钉死「不再回退默认值」。
 *
 * 形态判据边界（如实声明）：文本形态抓不到「等价改写」（如换常量别名、提取函数），但可挡住
 * 「删 size 实参回退默认」这条唯一回归路径；几何等价与视觉由 core-design 判据 1（常量==胶囊高）
 * 与 merge 批真机判据兜底。
 */
class TabDockHostGeometryTest {

    private fun readSource(relative: String): String {
        // Gradle 单测工作目录 = app 模块目录；IDE 里可能是仓库根 —— 两个候选都试
        // （同 GlassSplitStructureTest 的防 flaky 约定，必须能读到源码、不得静默跳过）。
        val candidates = listOf(File(relative), File("app-ui/$relative"))
        val source = candidates.firstOrNull { it.isFile }?.readText()
        assertNotNull(
            source,
            "$relative 源码不可达（已试 ${candidates.joinToString { it.path }}）——" +
                "本钉子必须能读到源码，不得静默跳过",
        )
        return source!!
    }

    @Test
    fun collapsedButtonBindsSizeToTabDockButtonSize() {
        val source = readSource("src/main/java/com/rickeal/liquidharness/ui/TabDockHost.kt")
        val call = source.indexOf("GlassIconButton(")
        assertTrue(call >= 0, "锚点自检：必须找到 GlassIconButton 调用区")

        // 调用区窗口 = 从调用点到 modifier 链收尾；size 实参必须落在此窗口内。
        // （W131 P3：尾部锚随淡出提前一起更新 —— alpha 表达式由 (1f-progress) 改为
        //   ((1f-progress)*2f).coerceAtMost(1f)，本锚顺带钉住该 P3 修复形态。）
        val regionEnd = source.indexOf("graphicsLayer { alpha = ((1f - state.progress) * 2f).coerceAtMost(1f) }", call)
        assertTrue(regionEnd > call, "锚点自检：调用区尾部锚点必须存在且在调用点之后")
        val callRegion = source.substring(call, regionEnd)

        val sizeHits = callRegion.split("size = TabDockButtonSize").size - 1
        assertEquals(
            1,
            sizeHits,
            "坞按钮必须且只需一次显式传 `size = TabDockButtonSize`（收口双源）；" +
                "删该行回退组件默认值 ⇒ 本条必红",
        )
        // 顺带钉 iconSize 裁决值（20→24），防将来被"顺手改回默认 20dp"。
        assertTrue(
            callRegion.contains("iconSize = 24.dp"),
            "iconSize 必须为裁决值 24.dp（面板页签 22dp 为备选，见探路件 §11.1）",
        )
        // 导入必须存在（防只写调用点却漏 import 导致编译不过的形态漂移）。
        assertTrue(
            source.contains("import com.rickeal.liquidharness.core.design.TabDockButtonSize"),
            "必须显式 import TabDockButtonSize",
        )
    }
}
