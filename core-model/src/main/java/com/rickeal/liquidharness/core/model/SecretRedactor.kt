package com.rickeal.liquidharness.core.model

/**
 * 密钥脱敏。
 *
 * ## 已接线面（生产调用点）
 * - 工具结果上屏：`ToolResultCommit.truncate` 填 `displayOutput`（`output` 原文保留供回灌/执行）；
 * - 审批卡与工具轨迹参数上屏：`EventReducer.startTrace` / `ChatViewModel` 审批卡；
 * - HTTP 头：`redactHeaders`；URL 查询参数：`redactUrl`（W196 核实：现役零生产调用点、也无 URL 出口在
 *   落日志 / 上屏；新增 URL 出口时必须接线，不得再凭本行声称已覆盖）。
 *
 * ## 待裁决面（本仓未接线）
 * 模型正文 / 用户输入上屏脱敏需产品裁决（改写用户可见文本是对话本体信任问题），KDoc 不再
 * 声称覆盖（W176 订正：此前「覆盖四处」与实际接线面不符）。
 *
 * 设计取舍：**只认前缀锚定的形态，不认「看起来像 base64 的长串」**。
 * 通用长串规则会把正常的图片 base64、哈希、签名一起打码，导致工具输出不可读 ——
 * 而这类误伤会让开发者关掉脱敏。所以宁可漏掉「无前缀的裸密钥」，
 * 也不能误伤「合法长 base64」。
 *
 * 截断威胁面（工具输出 / 日志限长）会把完整 PEM 切掉 `END` 行，故有
 * [PRIVATE_KEY_UNTERMINATED] 未闭合兜底（吃到文末，宁可多删也不留半把私钥）。
 *
 * 空命中语义：不含任何匹配 ⇒ `redact` 原样返回**同一个 String 实例**（不新建对象），
 * 便于调用方用引用比较做「有没有命中」的快速判断。
 */
object SecretRedactor {

    /** 替换标记。英文常量，避免守卫 N3（中文硬编码）判红。 */
    const val MASK: String = "***"

    // ---- 1. PEM 私钥块（必须先跑：块内可能含其它形态） ----
    private val PRIVATE_KEY_BLOCK = Regex(
        """-----BEGIN [A-Z ]*PRIVATE KEY-----[\s\S]*?-----END [A-Z ]*PRIVATE KEY-----"""
    )

    // ---- 1b. 未闭合 PEM（截断威胁面：工具输出/日志限长切掉了 END 行） ----
    private val PRIVATE_KEY_UNTERMINATED = Regex("""-----BEGIN [A-Z ]*PRIVATE KEY-----[\s\S]*""")

    // ---- 2. Anthropic ----
    private val ANTHROPIC_KEY = Regex("""\bsk-ant-[A-Za-z0-9_\-]{8,}""")

    // ---- 3. OpenAI / DeepSeek / SiliconFlow 系（在 Anthropic 之后跑，故不会误吞 sk-ant-） ----
    private val OPENAI_KEY = Regex("""\bsk-[A-Za-z0-9_\-]{16,}""")

    // ---- 4. HTTP 头里的 Bearer ----
    private val BEARER = Regex("""(?i)\bBearer\s+[A-Za-z0-9._\-]{8,}""")

    // ---- 4b. HTTP 头里的 Basic（绑定 Authorization 上下文；兼容 JSON 引号键，避免误伤英文散文） ----
    private val AUTHORIZATION_BASIC =
        Regex("""(?i)(\bAuthorization\b["']?\s*[:=]\s*["']?)Basic\s+[A-Za-z0-9+/=]{8,}""")

    // ---- 5. AWS Access Key ID ----
    private val AWS_ACCESS_KEY = Regex("""\b(?:AKIA|ASIA)[0-9A-Z]{16}\b""")

    // ---- 6. Google API Key ----
    private val GOOGLE_API_KEY = Regex("""\bAIza[0-9A-Za-z_\-]{35}\b""")

    // ---- 7. GitHub token ----
    private val GITHUB_TOKEN = Regex("""\bgh[pousr]_[A-Za-z0-9]{36,}\b""")

    // ---- 8. JWT（header.payload.signature） ----
    private val JWT = Regex("""\beyJ[A-Za-z0-9_\-]{8,}\.[A-Za-z0-9_\-]{8,}\.[A-Za-z0-9_\-]{8,}""")

    // ---- 9. `Authorization: xxx` / `X-Api-Key: xxx` / `api_key=xxx`（含 JSON 引号键） ----
    // 值类允许 `*`（密钥可能含 `*`），替换分支按值形态分流（W176 修 `***` 中段漏/半漏）：
    // 以 *** 开头 = 已掩码/历史半漏形态 ⇒ 收敛为标准掩码（清尾残留）；仅恰好等于
    // `sk-ant-***`（本脱敏器幂等锚点，W180 收窄：旧 endsWith 会把「真值 + ***」整条放行）⇒ 原样；
    // 其余 ⇒ 整条打码。
    private val AUTH_FIELD = Regex(
        """(?i)(?<![A-Za-z0-9])(Authorization|X-Api-Key|X-Goog-Api-Key|api[-_]?key)(["']?\s*[:=]\s*["']?)([^\s"',;]{8,})"""
    )

    // ---- 10. URL 查询参数（只替换值，保留参数名 —— AGENTS.md §六） ----
    private val URL_QUERY_SECRET = Regex(
        """(?i)([?&](?:key|api_key|apikey|access_token|token|secret|password)=)([^&\s#]+)"""
    )

    /** header 名命中即整值打码（值本身可能不带任何可识别前缀）。 */
    private val SENSITIVE_HEADER_NAMES = setOf(
        "authorization",
        "proxy-authorization",
        "x-api-key",
        "x-goog-api-key",
        "api-key",
        "cookie",
        "set-cookie",
    )

    /** 文本脱敏。幂等：对已脱敏的文本再跑一次结果不变。 */
    fun redact(text: String): String {
        if (text.isEmpty()) return text
        var out = text
        out = PRIVATE_KEY_BLOCK.replace(out, "[REDACTED PRIVATE KEY]")
        out = PRIVATE_KEY_UNTERMINATED.replace(out, "[REDACTED PRIVATE KEY]")
        out = ANTHROPIC_KEY.replace(out, "sk-ant-$MASK")
        out = OPENAI_KEY.replace(out, "sk-$MASK")
        out = BEARER.replace(out, "Bearer $MASK")
        out = AUTHORIZATION_BASIC.replace(out) { m -> m.groupValues[1] + "Basic $MASK" }
        out = AWS_ACCESS_KEY.replace(out, "AKIA$MASK")
        out = GOOGLE_API_KEY.replace(out, "AIza$MASK")
        out = GITHUB_TOKEN.replace(out, "gh_$MASK")
        out = JWT.replace(out, MASK)
        out = AUTH_FIELD.replace(out) { m ->
            val value = m.groupValues[3]
            val kept = when {
                value.startsWith(MASK) -> MASK
                value.equals("sk-ant-$MASK", ignoreCase = true) -> value
                else -> MASK
            }
            m.groupValues[1] + m.groupValues[2] + kept
        }
        out = URL_QUERY_SECRET.replace(out) { m -> m.groupValues[1] + MASK }
        return out
    }

    /** 只用于「日志出口先脱敏再判 400」这类分支判断，不要用它替代 [redact]。 */
    fun containsSecret(text: String): Boolean = text.isNotEmpty() && redact(text) != text

    /**
     * 带**已知密钥**的脱敏（W196）：[redact] 只认固定前缀，无前缀 / 小众前缀（`gsk_` / `xai-` / 裸 32 位）的 key
     * 被服务端在错误文案里回显时会漏网上屏。这里把本次请求实际发出的密钥按原文精确替换；
     * 长度 < [KNOWN_SECRET_MIN_CHARS] 的短串不启用（避免把普通词打码）。幂等。
     */
    fun redact(text: String, knownSecrets: Collection<String>): String {
        var out = redact(text)
        for (secret in knownSecrets) {
            if (secret.length >= KNOWN_SECRET_MIN_CHARS && out.contains(secret)) out = out.replace(secret, MASK)
        }
        return out
    }

    private const val KNOWN_SECRET_MIN_CHARS = 8

    /**
     * URL 脱敏：`?k=x` → `?k=***`，**保留参数名**（否则排查时不知道是哪个参数）。
     * 不处理 path 里的密钥（没有可靠判据，且路径里的密钥应视为配置错误）。
     */
    fun redactUrl(url: String): String = URL_QUERY_SECRET.replace(url) { m -> m.groupValues[1] + MASK }

    /**
     * HTTP 头脱敏。返回新 Map（不原地改，调用方的 map 可能是不可变的）。
     * 敏感 header 名（[SENSITIVE_HEADER_NAMES]）一律整值打码，不看值的形态。
     */
    fun redactHeaders(headers: Map<String, String>): Map<String, String> {
        if (headers.isEmpty()) return headers
        val out = LinkedHashMap<String, String>(headers.size)
        for ((key, value) in headers) {
            out[key] = if (key.lowercase() in SENSITIVE_HEADER_NAMES) MASK else redact(value)
        }
        return out
    }
}
