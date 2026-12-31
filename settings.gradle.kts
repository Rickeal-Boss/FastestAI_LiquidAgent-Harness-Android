// =============================================================================
// FastestAI-Harness (LiquidAgent) — 模块声明
//
// 约定：
//   * 全部使用扁平命名，project path 与目录名字面一致（:core-model <-> core-model/）
//   * 仓库里没有 jitpack：任何 JitPack 依赖都会在 FAIL_ON_PROJECT_REPOS 下直接失败
//   * 模块级 repositories {} 一律禁止 —— 仓库只能声明在下面两处
// =============================================================================

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "FastestAI-Harness"

// ---- 27 个模块，按依赖拓扑排序（下层在前） ----
// W66 从 :feature-chat 拆出 :core-chat（UI 状态 + 事件归约，纯状态层），
// W70 从 :app 拆出 :core-overlay（覆盖层 UI）⇒ 15 → 16 个模块。
// W87 结构专波：从 :core-kernel 拆出 :core-log（AgentLogStore，C2）、
// 从 :core-design 拆出 :core-design-liquid（liquid/ + motion/ 渲染内核，C1）⇒ 16 → 18 个模块。
// W95 结构专波：从 :core-agent 拆出 :core-agent-loop（loop/ + AgentRunner 门面）、
// 从 :feature-chat 拆出 :core-chat-state（ChatViewModel + 会话操作层）⇒ 18 → 20 个模块。
// W203 结构专波（拆分总案第一批）：从 :core-agent-loop 拆出 :core-agent-run
// （run 载体 + 工具执行管线：TurnContext / RunState / ToolCallExecutor /
// ToolApprovalFlow / ToolResultCommit；core-agent-loop 3100/3100 顶格）⇒ 22 → 23 个模块。
// W203 拆分总案第二批：从 :feature-settings 拆出 :core-settings-extras
// （MCP 管理 + 记忆页 + ExtrasViewModel；feature-settings 3500/3500 顶格）⇒ 23 → 24 个模块。
// W203 拆分总案第三批：从 :feature-chat 拆出 :core-diagnostics
// （诊断页 + 工具轨迹卡；feature-chat 3520/3520 顶格）⇒ 24 → 25 个模块。
// W203 拆分总案第四批：从 :core-design-liquid 拆出 :core-design-interactive
// （interactive/ 交互动效三文件；core-design-liquid 4500/4500 顶格）⇒ 25 → 26 个模块。
// W216「app 命名裁决已定」：从 :app 拆出 :app-ui（壳 UI 7 文件 1140 行；app 1600/1600 顶格）
// ⇒ 26 → 27 个模块。包名保留 com.rickeal.liquidharness.ui ⇒ 下游 import 零改动。
include(":core-model")
include(":core-net")
// :core-engine 在 core-net 之后、core-agent 之前：依赖 core-model + core-net，
// 被 core-agent 的 LlmEngine 端口反向实现（core-agent ← core-engine，方向不可逆）。
include(":core-engine")
include(":core-kernel")
// W87（C2）：AgentLogStore 从 :core-kernel 拆出为 :core-log（core-kernel 449/450 触顶）。
// 方向单向：:core-log → :core-model（SecretRedactor）；消费者 core-agent / core-context /
// core-data / feature-chat / app 各自 implementation 依赖它。
include(":core-log")
// W7 开波第一件事（关闭挂账 W6-07）：context/ 从 :core-kernel 下沉为 :core-context。
// 方向单向固定为 core-context → core-kernel（policy/log 留在原处）：BudgetFormula 依赖
// AgentPolicy、两个压缩器依赖 AgentLogStore，没有这条边编译立刻红。放在 core-agent 之前
// 是因为 core-agent 同时 api() 依赖两者，拓扑上必须先声明下层。
include(":core-context")
include(":core-agent")
// W95：从 :core-agent 拆出的运行编排层（loop/ 17 文件 + AgentRunner/AgentRunnerCancel；AgentRequest 留 :core-agent，prompt 组装引用，避免回环）。
// 依赖方向单向：:core-agent-loop → :core-agent（端口/工具契约）⇒ 反向回环由 G6 禁边钉住。
include(":core-agent-loop")
// W203 拆分总案第一批：run 载体 + 工具执行管线从 :core-agent-loop 拆出
// （core-agent-loop 3100/3100 顶格）。方向单向：:core-agent-loop → :core-agent-run
// （TurnLoop/GenerationRound 消费管线）；包名保留 core.agent.loop ⇒ 下游 import 零改动。
include(":core-agent-run")
// W66：从 :feature-chat 拆出的纯状态层（ChatUiState / EventReducer / SessionCompression）。
// 依赖方向单向：:feature-chat → :core-chat → :core-agent-loop → :core-agent / :core-model
// （core-chat 的 EventReducer 用 loop 的 TRUNCATED_KIND，W95 起由 core-chat 显式声明
//   implementation(project(":core-agent-loop"))，不吃传递 —— W24 编译期依赖显式声明纪律）。
include(":core-chat")
include(":core-skills")
include(":core-mcp")
include(":core-data")
// W95：从 :feature-chat 拆出的运行状态层（ChatViewModel / ConversationOps / ManualCompress /
// ChatHistoryMapper / SessionFootprint / StreamFlushBuffer / ChatSkillInput）。
// 依赖方向单向：core-data / core-agent-loop / core-chat → core-chat-state → feature-chat。
include(":core-chat-state")
// W107 结构专波：从 :core-chat-state 拆出 :core-chat-history（ManualCompress / ChatHistoryMapper /
// StreamFlushBuffer；core-chat-state 1499/1500 触顶、ChatViewModel 单文件 500/500）。
// 方向单向：:core-chat-state → :core-chat-history；包名保留 feature.chat ⇒ 下游 import 零改动。
include(":core-chat-history")
// W87（C1）：liquid/ + motion/ 从 :core-design 拆出为 :core-design-liquid（4321 行，
// core-design 12600/12600 顶格）。方向单向：core-design → core-design-liquid
// （Glass 组件用 liquid 渲染原语），反向边由 G6 禁止边钉住。
include(":core-design-liquid")
// W203 拆分总案第四批：interactive/（阻尼拖拽 + 交互高亮，1017 行）从 :core-design-liquid
// 拆出（4500/4500 顶格）。零 project 依赖；消费者 core-design / core-overlay 显式声明边；
// 包名保留 core.design.liquid.interactive ⇒ 下游 import 零改动。
include(":core-design-interactive")
include(":core-design")
// W70：从 :app 拆出覆盖层 UI（会话抽屉 / 页签导航条）为 :core-overlay。
// 依赖方向单向：:core-design → :core-overlay → :app（只认 core-design，见 FORBIDDEN_EDGES）。
include(":core-overlay")
// W203 拆分总案第三批：诊断域（DiagnosticsScreen + ToolTraceGroup）从 :feature-chat 拆出
// （3520/3520 顶格）。方向单向：:feature-chat / :app → :core-diagnostics；包名保留
// feature.chat ⇒ 下游 import 零改动（R import 因 namespace 独立换/补 1 行）。
include(":core-diagnostics")
include(":feature-chat")
include(":feature-settings")
// W203 拆分总案第二批：附加域子页（MCP 管理 + 记忆页 + ExtrasViewModel）从
// :feature-settings 拆出（3500/3500 顶格）。方向单向：:feature-settings →
// :core-settings-extras（SettingsRoute 消费三屏 + VM）；包名保留 feature.settings
// ⇒ 下游 import 零改动（R import 因 namespace 独立各补 1 行）。
include(":core-settings-extras")
// :feature-tools 在 feature-settings 之后：它是 W4 从 :feature-settings 拆出的
// 「文件浏览 + 工具页」两个页面，**不依赖** :feature-settings（feature ↛ feature，
// G6 硬边），两者是并列关系而非上下层。放在这里只是因为字母/职责相邻，便于阅读。
include(":feature-tools")
// W101 结构拆分：技能页 + 「新建技能」从 :feature-settings 拆出为 :feature-skills
// （feature-settings 3497/3500 触顶，批 F 的表单没有行位）。上限 500/600；
// feature ↛ feature 硬边 ⇒ 与 :feature-settings 是并列关系，不互相依赖。
include(":feature-skills")
// W216：壳 UI 层（AppNavHost / AppNavigation / AppScaffold / ChatRoute / HarnessApp /
// TabDockHost / TiltTransition）从 :app 拆出。方向单向：:app → :app-ui（唯一消费者）；
// app-ui 消费 feature-* 与 core-*；壳回调经 ShellCallbacks 由 :app 注入（app-ui ↛ app）。
include(":app-ui")
include(":app")
