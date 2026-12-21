# W98 派单卡 — 过渡修复波（大改之前）：判据纠偏 + 证据身份 + 隐私门断根

> 基线 `main e80514f`（W97 批F tip）。本波性质 = **过渡修复波**：为「大改」清障，不开功能车、不调上限、零销账、不触发 `release.yml`、不新增 G 编号、不新增 CI job。
> 输入 = 用户「深度分析吸收合理执行建议 + 裁决分歧及方向」+ 五份外审件（`呈主理人_W97深度审查-挂账分析与W98路线修补建议.md` / `W96-W97-深度审查与W98修补建议.md` / `harness-w8897-review.md` / `FastestAI-LiquidAgent-harness_W96-W97深度审查与挂账分析及W98路线建议_2026-12-06.md` / `W96-W97两波审查与裁决执行效果_20261206.md`）。
> 判定四态 ✅/⚠️/⛔/⛔vacuous。MCP 本波不测（⛔vacuous）。

## 〇、主理人裁决（分歧逐条给字面）

| # | 分歧 | 裁决 | 根因 |
|---|---|---|---|
| 裁1 | P1-1 四判定塌成 2 判定 + wire 同构 ⇒ 零收益，二选一 | **选 (A)：定性为「缓存意图位 / 可观测性账」**。删 `reuse` 措辞与「四判定全过走复用」表述；保留单一冷请求 + 多 reason 可观测账；未实现判定显式标 `NOT WIRED` | ① W98 是过渡波，真做复用（B）需放宽 D1「不复制 system/tools 快照」= 方向变更，销账权/裁决权在用户；② `ContextBudget.kt` 400/400 顶格，B 的 TTL/窗口/成本三判定无处落 ⇒ 违反「先拆后改」；③ (A) 零行为变更、可当波闭合，且把「文档强于代码」的偏差一次改平 |
| 裁2 | 外审三条 P1「采纳」与「转后续」并存（裁决↔派单卡断链） | **本波真补两条**：`--latest` carrier 常驻校验（棘轮式，W98 起生效、不回改冻结段）+ 证据件内容自扫（3b-ext 双反斜杠形态） | 断链本身是病根；「转后续」已连续两波被外审点名，本波是过渡波 ⇒ 正好清 |
| 裁3 | 四闸门证据 head 全指 W96 tip、无 `dirty=`；W97 无 DET/终态绿纸 | **本波立「干净树重跑 + 身份句」规矩**：代码批后在新提交上重跑四闸门另存纸，纸内必带 `head`/`dirty`；补 W97 终态绿纸与后到件四元组（不回改冻结件，按 `register_late_anchor` 立件） | 时点当终态已第五次；证据身份缺失使「数值属哪一版树」不可复核 |
| 裁4 | CI tip 循环「每波还债」 | **本波补 `47631170933` 表内行**；契约㉒ 改为「最后一批 tip 同波声明 + 按 W29 不累计」 | 递归不断根则每波首跑必红 |
| 裁5 | 路线无「项 → 具名截止波 → 到点值」表 | **本波落表**（见 §四），截止波具名（W99 / W100 / 大改波），不用 W98 | 外审两轮点名「无表难机械复核执行率」 |
| 裁6 | `core-chat-state` 包名仍 `feature.chat` | **不在本波做**：包名重命名跨 26 文件 + namespace + 2 处脚本路径 + 文档 2 处 ⇒ 属结构变更，与「过渡波零结构动」冲突 ⇒ 转**大改波**首件 | 过渡波不夹带结构变更（W96 已立「行为与搬家不混提交」） |
| 裁7 | `feature-settings` 余 48 / `core-context` 余 79 | **本波零 `.kt` 结构动**；`ContextBudget` 顶格 ⇒ 本波任何代码改动**只减行不增行** | 先拆后改；大改波再动 |
| 裁8 | 台账注记折叠（每 10 波） | **本波不做**：折叠会改 CLOSED 行 hash ⇒ 击穿行级双键白名单 ⇒ 转大改波并需用户字面 | 行级留痕 ≠ 销账；折叠属治理动作非修复 |

## 一、代码批（默认-off / 零行为变更 / 只减行不增行）

| # | 文件 | 改动 | 判别（须实跑） |
|---|---|---|---|
| A1 | `core-agent-loop/.../loop/EngineBackedSummarizer.kt` | ① 删 `reuse` 措辞：`summary cache=reuse mode=L2` → `summary cache=intent mode=L2 reason=<code>`；② `cold` 的 reason 由单一 `flag_off` 拆四码 `flag_off` / `no_usage` / `prefix_changed` / `empty_drop`；③ `buildInstruction(focus)` 非空分支补**转义 + 长度上限**（当前无转义无上限，属注入面）；④ KDoc 明写「本类只消费判定①，②③④ `NOT WIRED`」 | `EngineBackedSummarizerTest` 双分支断言改钉新账行；四码各一条必红（改回单码 ⇒ 红） |
| A2 | `core-agent-loop/.../loop/ContextBudget.kt` | `:107` 的 `reusePrefix` 布尔 → **传 reason 枚举**（不增行：把 `&&` 表达式换成 `when` 单表达式，净行数 ≤ 现状）；KDoc `:71` 的「四判定」降级为「①② 已接线 / ③④ `NOT WIRED`」 | `ContextBudgetTest` 新增**接线级**用例：端点声明 true + `usageEverObserved=false` ⇒ 必须恒冷且 `reason=usage_unobserved`；把 `&&` 改 `||` 必红（当前 998 全绿 ⇒ 空转） |
| A3 | `core-model/.../RemoteEndpoint.kt` | KDoc `:188-195` 四判定枚举与 A1/A2 统一为**一份**，未实现项标 `NOT WIRED` | 三处枚举字面一致（grep 比对） |
| A4 | `.github/workflows/build.yml` | `EXPECTED_TESTS: '998'` → 按 A2 新增用例数同步（只增不减，同提交对账） | CI 的 Reconcile step rc=0 |

**A 批硬约束**：`ContextBudget.kt` 必须 **≤400 行**（现 400 整）；`core-agent-loop` 模块 ≤3100（现 2946）；全仓 ≤42500（现 40829）；`@Test` 只增（新增具名用例，不再用「扩既有用例」塞分支 —— W97 的 998 守恒已反噬测试结构）。

## 二、隐私门批（P0，断根）

| # | 文件 | 改动 | 判别 |
|---|---|---|---|
| B1 | `scripts/w46-local-secret-gate.sh` | `GEN_RE` **并列**加一条「双分隔符」形态 `DBLSEP_RE`（盘符后恰好两个分隔符）⇒ 命中 JSON/日志转义形 `C:<bs><bs>Users<bs><bs>x`；不改 ① 的单分隔符语义（`https://` 仍不命中、`are:<bs>n<bs>nhello` 仍不命中） | `--selftest` 新增第十一态三探针（双反斜杠必 HIT / JSON 转义守卫必不 HIT / https 守卫必不 HIT）+ 两态 rc；任一态失败 ⇒ rc=1 |
| B2 | `evidence/raw/w96/g6_python_unittest_w96.txt` | **redact**：移除 Windows 用户目录绝对路径 + 用户名（W91 先例）；同步重生成 `MANIFEST_w96.txt` 与 `verify_manifests_w96_final.txt` 绿纸 | `verify-manifests --wave 96` rc=0；`check-anchors --verify-all` rc=0；全 `evidence/raw/**` 双反斜杠形态扫描 0 命中 |
| B3 | `AGENTS.md` §三 闸门链 | 本地闸门链**补两条**：`scripts/w55-probe-form-sync.sh` + `scripts/w46-local-secret-gate.sh`（含 3b-ext 形态自扫）；明写「凡 prose / commit message 出现的闸门数字必须有对应证据件」 | 命令可照抄执行、rc 可判 |

## 三、证据批（身份 + 终态绿纸）

| # | 件 | 要求 |
|---|---|---|
| C1 | `evidence/raw/w98/g1_archguard_w98.txt` 等四闸门纸 | **代码批提交后**在干净树重跑；纸内必带 `head = <sha40>` 与 `dirty = no` |
| C2 | `evidence/raw/w97/verify_manifests_w97_final.txt` / `check_anchors_w97.txt` / `ci_runs_w97.txt` | 补 W97 终态绿纸（**不回改 W97 冻结件**，按 `register_late_anchor.py` 立后到件四元组并登记台账） |
| C3 | `evidence/raw/w98/det_w98.txt` | DET 口径：删包重建两次比 sha + 装机包拉回；若本波无装机 ⇒ 如实降级写「本地工作树包、无 sha 复核」，**不得**写「装本波 clean 包」 |
| C4 | `evidence/raw/w98/device_log_tail_w98.txt` / `device_journal_tail_w98.txt` | 真机 deviceLogTail 过脱敏门 rc=0；**不回灌**整段 logcat / 截图 / 凭据 / 端点标识 / 账号字段 |

## 四、路线分档表（项 → 具名截止波 → 到点值）

| 路线项 | 截止波 | 到点值 |
|---|---|---|
| 第 0 车 A0（每次工具调用后治理 + 可重读路径） | 大改波 | 待大改波方案 |
| 第 0 车 A1（system 告知） | 大改波 | 待大改波方案 |
| 第 0 车 A2（host progress 状态块） | W99 | 维持现状 |
| 第 0 车 四条前置可见 reason | 大改波 | 待大改波方案 |
| 第 0 车 D3（竞态）/ D4（量纲）/ D8（接续）/ D6（role + `summary:` id） | 大改波 | 待大改波方案 |
| 第 1 车 B+ 六段概要 | 大改波 | 待大改波方案 |
| 第 1 车 `cache_invalidated` 拆三值 | 大改波 | 待大改波方案 |
| 第 1 车 8 条必红变异 | 大改波 | 待大改波方案 |
| 第 2 车 案 C（`AgentEvent.ContextCompressed` 回写） | 大改波 | 待大改波方案 |
| `SYSTEM→USER` 边界声明 | W99 | 维持现状 |
| 手动 B+ 受 `compressContext` 约束 | 大改波 | 待大改波方案 |
| 「从上一份 summary 接续」+ undo 重定义 | W99 | 维持现状 |
| D12 重启持久化 | 大改波 | 待大改波方案 |
| 端点管理 UI 开关（判定①可开） | 大改波 | 待大改波方案（`feature-settings` 余 48，须先下沉 MCP 两屏） |
| `core-context` 拆包 | 大改波（第 0 车不可选前置） | 先拆后改 |
| `core-chat-state` 包名 `feature.chat` → `core.chat.state` | 大改波（首件） | 机械重命名 |
| 台账注记折叠 | 大改波 | 需用户字面 |
| 发版 | W100 | UI 改后 |
| MCP 端到端 | — | ⛔vacuous（本波不测） |
| 1M 满窗真压（R4） | — | 永久不得写成通过 |
| 内核级 400 自愈真机面 | — | 条件触发 + 永久不得写成通过 |

## 五、边界与未做（如实）

- 默认 fail-closed 维持：本波不改 `supportsImplicitPrefixCache` 默认值（仍 false）⇒ 生产行为零变更。
- `ContextBudget.kt` 400/400 顶格 ⇒ 本波只减行不增行；`core-context` 拆包、`feature-settings` 加开关一律转大改波。
- 真机 L2 未触发（1M 档 + 工具截断）；MCP ⛔vacuous；4B / 第三方端点不测。
- 截图 / 整段 logcat / 凭据 / 端点标识 / 账号字段零回灌。
- 零新增挂账号、零 `W98-` 行、状态列 216/53/153/10 零动；销账权在用户。