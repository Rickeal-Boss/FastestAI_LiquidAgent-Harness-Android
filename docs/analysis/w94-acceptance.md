# W94 验收物 — 内核自愈补缺（W9-08 收口）+ 功能车③（文本附件）

> 基线 `main 06171fd`（W93 批F tip）。本件与 `docs/handoff-20261205-wave94.md`、`docs/06-deferred-ledger.md` W94 段构成收尾三处；**数字以三处相等为准，且以当波机器输出为锚**（契约 ⑯）。
> 判定四态：✅ 通过 / ⚠️ 部分 / ⛔ 不适用 / ⛔ vacuous（判据未行使）。

## 一、判决总表

| # | 项 | 判定 | 证据 / 限定 |
|---|---|---|---|
| 1 | 缺口 A：账行 `target` 值订正 | ✅ 通过 | `ContextBudget:187` 改打 `forcedBudget`；JVM 断言 `target == min(基准,估算)×0.6` 且 `!= messageBudget` |
| 2 | 缺口 B：force 压不动时原地收缩兜底 | ✅ 通过（JVM） | `HardBudgetShrinker.shrinkToCharCap` 换维度；`overflow_shrink_inplace` 账行 + 二次请求字符量变小（`inPlaceShrinkResendsWhenNoMessageCanBeDropped`） |
| 3 | 缺口 C：自愈后仍 400 第三态 | ✅ 通过 | `OVERFLOW_PERSISTED` 摘要 + 三态互斥断言 |
| 4 | 进度判据换字符量 | ✅ 通过 | `calibrationChars` 前后对比；原地收缩一条不删仍判有进展 |
| 5 | `force` 绕过 `compressContext` 开关 | ✅ 通过（声明层） | `prepare` KDoc 写明「400 自愈是唯一绕过路径」；行为变更呈用户裁决，本波不改行为 |
| 6 | 新账行认领（P0 防 CI 判红） | ✅ 通过 | `DiagnosticLogSink.PROBE_FORMS` 加形态 + `EXPECTED_CLAIMS 16→17`；w55 rc=0、17 条认领全命中 |
| 7 | 功能车③：文本附件到对话框 | ✅ 通过（真机） | picker → chip → 请求体含附件名；prompt 1085→2404；正文拼接由 JVM `textAttachmentIsInlinedIntoTextPart` 钉住 |
| 8 | ③ 图片项受能力闸门 | ✅ 通过 | 真机菜单只列「添加文本文件」（端点 supportsVision=false）；图片项正确隐藏 |
| 9 | G6 三条禁边 selftest（ⓒ 到期收） | ✅ 通过 | 32→35 条 case；三条 W89 补禁边各有变异必红，selftest 35/35 PASS |
| 10 | P1-1 三处 prose 对账 | ✅ 通过 | 台账 W93 段门禁改终态 `1539/1555` + 补 `20/20`、`35/515/514`；交接 §八绿纸 head 改 `a0dfb1d…` |
| 11 | W91 两 run + 批F tip 补登记 | ✅ 通过 | 交接 §七表内行；`--check-runs` 差集归零 |
| 12 | W9-08 真机构造成因 | ⚠️ 未行使 | 三项补缺均为 400 失败分支；真实 400 不可构造（声明窗口与真实同量级）；device 侧零账行 = 未触发非通过 |
| 13 | `sensitive_scan` 双实现统一 | ⚠️ 缓 | 收「两实现同探针同值」交叉用例，不统一异构代码；呈用户 |
| 14 | `gen-ci-runs` 窗口不足 + 有命中定级 | ⚠️ 缓（未触发） | 本波 API 窗口充足 ⇒ 静默放行面未触发；登记为触发式钩子 |
| 15 | MCP | ⛔ vacuous | 用户指令本波不测；仅理论推演（`usesCleartextTraffic=false` 未解、0 server） |
| 16 | 1M 满窗真压 | ⛔ 不适用 | R4 永久边界，档位闸 + RoundHeadGate 双阻断未解除 |
| 17 | 分享字节闭环回归 | ⚠️ 本波未重复真机 | W93 已闭（sha256 相等）；本波未再行使，沿用 W93 证据不冒充 |
| 18 | 交付锚双绿 | ✅ 通过 | `b9d80e9`：Build `47515117095`（五 job 全 success）+ Secret `47515117096` success（公开 API 四字段实取）；3 条 failure run 全真修复 |

## 二、数字对账（三处一致）

| 指标 | W93 基线 | W94 终态 | 出处 |
|---|---|---|---|
| Kotlin `@Test` | 995 | **998**（+3 内核用例） | `build.yml EXPECTED_TESTS: '998'` + 全树严格行首实扫 998 |
| Python unittest | 72 | **72**（本波无新增） | `g6_python_unittest_w94.txt`（Ran 72 / OK） |
| 全仓 main 行 | 40695 | **40762** / 42500 | `g2_arch_guard_w94.txt` G10 |
| core-agent | 6470（余 30） | **6495** / 6500（余 5） | 同上 |
| feature-chat | 3482（余 38） | **3517** / 3520（余 3） | 同上 |
| app | 1147 | **1154** / 1600 | 同上 |
| 覆盖模块 | 17 + 1 豁免 | **17 + 1 登记豁免** | `g4_fulltest_w94.txt` |
| 台账 | 216 / 53 / 153 / 10 | **216 / 53 / 153 / 10** | awk 实跑 |
| 段数 | 68 | **69** | `grep -c '^### W[0-9]\+ 段'` |
| `W94-` 行 | 0 | **0** | grep |
| G20 / G12 | 154 / 183 | **154 / 183** | `g2_arch_guard_w94.txt` |
| check-anchors | 50/42/42/0/8 | **51/43/43/0/8** | `check_anchors` 终态（新增 W94 验收物引用） |
| verify-all | 20/20 | **30/30 ok rc=0** | `register_late_anchor.py --verify-all` |
| verify-manifests | 35/515/514 | **36/524/523**（selfref=1；W94 MANIFEST 9 行，绿纸为后到件） | `verify_manifests_w94_final.txt` |
| 端点门禁 | 1539/1555 | **scanned 1564 / legacy_exempt 1354 / unregistered 0 rc=0** | `g0_gate_default_w94.txt` |
| selftest | 32/32 | **35/35 PASS（326s）** | `g2b_arch_guard_selftest_w94.txt` |
| 账行认领 | 16 条 | **17 条 rc=0** | `w55-probe-form-sync.sh` |
| journal | 125/125 | **126/126 / 0 孤儿** | `journal_tail_w94.txt` |
| DET sha | f1c23e79… | **5d841bcd…** / 68,610,218 B | `det_w94.txt`（两轮 clean 同 sha + 拉回同值） |

## 三、判据行使与必红

| 判据 | 形态 | 必红样本（已实跑或构造） |
|---|---|---|
| 缺口 A target 值 | JVM 断言数值 | 改回 `messageBudget` ⇒ `forcedCompressLogTargetIsTheForcedBudgetNotTheSoftBudget` 红 |
| 缺口 B 原地收缩 | `shrunk=` 账行 + 二次请求字符量 | 删 `shrinkToCharCap` ⇒ `inPlaceShrinkResendsWhenNoMessageCanBeDropped` 红 |
| 缺口 C 第三态 | digest 字符串 | 落回 `result.digest` ⇒ `secondOverflowReportsPersistedDigest` 红 |
| 账行认领 | w55 rc=0 | 删 PROBE_FORMS 形态 ⇒ 认领逃逸红（W93 批A `47501873653` 实摔同型，本波断根） |
| G6 三条禁边 | selftest case | 删 FORBIDDEN_EDGES 三条边 ⇒ 对应 case 红（35/35 中逐条 PASS） |
| ③ 文本附件 | 真机 picker→chip→请求体 | 删 `rememberFilePicker` 接线 ⇒ 菜单无文本项、零附件 chip |

## 四、四闸门 + DET + 真机

| 闸 | 结果 |
|---|---|
| 0 门禁默认态 | 3b-ext 三路全 0 rc=0；端点 scanned 1564 / exempt 1354 / unregistered 0 rc=0；端点 selftest GREEN（g0） |
| 1 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 40762/42500、core-agent 6495/6500、feature-chat 3517/3520、G20 154、G12 183（g2） |
| 1b arch-guard selftest | **35/35 PASS（326s）**；三条 W89 补禁边首次入回归（g2b，已脱敏） |
| 2 fulltest | **998/0/0/0**（17 模块 + 1 登记豁免；g4） |
| 3 DET | 两轮真 clean 同 sha `5d841bcd…` / 68,610,218 B + 装机包拉回同值（pm install -r；本机 adb 不支持 install-create 三步法，如实登记） |
| 4 verify-manifests | 36 份 / 524 行 / ok=523 / selfref=1 rc=0（绿纸为后到件，由 late_anchor 登记不计入 MANIFEST） |

## 五、明确未做 / 边界
- 1M R4 / MCP ⛔vacuous / 4B 与第三方端点不测 / 停止三证未行使。
- W9-08 真机 400 未构成、device 侧零 `overflow_*` 账行（未触发非通过）。
- `sensitive_scan` 双实现统一、`gen-ci-runs` 窗口定级、`late_anchor` 假绿面收紧 —— ⓒ 缓 / 触发式，呈用户。
- W5-02 / W9-08 销账、ⓒ 逐条处置、`force` 开关语义 —— 销账权/裁决权在用户，本波不代裁。
- 截图未回灌；整段 logcat / 凭据 / 未打码账号字段 / 端点标识零回灌（deviceLogTail 仅判据行）。
