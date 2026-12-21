# W99 验收物（批A/B）

> **时点冻结**：本件只覆盖 W99 首段（批A/B，代码 tip `173eae5`）。批 C（会话身份贯穿）与其后的
> 续波结论、数字与红链一律以 `docs/analysis/w100-acceptance.md` 为准；本件的 41922 / 1021 /
> 「批C–G 未开工」均为**首段时点读数**，不回改。
> 代码 tip `173eae5`；基线 `c9397dd`。本件只登记**已行使**的判据，未行使的一律 ⛔ 并写原因。
> 数字来源：`evidence/raw/w99/` 三件 + CI 四字段公开 API 实取（`ci_runs_w99.txt`）。

## 一、逐项判定

| # | 项 | 判定 | 证据 / 说明 |
|---|---|---|---|
| 1 | 诊断采集开关：默认 ON 时照常落盘 | ✅ | `@Test AgentLogFileStoreCaptureTest.captureEnabledByDefaultWritesLines` |
| 2 | 关后零落盘（两通道一起安静） | ✅ | 同上 `captureDisabledWritesNothing`（文件不存在断言）+ `captureSwitchIsReversible` |
| 3 | 导出件保留期 2 天、坏戳 / 未来戳 fail-closed | ✅ | `@Test DiagnosticsExporterTest.keepsOnlyFreshProbeLinesAndCountsRejects`（过期行不算拒收、未来行计入拒收） |
| 4 | 自由文本 / 通道 B 直写行不进产物 | ✅ | 同上 + `rejectsFreeTextLines`（谓词来自生产 `DiagnosticLogSink.isProbeLine`） |
| 5 | 元信息六字段、不含设备型号 | ✅ | `metaHasExactlyAllowlistedFields` |
| 6 | 固定名覆盖写（不追加、不多文件） | ✅ | `writeKeepsSingleFixedNameAndOverwrites` |
| 7 | 授权面 ClipData + GRANT_READ | ✅ | `shareSpecCarriesClipDataAndGrantRead`（纯断言） |
| 8 | 预览页「提醒先于导出钮」 | ✅ 结构 | 提醒在固定底栏、导出钮在其下方；未做 UI 自动化 |
| 9 | 第二棵 `<files-path>` + 两段 exclude + 三处措辞同步 | ✅ | `file_paths.xml` / `data_extraction_rules.xml` / manifest / `SandboxShare` 逐处改 |
| 10 | ASK 只下发 READ、PLAN 加计划工具、AGENT 全放 | ✅ | `AgentModeTest` 三条方向 + `modeSectionReflectsRequestedMode` |
| 11 | 执行层模式闸门（历史重放也执行不到） | ✅ | `askModeSkipsWriteToolFromHistoryWithoutCreatingTrace` + 方向对照 `agentModeExecutesTheSameWriteTool` |
| 12 | 放行只免四件工作区工具 | ✅ | `workspaceFullAccessSkipsCardOnlyForTheFourWorkspaceTools`（白名单内免卡 + `memory_delete` 仍审批） |
| 13 | 模式压过放行 | ✅ | `askModeOverridesWorkspaceFullAccess` |
| 14 | 无审批通道仍 fail-closed | ✅ | 放行短路置于通道判定之后；既有 `dangerousToolWithoutChannelIsSkipped` 仍绿 |
| 15 | 超时仍回落 Deny | ✅ | 放行路径不经过 await；既有 `undeliverableApprovalCardIsDeniedInsteadOfHanging` 仍绿 |
| 16 | 不改工具静态标志 | ✅ | diff 未触碰 `FileWriteTool` / `MemoryTools` 的 `dangerous` / `requiresConfirmation` |
| 17 | arch-guard 全绿 + 行数闸门 | ✅ | `g1_archguard_w99.txt`：ok=27 / vacuous=1 / violation=0 / fault=0；41922/42500 |
| 18 | 写点自检（零新增日志点） | ✅ | `g2_w55_w99.txt`：19 认领 / 14 渲染 / 11 哨兵 rc=0 |
| 19 | 证据清单 | ✅ | `verify_manifests_w99_final.txt`：41/566/565 OK selfref=1 rc=0 |
| 20 | Kotlin 单测数对账 | ✅ | CI `Reconcile EXPECTED_TESTS` 步 success：`@Test 1021 = EXPECTED_TESTS '1021'` |
| 21 | `fulltest` 1021 / 0 / 0 / 0 | ✅ **CI 侧行使** | `g3_fulltest_w99.txt`（CI Build 47672145912 的 Unit tests job；`scripts/fulltest.sh` 同口径，19 模块 + 1 登记豁免） |
| 22 | 真机：预览页渲染 / 分享面板 | ⛔ **未行使** | 本波无真机波；待用户人工 UI 验收 |
| 23 | 真机：模式切换 / 放行免卡 | ⛔ **未行使** | 同上 |
| 24 | MCP 端到端 | ⛔vacuous | 用户明示本波不测 |
| 25 | 批C–G（沙箱 / 提示词 / plan / skill_create） | ⛔ **未开工** | 见交接 §七（非「维持现状」） |

## 二、波内真红

| run | 结论 | 根因 |
|---|---|---|
| `47667579051` Build @ d89a61c | failure | 差集步 `UNREGISTERED_RUN 47655463992`；其余四 job success |
| `47670819666` Build @ 173eae5 | failure | 差集步 `UNREGISTERED_RUN 47668241308`；其余四 job success |
| `47791008115` | Secret @ 96e8ed5 failure | 3b-ext 真红：CI 版 DBLSEP_RE 缺盘符左边界，与本地 w46 定义漂移，命中外链假形态 4 处 |
| `47791008151` | Build @ 96e8ed5 failure | 差集步 `UNREGISTERED_RUN`（force-push 后 BASE_SHA 无 run）；其余四 job success |
| `47791976805` | Secret @ 4706042 success | 3b-ext 修复生效（假 HIT 消除，真盘符形态仍拦） |
| `47791976696` | Build @ 4706042 failure | 差集步 `UNREGISTERED_RUN 96e8ed5`（未登记） |
| `47793207447` | Secret @ 7720068 failure | 3b-ext：登记注释里写了真盘符形态字面（判据与登记文本自命中），已改描述 |
| `47793207547` | Build @ 7720068 failure | 差集步：run id 写在 evidence 散文行而非 docs 表内行 |
| `47794852873` | Secret @ cd72877 success | 3b-ext 二轮修复生效 |
| `47794852900` | Build @ cd72877 failure | 差集步：表内行格式未满足 `| <rid> |`（rid 后须紧跟竖线），本轮已订正 |
| `47796181424` | Secret @ 59bba74 success | 纯 docs 提交（Build 按 paths-ignore 0 run，既定口径） |
| `47809133978` | Secret @ 991d9c1 success | 纯 docs 收尾提交（Build 按 paths-ignore 0 run，既定口径） |
| `47815133386` | Secret @ 0b85d17 success | 隐私全树清理提交 |
| `47815133456` | **Build @ 0b85d17 success（五 job 全绿）** | 隐私全树清理交付锚：Assemble / Unit tests 1047 / Arch guard / Secret scan / Lint |
| `47805274087` | **Build @ 31c4788 success（五 job 全绿）** | 交付锚：Assemble / Unit tests（1047）/ Arch guard（28 guards + mutation）/ Secret scan / Lint |
| `47805273870` | **Secret scan @ 31c4788 success** | 交付锚双 run |

两红均**不是编译或单测失败**；登记件见 `docs/w99-dispatch.md` §五。续波两红同型（3b-ext 判据漂移 + 契约㉒ 差集），均已按根因真修复。

## 三、口径订正（对外审 P1 的处置）

| 外审点 | 处置 |
|---|---|
| W98 主数字 40867 / 2972 与实际 40871 / 2976 不符 | **本波一律按实算**；W98 历史件不回改，交接与台账已写订正关系 |
| 验收物引用不存在的类型 | 本件不引用任何未在代码中存在的类型名 |
| 装包两口径（69,303,728 vs 68,610,218） | 本波无装机 ⇒ 不产生新的包径数字 |
| 证据件缺 `dirty` | 本波两件均带 `head` + `dirty = no` |
| W96 端点扫描 1588 vs 1602 | 本波未重签 W96 件；按「时点」口径保留 |

## 四、未行使即未通过（复述）

- `fulltest`：✅ CI 侧已行使（1021/0/0/0）；本地未跑（用户明示不本地编译）。
- 设备侧任何读数：⛔ 未行使。
- 批C–G：⛔ 未开工。
- MCP：⛔vacuous（用户明示）。
