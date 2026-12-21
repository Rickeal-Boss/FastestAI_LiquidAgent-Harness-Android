# W66 交接 — R1 结构腾行（拆出 `:core-chat`）+ GenerationRound 外提 + 外审 P1 可复核性收口

## 一、本波做了什么（一段话）

按用户「继续按前面的裁决计划执行、全面推进、**不要判据升级→全空转→重新取证的零改动循环**」推进，本波是**真代码波**：两份 W65 后外审件对 W66 给出互斥建议（纯收口 `0/0` vs R1 拆分），裁决为**合并、以 R1 为主项** —— 理由是结构已硬阻塞（`feature-chat` 3999/4000 余 1、`app` 余 3、`core-kernel` 余 1、`core-design` 余 35、`GenerationRound.kt` 400/400），不拆则本波与后续波无法做真代码。落地：新增 `:core-chat`（`ChatUiState` / `EventReducer` / `SessionCompression` 共 596 行从 `feature-chat` 迁入，测试 516 行同行），`feature-chat` 11 个文件只补 import、**零逻辑改动**；`GenerationRound` 400 → 358（`RoundOutcome` / `RoundDiagnostics` 外提）。同时收 P1-1（`§2.5a` 判据改显式「悬空指针 0」并给出必红变异）与 P1-2（四处计数真改 + 两个末笔 run 号补录）。四闸门全绿、确定性出包同 hash；**真机未行使（设备未接入）**，如实记 ⛔vacuous。

## 二、W66 方向冲突裁决（逐条给值）

见 `docs/w66-dispatch.md` 一（裁 1–7）与 `docs/analysis/w66-acceptance.md` 步 1。要点：R1 为主项（裁 1）、模块命名 `:core-chat` 而非 `:feature-chat-*`（裁 2，G6 硬边）、GenerationRound 目标按实测校正为 ≤360（裁 3）、P1-1/P1-2 并入本波（裁 4）、`@Test` 维持 905 不追 ≥910（裁 5）、F6/W24-01 不做（裁 6）、端点与 MCP 口径不变（裁 7）。

### 2.1 命名为什么从 `:feature-chat-state` 改成 `:core-chat`

第一版落地用的是 `:feature-chat-state`，方案席按硬边驳回：`feature-chat → feature-chat-state` 是 `feature → feature` 依赖边，`arch-guard.sh` 头部与 `01-architecture.md` §一 都写明禁止，过 G6 只能靠加例外。改为 `:core-chat` 后链路是 `feature-chat → core-chat → core-agent / core-model`，与 W7 的 `core-context ← core-agent` 同型，**零例外**。改名只替换 `package` 与 import 前缀，源码逐字节未动（`git show` 对拍见验收物步 3）。

### 2.2 搬迁等价性（本波最强的证据）

| 文件 | 与原文件的差异 |
|---|---|
| `ChatUiState.kt` | `package` 1 行 + `internal`→`public` 1 处 + 3 行 KDoc（注明可见性变更原因） |
| `EventReducer.kt` | `package` 1 行 |
| `EventReducerTest.kt` | `package` 1 行 |
| `feature-chat` 11 主源 + 5 测试 | 只有 import 增行（`git diff --numstat` 逐文件 +1～+5、零删除） |

`@Test` 严格 905 不变（`core-chat 38` / `feature-chat 67`，搬迁前 feature-chat 105）。

## 三、账本与守恒

- 台账状态列实跑（按状态列字段、非全文 grep）：**216 行 / 45 CLOSED / 160 OPEN / 11 CARRIED**，与 W65 逐值相等；段数 40 → 41（新增 W66 段）；`W66-` 行 0。
- `EXPECTED_TESTS` 维持 905；`EXPECTED_CLAIMS` 15 未变；G20 仍 143 ID。
- 行数：`feature-chat 3437/3520`（余 83）、`core-chat 596/680`（余 84）、`core-agent 6300/6500`（余 200）、`GenerationRound 358/400`、`AgentRunner 199/200`、全仓 `39596/42500`。
- `LINE_CAPS` 变动仅两处（feature-chat 4000→3520、新增 core-chat 680），`TOTAL_LINE_CAP` / `VACUOUS_BASELINE` / `AGENT_RUNNER_CAP` 未动。

## 四、改动面

| 文件 | 动作 | 说明 |
|---|---|---|
| `core-chat/**`（4 kt + 1 build.gradle.kts） | 新增 | 状态层搬迁；依赖收窄为 core-model + core-agent + compose-runtime |
| `feature-chat/**`（11 主源 + 5 测试 + build.gradle.kts） | 改 | 仅 import 增行；`ManualCompress.kt` 删 `SessionCompression` 声明（−22/+3） |
| `feature-chat/.../{ChatUiState,EventReducer}.kt`、`EventReducerTest.kt` | 删除 | 已迁入 `core-chat` |
| `core-agent/.../{GenerationRound.kt,RoundOutcome.kt,RoundDiagnostics.kt}` | 改/新增 | 400 → 358 + 22 + 27 |
| `settings.gradle.kts` / `scripts/arch-guard.sh` / `scripts/arch-guard-selftest.sh` | 改 | 15 模块接线 + 五处守卫同步 + preflight 清单 |
| `docs/01-architecture.md` | 改 | 预算表与包归属表各加一行 |
| `evidence/raw/w66/`（脚本 + 判据输出 + 四闸门证据 + 探针 + MANIFEST） | 新增 | 逐件见 `MANIFEST_w66.txt` |
| `evidence/raw/w64/MANIFEST_w64.txt` | 改 | 仅第 22 行描述文本（被记录的哈希未动） |
| `docs/w62-dispatch.md` / `w63-acceptance.md` / `handoff-...-wave63.md` / `w64-acceptance.md` | 改 | P1-2 四处计数与两个末笔 run 号 |
| `docs/w66-dispatch.md` / `docs/analysis/w66-acceptance.md` / 本交接 / 台账 W66 段 | 新增 | 派单卡 / 验收物 / 交接 / 段声明 |

## 五、四闸门 + 真机

- 闸 1 `assembleDebug`：BUILD SUCCESSFUL；删 APK 两轮独立重编 sha256 同为 `e18f7f9c…`（确定性 ✓）。
- 闸 2 `arch-guard`：`result=PASS ok=27 vacuous=1 violation=0 fault=0`，G9 `15==15==15`、G20=143、G21 ≤1、G12 `199 ≤ 200`。
- 闸 3 `selftest`：**30/30 PASS（286s）**。
- 闸 4 `fulltest`：**tests=905 failures=0 errors=0 skipped=0**，覆盖 15/15 模块（92 个 TEST-*.xml）。
- 真机：**未行使**。`adb devices` 为空（多次 start-server 后 4s 再枚举）、Windows PnP 的 `ADB Interface` 为 `Unknown`、SDK 无 emulator / system-images / AVD ⇒ 恢复卡形态 / 回声 / 压缩 / 深浅双态 / 深色判据级截图全部 ⛔vacuous（`evidence/raw/w66/device_probe_w66.txt`）。**不写成通过、不写成失败。**

## 六、CI（公开 API 四字段，curl 直连实时数据）

主体提交 `11e3364` 一次 push 触发双 run，四字段公开 API 实取：

| run | workflow | status | conclusion | head_sha | 时间（Z） |
|---|---|---|---|---|---|
| `46236852691` | Secret scan | completed | **success** | `11e3364` | 07:11:52 |
| `46236852778` | Build | completed | **success** | `11e3364` | 07:14:38 |

另有两条 run：`d081d7a`（CI 回填，纯 `docs/**`）Secret `46237341622` success（Build 按 paths-ignore 未触发）；`1a6261d`（守卫注释两处错数订正 + g2 取证刷新）Secret `46237747524` + Build `46237747552` 双 success。

**截至 `1a6261d`：3 提交 / 5 条 run，全 success**；`1a6261d` 作为最终代码树 tip 亦双 run 全绿。本交接所在提交为纯 `docs/**`（只追加 1 条 Secret），其 run 号按 W29 降级由 atom 实取、**不逐号回写、不再累计总数** —— 这是 W57/W58/W65 三次「回填改数」递归的终止点。最终 tip 交 atom 实取、不硬写 sha。

## 七、环境事实（非代码缺陷）

`fulltest` 前三次连续失败，报 `java.io.EOFException` / `in-progress-results-generic.bin` 缺失，每次随机落在不同模块（`core-net/core-context/core-kernel` → `core-agent/core-engine` → `core-data/core-engine/core-mcp`）。根因是**并行子代理同时运行 gradle 且各自 `rm -rf test-results`**：`fulltest.sh` 开头会清结果目录，两个并发实例互删对方正在写的二进制结果。串行独占后一次通过（905/0/0/0）。本波未改 `fulltest.sh`、未改 `org.gradle.parallel`（曾临时置 false 诊断，已还原并核 `git status` 干净）。

## 八、明确未做

- **真机全部判据**（设备未接入，见 §五）。
- `F6` 结案行（需动状态列、销账权在用户）、`W24-01` 深色判据级截图（需真机）、R4 1M 满窗真压（永久不得写成通过）、MCP 端到端 `tools/list`（内网关闭）、`GlassLayerBudget` 设备探针（需真机 + core-design 余 35）。
- P1-3 三处「追认/维持」的字面确认：不代裁。
- `feature-settings`（余 76）与 `core-context`（余 79）未拆：本波无触发信号，不冒充「三模块余量 ≥80」。

## 九、收尾契约（三处数字相等）

**本波计数（截至 `1a6261d`）：3 提交 / 5 条 run，全 success** —— 代码提交 `11e3364` 双 run 全绿（Secret `46236852691` / Build `46236852778`）为**交付判据**；`d081d7a` Secret `46237341622`；`1a6261d` Secret `46237747524` + Build `46237747552`。handoff / 验收物步 7 / 台账 W66 段三处同值；本交接所在纯文档提交只追加 1 条 Secret，号由 atom 实取、不逐号回写、不再累计。最终 tip 交 atom 实取、不硬写 sha。

## 十、交给外部审查团队的制品 + 边界声明

**制品**：本交接、`docs/analysis/w66-acceptance.md`、`docs/w66-dispatch.md`、`docs/06-deferred-ledger.md` 的 W66 段、`evidence/raw/w66/` 全部文件（逐件见 `MANIFEST_w66.txt`），以及 P1-2 触及的四个历史文档与 `evidence/raw/w64/MANIFEST_w64.txt`（仅描述行）。

**不含**：会话历史 / 凭据 / 未打码账号字段 / 端点标识（型号名 / URL / provider 一律占位符）/ 设备序列号 / 本机路径 / 用户私人图片 / 整段 logcat /「建议下一链做什么」。

**边界**：① 零功能逻辑改动，`@Test` 905 与状态列 45/160/11 均不变；② `§2.5a` 判据的准确边界 —— 它校验「唯一权威目标文档 + 基章节 §2.5 存在」即**目标可达性**，**不逐条解析**每个出现位置的指向（69 处多为描述性元引用，无法纯静态判定），故「悬空指针=0」应读作「权威目标不可达 = 0」；③ 模块命名 `:core-chat` 是为免开 G6 例外，非审美偏好；④ 真机面 ⛔vacuous，推送判据是「JVM 905 + 四闸门 + 零逻辑改动」，**不是「真机通过」**；⑤ `§2.5a` 判据已从「全树命中数」改为计算判据并带必红变异，W64 脚本的该结论原为硬编码字面（`:80`，本波以计算值取代）；⑥ 本波止于交接，交由外部团队审查。
