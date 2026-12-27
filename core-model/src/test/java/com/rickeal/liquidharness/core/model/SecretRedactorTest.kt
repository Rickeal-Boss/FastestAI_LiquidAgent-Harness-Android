package com.rickeal.liquidharness.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 密钥脱敏的单测。
 *
 * 每个用例对应一类真实泄漏面（用户输入 / 模型输出 / 工具参数 / HTTP 头）。
 * 最后一条「正常长 base64 不被误伤」是**反向判据** —— 没有它，脱敏会被开发者关掉，
 * 于是所有正向用例一起失效。
 */
class SecretRedactorTest {

    // W179：密钥夹具一律拼接 / repeat 构造（运行期逐位等价）——源码文本不得含 GitHub
    // secret scanning 伙伴模式可整串匹配的明文形态（W177 的整串 Google 形态夹具曾被开
    // 公开泄漏告警）。判据：scripts/tests/test_scannable_secret_fixtures.py。
    private val openAiKey = "sk-proj-" + "AbCdEfGhIjKlMnOpQrStUvWxYz012345"
    private val anthropicKey = "sk-ant-api03-" + "AbCdEfGhIjKlMnOpQrStUvWxYz"
    private val awsKey = "AKIA" + "IOSFODNN7EXAMPLE"
    private val googleKey = "AIza" + "B".repeat(35)
    private val githubToken = "ghp_" + "c".repeat(36)
    private val jwt = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxMjM0NTY3ODkwIn0.dBjftJeZ4CVPmB92K27uhbUJU1p1r"

    /** 类 1：OpenAI 系 `sk-` 前缀。 */
    @Test
    fun openAiStyleKeyIsRedacted() {
        val redacted = SecretRedactor.redact("key=$openAiKey")
        assertFalse(redacted.contains(openAiKey))
        assertTrue(redacted.contains("sk-***"))
    }

    /** 类 2：Anthropic `sk-ant-` 前缀（必须先于 `sk-` 规则，否则只剩 `ant-***` 无法辨认）。 */
    @Test
    fun anthropicKeyIsRedacted() {
        val redacted = SecretRedactor.redact("ANTHROPIC_API_KEY=$anthropicKey")
        assertFalse(redacted.contains(anthropicKey))
        assertTrue(redacted.contains("sk-ant-***"))
        // 无前缀随机密钥（不触发 sk-ant/sk 规则）：_ 与字母间无 \b，必须靠负向后行断言命中字段名。
        val plain = SecretRedactor.redact("ANTHROPIC_API_KEY=unprefixedSecretValue123")
        assertFalse(plain.contains("unprefixedSecretValue123"))
        assertTrue(plain.contains("***"))
        assertEquals(plain, SecretRedactor.redact(plain), "脱敏幂等")
        assertFalse(SecretRedactor.redact("MY_API_KEY=plainSecretValue98765").contains("plainSecretValue98765"))
        assertTrue(
            SecretRedactor.redact("notauthorization=unprefixedSecretValue123").contains("unprefixedSecretValue123"),
            "粘连在更长词尾（如 notauthorization）不得误伤",
        )
    }

    /**
     * W196（F-A5）：已知密钥按原文精确打码 —— 形态表只认固定前缀，服务端在错误文案里回显
     * 无前缀 / 小众前缀的 key 时此前原样上屏。短串（< 8 字符）不启用，避免把普通词打码。
     * 必红变异：去掉 `out.replace(secret, MASK)` ⇒ 第一条断言红；去掉长度下限 ⇒ 第三条断言红。
     */
    @Test
    fun knownSecretIsMaskedEvenWithoutRecognizablePrefix() {
        val known = "gsk_" + "9f8e7d6c" + "5b4a3921"
        val text = "Incorrect API key provided: $known. Visit https://example.com"
        assertEquals("Incorrect API key provided: ***. Visit https://example.com", SecretRedactor.redact(text, listOf(known)))
        assertEquals("Incorrect API key provided: $known.", SecretRedactor.redact("Incorrect API key provided: $known.", emptyList()), "前提自证：形态表认不出该 key")
        assertEquals(SecretRedactor.redact("plain text"), SecretRedactor.redact("plain text", listOf(known)), "不含已知密钥 ⇒ 与形态脱敏同结果")
        assertEquals("to be or not", SecretRedactor.redact("to be or not", listOf("be or")), "短串不启用")
    }

    /** 类 3：`Authorization: Bearer xxx`。 */
    @Test
    fun bearerTokenIsRedacted() {
        val redacted = SecretRedactor.redact("Authorization: Bearer eyJhbGciOiJIUzI1NiJ9abcdefgh")
        assertFalse(redacted.contains("eyJhbGciOiJIUzI1NiJ9abcdefgh"))
        assertTrue(redacted.contains("Bearer ***"))
    }

    /** 类 4：AWS Access Key ID。 */
    @Test
    fun awsAccessKeyIsRedacted() {
        val redacted = SecretRedactor.redact("aws_access_key_id = $awsKey")
        assertFalse(redacted.contains(awsKey))
        assertTrue(redacted.contains("AKIA***"))
    }

    /** 类 5：Google API Key。 */
    @Test
    fun googleApiKeyIsRedacted() {
        // 刻意不写成 `?key=...` 形态：URL 查询参数规则会二次覆盖成 `?key=***`，
        // 那样断言就看不出是哪条规则命中的。这里单独验 Google 前缀规则。
        val redacted = SecretRedactor.redact("genai credential $googleKey configured")
        assertFalse(redacted.contains(googleKey))
        assertTrue(redacted.contains("AIza***"))
    }

    /** 类 6：GitHub token。 */
    @Test
    fun githubTokenIsRedacted() {
        val redacted = SecretRedactor.redact("remote: https://$githubToken@github.com/x/y.git")
        assertFalse(redacted.contains(githubToken))
        assertTrue(redacted.contains("gh_***"))
    }

    /** 类 7：JWT 三段式。 */
    @Test
    fun jwtIsRedacted() {
        val redacted = SecretRedactor.redact("token=$jwt")
        assertFalse(redacted.contains(jwt))
        assertTrue(redacted.contains(SecretRedactor.MASK))
    }

    /** 类 8：`X-Api-Key:` / `api_key=` 这类「名字+值」形态，**保留参数名**。 */
    @Test
    fun namedSecretFieldKeepsItsName() {
        val redacted = SecretRedactor.redact("X-Api-Key: abcdef1234567890")
        assertFalse(redacted.contains("abcdef1234567890"))
        assertTrue(redacted.contains("X-Api-Key"))
        assertTrue(redacted.contains(SecretRedactor.MASK))
    }

    /** 类 9：PEM 私钥块整块替换（块内行数不定，逐行正则拦不住）。 */
    @Test
    fun pemPrivateKeyBlockIsRedacted() {
        val block = "-----BEGIN RSA PRIVATE KEY-----\nMIIEow\nAAAA\n-----END RSA PRIVATE KEY-----"
        val redacted = SecretRedactor.redact("pem:\n$block\nend")
        assertFalse(redacted.contains("MIIEow"))
        assertTrue(redacted.contains("[REDACTED PRIVATE KEY]"))
    }

    /** 类 8b：`Authorization: Basic xxx`（绑定 Authorization 上下文，不误伤英文散文）。 */
    @Test
    fun basicAuthorizationIsRedacted() {
        val redacted = SecretRedactor.redact("Authorization: Basic dXNlcjpwYXNz")
        assertFalse(redacted.contains("dXNlcjpwYXNz"))
        assertTrue(redacted.contains("Basic ***"))
        assertEquals(redacted, SecretRedactor.redact(redacted), "脱敏幂等")
        // 负控：无 Authorization 上下文的英文散文不得被吞。
        assertTrue(SecretRedactor.redact("Basic authentication guide").contains("authentication"))
    }

    /** 类 8c：密钥值里带 `*` 也必须整条打码（旧字符类把 `*` 排除 ⇒ 整条漏网或残留尾巴）。 */
    @Test
    fun asteriskInsideKeyIsFullyRedacted() {
        assertEquals("X-Api-Key: ***", SecretRedactor.redact("X-Api-Key: abcd*efghijkl"))
        assertFalse(SecretRedactor.redact("api_key=abcdefgh*ijklmnop").contains("ijklmnop"))
        val once = SecretRedactor.redact("X-Api-Key: abcd*efghijkl")
        assertEquals(once, SecretRedactor.redact(once), "脱敏幂等")
    }

    /**
     * 类 8e（W176）：值**中段**出现 `***` 不得截断匹配——旧负 lookahead `(?!\*\*\*)` 在
     * `***` 处停止 ⇒ 中段 `***` 整条漏网或尾段残留。新值类允许 `*`，替换分支按形态分流。
     */
    @Test
    fun asteriskRunInsideValueIsFullyRedacted() {
        // 中段 ***：整条打码（旧版整条漏）。
        assertEquals("api_key=***", SecretRedactor.redact("api_key=abc***defghi123456"))
        // 中段 *** 且前段 ≥8：整条打码（旧版尾段残留 `ijklmno`）。
        val half = SecretRedactor.redact("api_key=abcdefgh***ijklmno")
        assertFalse(half.contains("ijklmno"))
        assertEquals("api_key=***", half)
        // 已掩码形态（值恰为 ***）不命中 ⇒ 幂等锚点。
        assertEquals("api_key=***", SecretRedactor.redact("api_key=***"))
        // 历史半漏产物（*** 开头 + 尾残留）收敛为标准掩码（redact 一次即清）。
        assertEquals("api_key=***", SecretRedactor.redact("api_key=***leftover"))
        // sk-ant-*** 前缀保留形态不被二次吞（值以 *** 结尾 ⇒ 原样）。
        assertEquals("X-Api-Key: sk-ant-***", SecretRedactor.redact("X-Api-Key: sk-ant-***"))
        assertEquals("Authorization: sk-ant-***", SecretRedactor.redact("Authorization: sk-ant-***"))
        // 全链幂等。
        val once = SecretRedactor.redact("api_key=abcdefgh***ijklmno")
        assertEquals(once, SecretRedactor.redact(once), "脱敏幂等")
    }

    /** 类 8d（W175 复审 P2）：JSON 引号键形态（`{"api_key":"..."}`）同样必须命中。 */
    @Test
    fun jsonQuotedSecretFieldsAreRedacted() {
        val a = SecretRedactor.redact("""{"api_key":"AbCdEfGhIjKlMnOp"}""")
        assertFalse(a.contains("AbCdEfGhIjKlMnOp"))
        assertTrue(a.contains("***"))
        assertEquals(a, SecretRedactor.redact(a), "脱敏幂等")

        val b = SecretRedactor.redact("""{"Authorization":"Basic dXNlcjpwYXNz"}""")
        assertFalse(b.contains("dXNlcjpwYXNz"))
        assertTrue(b.contains("Basic ***"))

        val proxied = SecretRedactor.redact("Proxy-Authorization: Basic dXNlcjpwYXNz")
        assertFalse(proxied.contains("dXNlcjpwYXNz"))
        assertTrue(proxied.contains("Proxy-Authorization"))
        assertTrue(proxied.contains("Basic ***"))

        val ordinary = """{"other":"ordinaryValue123"}"""
        assertEquals(ordinary, SecretRedactor.redact(ordinary))
    }

    /** 类 9b：被限长切掉 END 的未闭合 PEM 也整段吃掉（截断威胁面）。 */
    @Test
    fun unterminatedPemPrivateKeyIsRedacted() {
        val head = "-----BEGIN RSA PRIVATE KEY-----\nMIIEow\nAAAA"
        val redacted = SecretRedactor.redact("k:\n$head\nTRAILER")
        assertFalse(redacted.contains("MIIEow"))
        assertFalse(redacted.contains("TRAILER"))
        assertTrue(redacted.contains("[REDACTED PRIVATE KEY]"))
        assertEquals(redacted, SecretRedactor.redact(redacted), "脱敏幂等")
    }

    /** 类 10：URL 查询参数，只替换值保留参数名。 */
    @Test
    fun urlQuerySecretKeepsParameterName() {
        val redacted = SecretRedactor.redactUrl("https://api.example.com/v1?api_key=SECRET123&model=gpt-4o")
        assertEquals("https://api.example.com/v1?api_key=***&model=gpt-4o", redacted)
    }

    /** 🔴 反向判据：正常的长 base64（图片 / 哈希）**不得**被打码。 */
    @Test
    fun ordinaryLongBase64IsNotRedacted() {
        val base64 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAE" +
            "hQGAhKmMIQAAAABJRU5ErkJggg=="
        assertEquals(base64, SecretRedactor.redact(base64))
        assertFalse(SecretRedactor.containsSecret(base64))
    }

    /** 脱敏必须幂等：日志管道可能重复过一遍。 */
    @Test
    fun redactionIsIdempotent() {
        val once = SecretRedactor.redact("Authorization: Bearer abcdefgh12345678")
        assertEquals(once, SecretRedactor.redact(once))
    }

    /** 敏感 header 名一律整值打码，不看值的形态（值可能没有可识别前缀）。 */
    @Test
    fun sensitiveHeaderNamesAreMaskedWholesale() {
        val headers = mapOf(
            "Authorization" to "opaque-value-without-prefix",
            "Content-Type" to "application/json",
        )
        val redacted = SecretRedactor.redactHeaders(headers)

        assertEquals(SecretRedactor.MASK, redacted["Authorization"])
        assertEquals("application/json", redacted["Content-Type"])
    }

    /** 空文本不命中（避免每条日志都走一遍正则替换）。 */
    @Test
    fun emptyTextIsNotTouched() {
        assertEquals("", SecretRedactor.redact(""))
        assertFalse(SecretRedactor.containsSecret(""))
    }

    /**
     * W180（P3-1）：旧替换分支对「以 *** 结尾」的值一律原样放行 ⇒ 真实前缀 + *** 形态
     * （如 `api_key=MyRealPassword123***`）整条明文上屏。现仅保留本脱敏器自身的幂等锚点
     * `sk-ant-***`（AUTH_FIELD 值类 ≥8 码元里唯一会被自身产物命中的锚点）；其余整条打码。
     */
    @Test
    fun trailingMaskDoesNotWhitelistRealPrefix() {
        assertEquals("api_key=***", SecretRedactor.redact("api_key=MyRealPassword123***"))
        assertEquals("X-Api-Key: ***", SecretRedactor.redact("X-Api-Key: mySecretValue123***"))
        assertFalse(SecretRedactor.redact("Authorization: opaqueRealSecret999***").contains("opaqueRealSecret999"))
        // 幂等锚点保留：sk-ant-*** 不被二次吞（前缀仍可辨认），且全链幂等。
        assertEquals("X-Api-Key: sk-ant-***", SecretRedactor.redact("X-Api-Key: sk-ant-***"))
        assertEquals("api_key=sk-ant-***", SecretRedactor.redact("api_key=sk-ant-***"))
        val once = SecretRedactor.redact("api_key=MyRealPassword123***")
        assertEquals(once, SecretRedactor.redact(once), "脱敏幂等")
    }
}
