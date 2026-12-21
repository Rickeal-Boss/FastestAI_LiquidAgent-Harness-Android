# W85 验收物 — 第 0 车收口波：W84 尾巴收净 / 审查器自账统一 / 后到件登记制度化

> 基线 `main 4909359`（W84 tip）。代码批 `21795f1` + `5303a9d`。现役仓 `harness-v2`。
> 本件为实测值 + 外审值 + 推断三标注；凡未实测的写「未行使」。

## 一、结论速览

| 面 | 结果 | 证据 |
|---|---|---|
| 契约⑧指路订正（A-1/P1-1） | **真收**：`handoff-wave84 §八⑧` 与 `w84-acceptance §一` 两行改指终态件 | 本波 grep 实证，证据件字节不动 |
| 后到件补锚点（A-2/P1-2） | **真收**：W84 两件 final 补 sha256/bytes/head 登记；契约⑩补后到件口径；差值判据 `14−12=2` | `evidence/raw/w85/late_anchors_w84_in_w85.txt` |
| 停止三证第 3 证回灌（A-3/P1-3） | **真收**：W85 真机新行回灌，改 W84 冻结件 | `device_log_tail_w85.txt`（`run cancelled: chars=0 rounds=1`） |
| g0 第五态带探针正控（A-5/P2-1） | **真收**：`GATE_SCOPE_INTERNAL` + 命中明细同现 | `g0_secret_gate_w85.txt` 态 5 |
| 变更报告批次（A-6/P2-2） | **真收**：本波六批 + W84 五批对照行 + 全波 summary | `changed_files_report_w85.txt` |
| verify-manifests 不变式（B-2/R4 建议 2） | **真修**：`rows == ok+bad+selfref` 断言（411==410+0+1），破坏判 rc=2 | `scripts/verify-manifests.py` + 单测正控（16/16） |
| check-anchors 展示层正斜杠（A-8/P2-5） | **真修**：OK 行 `docs\`→`docs/`，判定语义零变化，五元组逐值不变 | `scripts/check-anchors.py` + 实跑 32/24 |
| 端点跨波代称对照（A-9/P2-3） | **真收**：双轴登记，不据单一档位名跨波断同端 | `device_probe_w85.txt` 对照节 |
| 真机 | A/B/C 逐字 ✅（W85ECHO1/2/3）；停止三证（A 上行使，三证齐） | `device_probe_w85.txt` |
| 结构余量 | core-design 12600/12600、core-kernel 449/450、G12 183/200 未动 | `g2_arch_guard_w85.txt` |

## 二、改动面（逐文件）

| 文件 | 改动 | 行为影响 |
|---|---|---|
| `scripts/verify-manifests.py` | 新增不变式断言行 `rows == ok+bad+selfref` | 分桶逻辑改坏必 rc=2，不静默 |
| `scripts/check-anchors.py` | OK/MISMATCH 输出行 doc 路径展示层归一 POSIX `/` | 判定语义零变化，五元组逐值不变 |
| `scripts/tests/test_verify_manifests.py` | 新增 `test_row_bucket_invariant_all_real_manifests` | 全仓 26 份不变式正控，16/16 绿 |
| `docs/handoff-20261203-wave84.md` | 契约⑧指路改 `_final.txt` / 32/24 | 权威判据行与终态真值一致 |
| `docs/analysis/w84-acceptance.md` | §一 两行证据列改终态件；§3.1 判据命令订正 | 外审照跑不再 rc=1 |
| `docs/analysis/w83-acceptance.md` | §八 机械复核行改终态 32/24 | 时点值订正 |
| `docs/w85-dispatch.md` | 新增派单卡（四报告 12 项裁决 + 路线） | 裁决留痕 |

**零 `.kt` 改动、零 `@Test` 增删（958→958）、零阈值改动、零新增 Gradle 模块、零 CI job。**

## 三、判据（真修，逐件实测）

### 3.1 verify-manifests 不变式（B-2 / R4 建议 2）

- 新态：`summary` 六值满足 `rows == ok + bad + selfref`；全仓 26 份预核验逐份成立（`411 == 410 + 0 + 1`）。
- 反向必红：不变式破坏（模拟 rows 多 1）⇒ `FAULT` 行 + rc=2。
- 单测正控：`test_row_bucket_invariant_all_real_manifests` 遍历全仓真实清单，任一份破坏即红。
- `python -m unittest discover -s scripts/tests`：**16/16 OK**。

### 3.2 check-anchors 展示层（A-8 / P2-5）

- 改前：`OK   docs\06-deferred-ledger.md -> …`（反斜杠）。
- 改后：`OK   docs/06-deferred-ledger.md -> …`（正斜杠）；`summary: scanned=32 checked=24 ok=24 mismatches=0 empty=8` 逐值不变。
- `--selftest`：11 态 `SELFTEST_FAILS=0`。

### 3.3 gen-manifest 同源差值对账（A-2）

- `gen-manifest.py 84` 现态产 **14 行**，入仓 `MANIFEST_w84.txt` **12 行**，差值 **2 = 两件 final 后到件**（逐行 diff 实证）。
- 本波契约⑩补口径：清单为证据批时点快照，后到件另登记锚点；`gen-manifest` 现态产物允许比入仓清单多后到件。
- `gen-manifest.py 85` 产 13 行，与入仓 `MANIFEST_w85.txt` 逐字节同源；本波无后到件差（绿纸按 LATE_RE 排除）。

## 四、外审分歧裁决（12 项，全文见 `docs/w85-dispatch.md §二`）

| 类 | 数量 | 明细 |
|---|---|---|
| 改方向=是（采纳） | 10 | A-1 契约⑧指路 / A-2 后到件锚点 / A-3 停止第 3 证 / A-4 tip 第五笔声明 / A-5 g0 正控态 / A-6 变更报告批次 / A-7 四闸门双时点 / A-8 w83-acceptance 时点 + check-anchors 正斜杠 / A-9 跨波代称 / A-10 判据命令订正 |
| 否（维持） | 1 | B-1 3b-ext 受控占位符：维持纪律约束，不加扫描面窄化（W47/W82/W83 三波教训） |
| 最小采纳 | 2 | B-2 verify-manifests 不变式 / B-4 journal 每波固定行 |
| 登记悬置 | 3 | B-3 empty 分类 / B-5 代码波回座（W86）/ B-6 模块拆分（用户字面） |

## 五、守恒与闸门

| 闸 | 结果 |
|---|---|
| arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 40224/42500、core-design 12600/12600、core-kernel 449/450、G12 183/200 |
| arch-guard selftest | 31/31 PASS（261s，后台） |
| 门禁 selftest | GREEN `SELFTEST_FAILS=0` rc=0 |
| 门禁四态 + 第五态 | 默认 rc=0 / `PATHS=docs` rc=2 / `INTERNAL+PATHS` rc=0 / `INTERNAL` 空 rc=2 / **带探针正控 rc=0 + 命中明细保留** |
| fulltest | **958/0/0/0**（15 模块有结果；settings include 16 含 core-overlay 无测试源集） |
| verify-manifests | 26 份/411 行/ok=410/selfref=1/faults=0/backslash=31 rc=0（证据批时点）；绿纸 27 份/424 行/ok=423 rc=0 |
| check-anchors | 证据批时点 32/24/24/0/8；终态（收尾批后）见 `check_anchors_w85_final.txt` |
| Python unittest | 16/16 OK（W84 15 + W85 新增 1） |
| DET | 删包重编 `d3f25e58…` / 68,558,522 B，与 W83/W84 锚点及装机包逐字节一致 |
| 3b-ext | 门禁默认入口 rc=0（tracked/untracked/ignored 三路全 0）；g2/g3 归档抬头本机路径形态已脱敏为 `<workspace>` |

## 六、真机（Android 13 有线 adb，唤醒三步法，端点 A–C 代称）

- 端点 A（大模型档）：逐字 `W85ECHO1` ✅（2.9k in / 147 out）
- 端点 B（大模型档）：逐字 `W85ECHO2` ✅（1.8k in / 83 out）
- 端点 C（轻量档）：逐字 `W85ECHO3` ✅（1.4k in / 7 out）；本波逐字通过，W84 同档位固定输出（模型侧），两波代称体系不同名、不据此断同端。
- 停止三证（端点 A，长题面 inputChars=113）：UI 回「发送」/ journal `cancelled=true activeMs=17374` / 落盘日志 `run cancelled: chars=0 rounds=1`
- journal：166 行 / 83 对 / 0 未结算 / 0 孤儿（cancelled=true 10 / false 73）
- 跨波代称对照：以 probe 内「端点 + 档位」双轴为唯一真值源；型号名 / URL / provider 名不入制品。

## 七、CI（公开 API 四字段，curl 直连 + cache-busting）

- 推送 `4909359..19f4ffb`（四提交：两个代码批 + 证据批 + 收尾批）。
- **代码面交付锚 = `19f4ffb` Build `47124031879` success**（head_sha=`19f4ffb31dba…`，push；五 job 全 success）。
- **Secret 面 = `19f4ffb` Secret scan `47124031714` success**。
- 四字段：`47124031879` Build/completed/success/push/`19f4ffb`；`47124031714` Secret/completed/success/push/`19f4ffb`。
- 本波四提交同一 push ⇒ Build 覆盖全部代码改动；回填后的纯 `.md` 提交按 W29 只声明存在、不作交付锚。

## 八、绿纸锚点（本波）

| 字段 | 值 |
|---|---|
| 证据路径 | `evidence/raw/w85/verify_manifests_w85_final.txt` |
| git blob | `01a2a2c36623d3b83d47e0a61cdb684ca2dd3429` |
| 内容 sha256 | `e965f4566c94f624d04f9b2ac840ecd0965370779adbfda965ffcfa2ed192663` |
| 字节数 | **2497 B（LF blob 口径；工作树 CRLF 2526 B 不是锚点）** |
| 纸内 head | `72420258a06b18cce560014a8275faccf11ee4af`（证据批提交；取证时 HEAD） |
| summary | `manifests=27 rows=424 ok=423 bad=0 selfref=1 faults=0 backslash=31 rc=0` |

三处同值：本件 §七 / 台账 W85 段 / 交接 §八。
双命令：blob = `git hash-object <file>`；内容 sha256 = `git cat-file blob <blob> | sha256sum`。

## 九、未做 / 边界

- **未做**：`core-design` 模块级拆分（用户未给值）；`core-kernel` 二选一；发现 A；两版定版；MCP 端到端；1M 满窗；`retryMillis` 消费（A-9，登记观察）；显式 LENGTH 端到端（A-10，登记观察）；四闸门 selftest 生产入口推广（W84 已裁后续波）；empty 项分类（B-3，登记后续波）；3b-ext 受控占位符（B-1，复发再评）。
- **不写成通过**：MCP ⛔vacuous；1M R4 永久不得写通过；「测试全绿」≠「行为级必红已证」；`cancelled=true` 的 17.4s 结算时延不写成「秒断」。
- **证据字节冻结**：`evidence/raw/w79|w80|w81|w82|w83|w84/**` 本波零改动（仅新增 W85 目录 + 后到件锚点登记节）。
