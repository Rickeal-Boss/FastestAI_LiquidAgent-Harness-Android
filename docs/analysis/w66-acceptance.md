# W66 验收物 — R1 结构腾行（拆出 `:core-chat` + GenerationRound 外提）+ 外审 P1 可复核性收口

> 基线：W65 tip `a665c87`（交付锚 `47d02e9` 双 run 全绿）。
> 判定四态：✅ 通过 / ⚠️ 部分 / ⛔ 不适用 / ⛔ vacuous（判据未触发）。
> 本波性质：**纯搬迁 + 判据收口**，零功能逻辑改动。

## 步 1 · 两份外审件的 W66 方向冲突裁决

| 稿 | 建议 | 本波处置 |
|---|---|---|
| `W65深度审查与W66路线修补建议.md` §八 | 纯收口 0/0、状态列维持、零新增 @Test / G 编号 | **四条全部保持**（R1 是纯搬迁，天然满足） |
| `harness-w65-brief.md` §五 | R1 拆分 + F6 结案 + W24-01 深色截图 + @Test 905→910 | R1 **做**；F6 / W24-01 因设备不可用与状态列守恒 **未做**；@Test **维持 905**（裁 5：新增测试会污染「搬迁零语义改动」证据） |

合并理由见 `docs/w66-dispatch.md` 裁 1：结构已硬阻塞（`feature-chat` 余 1、`app` 余 3、`core-kernel` 余 1、`core-design` 余 35、`GenerationRound` 400/400），不拆则后续任何功能改动先撞 G10，正撞用户点名的「零改动循环」禁令。

## 步 2 · 代码改动面（纯搬迁，零逻辑）

| 文件 | 动作 | 说明 |
|---|---|---|
| `core-chat/.../ChatUiState.kt` | 新增（搬迁） | 与原 `feature-chat` 版逐字节相同，仅 `package`；另 `waitingSeconds` `internal` → public（KDoc 注明）+3 行 KDoc |
| `core-chat/.../EventReducer.kt` | 新增（搬迁） | 仅 `package` 行不同 |
| `core-chat/.../SessionCompression.kt` | 新增（搬迁） | 原在 `ManualCompress.kt` 内；为断开 `ManualCompress → ChatUiState` 的反向引用随迁 |
| `core-chat/.../EventReducerTest.kt` | 新增（搬迁） | 仅 `package` 行不同；**测试数不变** |
| `core-chat/build.gradle.kts` | 新增 | 依赖收窄为 `:core-model` + `:core-agent` + compose-runtime（`@Immutable`） |
| `feature-chat/**`（11 主源 + 5 测试） | 改 | **只补 import**，逐文件 +1～+5 行、零删除（`git diff --numstat` 可核） |
| `feature-chat/.../ManualCompress.kt` | 改 | 删 `SessionCompression` 声明 + 补 3 条 import（−22/+3） |
| `core-agent/.../GenerationRound.kt` | 改 | −42 行：`RoundOutcome` 与两个诊断函数外提；`Attempt` / `prepareRetry` 留原处 |
| `core-agent/.../RoundOutcome.kt` | 新增 | 22 行，`sealed interface RoundOutcome` 原样 |
| `core-agent/.../RoundDiagnostics.kt` | 新增 | 27 行，`firstByteTimeoutMessage` / `truncationFallback` 改 internal 顶层函数（显式参数，函数体一字未改） |
| `settings.gradle.kts` | 改 | 14 → 15 模块；`include(":core-chat")` 置于 `:core-agent` 之后 |
| `scripts/arch-guard.sh` | 改 | `MODULES` / `LINE_CAPS` / `MAIN_PATHS` / `CJK_SCAN_PATHS` / `FORBIDDEN_EDGES` 五处同步（新增模块的必改面，脚本头部纪律明写） |
| `scripts/arch-guard-selftest.sh` | 改 | `preflight()` 副本完整性清单补 `core-chat`（漏项会让该模块 case 无人看守） |
| `docs/01-architecture.md` | 改 | 模块预算表与包归属表各加 `:core-chat` 一行，`feature-chat` 上限 3500 → 3520 |

**禁改核实**：`build.yml`（`EXPECTED_TESTS='905'` 未动）、`AgentRunner.kt`（199/200 未动）、`TOTAL_LINE_CAP` / `VACUOUS_BASELINE` / `AGENT_RUNNER_CAP` 未动、台账状态列未动。新增 `@Test` = **0**（严格总数 905）。

## 步 3 · 判据先行与必红变异

- **搬迁等价性（正控）**：`git show a665c87:<旧路径>` 与 `core-chat` 新文件 `diff` —— `ChatUiState` 仅 1 行 `package` + 3 行 KDoc + `internal` 关键字；`EventReducer` / `EventReducerTest` **仅 1 行 `package`**。这是「零语义改动」的直接证据。
- **模块总量**：`feature-chat 3999 → 3437`、`core-chat 596`、全仓 `39555 → 39596`（**+41 = 拆分开销**，即文件头/包/import，不是功能行）。
- **P1-1 悬空判据（正控 + 必红）**：
  - 正控：`W66_P1_OUT=evidence/raw/w66/p1_ledger_criteria_w66.txt python evidence/raw/w66/src_ledger_checks_w66.py` ⇒ `rc=0`、`悬空指针=0`。
  - 必红：`W66_P1_MUTATE=dropped`（内存副本删掉 `§2.5` 章节标题，磁盘不改）⇒ `悬空指针=1`、`rc=1`（`p1_ledger_criteria_mutation_w66.txt`）。
  - 变异会响 ⇒ 判据被行使；同时记录「全树命中数」已从判据量降级为扫描范围说明（本波内由 56 增至 69，正说明该数随入仓自增）。
  - **判据口径的准确边界（审查席 P2-1，如实登记）**：该判据校验的是「`§2.5a` 的**唯一权威目标文档存在** + 其**基章节 §2.5 存在**」，即**目标可达性**；它**不逐条解析每个 `§2.5a` 出现位置的指向文档**（本仓 69 处多为描述性元引用，文内指向无法纯静态判定）。故「悬空指针=0」应读作「权威目标不可达 = 0」，不是「所有引用逐条已解引用」。下一波若要更严格，须先定义「引用→目标」的可判定语法，否则改名不改语义。
- **W64 脚本的 `悬空指针 0` 是硬编码字面**（`evidence/raw/w64/src_ledger_checks.py:80` 直接写死该串，永不失败）—— 本波以计算值取代，W64 件保留为历史时点，未做第三次哈希链回改。

## 步 4 · 四闸门（主理人实跑）

| 闸 | 命令 | 实测 |
|---|---|---|
| 1 | `localbuild.sh` ×2（每轮先删 APK） | BUILD SUCCESSFUL；sha256 双轮同为 `e18f7f9caa5a2ae5714eb0f9228250aef6095b6337120d91f5f5be6d2d91370e`（确定性 ✓） |
| 2 | `arch-guard.sh`（仓根） | `result=PASS ok=27 vacuous=1 violation=0 fault=0`；G9 `include=15 == 数组=15 == 目录=15`；G20=143；G21 `VACUOUS=1 ≤ 1`；G12 `199 ≤ 200` |
| 3 | `arch-guard-selftest.sh` | `30/30 PASS（286s）` |
| 4 | `fulltest.sh` | `tests=905 failures=0 errors=0 skipped=0`，`覆盖模块数 15/15`，92 个 TEST-*.xml |

行数明细：`feature-chat 3437/3520`（余 83）、`core-chat 596/680`（余 84）、`core-agent 6300/6500`（余 200）、`GenerationRound.kt 358/400`（余 42）、`AgentRunner.kt 199/200`、全仓 `39596/42500`。
未达项如实记：`feature-settings 3424/3500`（余 76）、`core-context 1571/1650`（余 79）**均 < 80**，本波无触发信号、未拆（不冒充「三模块余量 ≥80」已达成）。

## 步 5 · 真机（⛔ 未触发）

`adb devices` 为空（多次 start-server 后 4s 再枚举）、Windows PnP 的 `ADB Interface` 状态为 `Unknown`（仅存驱动条目、设备未接入）、SDK 无 emulator / system-images / AVD。⇒ 本波真机面**判据未触发**，恢复卡形态、回声、压缩、深浅双态、`W24-01` 深色判据级截图**全部未行使**。证据：`evidence/raw/w66/device_probe_w66.txt`。**不写成通过、不写成失败。**

## 步 6 · P1-2 四处计数（真改原件，逐件给证据）

| 文件 | 原值 | 现值 | 依据 |
|---|---|---|---|
| `docs/w62-dispatch.md:14` | 2 提交 / 4 条 run | **5 / 8** | 提交链 `0c7b158 → 2be32ec → 532ad18 → bb28d07 → 6873fc8`，末笔标题即「5 提交 / 8 条 run」 |
| `docs/analysis/w63-acceptance.md` §四 | 无计数 | **6 提交 / 7 条 run** | 与 `handoff-20261128-wave63.md` §九 对齐 |
| `docs/handoff-20261128-wave63.md` §九 | 无 run 号 | 补 `46114493385` | 公开 API 实取：Secret scan success @`25340a8`，2026-11-28T05:58:54Z |
| `docs/analysis/w64-acceptance.md` §一 | 无 W64 末笔 | 补 `46132571754` | 公开 API 实取：Secret scan success @`ee47b9d`，09:53:29Z |
| `evidence/raw/w64/MANIFEST_w64.txt:22` | 「§2.5a 16 处分类」 | 时点说明 | 描述文本订正；该行记录的 `g10` sha256 **未动**（不改第三次哈希链） |

## 步 7 · 收尾契约

- 本波计数（截至 `1a6261d`，公开 API 四字段实取）：**3 提交 / 5 条 run，全 success**。

  | 提交 | 内容 | run |
  |---|---|---|
  | `11e3364` | 代码（搬迁 + 拆分 + P1 收口） | Secret `46236852691` + Build `46236852778` |
  | `d081d7a` | CI 四字段回填（纯 `docs/**`） | Secret `46237341622`（Build 按 paths-ignore 未触发） |
  | `1a6261d` | 守卫注释两处错数订正 + g2 取证刷新 + 台账补证据 | Secret `46237747524` + Build `46237747552` |

  **交付判据恒锚唯一代码提交 `11e3364` 双 run 全绿**；`1a6261d` 作为最终代码树 tip 亦双 run 全绿。本文件所在提交为纯 `docs/**`（只追加 1 条 Secret），其 run 号按 W29 降级由 atom 实取、**不逐号回写、不再累计总数** —— 这是 W57/W58/W65 三次「回填改数」递归的终止点。
- handoff / 本验收物 / 台账 W66 段三处计数相等。
- 台账：216 行 / 45 CLOSED / 160 OPEN / 11 CARRIED，段数 40 → 41，零 `W66-` 行。

## 步 8 · 明确未做（不写成已满足）

1. **真机全部判据**（设备未接入）—— 见步 5。
2. `F6` 结案行：需动台账状态列，且销账权在用户（归属 `W9-01` / `W23-04`，压缩族待单点裁决）⇒ 本波不销账。
3. `W24-01` 深色判据级截图：依赖真机。
4. R4 1M 满窗真压：**永久不得写成通过**。
5. MCP 端到端 `tools/list` 与 GuardedDns 第二闸：用户明示内网关闭 ⇒ ⛔vacuous。
6. `GlassLayerBudget` 设备能力探针：需真机 + `core-design` 余 35 仍须先拆。
7. P1-3 三处「追认/维持」的字面确认：不代裁。

## 步 9 · 边界声明

1. 本波零功能逻辑改动：`core-chat` 三个生产文件与原文件除 `package` / `ChatUiState` 1 处可见性 / 3 行 KDoc 外逐字节相同；`GenerationRound` 外提另带来 `RoundDiagnostics` 两函数 `private`→`internal`（模块内放宽，见步 2 注）；`feature-chat` 全部为 import 增行。
2. 命名改 `:core-chat` 的理由是硬边（feature ↛ feature），不是审美；若改回 `:feature-chat-state` 必须先在 `arch-guard.sh` 加一条例外，本波拒绝走例外。
3. 预算重分配（feature-chat 4000→3520、新增 core-chat 680）合计 4200，较原 4000 净 +200，按 W7「拆分开销」口径记账；`TOTAL_LINE_CAP` 未动，全仓实际只增 41 行开销。
4. `@Test` 905 不变是**判据**不是惰性：搬迁的正确性以「逐条同名同数」为证，新增测试反而会混淆证据。
5. 真机面 ⛔ 不构成「已验证」；推送的判据是 JVM 905 + 四闸门 + 零逻辑改动，不是「真机通过」。
