# W114 验收物 — 成批功能波（解冻 + 五波功能面合并批）

> 交付口径：本件 + `docs/w114-dispatch.md` + `docs/handoff-20261211-wave114.md` + 台账 W114 段 = **四处数字相等**：arch-guard PASS ok=27 vacuous=1 violation=0 fault=0、G10 **43601/46000（余 2399）**、fulltest **1111/0/0/0** = EXPECTED_TESTS '1111'、selftest **52/52**、APK 见 g4、verify 见绿纸、scanned 见 g7、journal 见 g5。

## 一、交付摘要

| # | 项 | 状态 | 说明 |
|---|---|---|---|
| 1 | 解冻（用户字面「一次性到底」） | ✅ | TOTAL_LINE_CAP 43500 → **46000**（第 3 次也是最后一次总量扩容）；三载体终态句式 + 4 个 G10 变异函数 + g6 纸同笔同步；LINE_CAPS/caps 基线未调（锚 294e1578） |
| 2 | 判据机器化（E-114-B-01，P1） | ✅ | `--selftest-paper-latest` 进 CI（最新波自动发现、fail-closed）；老波零变化 |
| 3 | M3 反向绕过堵口（E-114-B-05，P2） | ✅ | check ⑥ PASS 出处断言（PASS ⊆ CASES ∪ 控制白名单）+ 单测；伪造行必红 |
| 4 | 证据绑定（E-114-B-02，P1） | ✅ | 本波起新纸双行语义：主批 `head=`+`tree=`（工作树）+ 收尾批 `commit = <主批 sha>`（提交树，API 200 可达） |
| 5 | 契约㉒（E-114-B-06） | ✅ | W113 tip 双 run `48603194239`/`48603193594` 补登 w105/w111-dispatch §五；`--check-runs` 正控 rc=0 |
| 6 | B8 toolsGraph 严格 per-session | ✅ | `ActiveSessionRegistry`：指针与建表分离，会话层身份切换同刻拨指针（零 IO）；判据 +5 @Test，变异必红 |
| 7 | B9 RunnerCache 并发 BUSY | ✅ | 并发判据 ×3（同槽赢家一致 / 忙槽不逐出 / 异槽互不阻塞），latch 对齐 + 最终状态断言；负载加固（ready/start） |
| 8 | B10 三窗口判据 | ✅ JVM+结构 / ⚠️ 真机窗口 | 审批等待 stop 判据新增（latch 排死 + 迟到裁决不生效）；冷启/退避窗口既有判据钉住；结构判据表见派单卡 §三 |
| 9 | D2 WindowFreeze 必红断言 | ✅ | run 内非 HISTORY 前缀变化 ⇒ `PrefixDriftException` → `context:prefix-drift` Failed；首轮不误伤 |
| 10 | D3 capabilityMode 会话级不可变（骨架） | ✅骨架 | `ConversationIdentity.capabilityMode`（默认 standard、分支沿用、旧 JSON 兼容）；4 @Test |
| 11 | D4 ToolRegistry.revision + journal rev（记录面） | ✅骨架 | revision = 变更入口调用计数；journal `run_started … rev=R`（行形态全仓解析点已核） |
| 12 | D5 operationId 去重 + branch 规则值 | ✅ | journal 相邻重复 run_started 忽略；fromCommittedBoundary 规则值落纸 |
| 13 | D6/D7/D8 治理落纸 | ✅ | CompactHistory 保留规则值 / 配置分层设计注（不 force-push 收敛路）/ AGENTS.md 三段任务契约；D 类出处标注（审查报告转述、PDF 未随件） |
| 14 | MCP | ⛔vacuous | 用户明示不测 |

> 【W115 降级注记（外审 EXT-C P2-1 / EXT-A P3-10 收口）】D3 `capabilityMode` 当前**无生产消费者**（全仓 40 命中里零生产读取、无调用点传 lightweight）——语义为「模型面预留」，非「功能面已行使」；D4 `revision` 只在 `run_started` 落 `rev=R` 起点，**无 run 终点对账**（`run_settled rev_end=` 断言属后续批）。两者按 backlog 窄口径（字段 + journal 行）判「骨架已落，消费者另批」。

## 二、边界四栏（ⓐ/ⓑ/ⓒ/ⓓ）

| 栏 | 内容 | 本波状态 |
|---|---|---|
| ⓐ 永久边界 | 1M 满窗真压 / MCP vacuous / **46000 硬顶（W114 第 3 次也是最后一次扩容，触顶只拆不拓）** | 维持 + 更新 |
| ⓑ 已结案 | W102–W109 判据基建；W110 六面批1–4；W111–W113 修补链；**W114 解冻 + 判据机器化 + B/D 功能面** | 新增 |
| ⓒ 条件钩子 | g6 纸内三件自洽 + head↔树绑定（本波起双行语义：工作树 + 提交树）；cap 第三锚自签名已知余量（W111 勘误 §五.2 延续）；功能占比累计口径（本波 30% 严格值【W115 订正：原写 31%，机器纸 g9 = 32/106 = 30%】，累计待后续波） | 维持 + 登记 |
| ⓓ 待字面 | A5 分支隔离 / CPM / 会话列表 UI / 冷启窗口真机面 / g6 绑定截止波 / tip 死结三选项终局 / 销账三件套 / 隐私重写 / 锁件回改治理口径追认 / **契约㉒ 结构解（API 四字段）** / **UI 大改具名波号（A–E 核销后另给）** | 不代裁 |

## 二.1 常驻八件表（权威面 = 派单卡 §〇 = 交接 §五 = 台账 W114 段）

（见 `docs/w114-dispatch.md` §〇 —— 四处一致，本件不重复制表，以派单卡为权威源。）

## 三、判据（机器输出）

| 闸 | 实测 | 件 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；G9 十面一致；G10 **43601/46000（余 2399）** | `g1_archguard_w114.txt` |
| fulltest | tests=**1111** failures=0 errors=0 skipped=0（= `EXPECTED_TESTS '1111'` 同笔；20 模块 + 2 豁免） | `g3_fulltest_w114.txt` |
| selftest | **52/52 PASS**（独占；G10 变异函数 46000 同笔；`--selftest-paper` 含 ⑥ 自洽） | `g6_selftest_w114.txt` |
| 编译 | BUILD SUCCESSFUL；APK 字节见 g4 | `g4_build_w114.txt` |
| w55 | rc=0（23 认领 / 14 样本 / 11 哨兵） | `g2_w55_w114.txt` |
| w46 | 三路 0 rc=0（scanned 见实纸） | `g7_secretgate_w114.txt` |
| 真机 | 见 §四 | `g5_device_w114.txt` |
| selftest-paper（含 ⑥） | W114 纸自洽 OK（cases=48 + ⑥ 出处）；W113 旧纸按新 CASES 判红（预期，锁件不重出） | `g8_selftest_paper_w114.txt` |
| 功能占比 | 严格口径 32/106 = **30%** ⚠️（机制面 KDoc 纪律，不删 KDoc 凑数）；机制归属 106/106；累计口径待后续波 | `g9_funcshare_w114.txt` |
| verify-manifests | 见绿纸 | `verify_manifests_w114_final.txt` |
| 契约㉒ | W113 tip 双 run 补登；正控 rc=0 / 负控 rc=1 | `g0_ci_runs_w114.txt` |

## 四、真机行使（Android 13；有线 adb；工作空间绝对路径 adb；不截图）

真机终态（详见 `evidence/raw/w114/g5_device_w114.txt`）：journal **452→456**（2 对 0 孤儿，rev=14/14 = D4 新行形态首现）；B7 skill_create 两 run 均 tools=0 ⇒ **⚠️ 端点方差**（不写成通过）；plan/分支回归 ✅（计划块恢复 + plan_mirror 正控 2 / 负控 0 增）；tmp 0；deviceLogTail 2 行脱敏。

## 五、E-POOL 回执处置对照（三份 W113 报告 → 本批）

逐条见 `docs/w114-dispatch.md` §E-POOL（12 键全处置：✅ 9 / ⚠️ 2 / 呈字面 1）。CONFLICT 一处（E-114-B-08 赶工字面）按用户 new.md 最新字面裁决。

## 六、未行使 / 边界（不得写成通过）

- MCP ⛔vacuous；B7 skill_create 模型侧真机结果见 g5（模型不调工具 ⇒ 端点方差如实登记）。
- B10 真机毫秒窗口 ⚠️ 保留（JVM + 结构判据已落；D1 冷启正控随真机批行使）。
- 注入面排他性 ⚠️（负控=模型盲测对照，列挂账不扩面）；`PlanStateHolder` 并发窗 ⚠️；分支单向门 ⚠️。
- 功能占比严格口径 30% ⚠️（见 §三 g9 行；【W115 订正】原写 31%，以机器纸 g9 为准）——不删 KDoc 凑数，累计口径后续波核算。
- 契约㉒ 三选项终局 / A5 / CPM / 会话列表 UI / 隐私重写 / 锁件回改追认 ⛔/⚠️ 待字面。

## 七、守恒

- 模块 22、零新增 G 编号 / CI job / Gradle 模块；`LINE_CAPS` 22 条与 caps 锚 294e1578 一字未动。
- 台账状态列零动（216/53/153/10）；段 88 → **89**（一个段号承载整批）；零销账。
- MANIFEST_w105–w113 锁件一字未动；本波证据入 `evidence/raw/w114/`。
- `@Test` 1093 → **1111**（+18，与 `EXPECTED_TESTS` 同笔）；`EXPECTED_CLAIMS` 23 不变（journal 行形态变更是 AgentRunJournal 非 DiagnosticLogSink，不进 PROBE_FORMS）。
- journal 行形态：`run_started runId=X inputChars=N rev=R at=…`（新增 rev 字段；成对判据不变）。
- 隐私：不截图；deviceLogTail 过脱敏门；整段 logcat 未回灌；端点 / 型号 / serial / 凭据 / 本机路径不复述。
