package com.rickeal.liquidharness.core.data

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * [EndpointSecretStore] 的 JVM 单测。
 *
 * 用假 cipher（XOR + 前置 IV）而不是 [AndroidKeyStoreCipher]：真 Keystore 需要
 * Android 守护进程，在 JVM 单测里只会得到 `KeyStoreException`。
 * 这里要验的是**存储层的契约**（往返 / 路径逃逸 / 失败返回 false /
 * `hasFile` 与 `hasUsable` 的语义差），不是加密强度。
 *
 * ## 为什么 `hasFile` 与 `hasUsable` 必须各测一条
 *
 * 两者在**正常机型**上永远同真同假 —— 只测正常路径等于没测出差。差异只在
 * 「密文在、密钥不在」（换机 / 恢复备份 / 用户清除凭据）时出现：
 * `hasFile=true` + `hasUsable=false`。这条组合是 R11 的判据，也是
 * `AppContainer.saveEndpoint` 抛 `SECRET_WRITE_FAILED` 的触发条件。
 */
class EndpointSecretStoreTest {

    /**
     * W196（F-A4）：保存链在落盘前 trim 密钥（源码钉）。粘贴带尾随空白的 key 此前原样加密落盘，
     * 适配器发 `Bearer <key>␠` ⇒ 必 401，密码框里还看不见。Keystore 依赖 Android，JVM 只能钉接线。
     * 必红变异：`apiKey.trim()` 改回 `apiKey` ⇒ 本用例红。
     */
    @Test
    fun endpointOpsTrimsApiKeyBeforePersisting() {
        val source = listOf(
            File("EndpointOps.kt"),
            File("src/main/java/com/rickeal/liquidharness/core/data/EndpointOps.kt"),
            File("core-data/src/main/java/com/rickeal/liquidharness/core/data/EndpointOps.kt"),
        ).firstOrNull { it.isFile }?.readText() ?: fail("EndpointOps.kt 不可达（源码钉不得静默跳过）")
        assertTrue(source.contains("secrets.write(normalized.id, apiKey.trim())"), "落盘前必须 trim")
    }

    /**
     * IV 长度与真实现保持一致（12 字节），让「前置 IV」的偏移逻辑同构。
     *
     * [failOnDecrypt] 模拟**换机 / 恢复备份**后 `AndroidKeyStoreCipher` 的必然结局：
     * 文件还在（备份通道把密文搬过去了），但新机的 Keystore 里没有那把密钥，
     * `doFinal` 抛 `AEADBadTagException`。这是 `hasUsable` 存在的唯一理由。
     */
    private class FakeCipher(
        private val failOnEncrypt: Boolean = false,
        private val failOnDecrypt: Boolean = false,
    ) : SecretCipher {

        override fun encrypt(plaintext: String): ByteArray {
            if (failOnEncrypt) throw IllegalStateException("keystore unavailable")
            val body = plaintext.toByteArray(Charsets.UTF_8)
            val masked = ByteArray(body.size) { i -> (body[i].toInt() xor 0x5A).toByte() }
            return ByteArray(IV_LENGTH_BYTES) + masked
        }

        override fun decrypt(payload: ByteArray): String {
            if (failOnDecrypt) throw IllegalStateException("AEADBadTagException: key not found in this keystore")
            require(payload.size > IV_LENGTH_BYTES) { "payload too short" }
            val body = ByteArray(payload.size - IV_LENGTH_BYTES) { i ->
                (payload[i + IV_LENGTH_BYTES].toInt() xor 0x5A).toByte()
            }
            return String(body, Charsets.UTF_8)
        }

        companion object {
            const val IV_LENGTH_BYTES = 12
        }
    }

    private fun newDir(): File = Files.createTempDirectory("endpoint-secrets").toFile()

    /** 往返：写入 → 读回明文 → hasFile/hasUsable → 删除后读不到。 */
    @Test
    fun roundTripAndRemove() {
        val dir = newDir()
        try {
            val store = EndpointSecretStore(dir, FakeCipher())
            assertTrue(store.write("seed-openai", "sk-test-123"))
            assertEquals("sk-test-123", store.read("seed-openai"))
            assertTrue(store.hasFile("seed-openai"))

            assertTrue(store.remove("seed-openai"))
            assertNull(store.read("seed-openai"))
            assertFalse(store.hasFile("seed-openai"))
            assertFalse(store.hasUsable("seed-openai"))
        } finally {
            dir.deleteRecursively()
        }
    }

    /**
     * 正常路径：密文可解 ⇒ `hasFile` 与 `hasUsable` **都为 true**。
     *
     * 这条看着平凡，但它钉住了 `hasUsable` 不会把「能解开的正常密钥」误判成不可用 ——
     * 否则 `saveEndpoint` 会对每一次正常保存都抛 `SECRET_WRITE_FAILED`。
     */
    @Test
    fun usableSecretReportsBothFlagsTrue() {
        val dir = newDir()
        try {
            val store = EndpointSecretStore(dir, FakeCipher())
            assertTrue(store.write("ep-usable", "sk-live"))
            assertTrue(store.hasFile("ep-usable"))
            assertTrue(store.hasUsable("ep-usable"))
        } finally {
            dir.deleteRecursively()
        }
    }

    /**
     * 🔴 换机路径：**密文在、密钥不在** ⇒ `hasFile=true` 但 `hasUsable=false`。
     *
     * 用「解密必失败」的 cipher 模拟新机 Keystore 里没有旧密钥（GCM 下就是
     * `AEADBadTagException`）。这条断言就是外审 §四.1「`has()` 说谎」的判据：
     * 只要 `hasUsable` 退化成「只判文件存在」，本用例立刻红。
     */
    @Test
    fun undecryptableCiphertextIsFileButNotUsable() {
        val dir = newDir()
        try {
            val store = EndpointSecretStore(dir, FakeCipher(failOnDecrypt = true))
            assertTrue(store.write("ep-migrated", "sk-old"))
            assertTrue(store.hasFile("ep-migrated"))
            assertFalse(store.hasUsable("ep-migrated"))
        } finally {
            dir.deleteRecursively()
        }
    }

    /**
     * W151 原子写钉：覆盖写后新值完整可读，且**不留 `.tmp` 残片**。
     *
     * 撕裂写本身在 JVM 单测里不可模拟（进程被杀没有注入点），本用例钉的是机制正确性：
     * rename 成功（Linux/CI）与 Windows 退化正写两条路径都必须收敛到「目标文件 = 新值、
     * 目录里没有 tmp 残片」—— 忘写 `tmp.delete()` 或 rename 失败不兜底时必红。
     */
    @Test
    fun atomicWriteOverwritesCleanlyWithoutTempResidue() {
        val dir = newDir()
        try {
            val store = EndpointSecretStore(dir, FakeCipher())
            assertTrue(store.write("ep-atomic", "sk-first"))
            assertTrue(store.write("ep-atomic", "sk-second"))
            assertEquals("sk-second", store.read("ep-atomic"))
            val leftovers = dir.listFiles { f -> f.name.startsWith("ep-atomic.bin.tmp.") }.orEmpty()
            assertTrue(leftovers.isEmpty(), "tmp leftovers: " + leftovers.joinToString(separator=",") { it.name })
        } finally {
            dir.deleteRecursively()
        }
    }

    /** 空白密钥等价于删除（避免留一份解不开的空密文）。 */
    @Test
    fun blankSecretDeletesInsteadOfWriting() {
        val dir = newDir()
        try {
            val store = EndpointSecretStore(dir, FakeCipher())
            assertTrue(store.write("ep-1", "sk-1"))
            assertTrue(store.write("ep-1", "   "))
            assertFalse(store.hasFile("ep-1"))
        } finally {
            dir.deleteRecursively()
        }
    }

    /** 路径逃逸 id 必须被拒（`../` 会写到 secrets 目录之外）。 */
    @Test
    fun pathTraversalIdIsRejected() {
        val dir = newDir()
        try {
            val store = EndpointSecretStore(dir, FakeCipher())
            try {
                store.write("../escaped", "sk-1")
                fail("expected IllegalArgumentException for path traversal id")
            } catch (e: IllegalArgumentException) {
                assertEquals(true, e.message?.contains("invalid endpoint id") == true)
            }
            assertNull(store.read("../escaped"))
            assertFalse(store.hasFile("../escaped"))
        } finally {
            dir.deleteRecursively()
        }
    }

    /** 绝对路径 / 带分隔符的 id 同样被拒（`File(dir, id)` 会直接忽略 dir）。 */
    @Test
    fun absolutePathIdIsRejected() {
        val dir = newDir()
        try {
            val store = EndpointSecretStore(dir, FakeCipher())
            for (id in listOf("/tmp/evil", "C:\\evil", "a/b", "..", "")) {
                try {
                    store.write(id, "sk-1")
                    fail("expected IllegalArgumentException for id=$id")
                } catch (e: IllegalArgumentException) {
                    assertTrue(e.message?.contains("invalid endpoint id") == true)
                }
            }
        } finally {
            dir.deleteRecursively()
        }
    }

    /** 加密/落盘失败必须返回 false（调用方据此抛错，不许静默）。 */
    @Test
    fun writeFailureReturnsFalse() {
        val dir = newDir()
        try {
            val store = EndpointSecretStore(dir, FakeCipher(failOnEncrypt = true))
            assertFalse(store.write("ep-1", "sk-1"))
            assertFalse(store.hasFile("ep-1"))
        } finally {
            dir.deleteRecursively()
        }
    }

    /** 密文损坏（换机 / 密钥被清）读回 null，不抛异常。 */
    @Test
    fun corruptPayloadReadsAsNull() {
        val dir = newDir()
        try {
            val store = EndpointSecretStore(dir, FakeCipher())
            assertTrue(store.write("ep-1", "sk-1"))
            File(dir, "ep-1.bin").writeBytes(byteArrayOf(1, 2, 3))
            assertNull(store.read("ep-1"))
        } finally {
            dir.deleteRecursively()
        }
    }

    /**
     * W152（P3-2）：rename 失败退化正写分支 —— 原测试只跑 rename 成功路径（Linux/JVM），
     * 删掉 fallback 或 tmp 清理变异全绿。注入 rename=false 直测：目标 = 新值且无 tmp 残片。
     */
    @Test
    fun commitTempDegradesToDirectWriteWhenRenameFails() {
        val dir = newDir()
        try {
            val tmp = File(dir, "ep.bin.tmp.1").apply { writeBytes(byteArrayOf(1, 2, 3)) }
            val target = File(dir, "ep.bin")
            commitSecretTemp(tmp, target, byteArrayOf(1, 2, 3)) { _, _ -> false }
            assertTrue(target.readBytes().contentEquals(byteArrayOf(1, 2, 3)), "退化正写必须把内容写到目标")
            assertFalse(tmp.exists(), "退化分支必须删 tmp 残片（删 tmp.delete 必红）")
        } finally {
            dir.deleteRecursively()
        }
    }

    /** W152（P3-2）：rename 成功分支也必须无 tmp 残片（走真实 renameTo）。 */
    @Test
    fun commitTempRenameSuccessLeavesNoTemp() {
        val dir = newDir()
        try {
            val tmp = File(dir, "ep2.bin.tmp.1").apply { writeBytes(byteArrayOf(4, 5, 6)) }
            val target = File(dir, "ep2.bin")
            commitSecretTemp(tmp, target, byteArrayOf(4, 5, 6)) { a, b -> a.renameTo(b) }
            assertTrue(target.readBytes().contentEquals(byteArrayOf(4, 5, 6)), "rename 成功目标必须是新内容")
            assertFalse(tmp.exists(), "rename 成功后 tmp 不得残留")
        } finally {
            dir.deleteRecursively()
        }
    }

    /** W152（P3-2）：写入异常（目标被同名目录占位 ⇒ 退化正写抛异常）必须返回 false 且 finally 清 tmp。 */
    @Test
    fun writeFailureCleansTempOnException() {
        val dir = newDir()
        try {
            val store = EndpointSecretStore(dir, FakeCipher())
            assertTrue(File(dir, "ep-blocked.bin").mkdirs(), "同名目录占位预处理")
            assertFalse(store.write("ep-blocked", "sk-1"), "目标不可写必须返回 false")
            val leftovers = dir.listFiles { f -> f.name.startsWith("ep-blocked.bin.tmp.") }.orEmpty()
            assertTrue(leftovers.isEmpty(), "异常路径必须清 tmp 残片：" + leftovers.joinToString { it.name })
        } finally {
            dir.deleteRecursively()
        }
    }

    /** W182：非法 id 不可寻址任何密钥文件 ⇒ remove 视为已清空；真实 unlink 失败必须返回 false（供 EndpointOps 阻断删除）。 */
    @Test
    fun removeReportsRealUnlinkFailureAndNoOpsMalformedId() {
        val dir = newDir()
        try {
            val store = EndpointSecretStore(dir, FakeCipher())
            assertTrue(store.remove("../../escape"), "非法 id 无密钥文件可删，不应阻断端点删除")
            val placeholder = File(dir, "ep-blocked.bin")
            assertTrue(placeholder.mkdirs())
            File(placeholder, "keep").writeText("x")
            assertFalse(store.remove("ep-blocked"), "非空目录占位 ⇒ file.delete() 失败，必须返回 false")
            assertTrue(placeholder.exists(), "删除失败不得删掉现场")
        } finally {
            dir.deleteRecursively()
        }
    }

    /** W183（P2-1）：备份/回写往返 —— readCiphertext 读原始密文，restoreCiphertext 原样放回且可再解密。 */
    @Test
    fun ciphertextBackupRestoreRoundTrip() {
        val dir = newDir()
        try {
            val store = EndpointSecretStore(dir, FakeCipher())
            assertTrue(store.write("ep-bak", "sk-restore-me"))
            val backup = store.readCiphertext("ep-bak")
            assertTrue(backup != null && backup.isNotEmpty(), "有密钥文件时备份必须非空")
            assertTrue(store.remove("ep-bak"))
            assertNull(store.read("ep-bak"))
            assertTrue(store.restoreCiphertext("ep-bak", backup!!), "回写必须成功")
            assertEquals("sk-restore-me", store.read("ep-bak"), "回写后必须能解密回原明文")
            // 无密钥 / 非法 id：备份 null、回写 false（不触碰文件系统）
            assertNull(store.readCiphertext("ep-missing"))
            assertFalse(store.restoreCiphertext("../../escape", byteArrayOf(1)))
        } finally {
            dir.deleteRecursively()
        }
    }

    /** W183：回写目标被同名目录占位 ⇒ 必须返回 false（供 EndpointOps 升级为 SECRET_RESTORE_FAILED）且清 tmp。 */
    @Test
    fun restoreFailureReturnsFalseAndCleansTemp() {
        val dir = newDir()
        try {
            val store = EndpointSecretStore(dir, FakeCipher())
            assertTrue(File(dir, "ep-blocked.bin").mkdirs())
            File(File(dir, "ep-blocked.bin"), "keep").writeText("x")
            assertFalse(store.restoreCiphertext("ep-blocked", byteArrayOf(1, 2, 3)), "目标不可写必须返回 false")
            val leftovers = dir.listFiles { f -> f.name.startsWith("ep-blocked.bin.tmp.") }.orEmpty()
            assertTrue(leftovers.isEmpty(), "回写失败必须清 tmp 残片：" + leftovers.joinToString { it.name })
        } finally {
            dir.deleteRecursively()
        }
    }

    /**
     * W185（外审 P2-1 残余）：**读失败 ≠ 无文件**——备份读失败必须抛
     * [EndpointSaveException]（SECRET_WRITE_FAILED），不得折成 null 让调用方当
     * 「原本就没有密钥」继续删（「读失败 + unlink 成功 + 清单写失败」= 密钥不可逆丢失
     * 且文案宣称「密钥均保留」）。注入：密钥文件位置被目录占位 ⇒ exists()=true 而
     * readBytes() 必抛 IOException。
     */
    @Test
    fun readCiphertextReadFailureThrowsInsteadOfNull() {
        val dir = newDir()
        try {
            val store = EndpointSecretStore(dir, FakeCipher())
            val placeholder = File(dir, "ep-readfail.bin")
            assertTrue(placeholder.mkdirs())
            File(placeholder, "keep").writeText("x")
            try {
                store.readCiphertext("ep-readfail")
                fail("读失败必须抛，不得折成 null")
            } catch (e: EndpointSaveException) {
                assertEquals(EndpointSaveError.SECRET_WRITE_FAILED, e.error)
            }
            // 无文件仍返回 null（「原本就没有密钥」语义不变）
            assertNull(store.readCiphertext("ep-missing"))
        } finally {
            dir.deleteRecursively()
        }
    }
}
