# W107 派单与执行记录 — 结构专波执行（`:core-chat-history` 下沉）+ 外审 P1/P2 收口

> **性质**：本波是**真代码波**（结构专波，用户本波字面「结构专波于此波执行」）。基线 `c9acb25`（W106 tip）。
> 判定四态 `✅/⚠️/⛔/⛔vacuous`；**未触发 ≠ 通过**。
> 用户字面全文：「读取记忆及上波 handoff 交接文档，继续按照计划修复遗留问题……读外审查报告……结构专波于此波执行，不要为了 KPI 而出现仓促导致出问题，仔细一步步处理；MCP 暂不测试；改完本地编译后进行本地功能 adb 调试（工作空间里编译工具），真机测试没问题老规矩推仓库及 CI 构建……收尾契约验收物老规矩那样，交外部审查团队的制品清单（不含会话历史、凭据、端点标识、建议下一链做什么），本次任务停于此，交由外部团队审查。」

## 〇、用户输入 → 执行对账 + 总裁待决事项常驻清单（六件统一表）

| # | 用户要求 | 执行 | 状态 |
|---|---|---|---|
| 1 | 读记忆 + 上波 handoff + 四份外审件 | 全读；四份报告逐条落点回源码/脚本核实（方案席出定稿 + 闸门席自证 + 主理人自检三方） | ✅ |
| 2 | 「结构专波于此波执行」 | **执行**：`:core-chat-state` 三文件 424 行下沉为第 22 个模块 `:core-chat-history`；拆的是行数不是上限 | ✅ |
| 3 | 「不要仓促，仔细一步步处理」 | 分席串行：方案席定稿 → 开发席搬移 → 闸门席接守卫链 → 主理人补正/串行跑闸门；selftest 与 fulltest 独占不并发 | ✅ |
| 4 | 修复遗留问题（外审 P1/P2） | 47/48 时点 6 处、台账 W104 head 口径、g0 差集口径、常驻表并 g6+分支隔离、W105 白名单时点、集中勘误索引、契约㉒ 补登 | ✅ |
| 5 | MCP 暂不测试 | 未测；⛔vacuous | ✅（按指令） |
| 6 | 本地编译 → adb 真机 → 推仓库 + CI | 见 §四 / §五 | 见 §四 / §五 |
| 7 | 收尾契约 + 外审制品清单 | 四处数字相等（验收物 §八）；清单落工作区根（不入库） | ✅ |

**常驻六件表**（权威面 = 本表 = 验收物 §二.1 = 交接 §五 = 台账 W107 段；W106 四件表保留为历史形态并指向本表）：

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数上限 `43500` 冻结 | 用户明示不解冻 | 全仓 **43463/43500**（与 W106 逐字相同 ⇒ 拆分是搬家）；**余 37 不结转** |
| 2 | tip run 递归死结闭环方式 | 呈用户字面、不代裁 | 三选项仍待用户；本波按分支①补 W106 tip 双 run |
| 3 | 销账三件套是否开专门构造波 | 呈用户字面、不代裁 | 维持挂账，本波不开专门构造波 |
| 4 | 隐私历史重写 | 待用户三选项裁决、不代裁 | 三选项仍未裁决，本波不动、不 force-push |
| 5 | 分支隔离「未来是否要让分支间计划互相隔离」新语义 | 呈用户给值 | 规则值现状已落纸（W106 §五 #13），不冒充「已实现隔离」 |
| 6 | g6 head↔树绑定截止波 | 呈用户给波号（W107 起并入本表，外审 P2-1 收口） | 本波 g6 纸按 `--selftest-paper` 三件自洽出**完整 49 行纸**；head↔树绑定仍无截止波 |

## 一、一句话

用户字面「结构专波于此波执行」落地：`:core-chat-state` 的 `ManualCompress` / `ChatHistoryMapper` / `StreamFlushBuffer`（238+134+52=**424 main 行**）纯搬迁为第 22 个模块 **`:core-chat-history`**（400/600）；另 3 份测试 489 行（269/123/97，含 27 个 `@Test`）随迁。【W108 订正】原「424 行含 27 个 @Test」把 main 行数与测试数混写，二者分属不同源集。——包名保留 `feature.chat`、下游 import 零改动、可见性放宽**最小集 6 处**（`SUMMARY_TOKENS_RESERVE` 与 `ChatBubble.toHistoryMessages()` 保持 `internal`）、全仓 `43463/43500` **一字未变**（零净增）。同波接守卫链**第 8 扫描面 `LINE_CAPS` 覆盖**（补掉「删掉新模块行数预算行无人判红」的结构空洞）并补外审三份报告的 P1/P2 收口（47/48 时点、台账 head 口径、g0 差集口径、常驻六件表、勘误索引、契约㉒ 补登）。

## 二、用户已给字面 → 执行（不再代裁）

| 方向项 | 用户字面 | 本波执行 |
|---|---|---|
| 结构专波 | 「于此波执行」 | ✅ 执行（第 22 模块落地；不再写「⚠️ 待确认」、不再新开方向类待字面项） |
| 落点与代价 | W106 机器纸 424 行/8 internal | ✅ 424 行如实搬；**8 → 最小 6**（少放宽 2 处永久 API 面，实读外部引用为 0） |
| 六面生产代码（批1–4） | W105 分四批、不要求一波全绿 | ⛔ 本波未开工（用户本令只指结构专波；不夹带功能增量） |
| MCP | 「暂不测试」 | ⛔vacuous（未测） |

## 三、代码与文档落点

### 3.1 代码（本波第一次有 Kotlin 结构改动，但**零功能增量、零净增行**）

| 面 | 文件 | 改动 |
|---|---|---|
| 新模块 | `core-chat-history/build.gradle.kts` | 新建：`namespace = ...feature.chat.history`；`api(model/chat/context)` + `implementation(kernel)` |
| 搬迁（main） | `core-chat-history/src/main/.../feature/chat/{ManualCompress,ChatHistoryMapper,StreamFlushBuffer}.kt` | 与 HEAD 原件逐行 diff **只有 6 条 `-internal`**（238/134/52 行不变） |
| 搬迁（test） | `core-chat-history/src/test/.../feature/chat/{ManualCompressTest,ChatHistoryMapperTest,StreamFlushBufferTest}.kt` | 与 HEAD 原件 **byte-identical**（269/123/97；27 个 `@Test` 随迁） |
| 消费者 | `core-chat-state/build.gradle.kts` | `implementation(project(":core-chat-history"))`（不用 api：类型不进公开签名；不加 `testImplementation(project(...))`——`implementation` 已进本模块 test 编译面） |
| 消费者 | `feature-chat/build.gradle.kts` | `implementation(project(":core-chat-history"))`（`ChatErrorPanel.kt:171` 用 `MANUAL_COMPRESS_NOOP`；用到的符号由用它的模块自己声明，W95 `:core-log` 同款） |
| 工程 | `settings.gradle.kts` | `include(":core-chat-history")` |
| 守卫链 | `scripts/arch-guard.sh` | `MODULES` 21→22、`LINE_CAPS` +1（`core-chat-history\|400\|600`）、`FORBIDDEN_EDGES` 22 行（18 行追加 + 3 行放行 + 1 行新增）、`MAIN_PATHS`/`CJK_SCAN_PATHS` +1、**G9 第 8 扫描面 `LINE_CAPS` 覆盖断言** |
| 守卫自测 | `scripts/arch-guard-selftest.sh` | `preflight` 22 模块；新增独立树正控 `m_g9_linecap`（删 `LINE_CAPS` 行 ⇒ G9 红）48→**49** |
| 架构文档 | `docs/01-architecture.md`、`AGENTS.md` | 依赖拓扑、行预算表、模块→包名表、可见性放宽登记（6 处）、W107 注 |

**调用点零改动**：`ChatViewModel.kt:75/:238`、`ConversationOps.kt:217/:300/:370`、`SessionFootprint.kt:50` 四个 main 文件与三份留守测试**一字节未动**（同包 `feature.chat`）。

### 3.2 外审 P1/P2 收口（纯文档）

| 外审点 | 落点 |
|---|---|
| P1-① 47/48 双写残留 | 6 处加「【W104/W105 时点动作】」标记（`w103-dispatch:47`、`w104-dispatch:41/:81`、`w104-acceptance:35`、`handoff-wave104:41`、`w105-dispatch:41`、`w105-acceptance:53`） |
| P1-② 台账 W104 段 head 口径 | `06-deferred-ledger:1725` → 「提交前干净生产树生成、随本笔入仓」 |
| P1-③ 方向终态被重挂 | 本波以「执行」登记，不再写「待确认」 |
| P2-1 常驻表缺 g6 / 分支隔离 | 本卡 §〇 六件表（唯一权威面）+ `w106-dispatch §〇` 指向说明 |
| P2-2 g0 差集口径 | `06-deferred-ledger:1755`、`w106-dispatch:83` 注成「登记面 3 / tip 差集 2」 |
| P2-3 本波 g6 纸不满足自己判据 | 本波 `g6_selftest_w107.txt` 按 `--selftest-paper` 三件格式出**完整 49 行纸** |
| P2-4 W105 白名单件数过时 | `w105-acceptance:106` 加时点订正（实算 9 件，W106 另 9 件不混算） |
| P2-4（第二份）集中勘误索引 | `evidence/raw/w107/g0_errata_index_w107.txt` |
| P2-5 本波 tip run | 契约㉒：`w105-dispatch §五` 补 W106 tip 双行；本波 tip 由 W108 首笔补 |

## 四、判据（机器输出，证据件入 `evidence/raw/w107/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；**22 模块**；G9 六方一致（含 `LINE_CAPS=22`、`CJK=21`）；全仓 **43463/43500** | `g1_archguard_w107.txt` |
| 拆分实物 | 424 = 238+134+52；可见性 6 处（2 处保留 internal）；随迁测试 byte-identical；消费者实现边各 1 条 | `g1_split_metrics_w107.txt` |
| w55 | 见件 | `g2_w55_w107.txt` |
| fulltest | **1076 / 0 / 0 / 0**（`:core-chat-history` 27 + `:core-chat-state` 19 = 拆前 46 不变；覆盖 20 模块 + 2 豁免） | `g3_fulltest_w107.txt` |
| 本地编译 | BUILD SUCCESSFUL（`:app:assembleDebug`） | `g4_build_w107.txt` |
| 真机 | 冷启发送正控 + journal 推进；不回灌整段 logcat、不截图 | `g5_device_w107.txt` |
| selftest | **49/49 PASS**（45 CASES + 4 独立控制；含 `m_g9_linecap` 真红；901s 独占） | `g6_selftest_w107.txt` |
| 隐私门禁 | 三路 0 rc=0 | `g7_secretgate_w107.txt` |
| 必红变异 | MV-1..MV-5 真树注入→判红→还原 sha256 一致 | `g8_mutation_w107.txt` |
| verify-manifests | 见绿纸 | `verify_manifests_w107_final.txt` |
| CI 四字段 | W106 tip 双 run 补登（W107 首笔）；本波 tip 不硬写，由 W108 首笔按契约㉒ 补登记【W108 订正】原「+ 本波 tip run 四字段」与 g0「不硬写本波 tip」冲突，删去 | `g0_ci_runs_w107.txt` |

**并发纪律**：selftest 与 fulltest 串行独占、绝不并发；证据件均在提交前干净生产树上生成（`head = c9acb25…`、`dirty = yes`）。

## 五、CI 四字段（权威登记面 = `docs/w105-dispatch.md` §五）

| run id | 类型 | head | 说明 |
|---|---|---|---|
| `48097487431` | Build | `c9acb25` | W106 tip（W107 首笔补登记；分支①） |
| `48097487858` | Secret scan | `c9acb25` | W106 tip（同上） |
| 本波 tip | Build + Secret | 本波提交 | 由 W108 首笔按契约㉒ 补登记；本波不硬写本波 tip |

## 六、边界与守恒

- **0 功能增量**：生产行为零变化（纯搬迁 + 可见性放宽 + 依赖接线）；`TOTAL_LINE_CAP 43500` 不解冻、全仓 43463 **零净增**（424 行是搬家不是扩容）。
- 模块 21 → **22**；`@Test` **1076** 不变；`build.yml EXPECTED_TESTS` 一字不动；零新增 G 编号（新增的是 G9 的第 8 扫描面断言，W95 第 7 项同款）。
- 台账状态列零动（216/53/153/10）；零销账；段 81 → 82。
- `core-chat-state` 上限 1500、`ChatViewModel` 500/500 一字不动（腾的是**模块**行位 1499→1075，**不是**单文件行位）。
- MANIFEST_w105 / MANIFEST_w106 锁件一字未动；`evidence/raw/w106/g0_ci_runs_w106.txt` 不回改（订正走 `g0_errata_index_w107.txt`）。
- 隐私：不截图；deviceLogTail 过脱敏门、整段 logcat 未回灌；端点标识 / 设备型号 / serial / 凭据 / 本机路径按边界不复述。
- handoff 正文零复合挂账编号（G20）。

## 七、交外审制品

清单 = 工作区根 `W107_外审制品清单.md`（不入库）。不含：会话历史 / 凭据 / 账号字段 / 端点标识 / 设备型号 / 本机路径 / 整段 logcat / 截图 / 「建议下一链做什么」。任务停在交外部团队审查前。
