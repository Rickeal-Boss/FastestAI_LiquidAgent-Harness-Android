package com.rickeal.liquidharness.ui

import java.io.File
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W197（W196 外审 P3-2 收口）：对话页重入必须重读端点与技能名（源码钉，同
 * `DrawerNewConversationWiringTest` 口径）。
 *
 * 从设置页返回时端点可能变了（顶栏旧模型、请求已用新端点发出）；从技能页返回时
 * `/`、`@` 白名单同理 —— W196 给 `ChatRoute` 的 `LaunchedEffect(Unit)` 接了两处重读，
 * 但 app 模块此前无钉：删掉 `viewModel.refreshSkillNames()` 全测仍绿（外审 q1 探针）。
 * 必红变异：删掉重入行 / 删掉 `refreshSkillNames()` / `refreshEndpoint()` ⇒ 对应断言红。
 */
class ChatRouteEntryRefreshTest {

    @Test
    fun chatRouteEntryRefreshesEndpointAndSkillNames() {
        val route = read("src/main/java/com/rickeal/liquidharness/ui/ChatRoute.kt")
        val entry = route.lines().firstOrNull { it.contains("LaunchedEffect(Unit)") }
            ?: throw AssertionError("ChatRoute 重入刷新行不可达（LaunchedEffect(Unit) 被删/改名）")
        assertTrue(
            "重入必须重读端点（设置页改端点后顶栏/请求不得用旧值）：$entry",
            entry.contains("viewModel.refreshEndpoint()"),
        )
        assertTrue(
            "重入必须重读技能名（技能页新建/停用后 @ 与 / 白名单不得用旧表）：$entry",
            entry.contains("viewModel.refreshSkillNames()"),
        )
    }

    private fun read(rel: String): String {
        val source = listOf(File(rel), File("../app/$rel"))
            .firstOrNull { it.isFile }?.readText()
        assertNotNull("$rel 不可达（已试 $rel / ../app/$rel）—— 本钉子不得静默跳过", source)
        return source!!
    }
}
