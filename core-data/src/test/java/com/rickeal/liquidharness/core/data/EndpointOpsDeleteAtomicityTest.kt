package com.rickeal.liquidharness.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.rickeal.liquidharness.core.agent.AgentRunner
import com.rickeal.liquidharness.core.agent.log.AgentLogStore
import com.rickeal.liquidharness.core.model.RemoteEndpoint
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * W183（P2-1）：端点删除的「先删密钥 + 清单写失败回写」原子性行为测。
 *
 * 外审口径：W182 把删除顺序改成「先删密钥、再删清单」后，「密钥已删 + 清单写失败」
 * 会把端点留成「有配置无密钥」，且密钥不可逆丢失、UI 却报「端点仍保留」。
 * 磁盘满在真机不可安全构造（W182 g5 声明），本测在 JVM 层用**真实文件系统**补上这一面：
 * 把 `endpoints.json` 换成同名目录 ⇒ 原子写的 rename 与退化正写双双失败 ⇒ persist 抛
 * [EndpointSaveError.SAVE_FAILED]，此时密文必须已被回写、仍能解密回原明文。
 * 另一条钉 unlink 失败：密钥文件位置被非空目录占位 ⇒ 必抛 SECRET_WRITE_FAILED 且清单原样。
 */
class EndpointOpsDeleteAtomicityTest {

    /** 内存版 DataStore（与 SettingsRepositoryPersistenceTest 同款手写 fake；本仓禁 mock 框架）。 */
    private class FakeDataStore : DataStore<Preferences> {
        private val state = MutableStateFlow(emptyPreferences())
        override val data: Flow<Preferences> = state
        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
            val next = transform(state.value)
            state.value = next
            return next
        }
    }

    /** XOR + 前置 IV 的假 cipher（与 EndpointSecretStoreTest 同构，JVM 无 Keystore）。 */
    private class XorCipher : SecretCipher {
        override fun encrypt(plaintext: String): ByteArray {
            val body = plaintext.toByteArray(Charsets.UTF_8)
            return ByteArray(12) + ByteArray(body.size) { i -> (body[i].toInt() xor 0x5A).toByte() }
        }

        override fun decrypt(payload: ByteArray): String {
            val body = ByteArray(payload.size - 12) { i -> (payload[i + 12].toInt() xor 0x5A).toByte() }
            return String(body, Charsets.UTF_8)
        }
    }

    @Test
    fun deleteRestoresSecretWhenListWriteFails() = runBlocking {
        val dir = Files.createTempDirectory("ep-ops-atomic").toFile()
        try {
            val endpoint = RemoteEndpoint(id = "ep-atomic")
            val store = EndpointStore(JsonFileStore(dir), seeds = listOf(endpoint))
            store.upsert(endpoint.copy(hasSecret = true))
            val secrets = EndpointSecretStore(File(dir, "secrets"), XorCipher())
            assertTrue(secrets.write(endpoint.id, "sk-keep-me"))
            // 清单写失败构造：endpoints.json 换成同名目录（rename 与退化正写都失败）。
            assertTrue(File(dir, EndpointStore.FILE_NAME).delete())
            assertTrue(File(dir, EndpointStore.FILE_NAME).mkdirs())
            val ops = EndpointOps(store, secrets, SettingsRepository(FakeDataStore()), RunnerCache<AgentRunner>())
            val err = runCatching { ops.delete(endpoint.id) }.exceptionOrNull()
            assertTrue("清单写失败必须抛（静默 = 删除假成功）", err is EndpointSaveException)
            assertEquals(EndpointSaveError.SAVE_FAILED, (err as EndpointSaveException).error)
            // 核心断言：密钥必须已被回写（W182 顺序下这里读不到 —— 密钥不可逆丢失）。
            assertEquals("清单写失败必须把密文回写原路径", "sk-keep-me", secrets.read(endpoint.id))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun deleteThrowsSecretWriteFailedWhenKeyFileUnlinkable() = runBlocking {
        val dir = Files.createTempDirectory("ep-ops-unlink").toFile()
        try {
            val endpoint = RemoteEndpoint(id = "ep-stuck")
            val store = EndpointStore(JsonFileStore(dir), seeds = listOf(endpoint))
            store.upsert(endpoint)
            val secretsDir = File(dir, "secrets")
            val secrets = EndpointSecretStore(secretsDir, XorCipher())
            // 密钥文件位置被非空目录占位 ⇒ unlink 失败 ⇒ 必抛 SECRET_WRITE_FAILED 且清单原样。
            val placeholder = File(secretsDir, endpoint.id + ".bin")
            assertTrue(placeholder.mkdirs())
            File(placeholder, "keep").writeText("x")
            val ops = EndpointOps(store, secrets, SettingsRepository(FakeDataStore()), RunnerCache<AgentRunner>())
            val err = runCatching { ops.delete(endpoint.id) }.exceptionOrNull()
            assertTrue("unlink 失败必须抛（静默 = 无主密钥残留）", err is EndpointSaveException)
            assertEquals(EndpointSaveError.SECRET_WRITE_FAILED, (err as EndpointSaveException).error)
            assertEquals("密钥删除失败时清单必须原样保留", 1, store.list().size)
        } finally {
            dir.deleteRecursively()
        }
    }

    /**
     * W185（外审 P2-1 残余）：**备份读失败必须中止删除**——读失败 ≠ 无文件，若按 null 继续
     * 删密钥，「读失败 + unlink 成功 + 清单写失败」会把密钥不可逆丢掉且 UI 宣称
     * 「端点与密钥均保留」。注入：密钥文件位置被**空目录**占位 ⇒ `exists()=true` 而
     * `readBytes()` 抛（读失败），且空目录 `File.delete()` 会成功。W186（外审 g7）改用空目录：
     * 旧非空目录构造下「吞掉读失败继续走」也会因 unlink 失败抛同一错误 ⇒ 分不清读失败中止
     * 与 unlink 失败；空目录下吞错就会 unlink 成功并删掉端点（实测必转红）。
     */
    @Test
    fun deleteAbortsWhenBackupReadFails() = runBlocking {
        val dir = Files.createTempDirectory("ep-ops-readfail").toFile()
        try {
            val endpoint = RemoteEndpoint(id = "ep-readfail")
            val store = EndpointStore(JsonFileStore(dir), seeds = listOf(endpoint))
            store.upsert(endpoint.copy(hasSecret = true))
            val secretsDir = File(dir, "secrets")
            val secrets = EndpointSecretStore(secretsDir, XorCipher())
            // 空目录占位（可被 delete 删掉）——读失败但 unlink 会成功，区分「读失败中止」与「unlink 失败」。
            val placeholder = File(secretsDir, endpoint.id + ".bin")
            assertTrue(placeholder.mkdirs())
            val ops = EndpointOps(store, secrets, SettingsRepository(FakeDataStore()), RunnerCache<AgentRunner>())
            val err = runCatching { ops.delete(endpoint.id) }.exceptionOrNull()
            assertTrue("备份读失败必须抛（折成 null = 继续删密钥）", err is EndpointSaveException)
            assertEquals(EndpointSaveError.SECRET_WRITE_FAILED, (err as EndpointSaveException).error)
            assertEquals("备份读失败时清单必须原样保留", 1, store.list().size)
            assertTrue("备份读失败时密钥现场必须原样保留", placeholder.exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    /**
     * W186（外审 P2-1）：`endpoints.remove` 取消窗口的回写必须先复核清单真值。
     * - 端点仍在清单（写未落盘）⇒ 回写密文（端点与密钥都在）；
     * - 端点已不在清单（rename 已落盘、withContext 收口才抛取消）⇒ 不回写，否则造出
     *   「endpoints.json 已删端点、secrets/<id>.bin 复活」的无主密钥；
     * - 无备份 ⇒ 无事发生。
     */
    @Test
    fun listCancelRestoresBackupOnlyWhileEndpointStillListed() = runBlocking {
        val dir = Files.createTempDirectory("ep-ops-cancel").toFile()
        try {
            val endpoint = RemoteEndpoint(id = "ep-cancel")
            val store = EndpointStore(JsonFileStore(dir), seeds = listOf(endpoint))
            store.upsert(endpoint)
            val secrets = EndpointSecretStore(File(dir, "secrets"), XorCipher())
            assertTrue(secrets.write(endpoint.id, "sk-cancel"))
            val backup = secrets.readCiphertext(endpoint.id)!!
            assertTrue(secrets.remove(endpoint.id))
            // A：清单仍含端点 ⇒ 取消窗口必须回写密文。
            assertTrue(restoreBackupOnListCancel(store, secrets, endpoint.id, backup))
            assertEquals("端点仍在清单时取消必须回写密钥", "sk-cancel", secrets.read(endpoint.id))
            // B：清单已删（rename 已落盘）⇒ 删除已完成，不得回写。
            store.remove(endpoint.id)
            assertTrue(secrets.remove(endpoint.id))
            assertTrue(restoreBackupOnListCancel(store, secrets, endpoint.id, backup))
            assertFalse("清单已删时不得回写密文（孤儿密钥）", secrets.hasFile(endpoint.id))
            // C：无备份 ⇒ 不触碰文件系统。
            assertTrue(restoreBackupOnListCancel(store, secrets, endpoint.id, null))
            assertFalse(secrets.hasFile(endpoint.id))
        } finally {
            dir.deleteRecursively()
        }
    }

    /** W186：取消窗口的回写助手必须在**已取消**协程中仍完成复核与回写（NonCancellable；普通 withContext 不执行块体）。 */
    @Test
    fun listCancelHelperCompletesUnderCancelledCoroutine() = runBlocking {
        val dir = Files.createTempDirectory("ep-ops-cancel2").toFile()
        try {
            val endpoint = RemoteEndpoint(id = "ep-cancel2")
            val store = EndpointStore(JsonFileStore(dir), seeds = listOf(endpoint))
            store.upsert(endpoint)
            val secrets = EndpointSecretStore(File(dir, "secrets"), XorCipher())
            assertTrue(secrets.write(endpoint.id, "sk-cancelled"))
            val backup = secrets.readCiphertext(endpoint.id)!!
            assertTrue(secrets.remove(endpoint.id))
            val job = launch {
                coroutineContext.cancel()
                // 已取消 Job：普通 withContext 会立即重抛取消，回写被静默跳过。
                assertTrue(restoreBackupOnListCancel(store, secrets, endpoint.id, backup))
            }
            job.join()
            assertEquals("已取消协程中取消窗口仍须完成密文回写", "sk-cancelled", secrets.read(endpoint.id))
        } finally {
            dir.deleteRecursively()
        }
    }

    /**
     * W187（外审 P3-1 / c2）：清单存在但**解析失败**时盘上真值不明——不得经 `EndpointStore.get`
     * 的 cache 回退把内存旧镜像当盘上真值：
     * - 形态 A：cache 为空（新 store 未读盘）⇒ 旧 `get()` 路径会误报「已删」跳过回写，密钥丢失；
     * - 形态 B：cache 仍含端点（取消窗口旧镜像）⇒ 旧路径靠旧镜像「碰巧仍在」且不落账。
     * 两种形态都必须按保守方向回写（宁可多留密文，不可丢密钥）并落可见 warn 账。
     */
    @Test
    fun listCancelUnknownListRestoresConservativelyAndLogs() = runBlocking {
        val dir = Files.createTempDirectory("ep-ops-unknown").toFile()
        try {
            val endpoint = RemoteEndpoint(id = "ep-unknown")
            val store = EndpointStore(JsonFileStore(dir), seeds = listOf(endpoint))
            store.upsert(endpoint)
            val secrets = EndpointSecretStore(File(dir, "secrets"), XorCipher())
            assertTrue(secrets.write(endpoint.id, "sk-unknown"))
            val backup = secrets.readCiphertext(endpoint.id)!!
            assertTrue(secrets.remove(endpoint.id))
            // 损坏清单：等价于 rename 已落盘后文件被并发改写 / 截断的现场。
            File(dir, EndpointStore.FILE_NAME).writeText("{not-a-json-array")
            // 形态 A：cache 为空的新 store（尚未读过盘）。
            AgentLogStore.clear()
            val fresh = EndpointStore(JsonFileStore(dir), seeds = emptyList())
            assertTrue("真值不明必须保守回写（旧 get() 按空 cache 误判已删会丢密钥）", restoreBackupOnListCancel(fresh, secrets, endpoint.id, backup))
            assertEquals("sk-unknown", secrets.read(endpoint.id))
            assertTrue(
                "真值不明必须落 warn 账（不得静默）",
                AgentLogStore.recent().any { it.message.contains("endpoint_list_truth_unknown_on_cancel") },
            )
            // 形态 B：cache 仍含端点的旧 store（取消窗口旧镜像）——同样必须按 UNKNOWN 落账。
            assertTrue(secrets.remove(endpoint.id))
            AgentLogStore.clear()
            assertTrue(restoreBackupOnListCancel(store, secrets, endpoint.id, backup))
            assertEquals("sk-unknown", secrets.read(endpoint.id))
            assertTrue(
                "损坏清单下即使旧 cache 含端点也必须落 UNKNOWN 账",
                AgentLogStore.recent().any { it.message.contains("endpoint_list_truth_unknown_on_cancel") },
            )
        } finally {
            dir.deleteRecursively()
        }
    }

    /**
     * W188（外审 P3-1 p3）：清单文件**缺失**（路 A）同样必须按 UNKNOWN 保守回写并落 warn 账。
     * 旧盘上只有一个「文件在但解析失败」的用例 ⇒ 缺失分支无判据承重（改成 ABSENT 全绿，取消窗口
     * 会跳过回写把密钥不可逆丢掉）。单次读盘后缺失与解析失败同落 UNKNOWN，且不得顺手补种清单。
     */
    @Test
    fun listCancelMissingListRestoresConservativelyAndLogs() = runBlocking {
        val dir = Files.createTempDirectory("ep-ops-nolist").toFile()
        try {
            val endpoint = RemoteEndpoint(id = "ep-nolist")
            val secrets = EndpointSecretStore(File(dir, "secrets"), XorCipher())
            assertTrue(secrets.write(endpoint.id, "sk-nolist"))
            val backup = secrets.readCiphertext(endpoint.id)!!
            assertTrue(secrets.remove(endpoint.id))
            assertFalse("构造现场不得有清单文件", File(dir, EndpointStore.FILE_NAME).exists())
            val store = EndpointStore(JsonFileStore(dir), seeds = emptyList())
            assertEquals("清单缺失必须报 UNKNOWN（真值不明）", DiskPresence.UNKNOWN, store.diskPresence(endpoint.id))
            AgentLogStore.clear()
            assertTrue("真值不明必须保守回写（按已删处置会丢密钥）", restoreBackupOnListCancel(store, secrets, endpoint.id, backup))
            assertEquals("清单缺失时取消窗口必须回写密钥", "sk-nolist", secrets.read(endpoint.id))
            assertTrue(
                "清单缺失真值不明必须落 warn 账",
                AgentLogStore.recent().any { it.message.contains("endpoint_list_truth_unknown_on_cancel") },
            )
            assertFalse("真值复核不得顺手补种清单文件", File(dir, EndpointStore.FILE_NAME).exists())
        } finally {
            dir.deleteRecursively()
        }
    }
}
