# W78 交接 — 三条 P1 断根 / 取消窗口封口 / 多模型矩阵

> 基线 `main dc8f826`；代码提交两笔 `0748118`（主批）+ `d8ed1b6`（修复批，**交付锚**），其余为记录/回填批。现役仓 `harness-v2`。
> 交付判据以代码提交 + 双 run 为锚，记录批只作回填；**不硬写「最终 tip」sha**。

## 一、本波做了什么（一段话）

按用户「继续按前面的裁决计划执行、深度裁决分歧及方向、先本地 UI/功能 + 真机再推仓 CI、不得零改动循环」推进。两份 W77 外审 + 一份新人报告共 3 条 P1 / 7 条 P2 / 6 项增量，逐条裁决：三条 P1 全部落地（行级留痕断根 `check-row 77` rc=1→0；绿纸 head 两套值列表订正；`AttemptCancellation` KDoc 与实现反向 + 第三窗口封口）。代码面另修三处真缺陷：取消态复位点从 `generate()` 移到 run 起点的 `beginRun()`（并补端到端接线判据）、SSE 帧上限从「按 chunk」改「按帧」、`BoundedRead` 截断点回退 UTF-8 字符边界；`@Test` 951→**955**、八条必红变异。真机做四模型矩阵（A/B/D 逐字、C 非逐字如实登记）、审批隔离回归、停止收敛；DET 双编同 hash、装机包 = 交付包。四闸门全绿且**四纸同 head `d8ed1b6`**。

## 二、分歧裁决摘要

完整表见 `docs/w78-dispatch.md`（含 §七「裁决→落地偏差」）与 `docs/analysis/w78-acceptance.md` 步 1。要点：

1. **P1-1 成立**：`check-row 77` 实跑 rc=1、5 ID 行内零 W77 注记、全仓零处登记该门禁。补 5 行事实登记 + 跑绿 + 恢复为收尾必跑。
2. **P1-2 成立且方向相反**：绿纸实物 head = `ff57795…`（正是代码提交），四闸门纸才是 `c0e572c…`；文档原句写反。订正并列表。
3. **P1-3 拆两半**：KDoc 与实现相反 = 成立；第三窗口 = **API 层成立、生产可达性未证**（`ChatViewModel.runGate` 四次早退兜住）。代码级封口用 `beginRun()` 接线，不写成「修复了用户可见缺陷」。
4. **P2-6 部分成立**：62/48/六对**三者自洽**；真缺口是 62−48 的 2 行为波间单次 run（`6cace7c7` @11:52:04Z）从未登记。外审「七对全归 W77」不成立。
5. **新人④ AGSL 不成立**：`scripts/tests/test_shader_safe_normalize.py:65-75` 判据在、CI 真行使；错因=未核 `scripts/tests` 判据层。
6. **新人⑤ 节指错**：交接 §五 是真机与出包，§三 才是改动面且按面不列路径 ⇒ 只做**报告工具**，不做解析式门禁。
7. **MCP / 1M / doze**：MCP 仅理论推演 ⛔vacuous；1M R4 永久不得写通过；doze 路径 (b) 关账。

## 三、代码 / 工具 / 测试

- **取消复位点**：`LlmEngine.beginRun()`（默认空实现）+ `AgentRunner.run` 在 `activeRun.set` **之前**调用 + `RemoteEngineBridge` 显式委托 + `RemoteLlmEngine.beginRun()` 承担 `stopRequested=false` 与 `resetForNewRun()`；`generate()` 的 flow 体不再复位。`cancel()` 的早退语义写进注释（stop 早于登记 = no-op，窄窗未封）。
- **SSE**：`feed()` 分段喂入（每段 ≤ `maxFrameBytes - size`，append 后立即 drain），`append` 判据成为段长断言；`[DONE]` / `finish()` 语义不变。
- **BoundedRead**：`charBoundary()` 按 lead byte 期望长度回退（≤3 字节），**只在 `truncated=true` 时回退**（未截断的坏 UTF-8 保留 U+FFFD 才诚实）。
- **工具**：`scripts/changed-files-report.sh`（账实报告，非门禁；错误路径 rc=2 三例实测）；`scripts/w46-local-secret-gate.sh` 输出加 `head/at/dirty`（三态判定写在代码里：非 git 树与 `git status` 失败均 `unknown`；**入仓证据只有 `dirty=yes`**，`clean` 有一次未入仓的本机实跑，`unknown` 与 head 分支变异仅在仓外；**本波无分支变异证据，不写「三态已验证」**），selftest 回显 `head -3`。
- **契约文档**：`docs/01-architecture.md` 的 `LlmEngine` 成员表补 `beginRun()`；拓扑/依赖/决策表三处「谁实现端口」订正为 `RemoteEngineBridge`。
- **测试**：新增 4 条 `@Test`（引擎 stop-early / SSE 双帧 / UTF-8 切字 / beginRun 接线 3 阶段），`EXPECTED_TESTS` 951→**955** 同提交对账。Python 15/15 不变。
- **一次未复现的 BUILD FAILED**：主理人首轮 `:core-agent:testDebugUnitTest` 报 `BUILD FAILED`，日志未留存、失败任务未取到；同树连续两次复跑（含 `--rerun-tasks`）全绿。**根因未证，不写推断。**
- **W79 过程补记**：主批 `0748118` 曾误判 `busyState` 由停止按钮驱动并把置位挪到 `activeRun.set` 之后；修复批 `d8ed1b6` 核全树 14 处命中（零 UI 消费者）后撤销回位。详见台账 W78 段 W79 过程注记。

## 四、账本与守恒

- 台账 **216 / 52 CLOSED / 154 OPEN / 10 CARRIED** 不变，段数 52→**53**，零 `W78-` 行。
- 行级注记：5 行补 W77（P1-1 断根）+ 5 行补 W78 复核；`check-row 77 / 78` 均 **rc=0**。
- **行级留痕 ≠ 销账**：`W24-01` / `W3-04` / `W6-05` / `W9-07` 维持 `OPEN`；`W16-03` 只给执行层口径（非用户裁决、一句话可推翻）。
- `LINE_CAPS` / `TOTAL_LINE_CAP` / `VACUOUS_BASELINE` / 模块数 / CI job 数：未动。

## 五、改动面

- 新增：`docs/w78-dispatch.md`、`docs/analysis/w78-acceptance.md`、`docs/handoff-20261201-wave78.md`、`core-agent/.../loop/ActiveRun.kt`、`core-data/src/test/.../EngineRunResetWiringTest.kt`、`scripts/changed-files-report.sh`、`evidence/raw/w78/`（21 件，MANIFEST 21 行）。
- 修改（代码/工具）：`AgentRunner.kt`、`LlmEngine.kt`、`RemoteEngineBridge.kt`、`AttemptCancellation.kt`、`RemoteLlmEngine.kt`、`SseEventParser.kt`、`BoundedRead.kt` + 4 个测试文件 + `build.yml`（955 + 注释）+ `scripts/w46-local-secret-gate.sh` + `docs/01-architecture.md`。
- 修改（记录）：台账 5+5 行注记与 W78 段、`handoff-20261201-wave77.md` §八绿纸 head 订正。
- 未改：`app/**`、`core-design/**`、任何阈值常量、任何历史证据件字节。

## 六、四闸门 + DET + 真机

| 闸 | 结果 |
|---|---|
| 0 3b-ext 三路 | tracked=0 / untracked=0 / ignored=0；`head=d8ed1b6… dirty=yes`；rc=0（`g0_secret_gate_w78.txt`） |
| 1 出包 DET | DET-1 双编同 `1c2a61bc8c48c5b9a986787e963ecabcd420a092a110ca19df51b08ec9489c83` / 68,542,138 B；DET-2 装机包同 sha（`apk_sha256_w78.txt`） |
| 2 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 **40134**/42500、core-design **12600**/12600、core-agent 6438/6500、feature-chat 3474/3520、G12 **199/200**（`g2_arch_guard_w78.txt`） |
| 3 selftest | **31/31 PASS**（345s，head `d8ed1b6`）（`g3_selftest_w78.txt`） |
| 4 fulltest | **955 / 0 / 0 / 0**；15 模块有结果（core-overlay 无测试源集，既定口径）（`g4_fulltest_w78.txt`） |
| Python | **15/15 OK**（不计入 `EXPECTED_TESTS`）（`python_tests_w78.txt`） |

真机（Android 13，有线 adb，唤醒三步法）：装机字节一致 → 四端点切换（设为当前 + 二次确认）→ A `W78LIGHTNING` 逐字（1.8k in / 29 out）、B `W78NANO` 逐字（1.8k in / 58 out）、C `This is the final answer` **非逐字**、D `W78SUPER` 逐字 → `memory_write` 三键审批卡 + 待决时新对话后 `请求授权` 计数 0 → 长回答点停止后恢复「发送」态 → journal 62→74 行（六对、0 孤儿）→ 六张截图打码带内单色、带外差分 0。MCP / 1M 满窗 / doze ⛔vacuous。

## 七、CI（公开 API 四字段）

公开 API 四字段实取（curl 直连，`?_t=` cache-busting）：

- push 范围 `dc8f826..d1985d3`（三笔，含代码提交 `0748118` / `d8ed1b6`）；run `head_sha=d1985d3d2724c73f6d78384ce0640327c819190c`（该次 push 的 tip，树含全部代码改动，**交付锚仍指代码提交 `d8ed1b6`**）。
- Secret scan：run `46709697936` / `completed` / `success` / `push`。
- Build：run `46709697999` / `completed` / `success` / `push`。
- 六个 check 全 `success`：Assemble Debug (JDK 21) / Unit tests / Arch guard (26 guards + mutation selftest) / Lint (baseline gate) / Secret scan (gitleaks + trufflehog) ×2。
- 回填提交只改 `.md`，按 W29 只声明存在、不作锚。

## 八、明确未做 / 边界

- 未做：MCP 端到端 / token Keystore、1M 满窗真压、doze 强杀、前台服务路径 (b)、剪贴板默认值、`stop()` 跨重试的独立行为判据、`BoundedRead` 的 2 GiB 理论边界。
- 不写成通过：MCP ⛔vacuous；1M R4 永久不得写通过；doze 路径 (b) 关账；端点 C 只写「语义等效」。
- 未封：`cancel()` 在 `isStreaming` 置位到 `activeRun` 登记之间的窄窗（毫秒级、未观测到用户可见失败）。
- lint **未在本波重跑**（未动 `app/**` 资源与 lint 面）⇒ 不写「lint 全绿」，只引 W77 的硬门禁状态。
- 隐私：外审原文不整件入档；不入仓会话历史 / 凭据 / 端点标识（模型名、URL、provider 名）/ 设备型号序列号 / 本机路径 / 私人图片 / 整段 logcat。

## 九、收尾契约（一次性终止）

- **收尾步骤**：① `bash scripts/check-row-annotations.sh 77` rc=0（5 ID）；② `bash scripts/check-row-annotations.sh 78` rc=0（5 ID）；③ 状态列 awk 实跑 216/52/154/10；④ 九类脱敏 tracked + untracked 复扫与 3b-ext 三路 0；⑤ `python scripts/verify-manifests.py` 终态 **20 份 / 327 行 / 326 可校验 / 1 自指（W73 历史件）/ 0 BAD / 0 FAULT / rc=0**；⑥ `bash scripts/changed-files-report.sh <base> <code-commit>` 入 `changed_files_report_w78.txt`。
- **绿纸锚点（当场登记）**：`evidence/raw/w78/verify_manifests_w78_final.txt` git blob `d697116f13684f7f6e730b4d8b7b95acb70edd5f`、`sha256=c603e083652158dbd506671aebef6dd6da3718d8c0e65de497c0bd2fb9a60ac6` / **1620 B**，对照命令 `git show HEAD:evidence/raw/w78/verify_manifests_w78_final.txt | sha256sum`。纸内 `head = d8ed1b6…` = **取证时 HEAD = 交付锚**（三限定：取证时 HEAD、非 tip、非回填后 tip）。**W79 补**：blob id 复算入口 = `git hash-object evidence/raw/w78/verify_manifests_w78_final.txt`（与内容 sha256 是两样东西，两条命令各复算一值；W78 原文只给后者）。
- **六纸同 head（W79 措辞订正）**：g0/g2/g3/g4/绿纸/`changed_files_report` 六件 head 全为 `d8ed1b6` —— 本波首次做到「取证时 HEAD = 交付锚」，不再有两套 head 需要列表。W78 原文写「四纸」（只列 g2/g3/g4/绿纸），措辞少算 g0 与账实报告件两件；六件实物第 1 行均已实读，值无误。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：

1. 本交接
2. `docs/analysis/w78-acceptance.md`
3. `docs/w78-dispatch.md`（含 §七落地偏差）
4. `docs/06-deferred-ledger.md` 的 W78 段 + 5 行 W77 注记 + 5 行 W78 注记 + W77 段绿纸 head 订正
5. `evidence/raw/w78/` 全部件（MANIFEST + 绿纸 + g0–g4 + DET + 六张脱敏图 + 真机探针 / journal ×2 / 日志尾 / 摘敏复核 / 变异 ×3 / Python / 账实报告）
6. `docs/01-architecture.md` 的 `LlmEngine` 契约订正；`handoff-20261201-wave77.md` §八 head 订正

**制品（不含）——硬边界**：会话历史 / 凭据 / 端点标识（模型名、URL、provider 名）/ 设备型号序列号 / SSID / 本机路径 / 私人图片 / 整段 logcat / 「建议下一链做什么」类前瞻指令。

**边界声明**：

- P1-3 是 **API 层封口**，生产可达性未证；不写成「修复了用户可见缺陷」。
- `stop()` 早于 `activeRun` 登记的窄窗**未封**，只有注释与登记。
- 端点 C **非逐字**；四模型中只有 A/B/D 逐字。
- 一次 BUILD FAILED **根因未证**，不写推断。
- 「未触发」≠「已通过」：lint 未重跑、MCP/1M/doze 维持边界。
- 行级留痕 ≠ 销账；W24-01 / W16-03 / W3-04 / W6-05 / W9-07 状态未动。
- **独立复审（W78，限定三项）**：① 五条接线变异实测全红、第四条单钉 `stopRequested` ✅；② `busyState` 已回 `forRequest` 之后 / `launch` 之前，`keepWhile={isBusy}` 语义恢复 ✅；③ `^\s*@Test\b` 955 ↔ `EXPECTED_TESTS 955` ✅。同一复审另指出 g0 `dirty` 分支缺变异证据，已按「不写成已验证」降级登记（见验收物步 8）。
