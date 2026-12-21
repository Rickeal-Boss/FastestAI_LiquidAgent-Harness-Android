# W96 验收物 — 审查债核修波（forcedCap 拆双量 / 改尺 / carrier 硬化 / 判据回归）

> 基线 `main 79287ab`（W95 批E tip）。本件与 `docs/handoff-20261206-wave96.md`、`docs/06-deferred-ledger.md` W96 段构成收尾三处；数字以三处相等为准、以当波机器输出为锚（契约⑯）。
> 判定四态：✅ 通过 / ⚠️ 部分 / ⛔ 不适用 / ⛔ vacuous（判据未行使）。

## 一、判决总表

| # | 项 | 判定 | 证据 / 限定 |
|---|---|---|---|
| 1 | 四份报告分歧裁决 | ✅ 通过 | 主理人源码逐条核实 + 方案席独立复核（11/12 一致 + 4 精修），见派单卡 §〇 |
| 2 | forcedCap 拆双量 | ✅ 通过 | compressCharCap(整请求)/shrinkCharCap(body)；C.1 账行 char_budget 30136>30000（旧=1）必红 |
| 3 | calibrationChars→promptChars | ✅ 通过 | 进度判据两处改尺；C.2 纯图片被丢仍重发（旧尺不重发）必红 |
| 4 | carrier 载体硬化 | ✅ 通过 | 白名单 W9-08/W5-02 + 结案锚 + 行内零注记反向断言；三变异必红、正控 rc=0、还原 sha256 一致 |
| 5 | G6 两禁边入回归表 | ✅ 通过 | 35→37（35 变异 + 2 VAC），两条新 case 真响，37/37 PASS |
| 6 | 可见性 5 处清单登记 | ⚠️ 部分 | 01-architecture 登记采纳；G 编号守卫驳回（M3 冻结净 0） |
| 7 | 批E tip run 补表 | ✅ 通过 | `47530926918` Secret/success/79287ab，§七表内行，API 实取 |
| 8 | W93 段 30/30 错值登记 | ✅ 通过 | 现役台账段已被 W94 追认自洽；W96 段显式登记、冻结件不追改 |
| 9 | gen-ci-runs 窗口定级改登 | ✅ 通过 | ⓒ 改登「W95 批B+C 已触发」，与 §七实摔一致 |
| 10 | `@Test` 对账 | ✅ 通过 | 998（全树严格行首实扫）/ EXPECTED_TESTS 998 / fulltest 998 三处一致 |
| 11 | 全量单测 | ✅ 通过 | 998/0/0/0；19 模块 + 1 登记豁免 |
| 12 | arch-guard | ✅ 通过 | PASS 27/1/0/0；40784/42500 |
| 13 | arch-guard selftest | ✅ 通过 | 37/37 PASS（434s，35 变异 + 2 VAC） |
| 14 | check-row-annotations --latest | ✅ 通过 | rc=0（W95 段 2 ID / 行内 0 / 载体 2） |
| 15 | 端点终态锚 | ✅ 通过 | g0_final head/at 机器生成；1584/1587/1588 三值口径分明 |
| 16 | check-anchors head/at | ✅ 通过 | 终态重跑，head=git rev-parse / at=date -u |
| 17 | 真机单模型逐字回声 | ✅ 通过 | `PONGW96`（run d20c6773，tools=0，activeMs=8975）；第一 run 非逐字如实登记 |
| 18 | 真机自动/手动压缩路径 | ✅ 通过 | `auto_compact=noop below_trigger` / `manual_compress=noop`（迁移后状态层） |
| 19 | DET | ✅ 通过 | 两轮真 clean 同 sha `c914fcdd…` / 68,610,218 B；装机包拉回同值 |
| 20 | W9-08 真机 400 | ⚠️ 未行使 | device 侧零账行；未触发 ≠ 通过；JVM 8 条已行使 |
| 21 | MCP | ⛔ vacuous | 本波不测；仅理论推演（usesCleartextTraffic=false 未解、0 server） |
| 22 | 1M 满窗真压 | ⛔ 不适用 | R4 永久边界 |
| 23 | C.3 辅助同源 | ⚠️ 部分 | 无独立判别用例，随 C.1/C.2 覆盖 |
| 24 | 分享字节闭环 / 停止三证 | ⚠️ 本波未行使 | 沿用 W93/W92 证据，不冒充 |
| 25 | 交付锚双绿 | ✅ 通过 | `1fdec2a`：Build `47541390446` + Secret `47541390608` 双 success，五 job 全绿，零红链 |

## 二、数字对账（三处一致）

| 指标 | W95 基线 | W96 终态 | 出处 |
|---|---|---|---|
| Kotlin `@Test` | 998 | **998**（零增删） | build.yml EXPECTED_TESTS 998 + 全树严格行首实扫 |
| Python unittest | 72 | **72** | `g6_python_unittest_w96.txt`（Ran 72 / OK） |
| 全仓 main 行 | 40779 | **40784** / 42500 | `g2_arch_guard_w96.txt` G10 |
| core-agent-loop | 2912 | **2917** / 3100 | 同上（main 净增 5） |
| 覆盖模块 | 19 + 1 豁免 | **19 + 1 登记豁免** | `g4_fulltest_w96.txt` |
| 台账 | 216 / 53 / 153 / 10 | **216 / 53 / 153 / 10** | awk 实跑 |
| 段数 | 70 | **71** | `grep -c '^### W[0-9]\+ 段'` |
| `W96-` 行 | — | **0** | grep |
| verify-manifests | 37/535/534 | **38/545/ok=544/bad=0/selfref=1 rc=0** | `verify_manifests_w96_final.txt` |
| check-anchors | 54/44/44/0/10 | **54/44/44/0/10（head/at 齐全）** | `check_anchors_w96.txt` |
| --verify-all | 31/31 | **32/32 ok rc=0** | `register_late_anchor.py --verify-all` |
| 端点门禁 | 1587(tracked) | **1588(local) / 1354 / 0 rc=0** | `g0_gate_default_w96.txt` |
| selftest | 35/35 | **37/37 PASS（434s）** | `g2b_arch_guard_selftest_w96.txt` |
| journal | 128/128 | **260/260 / 0 孤儿** | 设备侧 run-journal（本波 +4） |
| DET sha | 134bc4ab… | **c914fcdd…** / 68,610,218 B | `det_w96.txt` |

## 三、判据行使与必红

| 判据 | 形态 | 必红样本（已实跑） |
|---|---|---|
| forcedCap 双量 | 账行 char_budget 字段 | 旧态 char_budget=1 ⇒ C.1 红；新态 30136 ⇒ 绿 |
| calibration 改尺 | 纯图片被丢重发 | 旧尺不重发 ⇒ C.2 红；新尺重发 ⇒ 绿 |
| carrier 白名单 | exempt ID 对账 | 混入 W3-05 ⇒ rc=2 |
| carrier 内容 | 结案语义锚 | 空 carrier / 删 ID ⇒ rc=2 |
| carrier 反向断言 | 行内零注记 | W9-08 行补本波注记 ⇒ rc=1 |
| G6 禁边 | selftest CASES | 两条新 case 注入必红、还原全绿 |

## 四、CI 与交付锚

交付锚 `1fdec2a`（本波唯一代码提交）：Build `47541390446` completed/success（五 job 全 success：Secret / Lint / Assemble / Unit tests / Arch guard）+ Secret `47541390608` completed/success，公开 API `?_t` cache-busting 实取四字段。Unit tests 的 check-runs 查 `BASE_SHA=79287ab`，其 run `47530926918` 已补表内行 ⇒ rc=0，零红链。最后一批纯 `.md` 回填提交的自身 tip run 由下一波声明（契约⑥）。

## 五、边界与未做（如实）

- W9-08 真机 400 未构成；device 侧零 `overflow_*` 账行；真机面永久不得写成通过。
- MCP ⛔vacuous；1M R4 永久边界；4B / 第三方端点不测。
- 分享字节闭环 / 停止三证沿用 W93/W92，本波未重复、不冒充。
- 真机只测一个免费端点；第一 run 非逐字如实登记；多轮工具 run 本波未触发。
- 设备型号、端点标识、本机路径、整段 logcat、截图、账号字段零回灌。

## 六、脱敏自查

- 全文无端点型号名 / provider 名 / 设备型号 / 账号字段。
- 全文无本机绝对路径。
- 证据引用只给文件与计数，不复述敏感字面。
