# W103 派单与执行记录 — 外审 P1 收口（第 0 车）+ ⓓ 方向裁决

> **性质**：本波执行记录（不是提案）。用户字面：「读取记忆及上波 handoff 交接文档，继续按照计划修复遗留问题……深度分析并裁决分歧及方向；MCP 暂不测试；不要为了 KPI 而仓促；改完本地编译 → 本地功能 adb 调试 → 真机没问题 → 推仓库及 CI；收尾契约验收物老规矩；交外部审查团队的制品清单……本次任务停于此，交由外部团队审查」。
>
> 判定四态 `✅/⚠️/⛔/⛔vacuous`；**未触发 ≠ 通过**；ⓓ 经用户本波字面授权裁决（见 §二.2）。

## 〇、用户输入 → 执行对账 + 总裁待决事项常驻清单

| # | 用户要求 | 执行 | 状态 |
|---|---|---|---|
| 1 | 读记忆 + 上波 handoff + 四份外审件 | 全读；四件分歧逐条回源实跑（含 API/守卫/测试复现） | ✅ |
| 2 | 深度分析并裁决分歧及方向 | §二 五项裁决（方案席红队四项全同意 + 用户授权的 ⓓ 裁决） | ✅ |
| 3 | 修上一波遗留问题 | 外审 P1×2 全清：门闩 stop 泄漏、G10 取值 rc；W102 tip 双 run 首笔登记 | ✅ |
| 4 | 不仓促 | 批A 先过五道本地闸（build/arch-guard/w55/selftest/fulltest）+ 审查席全项通过才提交；证据在**提交后干净树**重取 | ✅ |
| 5 | MCP 暂不测试 | 未测；MCP 端到端维持 ⛔vacuous | ✅（按指令） |
| 6 | 本地编译 → 真机 adb → 推仓库 + CI | `:app:assembleDebug` BUILD SUCCESSFUL → 真机 4 组观测（D1–D4）→ push `883c5f9` → 双 run（见 §五） | ✅ |
| 7 | 收尾契约 + 外审制品清单 | 交接 / 本件 / 验收物 / 台账段四处数字相等；清单见 `W103_外审制品清单.md`（**工作区根、不入库**） | ✅ |

**总裁待决事项常驻清单**（自 W102 派单卡 §〇 照抄，逐件更新终态）：

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数上限 43500 冻结 | 执行侧自缚持续；用户本波未解冻（「按计划继续」即在冻结下作业） | 全仓 43463/43500（余 37）；G10 机械对账加固后照常行使 |
| 2 | 隐私品牌名口径（是否全量清零） | 未表态 | 维持「不动、回呈用户定范围」；清历史会作废全部交付锚 sha |
| 3 | 远端历史 blob 改写 | 未表态 | 不改写 |
| 4 | 计划状态语义射程（六面） | **计划语义六面｜目标 = B（持久化 + 注入压缩摘要 + host 核验）+ C（可展开 + 关键路径）+ 分支隔离；A 实质内容（引导/标题120/SKIPPED 计数）W102 已落地 ✅，保留为底座。六面 B+C+分支隔离 ⛔ 未达边界——按 W105 用户方向翻案，原「A 裁决即六面不做」由本方向覆盖；缺口如实登记、不销账、不写成通过；43500 不解冻，先结构专波腾行 + 先清理再按实测修订；六面分四批（真值源→注入→UI→拓扑），不要求一波全绿；分支隔离本波只给规则值。**（W105 订正） | A 实质内容（引导 / 标题 120 / SKIPPED 计数）W102 已落地 ✅；六面（持久化 / 注入 system 或压缩摘要 / host 核验 / 可展开 / 关键路径 / 分支隔离）＝ **⛔ 未达边界**——A 裁决即「六面不做」，缺口如实登记、不写成通过、不销账；【翻案前旧值，已作废】翻案条件 = TOTAL_LINE_CAP 解冻或结构专波腾出 `core-chat-state` 行位（B 估 250–300 行 vs 全仓余 37 / 本模块余 1）。【W106 订正】今：43500 不解冻；结构专波执行暂缓、证伪结论 ⚠️ 待确认（仅证伪一个具体拆法），方向2 授权仍在、非撤销——「历史翻案条件」当前不可达，以终态列 W105 翻案方向为准 |

> 纪律：本清单随波常驻，下一波首件照抄并更新终态。

## 一、基线（开工前实跑，不采信报告数字）

| 项 | 值 |
|---|---|
| 起点 | `main 1fb6f53`（W102 文档/证据批；Build `47958429944` + Secret `47958430008` 双 success，公开 API 实取） |
| arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 **43463/43500**；21 模块 |
| 顶格 | `ChatViewModel 500/500`、`core-chat-state 1499/1500`（awk NR 实测） |
| 测试 | `@Test` **1075** = `EXPECTED_TESTS 1075`；fulltest 1075/0/0/0 |
| 台账 | 216 / 53 CLOSED / 153 OPEN / 10 CARRIED；段 **77** |

## 二、分歧裁决（四份外审件逐条，证伪优先）

| # | 争点 | 裁决 | 改方向 | 依据 |
|---|---|---|---|---|
| 1 | 门闩 stop 泄漏修法（报告1「launch 补 else 或 finally」/ 报告3 方案A「await 并入 runOnce」/ stop 内清 flag） | **方案 A**：`session.awaitReady()` 移入 `runOnce` 的 try 首行 —— finally 恒覆盖，结构上消灭「绕过 finally 的路径」；stop() 清 flag 会引入「active run 提前解锁发送 ⇒ 快速重发撞 runner 互斥」回归面且 +2 行超顶格 | 是 | `ApprovalGenerationGate.kt:42-47` stop 只关 accepting 不改代次；`ChatViewModel.kt` finally 的 isCurrent 守卫闭合泄漏；行数净 0（init 合并腾 2 行） |
| 2 | 计划语义六面三选一（ⓓ 截止 W103 开波前） | W105 翻案：目标 B+C+分支隔离（A 保留底座）；**A（按 W101 形态收口）**：B 与 43500 冻结硬冲突（250–300 行 vs 余 37 / `core-chat-state` 余 1）；C 不解决语义射程核心缺口且占 `feature-chat` 行位；A 实质内容 W102 已落地。**登记两态**：A 内容 ✅ + 六面 ⛔ 未达边界（见 §〇 清单第 4 件） | 是（方向层，用户授权） | 冻结语义 `arch-guard.sh:284-287`；w102-dispatch §六 截止条款 |
| 3 | 冻结值对账扫描面扩否（报告2 建议扩 docs/w10\*-\*.md / 报告1 建议只写射程） | **不扩**：`docs/w102-dispatch.md:82` 与 `docs/06-deferred-ledger.md:1691` 含 43300 的**历史叙述**（描述 W101 缺陷），盲扩必假红；改为把扫描面清单写进判据输出（每次运行打印）+ 「新文档引入终态句式须评审入面」钩子 | 是（采纳报告1） | 实测 grep 三句式在两文件的命中行；正则 `arch-guard.sh:1037` 会命中 |
| 4 | m_g10_cap3 是否本波补（报告3 P3-1） | **补**：第三句式「合计上限 ≈ N」落点 `01-architecture.md:142` 全仓唯一，原 selftest 只覆盖前两句式 ⇒ 真实覆盖缺口 | 是 | 【W104 时点动作，已回退】当时 paper 正控喂两纸（w103 旧纸 47/47 + w104 新纸 48/48）；本波自身时点只有 47/47，`m_g10_cap3` 真红（g6 + 审查席独立复跑） |
| 5 | W9-08 销账三件套 / g6 纸内三件自洽（手工可选判据，不接 CI；非持续回归；head↔树绑定留待专门判据波）是否入本波 | **均不入**：W9-08 需专门真机构造波（报告2 的 W103 路线未含；用户「不仓促」）；g6 轻判据需设计防误报 ⇒ ⓒ 部分兑现（登记 W104；实体已由 W102 干净树重取修掉，属防复发） | 否 | 台账 W9-08 行「到点预设、销账权在用户」；g6 现态 61acb55/46→883c5f9/47 |

**方案席红队**：四项裁决全部同意（独立实读复现，含五处时序窗口排查与行数复算）；审查席全项通过（见 §四）。

## 三、批次与代码落点（批A `883c5f9` 单笔，10 文件 / +72 −18）

| 面 | 文件 | 改动 |
|---|---|---|
| P1① 门闩 | `core-chat-state/.../ChatViewModel.kt` | `send` 运行体的 `session.awaitReady()` 移入 `runOnce` try 首行 ⇒ 等待窗口内被 stop 时 isActive=false 提前 return 仍走 finally（isCurrent 守卫通过）复位 isStreaming；init 块合并腾行，**净 0 行**（500/500 顶格保持） |
| P1① 判据 | `core-agent/.../ApprovalGenerationGateTest.kt` | +1：`stopKeepsGenerationCurrentSoRunOnceFinallyCanResetStreaming` 钉住「stop 不改代次」承重不变量 |
| P1② 取值 rc | `scripts/arch-guard.sh` | G10 对账三载体 `-f` 先验（缺件 ⇒ FAULT detail）+ grep rc 捕获（rc≥2 ⇒ FAULT，不再被管道末端 sort 吞掉）+ 扫描面打印进输出（占位符风格，不自命中） |
| P3-1 正控 | `scripts/arch-guard-selftest.sh` | +`m_g10_cap3`（架构主表第三句式变异）⇒ 46→**47**；repo/work 输出脱敏（ⓒ 钩子②） |
| ⓒ 钩子① | `scripts/register_late_anchor.py` + `scripts/tests/test_register_late_anchor.py` | `--check-runs` 空输入 rc=0 → **FAULT rc=2**；`test_empty_green` → `test_empty_input_fault`（断言 2） |
| 测试对账 | `.github/workflows/build.yml` | `EXPECTED_TESTS 1075 → 1076` |
| 首笔登记 | `docs/w102-dispatch.md` | §五 补 W102 tip 双 run 表内行（`47958429944` Build + `47958430008` Secret @ `1fb6f53`）+ 契约㉒ 订正（含 evidence 批次 Build 实跑 ⇒ **双行都补**）；§〇 #7 制品清单位置注记（工作区根、不入库） |
| 估值标注 | `docs/01-architecture.md` / `docs/notes/w101-line-budget-ruling.md` | 773 / −56 / 73 / `43473` 标**过程估值**（不可复现的未提交中间态），可复算口径 = §5.1 提交级硬数（W103 订正，外审 P2-4） |

## 四、判据（机器输出，提交后干净树重取）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | **PASS ok=27 vacuous=1 violation=0 fault=0**；21 模块；全仓 **43463/43500** | `g1_archguard_w103.txt` |
| 冻结值变异 | 护栏 1 / 护栏 2 / **第三句式**（本波新增）写回 43300 ⇒ **三条 detail 分别归因**；载体缺件 ⇒ `载体文件缺失` + `取值命令 rc=2` 双 FAULT；射程外形态 PASS | `g1b_mutation_w103.txt` |
| G11 同名重载 | `VIOLATION 例外键不唯一`；三文件还原 sha256 逐字一致 | 同 `g1b` |
| w55 | 22 认领 / 14 渲染 / 11 哨兵 rc=0 | `g2_w55_w103.txt` |
| fulltest | **1076 / 0 / 0 / 0**（19 模块 + 2 豁免） | `g3_fulltest_w103.txt` |
| 本地编译 | `:app:assembleDebug` **BUILD SUCCESSFUL**（1m23s） | `g4_build_w103.txt` |
| 真机（Android 13） | D1 冷启发送正控 / D2 `plan_set` 审批 + 五格 0/3 / D3 推进第 1 步 1/3 / D4 推进至 3/3；journal 382→390（4 对零孤儿） | `g5_device_w103.txt` |
| selftest | **w103 纸 47/47 PASS**（551s；43 CASES + 4 独立控制；本波判据批后为 47）。【W106 订正】原「47/47 + 48/48 双口径」与本行括注 43+4=47 自相矛盾，回退为各自时点：w104 纸 48/48（44 CASES + 4 独立控制，W104 加 `m_g10_cap4`）；双写口径说明只保留在 `verify_manifests_w105_final.txt` §口径说明 | `g6_selftest_w103.txt` |
| `@Test` | **1076** = `EXPECTED_TESTS 1076`（审查席以 CI 严格口径独立复算） | — |
| Python | `register_late_anchor` 全套件含新用例 OK；全 scripts 套件 72 tests OK（审查席实跑） | — |
| 证据清单 | 见 `MANIFEST_w103.txt` / `verify_manifests_w103_final.txt` | — |

### 四.1 真机观测（不截图、不回灌整段 logcat）

| # | 场景 | 观测 | 判定 |
|---|---|---|---|
| D1 | 冷启 → 发送 `W103D1 probe` | 回复正常渲染；journal `run_started/run_settled` 配对（activeMs=5948、tools=3、cancelled=false） | ✅ 正控 |
| D2 | `plan_set` 建三步计划 | 「工具 plan_set 请求授权」→ 允许一次 → 计划块「已完成 0/3」+ 三步五格 | ✅ |
| D3 | `plan_update` 推进第 1 步 | 表头 0/3 → **1/3** | ✅ |
| D4 | `plan_update` 推进第 2 步 | 表头 1/3 → **3/3**（模型一次推进两步，模型侧行为如实登记） | ✅ |

> 未行使：冷启**首帧窗口内**发送 / 等待窗口内 stop（毫秒窗口 adb 不可构造）⇒ 门闩兜底以 JVM 判据行使
> （新用例钉住不变量）+ D1 正控，窗口本身 ⚠️；MCP 端到端 ⇒ ⛔vacuous（用户明示不测）。
> deviceLogTail（agent-0.log 尾）：prefix `changed=none`/`HISTORY` 稳定、`auto_compact=noop
> reason=below_trigger` 正确行为；应用写入侧已脱敏，入仓前复扫零敏感形态。

## 五、CI 四字段（权威登记面）

| run | workflow | status / conclusion | head | 说明 |
|---|---|---|---|---|
| `47958429944` | Build | completed / success / push | `1fb6f53` | **W102 文档/证据批 tip**（W103 首笔补登记；含 `evidence/*.txt` ⇒ Build 实跑五 job；公开 API 实取） |
| `47958430008` | Secret scan | completed / success / push | `1fb6f53` | 同 head 绿（W103 首笔**双行**补登记） |
| `47989724416` | Build | completed / success / push | `883c5f9` | **W103 代码批（首笔）**：五 job 全 success（Lint / Secret / Arch guard 含 mutation selftest / Unit tests / Assemble）；`--check-runs` 差集过 ⇒ 首推即绿 |
| `47989724373` | Secret scan | completed / success / push | `883c5f9` | 同 head 绿 |
| `47990743604` | Build | completed / success / push | `5f5fc2b` | **W103 文档/证据批 tip**（本波批C 行登记；五 job 全 success；公开 API 实取） |
| `47990743556` | Secret scan | completed / success / push | `5f5fc2b` | 同 head 绿 |
| `48004382884` | Secret scan | completed / success / push | `3ddcbd8` | **W103 收尾批 tip**（W104 首笔补登记，W104 订正；批C 纯 `docs/**` ⇒ Build 按 `paths-ignore` 0 run，**只补 Secret 单行**；公开 API 实取四字段） |

> 差集口径：`BASE_SHA` = 上一远端 tip，只查该 tip 的 run。本波首笔 BASE = `1fb6f53` ⇒ 上表前两行
> 已进**同一笔**（`883c5f9`）故首推不红。契约㉒（W103 订正版）：**最后一批（含 evidence，Build 实跑）
> 的 run 由下一波首笔同批补登记，Build + Secret 两条都补** —— 本波批A 两条 run 由批B §五表内行登记，
> 本波 tip（`5f5fc2b`，文档/证据批）两条 run 由本波批C 表内行登记；批C 自身 run 由 W104 首笔补登记。
>
> **W104 首笔订正（契约㉒ 两分支）**：`48004382884`（Secret/success/push@`3ddcbd8`）已于 W104 首笔
> 补入上表 —— 批C 纯 `docs/**`（无 evidence）⇒ Build 按 `build.yml:54-56` 的 `paths-ignore` 为 0 run，
> 故**只补 Secret 单行**，不存在可补的 Build run。契约㉒ 分两分支：① **末批含 evidence**（Build 实跑）
> ⇒ 下一波首笔补 Build + Secret 双行；② **末批纯 `docs/**`**（Build 0 run）⇒ 下一波首笔只补 Secret 单行。
> 本行即分支② 的先例（对照 W101 收尾 `60150f8` 仅补 Secret `47885438183`）。原件按 W103 交付锚
> `3ddcbd8` 取回；`ci_runs_w103.txt` 抬头「两者内容一致」系 `5f5fc2b` 批B 时点快照，终态以本表为准。

## 六、未行使与待裁（如实）

| 项 | 状态 | 说明 |
|---|---|---|
| 冷启首帧窗口发送 / 等待窗口内 stop | ⚠️ 结构 + JVM 判据 + D1 正控 | 毫秒窗口 adb 不可构造；兜底修复由新 GateTest 用例钉住不变量 |
| 计划语义六面 | ⛔ 未达边界（W105 翻案：目标 B+C+分支隔离，A 底座保留，见 §〇；缺口不销账） | 见 §〇 清单第 4 件；不销账、不写成通过 |
| MCP 端到端 | ⛔vacuous | 用户明示不测 |
| `skill_create` 模型侧 / `branch()` UI / `toolsGraph` 严格 per-session | ⛔ 维持未做 | 范围外 |
| `PlanStateHolder` LRU 逐出后 UI 镜像 | ⚠️ 登记 | 现役无「切回旧会话」入口 ⇒ 路径不可达 |
| 计划 `in_progress` / `blocked` 两格真机 | ⛔vacuous | 本波真机出现 待办/完成 两态（D2–D4） |
| `check-runs` 空输入兜底 | ✅ 本波兑现（ⓒ 结） | rc=0 → FAULT rc=2 + unittest |
| selftest 自行脱敏 | ✅ 本波兑现（ⓒ 结） | repo/work 输出掩码；g6 纸不再需要抓取时过滤 |
| g6 纸内三件自洽（手工可选判据，不接 CI；非持续回归；head↔树绑定留待专门判据波） | ⓒ 部分兑现（登记 W104） | 需设计 head↔CASES 数防误报校验 |
| W9-08 销账三件套 | 维持挂账 | 需专门真机构造波；到点预设、销账权在用户 |

## 七、边界与守恒

- 零新增 G 编号 / CI job / 挂账号 / Gradle 模块；模块 21。
- `TOTAL_LINE_CAP` **43500 不动**；全仓 43463（余 37）；`ChatViewModel 500/500`、`core-chat-state 1499/1500` 顶格保持（净 0 行修复）。
- 台账状态列零动（216 / 53 / 153 / 10）；段 77 → **78**；零销账；本段 NO_IDS（常驻载体 = 本件 §〇）。
- 隐私：无截图 / 端点标识 / 设备型号与序列号 / 凭据 / 整段 logcat 入仓；真机证据只留文本观测、账本摘要与诊断尾；g4 构建日志按惯例 `<workspace>` 脱敏。
- 判据射程（如实）：「冻结值对账」只认三句式 × 三文件（扫描面已打印进每次运行输出）；`上限定为 N`、`43,300`、历史叙述属射程外（Block C PASS 为证）。
