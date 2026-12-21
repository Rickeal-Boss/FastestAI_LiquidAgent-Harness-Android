# W87 验收物 — 结构专波：C1 core-design→:core-design-liquid / C2 core-kernel→:core-log

> 基线 `main 0442e2a`（W86 tip）。代码+证据批 `7e35cad`。现役仓 `harness-v2`。
> 本件为外部审查团队的验收对照物；所有数字为机器实跑值，指路到 `文件` 或 `命令输出`。

## 一、交付清单（逐项三态：已交付 / 部分 / 未做）

| # | 项 | 状态 | 证据 |
|---|---|---|---|
| 1 | C1 core-design 拆 :core-design-liquid | 已交付 | `core-design-liquid/` 36 文件；`settings.gradle.kts` include；arch-guard G10 `core-design-liquid 4326/4400`、`core-design 8279/12600` |
| 2 | C2 core-kernel 拆 :core-log | 已交付 | `core-log/` 2 文件；arch-guard G10 `core-log 207/600`、`core-kernel 242/450` |
| 3 | 6 处必改面 | 已交付 | `MODULES`（18）、`LINE_CAPS`、`MAIN_PATHS`、`CJK_SCAN_PATHS`、`FORBIDDEN_EDGES`（18 模块）、selftest `preflight()`（18 模块） |
| 4 | settings include + 01-architecture 两张表 + AGENTS 表 | 已交付 | `settings.gradle.kts` 18 include；`docs/01-architecture.md` §二/§2.1；`AGENTS.md` §四 |
| 5 | 必红变异 M-C1（G9） | 已交付 | `evidence/raw/w87/mutation_c1_g9_red_w87.txt`：RED `include=18 / 数组=17`；还原 sha `af38cff5…` 逐字节一致 |
| 6 | 必红变异 M-C2（G6） | 已交付 | `evidence/raw/w87/mutation_c2_g6_red_w87.txt`：RED `core-log -> :core-agent`；还原与 index 一致 |
| 7 | 四闸门 | 已交付 | g0 三路 0；g2 PASS 27/1/0/0；g2b 31/31；g4 961/0/0/0 |
| 8 | DET（删包重建两次比 sha） | 已交付 | `det_build{1,2,3}_w87.txt`：两次同 sha `dc0071ca…`/68,558,522 B；装机包拉回同值（三件为构建日志，sha 行无独立证据件——W88 登记为已知缺口，见 W88 交接） |
| 9 | 真机双端点回归 | 已交付 | 端点 1/2 闭环（journal 107 对 0 孤儿；落盘逐字）；停止三证未行使（如实登记） |
| 10 | 台账 W87 段 + 四栏 handoff | 已交付 | `docs/06-deferred-ledger.md` W87 段；`docs/handoff-20261204-wave87.md` §九 |
| 11 | 证据 MANIFEST + 绿纸 | 已交付 | `MANIFEST_w87.txt` 12 行；绿纸 2669 B/sha `e7bf8d8f…`/blob `70330a75…` |
| 12 | 4B 模型移出矩阵 | 未做（本波） | W86 条件已触发；本波未测、矩阵维持，恢复条件=用户显式要求（呈用户，不代销账） |

## 二、关键数字对照（本机实跑）

| 量 | 值 | 命令 |
|---|---|---|
| 全仓 main | 40257/42500 | `bash scripts/arch-guard.sh` |
| core-design | 8279/12600 | 同上 |
| core-design-liquid | 4326/4400 | 同上 |
| core-kernel | 242/450 | 同上 |
| core-log | 207/600 | 同上 |
| G9 | include=18 == 数组=18 == 目录=18 | 同上 |
| G6 | 18 模块禁止边零命中 | 同上 |
| @Test | 961（零增删） | `grep -rE '^\s*@Test\b'` |
| fulltest | 961/0/0/0 | `bash scripts/fulltest.sh` |
| selftest | 31/31 | `bash scripts/arch-guard-selftest.sh` |
| DET | `dc0071ca…`/68,558,522 B ×2 | 删包重建 |
| journal | 214 行/107 对/0 孤儿 | `journal_tail_w87.txt` |
| verify-manifests | 29/452/451/0/1 rc=0 | `g5` 绿纸 `verify_manifests_w87_final.txt` |
| check-anchors | 40/32/32/0/8 | `check_anchors_w87.txt` |
| 台账 | 216/53/153/10、段 62 | awk 实跑 |

## 三、拆分开销记账（单独，非功能增量）

- `LayerRecorder.kt` `recordLayer` internal→public（跨模块调用必需，铁律「跨模块复用必须抽 public」）+ KDoc 5 行 = **+5 行**。
- 全仓 40252→40257；`TOTAL_LINE_CAP 42500` 不动；新模块预算 600/4400 与 400/600 由拆出实占行 + 真实余量给出。
- 测试迁移 2 文件（LensCanvasGuardTest / DragGesturePredicatesTest）+ Python 测试路径订正（test_shader_safe_normalize.py），零 @Test 增删。

## 四、边界（如实登记）

- 停止三证未行使（端点响应过快，操作时序，非 app 缺陷）。
- G7 扫描面未扩至 core-design-liquid（零业务 import 实测 rc=1；扩面属新增判据，M3 冻结净 0）。
- DET 首编（增量残留）`ace75560…` 不作锚。
- MCP ⛔vacuous；1M R4 永久边界；4B 未测（条件已触发）。
- 截图/整段 logcat/凭据/端点标识零回灌；本件不含会话历史与前瞻指令。
- W87 后到件 check_anchors_w87.txt 无锚点登记（W88 契约⑬脚本化补登）。