package com.rickeal.liquidharness.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * [ConversationIdentity] 与两个工厂的行为单测。
 *
 * 判据重点是**两个 id 的语义差异**：普通新对话两个 id 都换；分支只换 conversationId、
 * sandboxId 沿用 —— 这是「分支共享沙箱」的契约，错了会让分支对话读写另一个工作区。
 */
class ConversationIdTest {

    @Test
    fun newConversationGeneratesTwoDistinctIdsAndTimestamp() {
        val id = newConversation { 1_000L }

        assertEquals(1_000L, id.createdAtMillis)
        assertTrue(id.conversationId.isNotEmpty())
        assertTrue(id.sandboxId.isNotEmpty())
        assertNotEquals(id.conversationId, id.sandboxId, "两个 id 必须不同")
    }

    @Test
    fun newConversationIdsAreShapeValid() {
        val id = newConversation { 0L }
        // newId() 产出 32 位 hex（无连字符），可直接作文件名 / 沙箱目录名。
        assertEquals(32, id.conversationId.length)
        assertEquals(32, id.sandboxId.length)
        assertTrue(id.conversationId.all { it in '0'..'9' || it in 'a'..'f' })
        assertTrue(id.sandboxId.all { it in '0'..'9' || it in 'a'..'f' })
    }

    @Test
    fun branchKeepsSandboxButNewConversationId() {
        val parent = newConversation { 100L }
        val child = branch(parent) { 200L }

        // 分支：conversationId 全新、sandboxId 沿用、时间戳更新。
        assertNotEquals(parent.conversationId, child.conversationId)
        assertEquals(parent.sandboxId, child.sandboxId, "分支必须沿用父 sandboxId")
        assertEquals(200L, child.createdAtMillis)
    }

    @Test
    fun branchChainSharesSameSandbox() {
        val root = newConversation { 1L }
        val b1 = branch(root) { 2L }
        val b2 = branch(b1) { 3L }

        assertEquals(root.sandboxId, b1.sandboxId)
        assertEquals(b1.sandboxId, b2.sandboxId, "同一分支链共享 sandboxId")
        assertNotEquals(root.conversationId, b2.conversationId)
    }

    @Test
    fun twoNewConversationsHaveDifferentSandboxes() {
        val a = newConversation { 1L }
        val b = newConversation { 1L }
        assertNotEquals(a.sandboxId, b.sandboxId, "普通新对话也换新沙箱")
    }

    @Test
    fun newConversationCarriesPromptTemplateSnapshot() {
        // W100/批D：模板是**建会话那一刻**的快照，不是实时读设置。
        val id = newConversation(promptTemplate = "be terse", nowMillis = { 1L })

        assertEquals("be terse", id.promptTemplate)
        assertEquals("", newConversation { 1L }.promptTemplate, "默认 = 空串（不出现该段）")
    }

    @Test
    fun branchKeepsParentPromptTemplate() {
        // 模板属「会话参数」而非「对话历史」：分支换历史、不换模板。
        val parent = newConversation(promptTemplate = "be terse", nowMillis = { 1L })
        val child = branch(parent) { 2L }

        assertEquals(parent.promptTemplate, child.promptTemplate)
        assertEquals(parent.sandboxId, child.sandboxId)
    }

    @Test
    fun switchIdentityKeepsCandidateOnlyWhenPersisted() {
        // W100：落盘失败必须保留旧身份（否则重启后「磁盘旧 sid / 内存新 sid」⇒ 沙箱失联）。
        val current = newConversation { 1L }
        val candidate = newConversation { 2L }

        assertEquals(candidate, switchConversationIdentity(saved = true, candidate, current))
        assertEquals(current, switchConversationIdentity(saved = false, candidate, current))
    }

    /**
     * D3：capabilityMode 会话级不可变 —— newConversation 指定 ⇒ 保持，默认 ⇒ standard。
     * 必红变异：`newConversation` 忽略 `capabilityMode` 参数（硬编码 "standard"）⇒
     * 第一段断言红；删掉字段默认值 ⇒ 反序列化用例与编译双红。
     */
    @Test
    fun capabilityModeFollowsNewConversationAndDefaultsToStandard() {
        assertEquals("standard", newConversation { 1L }.capabilityMode, "默认档 = standard")

        val id = newConversation(capabilityMode = "lightweight", nowMillis = { 1L })
        assertEquals("lightweight", id.capabilityMode, "建会话指定的能力面必须保持")
    }

    /**
     * D3：branch ⇒ 沿用父会话能力面（能力面属「会话参数」，分支不换）。
     * 必红变异：`branch` 不拷 `from.capabilityMode`（落默认 "standard"）⇒ 第一段断言红。
     */
    @Test
    fun branchInheritsCapabilityModeFromParent() {
        val parent = newConversation(capabilityMode = "lightweight", nowMillis = { 1L })
        val child = branch(parent) { 2L }

        assertEquals("lightweight", child.capabilityMode, "分支必须沿用父会话能力面")
        assertEquals("standard", branch(newConversation { 1L }) { 2L }.capabilityMode)
    }

    /**
     * D3：switch 换 identity ⇒ capabilityMode 不被改写 —— 决策点只做「整体返回
     * candidate 或 current」，两个入参对象都不可变（val、无 setter）。
     * 必红变异：`switchConversationIdentity` 里对返回值做 copy 改写 capabilityMode
     * ⇒ 对应断言红（两个入参对象自身被改写在 data class 上本就不可能，编译期钉死）。
     */
    @Test
    fun switchIdentityNeverRewritesCapabilityMode() {
        val current = newConversation(capabilityMode = "lightweight", nowMillis = { 1L })
        val candidate = newConversation(capabilityMode = "standard", nowMillis = { 2L })

        val switched = switchConversationIdentity(saved = true, candidate, current)
        assertEquals("standard", switched.capabilityMode, "换新身份 = 整体返回 candidate")
        assertEquals("lightweight", current.capabilityMode, "旧身份的能力面不得被改写")
        assertEquals(
            "lightweight",
            switchConversationIdentity(saved = false, candidate, current).capabilityMode,
            "落盘失败保留旧身份，能力面随旧身份整体保留",
        )
    }

    /**
     * D3：旧 `conversation.json` 没有 capabilityMode 字段 ⇒ 反序列化取默认 standard
     * （与 promptTemplate 同款兼容，不丢会话）；新字段随持久化面正常往返。
     * 必红变异：把字段默认值删掉（改为必填）⇒ 本用例反序列化抛 SerializationException 红。
     */
    @Test
    fun legacyConversationJsonWithoutCapabilityModeDeserializesToStandard() {
        val legacy = """{"conversationId":"a","sandboxId":"b","createdAtMillis":1,"promptTemplate":""}"""
        val identity = AgentJson.json.decodeFromString(ConversationIdentity.serializer(), legacy)
        assertEquals("standard", identity.capabilityMode, "旧 JSON 缺字段必须取默认，不能丢会话")

        // 持久化面往返：encodeDefaults=true 会把档位写进 conversation.json，读回不丢。
        val roundTrip = AgentJson.json.decodeFromString(
            ConversationIdentity.serializer(),
            AgentJson.json.encodeToString(
                ConversationIdentity.serializer(),
                newConversation(capabilityMode = "lightweight", nowMillis = { 1L }),
            ),
        )
        assertEquals("lightweight", roundTrip.capabilityMode)
    }
}
