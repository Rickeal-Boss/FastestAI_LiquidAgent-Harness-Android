# W66 派单卡 — R1 结构腾行（feature-chat / GenerationRound 顶格）+ 外审 P1 可复核性收口

> 波次：W66（2026-11-29）｜前序锚：W65 tip `a665c87`（交付锚 `47d02e9` 双 run 全绿）。
> 授权：用户本波指令「读记忆与上四波交接、OPEN 行，继续按前面的裁决计划执行、全面推进；**依旧不要「判据升级→全空转→重新取证」的零改动循环**；先本地 UI/功能 + adb 调试，据真机结果边测边改，真机没问题推仓 CI；免费多模型端点密钥留真机（端点标识按隐私纪律不落盘）；MCP 内网关闭暂不测」。
> M1 裁决权分层：安全边界 / 方向变更 / 发版属用户单点，其余主理人可裁决。

## 一、两份外审件的 W66 方向冲突与裁决（第 0 车）

两份 W65 后审查件对 W66 给出**互斥**建议：

| 来源 | W66 建议形态 | 关键约束 |
|---|---|---|
| `W65深度审查与W66路线修补建议.md` §八 | 纯可复核性收口「第 0 车」 | `0/0`、状态列维持、零新增 `@Test`、零新增 G 编号、不为补链新建提交 |
| `harness-w65-brief.md` §五 | R1 拆分正式执行 + F6 ✅ 结案 + W24-01 深色判据级截图 + `@Test` 905→≥910 | 结构优先 |

### 裁 1 · 波次形态 = **A+B 合并，以 R1 结构腾行为主项，P1 收口同波夹带**

依据（三条）：
1. **结构约束已成为硬阻塞**：`feature-chat 3999/4000`（余 1）、`app 1597/1600`（余 3）、`core-kernel 449/450`（余 1）、`core-design 12565/12600`（余 35）、`GenerationRound.kt 400/400`。任何功能改动（含用户要求的「边测边改」）都会先撞 G10 ⇒ 不拆则本波与后续波**结构上无法做真代码**。
2. **用户明令禁止零改动循环**：纯收口 A 稿形态落地后 diff 主要在文档与证据脚本，正撞用户点名不要的形态。R1 拆分是唯一同时满足「真代码」+「不新增方向」的选项 —— 它是 W59 已授权（生效 W62）却连续四波让位的既有事项。
3. **A 稿的约束并未被违反**：R1 是**纯搬迁**（零语义改动、零新增 `@Test`、零状态列变更、零新增 G 编号），A 稿的四条硬约束全部保持；两稿冲突只在「新增 @Test」，见裁 5。

### 裁 2 · feature-chat 拆分 = **新增 `:core-chat` 模块，搬 3+1 文件**

- 为什么不是「模块内拆文件」：**模块内拆文件只降单文件行数，不减模块总量**，对 `feature-chat` 余 1 **无效**。已在 `scripts/arch-guard.sh` 的 `g10()` 逐行确认：`mod_total` 是 `src/main` 全文件累加，与文件数无关。
- 为什么不是下沉到既有模块：`EventReducer` import `core-agent.loop.TRUNCATED_KIND` ⇒ 目标须能见 core-agent；`core-agent` 本身只剩 207 行余量（需 327）；`core-data` 虽能见 core-agent，但把**视图状态归约**放进持久化模块是层次污染；`core-model` 明令「无 Compose」，而 `ChatUiState` 用 `@Immutable`；`core-design` 余 35。
- **命名定为 `:core-chat`（不是 `:feature-chat-*`）**：`arch-guard.sh` 头部与 `01-architecture.md` §一 都写明硬边「feature ↛ feature」。若叫 `:feature-chat-state`，`:feature-chat → :feature-chat-state` 就是一条 feature→feature 边，需要「加例外」才能过 G6；叫 `:core-chat` 则是 `feature-chat → core-chat → core-agent/core-model` 的单向链，与 W7 的 `core-context ← core-agent` 同型，**零例外**。（本波曾先用 `:feature-chat-state` 落地，方案席按 G6 驳回，全量改名，改名脚本只替换 `package` 与 import 前缀，源码逐字节未动。）
- 搬迁面（行数按现役 `wc -l`）：`ChatUiState.kt 243` + `EventReducer.kt 327` + `SessionCompression.kt 23`（原在 `ManualCompress.kt` 内，为断开反向引用随 `ChatUiState` 同迁）= **596 行**；测试 `EventReducerTest.kt 516` 同行搬迁（测试不进模块行数闸门，但必须与生产同包）。
- 实测：`feature-chat` 3999 → **3437**；`core-chat` **596**；全仓 main 39555 → **39596（+41 = 拆分开销）**。
- 预算重分配（**`TOTAL_LINE_CAP=42500` 不动**）：`feature-chat 4000 → 3520`（余 83）、新增 `core-chat|500|680`（余 84）。两项合计 4200，较原 4000 净 +200，与 W7「拆分开销 +100 / 模块」同口径；两模块余量都 ≥80，符合「拆完要能干活」的实际判据。
- 可见性变更**共两处**：① `waitingSeconds` `internal` → public（`ChatScreen.kt:260` 与 `EventReducerTest` 跨模块使用，KDoc 注明）；② `RoundDiagnostics` 两函数 `private`（类内）→ `internal`（顶层）—— 外提的必然结果，作用域仍限 `core-agent` 模块。

### 裁 3 · GenerationRound 400/400 = **拆出契约与诊断两类，`prepareRetry` 不动**

- `RoundOutcome.kt`：搬文件末尾 `sealed interface RoundOutcome`（383–400）。
- `RoundDiagnostics.kt`：`firstByteTimeoutMessage` / `truncationFallback` 改 internal 顶层函数（显式参数），函数体一字不改。
- `Attempt` 与 `prepareRetry` 留在原文件 —— 后者依赖构造函数三参数（`maxRetries` / `backoff` / `termination`），抽出的收益不足以抵消「把重试策略从类内挪走」的语义风险。
- 目标 `GenerationRound.kt ≤ 360`（实测 **358**，余 42）；`core-agent` 6293 → **6300**（上限 6500，余 200）。原写 ≤350 是估计值，实拆后 358 已含 42 行余量；再切一刀要动 `Attempt`（与 `attemptOnce` 的返回类型同处），收益 23 行、风险是把重试状态机拆成两处，不值 —— **判据按实测校正，不是事后放宽**。

### 裁 4 · P1-1 / P1-2 并入本波；P1-3 不代裁

- **P1-1（`§2.5a` 计数四值并存）**：并入。改法是**新增** `evidence/raw/w66/src_ledger_checks_w66.py` 作为现役权威判据，判据量从「全树命中数」改为**悬空指针数（必须 0）**：唯一权威目标 `docs/analysis/w34-acceptance.md` 存在 + 基章节 `§2.5` 存在 ⇒ 悬空 0；`§x.yZ` 视作 `§x.y` 子项标号。全树命中数仍打印但标「扫描范围说明·非判据」。
  - **不改 `evidence/raw/w64/src_ledger_checks.py`**：改它要第三次重算 `MANIFEST_w64` 哈希链（外审明确要求「一次做完、别再触发第三轮链」）；W66 脚本以自身为现役口径，W64 件保留为历史时点。
  - 必红变异：`W66_P1_MUTATE=dropped` 在内存副本删掉 `§2.5` 标题 ⇒ 必须 `悬空指针=1` 且 `rc=1`。已实跑：正常态 `rc=0 / 悬空 0`，变异态 `rc=1`。
  - 时点值登记（16 / 31 / 47 / 56）写进 W66 段；`MANIFEST_w64.txt:22` 描述行订正为时点说明（只改描述文本，不动任何被记录的哈希）。
- **P1-2（四处计数）**：并入，逐件真改原文件。已实取核对：W62 实为 **5 提交 / 8 条 run**（提交链 `0c7b158 → 2be32ec → 532ad18 → bb28d07 → 6873fc8`，且 `6873fc8` 标题已写「5 提交 / 8 条 run」，派单卡 `docs/w62-dispatch.md:14` 仍写「2 提交 / 4 条 run」= 陈旧）；W63 末笔 `46114493385`（Secret，`25340a8`，success）；W64 末笔 `46132571754`（Secret，`ee47b9d`，success）；W65 末笔 `46148389443`（Secret，`a665c87`，success）。
- **P1-3（三处单方追认）**：**不代裁、不写成已确认**。用户本波「继续按前面的裁决计划执行」是**对上波裁决计划的再次背书**，与 W65 同型，属泛授权而非逐项字面确认。三项维持可逆（`§2.5a` 口径 / `904→905` / 外审 6 行 CLOSED），W66 段按 ⚠️ 口径裁定记录并写明反转成本，不升级为 ✅。

### 裁 5 · `@Test` = **维持 905，不追 `≥910`**

`harness-w65-brief.md` 的「905 → ≥910」是**建议草案**，不是用户裁决。本波是纯搬迁：**新增测试会污染「搬迁零语义改动」这一最强证据**（905 逐条同名同数才是搬迁正确性的判据）。故 905 保持，并把这条偏离理由写进交接。任何后续功能波再谈增量。

### 裁 6 · F6 结案 / W24-01 深色截图：**不做，理由写实**

- **F6 ✅ 结案行**：需动台账状态列（新增/改写一行状态）。本波守恒口径 = 状态列 `45/160/11` 零变化。且 F6 归属 `W9-01`（`OPEN`，压缩族待用户单点裁决）与 `W22-04`/`W23-04`（矩阵行），销账权在用户。⇒ 本波**不销账**，只在 `W24-01` 行补 W65/W66 真机留痕。
- **W24-01 深色判据级截图**：本波真机回路若设备可用则补（成本低、属既有挂账行留痕，不动状态列）；设备不可用则 ⛔ 并写明未行使。

### 裁 7 · 端点/设备 = 真机优先，密钥留设备

- 设备侧端点密钥不动、不回灌；端点标识一律占位符（型号 / URL / provider 脱敏为「端点 A–D」）。
- MCP 内网关闭 ⇒ `tools/list` 与 GuardedDns 第二闸 **⛔vacuous**（判据未触发，不等于通过或失败）。
- 1M 真压（R4）**永久不得写成通过**。

## 二、判据（先判据后动手，正控先行）

| 判据 | 触发条件 | 空命中语义 |
|---|---|---|
| 搬迁等价性 | 严格行首 `@Test` 前后均 905；被搬 3 文件除 `package` 行与 `waitingSeconds` 可见性外逐字节相同 | 若 tests≠905 ⇒ 判红，先查是否漏搬/多搬测试 |
| 模块总量 | `feature-chat` ≤ 3520（实测 3437）、`core-chat` ≤ 680（实测 596）、`core-agent` ≤ 6500（实测 6300）、全仓 ≤ 42500（实测 39596） | G10 未跑通 ⇒ 不能引用「余量」结论 |
| 单文件 | `GenerationRound.kt` ≤ 360（实测 358）；`AgentRunner.kt` ≤ 200（199，不动） | 只声明未实测 ⇒ ⚠️ |
| 模块数一致 | `settings` include 数 == `MODULES` 长 == 实际目录数 == 15 | 任一不等 ⇒ G9 红 |
| 守卫链 | `arch-guard.sh` 在仓根 `PASS / violation=0 / fault=0`；`VACUOUS ≤ 1` | 空输出或 SIGTERM ⇒ 重定向重跑，不得判绿 |
| 全量单测 | `fulltest` `tests=905 failures=0 errors=0` | `tests=0` 判红 |
| 确定性出包 | 删 APK 两次重编 sha256 相同 | 只编一次 ⇒ 无结论 |
| P1-1 悬空判据 | 正常态 `悬空指针=0 / rc=0`；`MUTATE=dropped` ⇒ `悬空=1 / rc=1` | 变异不响 ⇒ 判据从未被行使 |
| 真机回路 | 唤醒三步法后安装、恢复卡形态、回声、压缩 noop、浅/深双态 | 设备不可用 ⇒ ⛔，不得写成通过 |

## 三、执行顺序

1. 第 0 车裁决（本卡）→ 2. 实现席拆分（任务 A/B/C 白名单）→ 3. 主理人四闸门复核 + 确定性出包 → 4. 真机 UI/功能回路 → 5. P1-1/P1-2 收口（脚本已预跑，落盘 + 计数真改）→ 6. 质量审查 → 7. 收尾契约 + 外审制品 → 8. 推仓 + CI 四字段实取。

## 四、边界

- 不改 `TOTAL_LINE_CAP` / `VACUOUS_BASELINE` / `AGENT_RUNNER_CAP` / 任何 G 编号与阈值；不新增 `@Test`；不动台账状态列。
- 不新增功能逻辑：本波 `.kt` 改动只允许「文件搬家 + `package`/`import`/可见性」与 `GenerationRound` 的符号位置。
- 证据入仓前 LF 归一 + 脱敏（端点标识 / runId / 凭据 / 本机绝对路径 0 命中）；MANIFEST 按入仓字节实算。
- 本次任务止于交接，交由外部团队审查。
