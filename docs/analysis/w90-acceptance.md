# W90 验收物 — 代码修补波：锚点工具 CI 门禁 fail-closed 四联

> 基线 `main d5b7914`（W89 tip）。本波代码改动全在 `scripts/`（Python 工具链）+ 一处测试文件尾换行，零生产 Kotlin 改动。现役仓 `harness-v2`。
> 本件为外部审查团队的验收对照物；锚点一律指路到交接 §八 / 台账 W90 段（单一真值源，不复制三元组）。

## 一、交付清单（逐项三态：已交付 / 部分 / 未做）

| # | 项 | 状态 | 证据 |
|---|---|---|---|
| 1 | 归一口径共享化（外审 P1-A） | 已交付 | `scripts/_anchor_bytes.py` 新；两脚本同 import；CRLF `.log` 分叉 6B vs 4B → 统一 |
| 2 | text:auto 覆盖 | 已交付 | `normalize_bytes` 对 `set`/`auto` 归一、`binary` 不归一；`SharedNormalizeTests` 4 条 |
| 3 | 畸形登记行 fail-closed（呈主理人线 P0） | 已交付 | `malformed_late_lines` 行首形态判据；DEADBEEF rc=1、散文 0 误判；`MalformedLineTests` 3 条 |
| 4 | `..` 跨段拒登（呈主理人线 P2） | 已交付 | normpath + 禁 `..` 分量；`w89/../w88/x` rc=1；`DotdotWaveTests` 2 条 |
| 5 | 死代码删除（呈主理人线 P3） | 已交付 | `check-anchors.py` 删 `blob_content()`，grep 0 命中 |
| 6 | 测试文件尾换行（呈主理人线 P3） | 已交付 | `AttachmentImporterTest.kt` 补 LF |
| 7 | 四份外审逐条裁决 | 已交付 | `docs/w90-dispatch.md` 14 条裁决表 |
| 8 | 挂账方向项不代裁 | 已交付 | W22-03/W5-02/W9-08/W22-05·23-05/W22-02·23-02 登记呈用户，状态列零动 |
| 9 | Python unittest 33→42 | 已交付 | +9 条（SharedNormalize 4 / MalformedLine 3 / DotdotWave 2）；EXPECTED_TESTS 966 不变 |
| 10 | 四闸门 | 已交付 | g0 三路 0；g2 PASS 27/1/0/0；g2b 32/32；g4 966/0/0/0 |
| 11 | verify-manifests | 已交付 | 32 manifests / 485 rows / ok=484 / selfref=1 / rc=0 |
| 12 | check-anchors | 已交付 | scanned=46 checked=38 ok=38 mismatches=0 empty=8 |
| 13 | verify-all 真树 | 已交付 | 全台账 11/11 ok rc=0（含本波新增 W90 绿纸登记；畸形行修复后无回归） |
| 14 | DET 机器锚 | 已交付 | `det_w90.txt`：删包重建两次同 sha `d319eaf1…` + 装机包拉回同值 |
| 15 | 真机多模型回归 | 已交付 | `device_probe_w90.txt`：3 个免费池端点（端点 2 逐字 / 端点 1 逐字 / 端点 3 工具链）；journal 117/117 零孤儿 |
| 16 | deviceLogTail 脱敏 | 已交付 | `device_log_tail_w90.txt` 三类判据，经 pre_send_gate 复扫 PASS |
| 17 | 证据 MANIFEST + 绿纸 | 已交付 | `MANIFEST_w90.txt` 11 行；绿纸锚点见台账 W90 段 |
| 18 | 台账 W90 段 + 四栏 handoff | 已交付 | `docs/06-deferred-ledger.md` W90 段；`docs/handoff-20261204-wave90.md` §九 |
| 19 | CI 双绿 | 已交付 | 交付锚 `f1891a7` Build `47362788276` success / Secret `47362788251` success（一次双绿，零判红；四字段见交接 §七） |

## 二、关键数字对照（本机实跑，锚点指路台账 W90 段）

| 量 | 值 | 命令 |
|---|---|---|
| 全仓 main | 40295/42500 | `bash scripts/arch-guard.sh` |
| @Test | 966（零增删） | `grep -rE '^\s*@Test\b'` |
| Python unittest | 42（33+9） | `python -m unittest discover -s scripts/tests` |
| fulltest | 966/0/0/0 | `bash scripts/fulltest.sh` |
| selftest | 32/32 | `bash scripts/arch-guard-selftest.sh` |
| verify-manifests | 32/485/484/selfref=1 | `python scripts/verify-manifests.py` |
| check-anchors | 46/38/38/0/8 | `python scripts/check-anchors.py` |
| verify-all | 11/11 ok rc=0 | `python scripts/register_late_anchor.py --verify-all` |
| APK sha | d319eaf1… / 68558522 B | DET 三证（删包重建 + 装机包） |

## 三、未美化判据（如实登记）

1. 停止三证未行使：3 run 在 7.5s/3.1s/39.5s 内结算，未构造停止窗口；不冒充通过。
2. MCP 未测：用户指令 ⇒ ⛔vacuous；仅理论推演（`usesCleartextTraffic=false` 未解、0 server），不推断「MCP 不可用」。
3. 4B 模型未测：W86 判模型侧智商问题，恢复条件=用户显式要求。
4. 1M 满窗真压（R4）：永久边界，档位闸 + RoundHeadGate 双阻断未解除。
5. 端点 4 未测：历史判不可用，本波只测 3 个免费池端点。
6. 首编不作锚：本波首编与删包重建同 sha（零生产 Kotlin 改动），但按 W82 口径锚仍取删包重建值。
