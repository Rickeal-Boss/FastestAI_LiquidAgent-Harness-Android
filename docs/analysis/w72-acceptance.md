# W72 验收物 — 四份 W71 外审分歧裁决 / 证据可复核性收口 / 深色判据级回归

## 步 1 · 分歧裁决（对应 `docs/w72-dispatch.md` 11 条）

| # | 分歧 | 裁决 | 依据 | 落地 |
|---|---|---|---|---|
| 1 | 报告① P1-1 `deviceLogTail` 不含本波判据行 | **成立，采纳回灌** | W71 入仓 40 行零命中本波判据形态、时间窗止于 16:16:08Z；不写真机结论为假、只指证据指向 | `evidence/raw/w72/agent_log_window_w72.txt` + `journal_pair_w72.txt` + `device_probe_w72.txt` |
| 2 | 报告① P1-2 3 张 PNG codeload ≠ git blob | **成立，采纳注记，主列不动** | 报告①三步证伪自撤「MANIFEST 算错」；本波 blob 实算 13039/13176/13143 全对 | `MANIFEST_w71.txt` 末加归档口径注记，16 件主列零改动 |
| 3 | 报告④建议 1 N-1 案卷归档 | **采纳，字节级证据门槛入条款** | N-1 已 W70 实树终局 + W71 第 16 次承；审查席自纠 12+ 轮渲染层吞字 | `w72-dispatch.md` 裁 3；停止同型重测 |
| 4 | 报告② §四 4 处措辞瑕疵 | **登记为历史时点，不回改 W71 入档文件** | W29 不回改历史证据；改 MANIFEST 覆盖内文件破 16/16 | 本验收物 + handoff 用精确表述 |
| 5 | 报告① P2-3 三份外审件不在仓内 | **注明仓外 + 裁决要点入卡** | 四件含本机路径/端点名/序列号，整件入档引入隐私风险 | `w72-dispatch.md` 输入行 + 本卡摘要 |
| 6 | 报告① P2-5 / 报告④建议 2 判据工具改进 | **登记，不本波改** | M3 冻结净 0、避免「判据升级」零改动循环 | `w72-dispatch.md` 裁 6 |
| 7 | brief 出口判据 1 R1 拆分 | **不触发** | 实树 GenerationRound 358/400、core-kernel 449/450、core-design 12565/12600，无顶格对象 | `w72-dispatch.md` 裁 7 |
| 8 | brief 出口判据 2 doze 强杀实证 | **不做，⛔vacuous** | 报告①②一致「监测不主动做」；W70 路径 (b) 关账 | `w72-dispatch.md` 裁 8 |
| 9 | brief 出口判据 3 W24-01 深色截图 | **采纳行使，不销账** | 本波截图 + 数值判据 PASS；W50 第二项未满足 | `dev_w72_dark_thinking_masked.png`；W24-01 行级留痕 |
| 10 | 报告① P2-1 CI 锚与代码终态分离 | **登记零动作** | W69 一次性终止口径，W29 降级 | `w72-dispatch.md` 裁 10 |
| 11 | 7 条用户字面确认 | **维持待字面，不代裁** | 用户「继续按计划执行」= 泛授权，非逐条字面值；M1 分层 | `w72-dispatch.md` 裁 11；handoff §八 |

## 步 2 · P1-1 证据回灌（本波时间窗对齐）

| 证据件 | 内容 | 时间窗 |
|---|---|---|
| `agent_log_window_w72.txt` | prefix fp=7ad72551 / auto_compact=noop ×2 | 2026-11-29T17:05:04~07Z |
| `journal_pair_w72.txt` | run_started / run_settled 同 runId=a46f36ab… frozenMs=0 | at=1795971904967→1795971907194 = 17:05:04Z→07Z |
| `device_probe_w72.txt` | 回声/pong、抽屉、深色判据、四态未行使项的脱敏摘要 | 本波全体 |

时间换算：`date -u -d @1795971904` = `2026-11-29T17:05:04Z`；与 `agent_log_window_w72.txt` 首行精确对齐（同 run、同秒级）。

## 步 3 · 代码与计数

- 代码面 **零 `.kt` / 零资源 / 零 gradle 改动**（`git diff e3932f5 -- '*.kt' '*.gradle.kts' '*/res/*'` = 空）；四份外审一致确认 W71 无生产代码缺陷，不制造假改动。
- `EXPECTED_TESTS` **928 不变**；全仓 **39734/42500**、16 模块不变。
- 台账 216 行 / **52 CLOSED / 154 OPEN / 10 CARRIED**（本波不动）；段数 46 → **47**；零 `W72-` 行。
- 行级留痕：`W24-01`（深色判据级已行使、维持 `OPEN`）、`W16-03`（未触碰责任面、维持 `OPEN`）；`check-row-annotations.sh 72` rc=0（首轮 rc=1 正确判红「段级宣称行级留痕未落地」，补两行注记后转绿）。

## 步 4 · 四闸门 + 出包

| 闸 | 结果 | 证据 |
|---|---|---|
| 0 `3b-ext` 三路 | route1(tracked)=0 / route2(untracked)=0 / route3(ignored)=0 | `evidence/raw/w72/g0_secret_gate.txt` |
| 1 `assembleDebug` | DET-1 / DET-2 继承 W71 交付包 `a0c94660…`（本波零代码改动、真机运行包即 W71 交付包） | `evidence/raw/w72/g1_assemble_deterministic.txt` + W71 原始输出 |
| 2 `arch-guard` | `PASS ok=27 vacuous=1 violation=0 fault=0`（终态 39734） | `evidence/raw/w72/g2_arch_guard_w72.txt` |
| 3 `selftest` | 见 `g3_selftest_w72.txt` | `evidence/raw/w72/g3_selftest_w72.txt` |
| 4 `fulltest` | **928 / 0 / 0 / 0** | `evidence/raw/w72/g4_fulltest_w72.txt` |

## 步 5 · 真机（唤醒三步法，目标真机 Android 13，有线 adb）

| 格 | 形态 | 判定 | 证据 |
|---|---|---|---|
| D1 | 回声 ping→思考→pong | ✅ | UI dump `pong` + `1.8k in / 130 out (0 cached, 0.0%)`；`device_probe_w72.txt` |
| D2 | journal started/settled 配对 | ✅ | `journal_pair_w72.txt`（同 runId、frozenMs=0、17:05:04Z→07Z） |
| D3 | 抽屉开/关双通 | ✅ | 打开 dump 见「本地工作区/会话/新建对话」；关闭 0 命中 |
| D4 | 深色思考面板展开（W24-01 判据级） | ✅ 未复现缺陷 | `dev_w72_dark_thinking_masked.png`；`luminance_dark_w72.py` + `luminance_dark_w72_result.txt`（P50=37/C=146 ⇒ PASS，全黑缺陷样本自检必 RED） |
| D5 | MCP 端到端 | ⛔vacuous | 用户本轮「MCP 暂不测试，仅理论推演」 |
| D6 | 1M 满窗真压 | ⛔vacuous | 未构造；R4 永久不得写通过 |
| D7 | doze 强杀恢复 | ⛔vacuous | W70 路径 (b) 关账；本波未构造 |

脱敏：应用栏 y125..330 全宽打码（打码标记 `[header redacted]` 为灰字、非敏感泄漏，沿用报告② §3.8 口径）；未打码原图已移出仓，入仓仅脱敏件。设备型号/序列号/端点名/本机路径均不入仓。

## 步 6 · 归档口径注记（P1-2）

`MANIFEST_w71.txt` 末尾注记（主列零改动）：3 张合成 PNG 以 git blob 为准，`git show HEAD:evidence/raw/w71/<file> | sha256sum` 或 raw.githubusercontent 直取；codeload 归档可能给不同字节（外审实测 13042/13190/13145 B，机制不推断）；blob 实测字节 = 13039 / 13176 / 13143。W72 按两法复算 16/16 全 OK。

## 步 7 · 收尾计数

一次性终止口径：交付判据 = 含代码终态 `88e4d33` 的那组双 run（**Secret scan `46289640146` success / Build `46289640092` success（`head_sha` = `88e4d33a686b`，公开 API 四字段实取）**），不逐号累计、不宣称某个提交是 tip。三处同值（本节 / W72 段 / handoff §九）。docs 提交按 W29 降级（Secret 跑 / Build 按 paths-ignore 0 run）。
