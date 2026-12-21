# W84 验收物 — 收口波：CI 全链回填 / 契约⑧终态执行 / 生成器入仓口径 / 描述句纪律

> 基线 `main 77fe18b`（W83 tip）。**代码批 `bb1df23`**。现役仓 `harness-v2`。
> 本件为实测值 + 外审值 + 推断三标注；凡未实测的写「未行使」。

## 一、结论速览

| 面 | 结果 | 证据 |
|---|---|---|
| CI 全链回填（P1-1） | **真收**：六 run 四字段，补 `2ed8d75` 二次红 + `77fe18b` 最终绿；推送行改七提交 | `w83-acceptance.md` §七、`handoff-20261203-wave83.md` §七 |
| 契约⑧终态执行（P1-2） | **真收**：tip 终态重跑 `check-anchors`，输出另立 `evidence/raw/w84/` | `check_anchors_w84_final.txt`（32/24；W85 订正：原指证据批时点件） |
| 绿纸三处同值 | **真收**：`w83-acceptance.md` 补绿纸锚点节 | `w83-acceptance.md` §八 |
| `entries` 口径（P2-2/P2-4） | **真修**：五元组（证据批时点 28/20；收尾批后终态 32/24） | `check_anchors_w84_final.txt`（终态；W85 订正指路） |
| `gen-manifest` 同源（P2-3） | **真修**：跑 83 产 11 行 == 入仓件逐字节 | `g5_verify_manifests_w84.txt` + 本件 §二 |
| `w82-dispatch` 矛盾句（P2-1） | **真收**：矛盾括注删除 | `docs/w82-dispatch.md` :142 |
| U3 逐字（深度线 P2-3） | **部分**：标注「脱敏转述」，不回写 provider 字面 | `docs/w83-dispatch.md` §一 |
| 3b-ext 白名单（深度线 P3-3） | **否决**：改收尾契约 ⑨/⑩（描述写形态名 + docs 预检） | 本交接 §八 |
| 真机 | A 逐字 ✅ / B 逐字 ✅ / C 固定输出 ⛔ 模型侧；停止三证（A 上） | `device_probe_w84.txt` |
| 结构余量 | core-design 12600/12600、core-kernel 449/450、G12 183/200 未动 | `g2_arch_guard_w84.txt` |

## 二、改动面（逐文件，脚本生成口径）

| 文件 | 改动 | 行为影响 |
|---|---|---|
| `scripts/gen-manifest.py` | 新增 `LATE_RE`（排除清单自身 + 绿纸），`--with-late` 显式包含；docstring 同步 | 照跑产物 == 入仓清单（11 行）；旧版 13 行 |
| `scripts/check-anchors.py` | summary 五元组 `scanned/checked/ok/mismatches/empty` | 读者可从 summary 复核实际校验面；`checked == ok + mismatches` |
| `docs/w82-dispatch.md` | 风险坑第 5 条删矛盾括注 | 与 A-12 / §3.4 订正一致 |
| `docs/analysis/w83-acceptance.md` | §七 CI 全链回填；新增 §八 绿纸锚点节 | 三处同值恢复 |
| `docs/handoff-20261203-wave83.md` | §七 推送行七提交 + 六 run | 文档不再停在中间态 |
| `docs/w83-dispatch.md` | U3 逐字栏标「脱敏转述」 | 体例守恒（逐字被加工须声明） |

**零 `@Test` 增删**（958→958）、**零阈值改动**、**零新增 Gradle 模块**、**零 CI job**。

## 三、判据（真修，逐件实测）

### 3.1 `gen-manifest.py`（P2-3 根因）

- 旧态：目录里有什么写什么 ⇒ 跑 `gen-manifest.py 83` 产 **13 行**（多清单自身 + 绿纸），与入仓 `MANIFEST_w83.txt` 的 11 行不同源。
- 新态：默认 **11 行，与入仓件逐字节 `diff` 为空**；`--with-late` 13 行保留诊断面。
- 判据：`diff <(tail -11 <生成产物>) <(tail -11 MANIFEST_w83.txt)` rc=0（W85 订正：原命令把含 5 行 header 的生成输出与 body 直比、实跑 rc=1 属命令错误非工具缺陷；W84 同源性已由逐字节 body diff 实证）。

### 3.2 `check-anchors.py`（P2-2/P2-4 两次遗留）

- 旧态：`summary: entries=28 mismatches=0`，但逐条只有 20 条 OK —— 8 个「四元组全空」的登记形态被 `continue` 却计入 entries。
- 新态：证据批时点 `summary: scanned=28 checked=20 ok=20 mismatches=0 empty=8`；收尾批登记 W84 绿纸后终态 `scanned=32 checked=24 ok=24 mismatches=0 empty=8`。
- 反向必红：head 改一位 ⇒ `mismatches=1` + `head 不符：登记 …`（已还原）。
- `--selftest`：11 态 `SELFTEST_FAILS=0`（单独出件，不与全量混装）。

### 3.3 `w82-dispatch.md` :142

- 旧句：「…会静默少算（R1 的 4079 即此类错误的可疑来源）」。
- 新句：保留 xargs 口径纪律 + 「W83 订正（A-12）：`liquid/` 实测 4079 行，本条早期版本把外审 4079 疑为分批坑产物的说法不成立」。

## 四、CI 全链（六 run 四字段，curl 直连 + cache-busting）

| run id | head | workflow | 结论 |
|---|---|---|---|
| `47029368166` | `dd57a26` | Build | success（五 job） |
| `47029368388` | `dd57a26` | Secret | **failure**（3b-ext 台账描述句） |
| `47031185841` | `c22206b` | Secret | success |
| `47032471973` | `2ed8d75` | Build | success（代码终态） |
| `47032472023` | `2ed8d75` | Secret | **failure**（第二次，step 6） |
| `47033099367` | `77fe18b` | Secret | success（八步全绿，最终） |

- `253756d` 无独立 run：与 `77fe18b` 同批推送，push head=`77fe18b`；按 W29 只声明存在。
- 推送行订正：`1d7d8f7..77fe18b`（**七提交**）。
- 口径：最终 Secret 绿 = `47033099367` @ `77fe18b`；文档不得停在 `c22206b` 中间态。

## 五、守恒与闸门

| 闸 | 结果 |
|---|---|
| arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 40224/42500、core-design 12600/12600、core-kernel 449/450、G12 183/200 |
| arch-guard selftest | 31/31 PASS（329s） |
| 门禁 selftest | GREEN `SELFTEST_FAILS=0` rc=0 |
| 门禁四态 | 默认 rc=0 / `PATHS=docs` rc=2 / `INTERNAL=1+PATHS=docs` rc=0+标记 / `INTERNAL=1` 空 rc=2 |
| fulltest | **958/0/0/0**（15 模块有结果；settings include 16 含 core-overlay 无测试源集） |
| verify-manifests | 25 份/399 行/ok=398/bad=0/selfref=1/faults=0/backslash=31 rc=0 |
| check-anchors | 证据批时点 `scanned=28 checked=20 ok=20`；终态 `scanned=32 checked=24 ok=24` |
| Python unittest | 15/15 OK |
| DET | 删包重编 `d3f25e58…` / 68,558,522 B，与 W83 锚点逐字节一致 |

## 六、真机（Android 13 有线 adb，唤醒三步法，端点 A–C 代称）

- 端点 A：逐字 `W84ECHO1` ✅（1.8k in / 60 out）
- 端点 B：逐字 `W84ECHO2` ✅（1.8k in / 136 out；W83 同端固定输出，本波复测通过 —— 端点行为波动，非 app 变更）
- 端点 C：固定输出 `This is the final answer`（1.4k in / 6 out）⛔ **模型侧**
- 停止三证（端点 A）：UI 回「发送」/ journal `cancelled=true` activeMs=18293 / 落盘日志 `run cancelled: chars=3750 rounds=1`
- 停止失败样本：端点 C 上 7 次尝试因该端固定 6 token、1–10s 自然结束而未产生 `cancelled=true`（测试构造不成立，非路径缺陷）
- journal：160 行 / 80 对 / 0 未结算 / 0 孤儿（true 10 / false 70）

## 七、绿纸锚点（本波）

| 字段 | 值 |
|---|---|
| 证据路径 | `evidence/raw/w84/verify_manifests_w84_final.txt` |
| git blob | `3da32fcbb722416f4a665782480a5a38e5b8c32d` |
| 内容 sha256 | `70501e76867d8929b3272e1c38b6fc2a3489be5dec109603e0b3efd2f170cef7` |
| 字节数 | **2411 B（LF blob 口径）** |
| 纸内 head | `8611af634aab9f1c123418adefae5714273292e0`（证据批提交） |
| summary | `manifests=26 rows=411 ok=410 bad=0 selfref=1 faults=0 backslash=31 rc=0` |

三处同值：本件 §七 / 台账 W84 段 / 交接 §八。

## 八、未做 / 边界

- **未做**：`core-design` 模块级拆分（用户未给值）；`core-kernel` 二选一；发现 A；两版定版；MCP 端到端；1M 满窗；`retryMillis` 消费；显式 LENGTH 端到端；四闸门 selftest 生产入口推广。
- **不写成通过**：MCP ⛔vacuous；1M R4 永久不得写通过；端点 C 逐字 ⛔（模型侧）；`cancelled=true` 的 18.3s 结算时延不写成「秒断」。
- **证据字节冻结**：`evidence/raw/w79|w80|w81|w82|w83/**` 本波零改动（`device_probe_w83.txt` 型号名残留登记不回改）。
