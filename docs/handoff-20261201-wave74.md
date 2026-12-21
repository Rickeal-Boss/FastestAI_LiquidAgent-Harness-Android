# W74 交接 — 复核链两条 P1 断根 / 授权链 7 条事实登记

## 一、本波做了什么（一段话）

按用户「继续按前面的裁决计划执行、深度裁决分歧及方向、先本地 UI/功能 + 真机测试再推仓 CI、不得零改动循环」推进。三份外审中，报告②指出的两条 P1 经本仓逐条复现成立：① W73 入仓的 `verify_manifests_w73.txt` 末行是 `rc=1`，工具输出被列入自身清单造成自指；② 工具对 w70 清单只解析 3/15 行（12 行 4 空格对齐被 `\s{2}` 静默漏扫），却仍判全绿。报告①/③的「222/222」按可解析行口径成立，但物理覆盖是 14 份 216 行 / 15 份 234 行。W74 不再加一层口头判据：解析器改 `\s+`、旧表格全解析、件数声明/残行/重复路径/路径逃逸四类 `rc=2`、自身输出显式 `selfref` 计数且 W74 清单不再列入；新增 11 条 Python 行为用例与 3 条独立必红变异，接入既有 CI `unit-tests` step（不加 job / G 编号，`EXPECTED_TESTS` 维持 929）。同时逐条落地 P2（算式、g2 时点、g3 头行、参数 NaN 采样、取证瑕疵受控回改准入）。用户 7 条新裁决全部执行：受控新增态转事实登记、W16-03/W24-01 维持 OPEN（W24-01 触发信号改写）、F6 归 W9-01、两版裁决不定版、1M/MCP 永久边界、前波 7 行仅行内追认。真机两轮唯一回声、journal 两对配对、抽屉开合、深浅两态数值判据全通过；四闸门全绿、双 run 全绿。

## 二、外审分歧裁决（6 组，逐条给值）

完整表见 `docs/w74-dispatch.md` 与 `docs/analysis/w74-acceptance.md` 步 1。要点：

1. **总体**：W73 代码与测试无 P0/P1 成立；工具链两条 P1 采报告②。报告①/③的 222/222 是「工具可解析行」，不是物理全覆盖。
2. **P1-1 自指**：入仓纸末行 `rc=1`、BAD `actual=e3b0c442…/0`；`MANIFEST_w73` 自指 `ae0ea41d…/1089`。处置 = 不伪造历史、不改 W73 红纸；工具永不校验自身输出但显式计 `selfref`，W74 清单不列入，另落终态绿纸。
3. **P1-2 漏扫**：`NEW_ROW` 改 `\s+`；w70 3/15 → 15/15，w59 21/21；件数声明不符、64 位十六进制残行、重复路径、路径逃逸一律 `rc=2`，不允许静默跳过。
4. **P2**：算式改 `929 = 928 + 1`；W73 验收物 g2 时点改 `11:46:43Z`；selftest 输出头补 `head/UTC`；工具三条定向变异；`lensApplyPlan` 补参数 NaN 采样（同一 @Test）；`AGENTS.md` 写入受控回改四条准入。
5. **用户 7 条**：受控新增态时点链 `904→905（W64）→911（W69）→928（W70）→929（W73）`，5 次均同提交对账 + 归因 + 四闸门，不写成追认；W16-03 维持 OPEN；W24-01 维持 OPEN 且触发信号改为「余项四件落地 + 真机深浅两态判据级未复现 + shader 路径设备侧证据」；F6 归 W9-01；两版裁决定版不定、只写「关闭于裁决层，不动台账状态列」；1M/MCP 永久边界句；前波 7 行仅行内追认。
6. **MCP / 1M / doze**：MCP 仅理论推演 ⛔vacuous；1M 满窗真压 R4 永久不得写成通过；doze 强杀路径 (b) 关账、监测 posture。

## 三、代码 / 工具 / 测试

- `scripts/verify-manifests.py`：新格式任意空白、旧表格全字段、件数声明、残行/重复/逃逸 `rc=2`、`selfref` 显式计数。全仓实跑 **16 份清单 / 250 行 / 249 可校验 / 1 自指（W73 历史件）/ 0 BAD / 0 FAULT / rc=0**。
- `scripts/tests/test_verify_manifests.py`：11 条行为用例；真实 w70 15 行、w59 21 行、w73 selfref=1 三个正控 + 8 条合成故障。Python unittest 不计入 Kotlin `EXPECTED_TESTS`。
- `scripts/arch-guard-selftest.sh`：输出头补 `head = <sha> at = <UTC>`；副本树无 `.git` 仍标 `<non-git-tree>`。
- `core-design/.../LensCanvasGuardTest.kt`：在既有参数守卫用例内补 `refractionHeight=NaN` / `refractionAmount=NaN` 两断言，**同一 @Test，929 不变**。
- `.github/workflows/build.yml`：既有 `unit-tests` step 接入 Python 复核；不加 job / G 编号；算式改 `929 = 928 + 1`；`EXPECTED_TESTS` 维持 929。
- `AGENTS.md`：取证瑕疵类受控回改四条准入（可复算根因 / 判定与计数逐行不变 / 同提交订正记录 + 原件 git 历史 / 清单同步并跑复核）。
- 三条必红：`\s{2}` 回退、删件数守卫、隐藏 selfref，逐条 `rc=1`，还原 sha256 `aa19a67f…` 一致。

## 四、账本与守恒

- 测试 **929** 不变（W74 零 Kotlin @Test 增删；Python 11 条不计入）；全仓 **39752**/42500；`core-design` 12583/12600、G12 199、G20 148；`LINE_CAPS` / `TOTAL_LINE_CAP` / `VACUOUS_BASELINE` / 模块数 16 未动。
- 台账 **216 / 52 CLOSED / 154 OPEN / 10 CARRIED** 不变，段数 48→**49**，零 W74 行。
- 10 行行内注记：`W24-01`（触发信号改写、维持 OPEN）、`W16-03`（维持 OPEN）、`W9-01`（F6 归属、不销账）、前波 7 行（仅追认、不改状态列）。
- 两版《我的裁决》不重裁：W62「交集执行 / 定版不阻塞」结案维持，只写「关闭于裁决层，不动台账状态列」。
- 1M / MCP 永久边界：1M = 条件触发 + 满窗真压永久不得写成通过；MCP 明文 = G15b 维持否决、0 server 记 vacuous、不推断「不可用」。

## 五、改动面

- 新增：`docs/w74-dispatch.md`、`docs/analysis/w74-acceptance.md`、`docs/handoff-20261201-wave74.md`、`scripts/tests/test_verify_manifests.py`、`evidence/raw/w74/`（16 件清单 + 终态复核绿纸）。
- 修改：`scripts/verify-manifests.py`、`scripts/arch-guard-selftest.sh`、`core-design/.../LensCanvasGuardTest.kt`、`.github/workflows/build.yml`、`AGENTS.md`、`docs/06-deferred-ledger.md`（W74 段 + 10 行注记）、`docs/analysis/w73-acceptance.md`（g2 时点 + 222 口径注记）、`docs/handoff-20261130-wave73.md`（算式 + 222 口径注记）。
- 代码提交与证据批分离：`acd5163` = 唯一代码提交；证据与文档为后续提交。复核者按 `git diff acd5163 <证据提交> -- '*.kt' '*.kts' 'scripts/verify-manifests.py'` 应只见零生产代码改动（仅文档 / 证据 / 清单）。

## 六、四闸门 + DET + 真机

| 闸 | 结果 |
|---|---|
| 0 3b-ext 三路 | tracked=0 / untracked=0 / ignored=0，rc=0（`g0_secret_gate.txt`） |
| 1 出包 DET | DET-1 删 APK 双编同 hash `b5e4ee246cbcea4fd9f05245a585c657431854fbfb3df04a6ef7107b3e25b39b` / 68,525,278 B；DET-2 设备侧 base.apk 同 hash / 同字节（`g1_assemble_deterministic.txt`） |
| 2 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；39752/42500、G12 199、G20 148；head=`acd5163` at=2026-11-30T16:25:42Z（`g2_arch_guard_w74.txt`） |
| 3 selftest | **31/31 PASS**，330s；head=`acd5163` at=2026-11-30T13:56:54Z；0 NUL（`g3_selftest_w74.txt`） |
| 4 fulltest | **929 / 0 / 0 / 0**；head=`acd5163` at=2026-11-30T13:53:18Z；15 模块有结果（`core-overlay` 无测试源集），settings 16 warning 为既定口径（`g4_fulltest_w74.txt`） |

真机（Android 13，有线 adb，唤醒三步法）：装机字节一致 → 两轮唯一回声 `W74PONG`（1.8k in / 64 out）/ `W74TAIL`（1.9k in / 54 out）→ journal 两对 started/settled（571e8499… / dd5ef059…，frozenMs=0）→ 抽屉开/关双通 → 深色思考面板 P50=36 / C=105 ⇒ PASS、浅色底栏 P50=233 / C=92 ⇒ PASS → 三张脱敏图带外 `outside_diff=0`。MCP / 1M 满窗 / doze 强杀 ⛔vacuous。未打码原图移出仓、不入仓；端点标识一律「端点 A」/「当前端点」。

## 七、CI（公开 API 四字段）

交付判据 = 含代码终态 `acd51633c71c654bf74ee03abeab254b25226078` 的那组双 run（**Secret scan `46460371217` success / Build `46460371369` success（`head_sha` = `acd51633c71c`，公开 API 四字段实取）**）。证据+文档批按 W29 只声明存在、不逐号累计、不作交付锚；不宣称某个提交是 tip。

## 八、明确未做 / 边界

- 未做：MCP 端到端、1M 满窗真压、doze 强杀、W24-01 余项四件、前台服务路径 (b)、`finishReason` 接诊断卡。
- 不写成通过：MCP ⛔vacuous（仅理论推演）、1M R4 永久不得写通过、doze 路径 (b) 关账；「未触发」≠「已验证」。
- 不销账：W16-03 / W24-01 / W9-01 及前波 7 行均只做行内注记；销账权仍在用户。
- 隐私：外审原文不整件入档；不入仓会话历史 / 凭据 / 端点标识 / 设备型号序列号 / SSID / 本机路径 / 私人图片 / 整段 logcat。

## 九、收尾契约（一次性终止）

交付判据 = 含代码终态 `acd51633c71c654bf74ee03abeab254b25226078` 的那组双 run（**Secret `46460371217` / Build `46460371369`，双 success，`head_sha=acd51633c71c`**）。三处同值（本节 / 验收物步 8 / W74 段）。**收尾步骤**：① `bash scripts/check-row-annotations.sh 74` rc=0；② 状态列 awk 实跑 216/52/154/10；③ 九类脱敏 tracked + untracked 复扫与 3b-ext 三路 0；④ `python scripts/verify-manifests.py` **16 份 / 250 行 / 249 可校验 / 1 自指 / 0 BAD / 0 FAULT / rc=0**，终态绿纸 `evidence/raw/w74/verify_manifests_w74_final.txt`（不列入自身清单，按 git blob 复核）。**W75 订正（报告① P1，锚点补登）**：git blob `sha256=f1f5940afeaee197d4bf63fc0f413e7173a6f4348cb38e928ba5f2e28a156f4b` / **1328 B**，对照命令 `git show HEAD:evidence/raw/w74/verify_manifests_w74_final.txt | sha256sum`（LF 归一口径，非工作树 CRLF 的 `be050347…`/1346 B）；W74 原句「按 git blob 复核」缺声明值，见 git 历史 `cb789653`。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：
1. 本交接
2. `docs/analysis/w74-acceptance.md`
3. `docs/w74-dispatch.md`
4. `docs/06-deferred-ledger.md` 的 W74 段 + 10 行注记
5. `evidence/raw/w74/` 全部 16 件（MANIFEST_w74 + 四闸门 + DET + 3 张脱敏图 + 探针 / journal / 日志尾 / 数值判据 / 脱敏复核 / 3 条变异 / Python 用例）
6. `evidence/raw/w74/verify_manifests_w74_final.txt`（终态绿纸；不列入自身清单，按 git blob 复核；**W75 补登锚点** = `f1f5940afeaee197d4bf63fc0f413e7173a6f4348cb38e928ba5f2e28a156f4b` / 1328 B，对照命令 `git show HEAD:evidence/raw/w74/verify_manifests_w74_final.txt | sha256sum`）
7. W73 两处订正（g2 时点 / 算式与 222 口径注记）；上一波制品在册，不重复附

**制品（不含）——硬边界**：会话历史 / 凭据 / 端点标识（型号名、URL、provider 名）/ 设备型号序列号 / SSID / 本机路径 / 私人图片 / 整段 logcat / 「建议下一链做什么」类前瞻指令。

**边界声明**：
- W73 入仓 verify 纸 `rc=1` 是自指循环的中间态，不是造假；W74 保留该历史件，另落终态绿纸。
- 222/204 是「可解析行」口径，不是物理全覆盖；物理口径为 234/216 行，W74 起不再写 222 全覆盖。
- W73 g3 无 head 行是取证纸缺口，W74 起 selftest 输出头自带 head/UTC；W73 历史件不回改。
- `lensApplyPlan` 行为级仍钉生产单点决策语义；JVM 平台门读 SDK_INT，不写「JVM 已复现 shader 路径」。
- 真机未复现缺陷 ≠ 销账；W24-01 条件虽齐，本轮按用户裁决维持 OPEN。
