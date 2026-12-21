package com.rickeal.liquidharness.core.model

/**
 * 会话模式轴（W99）：**模型能做什么**，与「工具怎么审批」正交。
 *
 * ## 三个模式的定义（本波只落这三个，不加第四态）
 *
 * - [ASK]：**只读**。只下发 `effect == READ` 的工具；写类工具根本不出现在工具面上
 *   （不是「下发后拦」—— 那会让模型反复尝试一个注定失败的调用，并在轨迹里刷噪音）。
 * - [PLAN]：只读 + 计划工具（[PLAN_TOOLS]）。产出步骤计划后停，等用户确认再切 Agent。
 * - [AGENT]：现役行为，全部已启用工具。
 *
 * ## 为什么用 `effect` 而不是手工白名单
 *
 * `ToolSpec.effect` 是**每个工具自己声明**的静态事实，`ASK` 直接消费它。
 * 手工白名单会在「新增工具」时静默漏项 —— 而漏项的方向恰好是「只读模式里出现写工具」，
 * 即最危险的方向。`effect` 的默认值是 `WRITE`（fail-closed），新增工具忘记声明的后果
 * 是被排除在只读面之外，安全的那一侧。
 *
 * ## 它**不改**工具自身静态标志
 *
 * `requiresConfirmation` / `dangerous` 是工具的属性，不随模式改写；模式只决定
 * 「这一轮下发哪些工具」与「哪些调用根本不许执行」。审批展示因此不会失真。
 */
enum class AgentMode {

    ASK,
    PLAN,
    AGENT;

    /** 本模式是否允许**下发并执行**该工具。fail-closed：跑不到的分支一律不放行。 */
    fun allows(spec: ToolSpec): Boolean = when (this) {
        AGENT -> true
        ASK -> spec.effect == ToolEffect.READ
        // 计划工具自身是 WRITE effect（写计划状态），但 PLAN 模式必须能用它们。
        PLAN -> spec.effect == ToolEffect.READ || spec.name in PLAN_TOOLS
    }

    companion object {

        /**
         * 计划模式独占的写入面：只改「计划」这一份状态，不碰文件 / 记忆 / 剪贴板。
         *
         * W101/批E 起生产者已落地（`core-agent/tool/tools/PlanTools.kt`，随工具表注册）。
         * 白名单与生产者两侧都改名字时，这里会先拒绝 —— 白名单是执行层的第二道闸。
         */
        val PLAN_TOOLS: Set<String> = setOf("plan_set", "plan_update")

        /**
         * 解析持久化值。**未知值 fail-closed 回 [AGENT]**（现役行为），
         * 不抛异常：一个被手工改坏的设置文件不该让对话页起不来。
         *
         * 用 `name` 而不是 `ordinal` 落盘：枚举重排是合法的重构，落盘值不能跟着漂。
         */
        fun fromStorage(raw: String?): AgentMode =
            values().firstOrNull { it.name == raw } ?: AGENT
    }
}
