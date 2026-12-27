package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.agent.memory.MemoryEntry
import com.rickeal.liquidharness.core.agent.memory.MemoryStore
import com.rickeal.liquidharness.core.model.newId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import java.io.File

/**
 * 文件版长期记忆（`memory.json`，一份 JSON 数组）。
 *
 * ## 为什么整份重写而不是 append-only 日志
 *
 * 记忆的读路径是**每 run 一次**（进 system），写路径是「模型偶尔写一条」。
 * 数据量上限被 [MemoryStore.MAX_PROMPT_CHARS] 间接锁死在几十条，整份重写（< 100 KB）
 * 的代价可以忽略，换来的是「不存在需要压缩/回放的日志格式」。
 *
 * ## 并发
 *
 * 一轮里模型可能连发两个 `memory_write`（并行工具批）。所有读改写都在 [mutex] 内，
 * 否则两次 upsert 各写一次文件会丢掉其中一次 —— 与 `EndpointStore` 同一处理。
 *
 * ## 读损坏时的取舍
 *
 * 文件损坏 ⇒ 返回空列表（不是抛异常）：记忆是「锦上添花」，让 App 起不来是本末倒置。
 * 但**不覆盖**损坏文件 —— 下一次写入才覆盖，给用户留一次手工抢救的机会。
 *
 * ## memory.md 工作副本（W99 批 C1）
 *
 * [markdownFile] 非空时，每次 [upsert] / [delete] 落盘后同步刷新一份 Markdown 视图
 * （沙箱内的「可读工作记忆」）。**机器真值源仍是 [files] 里的 `memory.json`（全局、
 * 跨会话长期记忆语义不变）** —— memory.md 只是当前沙箱可见的工作副本，两个不同
 * sandboxId 的 memory.md 互不干扰。默认 null ⇒ 不写 md（完全向后兼容）。
 */
class FileMemoryStore(
    private val files: JsonFileStore,
    private val nowMillis: () -> Long = { System.currentTimeMillis() },
    private val markdownFile: File? = null,
    /**
     * 读写锁。**同一 `memory.json` 的多个实例必须传入同一把**：全局实例（设置页
     * upsert/delete + prompt 读取）与 per-session 的 md 视图实例（模型 memory_write）
     * 各自 `Mutex()` 时互斥失效 —— read-modify-write 会丢掉其中一次写入。
     */
    private val mutex: Mutex = Mutex(),
) : MemoryStore {

    override suspend fun all(): List<MemoryEntry> =
        mutex.withLock { load().sortedByDescending { it.updatedAtMillis } }

    override suspend fun upsert(
        title: String,
        content: String,
        conversationId: String,
    ): MemoryEntry = mutex.withLock {
        val cleanTitle = title.replace('\n', ' ').replace('\r', ' ').trim().take(MemoryStore.MAX_TITLE_CHARS)
        val key = MemoryStore.normalizeTitle(cleanTitle)
        val current = load()
        val existing = current.firstOrNull { MemoryStore.normalizeTitle(it.title) == key }
        val entry = MemoryEntry(
            id = existing?.id ?: newId(),
            title = cleanTitle,
            content = content.trim(),
            updatedAtMillis = nowMillis(),
            conversationId = conversationId,
        )
        val next = current.filterNot { MemoryStore.normalizeTitle(it.title) == key } + entry
        persist(next)
        entry
    }

    override suspend fun delete(title: String): Boolean = mutex.withLock {
        val key = MemoryStore.normalizeTitle(title)
        val current = load()
        val next = current.filterNot { MemoryStore.normalizeTitle(it.title) == key }
        if (next.size == current.size) return@withLock false
        persist(next)
        true
    }

    override suspend fun search(query: String, limit: Int): List<MemoryEntry> = mutex.withLock {
        val q = query.trim().lowercase()
        val all = load().sortedByDescending { it.updatedAtMillis }
        if (q.isEmpty()) return@withLock all.take(limit)
        all.filter { entry ->
            entry.title.lowercase().contains(q) || entry.content.lowercase().contains(q)
        }.take(limit)
    }

    private suspend fun load(): List<MemoryEntry> =
        files.read(FILE_NAME, ListSerializer(MemoryEntry.serializer())).orEmpty()

    private suspend fun persist(entries: List<MemoryEntry>) {
        // W54 · P0-1 同型：旧实现丢弃 write() 的返回值 ⇒ 工具回「已记住」而盘上没有。
        if (!files.write(FILE_NAME, ListSerializer(MemoryEntry.serializer()), entries)) {
            throw java.io.IOException("memory store write failed: " + FILE_NAME)
        }
        refreshMarkdown(entries)
    }

    /**
     * 刷新沙箱内的 `memory.md` 工作副本（[markdownFile] 非空时）。
     *
     * 阻塞 `writeText` 包进 [Dispatchers.IO]（本方法已在 [mutex] 内串行，无并发写）。
     * 写 md 失败**不影响** memory.json 真值源（记忆已落盘），故吞掉非取消异常。
     */
    private suspend fun refreshMarkdown(entries: List<MemoryEntry>) {
        val target = markdownFile ?: return
        val text = renderMarkdown(entries)
        withContext(Dispatchers.IO) {
            try {
                target.parentFile?.mkdirs()
                target.writeText(text)
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                // md 是工作副本，写失败不回滚 memory.json（真值源已落盘）。
            }
        }
    }

    /** 把记忆渲染成 Markdown 视图（标题 + 正文），按更新时间降序。 */
    private fun renderMarkdown(entries: List<MemoryEntry>): String {
        if (entries.isEmpty()) return MARKDOWN_HEADER
        val sorted = entries.sortedByDescending { it.updatedAtMillis }
        val body = sorted.joinToString("\n\n") { entry ->
            "## " + entry.title + "\n\n" + entry.content
        }
        return MARKDOWN_HEADER + "\n" + body + "\n"
    }

    private companion object {
        const val FILE_NAME = "memory.json"
        const val MARKDOWN_HEADER = "# Memory"
    }
}
