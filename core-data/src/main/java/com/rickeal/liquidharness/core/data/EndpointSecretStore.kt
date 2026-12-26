package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.engine.SecretProvider
import java.io.File

/**
 * 每个端点一个密钥文件：`<dir>/<endpointId>.bin`，内容 = `SecretCipher` 产出的
 * `iv || ciphertext`。**清单 JSON 里永远没有明文**（`RemoteEndpoint.hasSecret` 只是布尔）。
 *
 * ## 为什么这些方法是阻塞的（不是 suspend）
 *
 * 唯一的读取方是 `SecretProvider.secretFor()` —— 它是**非 suspend** 的接口，
 * 且由引擎在 `Dispatchers.IO` 上调用（发请求那一刻现取）。文件只有几百字节，
 * 同步读一次比在接口里塞 `runBlocking` 干净得多。
 * UI 侧的写入方自己包 `withContext(Dispatchers.IO)`。
 *
 * ## 路径安全
 *
 * endpointId 来自清单文件（可能被用户/同步工具改坏）。直接拼路径会有
 * `../../` 逃逸风险，因此先过 [ID_PATTERN]；非法 id 的口径按方法分：
 * 读返回 null、写抛错、**删视为已清空**（非法 id 不可能对应可寻址文件，删＝无操作成功），
 * W183 的 [readCiphertext] / [restoreCiphertext] 同样返回 null / false（不触碰文件系统）；
 * W185：[readCiphertext] 的「文件存在但读失败」改抛 [EndpointSaveException]（见方法 KDoc）。
 */
class EndpointSecretStore(
    private val dir: File,
    private val cipher: SecretCipher,
) {

    private val lock = Any()

    /** @return true = 已落盘。空 / 空白密钥等价于删除（避免留一个解不开的空密文）。 */
    fun write(endpointId: String, secret: String?): Boolean = synchronized(lock) {
        require(ID_PATTERN.matches(endpointId)) { "invalid endpoint id" }
        if (secret.isNullOrBlank()) return@synchronized remove(endpointId)
        var tmp: File? = null
        try {
            if (!dir.exists() && !dir.mkdirs()) return@synchronized false
            val payload = cipher.encrypt(secret)
            val target = fileFor(endpointId)
            // 原子写（照 JsonFileStore）：密钥文件写到一半进程被杀会留下截断密文 ——
            // hasFile=true 而 decrypt 必败，UI 显示「已配置」但每次请求 401（R11 同族）。
            val localTmp = File(dir, "$endpointId.bin.tmp." + System.nanoTime())
            tmp = localTmp
            localTmp.writeBytes(payload)
            // W152：tmp→renameTo→退化正写收敛在 commitSecretTemp（成功/退化均清 tmp）；异常/失败由 finally 清残片。
            // W153：退化分支直写内存 payload（不再二次读 tmp，消除「rename 部分消耗 tmp 后返回 false」边界）。
            commitSecretTemp(localTmp, target, payload) { a, b -> a.renameTo(b) }
            true
        } catch (t: Throwable) {
            false
        } finally {
            // W153：清理自身不得抛异常穿透「失败返回 false」契约（SecurityException 等）。
            tmp?.let { runCatching { if (it.exists()) it.delete() } }
        }
    }

    /** 未配置 / 文件损坏 / 解密失败都返回 null（调用方按「没有密钥」处理）。 */
    fun read(endpointId: String): String? = synchronized(lock) {
        if (!ID_PATTERN.matches(endpointId)) return@synchronized null
        val file = fileFor(endpointId)
        if (!file.exists()) return@synchronized null
        try {
            cipher.decrypt(file.readBytes())
        } catch (t: Throwable) {
            // 密钥被系统清掉（换机 / 清除凭据 / 恢复备份）时旧密文必然解不开 ——
            // 这是**预期路径**，不是异常：用户重填一次即可。
            null
        }
    }

    /**
     * **文件在不在**。UI 用（列表页的「已保存密钥」标记），**不解密**；只读 `exists()` 原子 stat，不抢解密 `lock`（W191）。
     *
     * 为什么不直接给 UI 用 [hasUsable]：解密要过 AndroidKeyStore，冷启动首次取密钥
     * 可能几百毫秒（`04-risk-register.md` R11 的触发信号之一），放在列表渲染路径上
     * 会把首屏拖慢。UI 只需要「有没有东西」这个弱判据。
     *
     * ⚠️ 换机 / 恢复备份后它会是 `true` 而密文根本解不开（Keystore 密钥不随迁）。
     * 所以**不要**拿它回答「能不能用」—— 那个问题归 [hasUsable]。
     */
    fun hasFile(endpointId: String): Boolean =
        ID_PATTERN.matches(endpointId) && fileFor(endpointId).exists()

    /**
     * **真的能用**：文件存在**且**能用当前 Keystore 解开。
     *
     * 这是「已配置密钥」的诚实判据。旧实现只有一个 `has()`（只判文件存在），换机后
     * 返回 `true` 但发请求必然 401 —— 用户看到「显示已配置」却每次失败，排查方向完全错
     * （`04-risk-register.md` R11 的第 2 条缓解动作）。
     *
     * 🔴 **调用方必须在 IO 线程**：本函数会走一次 Keystore 解密（文件几百字节，
     * 但首次取密钥有系统调用开销）。`AppContainer.saveEndpoint` 已包
     * `withContext(Dispatchers.IO)`。
     */
    fun hasUsable(endpointId: String): Boolean = synchronized(lock) {
        if (!ID_PATTERN.matches(endpointId)) return@synchronized false
        val file = fileFor(endpointId)
        if (!file.exists()) return@synchronized false
        try {
            cipher.decrypt(file.readBytes())
            true
        } catch (t: Throwable) {
            // 与 read() 同一口径：解不开 = 没有密钥（预期路径，不是异常）。
            false
        }
    }

    fun remove(endpointId: String): Boolean = synchronized(lock) {
        // W182：非法 id 不可能对应任何可寻址密钥文件 ⇒ 视为已清空（否则坏 id 让端点永远删不掉）。
        if (!ID_PATTERN.matches(endpointId)) return@synchronized true
        val file = fileFor(endpointId)
        try {
            !file.exists() || file.delete()
        } catch (t: Throwable) {
            false
        }
    }

    /**
     * W183（P2-1）：删除前备份**密文字节**（不含明文）。
     * 清单写失败时 [EndpointOps] 用它调 [restoreCiphertext] 把密钥原样放回——
     * 否则「先删密钥、清单写失败」会把端点留成「有配置无密钥」且不可逆。
     * 非法 id / 无文件返回 null（调用方按「原本就没有密钥」处理，无需回写）。
     *
     * W185（P2-1 残余窗口收口）：**读失败不再折成 null**——读失败 ≠ 无文件，若按 null
     * 继续，「备份读失败 + unlink 成功 + 清单写失败」会把密钥不可逆丢掉，而 UI 仍宣称
     * 「端点与密钥均保留」。读失败直接抛 [EndpointSaveException]（SECRET_WRITE_FAILED）：
     * 密钥未删、清单原样，`settings_delete_error_secret` 文案为真。
     */
    fun readCiphertext(endpointId: String): ByteArray? = synchronized(lock) {
        if (!ID_PATTERN.matches(endpointId)) return@synchronized null
        val file = fileFor(endpointId)
        if (!file.exists()) return@synchronized null
        try {
            file.readBytes()
        } catch (t: Throwable) {
            throw EndpointSaveException(
                EndpointSaveError.SECRET_WRITE_FAILED,
                "secret backup read failed: " + t.javaClass.simpleName,
            )
        }
    }

    /**
     * W183：把 [readCiphertext] 备份的密文**原子写回**原路径（复用 [commitSecretTemp] 的
     * tmp→rename→退化链，半途被杀不留截断密文）。@return false = 回写失败（调用方必须
     * 把失败升级为 [EndpointSaveError.SECRET_RESTORE_FAILED]，不得当无事发生）。
     */
    fun restoreCiphertext(endpointId: String, payload: ByteArray): Boolean = synchronized(lock) {
        if (!ID_PATTERN.matches(endpointId)) return@synchronized false
        var tmp: File? = null
        try {
            if (!dir.exists() && !dir.mkdirs()) return@synchronized false
            val target = fileFor(endpointId)
            val localTmp = File(dir, "$endpointId.bin.tmp." + System.nanoTime())
            tmp = localTmp
            localTmp.writeBytes(payload)
            commitSecretTemp(localTmp, target, payload) { a, b -> a.renameTo(b) }
            true
        } catch (t: Throwable) {
            false
        } finally {
            tmp?.let { runCatching { if (it.exists()) it.delete() } }
        }
    }

    /** 给 `core-engine` 用的端口实现。引擎在 IO 线程调用，故这里同步读是安全的。 */
    fun asSecretProvider(): SecretProvider = SecretProvider { endpointId -> read(endpointId) }

    private fun fileFor(endpointId: String): File = File(dir, "$endpointId.bin")

    companion object {
        /** 只允许清单里的 id 形态（`newId()` 产出 32 位十六进制，预置 id 带连字符）。 */
        private val ID_PATTERN = Regex("[A-Za-z0-9_-]{1,64}")
    }
}

/**
 * W152（P3-2）：临时文件提交 —— rename 成功 = 原子替换；失败（Windows 目标已存在）退化正写内存
 * [payload]（W153：不再二次读 tmp），两条路径都确保 tmp 不残留。可注入 rename 以便 JVM 判据直测退化分支。
 */
internal fun commitSecretTemp(tmp: File, target: File, payload: ByteArray, rename: (File, File) -> Boolean) {
    if (!rename(tmp, target)) target.writeBytes(payload)
    runCatching { if (tmp.exists()) tmp.delete() }
}
