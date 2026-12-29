package com.rickeal.liquidharness.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * W206（W205 外审 P3-2）：`memoryOriginLabel` 两态分支交换必红。
 *
 * 旧判据只查 `MemoryScreen.kt` 里两键「出现」——把两条分支的文案对调仍全绿（来源语义整体反转）。
 * 纯函数化后按「非空 = 会话 / 空 = 未记录」逐态断言；交换两参即红。
 */
class MemoryOriginLabelTest {

    @Test
    fun nonEmptyConversationIdSelectsSessionText() {
        assertEquals(
            "来源：对话 abc12345",
            memoryOriginLabel("abc12345ffff", "来源：对话 abc12345", "来源：未记录"),
        )
    }

    @Test
    fun blankConversationIdSelectsUnknownText() {
        assertEquals(
            "来源：未记录",
            memoryOriginLabel("", "来源：对话 deadbeef", "来源：未记录"),
        )
    }
}
