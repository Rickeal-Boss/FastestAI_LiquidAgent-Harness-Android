# W102 验收物 — 外审四件收口 + 三处 bug 级修复

> 基线 `main 60150f8`；**代码锚 `61acb55`**（单一代码提交，17 文件 / +235 −28）；证据批为其后一批（生产代码零差）。
> 数字来源：`evidence/raw/w102/` 十件 + CI 公开 API 四字段。
> 判定四态 ✅ / ⚠️ / ⛔ / ⛔vacuous；**未触发 ≠ 通过**。
> 未行使项一律 ⛔ 并写原因；「观测到了」与「可复现判据」分开写。

## 一、判据面收口（外审三件 P1）

| # | 项 | 判定 | 证据 / 说明 |
|---|---|---|---|
| 1 | 冻结值三载体统一 43500 | ✅ | `arch-guard.sh` 护栏 1/2、裁决件 §三、架构主表标题；`g1` 实跑 G10 OK |
| 2 | 「护栏 / 主表 / 主值」机械对账 | ✅ | G10 内新增；射程 = 三种终态句式 |
| 3 | 该对账「真判」 | ✅ 正控 | 护栏 1 写回 43300 ⇒ detail 判红；护栏 2 写回 ⇒ detail 判红（`g1b` Block A） |
| 4 | 该对账「不误报历史叙述」 | ✅ | 未改树 PASS；历史句式（`42500→43300→43500`）不匹配 |
| 5 | 射程外形态如实声明 | ✅（声明）／⚠️（覆盖） | `上限定为 N` 不响（Block B PASS）；交接明写「不是全覆盖」 |
| 6 | selftest 固化两条新句式 | ✅ | 46/46；`m_g10_cap` / `m_g10_cap2` |
| 7 | tip run 首笔同批登记 | ✅ | `47885438183` 行在 `61acb55` 内；CI 首推 `Verify evidence manifests` step success |
| 8 | 契约㉒ 补句 | ✅ | 交接 §六 + 派单卡 §五 |
| 9 | g6 证据自证（勘误） | ✅ | `g0` §E1：39 CASES 的提交不可能产出 40/44 |
| 10 | g6 重取（干净树） | ✅ | `g6` head=`61acb55`、46/46、444s |
| 11 | W101 变异纸缺口回补 | ✅ | `g1b`（三处一次性变异 + 还原 sha256 一致 + 射程外对照） |
| 12 | 交付锚三角色 | ✅ | acceptance/handoff §二 订正；`b588601` 标为取证树 |
| 13 | `ci_runs` 与权威表关系 | ✅ | 证据件 = 时点快照；权威 = 派单卡 §五（7 条） |

## 二、代码修复（bug 级）

| # | 项 | 判定 | 证据 |
|---|---|---|---|
| 14 | `MODE_AGENT` 计划延续引导 | ✅ 判据 + ✅ 真机观测 | `AgentPromptComposerTest.agentModeSectionTellsModelToKeepPlanCurrent`（含 ASK 反证）；D4 观测模型主动 `plan_update` |
| 15 | `plan_update.title` 120 上限 | ✅ 判据 | `planUpdateTruncatesOverlongTitleToSameCap`（500 字 → 120，状态不丢） |
| 16 | 跳过步不计入「已完成」 | ✅ 判据 + ✅ 真机 | `PlanProgressTest`（2 done + 1 skipped ⇒ 2）；D3 真机 0/3、D4 1/3 |
| 17 | 首启门闩（send 等 bootstrap） | ⚠️ 结构 + 正控 | `ConversationOps.ready` + `finally` 开门；`ChatViewModel` 代次失效不再起 run；D1 证明不挂起 |
| 18 | 门闩毫秒窗口闭合 | ⚠️ 未行使 | adb 序列无法命中最坏时序 |
| 19 | 冷启后沙箱页根归属 | ✅ 真机（探针法） | D5：`default/workspace` 植入探针仍 0 项 ⇒ 按当前 sid |

## 三、机器判据

| # | 闸 | 判定 | 数字 |
|---|---|---|---|
| 20 | arch-guard | ✅ | PASS ok=27 vacuous=1 violation=0 fault=0；21 模块；43463/43500 |
| 21 | w55 | ✅ | 22 认领 / 14 渲染 / 11 哨兵 rc=0 |
| 22 | fulltest | ✅（本机实跑） | 1075 / 0 / 0 / 0（19 模块 + 2 豁免） |
| 23 | 本地编译 | ✅ | BUILD SUCCESSFUL |
| 24 | selftest | ✅ | 46/46（444s） |
| 25 | `@Test` 对账 | ✅ | 1075 = EXPECTED_TESTS 1075 |
| 26 | 证据清单 | ✅ | 44 manifests / 596 rows / ok=595 / selfref=1 / rc=0 |
| 27 | CI 四字段 | ✅ | `61acb55` Build `47949200847` + Secret `47949200967` success |

## 四、未行使 / 待裁（不得写成通过）

| # | 项 | 判定 | 原因 |
|---|---|---|---|
| 28 | 计划 `blocked` / `in_progress` 真机 | ⛔vacuous | 本波真机出现 待办/跳过/完成 三格 |
| 29 | 计划语义六面（持久化 / 上下文注入 / host 核验 / 可展开 / 关键路径 / 分支隔离） | ⓓ 待字面 | 方向变更 + 预算不足（`core-chat-state` 余 1 行）；本波不动代码 |
| 30 | `PlanStateHolder` LRU 逐出后 UI 镜像 | ⚠️ 登记 | 现役无「切回旧会话」入口 ⇒ 不可达 |
| 31 | MCP 端到端（含 D7 重放） | ⛔vacuous | 用户明示不测 |
| 32 | `skill_create` 模型侧调用 | ⛔vacuous | UI 表单与工具共用同一 writer |
| 33 | `branch()` UI / `toolsGraph` 严格 per-session | ⛔ 未做 | 范围外 |
| 34 | RunnerCache 并发 BUSY | ⛔vacuous | 未构造并发（沿用 W101） |
| 35 | `check-runs` 空输入机械兜底 | ⓒ 钩子 | 现为既定语义（`run_ids=0 → rc=0`），上游 gen-ci-runs 已 fail-closed |
| 36 | selftest 自行脱敏 `repo/work` | ⓒ 钩子 | 本波靠抓取时管道过滤；改脚本会把代码锚推后一批 ⇒ 留 W103 零行为修复 |

## 五、不一致项（如实记录）

- `g1b` 一纸含**三处一次性变异**（冻结值两句式 + G11 同名重载）—— 因三处是在**同一条 run** 里注入的；
  拆成两纸会伪造「分别注入」的时序。派单卡与交接均按「一纸两节」引用，件数以此为准。
- 真机证据为文本观测 + 账本摘要，无截图、无整段 logcat；端点在界面 dump 中被剔除，设备型号/序列号不复述。
