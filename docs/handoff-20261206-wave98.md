# W98 交接 — 过渡修复波（大改之前）：判据纠偏 + 证据身份 + 隐私门断根

> 基线 `main e80514f`（W97 批F tip）。本波性质：**过渡修复波**（用户字面「W98 为大改之前的过渡修复波」）。
> 不开功能车 / 不调上限 / 零销账 / 不触发 `release.yml` / 零新增 G 编号 / 零新增 CI job。
> 现役仓 `harness-v2`。MCP 本波 ⛔vacuous（用户明示不测）。推仓与 CI 状态见 §七。

## 一、本波做了什么（一段话）

按用户「读记忆 + 上波 handoff + OPEN 行 + 五份外审件 + 深度分析吸收合理建议 + 裁决分歧及方向 + 本地编译 + 真机 adb 调试 + 没问题推仓 CI + 收尾契约 + 交外审制品清单」推进。**主车 = W97 遗留 P1-1 定性收口**：按主理人裁1 选 (A)「缓存意图位 / 可观测性账」，删 `cache=reuse` 措辞、cold reason 拆可用码、③④ 显式标 **永久 `NOT WIRED`**（不设码 ⇒ 否则用缩微 vacuous 修 vacuous），并补 `ContextBudget` **接线级**回归用例（W97 的空白：把 `&&` 改 `||` 时 998 全绿）。同波清三条外审 P0（g6 证据件本机路径 / 3b-ext 双分隔符形态本地+CI 两端分叉 / carrier NO_IDS 空分支短路）与审查席自查三 P0（11b 哨兵打空气 / CI 3b-ext 未同步 / w55 认领基线失配）。Kotlin `@Test` **998 → 1002**；Python 72；上限零动。

## 二、裁决与代码（逐件实测）

| # | 项 | 改动 | 默认态 / 四态 |
|---|---|---|---|
| 1 | `EngineBackedSummarizer` | 删 `cache=reuse` ⇒ `cache=intent mode=L2`（意图位）；cold reason 拆 `flag_off` / `usage_unobserved`；`buildInstruction(focus)` 补 C0 剔除 + 200 上限；KDoc 写「③④ `NOT WIRED`」 | 默认 `cold:flag_off` ✅ |
| 2 | `ContextBudget` | `:107` 布尔 ⇒ 单行 if/else if/else 传 ASCII 码（净 0 行）；`observeCompressedPrefix` 合并进 `observePrefix(logInfo)` 腾 8 行 | **400 → 398** ✅ |
| 3 | `RemoteEndpoint` KDoc | 四判定统一一份，③④ 标永久 `NOT WIRED` + 时点/层级错位根因 | 零行为变更 ✅ |
| 4 | `DiagnosticLogSink` | `PROBE_FORMS` `cache=reuse` ⇒ `cache=intent`（写点仍 1 处） | `EXPECTED_CLAIMS` 19 不变 ✅ |
| 5 | 测试 +4 | 默认 `cold:flag_off` / `intent` 非 `reuse` 反向断言 / `usage_unobserved` 专用码 / **接线级** | @Test **1002** ✅ |

**③④ 为何不设码**：③ 主请求前缀本轮未变 —— `observePrefix` 在 `prepare` 早期已把 `lastFingerprint` 覆盖为本轮值 ⇒ 之后 `changedLabel()` 恒 `none`（**时点错位**）；④ 被丢段非空 —— 被丢段由 `LayeredContextCompressor` 在 L1 切点之后产生，摘要器工厂在那之前被调用（**层级错位**）。两条都**永久 `NOT WIRED`**，设码即两个恒不命中分支 = ⛔vacuous 缩微版，与 W97 P1-1 同病。解锁点 = `core-context` 拆包（大改波）。

## 三、隐私门与守卫（P0）

1. **g6 redact**：`evidence/raw/w96/g6_python_unittest_w96.txt` 第 3 行本机用户目录形态 ⇒ `<workspace>`；重生成 `MANIFEST_w96`（10 rows）+ 绿纸（3523 B / blob `ef2a6e4f…`）；台账 W96 段与 handoff-20261206-wave96 四元组按新值重登记（旧值不追改，仅说明替换关系）。
2. **3b-ext 双分隔符**：`scripts/w46-local-secret-gate.sh` `GEN_RE` 并列加 `DBLSEP_RE`（盘符后恰好两个分隔符）；`.github/workflows/secret-scan.yml` 同步同一正则 ⇒ **本地↔CI 五条正则逐字 SAME**（PATH/DBLSEP/UNC/MNT/USR）。
3. **第十一态三探针 + 正控**：11a 双反斜杠必 HIT / 11b JSON 转义必 MISS / 11c https 必 MISS；字节数前置断言（11b < 15 ⇒ SELF_FAULT）+ loose `[\\/]+` 正控（否则判哨兵空转）。
4. **carrier 常驻校验**：`standing_check()` 键来自脚本内固定常量、与段正文解耦 ⇒ NO_IDS 不再短路；四件事全只读、反向断言只对当前波号 ⇒ W95/W96/W97 冻结段零影响。
5. **`AGENTS.md` §三**：本地闸门链补 `w55` / `w46` / `verify-manifests`；新增两条硬纪律（闸门数字必须有证据件 / 四闸门纸必带 `head`+`dirty`）。

## 四、未美化判据如实登记

1. **L2 `summary cache=` 真机 0 条**：1M 档 + 工具截断 ⇒ 上下文峰值 ~3k token，未越触发线 ⇒ ⛔vacuous（由 JVM 1002 单测断言，不写成真机通过）。
2. **DET 已补跑 PASS**：删包重建两次 + 装机包拉回，三次 sha 逐字节相同 `53613b85…` / 68,610,218 B（`det_w98.txt`）。
3. **MCP ⛔vacuous**（用户明示不测）；1M R4 永久边界；内核级 400 自愈 device 侧 0 账行（未触发 ≠ 通过）。
4. **截图 / 整段 logcat / 凭据 / 端点标识 / 账号字段零回灌**（deviceLogTail 仅固定形态账行，过脱敏门 rc=0）。
5. **`arch-guard-selftest` 本机已补跑 37/37 PASS（301s）**；`w46 --selftest` 全量 GREEN rc=0（含第十一态 11a/b/c + loose 正控）。

## 五、四闸门 + 真机

| 闸 | 结果 |
|---|---|
| 1 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`，全仓 **40867/42500**（`g1_archguard_w98.txt`，`head = 10a5588…`，`dirty = no`） |
| 1b arch-guard selftest | **37/37 PASS（301s）rc=0**（`g1b_selftest_w98.txt`）；第十一态另由 `w46 --selftest` 全量 GREEN rc=0 覆盖（`g3_w46_selftest_w98.txt`） |
| 2 fulltest | **1002/0/0/0**（19 模块 + 1 登记豁免）（`g2_fulltest_w98.txt`） |
| 真机 | 多轮 run 全 settled 无崩溃（tools=0 / tools=2 两支）；`changed=none` / `changed=HISTORY→none`；`cached=…(cumulative)` 递增；`auto_compact=below_trigger` 正确（`device_log_tail_w98.txt` / `device_journal_tail_w98.txt`，185 settled） |
| 终态绿纸 | `verify-manifests` **40/562/561 OK/selfref=1/rc=0**；`check-anchors --verify-all` **45/45**；`register_late_anchor --verify-all` **33/33** |
| DET | **PASS**：删包重建两次 + 装机包拉回，三次 sha 逐字节相同 `53613b85…` / 68,610,218 B（`det_w98.txt`） |

## 六、四栏制边界

### ⓐ 永久边界（条件不成立不得写成通过）
- 1M 满窗真压（R4）；MCP 端到端（⛔vacuous）；内核级 400 自愈真机面（条件触发 + 永久不得写成通过）。

### ⓑ 已结案（裁决层关闭，不动状态列）
- ①② 源码预览；`--sync` / `sensitive_scan` 字面销案（不执行）。

### ⓒ 条件触发钩子 + 跨波登记债（本波不落，转后续波）
- `core-context` 拆包（大改波第 0 车不可选前置）、端点管理 UI 开关（`feature-settings` 余 48，须先下沉 MCP 两屏）、D12 重启持久化、host progress（W99）、`SYSTEM→USER`（W99）、「从上一份 summary 接续」+ undo（W99）、台账注记折叠（需用户字面）—— 均按裁决转后续波/ⓓ。

### ⓓ 待字面（带截止波 + 到点值）
见 `docs/w98-dispatch.md` §四「路线项 → 具名截止波 → 到点值」表；本波不翻案。

## 七、推仓与 CI（公开 API 四字段）

**推送**：`e80514f..`（批A 判据纠偏 → 批B 隐私门 → 批C carrier → 批D 文档 → 批E 审查席 P0 → 批F/G 证据 → 批H 台账/交接）。CI 四字段由公开 API 实取并回填下表（不预判）。

| run id | workflow | status / conclusion / event | head | 归属 | 处置 |
|---|---|---|---|---|---|
| `47631170933` | Secret scan | completed / success / push | `e80514f` | **W97 批F tip** | **本波补表内行**（契约㉒；W98 首跑差集必抓） |
| `47650314944` | Build | completed / success / push | `49dd550` | **W98 交付锚（批I）** | 五 job 全 success（Assemble / Unit tests / Arch guard / Secret / Lint） |
| `47650314934` | Secret scan（独立） | completed / success / push | `49dd550` | **W98 交付锚（批I）** | 同 head 双绿 |
| `47650806561` | Secret scan | completed / success / push | `58d9183` | 批J 纯 .md tip | `paths-ignore` 既定口径（Build 0 run） |
| `47650885989` | Secret scan | completed / success / push | `6cd7fe1` | 批K 纯 .md tip | 同上 |
| `47651161813` | Secret scan | completed / success / push | `7ee685f` | 批L 纯 .md tip | 同上（W98 批N 补表；CI 差集实抓） |
| `47654005378` | Secret scan | completed / success / push | `00f65cb` | 批N tip | 同 head；批N Build `47654005259` **failure**（check-runs 差集未登记批L tip） |
| `47654672333` | Secret scan | completed / success / push | `356c028` | 批O tip（CI 真修复） | 纯 .md ⇒ Build 0 run（paths-ignore 既定口径） |
| `47655149927` | Build | completed / success / push | `265a692` | **W98 最终交付锚（批P）** | 五 job 全 success（Assemble / Unit tests / Arch guard / Secret / Lint） |
| `47655149932` | Secret scan（独立） | completed / success / push | `265a692` | **W98 最终交付锚（批P）** | 同 head 双绿 |

> **最终交付锚 = 批P `265a692`：Build `47655149927` success + Secret `47655149932` success，五 job 全 success（公开 API 四字段实取）。**
> 波内两红如实登记并逐批真修：① 批N `00f65cb` Build `47654005259` **failure**（Unit tests 的 `Verify evidence manifests`：差集抓到批L tip `47651161813` 未登记）⇒ 批O 补表 + 契约㉒ 改同波声明；② 批I `49dd550` 为中途交付锚（Build `47650314944` + Secret `47650314934` 双绿）。批P 复验双绿收口。
> **契约㉒ 修订（W98 起）**：最后一批 tip 的 run **同波声明**——推送后由公开 API 实取并回填本表；不再「留给下一波」。仍按 W29 口径：纯 `.md` 提交 Build 0 run 是 `paths-ignore` 既定口径，只声明不累计、不宣称 tip 双绿。

<!-- W98-CI-ANCHOR -->

## 八、收尾契约（W98 版）

继承 W97 ①–㉔全部条款；本波增量：
- ㉕ **定性优先于功能**：W97 遗留的「四判定」在定性前不得再接任何功能（本波选 (A) 并落地）。
- ㉖ **③④ 永久 `NOT WIRED`**：未接线判定**不设 reason 码**（设码 = 恒不命中 = vacuous），解锁点 = `core-context` 拆包。
- ㉗ **本地↔CI 正则单源**：3b-ext 形态段两处必须逐字 SAME（本波 `PATH/DBLSEP/UNC/MNT/USR` 五条 SAME）。
- ㉘ **负向哨兵必须带正控**：任何「必须不命中」断言须配一条「放开形态必 HIT」的正控 + 字节数前置断言，否则视为空转。
- 数字三处相等：交接 §四/§五、验收物、台账 W98 段，以当波机器输出为锚（契约⑯）。

## 九、交给外部审查团队的制品 + 边界声明

**制品（含）**：① 本交接；② `docs/w98-dispatch.md` 派单卡；③ `docs/06-deferred-ledger.md` W98 段；④ `evidence/raw/w98/` 全部件（g1_archguard / g1b_selftest / g2_fulltest / g3_w46_selftest / det / device_log_tail / device_journal_tail / mutation / MANIFEST / 终态绿纸 / check_anchors）；⑤ `evidence/raw/w97/` 补齐四件（终态绿纸 / check_anchors / ci_runs）；⑥ 代码 diff（EngineBackedSummarizer / ContextBudget / RemoteEndpoint / DiagnosticLogSink + 2 测试文件 + 3 脚本 + 2 workflow + AGENTS.md）。

**制品（不含）——硬边界**：会话历史 / 凭据 / 端点标识（型号名 / URL / provider 名）/ 设备型号 / 本机路径 / 私人图片 / 整段 logcat / 截图 /「建议下一链做什么」类前瞻指令。

**边界声明**：CI 结论见 §七；MCP ⛔vacuous；1M R4 永久边界；「未触发」≠「已通过」；行级留痕 ≠ 销账（本波零销账）；内核级 400 自愈真机面永久不得写成通过；上限零动；默认 fail-closed 零行为变更；`arch-guard-selftest` 本机已补跑 37/37 PASS；`w46 --selftest` 全量 GREEN。