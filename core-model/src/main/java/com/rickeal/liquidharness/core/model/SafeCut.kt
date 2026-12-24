package com.rickeal.liquidharness.core.model

/**
 * 按 UTF-16 码元上限截断且不切断代理对：切点落在高代理时退一格。
 * W175 从 core-agent 下沉到 core-model，供各模块共用一套截断口径（禁止各写一份）。
 */
fun safeCutChars(text: String, maxChars: Int): String {
    val cut = text.substring(0, maxChars.coerceIn(0, text.length))
    return if (cut.lastOrNull()?.isHighSurrogate() == true) cut.dropLast(1) else cut
}
