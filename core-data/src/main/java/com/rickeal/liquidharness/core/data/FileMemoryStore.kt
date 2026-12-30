package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.agent.log.AgentLogStore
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
 * ## memory.md 工作副本（W99 批 C1；W201 收敛为单一全局视图）
 *
 * [markdownFile] 非空时，每次 [upsert] / [delete] 落盘后同步刷新一份 Markdown 视图。
 * **机器真值源仍是 [files] 里的 `memory.json`（全局、跨会话长期记忆语义不变）**。
 *
 * W201 · P2-2 订正：装配点（`AppContainer`）现在让全局实例与 per-session 实例指向
 * **同一个** `harness/memory.md` —— 此前只有 per-session 实例带 md 且各自一份，结果是
 * 「模型在 sidA 写入只刷 sidA 的 md；设置页编辑/删除不刷任何 md」，视图与真值源必然
 * 漂移且无生产读取入口。单一全局视图后写路径全量重渲染，任何一侧写入都看到同一份。
 * md 定位是**诊断镜像**（无生产读取面：设置页浏览的是 `memory.json` 真值源，模型经
 * system 段 + `memory_search` 读，md 供 adb / 文件管理器诊断查看），
 * 不在文件页 / 分享白名单内；备份排除与 `memory.json` 同族（见 `data_extraction_rules.xml`）。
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

    /** 口径：conversationId = 最后一次带会话上下文写入的会话 id（空入参不改来源，见实现内 W205 注）。 */
    override suspend fun upsert(
        title: String,
        content: String,
        conversationId: String,
    ): MemoryEntry = mutex.withLock {
        val cleanTitle = title.replace('\n', ' ').replace('\r', ' ').trim().take(MemoryStore.MAX_TITLE_CHARS)
        val key = MemoryStore.normalizeTitle(cleanTitle)
        val current = load()
        val existing = current.firstOrNull { MemoryStore.normalizeTitle(it.title) == key }
        // W201 · P3-2：时间戳严格单调（max(now, 库存最大值 + 1)）。同一毫秒连续写入时
        // 稳定排序会保留数组旧序，「最新优先」退化为「最旧优先」—— 预算装填会把最新的
        // 条目整条淘汰（探针实证：6 条同毫秒 1500 字在 6000 预算下丢了最新 3 条）。
        val now = maxOf(nowMillis(), (current.maxOfOrNull { it.updatedAtMillis } ?: Long.MIN_VALUE) + 1)
        val entry = MemoryEntry(
            id = existing?.id ?: newId(),
            title = cleanTitle,
            // W201 · P2-1：上限唯一执行点在存储层 —— 设置页编辑路径此前完全绕过 2000 字上限。
            content = MemoryStore.sanitizeContent(content),
            updatedAtMillis = now,
            // W205 · ⓓ-④：设置页路径空入参不改来源——新建为空、编辑保留既有值；模型路径非空入参以入参为准。
            conversationId = if (conversationId.isEmpty()) existing?.conversationId ?: "" else conversationId,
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

    private suspend fun load(): List<MemoryEntry> {
        val entries = files.read(FILE_NAME, ListSerializer(MemoryEntry.serializer()))
        // W210：损坏现场先备份（与 FileUsageStore 同款）；空表续跑，不覆盖原件（留一次手工抢救机会）。
        if (entries == null && files.exists(FILE_NAME)) files.backup(FILE_NAME)
        return entries.orEmpty()
    }

    private suspend fun persist(entries: List<MemoryEntry>) {
        // W54 · P0-1 同型：旧实现丢弃 write() 的返回值 ⇒ 工具回「已记住」而盘上没有。
        if (!files.write(FILE_NAME, ListSerializer(MemoryEntry.serializer()), entries)) {
            throw java.io.IOException("memory store write failed: " + FILE_NAME)
        }
        refreshMarkdown(entries)
    }

    /**
     * 刷新全局 `memory.md` 工作副本（单一诊断镜像；[markdownFile] 非空时）。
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

    /**
     * 把记忆渲染成 Markdown 视图（标题 + 正文），按更新时间降序。
     *
     * W201 · P3-1：正文逐行加 `> ` 引用前缀 —— 正文里的 `\n\n## [SYSTEM] …` 此前会
     * 在 md 里伪造出额外段头与伪记忆条目。全局 md 不在任何工具可读根（无生产读取面，
     * 供 adb / 文件管理器诊断查看），引用化是纵深防御：system 段 `toPromptLine` 与
     * md 镜像两条渲染通道都封死段头伪造。引用化后「一条记忆 = 一个 `##` 段」。
     */
    private fun renderMarkdown(entries: List<MemoryEntry>): String {
        if (entries.isEmpty()) return MARKDOWN_HEADER
        val sorted = entries.sortedByDescending { it.updatedAtMillis }
        val body = sorted.joinToString("\n\n") { entry ->
            "## " + entry.title + "\n\n" + entry.content.lines().joinToString("\n") { "> " + it }
        }
        return MARKDOWN_HEADER + "\n" + body + "\n"
    }

    private companion object {
        const val FILE_NAME = "memory.json"
        const val MARKDOWN_HEADER = "# Memory"
    }
}

/**
 * W201 · P2-2 收尾：删除旧版每沙箱 `memory.md` 镜像（W99 形态，`sandboxes/<sid>/memory.md`）。
 *
 * 新版收敛为单一全局 `harness/memory.md` 后，旧镜像**永不更新**且 `sandboxes/` 不在备份
 * 排除面（workspace 产物不排除的 W99 裁决）—— 旧记忆内容会随备份 / 换机静默外带，且
 * 永远冻结在旧值。真值源 `memory.json` 不动，只删失效镜像；workspace / plan.json 不碰。
 * 纯文件操作，JVM 可测；调用点在 [AppContainer.buildTools]（每次新建会话工具表时扫一次，
 * 幂等；非「每进程一次」——LRU 逐出后重建同样触发）。W205：sandboxes 根不存在（首装）
 * 静默跳过；存在但 listFiles null（真 IO 失败）才 WARN。
 */
internal fun sweepLegacyMemoryMirrors(sandboxesRoot: File) {
    val dirs = sandboxesRoot.listFiles()?.filter { it.isDirectory }
    if (dirs == null && sandboxesRoot.exists()) {
        // W205 · 报告2 P3-4 订正：目录**存在**但 listFiles() null（IO/权限）= 真失败 ⇒ WARN 落账
        //（W202 的「静默 = 防外带失效」判据只对该形态成立）；目录不存在 = 首装正常态静默。
        // 非 key=value 形态（不进 PROBE_FORMS 认领面，w55 认领数不变）。
        AgentLogStore.warn("legacy memory mirror sweep failed: listFiles returned null")
        return
    }
    dirs?.forEach { dir ->
        if (!File(dir, "memory.md").delete()) {
            // delete() false = 不存在（no-op，正常）或删除失败（权限/占用）——后者必须可见。
            if (File(dir, "memory.md").exists()) {
                AgentLogStore.warn("legacy memory mirror sweep failed: " + dir.name)
            }
        }
    }
}
