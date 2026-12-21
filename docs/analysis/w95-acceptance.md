# W95 验收物 — 结构专波：两模块下沉（`:core-agent-loop` / `:core-chat-state`）

> 基线 `main 6c51332`（W94 批J tip）。本件与 `docs/handoff-20261205-wave95.md`、`docs/06-deferred-ledger.md` W95 段构成收尾三处；**数字以三处相等为准，且以当波机器输出为锚**（契约⑯）。
> 判定四态：✅ 通过 / ⚠️ 部分 / ⛔ 不适用 / ⛔ vacuous（判据未行使）。

## 一、判决总表

| # | 项 | 判定 | 证据 / 限定 |
|---|---|---|---|
| 1 | `core-agent` 触顶 → 拆 `:core-agent-loop` | ✅ 通过 | `6495/6500` → `3592/6500`；新模块 `2912/3100`（19 文件，含 `loop/` 17 + 门面 2） |
| 2 | `feature-chat` 触顶 → 拆 `:core-chat-state` | ✅ 通过 | `3517/3520` → `2146/3520`；新模块 `1379/1500`（7 文件） |
| 3 | 7 处必改面一次过 | ✅ 通过 | `MODULES`/`LINE_CAPS`/`MAIN_PATHS`/`CJK_SCAN_PATHS`/`FORBIDDEN_EDGES`/selftest `preflight` + settings include + 两表 + **第 7 项扫描面**（G9 五方一致） |
| 4 | 第 7 项扫描面（件数守恒） | ✅ 通过 | G9：`include=20 == 数组=20 == 目录=20 == MAIN_PATHS=20 == 禁边表=20；CJK=19`；注入 `MAIN_PATHS` 缺项 ⇒ 必红 |
| 5 | 单向边 | ✅ 通过 | 两条新回环禁边注入 ⇒ G6 VIOLATION；还原 sha256 一致 |
| 6 | P1-2 `forcedCap` 量纲 | ✅ 通过 | 先减 system 份额；40k system + 24k 工具批仍收缩重发（既有用例扩断言） |
| 7 | `LINE_CAPS` / `TOTAL_LINE_CAP` 不动 | ✅ 通过 | 既有 18 条一字不动，仅新增 2 条；`TOTAL_LINE_CAP 42500` 不动；全仓 40779/42500 |
| 8 | `@Test` 对账 | ✅ 通过 | 998（全树严格行首实扫）/ `EXPECTED_TESTS '998'` / fulltest 998 三处一致 |
| 9 | 全量单测 | ✅ 通过 | 998/0/0/0；19 模块有结果 + 1 登记豁免（`:core-overlay`） |
| 10 | arch-guard | ✅ 通过 | `PASS ok=27 vacuous=1 violation=0 fault=0` |
| 11 | arch-guard selftest | ✅ 通过 | 35/35 PASS（286s；case 数不变，新增面用直接变异自证） |
| 12 | 收尾自检波次号 | ✅ 通过 | `check-row-annotations --latest` 自动取 W95；rc=0（2 ID / 段 + 派单卡载体） |
| 13 | ① W9-08 / W5-02 真机面改判 | ✅ 通过（文档层） | R4 句式：条件触发 + 永久不得写成通过；行内零注记；载体 = 台账段 + 派单卡 |
| 14 | ③ `--sync` / `sensitive_scan` 字面销案 | ✅ 通过（裁决层） | 不自动执行；归 ⓑ；状态列零动 |
| 15 | ④ ⓓ 9 件 | ✅ 通过 | 4/5/8 集拍「维持」；1/6/7/9 截止波 W97 + 到点值 |
| 16 | W9-08 真机 400 | ⚠️ 未行使 | device 侧零账行；**未触发 ≠ 通过**；代码面 8 条 JVM 已行使 |
| 17 | 真机单模型回声 | ✅ 通过 | `w95echo` 逐字（run `c69793f1…`，tools=0，activeMs=4299） |
| 18 | 真机状态层路径（手动/自动压缩） | ✅ 通过 | `manual_compress=noop reason=manual compress: nothing to drop` / `auto_compact=noop reason=below_trigger` |
| 19 | DET | ✅ 通过 | 两轮真 clean 同 sha `134bc4ab…` / 68,610,218 B；装机包拉回同值 |
| 20 | MCP | ⛔ vacuous | 本波不测；仅理论推演（`usesCleartextTraffic=false` 未解、0 server） |
| 21 | 1M 满窗真压 | ⛔ 不适用 | R4 永久边界 |
| 22 | 分享字节闭环 / 停止三证 | ⚠️ 本波未行使 | 沿用 W93/W92 证据，不冒充本波行使 |
| 23 | 交付锚双绿 | 见 §四 | 批A 的 Build 红在 `--check-runs`（W94 漏登记），四 job 绿；批B 补登记后追双绿 |

## 二、数字对账（三处一致）

| 指标 | W94 基线 | W95 终态 | 出处 |
|---|---|---|---|
| Kotlin `@Test` | 998 | **998**（零增删） | `build.yml EXPECTED_TESTS: '998'` + 全树严格行首实扫 |
| Python unittest | 72 | **72** | `g6_python_unittest_w95.txt`（Ran 72 / OK） |
| 全仓 main 行 | 40762 | **40779** / 42500 | `g2_arch_guard_w95.txt` G10 |
| core-agent | 6495（余 5） | **3592** / 6500（余 2908） | 同上 |
| core-agent-loop | — | **2912** / 3100（余 188） | 同上 |
| feature-chat | 3517（余 3） | **2146** / 3520（余 1374） | 同上 |
| core-chat-state | — | **1379** / 1500（余 121） | 同上 |
| 覆盖模块 | 17 + 1 豁免 | **19 + 1 登记豁免** | `g4_fulltest_w95.txt` |
| 台账 | 216 / 53 / 153 / 10 | **216 / 53 / 153 / 10** | awk 实跑 |
| 段数 | 69 | **70** | `grep -c '^### W[0-9]\+ 段'` |
| `W95-` 行 | — | **0** | grep |
| G20 / G12 | 154 / 183 | **154 / 183** | `g2_arch_guard_w95.txt` |
| verify-manifests | 36/524/523 | **37 / 535 / ok=534 / bad=0 / selfref=1 rc=0** | `verify_manifests_w95_final.txt`（终态，含 W95 MANIFEST 11 行） |
| check-anchors | 51/43/43/0/8 | **54/44/44/0/10** | `check_anchors_w95.txt`（终态重跑） |
| verify-all | 30/30 | **31/31 ok rc=0** | `register_late_anchor.py --verify-all`（W95 绿纸后到件登记后） |
| 端点门禁 | 1569/1354/0 | **scanned 1584 / legacy_exempt 1354 / unregistered 0 rc=0** | `g0_gate_default_w95.txt`（local 口径） |
| selftest | 35/35 | **35/35 PASS（286s）** | `g2b_arch_guard_selftest_w95.txt` |
| journal | 126/126 | **128/128 / 0 孤儿** | `journal_tail_w95.txt` |
| DET sha | 5d841bcd… | **134bc4ab…** / 68,610,218 B | `det_w95.txt` |

## 三、判据行使与必红

| 判据 | 形态 | 必红样本（已实跑） |
|---|---|---|
| G6 新回环边 | 注入 `implementation(project(":core-agent-loop"))` / `(":core-chat-state")` | 两条各自 VIOLATION，证据串命中；还原 sha256 一致（`mutation_w95.txt`） |
| G9 扫描面守恒 | 删除 `MAIN_PATHS` 中 `core-agent-loop/src/main` | VIOLATION「MAIN_PATHS 缺 …」；还原 sha256 一致 |
| P1-2 `forcedCap` | 40k system + 24k 工具批 | 旧式 no-op ⇒ 不重发 ⇒ 既有用例红；新式重发（998 内） |
| 收尾波次号 | `--latest` | 从台账最后一段取；W95 rc=0（W94 段仍如实红，不追改冻结件） |

## 四、推仓与 CI（公开 API 四字段）

| 批次 | head | Build | Secret scan |
|---|---|---|---|
| A：两模块下沉 + 判据脚本 | `66c71cb` | `47527458559` **failure**（Unit tests job 的 `--check-runs` 抓到 W94 批J tip run 未登记；Assemble / Arch guard / Lint / Secret 四 job success） | `47527458544` success |
| B+C：台账 / 交接 / 验收 / 派单卡 + 证据 | `6b89417` | `47529741004` **failure**（check-runs 把中间提交当历史 tip，假红；批D 修口径） | `47529741025` success |
| D：check-runs 口径修正 + run 回填（交付锚） | `7626469` | `47530302720` success（五 job 全 success） | `47530302695` success |

> 批A 的失败是真判据、真修复：W94 的 `47515697184`（批J tip）与 `47515463595`（批I）从未进过表内行，本波按 W94 审查 P2-2 补登记（批B），下一 push 应复绿。

## 五、边界与未做

- 真机只测一个免费端点；另一条 11 工具 run 达轮次上限 = 模型侧 agentic 行为（如实登记）。
- `W9-08` 真机 400 未构成、device 侧零账行；R4 永久边界。
- MCP ⛔vacuous；1M R4；4B / 第三方端点不测；分享字节闭环与停止三证未重复/未行使。
- `--sync` / `sensitive_scan` 字面销案但**未执行**（不新增工具链面）。
