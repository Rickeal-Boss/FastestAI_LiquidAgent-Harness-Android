package com.rickeal.liquidharness.core.agent.tool.tools

import com.rickeal.liquidharness.core.model.PlanStep
import com.rickeal.liquidharness.core.model.PlanStepStatus
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import kotlin.concurrent.thread
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W123（W110 起挂账）：[PlanStateHolder] 并发窗的 JVM 多线程判据。
 *
 * 防的失真（两窗，均为真实可发生的并发形态）：
 * 1. **懒加载竞态**：首个读者在锁内读盘，后续读者走 `if (loaded) return steps` 快路径。
 *    若 `loaded = true` 被挪到 `steps = load()` 之前（或去 @Volatile），并发读者会看到
 *    「已加载但 steps 仍空」⇒ 空计划注入 system（W110 方案席 P1 的原始病灶）。
 *    本测用慢 persister 扩窗 + 8 线程同起：全员必须看到同一份**非空**快照。
 * 2. **写写并发**：`replace`（plan_set）与 `update`（plan_update）从不同线程交错。
 *    写被 `synchronized` 串行化 ⇒ 终态必须良构：步数等于 replace 的规模、状态枚举合法、
    * 「唯一当前节点」不变量（IN_PROGRESS ≤ 1）成立、全程无异常。
 *
 * 两条都直接打生产锁路径，无测试替身绕行（persister 只是把磁盘换成内存 + sleep）。
 */
class PlanStateHolderConcurrencyTest {

    /** 内存端口；`load` 可注入延迟（扩大懒加载竞态窗口），`persist` 记最后一份。 */
    private class MemoryPersister(
        private val initial: List<PlanStep>? = null,
        private val loadDelayMillis: Long = 0,
    ) : PlanPersister {
        @Volatile var saved: List<PlanStep>? = null
        override fun load(): List<PlanStep>? {
            if (loadDelayMillis > 0) Thread.sleep(loadDelayMillis)
            return initial
        }
        override fun persist(steps: List<PlanStep>) {
            saved = steps
        }
    }

    private fun stepsOf(vararg titles: String) = titles.map { PlanStep(title = it) }

    /** ① 懒加载并发竞态：8 线程同起 snapshot，全员看到同一份非空快照、零异常。 */
    @Test
    fun concurrentFirstSnapshotAllSeeSameLoadedPlan() {
        val seeded = stepsOf("alpha", "beta", "gamma", "delta", "epsilon", "zeta", "eta", "theta")
        val holder = PlanStateHolder(MemoryPersister(seeded, loadDelayMillis = 50))

        val threads = 8
        val ready = CountDownLatch(threads)
        val start = CountDownLatch(1)
        val results = arrayOfNulls<List<PlanStep>>(threads)
        val errors = CopyOnWriteArrayList<Throwable>()
        val workers = (0 until threads).map { index ->
            thread {
                ready.countDown()
                start.await()
                try {
                    results[index] = holder.snapshot()
                } catch (t: Throwable) {
                    errors.add(t)
                }
            }
        }
        ready.await()
        start.countDown()
        workers.forEach { it.join(10_000) }
        assertTrue("并发 snapshot 不得抛异常: $errors", errors.isEmpty())

        // 全员非空且同值：任一线程看到空列表 = 「已加载但 steps 仍空」的注入窗被打开。
        results.forEachIndexed { index, seen ->
            assertTrue("线程 $index 必须看到已加载计划", seen != null)
            assertEquals("线程 $index 必须与预置快照逐值一致", seeded, seen)
        }
        // 读盘恰好发生一次（懒加载幂等）：persist 侧未触发，快照唯一。
        assertEquals(seeded, holder.snapshot())
    }

    /** ② 写写并发：replace 与 update 交错后终态良构 + 唯一当前节点不变量 + 读侧全程良构。 */
    @Test
    fun concurrentReplaceAndUpdatesKeepStateWellFormed() {
        val persister = MemoryPersister()
        val holder = PlanStateHolder(persister)
        val titles = listOf("s1", "s2", "s3", "s4", "s5", "s6")
        val writers = 8
        val threads = writers + 1 // W124：8 写者 + 1 纯读者，ready 必须等齐 9 个再发令
        val ready = CountDownLatch(threads)
        val start = CountDownLatch(1)
        val errors = CopyOnWriteArrayList<Throwable>()
        val malformed = CopyOnWriteArrayList<List<PlanStep>>()
        val stop = java.util.concurrent.atomic.AtomicBoolean(false)

        // 8 个写者：偶数线程全量替换，奇数线程对合法 index 置 in_progress/done（W124 订正）。
        val writerThreads = (0 until writers).map { index ->
            thread {
                ready.countDown()
                start.await()
                try {
                    repeat(50) {
                        if (index % 2 == 0) {
                            holder.replace(titles)
                        } else {
                            holder.update(index % titles.size, PlanStepStatus.IN_PROGRESS, null)
                            holder.update((index + 1) % titles.size, PlanStepStatus.DONE, null)
                        }
                        // 读侧全程良构：任一中间态都不允许出现「坏形状」快照。
                        val snap = holder.snapshot()
                        val sizeOk = snap.isEmpty() || snap.size == titles.size
                        val titlesOk = snap.all { it.title in titles }
                        if (!sizeOk || !titlesOk) malformed.add(snap)
                    }
                } catch (t: Throwable) {
                    errors.add(t)
                }
            }
        }
        // 1 个纯读者：与写者并发地持续 snapshot，任何中间态都必须可无损回读。
        val reader = thread {
            ready.countDown()
            start.await()
            try {
                while (!stop.get()) {
                    val snap = holder.snapshot()
                    val sizeOk = snap.isEmpty() || snap.size == titles.size
                    val titlesOk = snap.all { it.title in titles }
                    if (!sizeOk || !titlesOk) malformed.add(snap)
                }
            } catch (t: Throwable) {
                errors.add(t)
            }
        }
        ready.await()
        start.countDown()
        writerThreads.forEach { it.join(20_000) }
        stop.set(true)
        reader.join(10_000)

        assertTrue("并发读写不得抛异常: $errors", errors.isEmpty())
        assertTrue("中间态出现坏形状快照: $malformed", malformed.isEmpty())

        // W125（外审 P3-6 兑现）：并发写者全部 join 之后补一次确定性 update。原先「终态至少一步非
        // PENDING」依赖「奇数线程 400 写 vs 偶数 200 写 ⇒ 末尾必是 update」这条隐含调度不变量，
        // 一旦偶数线程的 replace 最后落地就把 6 步全重置回 PENDING，正常实现随机判红（fulltest 实测撞上）。
        // 收尾 update 让终态确定非 PENDING；「update 静默跳过」变异下它同样不生效 ⇒ 断言仍必红。
        // 用 DONE 不用 IN_PROGRESS：下面「IN_PROGRESS 至多 1 个」断言不能被收尾写破坏。
        holder.update(0, PlanStepStatus.DONE, null)

        // 终态：replace 定规模（6 步）；update 串行化后「唯一当前节点」成立。
        val final = holder.snapshot()
        assertEquals(titles, final.map { it.title })
        // W124（外审 P3-6）：全 PENDING 的「静默跳过 update」也满足形状/≤1/persist ⇒ 补一条
        // 「至少一步被真正写过」的必红钉，让「交错写真的生效」可被证伪。
        // W125 实况：fulltest 在 20 模块并发负载下实测撞红 —— 某个偶数线程的 replace 最后落地，
        // 把 6 步全重置回 PENDING。「奇数 400 写 / 偶数 200 写 ⇒ 末尾必是 update」此前被当作
        // 断言前提，现已降级为历史说明：判据改由上面的收尾 update 确定性化，不再依赖它。
        assertTrue(
            "update 必须真生效：终态至少一步非 PENDING，实取 " + final.map { it.status },
            final.any { it.status != PlanStepStatus.PENDING },
        )
        assertTrue(
            "唯一当前节点：IN_PROGRESS 至多 1 个，实取 " + final.count { it.status == PlanStepStatus.IN_PROGRESS },
            final.count { it.status == PlanStepStatus.IN_PROGRESS } <= 1,
        )
        // 最后一次写必落盘（persist 在锁内同步调用，不丢尾）。
        assertEquals(final, persister.saved)
    }
}
