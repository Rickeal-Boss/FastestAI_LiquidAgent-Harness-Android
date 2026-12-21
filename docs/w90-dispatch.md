# W90 派单卡 — 代码修补波：锚点工具 CI 门禁 fail-closed 四联

> 基线 `main d5b7914`（W89 tip）。四份外审报告（深度线 / 莫斯线 / README 线 / 呈主理人线）分歧已裁决（§一）。方案席 spawn 遇 429（配额耗尽），按主理人铁律接手裁决与实现，不重试 spawn。

## 一、分歧裁决（四份外审逐条）

| # | 分歧 | 裁决 | 依据（`文件:行` / 实测） |
|---|---|---|---|
| 1 | 归一口径：深度线 P1-A「抽共享模块 + check-attr 覆盖 set+auto」 vs 维持两脚本各写 | **采纳共享模块**：新建 `scripts/_anchor_bytes.py`，`register_late_anchor.py` / `check-anchors.py` 同 import；`text ∈ {set, auto}` 归一、`binary` 不归一 | 实测 `.log`（`text: auto`）CRLF：register 6 B / `58055bdc…` vs check-anchors 4 B / `911169dd…`，分叉坐实；旧 `register_late_anchor.py:74` `endswith("text: set")` 漏 `auto` |
| 2 | 畸形行判红：呈主理人线 P0「含 late_anchor 字样但不完整匹配一律判红」 | **采纳但收紧判据**：改 key on 行首形态 `^\s*>?\s*late_anchor:\s*path=` + 不完整匹配 ⇒ BAD；**不用裸词** | 台账实测 14 行含裸词 `late_anchor`，其中 4 行是散文（`06-deferred-ledger.md:1293/1349/1355/1393`），裸词判据会误报；行首形态精确命中 10 行登记行 |
| 3 | `..` 跨段登记：呈主理人线 P2「归一化后判前缀」 | **采纳**：`os.path.normpath` + 显式禁 `..` 分量 | 实测 `register_late_anchor.py 89 "evidence/raw/w89/../w88/det_w88.txt"` rc=0 放行（纯 `startswith` 被穿越） |
| 4 | `check-anchors.py` 死代码 `blob_content()`（呈主理人线 P3） | **采纳删除** | `check-anchors.py:55` 定义后零调用点 |
| 5 | `AttachmentImporterTest.kt` 末尾无换行（呈主理人线 P3） | **采纳补 LF** | 实读末字节 `…\n}` 无尾换行 |
| 6 | W5-02 / W9-08 并车清账（README 线连续两波第一顺位） | **不并车**：W5-02 行级证据已「四跳全接且全有判据、子项闭合」，但销账权在用户（W59 裁决 M1 分层）；W9-08 出口判据（400 自愈失败路径串联）未满足，不做 | `06-deferred-ledger.md:84`（W5-02 自述闭合）、`:155`（W9-08 缺失败路径串联）；行级留痕 ≠ 销账 |
| 7 | W22-03 journal / FreezeClock 二选一（深度线「前提已消失应销账」 vs 项目方顺延 17 波） | **维持顺延、不代裁**：方向二选一属用户单点裁决权；「FreezeClock 已实现」≠「journal 侧出口判据已满足」，深度线核查不构成销账授权 | `06-deferred-ledger.md:436`；W59 裁决 M1 方向变更单点 |
| 8 | W22-05/W23-05 合并、W22-02/W23-02 注销 | **不合并/不注销**：同属方向项与历史制品，销账权在用户；本波只登记、不动状态列 | `:438/:461/:435/:458` |
| 9 | 结构专波必改面扩到 9 处（莫斯线 P1） | **采纳为派单卡模板纪律**，非本波代码改动 | W87→W89 的 G7 盲区教训制度化 |
| 10 | G24「文件读取必须有界」新守卫（深度线 P1） | **否决本波**：加新 G 编号破坏 28 条口径 + selftest 计数，违反 M3 冻结净 0；BoundedRead 已有 @Test 钉住，守卫化收益低 | W89 已 `BoundedRead.bytes` + 3 用例 |
| 11 | RUN_ID_RE 去掉长度耦合（深度线 P2） | **降级 P3 不修**：现有 run id 全 11 位 `4` 开头，巧合正确；改动无行为收益 | `register_late_anchor.py:45` |
| 12 | 变更报告缺失（呈主理人线 P1：W89 无 `changed_files_report_w89.txt`） | **采纳修订措辞**：收尾契约⑤改为「本波变更以 git diff 区间为准，不出独立变更报告件」，不补造历史件 | W89 handoff §八⑤ 与实物不符 |
| 13 | G6 三条新禁边 selftest 未钉（呈主理人线 P2） | **降级 P2 登记不修**：W89 已用临时树实跑证明三条禁边生效；selftest 加 case 增计数，M3 净 0 下不做 | `arch-guard-selftest.sh` 现有 32 用例 |
| 14 | G20 反向对账（深度线 P1） | **降级 P2**：新增判据面，M3 净 0；8 真孤儿属用户单点 | `arch-guard.sh` G20 现 149 ID |

## 二、W90 缺陷清单（按优先级）

### P0（本波主线，代码）
1. **归一口径共享化**：`scripts/_anchor_bytes.py`（新）+ 两脚本 import；`text:{set,auto}` 归一、`binary` 不归一。必红判据：CRLF `.py`/`.log` 两脚本 sha256 相等（unittest `SharedNormalizeTests` 4 条）。
2. **畸形登记行 fail-closed**：`register_late_anchor.py` 新增 `malformed_late_lines()`，行首形态命中但不完整 ⇒ BAD，`--verify` / `--verify-all` 均计入 bad。必红判据：DEADBEEF 畸形行 rc=1 + 散文 0 误判（unittest `MalformedLineTests` 3 条）。

### P1
3. **`..` 跨段拒登**：`normpath` 后判前缀 + 禁 `..` 分量。必红判据：`w89/../w88/x` rc=1（unittest `DotdotWaveTests` 2 条）。
4. **死代码删除**：`check-anchors.py` 删 `blob_content()`，`grep -c` 0 命中。
5. **变更报告措辞修订**：W90 收尾契约⑤按实物表述。

### P2（卫生）
6. `AttachmentImporterTest.kt` 补尾换行。

### P3（登记不修）
7. RUN_ID_RE 长度耦合 / G24 新守卫 / G6 三条禁边 selftest / G20 反向对账 —— 均登记为已知边界或条件钩子。

## 三、需用户裁决项（单列，本波不代裁）

- **W22-03** journal / FreezeClock 二选一（顺延 17 波）—— 到点预设：维持顺延，用户给字面则按字面覆盖。
- **W5-02 / W9-08** —— W5-02 出口判据（四跳写回 + 6 用例）在行级已满足，销账权在用户；W9-08 失败路径串联未闭合。
- **W22-05/W23-05 合并、W22-02/W23-02 注销** —— 方向项，用户单点。

## 四、四栏制边界（W90）

- ⓐ 永久边界：1M R4 / MCP vacuous / 4B 不测 / 终局表述 —— 维持。
- ⓑ 已结案：无新增。
- ⓒ 条件钩子：G24 新守卫（触发信号 = 下次守卫脚本因其他原因必改，加一条删一条净 0）；G6 三条禁边 selftest（同上）；G20 反向对账（同上）。
- ⓓ 待字面：W22-03 / W5-02 / W9-08 / W22-05·W23-05 / W22-02·W23-02 —— 均带截止波 + 到点预设（见 §三）。

## 五、一句话总判

W90 主线 = **把 W89 接入 CI 的锚点门禁从「值可信但入口有缝」收口到「fail-closed」**：四份外审收敛的三个真缝（text:auto 分叉 / 畸形行静默跳过 / `..` 跨段）一波断根，加两处卫生；挂账方向项一律不代裁。
