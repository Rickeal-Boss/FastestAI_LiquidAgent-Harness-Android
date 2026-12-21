package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.model.PlanStep
import com.rickeal.liquidharness.core.model.PlanStepStatus
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * W110 批1 的落盘判据（`PlanFileStore` 的磁盘行为）。
 *
 * holder 的状态机语义由 `core-agent` 的 `PlanPersistenceAndSectionTest` 覆盖；本组只钉
 * 「文件不存在 / 损坏 / 写入后读回 / 目录自动创建」四条边界的 fail-safe 行为。
 */
class PlanFileStoreTest {

    private fun tempFile(): File =
        File.createTempFile("plan-store-test", ".json").let { it.delete(); it }

    private fun step(title: String, status: PlanStepStatus = PlanStepStatus.PENDING) =
        PlanStep(title = title, status = status)

    @Test
    fun persistThenLoadRoundTrips() {
        val store = PlanFileStore(tempFile())
        val steps = listOf(step("alpha", PlanStepStatus.IN_PROGRESS), step("beta"))

        store.persist(steps)

        assertEquals(steps.map { it.title to it.status.wire }, store.load()?.map { it.title to it.status.wire })
    }

    @Test
    fun missingFileReturnsNull() {
        assertNull(PlanFileStore(tempFile()).load())
    }

    @Test
    fun corruptFileReturnsNullAndKeepsFile() {
        val file = tempFile()
        file.writeText("{not json")
        val store = PlanFileStore(file)

        assertNull(store.load())
        // 不覆盖损坏内容：保留现场供诊断（load 只读）。
        assertEquals("{not json", file.readText())
    }

    @Test
    fun persistCreatesParentDirectory() {
        val dir = File.createTempFile("plan-store-dir", "").let { it.delete(); it }
        val store = PlanFileStore(File(dir, "plan.json"))

        store.persist(listOf(step("x")))

        assertTrue(dir.isDirectory)
        assertEquals(listOf("x"), store.load()?.map { it.title })
    }

    @Test
    fun persistOverwritesPreviousSnapshot() {
        val store = PlanFileStore(tempFile())
        store.persist(listOf(step("old")))

        store.persist(listOf(step("new-one"), step("new-two")))

        assertEquals(listOf("new-one", "new-two"), store.load()?.map { it.title })
    }

    /**
     * persist 失败路径注入判据（W111，外审指「契约有文档、无测试」）：目标路径被目录占用时
     * tmp rename 与直写都会失败 ⇒ 按契约**静默吞掉**（不向工具调用传播异常），且原目录不被
     * 破坏。变异：把 catch 改成 rethrow ⇒ 本测试必红。
     * W112 增补（外审 P3④）：失败路径**不留 tmp 残留**——目标被占用时每次 persist 都会
     * 积一个 `.tmp.*`；断言目录内除被占用的目录外无任何 tmp 文件。变异：删 catch 内
     * `tmp?.delete()` ⇒ 本测试必红。
     */
    @Test
    fun persistFailureIntoOccupiedPathIsSilent() {
        val dir = File.createTempFile("plan-store-occupied", "").let { it.delete(); it }
        val occupied = File(dir, "plan.json")
        assertTrue(occupied.mkdirs(), "test premise: occupied path must be a directory")
        val store = PlanFileStore(occupied)

        store.persist(listOf(step("x")))

        assertTrue(occupied.isDirectory)
        assertNull(store.load())
        val leftovers = dir.listFiles { f -> f.name.startsWith("plan.json.tmp.") }
        assertTrue(leftovers != null && leftovers.isEmpty(),
            "expected no tmp residue, found: ${leftovers?.map { it.name }}")
    }
}
