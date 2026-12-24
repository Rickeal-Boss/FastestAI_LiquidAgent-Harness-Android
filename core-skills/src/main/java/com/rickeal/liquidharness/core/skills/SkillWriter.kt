package com.rickeal.liquidharness.core.skills

import com.rickeal.liquidharness.core.agent.skill.SkillCatalog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 用户技能的落盘器（批 F）：把 name / description / body 写成 `skills/<name>/SKILL.md`。
 *
 * 与导入包共享同一张路径逃逸形态表（[SkillImportValidator.escapesPath]）：落盘名会拼进
 * 目录名，能穿越的字符等价于「让模型把文件写到别处」。
 *
 * 落盘前先用 `SkillParser.parse()` 预检、落盘后 `refresh()` 清目录缓存 —— 生成器写出的
 * 东西必须能被解析器读回，否则会出现「写成功了但 skill_list 里永远不出现」的静默失败。
 *
 * 边界：不覆盖同名技能（不可逆的数据损失，本批无确认 UI）；只在 `userDir` 下写；
 * 正文上限与 [SkillCatalog.MAX_BODY_CHARS] 同源。
 *
 * W173：落盘走「临时目录 + 整目录 rename」提交，判重只看 `SKILL.md` 是否存在。
 * 进程若在 mkdirs 与 writeText 之间被杀，留下的空目录只是残骸而非技能，不应永久
 * 阻塞同名重建；失败 / 取消时清理临时目录与半成品。
 */
class SkillWriter(
    private val userDir: File,
    private val refresh: suspend () -> Unit,
) {

    /** 创建结论。[Rejected.reason] 是 ASCII 常量（可进日志），UI/工具各自映射文案。 */
    sealed interface Result {
        data class Ok(val name: String) : Result
        data class Rejected(val reason: String) : Result
    }

    /**
     * @param name `[a-z0-9-]{1,64}`（与 `SkillParser.NAME_PATTERN` 同一口径，由预检兜底）。
     * @param description 单行、1..200 字符（多行会被压成一行：frontmatter 只认单行值）。
     * @param body 技能正文（Markdown），1..24000 字符。
     */
    suspend fun create(name: String, description: String, body: String): Result {
        val cleanName = name.trim()
        if (!NAME_PATTERN.matches(cleanName) || SkillImportValidator.escapesPath(cleanName)) {
            return Result.Rejected(REASON_INVALID_NAME)
        }
        val cleanDescription = description.trim().replace('\n', ' ').replace('\r', ' ')
        if (cleanDescription.isEmpty() || cleanDescription.length > MAX_DESCRIPTION_CHARS) {
            return Result.Rejected(REASON_INVALID_DESCRIPTION)
        }
        val cleanBody = body.trim()
        if (cleanBody.isEmpty() || cleanBody.length > SkillCatalog.MAX_BODY_CHARS) {
            return Result.Rejected(REASON_INVALID_BODY)
        }

        val content = render(cleanName, cleanDescription, cleanBody)
        // 预检：写进去的东西必须是解析器认得的形态（见类头「为什么写完还要再读一遍」）。
        val parsed = SkillParser.parse(content)
        if (parsed !is ParseResult.Ok || parsed.body.meta.name != cleanName) {
            return Result.Rejected(REASON_INVALID_SKILL_MD)
        }

        val dir = File(userDir, cleanName)
        // W173：判重只看 SKILL.md 真值（与 FileSkillSource.readAll 一致）。
        // 残留空目录不是技能，不得让 create 恒报 already_exists。
        if (File(dir, SKILL_FILE_NAME).isFile) return Result.Rejected(REASON_ALREADY_EXISTS)

        return withContext(Dispatchers.IO) {
            if (!userDir.exists() && !userDir.mkdirs()) {
                return@withContext Result.Rejected(REASON_WRITE_FAILED)
            }
            val tmpDir = File(userDir, cleanName + ".tmp." + System.nanoTime())
            try {
                if (!tmpDir.mkdirs()) return@withContext Result.Rejected(REASON_WRITE_FAILED)
                File(tmpDir, SKILL_FILE_NAME).writeText(content, Charsets.UTF_8)
            } catch (cancelled: CancellationException) {
                // 挂起点取消必须透传（AGENTS §五.4）；半成品一并清掉，避免「同名已存在」误伤。
                tmpDir.deleteRecursively()
                throw cancelled
            } catch (_: Exception) {
                tmpDir.deleteRecursively()
                return@withContext Result.Rejected(REASON_WRITE_FAILED)
            }
            val rejected = commitAtomically(dir, tmpDir, content)
            if (rejected != null) return@withContext Result.Rejected(rejected)
            // 清目录缓存：不清的话新技能在进程内永远不出现（SkillCatalogImpl 首次扫盘后缓存）。
            refresh()
            Result.Ok(cleanName)
        }
    }

    /**
     * 原子提交：整目录 rename 使 `SKILL.md` 一次可见（不会留下「目录已建但文件未写」窗口）。
     *
     * Windows 上目标目录已存在时 [File.renameTo] 必失败，故先摘掉无 `SKILL.md` 的空目录残
     * 骸；rename 仍不可用（或并发建了同名目录）则回退直写并清临时目录，失败时清理半成品。
     *
     * @return null = 提交成功；否则 [REASON_ALREADY_EXISTS] / [REASON_WRITE_FAILED]。
     */
    private fun commitAtomically(dir: File, tmpDir: File, content: String): String? {
        if (dir.isDirectory && dir.listFiles().isNullOrEmpty()) dir.delete()
        if (tmpDir.renameTo(dir)) return null
        tmpDir.deleteRecursively()
        val skillFile = File(dir, SKILL_FILE_NAME)
        if (skillFile.isFile) return REASON_ALREADY_EXISTS
        val existedBefore = dir.exists()
        return try {
            if (!dir.exists() && !dir.mkdirs()) return REASON_WRITE_FAILED
            skillFile.writeText(content, Charsets.UTF_8)
            null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            skillFile.delete()
            if (!existedBefore && dir.listFiles().isNullOrEmpty()) dir.delete()
            REASON_WRITE_FAILED
        }
    }

    /** 生成 SKILL.md 全文（纯函数，便于单测对拍解析器）。 */
    private fun render(name: String, description: String, body: String): String =
        "---\nname: " + name + "\ndescription: " + description + "\n---\n\n" + body + "\n"

    companion object {
        const val REASON_INVALID_NAME: String = "invalid_name"
        const val REASON_INVALID_DESCRIPTION: String = "invalid_description"
        const val REASON_INVALID_BODY: String = "invalid_body"
        const val REASON_INVALID_SKILL_MD: String = "invalid_skill_md"
        const val REASON_ALREADY_EXISTS: String = "already_exists"
        const val REASON_WRITE_FAILED: String = "write_failed"

        /** 与 `SkillParser.NAME_PATTERN` 同源；两边分叉时预检会拦住（见 create）。 */
        private val NAME_PATTERN = Regex("[a-z0-9-]{1,64}")

        private const val MAX_DESCRIPTION_CHARS = 200
        private const val SKILL_FILE_NAME = "SKILL.md"
    }
}
