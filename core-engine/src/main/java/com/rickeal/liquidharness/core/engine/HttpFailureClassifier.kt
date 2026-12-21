package com.rickeal.liquidharness.core.engine

import com.rickeal.liquidharness.core.engine.provider.looksLikeContextOverflowMessage
import com.rickeal.liquidharness.core.model.EngineErrorKind
import com.rickeal.liquidharness.core.model.GenerationEvent

/**
 * HTTP / 配置错误的分类器。
 *
 * W82 从 `RemoteLlmEngine` 外提：该文件当时 **499/500**（G10 单文件上限），这份分类逻辑
 * 与流处理无关、只依赖「状态码 + 错误正文 + 一个取窗口的回调」⇒ 纯函数外提，行为逐字不变。
 *
 * 分类决定「重试 / 改配置 / 压缩后重发 / 直接报错」。所有 message 都是英文常量，
 * 由 UI 层映射为本地化文案（守卫 N3 基线 0）。
 *
 * W48 判序范式：**HTTP status 是唯一权威**（429/401/403/408/5xx 不看正文措辞）；
 * 只有 400 走 message 词表兜底（[looksLikeContextOverflow]，词表冻结见
 * `OpenAiErrorFrame` W48 段）。每支携带 `http:*` 证据标签供真机诊断。
 */
internal object HttpFailureClassifier {

    /** 配置类失败（端点 URL 缺失 / 被拒）。无重试价值。 */
    fun configFailure(detail: String): GenerationEvent.Failed =
        GenerationEvent.Failed(EngineErrorKind.CONFIG, detail, false, evidenceTag = "engine:config")

    /**
     * HTTP 状态码 → 错误类。
     *
     * [contextLimitHint] 是从错误体解析「服务端真实窗口」的回调（由适配器提供）。
     * 传回调而不是适配器实例：本类不认识 `ProviderAdapter`，便于 JVM 单测直接喂。
     */
    fun classifyHttpFailure(
        status: Int,
        bodyText: String,
        contextLimitHint: (String) -> Int?,
    ): GenerationEvent.Failed = when {
        status == 401 || status == 403 ->
            GenerationEvent.Failed(
                EngineErrorKind.AUTH, "authentication failed (HTTP $status)", false, evidenceTag = "http:auth",
            )

        status == 429 ->
            GenerationEvent.Failed(
                EngineErrorKind.RATE_LIMIT, "rate limited (HTTP $status)", true, evidenceTag = "http:rate",
            )

        status == 408 ->
            GenerationEvent.Failed(
                EngineErrorKind.NETWORK, "request timeout (HTTP $status)", true, evidenceTag = "http:timeout",
            )

        status == 400 && looksLikeContextOverflow(bodyText) ->
            // 顺手把服务端回报的真实窗口带出去（W5-02 的学习式写回通道）。
            // 只有这一条分支解析：`contextLimitHint` 的匹配串本身就含 overflow 措辞，
            // 在别的分支上它必然返回 null —— 放在这里是为了让「为什么会有这个数」可读。
            GenerationEvent.Failed(
                EngineErrorKind.CONTEXT_OVERFLOW,
                "context window exceeded",
                false,
                contextLimitHint = contextLimitHint(bodyText),
                evidenceTag = "http:overflow",
            )

        status >= 500 ->
            GenerationEvent.Failed(
                EngineErrorKind.SERVER, "server error (HTTP $status)", true, evidenceTag = "http:server",
            )

        else ->
            GenerationEvent.Failed(
                EngineErrorKind.PROTOCOL, "request rejected (HTTP $status)", false, evidenceTag = "http:rejected",
            )
    }

    /**
     * 400 的文案是否指向「上下文超窗」。
     *
     * 只看关键词组合，不解析具体格式：三家的错误体格式完全不同，
     * 而且都可能在版本间改措辞。判错的代价是「该压缩时没压缩」（用户看到一次失败）
     * 或「不该压缩时压缩了」（prompt cache 失效，比前者的代价大）——
     * 所以要求「context/token」与「超限词」**同时**命中，宁可漏判。
     */
    private fun looksLikeContextOverflow(bodyText: String): Boolean {
        if (bodyText.isEmpty()) return false
        // 词表只定义一处（`provider/OpenAiErrorFrame.kt`）：HTTP 400 与「流内错误帧」是同一族
        // 文案的两条入口，各写一份必然漂移（W24-02）。
        return looksLikeContextOverflowMessage(bodyText.lowercase())
    }
}
