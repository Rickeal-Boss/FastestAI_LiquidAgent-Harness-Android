# W78 验收物 — 三条 P1 断根 / 取消窗口封口 / 多模型矩阵

> 基线 `main dc8f826`（W77 终态）。代码提交两笔：`0748118`（主批：复位点搬家 + SSE 按帧 + UTF-8 边界 + g0 头 + 报告工具）与 `d8ed1b6`（修复批：beginRun 接线端到端用例 + busyState 回位 + 契约文档），**交付锚 = `d8ed1b6`**；其余为记录/回填批。
> 判据纪律：每条新增行为一条独立必红变异；历史证据件字节不动；不销账、不新增挂账号、不动 `LINE_CAPS` / `TOTAL_LINE_CAP` / 模块数。

## 步 0：基线实取（裁决前）

| 项 | 基线值 | 取法 |
|---|---|---|
| `check-row 77` | **rc=1**（5 ID 无 W77 注记） | `bash scripts/check-row-annotations.sh 77` |
| `check-row 76 / 78` | 0 / 2（W78 段不存在） | 同上 |
| 绿纸 head（W77） | `ff57795eb972…` | `head -1 evidence/raw/w77/verify_manifests_w77_final.txt` |
| 四闸门纸 head（W77） | `c0e572c74b59…` | `head -3 g2` / `head -1 g3` / `head -1 g4` |
| 文档写的 head | 「纸内 `c0e572c…` 不冒充代码提交」 | 台账 `:1125`、`handoff-20261201-wave77.md:67` |
| `@Test` / `EXPECTED_TESTS` | 951 / 951 | `^\s*@Test\b` 口径 |
| 全仓行数 | 40040 / 42500 | `g2_arch_guard_w77.txt` |

## 步 1：外审分歧裁决（3 P1 / 7 P2 / 新人 4 条）

### P1

| 编号 | 裁决 | 落地 | 四态 |
|---|---|---|---|
| **P1-1** `check-row 77` rc=1 且零登记 | 成立（纪律违例） | 5 行各补 W77 行内事实登记（状态列不动、零 `W77-` 行）；`check-row 77` **rc=0**；本波起恢复为收尾必跑（见交接 §九） | ✅ 机械可判（rc 1→0）；⚠️ 字符级覆盖 ≠ 事实本身 |
| **P1-2** 绿纸 head 文档值与实物不符 | 成立（记录口径），方向恰好反了 | 台账 W77 段与交接 §八改为 `ff57795…`，并列「绿纸 `ff57795`（取证在代码提交后）/ 四闸门 `c0e572c`（取证在代码提交前）」两行对照 + 三限定（取证时 HEAD、非交付锚、非 tip） | ✅ 四处 head 行实读一致 |
| **P1-3** `AttemptCancellation` KDoc 与实现相反 + 第三窗口 | **部分成立**：KDoc 相反成立；第三窗口 API 层成立、**生产可达性未证** | KDoc 重写为「只在 run 起点复位一次（`beginRun()` 触发），retry 不复位」；**封口**：`LlmEngine.beginRun()` 默认方法 + `AgentRunner` 在 `activeRun.set` 前调用 + `RemoteEngineBridge` 显式委托 + `RemoteLlmEngine.beginRun()` 承担两行复位；`generate()` 不再复位 | ✅ 代码级封口；⚠️ 生产路径另有 `ChatViewModel.runGate` 早退兜住，未观测到用户可见失败，**不写「修复了用户可见缺陷」** |

**P1-3 复核出的额外事实（外审未写）**：W77 的 `cancel()` 早退（`?: return`）把 `engine.stop()` 一并跳过 ⇒「stop 早于 `activeRun` 登记」是 **no-op**。UI 侧窗口在 `isStreaming` 置位到 `activeRun` 登记之间（毫秒级），**未封**，本波只把语义写进 `cancel()` 注释，不改顺序（改顺序会削弱 `RunnerCache.keepWhile={isBusy}` 的在途覆盖）。

### P2（七条）

| 编号 | 裁决 | 落地 |
|---|---|---|
| P2-1 绿纸两笔订正 | 成立（过程瑕疵，终态已对） | 不回改；W78 段登记「中间态矛盾存在过两笔、终态 `8296bc9c…/1547 B` 已复核」 |
| P2-2 SSE 帧上限用 chunk 长度 | 成立（方向保守） | `feed()` 改分段喂入（每段 ≤ `maxFrameBytes - size`，append 后立即 drain）；变异 7 必红 |
| P2-3 BoundedRead 两边界 | 成立 | 截断点回退 UTF-8 字符边界（≤3 字节、只在 truncated 时）；变异 8 必红。`Int.MAX_VALUE` 的 2 GiB 理论边界**只登记不修**（`cap` 已避开 Int 溢出） |
| P2-4 `g0` 无 head | 成立 | 门禁输出加 `head/at/dirty` 三字段；新件 `g0_secret_gate_w78.txt` 带 `head=d8ed1b6… / dirty=yes`；`--selftest` 回显同步 `head -3` |
| P2-5 lint 负控仅本机 | 成立（射程限定） | 不改（改则触「判据升级→重编→重取证」）；交接写明「负控射程=本机，CI 面由正控承担」 |
| P2-6 journal 62/48/6/7 不自洽 | **部分成立**：62 与 48、六对**三者自洽**；真缺口是 2 行波间 run 未登记 | 补 `journal_pair_w77_recount.txt`：62 = 48 + **2（波间 run `6cace7c7` @11:52:04Z）** + 12；外审「7 对全归 W77」不成立。另补 `journal_pair_w78.txt`（74 行 / 37 对 / 6 对新增 / 0 孤儿） |
| P2-7 W16-03 口径 | 成立 | 执行层暂行口径 + **supersede W76 两句反向表述**（见步 6） |

### 新人报告（README 线）

| 编号 | 裁决 | 依据 |
|---|---|---|
| 新-② 登记层追认 | 方向成立、本波不做（待用户一句话） | 只登记，不代写 |
| 新-④ AGSL 缺结构判据 | **不成立** | `scripts/tests/test_shader_safe_normalize.py:65-75` 有 `test_no_bare_normalize_in_agsl_code`，`build.yml` 的 unittest discover 真行使（15/15 OK）；错因=单线观察未核 `scripts/tests` 判据层 |
| 新-⑤ 账实机械钩子 | 方向成立；报告把「交接 §五」记错（§五 是真机与出包，§三 才是改动面且按面不列路径） | 落地为**报告工具** `scripts/changed-files-report.sh`（不做解析式门禁）；本波实跑 `dc8f826..d8ed1b6` 入 `changed_files_report_w78.txt` |
| 新-⑥ AgentRunner 199/200 | 数字过期（基线实测 198） | 本波终态 **199/200**（+1 为 W78 `cancel()` 语义注释），「触碰先腾行」规则保留 |
| 总裁-① W24-01 销账 | 不做（权在用户） | 维持 `OPEN` |
| 总裁-③ W16-03 | 见步 6 执行层口径 | — |

## 步 2：代码与判据

| 面 | 变更 | 判据 |
|---|---|---|
| 取消复位点 | `LlmEngine.beginRun()`（默认空实现）；`AgentRunner.run` 在 `activeRun.set` **之前**调用；`RemoteEngineBridge` 显式委托；`RemoteLlmEngine.beginRun()` 承担 `stopRequested=false` + `resetForNewRun()`；`generate()` 不再复位 | `EngineRunResetWiringTest`（3 阶段：活 server 正常 → stop → 活 server 必须正常 → 死端口不得 CANCELLED）；**5 条变异各自必红** |
| 取消闸命名/语义 | `reset()` → `resetForNewRun()`；KDoc 改为「一次 run 一次、retry 不复位」 | 类级 3 条既有用例保留 |
| `cancel()` 语义 | 注释写明「早退同时跳过 `engine.stop()`，stop 早于登记是 no-op，UI 窄窗未封」 | 静态（无行为判据，如实标注） |
| SSE 上限 | `feed()` 分段喂入 + `drainTo()`；`append` 判据变段长断言 | `chunkHoldingTwoFramesDoesNotTripThePerFrameLimit`；变异 7 |
| UTF-8 截断 | `charBoundary()` 回退到字符边界（≤3 字节，仅 truncated） | `cutInsideAThreeByteCharDropsThePartialCharInsteadOfEmittingReplacement`；变异 8 |
| `RemoteEngineBridge` | `beginRun()` 委托（否则生产装配上复位 ⛔vacuous） | 同上端到端用例 |
| 契约文档 | `docs/01-architecture.md`：`LlmEngine` 成员表补 `beginRun()`；拓扑/依赖/决策表三处「谁实现端口」改为 `RemoteEngineBridge` | 文档与代码形状一致 |
| 门禁件 | 3b-ext 输出 `head/at/dirty`；`--selftest` 回显 `head -3` | 实跑输出四行 |
| 账实工具 | `scripts/changed-files-report.sh`（报告，非门禁） | 本波实跑 + 错误路径 `rc=2` 三例 |

## 步 3：变异（8 条，全部 rc=1 且逐字节还原）

见 `mutation_summary_w78.txt` / `mutation_beginrun_wiring.txt`（1-5）/ `mutation_behavior_w78.txt`（6-8）。要点：

- 1-5 钉的是**接线**：删 `AgentRunner.beginRun()` / 删 Bridge 委托 / 清空 `beginRun()` 体 / 只删 `stopRequested=false` / 只删 `resetForNewRun()`。前三条与第五条在阶段 2 红，第四条在阶段 3 红。
- 6 = 复位搬回 `generate()` flow 体 ⇒ `Timed out waiting for 2000 ms`（stop 被抹掉、请求挂住）。
- 7 = `feed` 单次 append ⇒ `SseFrameTooLargeException: SSE frame exceeds 21 bytes`。
- 8 = 不回退字符边界 ⇒ `expected:<ab> but was:<ab�>`。
- 还原：`sha256sum -c` 五个生产文件全 OK。

**覆盖边界（不写成 5/5 之外的结论）**：第五条只有在 3 阶段（活 server）形态下可判；若用例退化成「两次都打关闭端口」，第 5 条会绿——验收物以此句限定。

## 步 4：四闸门（head 均为 `d8ed1b6`）

| 闸 | 结果 | 纸 |
|---|---|---|
| 0 3b-ext 三路 | tracked=0 / untracked=0 / ignored=0，`head=d8ed1b6… dirty=yes`，rc=0 | `g0_secret_gate_w78.txt` |
| 1 出包 DET | 双编同 `1c2a61bc…` / 68,542,138 B；装机包同 sha | `apk_sha256_w78.txt` |
| 2 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 **40134**/42500；core-design **12600/12600**；core-agent 6438/6500；feature-chat 3474/3520；G12 **199/200**；G19 仍 VACUOUS | `g2_arch_guard_w78.txt` |
| 3 selftest | **31/31 PASS**（345s，head `d8ed1b6`） | `g3_selftest_w78.txt` |
| 4 fulltest | **955 / 0 / 0 / 0**；15 模块有结果（core-overlay 无测试源集，既定口径） | `g4_fulltest_w78.txt` |
| Python | **15/15 OK**（不计入 `EXPECTED_TESTS`） | `python_tests_w78.txt` |

`@Test` 955 ↔ `EXPECTED_TESTS` 955（951 + 3 行为 + 1 接线，同提交对账）。
**一次未复现的 BUILD FAILED**（主理人首轮跑 `:core-agent:testDebugUnitTest`）：日志未留存、根因未证；同树连续两次复跑（含 `--rerun-tasks`）全绿。不写根因。

## 步 5：真机（Android 13，有线 adb，唤醒三步法）

- **多模型矩阵**：A `W78LIGHTNING` 逐字 / B `W78NANO` 逐字 / C `This is the final answer`（**非逐字，语义等效，不写回声通过**）/ D `W78SUPER` 逐字。四轮均经「设为当前 → 二次确认」真机切换。
- **审批隔离回归**：`memory_write` 弹三键卡；待决时开新对话 ⇒ `请求授权` 计数 0；journal `74ab3ba6…` cancelled=true/tools=0。
- **停止**：长回答中「停止」出现→点击→UI 恢复「发送」；部分正文 842 chars；journal `6b919888…` cancelled=true。
- **journal**：62 → **74 行 / 37 对**，本波 6 对、0 孤儿。
- **截图**：6 张，`y=125..330` 全宽纯色打码；带内单色、带外差分 0（`mask_check_w78.txt`）；未见端点标识/URL/账号。
- 明细：`device_probe_w78.txt`、`journal_pair_w78.txt`。

## 步 6：台账

- 状态列 **216 / 52 CLOSED / 154 OPEN / 10 CARRIED**，段数 52→**53**，零 `W78-` 行。
- 行级注记：5 行补 **W77** 事实登记（P1-1 断根）+ 5 行补 **W78** 复核；`check-row 77 / 78` 均 **rc=0**。
- **W16-03 执行层口径（非用户裁决，一句话可推翻）**：G10 判据 `n > cap` ⇒ `12600/12600` 顶格不构成触发；**supersede** W76 注记①「按字面含顶格」与末句「任何新增 `.kt` 先拆」；缓解放宽：单次 ≤10 行且不删既有代码/判据/含判据 KDoc 时，可只精简本次新增注释，**第二次**触碰同一模块必须先拆。该规则是人工规则、无机械判据（M3 冻结净 0）。
- `W24-01` / `W3-04` / `W6-05` / `W9-07` 维持 `OPEN`；不销账。

## 步 7：CI（公开 API 四字段）

公开 API 四字段实取（curl 直连，`?_t=` 破缓存）：

- push 范围 `dc8f826..d1985d3`（三笔：`0748118` 主批 + `d8ed1b6` 修复批 + `d1985d3` 记录批）；run `head_sha=d1985d3d2724c73f6d78384ce0640327c819190c`（该次 push 的 tip，树含全部代码改动；交付锚仍是代码提交 `d8ed1b6`）。
- Secret scan：run `46709697936` / `completed` / `success` / `push`。
- Build：run `46709697999` / `completed` / `success` / `push`。
- 六个 check 全 `success`：Assemble Debug (JDK 21) / Unit tests / Arch guard (26 guards + mutation selftest) / Lint (baseline gate) / Secret scan (gitleaks + trufflehog) ×2。
- 本提交只改 `.md`，按 W29 只声明存在、不作锚。

## 步 8：明确未做 / 边界

- MCP 端到端 / token Keystore / 剪贴板默认值：维持未行使（MCP 仅理论推演 ⛔vacuous）。
- 1M 满窗真压：R4 永久不得写通过。doze 路径 (b)：维持关账。
- `stop()` 跨重试无独立行为判据（W77 用例只覆盖首次尝试）：本波只写进 KDoc，标「无判据」。
- `BoundedRead` 的 `Int.MAX_VALUE` 2 GiB 理论边界：只登记。
- `cancel()` 的「stop 早于 `activeRun` 登记」窄窗：未封，只在注释与本节登记。
- 「未触发」≠「通过」：lint 未在本波重跑（未动 `app/**` 资源与 lint 面），不写「lint 全绿」。
- g0 的 `dirty` 三态：**入仓证据只有 `dirty=yes`**（本波取证时树内确有未提交证据件）；`clean` 分支有一次本机实跑（树 clean、`dirty=no`、三路 0、rc=0）但**未入仓**；`unknown` 与 head 分支变异仅存在于仓外临时树。**本波无分支变异证据，不写「三态已验证」。**
