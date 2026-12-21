package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.model.ConversationIdentity
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/**
 * 当前会话身份的持久化（`conversation.json`，落在 jsonFiles 根，即 `dataDir`）。
 *
 * 仿 [EndpointStore] / [JsonFileStore] 形态：一份 JSON，`@Serializable` 数据类。
 * 读损坏（文件在但解析失败 / schema 升级）返回 null（同 [FileMemoryStore] 取舍：
 * 会话身份是「锦上添花」，让 App 起不来是本末倒置），且**不覆盖**损坏文件。
 *
 * ## 线程安全
 *
 * load / save 都在 [mutex] 内串行化（照 [FileMemoryStore] / [EndpointStore]），
 * 否则并发写会互相覆盖。
 *
 * 只依赖 core-model（[ConversationIdentity]），不碰 core-chat-state（G6）。
 */
class SessionStore(private val files: JsonFileStore) {

    private val mutex = Mutex()

    /** @return null = 文件不存在 / 解析失败（调用方按「尚无会话」处理，新建一个）。 */
    suspend fun load(): ConversationIdentity? = mutex.withLock {
        files.read(FILE_NAME, ConversationIdentity.serializer())
    }

    /** @return false = 写失败（磁盘满 / 权限），调用方应保留内存态并提示用户。 */
    suspend fun save(id: ConversationIdentity): Boolean = mutex.withLock {
        files.write(FILE_NAME, ConversationIdentity.serializer(), id)
    }

    companion object {
        const val FILE_NAME: String = "conversation.json"
    }
}

/**
 * per-session 沙箱文件根工厂（canonical #4 落点）。
 *
 * 返回 `JsonFileStore(<baseDir>/sandboxes/<sandboxId>)`，同一 sandboxId 共享同一目录
 * （分支链共享沙箱），不同 sandboxId 互相隔离。
 *
 * ## 路径穿越防护
 *
 * sandboxId 会拼进目录名，必须过白名单 [SANDBOX_ID]：`[A-Za-z0-9_-]{1,64}`。
 * [newId][com.rickeal.liquidharness.core.model.newId] 产出 32 位 hex，必然合规；
 * 任何含 `/`、`\`、`..`、`%`、NUL **或长度越界（>64，NTFS 单段 255 字节之前先挡住）**
 * 的 id 一律抛 [IllegalArgumentException]（fail-closed）。
 */
fun sandboxFilesFor(baseDir: File, sandboxId: String): JsonFileStore {
    require(SANDBOX_ID.matches(sandboxId)) { "invalid sandbox id" }
    return JsonFileStore(File(baseDir, "sandboxes/" + sandboxId))
}

/**
 * sandboxId 唯一白名单（**单一真值源**）。
 *
 * [sandboxFilesFor] 与 [SessionRegistry.forSession] 都引用它 —— 两份字面量漂移会
 * 开出「一处校验过、另一处被拼进别的目录」的缺口，故只留这一份。
 *
 * 字符集 + **长度上限 64**：无上限时一个 1 MiB 的 sid 既能撑爆目录名（ENAMETOOLONG），
 * 又能让 [SessionRegistry] 的缓存键把内存顶穿 —— 白名单只挡穿越、不挡体积。
 */
internal val SANDBOX_ID = Regex("^[A-Za-z0-9_-]{1,64}$")