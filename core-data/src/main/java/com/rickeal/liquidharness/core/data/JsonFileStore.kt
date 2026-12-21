package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.model.AgentJson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.json.Json
import java.io.File

/**
 * 原子写 JSON 文件（先写 `.tmp` 再 rename），避免写到一半进程被杀导致文件损坏。
 *
 * 读：**文件不存在**与**解析失败**都返回 null（一个坏掉的端点清单不该让 App 起不来）。
 * 但 [CancellationException] 必须原样上抛 —— 把「协程被取消」读成「没有数据」，
 * 调用方会走「首次启动，可以放心写回」的分支，等于用空数据覆盖用户资产。
 *
 * 所有 IO 走 [Dispatchers.IO]。临时文件名不用进程号（`android.os.Process` 在 JVM 单测里
 * 是未 mock 的桩，会让整条写入路径在单测中不可达），改用纳秒保证唯一（写入方各自持锁
 * 串行，同纳秒撞名只剩跨进程理论场景）。
 */
class JsonFileStore(
    private val baseDir: File,
    private val json: Json = AgentJson.json,
) {

    fun file(fileName: String): File = File(baseDir, fileName)

    suspend fun exists(fileName: String): Boolean = withContext(Dispatchers.IO) {
        file(fileName).exists()
    }

    suspend fun <T> read(fileName: String, deserializer: DeserializationStrategy<T>): T? =
        withContext(Dispatchers.IO) {
            val target = file(fileName)
            if (!target.exists()) return@withContext null
            val text = try {
                target.readText()
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                return@withContext null
            }
            try {
                json.decodeFromString(deserializer, text)
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                null
            }
        }

    /** @return false = 写失败（磁盘满 / 权限），调用方应保留内存态并提示用户。 */
    suspend fun <T> write(fileName: String, serializer: SerializationStrategy<T>, value: T): Boolean =
        withContext(Dispatchers.IO) {
            var tmp: File? = null
            try {
                if (!baseDir.exists() && !baseDir.mkdirs()) return@withContext false
                val payload = json.encodeToString(serializer, value)
                val target = file(fileName)
                // tmp 名只用纳秒（W151 订正类头声明：曾写「纳秒 + 线程 id」，实现从来只有
                // 纳秒；threadId() 是 API 34 才有的符号，API 33 设备上 NoSuchMethodError 会被
                // 下面的 catch(Throwable) 吞成「写失败」—— 真机实摔）。写入方各自持锁串行，
                // 同纳秒撞名仅存在于跨进程理论场景，不再为此引入 API 级别风险。
                val localTmp = File(baseDir, fileName + ".tmp." + System.nanoTime())
                tmp = localTmp
                localTmp.writeText(payload)
                // renameTo 在 Windows 上目标已存在时会失败，退化成正写（非原子，但可用）；残片统一 finally 清（W152）。
                if (!localTmp.renameTo(target)) {
                    target.writeText(payload)
                }
                true
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                false
            } finally {
                // W153：清理自身不得抛异常穿透「失败返回 false」契约（SecurityException 等）。
                tmp?.let { runCatching { if (it.exists()) it.delete() } }
            }
        }

    /**
     * 把 [fileName] 原样复制到 `<fileName>.<suffix>`，用于「文件在但读不出来」时保住现场。
     *
     * 为什么是**复制**而不是改名：调用方随后并**不**覆盖原文件（W54 的端点清单就是只读不种），
     * 复制让「原文件仍在原位」与「现场另存一份」同时成立；重复触发也只是覆盖同一份备份。
     *
     * @return false = 备份失败（原文件不可读 / 磁盘满）；调用方不得据此认为数据已保底。
     */
    suspend fun backup(fileName: String, suffix: String = "corrupt"): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val source = file(fileName)
                if (!source.exists()) return@withContext false
                source.copyTo(File(baseDir, fileName + "." + suffix), overwrite = true)
                true
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                false
            }
        }

    suspend fun delete(fileName: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val target = file(fileName)
            !target.exists() || target.delete()
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            false
        }
    }
}
