package com.rickeal.liquidharness.core.design

/** W166：折叠态思考预览字符上限（2 行 bodySmall 可见 ≈ ≤120 字符，取 160 留余量）。 */
internal const val THINKING_PREVIEW_MAX_CHARS = 160

/**
 * W166 纯函数：折叠态思考预览——只取前 [THINKING_PREVIEW_MAX_CHARS] 字符并把换行压成空格。
 * 旧实现 `thinking.replace('\n', ' ')` 每次流式 flush 都对整段（可达数 KB）做全量拷贝 + 让
 * 2 行 Text 的入参持续变化（无法跳过重组/重排）；截断后超长思考的预览串稳定 ⇒ 后续 flush 跳过。
 *
 * 独立文件：GlassSurface.kt 已贴单文件 600 行上限（G10「触顶只拆不拓」）。
 */
internal fun thinkingPreview(thinking: String): String = buildString {
    for (ch in thinking) {
        if (length >= THINKING_PREVIEW_MAX_CHARS) break
        append(if (ch == '\n') ' ' else ch)
    }
    if (lastOrNull()?.isHighSurrogate() == true) setLength(length - 1)
}
