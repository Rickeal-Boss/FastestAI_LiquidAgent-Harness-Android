package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.model.RemoteEndpoint
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * runner 缓存的失效判据（W4-07）。
 *
 * 事故形态：缓存只按 endpointId 命中，而窗口档位是在**建 runner 时**读一次的 ——
 * 用户在设置页改档位后，不换端点不重启就永远不生效，且没有任何报错。
 *
 * 这里用 `RunnerCache<String>` 而不是真 [AppContainer]：`AppContainer` 需要 Android
 * `Context`，JVM 单测造不出来；而失效判据的全部逻辑都在缓存里，与实例类型无关。
 * 「policy 是 run 级快照」那一半由构造保证（重建不触碰旧实例），用引用同一性断言。
 */
class RunnerCacheTest {

    private val endpoint = RemoteEndpoint(id = "e1", name = "test", baseUrl = "https://api.example.com/v1")

    private fun key(window: Int, ep: RemoteEndpoint = endpoint) = RunnerKey(ep, window)

    /** 窗口档位变了 ⇒ 下一次取用重建（这正是 W4-07 缺的那条判据）。 */
    @Test
    fun windowChangeRebuildsOnNextCall() {
        val cache = RunnerCache<String>()
        val first = cache.getOrBuild(key(32_000)) { "runner-32000" }

        val second = cache.getOrBuild(key(64_000)) { "runner-64000" }

        assertEquals("runner-32000", first)
        assertEquals("runner-64000", second)
        assertTrue(first !== second)
    }

    /** 端点配置变了（同窗口）同样要重建：旧 runner 的引擎还指着旧 baseUrl / modelId。 */
    @Test
    fun endpointChangeRebuildsEvenWithSameWindow() {
        val cache = RunnerCache<String>()
        val first = cache.getOrBuild(key(32_000)) { "old-model" }

        val second = cache.getOrBuild(key(32_000, endpoint.copy(modelId = "new-model"))) { "new-model" }

        assertTrue(first !== second)
        assertEquals("new-model", second)
    }

    /** 配置没变 ⇒ 必须复用：`runMutex` 在实例里，每次 new 等于每次换一把锁。 */
    @Test
    fun unchangedConfigReusesTheSameInstance() {
        val cache = RunnerCache<String>()
        val first = cache.getOrBuild(key(32_000)) { "runner" }

        val again = cache.getOrBuild(key(32_000)) { "another-runner" }

        assertTrue(first === again)
        assertEquals(1, cache.size)
    }

    /**
     * 自动压缩开关变了 ⇒ 必须重建（W6 调试项）。
     *
     * 这是 W4-07 的**同型缺陷**：开关是「用户在设置页能改、改了必须生效」的 policy 字段，
     * 不进键就会让用户点了没反应 —— 而它比窗口档位更隐蔽：压缩是否发生本来就不上屏，
     * 用户只会看到「账单没变」或「模型怎么还在忘事」。
     *
     * 反向断言同样必要：开关没变时必须复用（否则每轮都换锁）。
     */
    @Test
    fun compressToggleRebuildsOnNextCall() {
        val cache = RunnerCache<String>()
        val on = cache.getOrBuild(RunnerKey(endpoint, 32_000, compressContext = true)) { "compress-on" }
        val off = cache.getOrBuild(RunnerKey(endpoint, 32_000, compressContext = false)) { "compress-off" }
        val offAgain = cache.getOrBuild(RunnerKey(endpoint, 32_000, compressContext = false)) { "unused" }

        assertTrue(on !== off)
        assertEquals("compress-off", off)
        assertTrue(off === offAgain)
    }

    /**
     * W224：剪贴板读取开关变了 ⇒ 必须重建。
     *
     * 与 [compressToggleRebuildsOnNextCall] 同型：开关是「用户在设置页能改、改了必须生效」
     * 的 policy 字段（`AgentPolicy.allowClipboardRead`），不进键 = 用户点了没反应。
     * 默认 false = fail-closed（与 policy 默认同源）。反向断言同样必要：
     * 开关没变时必须复用（否则每轮都换锁）。
     */
    @Test
    fun clipboardReadToggleRebuildsOnNextCall() {
        val cache = RunnerCache<String>()
        val denied = cache.getOrBuild(RunnerKey(endpoint, 32_000, allowClipboardRead = false)) { "clipboard-denied" }
        val allowed = cache.getOrBuild(RunnerKey(endpoint, 32_000, allowClipboardRead = true)) { "clipboard-allowed" }
        val allowedAgain = cache.getOrBuild(RunnerKey(endpoint, 32_000, allowClipboardRead = true)) { "unused" }

        assertTrue(denied !== allowed)
        assertEquals("clipboard-allowed", allowed)
        assertTrue(allowed === allowedAgain)
    }

    /**
     * 在途 run 不受影响：旧实例正忙时不换（换掉等于换掉 `runMutex`），
     * 跑完之后的下一次取用才换 —— 新配置不丢，只是晚一轮生效。
     */
    @Test
    fun inFlightRunKeepsTheOldInstanceUntilItFinishes() {
        val cache = RunnerCache<String>()
        val inFlight = cache.getOrBuild(key(32_000)) { "runner-32000" }

        val duringRun = cache.getOrBuild(key(64_000), keepWhile = { it == "runner-32000" }) { "runner-64000" }
        assertEquals("runner-32000", inFlight)
        assertEquals("runner-32000", duringRun)

        val afterRun = cache.getOrBuild(key(64_000)) { "runner-64000" }
        assertEquals("runner-64000", afterRun)
    }

    /** 显式失效（保存 / 删除端点）之后必然重建，哪怕配置一模一样。 */
    @Test
    fun explicitRemovalForcesRebuild() {
        val cache = RunnerCache<String>()
        cache.getOrBuild(key(32_000)) { "first" }

        cache.remove(endpoint.id)
        val rebuilt = cache.getOrBuild(key(32_000)) { "second" }

        assertEquals("second", rebuilt)
    }

    /**
     * W6 / P2：**保存端点时，在途 run 的实例不许被换掉**。
     *
     * ## 事故形态
     *
     * `AppContainer.saveEndpoint` 原先无条件 `runners.remove(id)`。remove 之后下一次
     * `getOrBuild` 必然重建实例，而重建会换掉 `runMutex` —— 旧实例正跑着一条 run 时，
     * 新实例的锁是空闲的 ⇒ 再发一次就是**两条并发 run** 写同一份历史
     * （`RunState` 明确「单协程访问、不加锁」）。
     *
     * 判据是引用同一性：忙 ⇒ 仍返回旧实例；跑完 ⇒ 下一次取用才换。
     */
    @Test
    fun savingAnEndpointWhileARunIsInFlightKeepsTheOldInstance() {
        val cache = RunnerCache<String>()
        val running = cache.getOrBuild(key(32_000)) { "running-runner" }

        val removed = cache.removeIfIdle(endpoint.id) { it == "running-runner" }
        // 保存后配置变了 ⇒ key 不等；`keepWhile` 与 `AppContainer.agentRunnerFor` 同一口径。
        val duringRun = cache.getOrBuild(
            key(32_000, endpoint.copy(modelId = "new-model")),
            keepWhile = { it == "running-runner" },
        ) { "new-runner" }

        assertEquals(false, removed, "busy instance must not be evicted")
        assertTrue(running === duringRun, "in-flight run must keep its own mutex")

        // 跑完之后：显式失效才真的生效（旧实例已空闲 ⇒ 立刻摘掉，下一次重建）。
        assertEquals(true, cache.removeIfIdle(endpoint.id) { false })
        assertEquals("rebuilt", cache.getOrBuild(key(32_000)) { "rebuilt" })
    }

    /**
     * W101/A4：**换沙箱必须换槽位**。
     *
     * 事故形态：槽位只按 endpointId 分，「新对话换 sid + 旧 run 还在跑」时命中旧实例，
     * `keepWhile = { isBusy }` 又把它保留 ⇒ 新会话首条消息被 runner 的 `tryLock` 拒成
     * `GateRejected(BUSY)`（用户看到「刚开的新对话发不出去」）。分槽后新沙箱有自己的锁。
     */
    @Test
    fun differentSandboxGetsItsOwnInstanceEvenWhenTheOldOneIsBusy() {
        val cache = RunnerCache<String>()
        val old = cache.getOrBuild(RunnerKey(endpoint, 32_000, sandboxId = "s1")) { "runner-s1" }

        val fresh = cache.getOrBuild(
            RunnerKey(endpoint, 32_000, sandboxId = "s2"),
            keepWhile = { it == "runner-s1" },
        ) { "runner-s2" }

        assertTrue(old !== fresh)
        assertEquals("runner-s2", fresh)
        assertEquals(2, cache.size)
    }

    /**
     * 槽位有界：超过上限只逐出**空闲**槽；在途实例既不被逐出，也不会被重建
     * （重建 = 换锁 = 并发窗口）。
     */
    @Test
    fun idleSlotsAreEvictedBeyondTheLimitButBusyOnesAreKept() {
        val cache = RunnerCache<String>(isBusy = { it == "busy-runner" })
        val busy = cache.getOrBuild(RunnerKey(endpoint, 32_000, sandboxId = "s-busy")) { "busy-runner" }
        for (i in 1..4) {
            cache.getOrBuild(RunnerKey(endpoint, 32_000, sandboxId = "s$i")) { "r$i" }
        }

        assertTrue(cache.size <= 4, "slot count must stay bounded")

        // 在途实例仍在缓存里：同一 (endpoint, sandbox) 再取必须拿到**同一个**引用。
        val again = cache.getOrBuild(
            RunnerKey(endpoint, 32_000, sandboxId = "s-busy"),
            keepWhile = { it == "busy-runner" },
        ) { "rebuilt-busy" }
        assertTrue(busy === again, "in-flight runner must not be evicted")
    }

    // =========================================================================
    // B9：并发构造判据。稳定性口径：latch 把并发点对齐，断言全部落在**最终状态**
    // （全员返回值的引用同一性 / 缓存条目数 / build 计数），不依赖线程先后时序。
    // =========================================================================

    /**
     * ① 同槽并发首建：所有调用方必须拿到**同一个**赢家实例（见 [RunnerCache] 类头
     * 「并发」：构造在锁外 ⇒ 并发首建可能多建，但只有一个赢家，全员一致）。
     *
     * 稳定性：8 个调用方在 latch 上对齐后同时放行，builder 内 sleep 150ms 把「快路径
     * 读空」窗口拉宽到全部调用方都已越过 ⇒ 谁先谁后不再影响断言（最终状态同一性）。
     * **如实登记**：KDoc 的「可能构造两次」只对两个调用方成立；N 方并发首建的上界是
     * N（每方至多 build 一次），对 8 方断「≤2」本质依赖时序 ⇒ 不作断言，只记 build 数。
     *
     * 变异必红：把 [RunnerCache.getOrBuild] compute 里的
     * `if (old != null && (old.key == key || keepWhile(old.value))) old else fresh`
     * 改成恒 `fresh` ⇒ 每个调用方都返回自己的 fresh ⇒ 全员同一性断言红。还原后绿。
     */
    @Test
    fun concurrentFirstBuildOnTheSameSlotAgreesOnASingleWinner() {
        val cache = RunnerCache<String>()
        val builds = AtomicInteger(0)
        val callers = 8
        val ready = CountDownLatch(callers)
        val start = CountDownLatch(1)
        val done = CountDownLatch(callers)
        val results = arrayOfNulls<String>(callers)
        repeat(callers) { i ->
            thread {
                ready.countDown()
                start.await()
                results[i] = cache.getOrBuild(key(32_000)) {
                    builds.incrementAndGet()
                    Thread.sleep(150)
                    "runner-" + builds.get()
                }
                done.countDown()
            }
        }
        assertTrue(ready.await(5, TimeUnit.SECONDS), "调用方线程必须全部就位")
        start.countDown()
        assertTrue(done.await(10, TimeUnit.SECONDS), "并发取用必须全部返回")
        val winner = checkNotNull(results[0]) { "每个调用方都必须拿到实例" }
        for (i in 1 until callers) {
            assertSame(winner, results[i], "全员必须拿到同一赢家实例（第 $i 位拿到 ${results[i]}）")
        }
        assertEquals(1, cache.size, "同槽并发首建后缓存里只能有一个条目")
    }

    /**
     * ② 忙槽（isBusy=true）在并发 evictIdle 下绝不被逐出。
     *
     * 形态：busy 槽 + 4 线程风暴式新建槽位（每次取用都触发一次 evictIdle，busy 槽始终是
     * 候选且 protect 从不指向它）；风暴**全部结束**后再单线程补一次新槽取用，确定性触发
     * 一趟覆盖全部条目的逐出扫描（含 busy 槽）；最后断言 busy 实例仍可原样取回（引用同一）。
     * 断言全部落在最终状态，不依赖时序。
     *
     * 变异必红：注释掉 [RunnerCache.evictIdle] 里的 `if (isBusy(entry.value)) continue`
     * ⇒ busy 槽被逐出 ⇒ 末次取回变成重建实例 ⇒ assertSame 红。还原后绿。
     */
    @Test
    fun aBusySlotIsNeverEvictedUnderConcurrentEvictionPressure() {
        val cache = RunnerCache<String>(isBusy = { it == "busy-runner" })
        val busy = cache.getOrBuild(RunnerKey(endpoint, 32_000, sandboxId = "s-busy")) { "busy-runner" }

        val stormThreads = 4
        val ready = CountDownLatch(stormThreads)
        val done = CountDownLatch(stormThreads)
        repeat(stormThreads) { t ->
            thread {
                ready.countDown()
                for (i in 0 until 8) {
                    cache.getOrBuild(RunnerKey(endpoint, 32_000, sandboxId = "w$t-$i")) { "w$t-$i" }
                }
                done.countDown()
            }
        }
        assertTrue(ready.await(5, TimeUnit.SECONDS), "风暴线程必须全部就位")
        assertTrue(done.await(10, TimeUnit.SECONDS), "风暴必须全部完成")
        // 风暴结束后单线程补一刀：条目数 5 > 4 ⇒ 逐出扫描必然跑且覆盖 busy 槽（确定性）。
        cache.getOrBuild(RunnerKey(endpoint, 32_000, sandboxId = "s-final")) { "final" }

        val again = cache.getOrBuild(
            RunnerKey(endpoint, 32_000, sandboxId = "s-busy"),
            keepWhile = { it == "busy-runner" },
        ) { "rebuilt-busy" }
        assertSame(busy, again, "忙槽在并发 evictIdle 下绝不能被逐出")
    }

    /**
     * ③ 不同槽并发首建互不阻塞、互不串号。
     *
     * 构造：两个槽的 builder **交叉等待**对方进入（A 等 B 的 latch、B 等 A 的 latch）——
     * 若构造被任何全局锁串行化，交叉等待必然有一边超时 ⇒ 判红；两边都进入后各拿各的
     * 标记（不得串号）；随后单线程重取必须命中同一实例。
     *
     * 稳定性：两线程先在 ready/start latch 上对齐（fulltest 全量并行时线程启动延迟可
     * 吃满 builder 互等窗口 ⇒ 必须「都已就位」再同时放行进 getOrBuild），builder 内
     * 互等超时放宽到 10s；断言全部落在最终状态。
     *
     * 变异必红：把 [RunnerCache.getOrBuild] 整体包进 `synchronized(this)`（构造进全局锁）
     * ⇒ A 的 builder 等不到 B 进入（10s 超时）⇒ sawB=false ⇒ 红。还原后绿。
     */
    @Test
    fun concurrentFirstBuildsOnDifferentSlotsNeitherBlockNorCrossContaminate() {
        val cache = RunnerCache<String>()
        val aInBuilder = CountDownLatch(1)
        val bInBuilder = CountDownLatch(1)
        val ready = CountDownLatch(2)
        val start = CountDownLatch(1)
        val done = CountDownLatch(2)
        var sawB = false
        var sawA = false
        var resultA: String? = null
        var resultB: String? = null
        thread {
            ready.countDown()
            start.await()
            resultA = cache.getOrBuild(RunnerKey(endpoint, 32_000, sandboxId = "s-a")) {
                aInBuilder.countDown()
                sawB = bInBuilder.await(10, TimeUnit.SECONDS)
                "runner-a"
            }
            done.countDown()
        }
        thread {
            ready.countDown()
            start.await()
            resultB = cache.getOrBuild(RunnerKey(endpoint, 32_000, sandboxId = "s-b")) {
                bInBuilder.countDown()
                sawA = aInBuilder.await(10, TimeUnit.SECONDS)
                "runner-b"
            }
            done.countDown()
        }
        assertTrue(ready.await(5, TimeUnit.SECONDS), "两个调用方线程必须全部就位")
        start.countDown()
        assertTrue(done.await(15, TimeUnit.SECONDS), "并发首建必须能完成")
        assertTrue(sawB, "A 的 builder 等待期间 B 必须也能进入 builder（不同槽互不阻塞）")
        assertTrue(sawA, "B 的 builder 等待期间 A 必须也能进入 builder（不同槽互不阻塞）")
        assertEquals("runner-a", resultA, "s-a 必须拿到自己的实例（不得串号）")
        assertEquals("runner-b", resultB, "s-b 必须拿到自己的实例（不得串号）")
        assertEquals(2, cache.size)
        assertSame(resultA, cache.getOrBuild(RunnerKey(endpoint, 32_000, sandboxId = "s-a")) { "dup-a" })
        assertSame(resultB, cache.getOrBuild(RunnerKey(endpoint, 32_000, sandboxId = "s-b")) { "dup-b" })
    }
}
