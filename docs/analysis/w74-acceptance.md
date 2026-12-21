# W74 验收物 — 复核链两条 P1 断根 / 授权链 7 条事实登记

## 步 1 · 分歧裁决（对应 `docs/w74-dispatch.md` 6 组）

| # | 分歧 | 裁决 | 依据 | 落地 |
|---|---|---|---|---|
| 1 | 三份外审对 W73 总体判定 | 代码无 P0/P1 成立；工具链两条 P1 采报告② | 报告②两条 P1 均本仓复现；报告①/③的 222/222 是「可解析行」 | 本验收物步 2 |
| 2 | P1-1 verify 输出入自身清单，入仓纸 rc=1 | **成立；断自指，保留历史红纸，另落终态绿纸** | 末行 rc=1、BAD `e3b0c442…/0`；MANIFEST 自指 `ae0ea41d…/1089` | 工具 `selfref` 显式计数；W74 清单不列入输出 |
| 3 | P1-2 w70 只解析 3/15 | **成立；`\s+` + 旧表格全解析 + 四类 rc=2** | 12 行 4 空格对齐不匹配 `\s{2}`；工具只判「零可解析行」 | w70 15/15、w59 21/21；合成故障用例 11 条 |
| 4 | 增量算式 / g2 时点 / g3 无 head / 必红缺件 / 参数 NaN | **逐条落地，不做纯文档认错** | 实算式净 +1；g2 入仓值 11:46:43Z；g3 无头行；工具无定向变异；参数 NaN 未采样 | 见步 3 / 步 4 |
| 5 | 用户 7 条字面 | **逐条执行，不扩张** | 受控新增态不追认；W16-03/W24-01 维持 OPEN；F6 归 W9-01；两版裁决不定版；1M/MCP 永久边界；7 行仅追认 | 台账 10 行行内注记 + W24-01 触发改写 |
| 6 | MCP / 1M / doze | **维持边界** | 用户指令 MCP 仅理论；R4 永久不得写通过；doze 路径 (b) 关账 | 探针 §7 标 vacuous |

## 步 2 · P1 复现与断根（可复核）

| 项 | 修复前 | 修复后 |
|---|---|---|
| w70 解析 | `rows=3 OK 3/3 rc=0`（12 行静默漏扫） | `rows=15 verified=15 rc=0` |
| w59 旧表格 | 21 行可解析（正控在） | `rows=21 verified=21 rc=0` |
| w73 自指 | 入仓纸末行 `rc=1`、BAD `actual=e3b0c442…/0` | `rows=18 verified=17 selfref=1 rc=0`，自指显式计数 |
| 全仓 | 15 份 / 222 行「可解析」口径 | 15 份 / **234 行 / 233 可校验 / 1 自指** / 0 BAD / 0 FAULT / rc=0 |
| W74 输出 | — | 不列入 `MANIFEST_w74`；**W75 订正**：原写「按 git blob sha 在交接登记」但四份文档零命中该值（报告① P1，W75 本仓实跑复现），现登记 git blob `sha256=f1f5940afeaee197d4bf63fc0f413e7173a6f4348cb38e928ba5f2e28a156f4b` / **1328 B**；对照命令 `git show HEAD:evidence/raw/w74/verify_manifests_w74_final.txt \| sha256sum`。原件措辞见 git 历史 `cb789653`（受控回改四准入：根因可复算 / 判定与计数逐行不变 / 同提交订正 / 历史指路） |

## 步 3 · 行为用例与必红（11 条 + 3 变异）

`scripts/tests/test_verify_manifests.py`（Python unittest，不计入 Kotlin `EXPECTED_TESTS`）：

- 正控：真实 w70 15 行、真实 w59 21 行、真实 w73 selfref=1。
- 合成故障：2/4 空格均可解析、旧表格全解析、件数声明不符、64 位十六进制残行、路径逃逸、重复路径、自指不隐藏、哈希失配。
- 三条独立变异（`evidence/raw/w74/mutation_verify_manifests_w74.txt`）：

| 变异 | 结果 |
|---|---|
| m1 `NEW_ROW` 回退 `\s{2}` | rc=1，2 条用例红；还原 sha256 一致 |
| m2 删件数声明守卫 | rc=1，1 条用例红；还原一致 |
| m3 隐藏 selfref | rc=1，2 条用例红；还原一致 |

## 步 4 · 代码 / 工具 / 计数

- `scripts/verify-manifests.py`：解析 `\s+`、旧表格、件数守卫、残行 / 重复 / 逃逸 rc=2、selfref 显式计数。
- `scripts/arch-guard-selftest.sh`：输出头补 `head=<sha> at=<UTC>`（副本树 `<non-git-tree>`）。
- `core-design/.../LensCanvasGuardTest.kt`：补 `refractionHeight=NaN` / `refractionAmount=NaN` 两断言，**同一 @Test**。
- `.github/workflows/build.yml`：既有 `unit-tests` step 接入 Python 复核；`EXPECTED_TESTS` 维持 **929**；不加 job / G 编号；算式改 `929 = 928 + 1`。
- `AGENTS.md`：取证瑕疵类受控回改四条准入。

## 步 5 · 四闸门 + DET

| 闸 | 结果 | 证据 |
|---|---|---|
| 0 `3b-ext` 三路 | tracked=0 / untracked=0 / ignored=0，rc=0 | `g0_secret_gate.txt` |
| 1 DET | DET-1 删 APK 双编同 hash `b5e4ee246cbcea4fd9f05245a585c657431854fbfb3df04a6ef7107b3e25b39b` / 68,525,278 B；DET-2 设备侧 base.apk 同 hash / 同字节 | `g1_assemble_deterministic.txt` |
| 2 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；39752/42500、G12 199、G20 148；head=`acd5163` at=2026-11-30T16:25:42Z | `g2_arch_guard_w74.txt` |
| 3 selftest | **31/31 PASS**，330s；head=`acd5163` at=2026-11-30T13:56:54Z；0 NUL | `g3_selftest_w74.txt` |
| 4 fulltest | **929 / 0 / 0 / 0**（head=`acd5163`；15 模块有测试结果，缺 `core-overlay` 因其无测试源集；settings 16 的 warning 为既定口径） | `g4_fulltest_w74.txt` |

## 步 6 · 真机（Android 13，有线 adb）

| 格 | 形态 | 判定 | 证据 |
|---|---|---|---|
| D1 | 装机字节一致 | ✅ | `device_probe_w74.txt` §1：base.apk = `b5e4ee246cbcea4fd9f05245a585c657431854fbfb3df04a6ef7107b3e25b39b` / 68,525,278 B |
| D2 | 回声 W74PONG / W74TAIL | ✅ | UI dump 逐字，usage 1.8k/64 与 1.9k/54 |
| D3 | journal 两对 started/settled | ✅ | `journal_pair_w74.txt`：571e8499… / dd5ef059…，frozenMs=0 |
| D4 | 抽屉开 / 关 | ✅ | UI dump 开见「本地工作区」，关后 0 命中；脱敏图 |
| D5 | 深色思考面板数值判据 | ✅ 未复现 | P50=36 / C=105 ⇒ PASS rc=0；浅色底栏 P50=233 / C=92 ⇒ PASS rc=0 |
| D6 | MCP / 1M / doze | ⛔vacuous | 用户指令与 R4 / 路径 (b) 边界 |
| D7 | 脱敏机械复核 | ✅ | 三张 masked 图带外 `outside_diff=0`，带内底色 221050/221400 |

## 步 7 · 机械复核（收尾契约步骤④）

`python scripts/verify-manifests.py` 终态：**16 份清单 / 250 行 / 249 可校验 / 1 自指（W73 历史件）/ 0 BAD / 0 FAULT / rc=0**；w74 清单自身 `rows=16 verified=16 selfref=0`。输出 `evidence/raw/w74/verify_manifests_w74_final.txt`，**W74 清单自身不列 verify 输出**。

## 步 8 · 收尾计数

- 交付判据 = 含代码终态 `acd51633c71c654bf74ee03abeab254b25226078` 的那组双 run（**Secret scan `46460371217` success / Build `46460371369` success，`head_sha=acd51633c71c`，公开 API 四字段实取**），不宣称某个提交是 tip；证据与文档批按 W29 只声明存在。
- 台账 216 行 / 52 CLOSED / 154 OPEN / 10 CARRIED 不变；段数 48→49；零 W74 行；10 行行内注记（W16-03 / W24-01 / W9-01 / 7 行追认）。
- 测试 929 不变；全仓 39752/42500；`LINE_CAPS` / `TOTAL_LINE_CAP` / `VACUOUS_BASELINE` / 模块数 16 未动。
