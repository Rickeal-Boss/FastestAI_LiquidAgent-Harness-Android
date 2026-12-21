# W80 交接 — 退避可打断 / 判据射程补齐 / 门禁形态加固 / 证据锚点订正

> 基线 `main b49a80f`（W79 交付 tip `0f49d36` + 纯文档回填）；代码提交与 CI 见 §七。现役仓 `harness-v2`。

## 一、本波做了什么（一段话）

按用户「读记忆 + 上三波 handoff + OPEN 行、深度裁决分歧、先本地与真机再推仓 CI、不要零改动循环」推进。三份外审 15 条分歧逐条裁决（`docs/w80-dispatch.md` §一）：**CI 四字段回填在 W80 开工前已由 `b49a80f` 闭合**（R1/R3 基线停在 `0f49d36`，属基线过时，不是新缺陷）；**W79 「多 `-e` 行为差异」根因经受控探针证伪**（多 `-e` rc=0 正常命中），真因是路径拼写不在硬编码集合；采信 R1 的 SSE「2 字节」事实错误判定（R2/R3 把错误口径当加分，属采信未复算）。代码面做 5 件真改，核心是 **retry 退避可被 `stop()` 打断**（429 + `Retry-After: 60` 时不再让「停止」等满 60s；**W82 订正：应用路径本就被 `job.cancel()` 打断，本项为契约级加固 —— `AttemptCancellation` 信号不随重试丢失，不写成用户可见行为修复**）+ 跨重试的**引擎级**判据。门禁面把「本机路径」从硬编码字面扩到通用形态，并修掉一个会让扫描挂死 39 分钟的空文件名缺陷。真机四个免费池端点全行使，停止收敛由 journal `cancelled=true` + 日志 `run cancelled` 双证。

## 二、分歧裁决摘要

1. **W79 定性分面**：代码面达标（R2），证据面不达标（R1/R3）。三家事实取值一致，评分口径不同。
2. **CI 四字段**：R1/R3 的 P1 在 `b49a80f` 已闭；W80 只随推送带上，不重写历史结论。
3. **绿纸 head/bytes**：成立。纸内 `head = 6ea1848…`、blob **1741 B**（LF）；三处文档写 `6013550…` / **1764 B**（CRLF 工作树口径）。本波订正并显式双口径。
4. **`g2` 是 W78 基线复跑**：成立。本波在交付树重跑并另存 `g2_arch_guard_w80_final.txt`。
5. **`g0` head 文档值**：成立（实物 `e692722…`），本波订正。
6. **本地门禁通用盘符绿过**：成立且可复现（`E:/…`、`D:\…` 均 GREEN），本波本地 + CI 同口径补形态。
7. **W79 首红根因**：**证伪** —— 多 `-e` 正常命中；真因是拼写。派单卡已订正该句。
8. **SSE 2 字节**：R1 正确，R2/R3 采信未复算；本波改 4 字节并补边界用例。
9. **backoff 不可打断**：成立，本波真修（非判据升级）。
10. **cancel 窄窗**：维持不封，按 R3 建议登记为**长期边界**（W19-09 注记），不再逐波写「另波处理」。
11. **台账治理 A1/A2**：维持不采纳（销账权在用户）；本波零状态列改动、零新增 `W80-` 行。
12. **W81 拆分波**：W80 只订正基线 + 小代码；`core-design` 余 0 是硬约束，拆分另波。

## 三、代码 / 工具 / 测试

- `AttemptCancellation`：新增退避打断信号 + `awaitStopDuringBackoff`（run 起点重建、`cancel()` 完成、`timeout<=0` 走 `stopped` 直查）。
- `RemoteLlmEngine`：retry 分支命中即 `Finished(CANCELLED)` 收尾；`delay` 不再使用。**499/500 行**。
- `EngineRunResetWiringTest`：阶段 3 断言收紧为「必须含 `Failed(NETWORK)`」。
- `SseEventParser`：帧分隔符口径 2→4 字节；`SseEventParserTest` 补 CRLFCRLF 边界。
- 新增 `RemoteLlmEngineBackoffStopTest`（首 attempt 429 + `Retry-After: 60`）。
- `.github/workflows/build.yml`：`EXPECTED_TESTS` 956→**958**（同提交对账）。
- 门禁：`scripts/w46-local-secret-gate.sh` + `.github/workflows/secret-scan.yml` 同口径加通用形态；三处 grep 加 `[ -f ]` 守卫与 `</dev/null`；历史日志双键登记。
- 未改：`LINE_CAPS` / `TOTAL_LINE_CAP` / `VACUOUS_BASELINE` / 模块数 / CI job 数 / 任何阈值 / 任何历史证据件字节。

## 四、账本与守恒

- 台账 **216 / 52 CLOSED / 154 OPEN / 10 CARRIED**（awk 实跑不变），段数 54→**55**，零 `W80-` 行。
- `W19-09` 补 W80 行内注记：M2 不成立（CE 前置重抛在位）、发现 A 仍 ⛔vacuous、本波两项 off-ledger 小修、cancel 窄窗登记为长期边界；状态维持 `OPEN`。
- 行级留痕 ≠ 销账：`W24-01` / `W16-03` / `W3-04` / `W6-05` / `W9-07` 状态列不动，销账权在用户。

## 五、改动面

- 新增：`docs/w80-dispatch.md`、`docs/analysis/w80-acceptance.md`、本交接、`core-engine/src/test/.../RemoteLlmEngineBackoffStopTest.kt`、`evidence/raw/w80/`。
- 修改（代码 / 配置）：`AttemptCancellation.kt`、`RemoteLlmEngine.kt`、`SseEventParser.kt`、`EngineRunResetWiringTest.kt`、`SseEventParserTest.kt`、`build.yml`、`secret-scan.yml`。
- 修改（脚本）：`scripts/w46-local-secret-gate.sh`、`scripts/fixtures/w46-gate-legacy-hashes.txt`。
- 修改（记录）：`docs/06-deferred-ledger.md`（W19-09 注记 + W79 段时点注记 + W80 段）、`docs/handoff-20261202-wave79.md` §六/§九、`docs/analysis/w79-acceptance.md` 步 4/步 7、`docs/w79-dispatch.md` §六。
- 未改：任何 `app/**`、`core-design/**`、任何历史证据件字节。

## 六、四闸门 + DET + 真机

| 闸 | 结果 |
|---|---|
| 0 3b-ext 三路 | tracked=0 / untracked=0 / ignored=0；rc=0（head `b49a80f`、dirty=yes） |
| 1 出包 DET | DET-1 双编同 `d280932b…` / 68,542,138 B；DET-2 装机包同 sha |
| 2 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 **40175**/42500、core-engine **1826**/2600、core-net **913**/1200、core-design 12600/12600、G12 199/200 |
| 3 arch-guard selftest | **31/31 PASS**（359s） |
| 4 fulltest | **958/0/0/0**；15 模块有结果（core-overlay 无测试源集） |
| 门禁 selftest | 见 `evidence/raw/w80/g3_secret_gate_two_state_w80.txt`（**定向两态**：探针在场 RED→移除 GREEN；**全量 `--selftest` 未完成**，两轮被时限杀；W81 已修复并跑出完整 rc=0，见 `evidence/raw/w81/g3_secret_gate_selftest_w81.txt`） |

真机（Android 13 有线 adb，唤醒三步法）：装机字节一致 → 四端点逐字回声（A/B/D 逐字；C 首轮未达、换更强指令后逐字，如实登记）→ 长回答停止：UI 2s 内回「发送」、journal `cancelled=true`、日志 `run cancelled: chars=4449` → journal 80→**104** 行 12 对 0 孤儿 → 脱敏截图应用栏打码、带内单色带外差分 0。MCP 未测（用户明确仅理论推演）；1M 满窗真压未行使（R4 永久不得写通过）。

## 七、CI（公开 API 四字段）

**CI（公开 API 四字段）**：交付判据 = **Secret scan `46850511445` success / Build `46850511471` success**，head_sha=`858188b8aaf3144e714cf59ca019933b3298020c`（push `0f49d36..858188b`，事件 push）。代码提交 `0c74045`、证据批 `858188b` 与更早的 `b49a80f` 在连续推送中聚合到 tip `858188b` 的双 run —— 按 W29 只声明代码提交存在、不冒充 run head_sha；curl 直连 + cache-busting 实取。

## 八、明确未做 / 边界

- 未做：MCP 端到端、1M 满窗真压、doze 强杀、thinking 降级 UI（设备无 supporting style 端点）、发现 A 代码修复、cancel 窄窗封口、台账治理 A1/A2/A3、拆分三方波。
- 不写成通过：MCP ⛔vacuous；1M R4 永久不得写通过；发现 A 潜伏面 ⛔vacuous；端点 C 首轮未达已如实登记；`--selftest` 各态输出逐行入仓，不写「全绿」概括。
- 外部通道：本波未派方案席（分歧已逐条落到 `文件:行`）；子 Agent 两路在派单后长时间零落盘，按 429/阻塞判据由主理人接手，未重试 spawn。
- 隐私：外审原文不整件入档；不入仓会话历史 / 凭据 / 端点标识 / 设备序列号 / 本机绝对路径 / 私人图片 / 整段 logcat。

## 九、收尾契约（一次性终止）

- ① `check-row 80` rc=0（W80 段点名 `W19-09`，行内含 W80 注记）；② 状态列 awk 实跑 216/52/154/10、段数 55、零 `W80-` 行；③ 九类脱敏 tracked + untracked 复扫与 3b-ext 三路 0；④ `python scripts/verify-manifests.py` 终态绿纸入仓；⑤ `bash scripts/changed-files-report.sh <base> <code-commit>` 入证据。
- **绿纸锚点（当场登记）**：`evidence/raw/w80/verify_manifests_w80_final.txt` git blob `cca27c138ca886bb6b44fa97b38c3219b897bead`、内容 sha256 `0e307d370f43f672bad37d0beb26ae03682a16fe90d68a8f246638cd83d4288c` / **1766 B（LF blob 口径；工作树 CRLF 1790 B 不是锚点）**；summary `manifests=22 rows=355 ok=354 bad=0 selfref=1 faults=0 rc=0`；纸内 `head = 0c740452a44e06f0a551226258b879f1e541f1f0`（代码/证据批提交）。双命令：blob id = `git hash-object <file>`；内容 sha256 = `git cat-file blob <blob> | sha256sum`（LF 归一）。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：① 本交接；② `docs/analysis/w80-acceptance.md`；③ `docs/w80-dispatch.md`（§一 三份外审 15 条裁决总表）；④ `docs/06-deferred-ledger.md` 的 W80 段 + `W19-09` W80 行内注记 + W79 段锚点/时点订正；⑤ `evidence/raw/w80/` 全部件（MANIFEST 15 行 + 绿纸 + g0/g2/g3/g4 + 门禁两态与探针表 + DET + 变异 + 真机 probe/journal/log tail/脱敏图 + 变更报告 + 打码脚本）；⑥ W79 交接 §六/§九、验收物步 4/步 7、派单卡 §六 的锚点订正。

**制品（不含）——硬边界**：会话历史 / 凭据 / 端点标识（型号名、URL、provider 名）/ 设备型号序列号 / SSID / 本机绝对路径 / 私人图片 / 整段 logcat /「建议下一链做什么」类前瞻指令。

**边界声明**：`--selftest` 全量未跑完（0 次完整 rc=0，两轮被时限杀），W80 门禁只以「定向两态 + 探针表」作证据；端点 C 首轮未达已如实登记；MCP 未测、1M 满窗未行使、发现 A 仍 ⛔vacuous；行级留痕 ≠ 销账；「未触发」≠「已通过」。
