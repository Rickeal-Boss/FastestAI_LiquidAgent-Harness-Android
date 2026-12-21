# W99 交接 — 大改波第一段：诊断出口 B + 模式轴 + 四工具放行

> 基线 `main c9397dd`（W98 批Q tip），代码 tip `173eae5`（批B）。本波性质：**大改波第一段**，用户字面「可拆多小波、MCP 不测、不本地编译、不做真机、停于外部审查」。
> 现役仓 `harness-v2`。**本波未开工批C–G**（如实标注，不是「维持现状」）。判定四态 ✅/⚠️/⛔/⛔vacuous。

## 一、本波做了什么（一段话）

按用户「读记忆 + 上波 handoff + OPEN 行 + 两份外审件 + 你的方向件 + 研讨终版 + 截图参照」推进，把 W99 拆成七批、**落地批A（诊断日志出口 B）与批B（模式轴 + 工作区完全读写）**。批A 的关键判断是「守卫必须落在两条写入通道的唯一汇合点」而非开关装配处：只在 `DiagnosticLogSink.install()` 判会漏掉 `ConversationOps.persist()` 的直写通道；导出件另做一次脱敏与形态校验，**不假设 `logs/` 干净**。批B 的关键判断是「模式压过放行」与「工具面单源」：`allowedSpecs()` 一处收窄，提示词、指纹、预算、请求体四处同源；执行层再闸一次，历史重放的写类调用也执行不到。同波修掉 `arch-guard` G11 的一处**判据误报**（表达式体函数被错配成 199 行），上限一字未动。Kotlin `@Test` 1002 → 1021。

## 二、裁决（对外审与分歧的取舍）

| # | 议题 | 裁决 | 根因 |
|---|---|---|---|
| 1 | 是否先拆 `core-context` / 两处 398 文件 | **不拆**（本波落点不写这三个文件） | 拆包的必要性由「要改它」触发；压缩路线本波不接，硬拆只加回归面 |
| 2 | `intent` 活判据化 | **不做** | 会撞 398/400；③④ 未接线，收益是账行语义、不是用户可见错误 |
| 3 | 证据主数字 | **以实算 40871 / 2976 为 W98 基线**；W99 全部按实算（本波 41922/42500） | 契约⑯「以当波机器输出为锚」；W98 三处相等是三处同抄 |
| 4 | 发送队列 / 顶栏弹窗 / 任务列表 | 不进 W99，W101 | 交互与视觉波；用户已把 W101 定为 UI 审美全面改进 |
| 5 | Markdown / tok/s / 前台服务与通知 | 不进 W99，W100 | 依赖真机 `finish` 截图与生命周期实测；本波无真机 |
| 6 | 诊断导出页放哪 | `:app`（生成器在 `:core-data`） | `isProbeLine` 是 `:app` 内 internal；`PROBE_FORMS` 下沉共享模块是 W97/W98 两次真红的高风险面 |
| 7 | 「工作区完全读写」开关放哪 | `:feature-tools` 工具页 | `:feature-settings` 实测 3497/3500，加一行即撞 G10；工具页本来就承载审批属性展示 |
| 8 | G11 误报 | **修判据**（新 fun 先清 pending），不动上限 | 误报会把「表达式体函数」算成 199 行，是判据本身错，不是代码长 |

## 三、代码落点（逐项）

| # | 文件 | 改动 |
|---|---|---|
| A1 | `core-data/AgentLogFileStore` | 采集开关 `@Volatile` + 守卫 `appendBlocking()` 首行 + `directory()` 只读口 |
| A2 | `core-data/DiagnosticsExporter`（新） | 格式常量、元信息六字段、`collect`（保留期 / fail-closed / 形态谓词注入）、`write` 固定名覆盖 |
| A3 | `core-data/SettingsRepository` | `diagnosticsCapture`（默认 ON）；`agentMode`；`workspaceFullAccess`（默认 false） |
| A4 | `core-data/AppContainer` | `diagnosticsDir()`（与 `file_paths.xml` 同源） |
| A5 | `app/DiagnosticsShare`（新） | 授权面真值源 + `ACTION_SEND` + FileProvider（两棵子树） |
| A6 | `app/ui/DiagnosticsScreen`（新） | 预览页与一次性交接（写盘在 VM、分享在 Composable） |
| A7 | `app/DiagnosticLogSink` / `LiquidHarnessApplication` | `install(Flow<Boolean>)` 接管采集开关 |
| A8 | `app/AppNavHost` / `feature-settings/*` | 设置一行入口 + 一行采集开关；诊断路由；沙箱/工具入口同型回调 |
| A9 | XML / manifest / `SandboxShare` | 第二棵 `<files-path>`、两段各一条 exclude、三处「一棵子树」措辞同步 |
| B1 | `core-model/AgentMode`（新） | 三态 + `allows(spec)` + `PLAN_TOOLS` + `fromStorage` fail-closed |
| B2 | `core-agent/AgentRequest` / `AgentPromptComposer` | `mode` / `workspaceFullAccess`；`[MODE]` 段（首位、三态互异、含「不能派发子 Agent」） |
| B3 | `core-agent-loop/TurnContext` / `TurnLoop` / `ContextBudget` / `PreStepBudget` | `allowedSpecs()` 单源，四处切换 |
| B4 | `core-agent-loop/ToolCallExecutor` / `ToolApprovalFlow` | 模式闸门；四工具放行短路（含 `mode.allows` 前提、通道先行） |
| B5 | `core-chat/ChatUiState` / `core-chat-state/*` | `mode` 字段、`setMode`、`newConversation` 保留当前模式、请求两字段 |
| B6 | `feature-chat/ChatScreen` + strings | 三段选择器（流式中禁用）；压缩确认框外提以守 120 行 |
| B7 | `feature-tools/ToolsScreen` / `ToolsGraph` + strings | 放行开关（读/写口由外壳注入，模块仍不依赖 `core-data`） |
| B8 | `scripts/arch-guard.sh` | G11 `pending` 误报修正（无阈值改动） |

## 四、判据与证据

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | **PASS ok=27 vacuous=1 violation=0 fault=0**；全仓 **41922/42500** | `evidence/raw/w99/g1_archguard_w99.txt`（head 173eae5、dirty no、rc=0） |
| w55 写点自检 | **19 认领 / 14 现场渲染 / 11 反向哨兵 rc=0** | `evidence/raw/w99/g2_w55_w99.txt` |
| verify-manifests | **41 manifests / 566 rows / 565 OK / selfref=1 / rc=0** | `evidence/raw/w99/verify_manifests_w99_final.txt`（late_anchor 已登记台账） |
| Kotlin `@Test` | **1021**（批A +9、批B +10） | `build.yml EXPECTED_TESTS: '1021'` 同提交对账 |
| CI（收口提交 `3c22f2d`） | Build `47672145912` **五 job 全 success**：Assemble Debug / Unit tests（`Reconcile` + 实跑 1021/0/0/0）/ Arch guard（含 mutation selftest）/ Secret scan / Lint | `evidence/raw/w99/ci_runs_w99.txt` |
| **G2 fulltest** | **✅ 1021 / 0 / 0 / 0**（CI 侧行使，19 模块 + 1 登记豁免） | `evidence/raw/w99/g3_fulltest_w99.txt`（CI Build `47672145912` 的 Unit tests job） |
| 真机 | **⛔ 未行使**（用户明示不做真机波） | 预览页渲染 / 分享面板 / 模式切换 / 放行免卡一律待人工验收 |

## 五、波内真红（如实）

| run | 结论 | 根因 | 处置 |
|---|---|---|---|
| `47667579051` Build @ d89a61c | failure | `Verify evidence manifests` 差集：`UNREGISTERED_RUN 47655463992`（W98 tip 的 run 未登记，契约㉒ 断链）；其余四 job success | 派单卡 §五 补表 |
| `47670819666` Build @ 173eae5 | failure | 同上：`UNREGISTERED_RUN 47668241308`（派单卡提交的 Secret run 未登记）；其余四 job success | 派单卡 §五 补表 |

> 两次红的共同形态是「**每推一次要为上一次 tip 补登记**」。本波把 W98 tip、批A、派单卡、批B 四组 run 全部登记进派单卡 §五 与 `ci_runs_w99.txt`；本交接自身 tip 的 run 依契约㉒ 由**下一波首推**补登记。**不写成「流程噪声」**。

## 六、四栏制边界

- ⓐ 永久边界：1M 满窗真压、MCP 端到端（用户明示不测）、内核级 400 真机面（条件触发 + 永久不得写成通过）。
- ⓑ 已结案：源码预览、`--sync` / `sensitive_scan` 字面销案 —— 维持。
- ⓒ 条件触发钩子：`core-context` 拆包、端点管理 UI、D12 重启持久化 —— 维持（本波未触）。
- ⓓ 待字面：沿用；本波新增「不进 W99」的具名截止波表（派单卡 §四）。

## 七、批C–G（C 已在续波完成；D/E/F 未开工）

| 批 | 内容 | 状态 |
|---|---|---|
| C | 会话身份持久化 + 每会话沙箱 + 分支共享 + `memory.md` 落沙箱 | **✅ 续波完成**（C1+C2a+C2b+C2c，见 §十）。硬前置「迁 DiagnosticsScreen 腾 :app 行位」已先行落地（P0）。**遗留**：`branch()` 模型与判据已备，但 UI/ViewModel 入口未接线（如实记未完成）；`toolsGraph` 文件页仍展示「最近一次选中的根」而非严格 per-session。 |
| D | 提示词模板 / 会话快照 + 二级页 + `/compact [focus]` | ⛔ 未开工（无行位；且二级页 + 启动圆波形属 UI 重构） |
| E | `plan_set` / `plan_update` + progress 五格 | ⛔ 未开工（依赖 D 模式段） |
| F | `skill_create` + 自由添加 skill | ⛔ 未开工（`SkillImportValidator` 的 `\` / `%2e` / NUL / 盘符面已在 C1 先行补齐，见 §十） |
| G | 证据/交接收口 | 随本续波落纸（§十） |

**建议下一轮第一件事**：把 `DiagnosticsScreen`（314 行）从 `:app` 迁到 `:feature-chat`（模块余 1332），由 `:app` 传 `isProbeLine` 谓词 —— 一次腾出让 `:app` 回到 ~1285/1600，批C/D 的路由才有位置。这是本波实测出来的**唯一硬前置**。

## 八、交外审制品

**含**：本交接；`docs/w99-dispatch.md`；`docs/06-deferred-ledger.md` W99 段；`docs/analysis/w99-acceptance.md`；`evidence/raw/w99/`（g1 / g2 / ci_runs / MANIFEST / 终态绿纸）；批A+B 的代码 diff。

**不含（硬边界）**：会话历史 / 凭据 / 端点标识（型号名、URL、provider 名）/ 设备型号 / 本机路径 / 用户截图原图（只记形态）/ 整段 logcat /「建议下一链做什么」类前瞻指令（本交接 §七 是**已完成工作的下一步排期**，不是给外审的行动指令）。

## 九、边界声明

`未触发 ≠ 已通过`；`测试全绿 ≠ 口径被验证`；本波**无本地编译**（编译与单测结论只来自 CI 五 job）、**无真机**（设备侧行为全部未行使）；`EXPECTED_CLAIMS 19` 未动；零新增 G 编号 / CI job / 模块；状态列 216/53/153/10 零动、段 73→74；不触发 `release.yml`。

## 十、续波（批 C 完成 + P0 清障）· 2026-12-07

**口径覆盖**：§九「无本地编译 / 无真机」只对 W99 首段成立；续波按用户新口径行使了本地编译、fulltest、真机 adb 与静态守卫。

### 10.1 提交链

`0bff30e`(W99 首段) → `b071243`(P0 清障) → `00f9631`(C1 数据层) → `0766bd4`(C2a 会话贯穿) → `7bf7c5c`(C2b 接线) → `5fe240c`(C2c 审查修复) → `3694687`(EXPECTED_TESTS 对账)。

### 10.2 P0 清障（`b071243`）

- `DiagnosticsScreen` 321 行**零行为**从 `:app` 迁 `:feature-chat`（app 1603→1281；两处 app internal 符号改 lambda 注入；`PROBE_FORMS` 不下沉）。
- G11 形态盲区：识别式从裸 `fun` 扩到全修饰符 + 多行签名括号配平；selftest 37→39（4 变异 + 2 正控）；一次性暴露 6 个 W99 之前的历史超长方法 → **具名例外**（锚 文件:行 + 方法名，仅这 6 个豁免，改大或新增仍必红），不拆历史代码、不留空转。
- 裁 7：`check-row-annotations` 两处子串 `*"W${WAVE}"*` 改精确 token `W${WAVE}([^0-9]|$)`；`w46` DBLSEP 加盘符左边界排除 `https://host//path` 假 HIT。

### 10.3 C1 数据层（`00f9631`）

- `ConversationIdentity`（conversationId 分历史 / sandboxId 定工具根）+ `newConversation()` / `branch()`（分支=新 conversationId + 同 sandboxId）。
- `SessionStore`（`conversation.json`，Mutex，损坏→null 不覆盖）+ `sandboxFilesFor`（sid 白名单 fail-closed，canonical #4）。
- `FileMemoryStore` 加可选 `markdownFile`：`memory.json` 全局（跨会话长期记忆语义不变），`memory.md` 为沙箱工作副本。
- canonical #8 `SkillImportValidator.escapes()` 补 NUL / `%2e` / `\` / 首 `/`·`\` / 盘符；#1 `FileWriteTool` tmp 从已校验 target 派生相对路径再二次过 `Sandbox.resolve`。

### 10.4 C2a 会话贯穿（`0766bd4`）—— 批 C 核心出口

- `SessionRegistry`：per-session `ToolRegistry` 缓存（`synchronized` + `getOrPut` 锁内求值；builder 无挂起点故非 suspend —— 由 `:app` 的 `() -> ToolRegistry` 绑定钉死）。
- `AppContainer.buildTools(sandboxId)`：workspace = `sandboxes/<sid>/workspace`，记忆 md 落同沙箱；`toolRegistry(sid)` + 无参重载（工具页/设置页 MCP 同步兼容）；`agentRunnerFor(endpoint, sandboxId)`，`RunnerKey` 加 `sandboxId`（切会话必换 runner）。
- `ChatViewModel` 持有 `identity`；`runOnce` / `syncMcpTools` 传 `identity.sandboxId`。

### 10.5 C2b 接线（`7bf7c5c`）

- `SettingsRepository.agentMode` 从死开关接为真默认值（`defaultMode` → `newConversation` 的 `mode`）。
- `ToolApprovalFlow.workspaceFullAllowed` 增 `tool.spec.source == BUILTIN`（外审 P2-2：名字不可信、来源才可信）。
- `ChatUiState` mode KDoc 订正（原文「newConversation ⇒ 回到 AGENT」与实现相反）。

### 10.6 C2c 审查修复（`5fe240c`）—— 主理人自审出的 4 处真实缺陷

1. 会话身份首次启动不落盘（构造期 id 只在点「新对话」时 save）⇒ 重启后 sandboxId 变、首段沙箱文件失联。改为 `load() ?: identity.also { save(it) }`。
2. `syncMcpTools` 与 identity 恢复是两个并发 launch ⇒ 重启后 MCP 可能注册进构造期新 sid 的 registry，对话侧用持久化 sid ⇒ MCP 工具消失。改为同一 launch 串行。
3. `SANDBOX_ID` 白名单两份字面量（SessionStore / SessionRegistry）⇒ 漂移缺口。提为 `internal val` 单一真值源。
4. `AppContainer.memory`（设置页写）与 `buildTools` 的 `sessionMemory`（模型 memory_write）是两个 `FileMemoryStore` 实例、各自 Mutex ⇒ 同一 `memory.json` read-modify-write 丢更新。`FileMemoryStore` 增可选 `mutex` 参数，两实例共享 `memoryMutex`。

### 10.7 判据与验证（本续波）

| 项 | 结果 |
|---|---|
| `@Test` | **1047**（`EXPECTED_TESTS` 1021→1047 对账，`3694687`） |
| fulltest | **tests=1047 failures=0 errors=0 skipped=0**（19 模块 + 1 豁免） |
| arch-guard | **PASS ok=27 vacuous=1 violation=0 fault=0**；G11 例外 7 条未新增；G16 0 处 |
| 全仓行数 | **42171/42500**（余 329）；AppContainer 400/400、ChatViewModel 500/500 顶格合规 |
| 本地编译 | `:app:assembleDebug` **BUILD SUCCESSFUL** |
| 真机（Android 13） | `conversation.json` 落盘；**重启后 sandboxId 不变**（验 §10.6-1）；`sandboxes/<sid>/workspace` 建立；点「新对话」后 conversationId 与 sandboxId **同时换新**；UI 正常（标题/模式三档/页签）。新会话目录延迟到首次工具装配（惰性设计，符合预期）。 |
| **CI 双绿（交付锚）** | Build `47805274087` @ `31c4788` **五 job 全 success**（Assemble / Unit tests 1047 / Arch guard 28 guards + mutation selftest / Secret scan / Lint）+ Secret scan `47805273870` success。红链如实见 §10.11。 |

### 10.8 判据清单（批 C）

`ConversationIdTest`(5) / `SessionStoreTest`(10) / `FileMemoryStoreTest`(+4) / `SkillImportValidatorTest`(+5) / `FileToolsTest`(+2) / `SessionRegistryTest`(4)。
每条含正控 + 必红：同 sid 同实例且 builder 只调一次、异 sid 隔离、32 位 hex 放行；10 种非法 sid 全在 builder 之前抛；md 两沙箱互不干扰；escapes 6 形态各必拒 + `pdf-toolkit` 正控；FileWriteTool 零 tmp 残留。

### 10.9 未完成（如实，不写成「维持现状」）

- `branch()` 仅有模型 + 判据，**UI/ViewModel 入口未接线**（分支共享沙箱逻辑未能在真机行使）。
- `toolsGraph` 文件页的 `registryProvider` 仍是无参 `container::toolRegistry`（展示「最近一次选中的根」），未严格跟随当前会话 sandboxId。
- D / E / F 三批**完全未开工**。
- 推送与 CI 四字段：**本地无 PAT**，尚未 push（待用户提供凭据后行使）。

### 10.11 CI 红链（如实，非一次双绿）

| run | sha | 根因 | 处置 |
|---|---|---|---|
| `47791008115` Secret failure | 96e8ed5 | 3b-ext 真红：CI 版 DBLSEP_RE 缺盘符左边界（与本地 w46 定义漂移），外链假形态 4 处命中 | 同步加左边界（与 w46 完全一致） |
| `47791008151` Build failure | 96e8ed5 | 差集 `UNREGISTERED_RUN`（force-push 后 BASE_SHA 无 run） | 契约㉒ 补登记 |
| `47793207447` Secret failure | 7720068 | 登记注释里写了真盘符形态字面（判据与登记文本自命中） | 改描述文字 |
| `47793207547` Build failure | 7720068 | 差集：run id 写在 evidence 散文行而非 docs 表内行 | 落 `docs/analysis/w99-acceptance.md` §二 |
| `47794852900` Build failure | cd72877 | 差集：表内行未满足 `\| <rid> \|` 形态（rid 后须紧跟竖线） | 改为 rid 独占首列，8/8 本地正则校验 |
| `47805274087` Build **success** | 31c4788 | —— | **交付锚（五 job 全绿）** |

> 教训固化：① 判据的两份定义（CI yml / 本地 w46）必须同步改，否则本地绿 CI 红；② 差集只认 `docs/` 下的 `\| <rid> \|` 表行，evidence 散文行不算登记；③ 判据文本自身也会被自己的形态判据命中（登记注释里的真盘符字面）。

### 10.12 隐私全树清理（追加批）

用户复核发现重写前的旧提交消息仍可按 SHA 检索（GitHub 侧孤儿对象）+ 树内设备型号串未清。本批：

- **全树清零**：56 文件 78 处设备型号串/设备标识 → 泛化描述（bytes 层替换，行数全部不变，numstat 加删相等）；覆盖 docs 全历史 handoff/acceptance/notes、台账 W61/W85 块引、evidence w61/w62/w63/w67/w68 制品、AGENTS.md、SpeakTool/WindowSizeClassTest 注释、stoploss README。
- **连带脱敏**：5 处历史文档行因行变动失去 legacy 豁免，行内模型/厂商字面（端点标识）一并泛化（w17/w23/w34/w9-wave-plan）；w46 门禁 unregistered=0 rc=0（三路全 0）。
- **MANIFEST 重生成**：w61/62/63/67/68 + w99，verify-manifests rc=0（41 manifests / 573 rows / ok=572）。
- **门禁**：arch-guard PASS ok=27/vac1/viol0/fault0（全仓 42171/42500 不变）；`:app:assembleDebug` BUILD SUCCESSFUL；check-row-annotations --latest rc=0。
- **本地悬空对象**：重写前提交（消息含型号串）经 ORIG_HEAD 删除 + reflog expire + `gc --prune=now` 物理清除，`cat-file` 验证已不存在。
- **CI 双绿（交付锚）**：Build `47815133456` @ `0b85d17` 五 job 全 success + Secret scan `47815133386` success。
- **边界如实**：远端 main 历史中 W7–W11 时期数条提交消息仍含该型号串、历史 blob 仍在——树内已清零；历史清零需 `git filter-repo` 全量改写 + force-push（会作废全部交付锚 sha），未执行，待用户裁决。

### 10.10 交外审制品（续波增量）

**含**：本节；`docs/w99-dispatch.md`；`docs/06-deferred-ledger.md` W99 段；P0+C1+C2a+C2b+C2c 的代码 diff；本表数字。
**不含**：设备序列号 / 机型 / 端点标识 / 本机路径 / 凭据 / 整段 logcat / 截图 / 前瞻指令。
