# W79 验收物 — 四份外审裁决 / journal 归属 supersede / 取消判据补强

> 基线 `e692722`（W78 终态）；代码提交 `54a59b43`、记录批 `6013550`（取证时 HEAD）；不硬写最终 tip。
> 判定四态：✅通过 / ⚠️部分 / ⛔不适用 / ⛔vacuous。未触发 ≠ 已验证通过。

## 步 1 — 四份外审逐条裁决（12 条）

| # | 论断 | 裁决 | 落点 |
|---|---|---|---|
| 1 | 报告① P1 journal 归属互斥 | ✅成立 | W76/W77 段 supersede；证据件字节不动 |
| 2 | 绿纸双 hash 复算入口 | ✅成立 | W78 段 + handoff §九补 blob id 命令 |
| 3 | busyState 方向反转过程注记 | ✅成立 | W78 段 + handoff §三 |
| 4 | 派单卡旧值 / build.yml 954 | ⚠️弱成立 | 派单卡加「W79 终值对照」抬头；build.yml 过程注释保留 |
| 5 | stop 跨重试无独立判据 | ✅成立 | +1 `@Test` + 两条必红变异 |
| 6 | beginRun 直连契约无机械判据 | ✅成立 | KDoc 标契约级非行为级，不补判据 |
| 7 | 四纸同 head 少算 | ✅成立 | 订正为六纸（实读六件第 1 行） |
| 8 | SSE 帧含分隔符 KDoc 歧义 | ✅成立（文档） | KDoc 补口径，不改代码 |
| 9 | 阶段 3 空事件假绿 | ✅成立 | 补 `isNotEmpty()` + 必红变异 |
| 10 | 报告④ M2 `loadSkillNames` Throwable | ⛔不成立 | 现役 `ChatSkillInput.kt:28-30` 已有 CE 前置重抛，引文过时 |
| 11 | 报告④ 发现 A | ⚠️方向项 | 真机六端点全 NONE/false ⇒ 潜伏面未证，不代裁、不补判据 |
| 12 | cancel 窄窗封口 | ⚠️未封（有据） | Main 单线程无抢占 + runGate 四次兜底；预登记与 W78 P1-3 冲突、同步窗口无必红变异 ⇒ 维持登记 |

外援通道失败（方案席 429 / particle 404）见 `docs/w79-dispatch.md` §〇。

## 步 2 — 代码与判据

- `AttemptCancellationTest.kt`：+1 `@Test` `stopDuringAnAttemptCancelsEveryLaterRegistrationUntilRunStart` —— stop 后每次 register 立即 cancel、beginRun 复位后不再粘滞。
- `EngineRunResetWiringTest.kt`：阶段 3 补 `events.isNotEmpty()` 假绿断言。
- `SseEventParser.kt` / `LlmEngine.kt`：两处 KDoc 口径钉死（帧含分隔空行 ≤2 字节；直连 generate 契约非行为级）。
- 严格 `^\s*@Test\b` **956** = `EXPECTED_TESTS` **956**（裸 grep 不作对账值）；`.github/workflows/build.yml` 同提交对账。
- 三条必红变异全 rc=1、逐字节还原：`evidence/raw/w79/mutation_summary_w79.txt`。

## 步 3 — 账本与守恒

- 状态列 awk 实跑 **216 行 / 52 CLOSED / 154 OPEN / 10 CARRIED**，段数 53→**54**，零 `W79-` 行。
- `check-row 76/77/78/79` 全 rc=0（W79 段点名 5 ID 已补行内注记，状态列不动）。
- `W16-03` / `W24-01` / `W3-04` / `W6-05` / `W9-07` 维持 `OPEN`，销账权在用户。行级留痕 ≠ 销账。
- 台账治理 A1/A2/A3 不采纳（M1 方向变更 + M3 冻结 + 用户禁「判据升级→空转→重取证」循环）。

## 步 4 — 四闸门

| 闸 | 结果 |
|---|---|
| 0 3b-ext 三路 | tracked=0 / untracked=0 / ignored=0；`head=e692722…（W78 基线） dirty=yes`；rc=0（W80 复核订正） |
| 1 出包 DET | DET-1 双编同 `0760d2bf…` / 68,542,138 B；DET-2 装机包同 sha |
| 2 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 40134/42500、core-design 12600/12600、G12 199/200 |
| 3 selftest | 31/31 PASS（341s） |
| 4 fulltest | 956/0/0/0；15 模块有结果（core-overlay 无测试源集，既定口径） |
| Python | 15/15（不计入 `EXPECTED_TESTS`） |

## 步 5 — 真机

- 唤醒三步法；装机字节一致（DET-2）。
- 端点 A `W79LIGHTNIN` 逐字（1.8k in/44 out，IME 末尾字未提交导致题面少 G，模型逐字回收到的文本）；端点 B `W79NANO` 逐字（1.8k in/58 out）。
- 长回答停止后 UI 恢复「发送」态；journal 74→78 行两对、0 孤儿。
- 六端点全 `reasoningStyle=NONE` + `supportsReasoning=false` ⇒ 发现 A 潜伏面 ⛔vacuous，不写成用户可见缺陷。
- 脱敏截图应用栏整条打码（带内单色 + 带外差分 0）；deviceLogTail 仅本波窗 9 行、无端点标识；整段 logcat / 原始截图不入仓。

## 步 6 — 边界声明

- MCP 仅理论推演 ⛔vacuous（用户本轮明确）；1M R4 永久不得写通过；doze 路径 (b) 关账。
- 端点 C/D 本波未行使，不写「已验证」。
- cancel 窄窗未封、发现 A 潜伏面未证、M2 引文过时、外援通道失败——均如实登记，不推断为已修复/已验证。
- handoff 不把推断写成事实；CI 四字段以公开 API 直连实取为准（回填见 §步 8）。

## 步 7 — 绿纸锚点

终态 `python scripts/verify-manifests.py` 输出入 `evidence/raw/w79/verify_manifests_w79_final.txt`；summary `manifests=21 rows=340 ok=339 bad=0 selfref=1 faults=0 rc=0`。**当场登记双值**：git blob `8bb094172ec6ec1c55997e1722e5a500be569ce3`、内容 sha256 `1064f88e42a9a6e3027e3ccc5ae8838083f3ceb5f7baafc5d6fafcd0b18ab11e` / **1741 B（LF blob 口径；工作树 CRLF 1764 B 不是锚点，W80 复核订正）**（二次脱敏后终值；首版 `a294b9e5…`/`fefab7a9…` 因 g2/g3 证据纸含本机路径作废，已重出）；blob id 复算 = `git hash-object evidence/raw/w79/verify_manifests_w79_final.txt`，内容 sha256 复算 = `git show HEAD:evidence/raw/w79/verify_manifests_w79_final.txt | sha256sum`（LF 归一口径）。纸内 `head = 6ea1848…` 为重出绿纸时的 HEAD，非代码提交 `54a59b43`、非最终 tip（W80 复核订正）。

## 步 8 — CI 四字段

> **CI（公开 API 四字段）**：交付判据 = **Secret scan `46817553244` success / Build `46817553280` success**，head_sha=`0f49d365e15bc45a8bc8023fbc5dc36ac2ff22ce`（push `e692722..0f49d36`，事件 push，6 个 check 全 success —— Assemble Debug / Unit tests / Arch guard / Lint / Secret scan ×2；curl 直连 + cache-busting 实取）。首推 `6ea1848` 的 Secret scan `46816662163` 因 3b-ext 命中 g2/g3 证据纸本机路径判红、Build 已 success；rerun 仍红坐实确定性命中，脱敏后重推双绿。纯文档回填提交按 W29 只声明存在、不作锚。
