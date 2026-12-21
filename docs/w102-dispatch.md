# W102 派单与执行记录 — 外审四件收口（第 0 车）+ 三处 bug 级修复

> **性质**：本波执行记录（不是提案）。用户字面：「读取记忆及上波 handoff 交接文档，继续按照计划
> 进行修复上一波遗留问题……深度分析并裁决分歧及方向；MCP 暂不测试；不要为了 KPI 而仓促；
> 改完本地编译 → 本地功能 adb 调试 → 真机没问题 → 推仓库及 CI；收尾契约验收物老规矩；
> 交外部审查团队的制品清单……本次任务停于此，交由外部团队审查」。
>
> 判定四态 `✅/⚠️/⛔/⛔vacuous`；**未触发 ≠ 通过**；不代裁 ⓓ、不把 ⓒ 写成已销账。

## 〇、用户输入 → 执行对账 + 总裁待决事项常驻清单

| # | 用户要求 | 执行 | 状态 |
|---|---|---|---|
| 1 | 读记忆 + 上波 handoff + 四份外审件 | 全读；四件逐条回源实跑（含取 CI job 日志判红因） | ✅ |
| 2 | 深度分析并裁决分歧及方向 | §二 16 项裁决（8 项改方向、5 项证伪、3 项口径）；两席交叉复核 | ✅ |
| 3 | 修上一波遗留问题 | 外审三件 P1 全清：冻结值三载体、tip run 首笔登记、g6 证据自证；＋6 项 P2 口径 | ✅ |
| 4 | 不仓促 | 代码批先在本地过 `assembleDebug`/`fulltest`/`arch-guard` 才落盘；证据在**提交后干净树**上重取 | ✅ |
| 5 | MCP 暂不测试 | 未测；MCP 端到端维持 ⛔vacuous | ✅（按指令） |
| 6 | 本地编译 → 真机 adb → 推仓库 + CI | `:app:assembleDebug` BUILD SUCCESSFUL → 真机 5 组观测 → push `61acb55` → 双 run success | ✅ |
| 7 | 收尾契约 + 外审制品清单 | 交接 / 本件 / 验收物 / 台账段四处数字相等；清单见 `W102_外审制品清单.md`（**工作区根、不入库** —— W103 订正：仓库内无此文件，外审按交接 §七 的含/不含清单取件） | ✅ |

**总裁待决事项常驻清单**（外审建议的最高优先项；三件终态 + 本波新增一件）：

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数上限 43500 冻结 | **执行侧自缚**，待一行字面追认 | 三载体已统一 43500；`arch-guard` G10 加机械对账；仍**回呈追认** |
| 2 | 隐私品牌名口径（是否全量清零） | 未表态 | 维持「本波不动、回呈用户定范围」；清历史会作废全部交付锚 sha |
| 3 | 远端历史 blob 改写 | 未表态 | 本波**收录进本清单**（W101 §六 漏项）；不改写 |
| 4 | 计划状态语义射程（持久化 / 上下文注入 / host 核验 / 可展开 / 关键路径 / 分支隔离） | **本波新增待决** | 只做 3 处 bug 级（引导 / 字段上限 / 完成数）；六面**不动代码**、登记 ⓓ（见 §六） |

> 纪律：本清单随波常驻，下一波首件照抄并更新终态 —— 杜绝「波间静默蒸发」。

## 一、基线（开工前实跑，不采信报告数字）

| 项 | 值 |
|---|---|
| 起点 | `main 60150f8`（W101 收尾登记批；Build 0 run 属 `paths-ignore`，Secret `47885438183` success） |
| arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 **43417/43500**；21 模块 |
| 测试 | `@Test` **1072** = `EXPECTED_TESTS 1072`；fulltest 1072/0/0/0（19 模块 + 2 豁免） |
| 台账 | 216 行 / 53 CLOSED / 153 OPEN / 10 CARRIED；段 **76**；G20 154 ID |

## 二、分歧裁决（四份外审件逐条，证伪优先）

| # | 争点 | 裁决 | 改方向 | 依据 |
|---|---|---|---|---|
| 1 | 交付锚四/五口径 | **真实裂缝，但不是四个锚而是三角色**：代码锚 `9eced44` / 证据批 `31a8563` 双绿 / 收尾批 `60150f8`；`b588601` 是 g3/g5/g6 的**取证树**，不并列 | 是 | `git diff --stat b588601 60150f8 -- '*/src/main/*.kt'` 为空；handoff:77 原写「共 4 提交」已订正 |
| 2 | `ci_runs_w101.txt` 缺 2 条 run | **成立**（时点快照 22 行/4 run vs 派单卡 6 行）；已进 MANIFEST 的终态件与权威表不一致 | 是 | 本件 §五 为权威表；证据件保留时点快照身份 |
| 3 | tip run `47885438183` 全树 0 登记 | **成立且实测必红**：喂 `--check-runs` ⇒ `UNREGISTERED_RUN rc=1` | 是 | 已进 W102 **首笔**（`61acb55`）表内行；CI 该笔双绿 |
| 4 | g6 head 与内容错配 | **成立（硬伤）**：head 标 `b588601`（CASES=39），内容 header 打印 40 个 case、尾部 44/44 ⇒ 只能出自含 `9eced44` 脚本的树；`dirty=no` 为误标 | 是 | 本波以 `61acb55` 干净树重取 g6（46/46）；W101 原件不重写（保 MANIFEST 哈希），差异见 `g0` errata |
| 5 | g6「40 vs 44 账实不符」 | **证伪**：44 = 40 条 CASES + 4 条循环外独立控制（VAC-G1b / VAC-G21 / G11 正控①②）；真在 `b588601` 跑应为 43/43 | 否 | 脚本 `${#CASES[@]}` 动态打印 |
| 6 | `b588601` CI 红因 | **执行侧归因正确，报告四「红在 MANIFEST 校验」的怀疑证伪**：同一 step 内 `verify-manifests rc=0`（manifests=42 rows=580 ok=579）随后 `run_ids=2 unregistered=2 rc=1` | 否 | job 日志（run `47877364389`） |
| 7 | 43300 / 43500 并存 | **成立（三处）**；实测把 cap 改 43300 ⇒ `G10 VIOLATION rc=1`。报告「第一笔必红」的表述修正为「照文档执行即红」 | 是 | 三载体已统一；G10 机械对账覆盖三种终态句式 |
| 8 | `@Test` 1078 | **证伪（不是口径缺口）**：严格 1072 / 宽松 1078，差 6 全为注释字样（AgentRunnerTest:201、EngineBackedSummarizerTest:127、GenerationRoundOverflowRecoveryTest:293/337、LensCanvasGuardTest:58、SandboxFilesTest:85） | 否 | 本波 1075 / 1081，差仍 6 |
| 9 | 扩容账目 17 行差 | **成立且比报告更严重**：`43473` 是未提交中间态，不可从提交史复现；可复算的只有 `+779` 与终态 | 是 | 裁决件 §5.1 补「硬数 vs 估值」 |
| 10 | `feature-skills` 豁免 JVM 单测 | **部分成立**：不是假绿，但豁免理由写宽了（`reasonRes` 是纯映射，只是依赖 `R` + `AppContainer`） | 是 | 豁免表文字已订正射程 |
| 11 | 计划状态语义射程差 | **成立**（七面可验），但定性应为「UI 链路 ✅ / 语义射程 ⛔ 未达」；属方向变更 ⇒ 登记待裁，本波不动六面 | 是（方向层） | §六 表格与 `PlanTools.kt` KDoc |
| 12 | 「另两格」vs 五格 | **g5「另三格」对**：真机只出现待办/完成，剩 `in_progress/blocked/skipped` 三格 | 是 | acceptance 与 dispatch §六 均已订正 |
| 13 | `feature-settings` 实占 3452 | **3230**（W101 技能页迁出后） | 是 | arch-guard 实跑 |
| 14 | `check-runs` 空命中语义 | **口径缺口（不阻断）**：`run_ids=0 → rc=0`；但上游 `gen-ci-runs` 对「0 匹配」判 FAULT/rc≠0，CI 链不会产生空输入 | 是（只写口径） | 本件 §四 记 expected=1 条；登记 ⓒ |
| 15 | 全树 43300=6 处 / 43500=5 处 | **证伪**：那是裁决件自身计数。tip 实跑 **43300=15 行 / 43500=23 行**（含历史叙述，须保留） | 是（叙述） | `git grep -c` 逐文件 |
| 16 | `core-agent-loop` 余 56 vs 57 | **56 对**：`awk NR`=3044；`wc -l`=3043（该模块有件缺尾换行）正是 G10b 的坑 | 否 | 全仓一律 `awk NR` |

## 三、批次与代码落点

| 面 | 文件 | 改动 |
|---|---|---|
| 冻结值 | `scripts/arch-guard.sh`、`docs/notes/w101-line-budget-ruling.md`、`docs/01-architecture.md` | 三载体统一 43500；G10 增「冻结值同值」机械对账（`冻结在 N` / `实测若 < N` / `合计上限 ≈ N` 三句式；射程外形态在 KDoc 明示） |
| 判据自证 | `scripts/arch-guard-selftest.sh` | `m_g10_cap`（护栏 1）+ `m_g10_cap2`（护栏 2）两条变异 ⇒ 46/46 |
| 契约㉒ | `docs/w101-dispatch.md` | `47885438183` 表内行进本波首笔；自查行订正为 7 条 |
| 交付锚 | `docs/analysis/w101-acceptance.md`、`docs/handoff-20261208-wave101.md` | 三角色锚 + 「b588601 是取证树」订正 |
| AGENT 引导 | `core-agent/.../AgentPromptComposer.kt` | `MODE_AGENT` 补「有既有计划就 `plan_update` 保持每步当前」，并写明这是引导缺口不是工具缺口 |
| 标题上限 | `core-agent/.../tools/PlanTools.kt` | `MAX_TITLE_CHARS` 提为文件级，`plan_update.title` 同走 120 截断 |
| 完成数 | `feature-chat/.../PlanProgress.kt` | `planDoneCount()` 只数 DONE（SKIPPED 不算完成），抽纯函数以便 JVM 判据 |
| 首启门闩 | `core-chat-state/.../ConversationOps.kt`、`ChatViewModel.kt` | `SessionIdentityState.ready`（`finally` 开门）；send 运行体 await + 代次失效不再起 run |
| 测试 | `PlanToolsTest`+1、`AgentPromptComposerTest`+1、`PlanProgressTest` 新增 | `@Test 1072 → 1075`，`EXPECTED_TESTS` 同笔 1075 |

## 四、判据（机器输出，提交后干净树重取）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | **PASS ok=27 vacuous=1 violation=0 fault=0**；21 模块；全仓 **43463/43500** | `g1_archguard_w102.txt` |
| 冻结值对账（正控） | 护栏 1 写回 43300 ⇒ `「冻结在 43300」≠ 主值`；护栏 2 写回 ⇒ `「实测若 < 43300」≠ 主值`；射程外形态（`上限定为 N`）不误报 | `g1b_mutation_w102.txt` |
| G11 变异 | 已豁免方法追加同名重载 ⇒ `VIOLATION 例外键不唯一`；还原 sha256 一致 | 同 `g1b_mutation_w102.txt` |
| w55 | **22 认领 / 14 渲染 / 11 哨兵 rc=0** | `g2_w55_w102.txt` |
| fulltest | **1075 / 0 / 0 / 0**（19 模块 + 2 豁免） | `g3_fulltest_w102.txt` |
| 本地编译 | `:app:assembleDebug` **BUILD SUCCESSFUL** | `g4_build_w102.txt` |
| 真机（Android 13） | 见 §四.1 | `g5_device_w102.txt` |
| selftest | **46/46 PASS**（42 CASES + 4 条独立控制） | `g6_selftest_w102.txt` |
| `@Test` | **1075** = `EXPECTED_TESTS 1075`（同笔对账） | — |

### 四.1 真机观测（不截图、不回灌整段 logcat）

| # | 场景 | 观测 | 判定 |
|---|---|---|---|
| D1 | 冷启 → 发送 | 首条 run 正常进入并完成（门闩未造成挂起）；账本 `run_settled cancelled=false` | ✅ 正控 |
| D2 | 计划模式 → `plan_set` | 弹出「工具 `plan_set` 请求授权」；允许后计划块「计划 · 已完成 0/3」+ 3 行五格 | ✅ |
| D3 | `plan_update(skipped)` | 第 2 步变「跳过 / -」，表头仍 **0/3**（旧实现会显示 1/3） | ✅ |
| D4 | 切执行模式 → 「推进第 1 步」 | 模型主动 `plan_update` ⇒ 第 1 步「完成 / x」、表头 **1/3**（skipped 不计入） | ✅ |
| D5 | 新对话后未发消息直接开沙箱页 | 页面「树状 · 共 0 项」；同时在 `sandboxes/default/workspace` 植入探针文件仍是 0 项 ⇒ 根按**当前 sid** 求值，不回落到 `default` | ✅（探针法，W101 同款） |

> 未行使：冷启**首帧窗口内**发送（毫秒级，adb 无法命中）⇒ 门闩的窗口闭合 ⚠️ 仅结构 + D1 正控；
> `plan_update` 标题上限的真机形态（工具参数不可注入）⇒ 单测；MCP 端到端 ⇒ ⛔vacuous（用户明示不测）。

## 五、CI 四字段（权威登记面）

| run | workflow | status / conclusion | head | 说明 |
|---|---|---|---|---|
| `47885438183` | Secret scan | completed / success / push | `60150f8` | **W101 收尾批 tip**（W102 首笔补登记；Build 0 run 属 paths-ignore） |
| `47949200847` | Build | completed / success / push | `61acb55` | **W102 代码批（首笔）**：五 job 全 success（含 `--check-runs` 差集） |
| `47949200967` | Secret scan | completed / success / push | `61acb55` | 同 head 绿 |
| `47958429944` | Build | completed / success / push | `1fb6f53` | **W102 文档/证据批 tip**（W103 首笔补登记；含 `evidence/*.txt` ⇒ Build 实跑五 job，公开 API 实取） |
| `47958430008` | Secret scan | completed / success / push | `1fb6f53` | 同 head 绿（W103 首笔**双行**补登记） |

> 差集口径：`BASE_SHA` = 上一远端 tip，只查该 tip 的 run；本波首笔的 BASE = `60150f8` ⇒ 必须先把
> `47885438183` 写进 docs 表内行 —— 本波已把它放进**同一笔**，故首推不再红（W101 首推真红的形态不再复现）。
> 契约㉒ 补句：**最后一批纯文档 tip 的 run 由下一波「首笔同批」补登记**（不是第二笔）。
> **W103 订正（外审 P1-1 实证）**：「纯文档」前提不成立 —— `build.yml` 的 `paths-ignore` 只挡
> `docs/**` 与 `**/*.md`，`evidence/raw/**/*.txt` 会触发 Build。契约㉒ 修正为：**最后一批（含
> evidence）的 run 由下一波首笔同批补登记，Build + Secret 两条都补**（上表后两行即 W103 首笔照此办理）。

## 六、未行使与待裁（如实）

| 项 | 状态 | 说明 |
|---|---|---|
| 冷启首帧窗口发送 | ⚠️ 结构 + 正控 | 门闩已落；毫秒窗口 adb 无法构造 |
| 计划 `in_progress` / `blocked` 真机 | ⛔vacuous | 本波真机出现 待办/跳过/完成 三格；per-step 引导与五格解析由单测覆盖 |
| MCP 端到端 | ⛔vacuous | 用户明示不测 |
| `skill_create` 模型侧 | ⛔vacuous | 与 W101 同（UI 表单与工具共用同一 writer） |
| `branch()` UI / `toolsGraph` 严格 per-session | ⛔ 未做 | 范围外 |
| PlanStateHolder LRU 逐出后 UI 镜像 | ⚠️ 登记 | 现役 UI 无「切回旧会话」入口 ⇒ 路径不可达；触发条件 = 会话历史切换 UI 落地 |
| 计划语义六面（持久化 / 注入 system 或摘要 / host 核验 / 可展开 / 关键路径 / 分支隔离） | ⓓ **待总裁字面** | 本波不动代码 ≠ 选「按 W101 收口」；估 250–300 行，需先腾行位（`core-chat-state` 余 1 行） |

**ⓓ 待字面（计划状态语义射程）三选一**：
A 按 W101 形态收口（只补引导与字段上限）；B 接进上下文路线（持久化 + 注入 system/压缩摘要 + host 核验，估 250–300 行）；C 只做 UI 面（可展开 + 关键路径，不动真值源）。
截止波 = **W103 开波前**；到点预设 = 不代裁、顺延；顺延不销账。

## 七、边界与守恒

- 零新增 G 编号 / CI job / 挂账号；无新增 Gradle 模块。
- `TOTAL_LINE_CAP` **43500 不动**（本波只统一说主值的纸，不调主值）。
- 台账状态列零动（216 / 53 / 153 / 10）；段 76 → **77**；零销账；本段 NO_IDS 合法分支。
- 隐私：无截图 / 端点标识 / 设备型号 / 序列号 / 凭据 / 整段 logcat 入仓；真机证据只留文本观测与账本摘要。
- 判据射程（如实，不写成全覆盖）：「冻结值对账」只认三种终态句式；`上限定为 N`、`43,300` 属射程外（变异实测 PASS 为证）。
