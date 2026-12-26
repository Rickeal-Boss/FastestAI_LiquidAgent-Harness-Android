package com.rickeal.liquidharness.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.rickeal.liquidharness.core.agent.AgentRunner
import com.rickeal.liquidharness.core.model.RemoteEndpoint
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
     * 「端点与密钥均保留」。注入：密钥文件位置被非空目录占位 ⇒ readCiphertext 读失败抛
     * SECRET_WRITE_FAILED ⇒ delete 直接中止（清单原样、现场原样）。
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
            val placeholder = File(secretsDir, endpoint.id + ".bin")
            assertTrue(placeholder.mkdirs())
            File(placeholder, "keep").writeText("x")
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
}
