package com.rickeal.liquidharness.core.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/**
 * 一次 run 的提示词上下文（记忆正文 + 技能一级披露）。
 *
 * `suspend` 且每 run 只调一次：两者都读盘，放在 `AgentRequest` 构造处读才能保证
 * system 字节稳定（`00-brief.md` A8）；每轮重读会让技能顺序 / 记忆时间戳变动。
 * 失败降级 ⇒ 空串 / 空段（增强不是前置条件）；取消**不降级**，见 [degradeTo]。
 *
 * W37 拆分：本函数与 [PromptContext] 自 `AppContainer.kt` 迁出（G10 单文件上限 400 行，
 * 原文件 417 行触顶）。行为零变更；`AppContainer.promptContext()` 保留为一行门面。
 */
internal suspend fun AppContainer.assemblePromptContext(): PromptContext {
    // W201 · P2-3：渲染带对账。K < N = 有记忆被 6000 字预算静默淘汰 —— 此前该差值
    // 不可观测（设置页显示 N 条、system 只装前 K 条），落一条 INFO 账给诊断面。
    val memoryRendered = degradeTo(com.rickeal.liquidharness.core.agent.memory.RenderedMemory("", 0, 0)) {
        com.rickeal.liquidharness.core.agent.memory.renderMemoryChecked(memory.all())
    }
    if (memoryRendered.totalCount > 0) {
        com.rickeal.liquidharness.core.agent.log.AgentLogStore.info(
            "memory_rendered=" + memoryRendered.renderedCount + "/" + memoryRendered.totalCount
        )
    }
    val memoryText = memoryRendered.text
    // 停用技能既不进一级披露，也不能被 skill_load 加载（工具层查同一个目录）。
    val disabled = settings.disabledSkillSet()
    val skillsSection = degradeTo("") {
        com.rickeal.liquidharness.core.agent.skill.renderSkillsSection(
            skills.list().filterNot { it.name in disabled }
        )
    }
    return PromptContext(memoryText = memoryText, skillsSection = skillsSection)
}

/**
 * 普通异常 ⇒ [fallback]；取消**重抛**（§五.4：`runCatching` 会吞 `CancellationException`）。
 *
 * W38 提升为 public：feature-settings 的 `ExtrasViewModel` 同源挂起点复用本辅助，
 * 统一「吞 CE 反模式清零」（W17-02 / W36 复核报告 P0）。`internal` 按模块隔离，
 * 跨模块复用必须 public。
 */
public suspend fun <T> degradeTo(fallback: T, block: suspend () -> T): T = try {
    block()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    fallback
}

/**
 * 停用技能集合的**唯一读取口径**（W194）：提示词段 / 工具层目录包装 / `@`·`/` 引用白名单 / 技能页四处消费点共用。
 * 读 `disabledSkills` 失败 `degradeTo(emptySet())` fail-open；取消原样透传（同 [degradeTo]）。
 */
public suspend fun SettingsRepository.disabledSkillSet(): Set<String> =
    degradeTo(emptySet()) { disabledSkills.first() }

/**
 * suspend 写路径：普通异常吞掉、取消重抛 —— 供 ViewModel 内 `viewModelScope.launch` 的
 * 写操作复用（fail 时保留原状态、error 由调用方设）。与 [degradeTo] 同源，避免用普通
 * `runCatching {}` 包 suspend 调用导致 `CancellationException` 被吞、job 从 cancelled
 * 变 completed（AGENTS §五.4 / W17-02）。block 返回值被丢弃（写操作多为 Unit/计数）。
 */
public suspend fun runIgnoringCancellation(block: suspend () -> Unit) {
    try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        // 写路径失败：保留原状态，error 提示由调用方设置
    }
}

/**
 * `runCatching` 的 suspend 安全版：普通异常 ⇒ `Result.failure`，取消**重抛**。
 * 供需要保留 `getOrNull()` / `isSuccess` / `getOrDefault()` 返回语义的挂起点复用，
 * 替代会吞 `CancellationException` 的 `runCatching {}`（W17-02）。
 */
public suspend fun <T> suspendResultOf(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (e: Exception) {
    Result.failure(e)
}

/** 提示词上下文快照。字段直接对应 `AgentRequest` 的两个入参。 */
data class PromptContext(
    val memoryText: String = "",
    val skillsSection: String = "",
)

/**
 * W192 · H-5：停用技能对工具面同样不可见（`skill_list` / `skill_load` 与提示词段同一真值源）。
 * 每次调用现读停用集合：技能页切换开关后无需重建会话工具表。
 * 读取失败两侧同用 `degradeTo(emptySet())` ⇒ **fail-open**（停用技能暂恢复可见）；显式停用属安全面，
 * 取舍是「读失败不误伤全部技能」而非静默全禁（W193 口径登记）。
 */
internal class DisabledFilteringCatalog(
    private val delegate: com.rickeal.liquidharness.core.agent.skill.SkillCatalog,
    private val disabled: suspend () -> Set<String>,
) : com.rickeal.liquidharness.core.agent.skill.SkillCatalog {
    override suspend fun list(): List<com.rickeal.liquidharness.core.agent.skill.SkillMeta> {
        val excluded = disabled()
        return delegate.list().filterNot { it.name in excluded }
    }

    override suspend fun load(name: String): com.rickeal.liquidharness.core.agent.skill.SkillBody? =
        if (name in disabled()) null else delegate.load(name)

    override suspend fun search(query: String): List<com.rickeal.liquidharness.core.agent.skill.SkillMeta> {
        val excluded = disabled()
        return delegate.search(query).filterNot { it.name in excluded }
    }
}
