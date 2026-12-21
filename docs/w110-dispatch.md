# W110 派单与执行记录 — 六面生产代码批1–4 开工（功能波）+ 批0 腾行 + 判据收口

> **性质**：本波执行记录。用户字面：「读取记忆及上波 handoff 交接文档……读审查报告（W109 深度审查 / W102–W109 八波合审 / W109 第三锚与口径精度呈主理人）……**不要为了 KPI 而出现仓促导致出问题，仔细一步步处理；六面生产代码批1–4 开工；MCP 暂不测试；改完本地编译后进行本地功能 adb 调试（工作空间里编译工具）；真机测试没问题老规矩推仓库及 CI 构建；收尾契约验收物老规矩，交外部审查团队的制品清单（不含会话历史、凭据、端点标识、「建议下一链做什么」）；本次任务停于此，交由外部团队审查**」。
>
> 判定四态 `✅/⚠️/⛔/⛔vacuous`；**未触发 ≠ 通过**。基线 `8140b57`（W109 tip）。**43500 不解冻（A1 维持）；MCP ⛔vacuous（明示不测）。**

## 〇、用户输入 → 执行对账 + 常驻八件（权威面，四处一致：本表 = 验收物 §二.1 = 交接 §五 = 台账 W110 段）

| # | 用户要求 | 执行 | 状态 |
|---|---|---|---|
| 1 | 读记忆 + 上波 handoff + 三份审查报告 | 全读；方案席独立勘察（只读）后发现 3 条 P1（行位到顶 / 注入源取镜像 / holder 并发窗）+ 11 项裁决，主理人自检后全部采纳 | ✅ |
| 2 | 不仓促 / 仔细一步步 | 分六步串行：批0 腾行 → 批1 → 批2 → 批3 → 批4 → 闸门/真机/推仓；每步后实测行位与编译，未一次性堆改动 | ✅ |
| 3 | **六面生产代码批1–4 开工** | 四批全部落地：批1 持久化 / 批2 注入+host 核验 / 批3 可展开+关键路径 / 批4 分支拓扑（见 §二） | ✅ 四批 / 设备正控齐 |
| 4 | MCP 暂不测试 | 未测 | ⛔vacuous（按指令） |
| 5 | 本地编译 → adb 真机 → 推仓 + CI | BUILD SUCCESSFUL（APK 70110468 字节）；真机四批逐面正控（journal 416→424）；推送 + CI 见 §五 | ✅ |
| 6 | 收尾契约 + 外审制品清单 | 四处数字相等；清单落工作区根 `W110_外审制品清单.md`（不入库）；停于交外审前 | ✅ |

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数 43500 冻结 | 用户明示不解冻 | 批0 腾行后全仓 **43491/43500**（终态）；余 9 不结转 |
| 2 | tip run 递归死结 | 呈用户字面、不代裁 | 三选项仍待；本波按分支①补 W109 tip 双 run（`48331472320`/`48331472298`） |
| 3 | 销账三件套（到点预设 / 真机构造 / 销账权） | 呈用户字面、不代裁 | 维持挂账（W16-03 等行状态列零动） |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；备份在仓外 |
| 5 | 分支隔离新语义（A5：分支间计划是否隔离） | 呈用户字面、不代裁 | 按**现状语义**（共享沙箱 ⇒ 共享计划）落批4；隔离属新语义，不发明 |
| 6 | g6 head↔树绑定截止波 | 呈用户字面给波号 | 无截止波；本波纸 52/52 自洽 |
| 7 | 方向2 剩余口径（cap 微调 / 425 行用途） | 呈用户排期输入、不代裁 | 本波行位由批0 收编解决（未调 cap）；425 行用途未定，挂账不销 |
| 8 | UI 大改放行门禁 | 用户已给方向字面 | A–E 清单 **本波大幅推进**（B1–B4 落地、E1 前置解除），但「全类核销」未齐 ⇒ UI 大改仍 ⛔ 不得先于核销 |

## 一、一句话

六面批1–4 在**43500 冻结 + 全仓余 37** 的硬约束下全部落地：先以「批0 KDoc 去重收编」腾出 100+ 行行位（非注释行零改动，仅 ChatScreen 一处等价抽取守 G11），再按批1 持久化（`PlanPersister` 端口 + `PlanFileStore` + 沙箱 `plan.json`）、批2 注入（`planSection` 段 + `plan_set` 门控）与**宿主核验**（工具侧真值为注入源、`plan_mirror=drift` 分家落账）、批3 可展开与「唯一 IN_PROGRESS = 当前节点」、批4 分支生产入口（复用 `resetForNewContext` + 共享沙箱计划）逐批落地；方案席 3 条 P1、审查席 1 条 P1（`syncPlanMirror` 挂起点缺代次门）与 2 条 P2 全部修复后，闸门全绿、真机四批逐面正控成立。生产行为新增 6 类、`@Test` 1076→1091。

## 二、代码落点（main 源集；测试不计 G10）

| 批 | 面 | 文件 | 改动 |
|---|---|---|---|
| 0 | 腾行 | `core-chat/ChatUiState.kt`、`EventReducer.kt`、`core-chat-history/ChatHistoryMapper.kt`、`ManualCompress.kt`、`feature-chat/ChatMessageList.kt` | KDoc 去重收编（只删重复叙述 / 跨仓对照，非注释行零改动） |
| 0 | 腾行（例外） | `feature-chat/ChatScreen.kt` | `ChatParamsSheet` 挂载抽为 `ChatParamsSheetHost`（守 G11 113 行）+ `onBranchConversation` 接线 |
| 1 | 真值源 | `core-agent/.../tool/tools/PlanTools.kt` | `PlanPersister` 端口；holder 懒加载 + `synchronized` 双检（先填 steps 再置 loaded）；replace/update 同锁写盘；`oneLineTitle` |
| 1 | 真值源 | `core-data/.../PlanFileStore.kt`（新） | 同步 File + 唯一 tmp 名 + rename；`load` 失败 null 且不覆盖损坏文件；`persist` best-effort |
| 1 | 真值源 | `core-data/.../AppContainer.kt` | `buildTools` 按沙箱注入 `PlanStateHolder(PlanFileStore(sandboxes/<sid>/plan.json))` |
| 2 | 注入 | `core-agent/.../AgentRequest.kt`、`prompt/AgentPromptComposer.kt` | `planSection` 字段；第 6 段（STOP 之前）+ 段门控 `PLAN_SET_TOOL`；`ArrayList(8)` |
| 2 | host 核验 | `core-agent/.../PlanTools.kt` | `planTruthOf`（工具侧读侧）、`planMirrorNeedsRefresh`（工具侧空不抹 UI）、`renderPlanSection`（不可无损回读 ⇒ null，fail-closed） |
| 2 | host 核验 | `core-chat-state/.../ConversationOps.kt`、`ChatViewModel.kt` | `syncPlanMirror(sandboxId, isActive)`（IO 读 + **恢复后复检代次** + 分家落账 + 刷新镜像）；runOnce 注入真值 |
| 2 | 判据 | `app/.../DiagnosticLogSink.kt`、`scripts/w55-probe-form-sync.sh` | PROBE_FORMS +`^plan_mirror=drift ui=\d+ tool=\d+$`；`EXPECTED_CLAIMS 22→23`（归因注释） |
| 3 | 可展开 | `feature-chat/.../PlanProgress.kt` | 收起 6 / 展开全部 + `remember(plan.size)`；GlassButton「展开另有 N 条」↔「收起」 |
| 3 | 关键路径 | `feature-chat/.../PlanProgress.kt` | `isCurrentPlanStep`（唯一 IN_PROGRESS）+ 标题加粗 + `CURRENT_SUFFIX`（` current`） |
| 4 | 拓扑 | `core-chat-state/.../ChatViewModel.kt`、`ConversationOps.kt` | `resetForNewContext()` 抽出；`branchConversation()`；`SessionIdentityState.branch()`；分支后 `syncPlanMirror` |
| 4 | 拓扑 UI | `feature-chat/ChatTopBar.kt`、`ChatScreen.kt`、`app/.../AppNavHost.kt`、`strings.xml` | 溢出菜单「从当前对话分支」+ 接线 + 文案 |
| — | 测试 | `PlanToolsTest`+8、`PlanFileStoreTest`（新）+5、`PlanProgressTest`+1、`AgentPromptComposerTest`+1 | `@Test` 1076→1091；`.github/workflows/build.yml` `EXPECTED_TESTS '1091'` |

## 三、四批 × 六面 四态判定

| 六面 | 批 | 判定 | 依据 |
|---|---|---|---|
| 持久化 | 1 | ✅ | 沙箱 `plan.json` 写盘；重启后 holder 懒加载恢复；真机 `plan.json` 8 条 + 重启后 UI 计划块恢复 |
| 注入（system / 压缩摘要） | 2 | ✅（system 路径） | 第 6 段 + 段门控；不选压缩摘要路径的硬理由：`ContextBudget` 运行中压缩会丢弃 `Role.SYSTEM` 消息 ⇒ 计划会随压缩蒸发。证据口径（【W111 订正】外审 P3）：宿主核验面 = 真机 `plan_mirror` 正控；**注入面 = JVM 段门控判据**（设备正控 W111 补：模型复述计划首步） |
| host 核验 | 2 | ✅ | 注入源 = 工具侧真值；`planMirrorNeedsRefresh` JVM 判据；真机正控 `plan_mirror=drift ui=0 tool=8` 一次、负控不重复 |
| 可展开 | 3 | ✅ | 真机「展开另有 2 条」→ 8 行 +「收起」；`remember(plan.size)` 防 plan_update 复位 |
| 关键路径 | 3 | ✅（最小语义） | 唯一 IN_PROGRESS + ` current` 后缀；真机 dump 恰 1 节点。**CPM 式真关键路径 ⛔ 待字面** |
| 分支隔离 | 4 | ✅（现状语义） | `branch()` 生产入口 + UI；真机 conversationId 换新 / sandboxId 沿用 / 计划共享。**A5 隔离新语义 ⛔ 待字面** |

## 四、判据（机器输出，证据件入 `evidence/raw/w110/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；22 模块；G9 十面一致（caps锚=294e1578）；**43491/43500** | `g1_archguard_w110.txt` |
| fulltest | **1091/0/0/0**（= `EXPECTED_TESTS` 同笔） | `g3_fulltest_w110.txt` |
| 本地编译 | BUILD SUCCESSFUL；APK **70110468** 字节 | `g4_build_w110.txt` |
| selftest 全套 | **52/52 PASS**（48 CASES + 4 独立控制，1557s 独占） | `g6_selftest_w110.txt` |
| w55 | rc=0（23 认领 / 14 样本 / 11 哨兵） | `g2_w55_w110.txt` |
| w46 隐私门禁 | 三路 0 rc=0（scanned=1830；【W111 订正】本表曾写 1816，按 g7 实纸统一） | `g7_secretgate_w110.txt` |
| 真机 | 六面四批逐面正控；journal 416→424（4 对 0 孤儿）；脱敏尾 2 行；不截图 | `g5_device_w110.txt` |
| CI 四字段 | W109 tip 双 run 补登（公开 API 实取） | `g0_ci_runs_w110.txt` |
| 勘误索引 | 规则值③ 取代 / 行号指针漂移 / 批0 口径 / 证据件计数 | `g0_errata_index_w110.txt` |
| verify-manifests | **52/673/672 rc=0**（+1 manifest / +9 rows 对账） | `verify_manifests_w110_final.txt` |

并发纪律：selftest 与 fulltest **串行独占**（本波 selftest 1557s 期间未跑 fulltest；fulltest 两轮均在 selftest 前后独占）。

## 五、CI 四字段

| run id | 类型 | head | 说明 |
|---|---|---|---|
| `48331472320` | Build | `8140b57` | W109 tip（W110 首笔补登记；分支① 双行） |
| `48331472298` | Secret scan | `8140b57` | W109 tip（同上） |

本波为**两次 push**：主批 `d805b51`（含 evidence ⇒ Build+Secret 双 run）+ 收尾批 `100c3ec9`（纯 docs ⇒ 仅 Secret 单行）。三 run 观测：`48359758767`（Build，五 job 全 success）+ `48359758887`（Secret scan，均 completed/success/push@`d805b51`，`created` 2026-12-09T17:17:19Z）+ `48360401385`（Secret scan，completed/success/push@`100c3ec9`，`created` 2026-12-09T17:20:27Z）。【W111 订正】原稿把主批称「本波 tip」且四处全无收尾批 run 待办（外审 P1：真 tip = 收尾批 `100c3ec9`）；三 run 已由 W111 首笔按「主批分支① 双行 + 收尾批分支② 单行」补入 `docs/w105-dispatch.md` §五 权威登记面，差集实测见 `evidence/raw/w111/g0_ci_runs_w111.txt`。本波（W111）自身 tip run 由 W112 首笔补登记。

## 六、边界与守恒

- `TOTAL_LINE_CAP 43500` 不解冻（A1）；终态 **43491/43500**，余 9 不结转；未调任何 `LINE_CAPS`。
- 模块 22、零新增 G 编号 / CI job / 挂账号；台账状态列零动（216/53/153/10）；段 84 → **85**；零销账。
- MANIFEST_w105/w106/w107/w108 与已入链证据件**一字未动**；本波证据入 `evidence/raw/w110/`，MANIFEST_w110 锁 9 件（绿纸 late arrival 不锁）。
- handoff 正文零 `W<数字>-<数字>` 复合编号（G20）。
- 隐私：不截图；deviceLogTail 仅 2 行且过脱敏门；整段 logcat 未回灌；端点标识 / 设备型号 / serial / 凭据 / 本机路径按边界不复述。
