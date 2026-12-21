# W95 派单卡 — 结构专波：两模块下沉（`:core-agent-loop` / `:core-chat-state`）

> 基线 `main 6c51332`（W94 批J tip）。本卡是四条字面裁决的落地载体之一（另一载体 = 台账 W95 段）；
> 四条裁决原文不复制进仓（用户单点输入），落地口径以本卡 §〇 为准。
> 本波定性：**结构专波**（非功能车、非纯登记波）。发版暂缓：四条裁决均**不触发 `release.yml`**。

---

## 〇、四条字面裁决 → 落地口径

| # | 字面 | 落地 | 出口 |
|---|---|---|---|
| ① | W9-08 不销账；真机面改判「条件触发 + 永久不得写成通过」（R4 句式），与 W5-02 同裁；状态维持 OPEN + 结案注记，**不在 W9-08 行追加第 4 段注记**；本段与派单卡为唯一载体 | 状态列零动；真机面由「⚠️ 未行使」升格为**永久边界的条件触发分支**；结案注记只落台账 W95 段 + 本卡 §三 | 挂账 `216/53/153/10` 零动；`check-row-annotations --latest` 走「段 + 派单卡」载体形态（§五） |
| ② | 两触顶模块 = 同一结构专波拆：`core-agent` 的 `loop/`、`feature-chat` 的状态层各自下沉新模块；一次过 7 处必改面（含 W94 ⓒ 第 7 项扫描面 + 件数守恒断言）；`LINE_CAPS` / `TOTAL_LINE_CAP 42500` 不动；W16-03 维持 OPEN；出口 `G2 violation=0` + `998` 对账 + `35/35` + 单向边 | 本波 §一：18→20 模块，一次提交完成两处下沉，不拆两波、不留中间态；既有 18 条 `LINE_CAPS` 一字不动，只新增 2 条；`TOTAL_LINE_CAP` 不动 | `arch-guard PASS ok=27 vacuous=1 violation=0 fault=0`；`998/0/0/0`；`selftest 35/35`；新边单向（G6 变异必红） |
| ③ | 剩余处置照 W94 裁决确认（收 12 / 缓 7 / 不收 1 不再翻案）；`--sync` 与 `sensitive_scan` 的「呈用户确认」本波给字面销案，不自动执行 | §四：两条字面销案（裁决层关闭），**不跑 `--sync` 机械写三处、不统一 `sensitive_scan` 双实现**；不新增工具链面 | 归 ⓑ「裁决层关闭，不动状态列」；零新增挂账号 |
| ④ | ⓓ 其余 9 件不继续「用户给字面为止」：本波集拍给值，或补具名截止波 + 明确到点值让维持现状自动生效 | §五：9 件逐件落「集拍值」或「截止波 + 到点值」；① 已覆盖 W5-02 / W9-08 两件 | 台账段数守恒；不再出现「用户给字面为止」的无限顺延 |

---

## 一、结构专波：两处下沉（实测）

### 1.1 搬了什么

| 源 → 目标 | 内容 | 实占行 |
|---|---|---|
| `:core-agent` → `:core-agent-loop` | `loop/` 17 文件（TurnLoop / GenerationRound / ContextBudget / PreStepBudget / 自愈 / 审批流 / 工具执行）+ `AgentRunner.kt` / `AgentRunnerCancel.kt`（门面跟 loop 走，否则回环） | 2683 + 224 = **2907**（19 文件） |
| `:feature-chat` → `:core-chat-state` | `ChatViewModel` / `ConversationOps` / `ManualCompress` / `ChatHistoryMapper` / `SessionFootprint` / `StreamFlushBuffer` / `ChatSkillInput` | **1371**（7 文件） |

**一处拆分参数订正（回源核实，非拍脑袋）**：`AgentRequest.kt` **留在 `:core-agent`** ——
`AgentPromptComposer`（prompt 组装，属内核契约面）直接引用 `AgentRequest`；若随门面搬走，
`:core-agent` 必须反向依赖 `:core-agent-loop` ⇒ 编译期回环。`AgentRunner` 的构造参数仍拿
`:core-agent` 的 `AgentRequest`，方向不变（loop → agent）。

**包名保留**（与 W87 拆 `:core-log` 保留 `core.agent.log` 同款）：`core.agent` / `core.agent.loop` /
`feature.chat` 三处一字不改 ⇒ 下游 import 零改动，拆分只搬文件。

### 1.2 行数与上限

| 模块 | 拆前 | 拆后 | 上限 | 余量 |
|---|---|---|---|---|
| `:core-agent` | 6495 | **3592** | 6500（不动） | 2908 |
| `:core-agent-loop`（新） | — | **2912** | 3100（新增条目） | 188 |
| `:feature-chat` | 3517 | **2146** | 3520（不动） | 1374 |
| `:core-chat-state`（新） | — | **1379** | 1500（新增条目） | 121 |
| 全仓 | 40762 | **40779** | 42500（不动） | 1721 |

全仓 +17 行 = 本次三处 KDoc/可见性说明（`ClipboardTool` 构造器公开 5 行、`ContextBudget` 量纲
注释 3 行、`ChatViewModel` 常量公开 6 行、`ChatSkillInput` 说明 3 行）—— **不是功能行**。

### 1.3 七处必改面（一次过）

| # | 面 | 落点 | 实测 |
|---|---|---|---|
| 1 | 模块清单 | `scripts/arch-guard.sh` `MODULES` 18→20；`settings.gradle.kts` include 18→20 | G9 `include=20 == 数组=20 == 目录=20` |
| 2 | 行数闸门 | `LINE_CAPS` 新增 `core-agent-loop|400|3100`、`core-chat-state|500|1500`；既有 18 条一字不动 | G10 全绿，见 §1.2 |
| 3 | 方法体积/引擎调用点扫描面 | `MAIN_PATHS` 补两模块 | G11/G18 覆盖（G18 放行路径改为 `core-agent-loop/…/loop/`） |
| 4 | 中文棘轮扫描面 | `CJK_SCAN_PATHS` 补两模块（app 仍豁免） | G16 0 处 ≤ 基线 0 |
| 5 | 模块边界 | `FORBIDDEN_EDGES` 20 行；新增两条回环禁边（`core-agent ↛ core-agent-loop`、`core-data ↛ core-chat-state`）；放行 5 条消费边 | G6 零命中；变异实测见 §六 |
| 6 | 自证前置 | `arch-guard-selftest.sh preflight()` 补两模块；`AGENT_RUNNER` / `m_g23` 路径随资产迁移 | selftest 35/35 |
| 7 | **扫描面 + 件数守恒断言**（W94 ⓒ 升格） | G9 扩为五方一致：`include == MODULES == 目录 == MAIN_PATHS == FORBIDDEN_EDGES`，`CJK == 模块数 − 1`（app 豁免）；逐模块断言「在各扫描面里存在」 | G9 OK 行打印五数；变异实测见 §六 |

另同步：`docs/01-architecture.md` 两张表 + 依赖拓扑块、`AGENTS.md` 模块表、`scripts/w55-probe-form-sync.sh`
两处写点路径（`ContextBudget` / `ConversationOps`）。

### 1.4 单向边

```
core-agent        ← core-agent-loop      （新拆出层依赖内核端口/工具契约）
core-agent-loop   ← core-chat            （EventReducer 用 TRUNCATED_KIND）
core-agent-loop   ← core-data            （AppContainer.agentRunnerFor 返回 AgentRunner）
core-chat, core-data, core-agent-loop, core-agent ← core-chat-state
core-chat-state   ← feature-chat
```

反向边不存在：`:core-agent` 的回指与 `:core-data` 对 `:core-chat-state` 的回指均入 G6 禁边，
并以注入变异实测「必红」（§六）。

### 1.5 P1-2 随下沉同批修（不拆前单动 `loop/`）

`ContextBudget.prepare(force=true)` 的 `forcedCap` 原为 `0.6 × min(charCap, promptChars(full))`，
而 `full` 含 system、`shrinkToCharCap` 的入参语义是「留给工作副本的那一份」⇒ system 被重复计入，
system 很大时收缩不足甚至 no-op。

**修法**：`forcedCap = (0.6 × min(charCap, full) − promptChars(system)).coerceAtLeast(1)`。
**判据（不新增 @Test，保 998）**：既有 `inPlaceShrinkResendsWhenNoMessageCanBeDropped` 的 system
由 `"sys"` 改为 40k 字符（大于 24k 工作副本）——旧式会 no-op ⇒ 不重发 ⇒ 该用例红；新式砍得动。

---

## 二、出口判据（逐条实跑）

| 判据 | 出口 | 实测 |
|---|---|---|
| arch-guard 整体 | `violation=0` | `PASS ok=27 vacuous=1 violation=0 fault=0` |
| `@Test` 三处对账 | 998 | 全树 `^\s*@Test\b` = 998；`EXPECTED_TESTS '998'` 未动；fulltest 998 |
| fulltest | `998/0/0/0` | 19 模块有结果 + 1 登记豁免（`:core-overlay`） |
| arch-guard-selftest | `35/35 PASS` | 286s（不新增 case，出口值不改） |
| 单向边 | G6 零命中 + 变异必红 | 见 §六 |
| 不动项 | `LINE_CAPS` 既有条目 / `TOTAL_LINE_CAP 42500` / 挂账状态列 | 三者零动 |

---

## 三、① 的结案注记（R4 句式；本卡 + 台账 W95 段为唯一载体）

**W9-08 真机面（R4 句式）**：仅当「端点声明窗口 > 请求大小 **且** provider 真实窗口 < 请求大小」
可构造时触发；现役免费端点声明窗口与真实窗口同量级 ⇒ **条件不成立**，真机 400 自愈判据
**未行使**；无论 JVM 判据多少条全绿，真机面**永久不得写成通过**（含「已验 / 可用 / 满窗通过」）。
代码面证据 = `GenerationRoundOverflowRecoveryTest` 8 条 JVM 用例；真机证据 = device 侧
`overflow_forced_compress` / `overflow_shrink_inplace` **零命中**（未触发 ≠ 通过）。
**状态维持 OPEN**，销账权在用户。

**W5-02 同裁**：`contextLength` 超报的真机面同样「条件触发 + 永久不得写成通过」；代码面
（`BudgetFormula` 已减 `maxOutputTokens`、四跳写回全接、6 条 JVM 判据）为唯一已行使证据。
两行**均不在行内追加第 4 段注记**（避击穿行级双键白名单）。

---

## 四、③ 字面销案（裁决层关闭，不自动执行）

| 项 | W94 裁决 | 本波字面 | 执行边界 |
|---|---|---|---|
| `--sync` 机械写三处 | 不收（永久降级单源引用 + 机器对账） | **销案**（裁决层关闭） | **不执行** `--sync`；不新增机械写三处工具；台账/交接/验收三处数字仍按契约⑯手工对账 + 机器输出锚 |
| `sensitive_scan` 双实现统一 | 缓（收交叉用例，不统一异构代码） | **销案**（裁决层关闭） | **不执行**统一；不新增 Python 用例；两实现继续各自存在 |

**销案 ≠ 执行**：两项均归 ⓑ「裁决层关闭，不动状态列」，挂账 `216/53/153/10` 零动。

---

## 五、④ ⓓ 九件：集拍值 / 截止波

| # | 件 | 处置 | 到点值（未给字面即自动生效） |
|---|---|---|---|
| 1 | W22-03（journal/FreezeClock 二选一） | 具名截止波 **W97** | 维持两代口径并列、不合并；本项转「永久并列」，不再顺延 |
| 2 | W5-02（`contextLength` 超报真机面） | 由 ① 同裁 | 条件触发 + 永久不得写成通过 |
| 3 | W9-08（400 自愈真机面） | 由 ① 同裁 | 条件触发 + 永久不得写成通过 |
| 4 | W22-05 · W23-05（非对话模型不进 chat 矩阵） | **集拍给值 = 维持** | 已生效：chat 矩阵只收对话 LLM，两支不判 ⛔、不计分母 |
| 5 | W22-02 · W23-02（历史制品不重出） | **集拍给值 = 维持** | 已生效：历史制品不重出、不修复 |
| 6 | 沙箱 per-session 归属 | 具名截止波 **W97** | 维持 per-run 归属（不引入 per-session 授权面） |
| 7 | ⑤ 会话管理（W3 前置） | 具名截止波 **W97** | 维持现状（不实现会话管理） |
| 8 | 测试面板表述 | **集拍给值 = 维持 W92 纪律** | 已生效：豁免表只归属差值，不提高覆盖；不得写成「已解决覆盖问题」 |
| 9 | `actions: read` 权限面 | 具名截止波 **W97** | 保留现有最小权限（`unit-tests` job 的 `actions: read`，顶层不放宽） |

**机械口径**：4/5/8 三项的「维持」已在本波文档落字并生效；1/6/7/9 四项的截止波与到点值写进
本表与台账 W95 段，**W97 未收到用户字面即按到点值自动生效**，不再出现「用户给字面为止」。

---

## 六、判据行使与必红（本波新增面的自证）

| 变异 | 注入 | 期望 | 实测 |
|---|---|---|---|
| M-W95-1a | `core-agent/build.gradle.kts` 加 `implementation(project(":core-agent-loop"))` | G6 VIOLATION（回环） | `core-agent/build.gradle.kts -> :core-agent-loop （禁止边：core-agent ↛ core-agent-loop）`，rc=1；还原 sha256 一致 |
| M-W95-1b | `core-data/build.gradle.kts` 加 `implementation(project(":core-chat-state"))` | G6 VIOLATION（回环） | `core-data/build.gradle.kts -> :core-chat-state （禁止边：core-data ↛ core-chat-state）`，rc=1；还原 sha256 一致 |
| M-W95-2 | `MAIN_PATHS` 删除 `core-agent-loop/src/main` | G9 VIOLATION（扫描面缺） | `MAIN_PATHS 缺 core-agent-loop/src/main —— 方法体积/引擎调用点对该模块失明`，rc=1；还原 sha256 一致 |

证据：`evidence/raw/w95/mutation_w95.txt`。

---

## 七、边界与未做（如实）

- **W9-08 真机 400 未构成**：device 侧零账行；JVM 8 条已行使；真机面永久边界（R4）。
- **MCP**：本波不测，仅理论推演；⛔vacuous（`usesCleartextTraffic=false` 未解、0 server）。
- **1M 满窗真压**：R4 永久边界；4B / 第三方端点不测。
- **真机测试模型**：只测一个免费端点（用户指令）；另一条多轮工具 run 为模型侧 agentic 行为（如实登记）。
- **共享字节闭环 / 停止三证**：本波未重复 / 未行使，沿用 W93/W92 证据，不冒充。
- **未重跑**：release.yml（发版暂缓）；lint 独立任务（并入 Build 五 job）。

---

## 八、绿纸锚点与后到件（W95）

**绿纸**：`evidence/raw/w95/verify_manifests_w95_final.txt`
- 内容 sha256（LF 口径）= `94b1882caeeedcb15c65f0bec7c5470f3dcaf9eb9440c37e1f005beadd2cafbb`
- LF 字节数 = **3353 B**
- summary = `manifests=37 rows=535 ok=534 bad=0 selfref=1 faults=0 backslash=31 rc=0`（三处对账锚 = **37/535/534**）
- 纸内 `head = 66c71cb…`（批A 提交后生成；**非交付锚**，仅证明清单生成时的工作树）

**后到件四元组**（值如下；行式登记在台账 W95 段，`register_late_anchor.py --verify-all` 复核）：

| 字段 | 值 |
|---|---|
| path | `evidence/raw/w95/verify_manifests_w95_final.txt` |
| sha256 | `94b1882caeeedcb15c65f0bec7c5470f3dcaf9eb9440c37e1f005beadd2cafbb` |
| bytes | 3353（LF 口径） |
| blob | `0ac129a7e82d02756efd7f3ca0b64a4c836e8451`（`git rev-parse :<path>`，批B 提交后取） |
| head | `66c71cb7fb264573b7de9257f41060a8f763ab0f`（生成时 HEAD，非交付锚） |
| at | 2026-12-05T14:09:30Z |

> 契约⑩：清单为证据批时点快照；绿纸在清单之外（生成器显式跳过），故以 late_anchor 登记，冻结件字节不动（后续只更新 blob id 一行，不改纸）。
