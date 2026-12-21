# W116 验收物 — 成批口径与判据收口波（五份 W115 回执聚合 + 数字对账机器化 + 证据来源绑定第五层）

> 交付口径：本件 + `docs/w116-dispatch.md` + `docs/handoff-20261211-wave116.md` + `evidence/raw/w116/index.md` = **四处数字相等**，并且自本波起**不再靠人复算**：`scripts/number-reconcile.py` 从证据纸实取值集合、逐格比对交付件（CI `unit-tests` job 末位执行）。数字：arch-guard PASS ok=27 vacuous=1 violation=0 fault=0、行位 **43614/46000（余 2386）**、fulltest **1112/0/0/0** = EXPECTED_TESTS '1112'、selftest **52/52 PASS**、verify 见 `verify_manifests_w116_final.txt`、scanned=1928、累计 35/119 = 29% ⚠️、journal 见 g5。

## 一、交付摘要

| # | 项 | 状态 | 说明 |
|---|---|---|---|
| 1 | 契约㉒ W115 收尾批 tip 双 run 首笔补登（E-116-01，S1，4 源） | ✅ | `48791357815`（Build，五 job 全 success）/ `48791357728`（Secret scan）@ `2d686cc` 补入 w105/w111 §五；公开 API 实取 completed/success/push@`2d686cc005`，`created` 2026-12-11T13:22:21Z / 13:22:20Z |
| 2 | 最终证据树从「浮动 HEAD」改为链式承接（E-116-04，S1，3 源） | ✅ | index ① 四机器字段：`base` / `code_tree` / `final_evidence_tree` / `prev_final_evidence_tree`；`prev` = W115 终态 `2d686cc005af47a6f937ade1015f51f875104d04`（具体 sha），并由判据 ⑪ 与 w105 §五 表格 head 列机器对账；「交付锚」一词自本波从新文档退役 |
| 3 | 证据纸 ↔ 代码树绑定（E-116-05，S1，判据 ⑩） | ✅ | 纸必须带 `wave = w<N>` 且与目录号一致；纸 `head` == index `base`；纸 `commit` 存在 ⟺ index `code_tree` 具体，两者相等。外审 M10（W114 真纸复制成 w116 纸）实测必红 |
| 4 | CASES 独立锚（E-116-07，S2，判据 ⑨） | ✅ | `EXPECTED_SELFTEST_CASES = 48` / `EXPECTED_SELFTEST_TOTAL = 52` 两个代码侧常量，与 CASES 数组、纸内 PASS 行三处对账；外审 M8（同步删一条 + 改抬头）实测必红 |
| 5 | latest ↔ MANIFEST 对齐（E-116-08，S2，判据 ⑫） | ✅ | 被选中波目录必须同时有 `MANIFEST_w<N>.txt`，否则 fail-closed 返回 None；外审 M9（假目录放合规复制纸）实测必红 |
| 6 | 数字对账机器化（E-116-06，S1，2 源） | ✅ | 新脚本 `scripts/number-reconcile.py` + `evidence/raw/w116/numbers.json`（5 个指标）+ CI 末位接线（零新增 job）；对 W115 拷贝树跑负控必 RED，本波树 GREEN |
| 7 | `scanned` 三值统一（E-116-02，S1，5 源） | ✅ | 交付件 1910 → **1908**（W115 权威值以 g7 纸为准）；台账 1899 → 1908 订正句；W115 index 为锁件，其内历史值不回改（勘误登记）。本波自身实值见 g7 |
| 8 | 功能占比两值统一（E-116-03，S1，4 源） | ✅ | 派单卡「40% 本波」→ **3/13 = 23%**；「净 +5」→ **净 +13（功能 +3 / 注释 +10）**；W114 交接两处 33/106 = 31% → **32/106 = 30%**；累计 **35/119 = 29%** ⚠️ 如实 |
| 9 | g0 纸按 W109 流程（E-116-09，S2） | ✅ | 本波 g0 纸不保留假 id 字面（负控在仓外临时副本执行），「按本纸复跑」可得 rc=0 |
| 10 | 证据纸身份字段全带（E-116-10，S2） | ✅ | 本波 g0–g10 全部带 `wave` + `head` + `dirty` 三行；`commit` 由收尾批回填（自指悖论） |
| 11 | B8 证据射程订正 + 区分度正控（E-116-11，S3） | ✅ | W115 验收物 #2 降为「JVM 判别性 ✅ / 真机回归非判别」；本波真机做**区分度正控**（新会话建可区分条目再 rotate）；g4/g5 补 APK sha256 |
| 12 | 锁件内历史偏差登记（E-116-12，S3） | ✅ | 9 条勘误一行登记（见派单卡 §八，第 9 条 = APK sha256），锁件字节零改 |
| 13 | MCP | ⛔vacuous | 用户明示不测 |

## 二、边界四栏（ⓐ/ⓑ/ⓒ/ⓓ）+ 常驻八件

| 栏 | 内容 | 本波状态 |
|---|---|---|
| ⓐ 永久边界 | 1M 满窗真压 / MCP vacuous / 46000 硬顶（第 3 次也是最后一次扩容，触顶只拆不拓）/ 本仓纯 API 不含端侧推理 | 维持 |
| ⓑ 已结案 | 契约㉒ W115 收尾批补登、判据 ⑨⑩⑪⑫、数字对账机器化、`scanned` / 功能占比口径统一、B8 射程订正、锁件勘误登记 | 本波新增 |
| ⓒ 条件钩子 | `number-reconcile --strict-source`（源集合唯一，W117 待办：先造两正控再开）；D3 消费者 / D4 终点对账（骨架已落另批）；B7 端点方差；B10 真机毫秒窗口；`--verify-all` 前置遮蔽 run 差集（既有结构，已登记余量） | 维持 + 登记 |
| ⓓ 待字面 | ≥70% 累计核算周期/截止波/未达标补救（累计 29% ⚠️）、policy.yaml 格式、A5、CPM、会话列表 UI、隐私重写、锁件回改追认、tip 三选项终局、销账三件套、UI 大改具名波号 | **不代裁** |

**常驻八件**与派单卡 §〇 表逐项一致（权威面四处：派单卡 §〇 = 本件 §二 = 交接 §五 = 台账 W116 段）。

## 三、四态判定（关键项）

| 判据 | 四态 | 依据 |
|---|---|---|
| 契约㉒ 补登记 | ✅ | W115 收尾批双 run 2 行入表；W116 主批 `19bf7b0` 双 run `48807559801`（Build 五 job 全 success、首推即绿）/ `48807559852`（Secret）同波补录 2 行；`--check-runs` 正控 rc=0 / 负控 rc=1 见 g0 |
| 判据 ⑨ CASES 独立锚 | ✅ 必红 | M8 变异：CASES 与纸同步删一条 ⇒ `len(cases)=47 != 48` 必红（单测 + 实跑） |
| 判据 ⑩ 纸↔树绑定 | ✅ 必红 | M10 变异：W114 真纸复制成 `w116/g6_selftest_w116.txt` ⇒ 缺 `wave` 自指 + 缺 index 机器字段双红（单测 + 临时树实跑） |
| 判据 ⑪ 三术语承接链 | ✅ 必红 | `prev` 改一位 / 只在说明文字出现 / 用 run id 前缀 ⇒ 必红（三条单测） |
| 判据 ⑫ latest↔MANIFEST | ✅ fail-closed | 假目录无 MANIFEST ⇒ None（单测 + M9 复现） |
| 数字对账脚本 | ✅ 非恒真 | 对 W115 拷贝树负控 RED（scanned 1908 vs 1910、功能占比 23 vs 40）；本波树 GREEN |
| 功能占比 ≥70% | ⚠️ 呈字面 | 本波零 Kotlin（0/0 不适用）；累计 35/119 = 29% ⚠️ |
| D3 / D4 | ⛔ 不适用（骨架） | 无生产消费者 / 无 run 终点对账，另批 |
| MCP 端到端 | ⛔vacuous | 用户明示不测 |

## 四、数字摘要（单源，来自证据件）

| 闸 | 值 | 证据件 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；22 模块；G9 十面一致 caps锚=294e1578；**43614/46000（余 2386）** | `g1_archguard_w116.txt` |
| fulltest | tests=1112 failures=0 errors=0 skipped=0 | `g3_fulltest_w116.txt` |
| selftest | 52/52 PASS（独占） | `g6_selftest_w116.txt` |
| 编译 | BUILD SUCCESSFUL；APK sha256 见 g4 | `g4_build_w116.txt` |
| w55 / w46 | rc=0 / 三路 0（scanned=1928） | `g2` / `g7` |
| 真机 | 区分度正控 + journal + tmp 0；deviceLogTail 脱敏 2 行 | `g5_device_w116.txt` |
| selftest-paper | W116 纸零 FAULT（⑨⑩⑪⑫ 在链） | `g8_selftest_paper_w116.txt` |
| 数字对账 | 5 指标 0 mismatch；W115 负控 RED | `g10_number_reconcile_w116.txt` |
| 功能占比 | 本波 0/0（零 Kotlin，不适用）；累计 35/119 = 29% ⚠️ | `g9_funcshare_w116.txt` |
| verify | 见 `verify_manifests_w116_final.txt` | 同左 |
| 契约㉒ | W115 收尾批 2 行 + W116 主批 2 行（`48807559801`/`48807559852`）；正控 rc=0 / 负控 rc=1 | `g0_ci_runs_w116.txt` |

## 五、守恒与边界

- 22 模块；零新增 G 编号 / CI job / Gradle 模块 / 挂账号；台账状态列零动（216/53/153/10）；段 90 → 91；零销账。
- `LINE_CAPS` 22 条与 caps 锚 `294e1578` 一字未动；`TOTAL_LINE_CAP=46000` 未动；本波零 Kotlin ⇒ 全仓 43614 不变。
- `MANIFEST_w105–w115` 锁件逐字节未改（`git diff` 核验）；本波证据只入 `evidence/raw/w116/`。
- 隐私：不截图；deviceLogTail 过脱敏门；整段 logcat 未回灌；端点 / 型号 / serial / 凭据 / 本机路径不复述。
