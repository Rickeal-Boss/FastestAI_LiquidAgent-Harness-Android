package com.rickeal.liquidharness.core.design

import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.Test

/**
 * W133 弹窗文字低对比度的**作用域敏感源码形态判据**（探路件 §七·1，v2 裁决版）。
 *
 * ## 判什么
 *
 * `LiquidDialog(` 调用的 content lambda（尾随或 `content = {` 命名参数）词法域内，
 * 不得出现 `<ident>.onGlass*` 引用解析到**域外**的裸
 * `val <ident> = LocalGlassColors.current`（无 `.asOverlayColors()`）——
 * 该写法捕获的是 provider 之外的浅色主题快照，深墨字压恒深面板
 * （W133 截图「标题清、正文糊」的根因）。就地 `LocalGlassColors.current.onGlass*`
 * 安全（读取发生在 provider 内），链回溯识别后豁免。
 *
 * ## 为什么必须是作用域敏感的（误伤面已逐文件验证）
 *
 * 「文件含 LiquidDialog( + 同文件有裸 val colors」会**误伤** ModelEndpointSheet
 * （裸 val 在独立子函数、content 域内无 colors. 引用）、Memory/Mcp/Skill
 * （引用在调用点之前或子函数）。本判据按括号配平定位 content 词法域，
 * 只认域内 `<ident>.onGlass*` 且 ident 解析到域外裸 val——
 * 探路件 §七表格 7 文件（9 调用点）逐一验证 0 误伤 / 0 漏报。
 *
 * ## 已登记的遗留违规（不判红）
 *
 * `SandboxFilesScreen.kt` 的 SandboxPreviewDialog（外层裸 val + content 域 3 处
 * 引用）——用户裁决「后面再修」（W133 v2），本判据登记为唯一合法违规。
 * **修复该文件时必须同步把 [expectedDeferredViolations] 改为 0**（销账动作）。
 *
 * ## 变异必红
 *
 * - 把 ChatParamsSheet 改回外层裸 val + content 引用 ⇒ [scanDialogContentDomains] RED；
 * - 删 LiquidDialog.kt:187 的 overlay provider 行 ⇒ [overlayProviderLineIsPresent] RED；
 * - 新文件出现同型违规且不在登记表 ⇒ RED。
 *
 * 判别力边界（如实声明）：文本形态抓不到「等价重排 / lambda 外中转变量」；
 * 语义面由对比度数值判据（[OverlayContrastMathTest]）+ code review + 真机兜底。
 */
class OverlayDialogCaptureTest {

    /** Gradle 单测工作目录 = 模块目录；IDE 里可能是仓库根 —— 两个候选都试。 */
    private fun readModuleSource(moduleDir: String, relative: String): String {
        val candidates = listOf(File("../$moduleDir/$relative"), File("$moduleDir/$relative"))
        val source = candidates.firstOrNull { it.isFile }?.readText()
        assertNotNull(
            source,
            "$moduleDir/$relative 源码不可达（已试 ${candidates.joinToString { it.path }}）——" +
                "本钉子必须能读到源码，不得静默跳过",
        )
        return source!!
    }

    // ---- Kotlin 源码轻量解析（注释剥离 / 括号配平）----

    /** 剥离行注释 / 块注释（保留字符串与换行，供后续括号配平与行号回溯）。 */
    private fun stripComments(src: String): String {
        val out = StringBuilder(src.length)
        var i = 0
        var state = 0 // 0 code / 1 line / 2 block / 3 str / 4 char
        while (i < src.length) {
            val c = src[i]
            val nxt = if (i + 1 < src.length) src[i + 1] else ' '
            when (state) {
                0 -> when {
                    c == '/' && nxt == '/' -> { state = 1; i += 2 }
                    c == '/' && nxt == '*' -> { state = 2; i += 2 }
                    c == '"' -> { state = 3; out.append(c); i += 1 }
                    c == '\'' -> { state = 4; out.append(c); i += 1 }
                    else -> { out.append(c); i += 1 }
                }
                1 -> if (c == '\n') { state = 0; out.append(c); i += 1 } else i += 1
                2 -> when {
                    c == '\n' -> { out.append(c); i += 1 }
                    c == '*' && nxt == '/' -> { state = 0; out.append(' '); i += 2 }
                    else -> i += 1
                }
                3 -> when {
                    c == '\\' -> { out.append(src, i, i + 2); i += 2 }
                    c == '"' -> { state = 0; out.append(c); i += 1 }
                    else -> { out.append(c); i += 1 }
                }
                else -> when {
                    c == '\\' -> { out.append(src, i, i + 2); i += 2 }
                    c == '\'' -> { state = 0; out.append(c); i += 1 }
                    else -> { out.append(c); i += 1 }
                }
            }
        }
        return out.toString()
    }

    /** 配平 `[`：返回匹配的闭括号下标（跳过字符串字面量）；找不到返回 -1。 */
    private fun matchBracket(src: String, openIdx: Char, closeIdx: Char, start: Int): Int {
        var depth = 0
        var state = 0 // 0 code / 1 str / 2 char
        var i = start
        while (i < src.length) {
            val c = src[i]
            when (state) {
                0 -> when {
                    c == '"' -> state = 1
                    c == '\'' -> state = 2
                    c == openIdx -> depth++
                    c == closeIdx -> { depth--; if (depth == 0) return i }
                }
                1 -> when {
                    c == '\\' -> i++
                    c == '"' -> state = 0
                }
                else -> when {
                    c == '\\' -> i++
                    c == '\'' -> state = 0
                }
            }
            i++
        }
        return -1
    }

    private data class Violation(val file: String, val ident: String, val chain: String)

    /**
     * 扫描单个文件：定位 `LiquidDialog(` 调用的 content 词法域，域内
     * `<ident>.onGlass*` 引用若解析到域外裸 `val <ident> = LocalGlassColors.current`
     * （无 `.asOverlayColors()`）⇒ 违规。同一 (file, ident) 多处引用按一处计。
     */
    private fun scanFile(fileName: String, src: String): Pair<Int, List<Violation>> {
        val code = stripComments(src)
        val callRegex = Regex("(?<![A-Za-z0-9_])LiquidDialog\\s*\\(")
        val refRegex = Regex("([A-Za-z_][A-Za-z0-9_]*)\\s*\\.\\s*onGlass[A-Za-z0-9_]*")
        val valRegex = Regex("val\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*=\\s*LocalGlassColors\\.current(?!\\.)")
        val violations = LinkedHashMap<String, Violation>()
        var calls = 0
        for (m in callRegex.findAll(code)) {
            val before = code.substring(0, m.range.first).trimEnd()
            if (before.endsWith("fun")) continue // 定义（core-design 已被扫描面排除，双保险）
            calls++
            val openParen = m.range.last
            val closeParen = matchBracket(src = code, openIdx = '(', closeIdx = ')', start = openParen)
            if (closeParen < 0) continue
            // content 域：优先尾随 lambda（闭括号后的 `{`），否则找命名参数 `content = {`
            var domainStart = -1
            var afterIdx = closeParen + 1
            while (afterIdx < code.length && code[afterIdx].isWhitespace()) afterIdx++
            if (afterIdx < code.length && code[afterIdx] == '{') {
                domainStart = afterIdx
            } else {
                val contentMatch = Regex("content\\s*=\\s*\\{").find(code.substring(openParen, closeParen))
                if (contentMatch != null) domainStart = openParen + contentMatch.range.last
            }
            if (domainStart < 0) continue
            val domainEnd = matchBracket(src = code, openIdx = '{', closeIdx = '}', start = domainStart)
            if (domainEnd < 0) continue
            val domain = code.substring(domainStart + 1, domainEnd)
            val outside = code.substring(0, domainStart) + code.substring(domainEnd + 1)
            for (rm in refRegex.findAll(domain)) {
                if ("LocalGlassColors" in rm.value) continue // 就地 current 读，安全
                val ident = rm.groupValues[1]
                val key = "$fileName:$ident"
                if (violations.containsKey(key)) continue
                valRegex.findAll(outside).firstOrNull { it.groupValues[1] == ident }?.let {
                    violations[key] = Violation(fileName, ident, rm.value.trim())
                }
            }
        }
        return calls to violations.values.toList()
    }

    /** 扫描面 = 全部可能调用 LiquidDialog 的 feature/overlay/app 模块（core-design 是定义方，排除）。
     *  W203 拆分：MCP/记忆三屏迁 :core-settings-extras，扫描面随之加入（包路径不变模块根变）。 */
    private val scannedModules = listOf(
        "feature-chat", "feature-settings", "core-settings-extras", "feature-skills", "feature-tools", "core-overlay", "app",
    )

    /** 已登记遗留违规（用户裁决「后面再修」）：file → 期望违规 ident 集合。修复时同步改这里。 */
    private val expectedDeferredViolations: Map<String, Set<String>> = mapOf(
        "SandboxFilesScreen.kt" to setOf("colors"),
    )

    // ---- 判据本体 ----

    @Test
    fun scanDialogContentDomains() {
        var totalCalls = 0
        val violations = mutableListOf<Violation>()
        for (mod in scannedModules) {
            val root = File("../$mod/src/main")
            val candidates = if (root.isDirectory) root else File("$mod/src/main")
            assertTrue(candidates.isDirectory, "$mod/src/main 扫描面不可达——判据不得静默空扫")
            candidates.walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .forEach { f ->
                    val src = f.readText()
                    if ("LiquidDialog(" in src) {
                        val (calls, v) = scanFile(f.name, src)
                        totalCalls += calls
                        violations += v
                    }
                }
        }
        // 空命中语义：扫描到的调用点数须 > 0（防扫描面失明，同 G9 教训）。
        assertTrue(
            totalCalls >= 9,
            "LiquidDialog 调用点扫描数 $totalCalls < 9——扫描面失明（应有 9 处 / 7 文件）",
        )
        // 新违规（不在登记表）= 红；登记表内的遗留违规按 file+ident 精确对账。
        val byFile = violations.groupBy { it.file }
        val unexpected = byFile.keys - expectedDeferredViolations.keys
        assertTrue(
            unexpected.isEmpty(),
            "content 域捕获外层裸 val 的新违规：$unexpected——" +
                "修复写法 = 删外层 val、content 内就地读 LocalGlassColors.current.onGlass*" +
                "（见 ChatParamsSheet 范式）",
        )
        for ((file, idents) in expectedDeferredViolations) {
            assertEquals(
                idents,
                byFile[file]?.map { it.ident }?.toSet() ?: emptySet(),
                "$file 的遗留违规对账不符——修复该文件时必须同步更新 expectedDeferredViolations（销账）",
            )
        }
    }

    @Test
    fun chatParamsSheetFixIsInPlace() {
        // 正控：W133 修复后的 ChatParamsSheet——外层裸 val 已删，content 内 4 处就地读。
        val src = readModuleSource(
            "feature-chat",
            "src/main/java/com/rickeal/liquidharness/feature/chat/ChatParamsSheet.kt",
        )
        assertTrue(
            !Regex("val\\s+colors\\s*=\\s*LocalGlassColors\\.current").containsMatchIn(src),
            "ChatParamsSheet 不得恢复外层 val colors = LocalGlassColors.current 捕获（W133 根因）",
        )
        assertEquals(
            4,
            src.split("LocalGlassColors.current.onGlassMuted").size - 1,
            "ChatParamsSheet content 内 4 处文字必须就地读 LocalGlassColors.current.onGlassMuted" +
                "（provider 内取白族 onOverlayMuted）",
        )
    }

    @Test
    fun overlayProviderLineIsPresent() {
        // 契约：LiquidDialog 的 overlay provider 是「就地 current 读」成立的前提——
        // 删该行 = 全部 content 内 current 读退化回主窗口配色 ⇒ 必红。
        val src = readModuleSource(
            "core-design",
            "src/main/java/com/rickeal/liquidharness/core/design/LiquidDialog.kt",
        )
        assertTrue(
            "LocalGlassColors provides" in src && "asOverlayColors()" in src,
            "LiquidDialog 必须保留 LocalGlassColors provides asOverlayColors() overlay provider" +
                "（就地 current 读的安全前提；删 ⇒ 判据红）",
        )
    }
}
