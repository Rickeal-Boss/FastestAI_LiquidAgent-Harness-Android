# W79 交接 — 四份外审分歧裁决 / journal 归属 supersede / 取消判据补强

> 基线 `main e692722`；代码提交 `54a59b43`（代码批）+ `6013550`（记录批，取证时 HEAD）；交付判据以代码提交 + 双 run 为锚，**不硬写最终 tip sha**。现役仓 `harness-v2`。

## 一、本波做了什么（一段话）

按用户「继续按前面的裁决计划执行、深度裁决分歧及方向、先本地+真机再推仓 CI、不搞零改动循环」推进。四份外审逐条裁决 12 条（详见 `docs/w79-dispatch.md`）：一条 P1（journal 同一 runId 归属互斥）以台账 W76/W77 段 supersede 断根、证据件字节不动；两条真判据补强（stop 跨重试独立行为用例、阶段 3 假绿断言）+ 两条 KDoc 口径钉死（SSE 帧含分隔符、beginRun 直连非行为级）；三条必红变异全红并逐字节还原。真机做 A/B 两端点逐字回声、停止收敛、journal 74→78 行配对、脱敏截图回填。**关键现场证据**：设备六端点全 `reasoningStyle=NONE`+`supportsReasoning=false`，据此裁定发现 A 属潜伏面未证（⛔vacuous）、不代裁不补判据；M2 因现役已有 CE 前置重抛判为报告引文过时。四闸门全绿。方案席 429、particle 免费池 404 两路外援失败，主理人接手、不重试 spawn。

## 二、分歧裁决摘要

1. **P1 journal 归属**：成立。W76 权威件把 `6cace7c7…` 计入 48 行/7 对，W78 recount 判为波间 run —— 同一 runId 互斥。落台账 W76/W77 段 supersede（以 recount 为准），**不改 MANIFEST 锚定的证据字节**。三值自洽 48+2+12=62。
2. **发现 A**：成立但属方向项。真机六端点全 NONE/false，潜伏面不可达；修法需 wire + UI 文案 + `hardOffDowngraded` 三处联动，M1 归用户。补判据会锁死当前行为，不做。
3. **M2 不成立**：`ChatSkillInput.kt:28-30` 已有 `catch (CancellationException) { throw c }` 前置，报告引文过时；全仓 20+ 处 `catch(Throwable)` 多为工具结果兜底，一刀切会造成口径分裂。
4. **cancel 窄窗不封**：`AgentRunner.kt:118-125` 同步无挂起点，生产 Main dispatcher 单线程无抢占、`runGate` 四次早退兜底；报告①建议的预登记会让 stop 在 `beginRun()` 复位前调 `engine.stop()`、反被抹掉（与 W78 P1-3 冲突），且同步窗口无法构造必红变异。维持 W78「未封、另波处理」，不写已修复。
5. **台账治理 A1/A2/A3 不采纳**：改状态列 114 行属 M1 方向+销账权；新增 CI job 触 M3 冻结；两者都命中用户明令禁止的循环。

## 三、代码 / 工具 / 测试

- `AttemptCancellationTest.kt` +1 `@Test`（stop 跨重试粘滞 + beginRun 复位）；`EngineRunResetWiringTest.kt` 阶段 3 补 `events.isNotEmpty()`。
- `SseEventParser.kt` KDoc 补「帧 = 内容+分隔空行（≤2B）」；`LlmEngine.kt` KDoc 标「直连契约非行为级」。
- `.github/workflows/build.yml`：`EXPECTED_TESTS` 955→**956** 同提交对账（裸 grep 958 不作对账值）。
- 三条必红变异：`register` stopped 分支失效 / `cancel` 不置 stopped / 阶段 3 断言强制 false，全 rc=1、逐字节还原（`evidence/raw/w79/mutation_summary_w79.txt`）。
- 未改：`LINE_CAPS` / `TOTAL_LINE_CAP` / `VACUOUS_BASELINE` / 模块数 / CI job 数 / 任何阈值 / 任何历史证据件字节。

## 四、账本与守恒

- 台账 **216 / 52 CLOSED / 154 OPEN / 10 CARRIED**（awk 实跑不变），段数 53→**54**，零 `W79-` 行。
- `check-row 76/77/78/79` 全 rc=0（W79 段点名 5 ID 已补行内注记——避免 W78 P1-1 同类「段级写了、行级没写」）。
- 行级留痕 ≠ 销账：`W24-01`/`W16-03`/`W3-04`/`W6-05`/`W9-07` 状态列不动，销账权在用户。

## 五、改动面

- 新增：`docs/w79-dispatch.md`、`docs/analysis/w79-acceptance.md`、本交接、`evidence/raw/w79/`（MANIFEST + 绿纸 + g0–g4 + DET + 脱敏图 + 探针 + journal 尾 + 日志尾 + 变异 + mask check）。
- 修改（代码）：`AttemptCancellationTest.kt`、`EngineRunResetWiringTest.kt`、`SseEventParser.kt`、`LlmEngine.kt`、`.github/workflows/build.yml`。
- 修改（记录）：`docs/06-deferred-ledger.md`（W76/W77 supersede + W78 三处补记 + W79 段 + 5 行注记）、`docs/handoff-20261201-wave78.md`（§三/§九补记）、`docs/w78-dispatch.md`（§七终值对照抬头）。
- 未改：任何 `app/**`、`core-design/**`、任何历史证据件字节、任何阈值常量。

## 六、四闸门 + DET + 真机

| 闸 | 结果 |
|---|---|
| 0 3b-ext 三路 | tracked=0 / untracked=0 / ignored=0；`head=e692722…（W78 基线） dirty=yes`；rc=0（W80 复核订正：原记 `6013550…`，与实物首行不符） |
| 1 出包 DET | DET-1 双编同 `0760d2bf…` / 68,542,138 B；DET-2 装机包同 sha |
| 2 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 40134/42500、core-design 12600/12600、G12 199/200 |
| 3 selftest | 31/31 PASS（341s） |
| 4 fulltest | 956/0/0/0；15 模块有结果（core-overlay 无测试源集，既定口径） |
| Python | 15/15 |

真机（Android 13 有线 adb，唤醒三步法）：装机字节一致 → A `W79LIGHTNIN` 逐字（1.8k in/44 out）、B `W79NANO` 逐字（1.8k in/58 out）→ 长回答停止后 UI 恢复「发送」态 → journal 74→**78 行**两对、0 孤儿 → 脱敏截图应用栏整条打码、带内单色带外差分 0；deviceLogTail 仅本波窗 9 行（无端点标识）。端点 C/D 未行使。MCP / 1M / doze / 发现 A 面 ⛔vacuous。

## 七、CI（公开 API 四字段）

> **CI（公开 API 四字段）**：交付判据 = **Secret scan `46817553244` success / Build `46817553280` success**，head_sha=`0f49d365e15bc45a8bc8023fbc5dc36ac2ff22ce`（push `e692722..0f49d36`，事件 push，6 个 check 全 success —— Assemble Debug / Unit tests / Arch guard / Lint / Secret scan ×2；curl 直连 + cache-busting 实取）。首推 `6ea1848` 的 Secret scan `46816662163` 因 3b-ext 命中 g2/g3 证据纸本机路径判红、Build 已 success；rerun 仍红坐实确定性命中，脱敏后重推双绿。纯文档回填提交按 W29 只声明存在、不作锚。

## 八、明确未做 / 边界

- 未做：MCP 端到端（用户本轮明确仅理论推演）、1M 满窗真压、doze 强杀、前台服务路径 (b)、端点 C/D 矩阵、thinking 降级 UI（真机无 supporting style 端点）、发现 A 代码修复、cancel 窄窗封口、台账治理 A1/A2/A3。
- 不写成通过：MCP ⛔vacuous；1M R4 永久不得写通过；doze 路径 (b) 关账；发现 A 潜伏面 ⛔vacuous；端点 C/D 未行使；cancel 窄窗未封。
- 外援失败如实登记：方案席 429 / particle 404，不推断为账户额度问题。
- 隐私：外审原文不整件入档；不入仓会话历史 / 凭据 / 端点标识（模型名、URL、provider 名）/ 设备型号序列号 / 本机路径 / 私人图片 / 整段 logcat。

## 九、收尾契约（一次性终止）

- **收尾步骤**：① `check-row 76/77/78/79` 全 rc=0；② 状态列 awk 实跑 216/52/154/10、段数 54、零 `W79-` 行；③ 九类脱敏 tracked + untracked 复扫与 3b-ext 三路 0；④ `python scripts/verify-manifests.py` 终态绿纸入仓；⑤ `bash scripts/changed-files-report.sh <base> <code-commit>` 入证据。
- **绿纸锚点（当场登记）**：`evidence/raw/w79/verify_manifests_w79_final.txt` git blob `8bb094172ec6ec1c55997e1722e5a500be569ce3`、内容 sha256 `1064f88e42a9a6e3027e3ccc5ae8838083f3ceb5f7baafc5d6fafcd0b18ab11e` / **1741 B（LF blob 口径；工作树 CRLF 1764 B 不是锚点，W80 复核订正）**（W79 二次脱敏后终值；首版 `a294b9e5…`/`fefab7a9…` 命中 g2/g3 证据纸本机路径，已脱敏重出）。双命令对照（各复算一值）：blob id = `git hash-object evidence/raw/w79/verify_manifests_w79_final.txt`；内容 sha256 = `git show HEAD:evidence/raw/w79/verify_manifests_w79_final.txt | sha256sum`（LF 归一；工作树 CRLF sha `9c66714b…` 不是锚点值）。纸内 `head = 6ea1848…` = 重出绿纸时的 HEAD，非最终 tip、非代码提交 `54a59b43`（W80 复核订正：原记 `6013550…` 是首版绿纸 head，重出后未跟）。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：① 本交接；② `docs/analysis/w79-acceptance.md`；③ `docs/w79-dispatch.md`（含 §〇 外援通道 + §一 裁决总表）；④ `docs/06-deferred-ledger.md` 的 W79 段 + 5 行 W79 注记 + W76/W77 supersede + W78 三处补记；⑤ `evidence/raw/w79/` 全部件；⑥ W78 三处订正（handoff §三/§九、w78-dispatch §七）。

**制品（不含）——硬边界**：会话历史 / 凭据 / 端点标识（模型名、URL、provider 名）/ 设备型号序列号 / SSID / 本机路径 / 私人图片 / 整段 logcat /「建议下一链做什么」类前瞻指令。

**边界声明**：P1-1 是记录归属裁决（证据字节不动）；发现 A 潜伏面未证、不代裁；M2 不成立；cancel 窄窗未封且给出不封依据；行级留痕 ≠ 销账；「未触发」≠「已通过」；外援通道失败是环境事实非额度推断。
