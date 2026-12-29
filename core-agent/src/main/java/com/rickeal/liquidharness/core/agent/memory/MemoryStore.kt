package com.rickeal.liquidharness.core.agent.memory

import com.rickeal.liquidharness.core.model.newId
import com.rickeal.liquidharness.core.model.safeCutChars
import kotlinx.serialization.Serializable

/**
 * 一条长期记忆。
 *
 * ## 为什么用 `title` 做 upsert 键而不是 id
 *
 * 模型看不见 id（它只写 title），若按 id upsert，同一个标题会不断新增条目，
 * 记忆段迅速膨胀到把 system 撑爆。按 title upsert 是「模型可自证幂等」的唯一形态：
 * 它写两次同一标题，得到一条记忆。
 *
 * [title] 因此必须**规范化后**比较（去首尾空白、连续空白折叠、大小写不敏感）——
 * 否则 `Deploy  steps` 与 `deploy steps` 会是两条。
 */
@Serializable
data class MemoryEntry(
    val id: String = newId(),
    val title: String = "",
    val content: String = "",
    /** 写入时刻（epoch millis）。渲染进 system 时只用于排序，不进正文（省 token）。 */
    val updatedAtMillis: Long = 0L,
    /** 最后一次带会话上下文写入的会话 id（跨会话覆盖写会改写；设置页写入不改：新建为空、编辑保留既有值，W205）。空 = 设置页路径或早于 W204 的历史条目。 */
    val conversationId: String = "",
) {
    /** 渲染进 system 的一行。换行折叠为空格（W192 · M-1：防标题/正文伪造新段头注入）。 */
    fun toPromptLine(): String = "- " + oneLine(title) + ": " + oneLine(content)

    private fun oneLine(text: String): String = text.replace('\n', ' ').replace('\r', ' ')
}

/**
 * 长期记忆端口。
 *
 * ## 为什么是端口而不是直接实现
 *
 * `core-agent` 不许依赖 `core-data`（模块边界）。实现落在 `core-data`（文件存储），
 * 单测里用内存实现 —— 记忆工具本身的行为（upsert / 搜索 / 删除）因此可以纯 JVM 测。
 *
 * ## 线程模型
 *
 * 实现必须是**线程安全**的（记忆工具可能被并发调用：一轮里模型连发两个 `memory_write`）。
 * 调用方不做加锁。
 */
interface MemoryStore {

    /** 全部记忆（按 `updatedAtMillis` 降序，最新的在前）。 */
    suspend fun all(): List<MemoryEntry>

    /** 按标题 upsert。返回写入后的条目（含新 id 或原 id）。 */
    suspend fun upsert(title: String, content: String, conversationId: String = ""): MemoryEntry

    /** 删除。返回是否真的删掉了（false = 不存在，调用方应如实回灌给模型）。 */
    suspend fun delete(title: String): Boolean

    /** 关键字搜索（大小写不敏感，匹配标题与正文）。空查询返回全部。 */
    suspend fun search(query: String, limit: Int = 20): List<MemoryEntry>

    companion object {
        /** 单条记忆正文上限（字符）。超出截断 —— 防止一次写入把 system 撑爆。 */
        const val MAX_CONTENT_CHARS: Int = 2_000

        /** 单条记忆标题上限（字符，W192 · M-1）：超长单行标题会把整段记忆挤空。 */
        const val MAX_TITLE_CHARS: Int = 120

        /** 记忆段总预算（字符）。超出时按「最新优先」截断，见 [renderForPrompt]。 */
        const val MAX_PROMPT_CHARS: Int = 6_000

        /** 标题规范化：折叠空白 + 去首尾 + 小写。upsert 与 delete 共用同一口径。 */
        fun normalizeTitle(title: String): String =
            title.trim().replace(Regex("\\s+"), " ").lowercase()

        /** 超限正文的截断标记（与工具层回灌语一致，W201 起两条写路径共用）。 */
        const val CONTENT_TRUNCATED_MARKER: String = " [truncated]"

        /**
         * 正文规范化（W201 · P2-1）：trim + 超限截断并追加标记。
         *
         * 上限的**唯一执行点**在存储层（[FileMemoryStore.upsert] 与设置页编辑路径共用）；
         * 工具层（`MemoryWriteTool`）也先走本函数 —— 此前只有工具层截断，设置页编辑
         * 10_000 字符会原样落盘，单条超过 [MAX_PROMPT_CHARS] 时 `renderMemoryForPrompt`
         * 在第一行即 break，**整段记忆从 system 静默消失**。
         */
        fun sanitizeContent(content: String): String {
            val t = content.trim()
            return if (t.length > MAX_CONTENT_CHARS) safeCutChars(t, MAX_CONTENT_CHARS) + CONTENT_TRUNCATED_MARKER else t
        }
    }
}

/**
 * 把记忆渲染成 system 段正文。
 *
 * 纯函数，放这里而不是 `AgentPromptComposer`：渲染规则与存储上限是同一件事，
 * 分两处写必然漂移（改了一处忘另一处，表现为「记忆被静默截断」）。
 *
 * 截断策略：**显式按 `updatedAtMillis` 降序**（不信任调用方顺序，W192 · H-16）**从新到旧**装填，装不下就停。
 * 不按比例截断单条 —— 半条记忆比没有更危险（模型会当作完整事实引用）。
 */
fun renderMemoryForPrompt(entries: List<MemoryEntry>): String = renderMemoryChecked(entries).text

/**
 * 渲染结果带对账（W201 · P2-3）：`renderedCount` = 实际装进 system 的条数，
 * `totalCount` = 库存条数。二者不等 = 有记忆被 6000 字预算**静默淘汰** ——
 * 此前这个差值不可观测：设置页显示 N 条、system 只装前 K 条，用户以为全部生效。
 */
data class RenderedMemory(
    val text: String,
    val renderedCount: Int,
    val totalCount: Int,
)

fun renderMemoryChecked(entries: List<MemoryEntry>): RenderedMemory {
    if (entries.isEmpty()) return RenderedMemory("", 0, 0)
    val out = StringBuilder()
    var rendered = 0
    for (entry in entries.sortedByDescending { it.updatedAtMillis }) {
        val line = entry.toPromptLine()
        if (out.length + line.length + 1 > MemoryStore.MAX_PROMPT_CHARS) break
        if (out.isNotEmpty()) out.append('\n')
        out.append(line)
        rendered++
    }
    return RenderedMemory(out.toString(), rendered, entries.size)
}
