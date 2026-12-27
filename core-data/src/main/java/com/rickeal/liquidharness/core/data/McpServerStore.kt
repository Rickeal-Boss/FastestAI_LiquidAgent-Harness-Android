package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.mcp.McpServerConfig
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.builtins.ListSerializer

/**
 * MCP server 配置的持久化（`mcp-servers.json`，一份 JSON 数组）。
 *
 * ## 刻意不存的东西
 *
 * **不存 Bearer token 明文**：`McpServerConfig.headers` 里允许出现 `Authorization`，
 * 但本仓的密钥纪律要求「Key 绝不落明文」（AGENTS.md §六）。所以：
 * - 落盘前由调用方把敏感 header 换成占位（`Authorization: Bearer ***`）；
 * - 真正的 token 走 `EndpointSecretStore` 同一套 Keystore 信封，key 用
 *   `mcp:<serverId>`。
 *
 * W3 的实现**只做前者**（不落明文），后者（Keystore 存 MCP token）留待 W7 与
 * `SecretRedactor` 扩容一起做 —— 现在 UI 上的 token 输入框会把 token 放进
 * `headers` 并在落盘时被剥离，重启后需要重填。这是**已知缺口**，已在
 * `docs/notes/w3-provider-matrix.md` 的挂账里登记，不假装已解决。
 */
class McpServerStore(private val files: JsonFileStore) {

    private val mutex = Mutex()

    suspend fun list(): List<McpServerConfig> = mutex.withLock { load() }

    suspend fun get(id: String): McpServerConfig? = list().firstOrNull { it.id == id }

    suspend fun upsert(config: McpServerConfig): List<McpServerConfig> = mutex.withLock {
        val current = load()
        val sanitized = config.copy(headers = redactHeaders(config.headers))
        val next = if (current.any { it.id == config.id }) {
            current.map { if (it.id == config.id) sanitized else it }
        } else {
            current + sanitized
        }
        persist(next)
        next
    }

    suspend fun remove(id: String): List<McpServerConfig> = mutex.withLock {
        val next = load().filterNot { it.id == id }
        persist(next)
        next
    }

    /** 记录一次同步结果（工具清单快照 + 时间），供离线时 UI 显示「缓存于 …」。 */
    suspend fun recordSync(id: String, toolsJson: String, atMillis: Long): List<McpServerConfig> =
        mutex.withLock {
            val next = load().map {
                if (it.id == id) it.copy(lastToolsJson = toolsJson, lastSyncedAtMillis = atMillis) else it
            }
            persist(next)
            next
        }

    private suspend fun load(): List<McpServerConfig> =
        files.read(FILE_NAME, ListSerializer(McpServerConfig.serializer())).orEmpty()

    private suspend fun persist(servers: List<McpServerConfig>) {
        // W54 · P0-1 同型：写失败曾被丢弃 ⇒ UI 显示保存成功、重启后配置消失。
        // 抛 IOException 由调用方（ExtrasViewModel 的 suspendResultOf）转为可见失败。
        if (!files.write(FILE_NAME, ListSerializer(McpServerConfig.serializer()), servers)) {
            throw java.io.IOException("mcp server list write failed: " + FILE_NAME)
        }
    }

    private fun redactHeaders(headers: Map<String, String>): Map<String, String> =
        headers.mapValues { (name, value) ->
            // A2（W57）：脱敏面单调收窄。原仅 Authorization / 含 key；补 Cookie、
            // X-Auth-Token 两个具名头与含 token/secret/cookie 的头名（ignoreCase）。
            // 只扩大脱敏面、不放宽：任何命中一律 REDACTED，不改常量、不动 upsert/list。
            // W196：Authorization 改按子串判 —— Proxy-Authorization / X-Authorization 此前明文落盘
            //（SecretRedactor 的头名表早已收了 proxy-authorization，两处口径漂移）。
            val sensitive = name.contains("authorization", ignoreCase = true) ||
                name.equals("Cookie", ignoreCase = true) ||
                name.equals("X-Auth-Token", ignoreCase = true) ||
                name.contains("key", ignoreCase = true) ||
                name.contains("token", ignoreCase = true) ||
                name.contains("secret", ignoreCase = true) ||
                name.contains("cookie", ignoreCase = true)
            if (sensitive) REDACTED else value
        }

    companion object {
        private const val FILE_NAME = "mcp-servers.json"

        /** 脱敏占位符（W190 提升可见：写入侧必须识别并剔除它，不得当真实令牌发上 wire）。 */
        const val REDACTED: String = "***"

        /**
         * W191：只剥「敏感头名 + 值恰为占位符」的项；非敏感自定义头值恰为 `***` 时保留。
         * 敏感名规则须与上方 [redactHeaders] 保持一致（交叉一致性由 JVM 单测对账）。
         */
        fun stripRedactedPlaceholders(headers: Map<String, String>): Map<String, String> =
            headers.filterNot { (name, value) -> value == REDACTED && isSensitiveHeaderName(name) }

        internal fun isSensitiveHeaderName(name: String): Boolean =
            name.contains("authorization", ignoreCase = true) ||
                name.equals("Cookie", ignoreCase = true) ||
                name.equals("X-Auth-Token", ignoreCase = true) ||
                name.contains("key", ignoreCase = true) ||
                name.contains("token", ignoreCase = true) ||
                name.contains("secret", ignoreCase = true) ||
                name.contains("cookie", ignoreCase = true)
    }
}
