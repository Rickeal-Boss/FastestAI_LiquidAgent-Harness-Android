# W108 派单与执行记录 — 判据修补波（G9 第 9 面值对账 + 作用域收窄 + 外审 P2/P3 口径收口）

> **性质**：判据修补波，**零功能增量**。基线 `d771e9a`（W107 tip）。生产 Kotlin 零行改动（仅 `:core-chat-history/build.gradle.kts` 一条依赖作用域），全仓 **43463/43500 一字不动**（余 37 不结转）。
> 判定四态 `✅/⚠️/⛔/⛔vacuous`；**未触发 ≠ 通过**。
> 用户字面：「读取记忆及上波 handoff……继续按照计划修复遗留问题……读三份外审报告；不要为了 KPI 仓促，仔细一步步处理；MCP 暂不测试；改完本地编译后进行本地功能 adb 调试（工作空间里编译工具）；真机测试没问题老规矩推仓库及 CI 构建……按往常回灌脱敏 deviceLogTail，不回灌整段 logcat，不回灌凭据/未打码账号字段；收尾契约验收物老规矩；交外部审查团队的制品清单（不含会话历史、凭据、端点标识、建议下一链做什么），本次任务停于此，交由外部团队审查。」

## 〇、用户输入 → 执行对账 + 总裁待决事项常驻清单（七件统一表）

| # | 用户要求 | 执行 | 状态 |
|---|---|---|---|
| 1 | 读记忆 + 上波 handoff + 三份外审件 | 全读；三报告逐条回源码/脚本/证据件核实（方案席 429 配额失败 ⇒ 主理人接手，不重试） | ✅ |
| 2 | 修复遗留问题 | G9 第 9 面补「LINE_CAPS 值 ↔ 预算表对账」防复发；预算表补 `core-context` 缺行；6 P2 + 4 P3 口径收口；契约㉒ 补登 | ✅ |
| 3 | 「不要仓促，仔细一步步处理」 | 串行：代码 → arch-guard → G9 定向 selftest → fulltest 独占 → selftest 全套独占 → 编译 → 真机 → 推仓；每步实证后才进下一步 | ✅ |
| 4 | MCP 暂不测试 | 未测；⛔vacuous | ✅（按指令） |
| 5 | 本地编译 → adb 真机 → 推仓库 + CI | 见 §四 / §五 | 见 §四 / §五 |
| 6 | 回灌脱敏 deviceLogTail / 不回灌整段 logcat / 不回灌凭据与未打码账号 | 见 §四 g5 | ✅ |
| 7 | 收尾契约 + 外审制品清单 | 四处数字相等（验收物 §八）；清单落工作区根（不入库） | ✅ |

**常驻七件表**（权威面 = 本表 = 验收物 §二.1 = 交接 §五 = 台账 W108 段；W107 六件表保留为历史形态并指向本表）：

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数 43500 冻结 | 用户明示不解冻 | 43463/43500 与 W107 逐字相同；余 37 不结转 |
| 2 | tip run 递归死结闭环方式 | 呈用户字面、不代裁 | 三选项仍待；本波按分支①补 W107 tip 双 run |
| 3 | 销账三件套是否开专门构造波 | 呈用户字面、不代裁 | 维持挂账，本波不开 |
| 4 | 隐私历史重写 | 待用户三选项裁决、不代裁 | 不动、不 force-push |
| 5 | 分支隔离「未来是否要让分支间计划互相隔离」新语义 | 呈用户给值 | 规则值现状已落纸（W106/W108 补引 PlanTools/AppContainer），不冒充已实现 |
| 6 | g6 head↔树绑定截止波 | 呈用户给波号 | 本波纸按 `--selftest-paper` 三件自洽出完整 50 行纸；绑定仍无截止波 |
| 7 | 方向2 剩余口径（cap 微调 / 腾出 425 行用途 / 六面开波条件） | 呈用户排期输入、不代裁 | 拆分已由 W107 执行；本项挂账，不把「腾行已兑现」写成「缺口可销」 |

## 一、一句话

W107 是首次真代码结构波（424 main 行下沉为第 22 模块，零净增），三份外审一致「可收、不返工、零 P1」，剩余 6 P2 + 4 P3 全是**口径精度与防复发缺口**。W108 只对最实的一处动判据：G9 第 8 面只断「模块在 LINE_CAPS 有行」，不断「cap 值正确」——外审实测单边把 `|400|600` 改成 `|400|6000` 仍全绿。本波补**第 9 面「LINE_CAPS 值 ↔ 架构预算表逐模块对值」**（零新增 G 编号）+ 独立树正控 `m_g9_linecap_value`（49→50），并补上预算表历史缺的 `core-context|400|1650` 行。另收窄 `:core-chat-history` coroutines 依赖作用域（implementation→testImplementation），不改生产行为。

## 二、代码与判据落点

| 面 | 文件 | 改动 |
|---|---|---|
| 守卫链 | `scripts/arch-guard.sh` | G9 新增第 9 扫描面：解析 `docs/01-architecture.md` §二预算表 22 条，与 `LINE_CAPS` 逐模块对 fcap/tcap；缺行/值不等 ⇒ detail 判红；解析 0 行 ⇒ FAULT（fail-closed），OK 串加 `预算表对值=22` |
| 预算表 | `docs/01-architecture.md` | §二补 `:core-context\|400\|1650` 行（W7 既有 cap，历史漏登记；W108 账实修补，非 cap 变更） |
| 守卫自测 | `scripts/arch-guard-selftest.sh` | 新增独立树正控 `m_g9_linecap_value`（预算表单边抬高 cap ⇒ G9 红），49→**50**；batch 跳过表加第三项 |
| 依赖作用域 | `core-chat-history/build.gradle.kts` | `implementation(libs.kotlinx.coroutines.android)` → `testImplementation(...)`（main 零引用、仅随迁测试用 runBlocking） |
| 口径订正 | `docs/w107-dispatch.md` / `handoff-20261208-wave107.md` / `w105-dispatch.md` / `w105-acceptance.md` / `06-deferred-ledger.md` / `analysis/w107-acceptance.md` | 424 分源集措辞、派单 §四 CI 行、验收 §九时态、抬头两件→全、PlanTools/AppContainer 补引、台账 W103 段时点注 |
| 勘误索引 | `evidence/raw/w108/g0_errata_index_w108.txt` | 6 P2 + 4 P3 逐条落点；已入链证据件不回改 |

**零新增 G 编号**：新增的是 G9 第 9 扫描面（W95 第 7 项 / W107 第 8 项同款），不新增 G 号 / CI job / 模块 / 挂账号。

## 三、外审 P2/P3 收口（逐条可 grep）

| 外审点 | 落点 |
|---|---|
| 报告② P2-① / 报告③ P3-2：LINE_CAPS 值无判据 | G9 第 9 面 + `m_g9_linecap_value` 正控（本波唯一判据逻辑改动） |
| 报告① P2-2：424 行含 27 @Test 混写 | 三处改「424 main 行 + 489 测试行（27 @Test）」，加【W108 订正】 |
| 报告① P2-3：派单 §四 / 验收 §九 CI 口径矛盾 | 派单删「本波 tip 四字段」；验收改「按契约㉒ 后置补登」 |
| 报告① P2-4：四载体统一名实 + 抬头两件 | 台账 W108 段用同一张七件表；w105-dispatch 抬头订正列全 |
| 报告① P2-5：PlanTools/AppContainer 引用 | w105-acceptance §五 #13 补引，逐行回源属实 |
| 报告① P2-5 / 报告③ P3-1：时点标记计数 | 勘误索引 §二并列三口径（6 文件 / 7 行 / 8 含台账）；台账 :1711 加注 |
| 报告① P2-6 / 报告② ⑤：g1 纸数字来源 / include 3 个 / g0 占位符 | 勘误索引 §三逐条登记，已入链证据件不回改 |
| 报告③ P3-3：勘误索引分解账 off-by-one | 勘误索引 §三登记实算 3+10+1+9 |
| 报告③ P3-4：coroutines 作用域偏宽 | implementation → testImplementation |
| 报告② P2-③：六面措辞轻回潮 | 七件表 #7 写「待用户排期输入」，不说「待用户方向」（方向已给） |

## 四、判据（机器输出，证据件入 `evidence/raw/w108/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；22 模块；G9 含**预算表对值=22**；43463/43500 | `g1_archguard_w108.txt` |
| G9 定向 selftest | 3/3 PASS（ghost include / LINE_CAPS 缺行 / 预算表单边抬高 cap） | `g8_mutation_w108.txt` |
| fulltest | 1076/0/0/0 | `g3_fulltest_w108.txt` |
| 本地编译 | BUILD SUCCESSFUL；APK 字节数见件 | `g4_build_w108.txt` |
| 真机 | 冷启发送正控 + journal 推进；不截图、不回灌整段 logcat | `g5_device_w108.txt` |
| selftest 全套 | 50/50 PASS（46 CASES + 4 独立控制） | `g6_selftest_w108.txt` |
| w55 | 22/14/11 rc=0 | `g2_w55_w108.txt` |
| 隐私门禁 | 三路 0 rc=0 | `g7_secretgate_w108.txt` |
| 作用域收窄 | main 零 `kotlinx.coroutines` 引用；test 12 处 runBlocking；编译绿 | `g1_scope_w108.txt` |
| verify-manifests | 见绿纸 | `verify_manifests_w108_final.txt` |
| CI 四字段 | W107 tip 双 run 补登；差集正控 rc=0 / 负控 rc=1 | `g0_ci_runs_w108.txt` |

**并发纪律**：selftest 与 fulltest 串行独占、绝不并发；证据件均在提交前基线生成（`head = d771e9a…`、`dirty = yes`）。

## 五、CI 四字段（权威登记面 = `docs/w105-dispatch.md` §五）

| run id | 类型 | head | 说明 |
|---|---|---|---|
| `48119355752` | Build | `d771e9a` | W107 tip（W108 首笔补登记；分支① 含 evidence ⇒ 双行） |
| `48119355889` | Secret scan | `d771e9a` | W107 tip（同上） |
| 本波 tip | Build + Secret | 本波提交 | 由 W109 首笔按契约㉒ 补登记；本波不硬写本波 tip |

## 六、边界与守恒

- **0 功能增量**：生产 Kotlin 零行；`TOTAL_LINE_CAP 43500` 不解冻、全仓 43463 零净增（预算表 +1 行是 markdown 文档，不计入 G10 的 `src/main` Kotlin 口径）。
- 模块 22；`@Test` 1076 不变；零新增 G 编号 / CI job / 挂账号；段 82 → 83；状态列零动（216/53/153/10）。
- MANIFEST_w105 / w106 / w107 锁件一字未动；W107 已入链证据件不回改（订正走 `g0_errata_index_w108.txt`）。
- 契约㉒：本波 tip run 由 W109 首笔补登记；本波不硬写本波 tip。
- 隐私：不截图；deviceLogTail 过脱敏门、整段 logcat 未回灌；端点标识 / 设备型号 / serial / 凭据 / 本机路径不复述。
- handoff 正文零复合挂账编号（G20）。

## 七、交外审制品

清单 = 工作区根 `W108_外审制品清单.md`（不入库）。不含：会话历史 / 凭据 / 账号字段 / 端点标识 / 设备型号 / 本机路径 / 整段 logcat / 截图 / 「建议下一链做什么」。任务停在交外部团队审查前。
