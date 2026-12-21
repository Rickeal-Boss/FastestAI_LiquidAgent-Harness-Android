# W97 交接 — 上下文压缩 + 缓存命中改善（默认 fail-closed）

> 基线 `main 5fffeb7`（W96 批B tip）。本波 = 按总裁 me.txt 五条裁决推进「上下文压缩 + 缓存命中改善」（裁决全文见 `docs/analysis/w97-adjudication.md`）。
> 现役仓 `harness-v2`。开功能车：否（默认-off，零行为变更）。调上限：否。销账：否。推仓与 CI 状态见 §七。

## 一、本波做了什么（一段话）

按用户「读记忆 + 上波 handoff + OPEN 行 + 两份审查报告 + me.txt 裁决 + 真机日志 + 本地功能 adb 调试 + 真机没问题推仓 CI + 收尾契约 + 交外审制品清单」推进。**主车 = L2 摘要请求的缓存复用四判定可选开关**（落点限 `ContextBudget.prepare()` 的 L2 摘要请求；四条全过走复用、任一不过回落现役冷请求并落 ASCII reason `summary cache=cold reason=<code>`；会话级恒冷、不复制 system/tools 快照）。**默认 `supportsImplicitPrefixCache=false`（fail-closed）⇒ 行为与 W96 逐字节一致**。两份外审报告三条 P1（carrier NO_IDS 空分支 / g6 回灌本机路径 / 批B tip 未登记）已裁决采纳进第 0 车（常驻校验与 g6 内容自扫按裁决转后续波，本波只补 run）。Kotlin `@Test` 维持 **998**；Python 72；零新增 G 编号、零销账、上限零动。

## 二、裁决与代码（逐件实测）

| # | 项 | 改动 | 默认态 / 四态 |
|---|---|---|---|
| 1 | `RemoteEndpoint.supportsImplicitPrefixCache` | 新增布尔字段（判定①显式配置） | `false` = fail-closed ✅ |
| 2 | `EngineBackedSummarizer` | 新增 `supportsImplicitPrefixCache` 参 + `summary cache=reuse/cold reason=<ascii>` 账 + `buildInstruction(focus)` 外提提示词（`/compact [focus]` 钩子） | `false` ⇒ `cold reason=flag_off` ✅ |
| 3 | `ContextBudget` | `summarizerFactory` 增 `reusePrefix` 参；`activeCompressor` 计算 ①②④（端点字段 && usageEverObserved） | `false` ⇒ 冷 ✅ |
| 4 | 测试 3 文件 | `EngineBackedSummarizerTest` 扩 reuse/cold 双分支断言、`ContextBudgetTest` 修 lambda 签名 | @Test 998 守恒 ✅（C.3 同源 ⚠️） |

**四判定**：① 端点声明隐式前缀缓存 ② provider 已回报 usage ③ 主前缀本轮未变 ④ 被丢段非空（会话级恒冷 D1）。本波①由端点字段承载，②③④由 usage 观测 / 前缀稳定 / 被丢段非空近似（精确枚举待诊断原文，见 adjudication §五）。

**零新增挂账号、状态列零动、零 `W97-` 行；`LINE_CAPS` 与 `TOTAL_LINE_CAP 42500` 零动；零新增 G 编号 / CI job。**

## 三、未美化判据如实登记

1. **默认 fail-closed**：`supportsImplicitPrefixCache=false` ⇒ 恒冷请求 ⇒ 与 W96 行为逐字节一致，仅多一行 `summary cache=cold reason=flag_off` 账。
2. **真机 L2 未触发**：1M 档 char_budget≈133k、工具读大文件被截断 ⇒ 上下文峰值 ~25k token 未越触发线（`below_trigger` 正确，属工具截断非缺陷）；L2 `summary cache=cold` 路径由 JVM 998 单测直接断言（`EngineBackedSummarizerTest.collectsTextDeltasIntoSummaryText` 双分支）。
3. **W9-08 自愈未构成**：device 侧 `overflow_forced_compress`/`overflow_shrink_inplace` 0 命中；未触发≠通过；永久边界。
4. **MCP 未测**：⛔vacuous；1M R4 永久边界；4B / 第三方端点不测。
5. **截图 / 整段 logcat / 凭据 / 端点标识 / 账号字段零回灌**（deviceLogTail 过脱敏门 rc=0）。

## 四、账本与守恒

- 台账 **216 / 53 CLOSED / 153 OPEN / 10 CARRIED**（awk 实跑），段 71→**72**，零 `W97-` 行、不点名任何挂账 ID 字面。
- `check-row-annotations --latest` ⇒ W97 **OK NO_IDS** rc=0（走合法分支，不写 row-annotation-exempt 行）。
- Kotlin `@Test` **998**（零增删）；`fulltest` **998/0/0/0**（19 模块 + 1 登记豁免）；全仓 main **40826/42500**（core-agent-loop 2946/3100，单文件 ContextBudget 400=400）。
- `arch-guard` `PASS ok=27 vacuous=1 violation=0 fault=0`；`arch-guard-selftest` **37/37 PASS（352s）**。

## 五、四闸门 + 真机

| 闸 | 结果 |
|---|---|
| 1 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；40826/42500（`g1_archguard_w97.txt`） |
| 1b arch-guard selftest | **37/37 PASS（352s）**（`g1b_selftest_w97.txt`） |
| 2 fulltest | **998/0/0/0**（19 模块 + 1 登记豁免）（`g2_fulltest_w97.txt`） |
| 真机 | 7+ 次真实 run 全 settled 无崩溃；前缀 `changed=none` + `cached` 递增；`auto_compact=below_trigger` 正确（`device_log_tail_w97.txt` / `device_journal_tail_w97.txt`） |

## 六、四栏制边界

### ⓐ 永久边界（条件不成立不得写成通过）
- 1M 满窗真压（R4）；MCP 端到端（⛔vacuous）；内核级 400 自愈真机面（条件触发 + 永久不得写成通过）。

### ⓑ 已结案（裁决层关闭，不动状态列）
- ①② 源码预览；`--sync` / `sensitive_scan` 字面销案（不执行）。

### ⓒ 条件触发钩子 + 跨波登记债（本波不落，转后续波）
- `--latest` 常驻校验（P1-1）、g6 证据件内容自扫（P1-2）、core-context 拆包（裁4 前置）、端点管理 UI 开关（裁3）、check-anchors 终态重跑、P2 五项 —— 均按裁决转后续波/ⓓ。

### ⓓ 待字面（带截止波 + 到点值）
见 `docs/w97-dispatch.md` §四；本波不翻案。

## 七、推仓与 CI（公开 API 四字段）

**推送**：`5fffeb7..`（批A：缓存复用默认-off + 配置字段 + 提示词外提 + 收尾文档/证据）。CI 四字段在推送后由公开 API 实取并回填下表（不预判）。

| run id | workflow | status / conclusion / event | head | 归属 | 处置 |
|---|---|---|---|---|---|
| `47541943995` | Secret scan | completed / success / push | `5fffeb7` | **W96 批B tip** | **本波补表内行**（契约㉒；W97 首跑 BASE=批B tip，差集必抓） |
| `47629173451` | Build | completed / success / push | `acb8663` | W97 批A | 五 job 全 success（Assemble / Unit tests / Arch guard / Secret / Lint） |
| `47629173359` | Secret scan（独立） | completed / **failure** / push | `acb8663` | W97 批A | **波内一红如实**：新 `AgentLogStore` 行未登记 ⇒ w55 认领逃逸；批B 修 |
| `47629764347` | Build | completed / success / push | `445d35f` | W97 批B | 五 job 全 success |
| `47629764373` | Secret scan（独立） | completed / **failure** / push | `445d35f` | W97 批B | **波内一红如实**：裁决文档含设备序列号 ⇒ 3b-ext；批C 修 |
| `47629968596` | Secret scan（独立） | completed / **failure** / push | `f218169` | W97 批C（纯 .md，Build 0 run） | **波内一红如实**：selftest 证据件本机路径 ⇒ 3b-ext；批D 修 |
| `47630309888` | Secret scan | completed / success / push | `6c2bc79` | W97 批D | 独立 Secret scan 绿 |
| `47630309925` | Build | completed / **failure** / push | `6c2bc79` | W97 批D | **波内一红如实**：新 w97 证据件缺 MANIFEST ⇒ verify-manifests；批E 补 MANIFEST_w97 |
| `47630722057` | Build | completed / success / push | `464bb9d` | **W97 交付锚（批E）** | 五 job 全 success（Assemble / Unit tests / Arch guard / Secret / Lint） |
| `47630722070` | Secret scan | completed / success / push | `464bb9d` | **W97 交付锚（批E）** | 同 head 双绿 |

> **交付锚 = 批E `464bb9d`：Build `47630722057` success + Secret `47630722070` success，五 job 全 success（公开 API 四字段实取）。** 批A–D 各有一红（w55 / 序列号 / selftest 路径 / 缺 MANIFEST）均如实登记、逐批修复；批E 双绿收口。最后一批纯 `.md` 提交（§七回填）自身 tip run 由下一波声明（契约⑥/㉒）。
> 最后一批纯 `.md` 提交（§七回填）自身 tip run 由下一波声明（契约⑥）。

<!-- W97-CI-ANCHOR -->

## 八、收尾契约（一次性终止，W97 版）

继承 W96 ①–㉒全部条款；本波增量：
- ㉓ **默认 fail-closed 新字段**：新增能力开关一律默认 false，零行为变更，激活需用户显式配置（本波 `supportsImplicitPrefixCache`）。
- ㉔ **提示词外提单一来源**：摘要提示词外提为 `buildInstruction(focus)`，段头 ASCII（G16）、必需段检查与 Rejected 回落全保留、只影响摘要请求不进主请求 wire。
- 数字三处相等：交接 §四/§五、验收物、台账 W97 段，以当波机器输出为锚（契约⑯）。
- 契约㉒ 措辞：**本波补上一波 tip 表内行；自身 tip 由下一波补**（如实登记「仍为每波还债」）。

## 九、交给外部审查团队的制品 + 边界声明

**制品（含）**：① 本交接；② `docs/analysis/w97-adjudication.md`；③ `docs/06-deferred-ledger.md` W97 段；④ `evidence/raw/w97/` 全部件（g1_archguard / g1b_selftest / g2_fulltest / device_log_tail / device_journal_tail）；⑤ `docs/w97-dispatch.md` 派单卡；⑥ 代码 diff（RemoteEndpoint / EngineBackedSummarizer / ContextBudget + 3 测试文件）。

**制品（不含）——硬边界**：会话历史 / 凭据 / 端点标识（型号名、URL、provider 名）/ 设备型号 / 本机路径 / 私人图片 / 整段 logcat / 截图 /「建议下一链做什么」类前瞻指令。

**边界声明**：CI 结论见 §七；MCP ⛔vacuous；1M R4 永久边界；「未触发」≠「已通过」；行级留痕 ≠ 销账（本波零销账）；内核级 400 自愈真机面永久不得写成通过；上限零动；默认 fail-closed 零行为变更。