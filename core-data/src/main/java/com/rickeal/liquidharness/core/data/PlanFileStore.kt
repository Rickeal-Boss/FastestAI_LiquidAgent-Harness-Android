package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.agent.tool.tools.PlanPersister
import com.rickeal.liquidharness.core.model.AgentJson
import com.rickeal.liquidharness.core.model.PlanStep
import kotlinx.serialization.builtins.ListSerializer
import java.io.File

/**
 * 计划状态的沙箱落盘（W110 批1，六面「真值源层」的 core-data 实现）。
 *
 * 同步 IO 而非 `JsonFileStore`：本端口在工具执行线程 / 首次快照被调、无挂起点，而其
 * read/write 是 suspend（非挂起上下文只能 `runBlocking`）。文件很小（≤12 条 × ~150 字符），
 * `readText/writeText` 足够，并发用 `@Synchronized`。`load()`：无文件 / 解析失败 ⇒ null（按空
 * 计划起），不覆盖损坏文件；`persist()`：写 `.tmp` 再 rename（目标已存在退化直写），失败静默但清理 tmp（W112）。
 */
class PlanFileStore(private val file: File) : PlanPersister {

    @Synchronized
    override fun load(): List<PlanStep>? {
        if (!file.exists()) return null
        return try {
            AgentJson.json.decodeFromString(ListSerializer(PlanStep.serializer()), file.readText())
        } catch (_: Exception) {
            null
        }
    }

    @Synchronized
    override fun persist(steps: List<PlanStep>) {
        var tmp: File? = null
        try {
            val parent = file.parentFile
            if (parent != null && !parent.exists()) parent.mkdirs()
            val payload = AgentJson.json.encodeToString(ListSerializer(PlanStep.serializer()), steps)
            // 唯一 tmp 名（照 JsonFileStore，只用纳秒）：共享 tmp 会在 LRU 双建时交错写出半截 JSON 再被 rename（计划静默清空）。
            tmp = File(parent, file.name + ".tmp." + System.nanoTime())
            tmp.writeText(payload)
            if (!tmp.renameTo(file)) {
                file.writeText(payload)
                tmp.delete()
            }
        } catch (_: Exception) {
            // best-effort：落盘失败不该让工具调用失败（见 PlanPersister 契约）；失败路径也清 tmp
            //（W112，外审 P3④）：目标被目录占用时每次 persist 积一个 tmp；rename 成功后 tmp 已不存在，delete() 幂等无害。
            tmp?.delete()
        }
    }

    companion object {
        /** 沙箱内文件名（与 `memory.md` / `workspace` 同级）。 */
        const val FILE_NAME: String = "plan.json"
    }
}
