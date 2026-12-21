package com.rickeal.liquidharness.core.data

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.builtins.serializer
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * W153（P3-1）：[JsonFileStore.write] 原子写残片清理判据。
 *
 * 背景：W152 给 `write` 加了 `finally` 清 `.tmp` 残片，但 core-data 137 条测试无一覆盖 ——
 * 现场变异「整块删掉 finally」曾全绿。本文件补两条真实文件 IO 判据：
 * 成功路径无残片；异常路径（目标被同名目录占位 ⇒ rename 失败 + 退化正写抛异常）返回 false
 * 且 finally 必须清掉 tmp。删 finally 清理 ⇒ 第二条必红。
 */
class JsonFileStoreWriteTest {

    private fun newDir(): File = Files.createTempDirectory("json-file-store").toFile()

    @Test
    fun writeRoundTripsAndLeavesNoTempResidue() = runBlocking {
        val dir = newDir()
        try {
            val store = JsonFileStore(dir)
            assertTrue(store.write("demo.json", String.serializer(), "value-1"))
            assertEquals("\"value-1\"", File(dir, "demo.json").readText())
            val leftovers = dir.listFiles { f -> f.name.contains(".tmp.") }.orEmpty()
            assertTrue(leftovers.isEmpty(), "成功写入不得留 tmp 残片：" + leftovers.joinToString { it.name })
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun writeFailureCleansTempResidueWhenTargetBlocked() = runBlocking {
        val dir = newDir()
        try {
            val store = JsonFileStore(dir)
            assertTrue(File(dir, "blocked.json").mkdirs(), "同名目录占位预处理（目标不可写）")
            assertFalse(store.write("blocked.json", String.serializer(), "value-2"), "目标不可写必须返回 false")
            val leftovers = dir.listFiles { f -> f.name.startsWith("blocked.json.tmp.") }.orEmpty()
            assertTrue(
                leftovers.isEmpty(),
                "异常路径 finally 必须清 tmp 残片（整块删 finally 本测试必红）：" + leftovers.joinToString { it.name },
            )
        } finally {
            dir.deleteRecursively()
        }
    }
}
