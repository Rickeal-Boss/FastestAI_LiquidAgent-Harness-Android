package com.rickeal.liquidharness.ui

import java.io.File
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W193：恢复卡的三条 journal IO 硬约束（源码钉，同 `ChatStatusPriorityTest` 口径）。
 *
 * W194 归因订正（W193 外审 P2-1）：`FileRunJournalStore.readAll` 底层已自带 `withContext(IO)`，
 * 第 1 条是调用层显式 IO 边界对齐，不是修复主线程阻塞。
 * 1. 启动探测 `findUnsettled()` 调用层显式 `Dispatchers.IO`；
 * 2. 「继续」/「丢弃」写盘必须 `launch(Dispatchers.IO + NonCancellable)` ——
 *    `rememberCoroutineScope()` 会随离开组合取消：派发前取消 ⇒ 没落盘、恢复卡复弹；
 * 3. 不允许回退成 `onClick` 里直接调 `continueRun` / `discard`（主线程阻塞 IO）。
 */
class RecoveryIoDispatchTest {

    @Test
    fun recoveryJournalIoStaysOffMainAndNonCancellable() {
        val rel = "src/main/java/com/rickeal/liquidharness/ui/AppNavHost.kt"
        val source = listOf(File(rel), File("app-ui/$rel"))
            .firstOrNull { it.isFile }?.readText()
        assertNotNull("AppNavHost.kt 不可达（已试 $rel / app-ui/$rel）—— 本钉子不得静默跳过", source)
        val lines = source!!.lines()

        val findLine = lines.singleOrNull { it.contains("findUnsettled()") }
        assertNotNull("AppNavHost 必须有且仅有一处 findUnsettled() 调用", findLine)
        assertTrue(
            "恢复卡启动探测必须包 withContext(Dispatchers.IO)（主线程不得读盘解密）：$findLine",
            findLine!!.contains("kotlinx.coroutines.withContext(Dispatchers.IO)"),
        )

        val continueLine = lines.singleOrNull { it.contains("continueRun(") }
        assertNotNull("AppNavHost 必须有且仅有一处 continueRun 调用", continueLine)
        assertTrue(
            "「继续」必须 launch(Dispatchers.IO + NonCancellable)（防派发前取消导致没落盘、卡复弹）：$continueLine",
            continueLine!!.contains("recoveryScope.launch(Dispatchers.IO + kotlinx.coroutines.NonCancellable)"),
        )

        val discardLine = lines.singleOrNull { it.contains("runRecovery.discard()") }
        assertNotNull("AppNavHost 必须有且仅有一处 runRecovery.discard 调用", discardLine)
        assertTrue(
            "「丢弃」必须 launch(Dispatchers.IO + NonCancellable)：$discardLine",
            discardLine!!.contains("recoveryScope.launch(Dispatchers.IO + kotlinx.coroutines.NonCancellable)"),
        )
    }
}
