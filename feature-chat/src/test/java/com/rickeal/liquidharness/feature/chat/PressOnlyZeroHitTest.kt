package com.rickeal.liquidharness.feature.chat

import java.io.File
import kotlin.test.assertTrue
import kotlin.test.Test

/**
 * 按钮拆开 v2（用户裁决）的**全模块扫描**判据：`pressOnly = true` 的生产命中必须为 0。
 *
 * 历史上顶栏图标贴在 GlassTopBar 的整条玻璃上，叠玻璃会浑浊，故 4 处
 * （ChatTopBar：抽屉 / 溢出 / 沙箱 / 新对话）传 `pressOnly = true` 跳过按钮自带玻璃。
 * 拆开后顶栏不再有容器玻璃，按钮恢复自带玻璃 ⇒ 该形态生产命中归零。
 *
 * 扫描范围如实声明：本测试只扫 `feature-chat` 的 main 源（现役全部生产命中所在模块，
 * grep 实证）；`GlassIconButton.kt` 的参数定义与 KDoc 在 core-design，不算调用命中。
 * 变异 = 任意调用点写回 `pressOnly = true` ⇒ 本条 RED。
 */
class PressOnlyZeroHitTest {

    @Test
    fun pressOnlyTrueHasZeroProductionHits() {
        val candidates = listOf(File("src/main"), File("feature-chat/src/main"))
        val root = candidates.firstOrNull { it.isDirectory }
        assertTrue(
            root != null,
            "feature-chat main 源不可达（已试 ${candidates.joinToString { it.path }}）",
        )
        val hits = root!!.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .flatMap { file ->
                file.readLines().withIndex()
                    .filter { it.value.contains("pressOnly = true") }
                    .map { "${file.path}:${it.index + 1}" }
            }
            .toList()
        assertTrue(
            hits.isEmpty(),
            "pressOnly = true 生产命中应为 0（按钮拆开后顶栏按钮自带玻璃），实际：$hits",
        )
    }
}
