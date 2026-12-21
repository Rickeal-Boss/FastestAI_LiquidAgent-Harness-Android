# W115 验收物 — 成批修补波（五份 W114 回执聚合 + B8 残余收口 + 判据堵口）

> 交付口径：本件 + `docs/w115-dispatch.md` + `docs/handoff-20261211-wave115.md` + 台账 W115 段 = **四处数字相等**：arch-guard PASS ok=27 vacuous=1 violation=0 fault=0、G10 **43614/46000（余 2386）**、fulltest **1112/0/0/0** = EXPECTED_TESTS '1112'、selftest **52/52**、verify 57 manifests / 721 rows / ok=720 / bad=0 / faults=0 / rc=0、scanned=1908（W116 订正：以 g7 纸实值为准，原写 1910 无证据支撑；W115 index 为锁件，其内历史值不回改，见 W116 勘误登记）、journal 456→458（见 g5）。

## 一、交付摘要

| # | 项 | 状态 | 说明 |
|---|---|---|---|
| 1 | 契约㉒ 真 tip 补登（E-115-A-01，S1，4 源） | ✅ | W114 收尾批真 tip `09212c5` 双 run `48762681051`（Build 五 job 全 success）/`48762680781`（Secret scan）首笔补入 w105/w111 §五；`--check-runs` 登记前 rc=1 unregistered=2 → 登记后 rc=0 unregistered=0；W115 首推 verify 因此不红 |
| 2 | B8「严格 per-session」残余窗口收口（E-115-A-02，S1，2 源，CONFLICT 裁决） | ✅（射程订正） | `ActiveSessionRegistry.forSession` 去 `.also{active=sid}` —— 带 sid 取用只解析不拨指针；指针唯一写口 = `activate`（会话身份切换同刻零 IO）；测试语义改（旧 sid 取用不得污染无参读口）。**W116 射程订正（外审 EXT-B P2-3 / EXT-E P3）**：判别性判据 = JVM `forSessionDoesNotMoveTheActivePointer`（变异必红）；真机 rotate 正控在 W114 版本同样会过（当时 `activate` 已拨指针）⇒ **真机为回归证据、非本波改动的判别证据**；区分度正控见 W116 g5 |
| 3 | 交付锚两行制（E-115-A-03，S1，2 源） | ⚠️ 半收（W116 订正） | index ① 固定「代码树 = 主批 commit / 最终证据树 = 收尾批 commit」；但**第二行仍是散文**（「本收尾批提交 sha（按 HEAD 取）」），`2d686cc` 全树 0 命中、AWAITING ② 未核销 —— 外审 EXT-B P1-2 / EXT-C P2-5。W116 起改**链式承接**：每批 `prev_final_evidence_tree` 钉上一批收尾批具体 sha，并由判据 ⑪ 与契约㉒ 登记表机器对账（「交付锚」一词退役，新文档只用 BASE / 代码树 / 最终证据树） |
| 4 | 功能占比数字统一（E-115-A-04，S1，4 源） | ⚠️ 未闭环（W116 订正） | 原称「全树统一 32/106 = 30%（8 处订正）」——反证条件「仍有裸 31% 时失效」已触发：`docs/handoff-20261211-wave114.md` 两处仍写 33/106 = 31%，本波派单卡 #7 另写无来源的「40% 本波」、§四写「净 +5」。W116 已订正为 **32/106 = 30%（W114）/ 3/13 = 23%（W115）/ 累计 35/119 = 29%**，并把「四处数字相等」改为脚本对账（`scripts/number-reconcile.py`）；≥70% 累计口径**呈字面不代裁**（ⓓ 第 7 件） |
| 5 | M6「少写一行控制」堵口（E-115-B-01，S2） | ✅ | check ⑦ 控制白名单 ⊆ 纸内 PASS + ⑧ declared == CASES + 控制；删 VAC-G1b + 抬头 52→51 实测 rc=2（原 rc=0）；单测钉死 |
| 6 | M7「latest 回退旧纸」堵口（E-115-B-02，S2） | ✅ | `latest_selftest_paper` 目录号对齐：最大 `wN` 目录缺 `g6_selftest_wN.txt` ⇒ None（fail-closed）；批号跳跃同样判；单测钉死 |
| 7 | clear() 去重记忆状态卫生（E-115-B-03，S2） | ✅ | `AgentRunJournal.clear()` 一并重置 `lastStartedRunId`；`clearResetsAdjacentDedup` 变异必红；当前生产不可达但两份状态同生命周期 |
| 8 | backlog A1/E2 演进句订正（E-115-B-04，S2） | ✅ | 43495 → 43601（W114 +106）⇒ 43601/46000（余 2399）；本波再 +13 ⇒ 43614/46000（余 2386） |
| 9 | D3/D4 验收物降级（E-115-B-05，S2，2 源） | ✅ | W114 验收物 D3/D4 ✅ → ✅骨架；注记「capabilityMode 无生产消费者 / revision 无 run 终点对账——骨架已落，消费者另批」 |
| 10 | tree 行退役 + 锁件勘误（E-115-C-01/C-02，S3） | ✅ | 本波证据纸只带 `head` + `commit` 两可解析身份（tree 悬空 404 退役）；W114 七处勘误登记于派单卡 §八，锁件字节零改；真实纸放行单测补回 |
| 11 | MCP | ⛔vacuous | 用户明示不测 |

## 二、边界四栏（ⓐ/ⓑ/ⓒ/ⓓ）

| 栏 | 内容 | 本波状态 |
|---|---|---|
| ⓐ 永久边界 | 1M 满窗真压 / MCP vacuous / 46000 硬顶（第 3 次也是最后一次扩容，触顶只拆不拓）/ 本仓纯 API 不含端侧推理 | 维持 |
| ⓑ 已结案 | W115 契约㉒ 真 tip 补登、B8 残余收口、M6/M7 堵口、clear 卫生、数字统一、tree 退役 | 本波新增 |
| ⓒ 条件钩子 | 功能占比累计口径（W114 30% / 本波见 g9；≥70% 核算周期待字面）；D3 消费者 / D4 终点对账（骨架已落另批）；B7 端点方差；B10 真机毫秒窗口 | 维持 + 登记 |
| ⓓ 待字面 | 70% 累计核算周期/截止波/未达标补救、policy.yaml 格式、A5、CPM、会话列表 UI、隐私重写、锁件回改追认、tip 三选项终局、销账三件套、UI 大改具名波号 | **不代裁**（本波 70% 口径 S1 共识已呈，见派单卡 E-115-A-04） |

## 三、四态判定（关键项）

| 判据 | 四态 | 依据 |
|---|---|---|
| B8 严格 per-session（残余窗口） | ✅ | forSession 去副作用；测试 `forSessionDoesNotMoveTheActivePointer`；真机 rotate 正控 g5 |
| M6 删控制绕过 | ✅ 必红 | ⑦⑧ 断言 + `test_missing_control_entry_is_fault`（rc=2 实测）|
| M7 latest 回退旧纸 | ✅ fail-closed | 目录对齐 + `test_latest_paper_rejects_incomplete_new_wave_dir`（None 实测）|
| clear 去重记忆 | ✅ | `clearResetsAdjacentDedup` + 删重置必红 |
| 契约㉒ W114 真 tip | ✅ | 登记前 rc=1 → 登记后 rc=0（g0 三态实测）|
| 功能占比 ≥70% | ⚠️ 呈字面 | g9 本波严格口径见证据纸；累计口径不代裁 |
| D3 capabilityMode 能力面生效 | ⛔ 不适用（骨架） | 无生产消费者，另批 |
| D4 revision 租约核验 | ⛔ 不适用（记录面） | 无 run 终点对账，另批 |
| MCP 端到端 | ⛔vacuous | 用户明示不测 |
| B7 skill_create 模型侧 | ⚠️ | 端点方差如实登记，不写成通过 |
| B10 真机毫秒窗口 | ⚠️ | JVM 判据在，真机难稳定构造 |
| 锁件字节守恒 | ✅ | MANIFEST_w105–w114 零改（verify 复核） |

## 四、数字摘要（单源，来自证据件）

| 闸 | 值 | 证据件 |
|---|---|---|
| arch-guard | PASS 27/1/0/0；22 模块；G9 十面一致 caps锚=294e1578；**43614/46000（余 2386）** | `g1_archguard_w115.txt` |
| fulltest | tests=1112 failures=0 errors=0 skipped=0 | `g3_fulltest_w115.txt` |
| selftest | 52/52 PASS（独占） | `g6_selftest_w115.txt` |
| 编译 | BUILD SUCCESSFUL；APK 见 g4 | `g4_build_w115.txt` |
| w55 / w46 | rc=0 / 三路 0（scanned=1908；W116 订正） | `g2` / `g7` |
| 真机 | journal 见 g5；tmp 0；B7 ⚠️；deviceLogTail 2 行脱敏 | `g5_device_w115.txt` |
| selftest-paper | W115 纸零 FAULT（⑦⑧ + 目录对齐在链）；真实纸放行 | `g8_selftest_paper_w115.txt` |
| 功能占比 | g9 清点 | `g9_funcshare_w115.txt` |
| verify | 57 manifests / 721 rows / ok=720 / bad=0 / faults=0 / rc=0 | `verify_manifests_w115_final.txt` |
| 契约㉒ | 登记前 rc=1 / 登记后 rc=0 / 负控 rc=1 | `g0_ci_runs_w115.txt` |
