package com.rickeal.liquidharness.core.agent.tool.tools

import java.io.File
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** `speak` 的行为单测（用假引擎，不碰 Android TextToSpeech）。 */
class SpeakToolTest {

    private class FakeEngine(private val outcome: SpeakOutcome = SpeakOutcome.Ok) : SpeechEngine {
        var spoken: String? = null
        var shutdownCount = 0

        override fun speak(text: String): SpeakOutcome {
            spoken = text
            return outcome
        }

        override fun shutdown() {
            shutdownCount++
        }
    }

    /** W154-F2 形态钉的源码读取（候选含仓根与模块相对两种 cwd 口径）。 */
    private fun readEngineSource(): String {
        val candidates = listOf(
            "src/main/java/com/rickeal/liquidharness/core/agent/tool/tools/SpeakTool.kt",
            "core-agent/src/main/java/com/rickeal/liquidharness/core/agent/tool/tools/SpeakTool.kt",
        )
        val source = candidates.map { File(it) }.firstOrNull { it.isFile }?.readText()
        assertNotNull(source, "SpeakTool.kt 源码不可达（已试 $candidates）—— 本钉子不得静默跳过")
        return source!!
    }

    @Test
    fun speaksNormalizedText() = runBlocking {
        val engine = FakeEngine()
        val tool = speakToolForTest { engine }
        val result = tool.invoke("""{"text":"hello   world\n\nagain"}""")
        assertTrue(result.ok)
        assertEquals("hello world again", engine.spoken)
    }

    @Test
    fun emptyTextIsRejected() = runBlocking {
        val engine = FakeEngine()
        val tool = speakToolForTest { engine }
        val result = tool.invoke("""{"text":"   "}""")
        assertFalse(result.ok)
        assertEquals("text is required", result.errorMessage)
        assertEquals(null, engine.spoken)
    }

    @Test
    fun missingEngineReportsUnavailable() = runBlocking {
        val tool = speakToolForTest { null }
        val result = tool.invoke("""{"text":"hi"}""")
        assertFalse(result.ok)
        assertEquals("tts_unavailable", result.errorMessage)
    }

    @Test
    fun enqueueFailureKeepsRawCode() = runBlocking {
        val tool = speakToolForTest { FakeEngine(SpeakOutcome.EnqueueFailed(-2)) }
        val result = tool.invoke("""{"text":"hi"}""")
        assertFalse(result.ok)
        // 原始状态码必须带出来：真机上「语言包缺失」与「引擎拒绝」要能分开。
        assertEquals("tts_enqueue_failed(-2)", result.errorMessage)
    }

    @Test
    fun languageUnavailableIsReportedSeparately() = runBlocking {
        val tool = speakToolForTest { FakeEngine(SpeakOutcome.LanguageUnavailable(-2)) }
        val result = tool.invoke("""{"text":"hi"}""")
        assertFalse(result.ok)
        assertTrue(result.errorMessage.orEmpty().startsWith("tts_language_unavailable"))
    }

    @Test
    fun longTextIsCapped() {
        val capped = SpeakTool.normalize("a".repeat(SpeakTool.MAX_CHARS + 100))
        assertEquals(SpeakTool.MAX_CHARS, capped.length)
    }

    @Test
    fun whitespaceCollapseKeepsPunctuation() {
        assertEquals("one, two. three!", SpeakTool.normalize("  one,   two.\n three!  "))
    }

    @Test
    fun failureOutcomeShutsEngineDownImmediately() = runBlocking {
        val engine = FakeEngine(SpeakOutcome.EnqueueFailed(-2))
        val tool = speakToolForTest { engine }
        val result = tool.invoke("""{"text":"hi"}""")
        assertFalse(result.ok)
        // W154-F2：失败路径没有语音在播，invoke 必须立即回收引擎（此前 invoke 返回后
        // 无人调 shutdown ⇒ 每次朗读泄漏一个 TTS 绑定 + 一个 HandlerThread）。删 engine.shutdown() 必红。
        assertEquals(1, engine.shutdownCount)
    }

    @Test
    fun okOutcomeLeavesEngineToSelfRelease() = runBlocking {
        val engine = FakeEngine()
        val tool = speakToolForTest { engine }
        val result = tool.invoke("""{"text":"hi"}""")
        assertTrue(result.ok)
        // 成功路径**不得**立即 shutdown —— 会掐掉刚入队的话；回收由引擎「读完」回调自清
        // （AndroidSpeechEngine 的 UtteranceProgressListener）。立即 shutdown 必红（语音被截断）。
        assertEquals(0, engine.shutdownCount)
    }

    @Test
    fun androidEngineWiresUtteranceSelfReleaseAndThreadQuit() {
        // W154-F2 形态钉：AndroidSpeechEngine 必须注册 UtteranceProgressListener 读完自清；
        // shutdown 必须退 Looper 线程（此前只关 TTS，线程永远活着，泄漏按朗读次数累积）。
        val source = readEngineSource()
        assertTrue(
            source.contains("setOnUtteranceProgressListener"),
            "AndroidSpeechEngine 必须注册 UtteranceProgressListener（无 = 读完不回收必红）",
        )
        assertTrue(
            source.contains("releaseAfterSpeak()"),
            "完成回调必须走 releaseAfterSpeak 自清",
        )
        val shutdownIdx = source.indexOf("override fun shutdown()")
        assertTrue(shutdownIdx > 0, "shutdown 必须存在")
        val tail = source.substring(shutdownIdx)
        assertTrue(
            tail.contains("quitSafely"),
            "shutdown 必须退出 Looper 线程（只关 TTS = 线程泄漏必红）",
        )
        // 引擎实例必须仍按 invoke 新建（不退回「进程级长持」—— ColorOS 冻结会让绑定静默失效）。
        assertTrue(
            source.contains("constructor(context: ToolContext) : this({ AndroidSpeechEngine(context.appContext) })"),
            "引擎必须保持 per-invoke 新建（长持绑定会被 OEM 冻结牵连）",
        )
    }
}
