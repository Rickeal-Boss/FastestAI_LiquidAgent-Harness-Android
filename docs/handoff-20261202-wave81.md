# W81 交接 — 证据锚点身份 / 门禁 selftest 真修 / P2 清扫 / 多模型池真机

> 基线 `main 1b64169`（W80 制品清单 tip）。代码提交 `652b860`、证据批 `0671896`。**推仓与 CI 状态见 §七**（首次 PAT 401 阻塞 → 换第二枚后同批提交推送成功，双 run success）。现役仓 `harness-v2`。

## 一、本波做了什么（一段话）

按用户「读记忆 + 上五波 handoff + OPEN 行、深度裁决分歧、先本地与真机再推仓 CI、不要零改动循环」推进。三份外审（R1 简报 / R2 深审 / R3 跨度审查）22 项分歧逐条裁决（`docs/w81-dispatch.md` §二），用户给的两项裁决直接执行：`W24-01` 按六波证据链**销账**、`W16-03` 维持 W78 执行层 G10 口径（不推翻）。真修三件：**门禁 selftest 从「恒 exit 0 + 全树 17 次复扫」改成「失败累计 + 定向复扫」**（根因量化：本机 ignored 枚举 10081 件、单次全扫 1m49s~1m56s ⇒ W80 两轮 57m40s/18m05s 被杀），完整 `--selftest` **首次跑通 rc=0 / 142s**；两条会让真路径漏检的正则收紧（盘符段首 n/t/r、多字符挂载点）；W80 悬空证据引用订正 + 逐件 head 对照表 + 三限定。真机在免费多模型池四模型行使（3 逐字 + 1 两轮未达如实登记），停止收敛三证齐。

## 二、分歧裁决摘要（要点，全文见派单卡）

1. **悬空引用（R1 P1）**：成立。`g3_secret_gate_selftest_w80.txt` 不存在；处置取「改名实物 + 两处引用改指 + 射程句」，不动 W80 证据字节。
2. **四闸门 head 指基线（R3 P1-1）**：成立。定性「锚点身份标注缺项」，由 W80 验收物 §6.1 逐件对照表 + 三限定闭合；W81 起四闸门在代码提交后 clean tree 取证。
3. **selftest 未完成（R3 P1-2 / R1 P2-3）**：成立且根因量化（见 §三）；修后完整 rc=0，失败注入态 rc=1。
4. **正则空过（R1 P2-1/P2-2）**：成立。受控探针实测旧式全 MISS、新式 HIT 且 JSON 转义不误报；本地 + CI 同口径。
5. **M2 第三次打错靶（R3）**：采纳「改理由不改代码」——`W19-09` 注记改「有意分歧、记录在案」，并 supersede 两条 W19 期子驳回。
6. **拆分波（R1 §四 / R2 / R3）**：**本波不开**。本波零 `.kt`，四触顶点不阻塞；拆分需新增 Gradle 模块（6 处必改面 + selftest fixture），独立成波。
7. **154 OPEN 纪律**：维持；唯一状态变更 = `W24-01` 用户裁决销账。

## 三、门禁修法（根因 → 处置）

| 项 | 实测 |
|---|---|
| ignored 枚举 | **10081 件**（build/.gradle/.kotlin ≈ 9615 件在循环内 skip ⇒ 逐文件 grep ≈ 466 件） |
| 单次全扫 | **1m49s / 1m56s**（两次实测） |
| W80 内部全扫次数 | 17 次（STATE 1 只 6 次 + 6 处 `bash "$0"` 各 3 路）⇒ 57m40s 被杀 |
| 修法 | STATE 1 保留一次全树回归；其余用 `GATE_SELFTEST_PATHS` 限定探针目录；各态 `SELF_FAULT` 累计 → `exit 1` |
| 结果 | **rc=0 / 142s**（`g3_secret_gate_selftest_w81.txt`）；注入必失败态 rc=1（`g3b_…txt`） |

## 四、账本与守恒

- 台账 **216 / 53 CLOSED / 153 OPEN / 10 CARRIED**（`W24-01` 销账 1 行，awk 实跑），段数 55→**56**，零 `W81-` 行。
- `check-row 81` rc=0（W81 段点名 6 个 ID，行内均有 W81 注记）。
- `verify-manifests`：**23 份 / 370 行 / ok=369 / bad=0 / selfref=1 / rc=0**。
- 零 `.kt` / 零 `@Test` 增删（`EXPECTED_TESTS` 958 未动）/ 零阈值 / 零 CI job 新增。

## 五、改动面

- 新增：`docs/w81-dispatch.md`、`docs/analysis/w81-acceptance.md`、本交接、`evidence/raw/w81/`（15 件 + MANIFEST + 绿纸）。
- 修改（脚本 / CI）：`scripts/w46-local-secret-gate.sh`、`.github/workflows/secret-scan.yml`。
- 修改（记录）：`docs/06-deferred-ledger.md`、`docs/analysis/w80-acceptance.md`（§6.1）、`docs/handoff-20261202-wave80.md`（§六 指针）、`docs/w79-dispatch.md`（`:74` 注记）、`docs/01-architecture.md`（§6.2.1）、`evidence/raw/w80/MANIFEST_w80.txt`（改名同步）。
- 改名：`evidence/raw/w80/gen_form_two_state_w80.txt` → `g3_secret_gate_two_state_w80.txt`（内容与哈希不变）。
- 未改：任何 `.kt`、任何历史证据件字节、任何阈值。

## 六、四闸门 + DET + 真机（clean tree，head = `652b860`）

| 闸 | 结果 |
|---|---|
| 0 3b-ext 三路 | route1=0 / route2=0 / route3=0，rc=0（`dirty=yes` 仅因证据纸自身未提交，head = 代码提交） |
| 1 出包 DET | DET-1 双编同 sha `d280932b…` / 68,542,138 B；DET-2 装机包同 sha（本波零 `.kt`，APK 与 W80 逐字节相同属预期） |
| 2 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 **40175**/42500、core-engine 1826/2600、core-net 913/1200、core-design 12600/12600、G12 **199/200**、G20 149 |
| 3 arch-guard selftest | **31/31 PASS**（323s） |
| 4 fulltest | **958/0/0/0**（15 模块有结果） |
| 门禁 selftest | **rc=0 / 142s**（完整跑通）；失败注入态 rc=1 |

真机（Android 13 有线 adb，唤醒三步法）：免费多模型池 4 模型（端点 A/B/D 逐字、端点 C 两轮未达如实登记）→ 停止收敛三证（UI 2s 回「发送」/ journal `cancelled=true` activeMs=5158 / 设备日志 `run cancelled`）→ 对照自然完成 `cancelled=false` activeMs=38651 → journal 104→118 行 7 对 0 孤儿 → 脱敏截图应用栏打码（带内主色 99.81%、带外 4022 色）。MCP 未测（仅理论推演）；1M 满窗未行使（R4 永久边界）。

## 七、推仓与 CI（公开 API 四字段）

**CI（公开 API 四字段）**：交付判据 = **Build `46895615145` success / Secret scan `46895615130` success**，head_sha=`82687359494b3d13638d627a12ab5cb6fa60ecc7`（push `1b64169..8268735`，事件 push）。Build 五个 job 全 success（Assemble Debug / Unit tests / Arch guard **28 条判据（27 OK + 1 VACUOUS；job 名历史标签 26 条）** + mutation selftest / Lint baseline / Secret scan gitleaks + trufflehog），逐步实取含 `Verify evidence manifests (mechanical parser + real manifests)` 与 `Reconcile EXPECTED_TESTS with real @Test count`。curl 直连 + cache-busting 实取。

**推送过程如实登记**：首次推送（首个 PAT）失败 —— `git push` 返回 `Invalid username or token`、`api.github.com/user` 带该 token 返回 401、`x-access-token` / `oauth2` / 用户名三种形式同结果；`ls-remote` 成功仅因仓库公开可匿名读，不作写权限证据。换第二枚 PAT 后同一批提交推送成功。**仓内不存任何 token**；首个 PAT 应按用户侧流程轮换作废。

## 八、收尾契约（一次性终止，本地已完成部分）

- ① `check-row 81` rc=0 ✅；② 状态列 awk 216/53/153/10、段 56、零 `W81-` 行 ✅；③ 九类脱敏 tracked + untracked 复扫与 3b-ext 三路 0 ✅（另加：本波四次自命中均由门禁自己抓出并修正，已写入派单卡 §二 #14）；④ `verify-manifests` rc=0 绿纸入仓 ✅；⑤ `changed-files-report 1b64169..652b860` 入证据 ✅（added 10 / modified 9 / deleted 0，仅代码批，证据/脱敏两批另见 `docs/w82-dispatch.md` A-8 订正）。
- ⑥ **纯 docs run 不逐号累计**（W29 口径）：`paths-ignore: docs/**` + `**/*.md` 跳过 Build 的提交只声明存在、不累计、不宣称 tip —— W82 起写入本契约。
- ⑦ **新增/修改的证据文本按 3b-ext 形态自扫**（不只 tracked 脚本）：三次同型泄漏源都是新生成的证据文本（W79 g2/g3、W80 探针表、W81 g2/g3），只扫脚本挡不住 —— W82 起写入本契约。
- **脱敏补记**：g2/g3 两件证据的 `repo` / `work` 行含本机路径，已替换为 `<workspace>` / `<tmp>` 并重算哈希与绿纸（本波第 5 次自命中/泄漏由门禁自己抓出）。
- **绿纸锚点（W82 复核订正；原登记为 CRLF 工作树口径+首版 head，见下）**：`evidence/raw/w81/verify_manifests_w81_final.txt` git blob `c7fa1a07a239ed19e02cbafe7a0e576c0942c33b`、内容 sha256 `c8d459fa7ff9e2ba6c090777189706f3412b1fbfa96f807c1959d1a83f6b5ae7` / **1839 B（LF blob 口径；工作树 CRLF 1864 B 不是锚点）**；summary `manifests=23 rows=370 ok=369 bad=0 selfref=1 faults=0 rc=0`；纸内 `head = 0671896a2832c9919ea6a7668a7692714bac214d`（`8268735` 脱敏重出后 head 随取证时 HEAD 变化；首版 head 为 `652b860…`）。双命令：blob id = `git hash-object <file>`；内容 sha256 = `git cat-file blob <blob> | sha256sum`。
  - **W82 订正登记**：本节原登记值 `7d050645…` / 1864 B / `head = 652b860…` 为「工作树 CRLF 字节 + 首版 head」混抄，非 LF blob 锚点。实测复核命令：`git cat-file blob c7fa1a07… | wc -c` = 1839、`| sha256sum` = `c8d459fa…`、`head -1` = `0671896…`；`sed 's/$/\r/' <file> | wc -c` = 1864 / `sha256sum` = `7d050645…` 证明原值来自 CRLF 工作树。证据字节未动（`git diff` 为空）。
- **CI 行**：首个 PAT 401 阻塞 → 换第二枚后同批提交推送成功，双 run success（Build `46895615145` / Secret scan `46895615130`，见 §七）；不写成「首次即绿」。

## 九、明确未做 / 边界

- 未做：模块拆分波、MCP 端到端、1M 满窗真压、doze 强杀、发现 A 代码修复、cancel 窄窗封口、台账治理 A1/A2/A3、OR 两格真机。
- 不写成通过：MCP ⛔vacuous；1M R4 永久不得写通过；发现 A 潜伏面 ⛔vacuous；端点 C 两轮未达如实登记；CI 首次 PAT 401 阻塞、换第二枚后双 run success（见 §七）。
- 外援通道：两路子 Agent 均 22m 后 `429 token plan entitlement exhausted`；门禁席改动已落盘并经主理人逐行复核（吸收正则与失败累计，重写其 selftest 主体——其 `--selftest-scan` 分支会掉进 unknown-arg 判红、STATE 7 校验重复、探针字面自命中），账实席零落盘。按「429 ⇒ 主理人接手、不重试 spawn」执行。
- 隐私：外审原文不整件入档；不入仓会话历史 / 凭据 / 端点标识 / 设备序列号 / 本机路径 / 私人图片 / 整段 logcat。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：① 本交接；② `docs/analysis/w81-acceptance.md`（含 W82 补的 §九 head 身份表）；③ `docs/w81-dispatch.md`（22 项裁决 + 用户裁决 2 项 + 证伪质量前置）；④ `docs/06-deferred-ledger.md` 的 W81 段（含 W82 补的绿纸锚点行）+ `W24-01` 销账注记 + `W16-03`/`W19-09`/`W3-04`/`W6-05`/`W9-07` 五行 W81 注记 + W80 段补登 + **W79 段 `check-row 79` 补格 + `MANIFEST_w79` 反斜杠口径（W82 复核：口径句实际未写入该证据件，以 W81 段文字为准、字节不动）**；⑤ `evidence/raw/w81/` 全部件（MANIFEST 15 行 + 绿纸 + g0（precommit/clean 两件）+ g2/g3/g4 + 门禁 selftest 完整与失败态 + 真机 probe/log tail/journal/脱敏图/打码校验/打码脚本 + APK 哈希 + 变更报告）；⑥ `docs/analysis/w80-acceptance.md` §6.1（W80 锚点身份对照）、`docs/handoff-20261202-wave80.md` §六 指针订正、`docs/w79-dispatch.md` `:74` 复核注记、`docs/01-architecture.md` §6.2.1；⑦ `docs/w82-dispatch.md`（W82 的 19 项外审裁决）。

**制品（不含）——硬边界**：会话历史 / 凭据（含本轮 PAT 与任何 token）/ 端点标识（型号名、URL、provider 名）/ 设备型号序列号 / SSID / 本机绝对路径 / 私人图片 / 整段 logcat /「建议下一链做什么」类前瞻指令。

**边界声明**：CI 首次 PAT 401 阻塞 → 换第二枚后同批提交推送成功，双 run success（Build `46895615145` / Secret `46895615130`，见 §七）；「CI 已绿」仅指该批提交，不写成「首次即绿」；`--selftest` 为首次完整 rc=0，失败注入态另件登记；端点 C 两轮未达属模型侧行为（已知射程），非 app 缺陷；行级留痕 ≠ 销账（本波销账仅 `W24-01`，由用户显式裁决）；「未触发」≠「已通过」。
