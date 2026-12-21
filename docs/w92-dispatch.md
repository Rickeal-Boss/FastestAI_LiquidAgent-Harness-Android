# W92 派单卡 — 分享授权面闭环 + 测试面板归属 + CI 差集断根

> 授权：用户本轮指令「读取记忆与上 3 波 handoff、OPEN 行，继续按前面的裁决计划执行；读四份审查人报告，深度分析并裁决分歧及方向；API 厂商节点多模型供测试（40rpm 免费端点，密钥留真机）；MCP 暂不测试仅理论推演；本地功能测试 + adb 调试，真机没问题推仓库；handoff 不把推断写成事实；收尾契约 + 交外审制品清单」。
> 基线 `main 719d0ba`（W91 批C tip）。本卡为本波裁决留痕；正文不含型号字面（端点标识纪律）。

---

## 〇、上轮未闭环项复核（W91 起固定节）—— 四份 W91 外审 10 条分歧 + 6 项随批

**规则**：每波开工前把上一份审查简报的 P1/P2 逐条列出，给「收 / 缓 / 不收 + 理由」。本节自 W91 起为派单卡固定节。

### A. 呈主理人线（P1-1 CI 披露链 / P1-2 ⓒ 到点预设 / P2-1..5）

| # | 项 | 裁决 | 理由 / 落地 |
|---|---|---|---|
| A1 | P1-1 批C tip 时序循环 + `--check-runs` 未进 CI | **收（A+B 合并，非二选一）** | 单靠「进 CI」物理不成立：同一次 run 内取不到自己。故 A = `build.yml` 现有 `Verify evidence manifests` step 内加 `gen-ci-runs.py` + `--check-runs`（**零新增 job**），输入 = **本波 head 的 API 实取列表**（不是「最近 30 条」快照）；B = 契约⑥ 增显式例外「最后一批纯 `.md` 提交自身 tip run 由下一波声明，机器判据列为未登记不算判红」。附带：`unit-tests` job 补 `permissions: actions: read` + step 级 `GITHUB_TOKEN` |
| A2 | P1-2 ⓒ 到点预设含「销案 / 删一条」 | **收** | 5 条 ⓒ 到点预设统一改「到点必须显式给 收 / 缓 / 不收 + 理由，并呈用户确认；**销案 / 删覆盖一律不自动执行**」；截止波 W94 不变 |
| A3 | P2-1 分享端到端未闭环 + 缺 `ClipData` | **收（代码面）** | `SandboxShare.kt` 补 `setClipData(ClipData.newUri(contentResolver, null, uri))`（label 传 null，不带文件名）；`grantRead` / `clipData` 抽成纯函数 `sandboxShareSpec` 由 JVM 单测钉死；chooser GRANT 位原样保留。**接收方读回字节仍不代裁**（真机 chooser 未弹，如实登记） |
| A4 | P2-2 `--rebuild-book` 一键豁免旁路 | **收（仅脚本侧）** | 重建必须显式 `--allow-new N`，与实算新增双键数不符 ⇒ rc=2 且**不写册**；CI 侧「册变更须带说明」**不收**（commit message 自由文本，机器判不了，写了是装饰） |
| A5 | P2-3 `(?-i:)` Python 版本耦合 | **收（仅声明）** | 脚本头 docstring 增「最低 Python ≥ 3.11」段；改写词条要动词表拼装 + selftest 双端，风险 > 一行声明 |
| A6 | P2-4 `LATE_START_RE` 散文误报面未写进契约 | **收** | 契约⑧ 增「台账 / 交接不得以 `late_anchor` 起首写散文」；**不加**「词后必须跟 `:`」白名单（会重开 W91 刚堵的「变体静默跳过」洞） |
| A7 | P2-5 时点标注与检索口径温差 | **收** | `gen-ci-runs.py` 抬头写死 `head` 列表 + `total_count` + `generated_at`；`scanned` 环境差写进限定 |

### B. 第四份外审（发现①②③ + W5-02/W9-08 处方）

| # | 项 | 裁决 | 理由 / 落地 |
|---|---|---|---|
| B1 | 发现① 测试面板裂缝 16/18（⛔） | **收（B 为主 + A 弱形态）** | 新建 `scripts/test-module-exemptions.txt`（机器可查：表内模块无 XML 只说明、表外模块 warning **且列出模块名**）；`:core-kernel` 补最小测试源集 `AgentPolicyTest`（4 条，有纯逻辑）；`:core-overlay` 走登记豁免（两文件全 Compose，`src` 下无 test 目录）。**表述纪律：差值已归属，覆盖仍缺** —— 不得写成「已解决覆盖问题」 |
| B2 | 发现② `ci_runs` 快照不含本波自己的 run | **收（落点从「改」改「建」）** | 现役树**没有** ci_runs 生成器（`scripts/` 全清单无）⇒ 外审「改一行查询参数」无落点；W92 新建 `scripts/gen-ci-runs.py`（按 head 过滤 + 排除当前 run + 无匹配 run 判故障） |
| B3 | 发现③ W5-02 / W9-08 连续零动作 | **不收（两条均证伪）** | **W5-02**：处方 `contextLimitHint() = 声明值 − maxOutputTokens` 在 `BudgetFormula.kt:35-40` 已实现且更强（`verifiedContextLength ?: contextLength` 再减，下限兜底窗口一半），`BudgetFormulaTest.kt:23-37` 已钉 995904 ⇒ 剩的只是真机超窗一次 400 未行使，属**永久边界**，改判并呈用户。**W9-08**：`RemoteLlmEngine.kt:69` 明写「CONTEXT_OVERFLOW 不在这里重试」、`OpenAiErrorFrame.kt` retryable=false、`GenerationRound.kt:314-320`「已吐正文不许叠加」⇒ 自愈需**内核新路径**，不是「一引擎级用例」 |
| B4 | 「TEXT_EXTENSIONS 同口径 / FileProvider 子树白名单」入 checklist | **收** | 本卡 §三.2 落为两条固定检查项 |

### C. 第二份外审（P2 白名单旁路 / G6 selftest / StrictMode）

| # | 项 | 裁决 | 理由 / 落地 |
|---|---|---|---|
| C1 | `--rebuild-book` 加机器约束 | **收** | = A4 |
| C2 | G6 三条禁边 selftest（W91 缓议、截止 W94） | **缓** | 触发信号 = arch-guard 因其他原因必改；本波未改 arch-guard 判据面（只改 fulltest/CI）⇒ 不触发。ⓒ 维持 |
| C3 | `fileFor` 在点击线程做 `canonicalFile`（StrictMode 风险） | **缓** | 注释已登记；本波不开 StrictMode 罚则 ⇒ 不改（改 suspend + IO 会动 `ToolsGraph` 接线，超本波文件域） |

### D. 第三份外审（归一口径交叉 / 畸形行覆盖率 / D 端点 / 七件拍板）

| # | 项 | 裁决 | 理由 / 落地 |
|---|---|---|---|
| D1 | 归一口径交叉用例 | **已收（W91）** | `test_register_late_anchor.py` 交叉用例在位 |
| D2 | 畸形行覆盖率声明 | **已收（W91）** | 验收物已写 |
| D3 | D 端点行使或降级 | **不收** | ⓐ/用户侧：不代裁 |
| D4 | 七件待字面集中拍板 | **呈用户** | §四 |

---

## 一、本波性质与范围

- **不开收口波**（C0-4 + U5 仍在）：3 条 P0 随功能车带走，2 条 P1 是零成本规则/判据硬化。
- **零新增挂账号、状态列零动、零 `W92-` 行**；`TOTAL_LINE_CAP 42500` 不动、阈值/模块数/CI job/G 编号零新增。
- 文件域：`feature-tools`（ClipData）、`core-kernel`（最小测试源集）、`scripts/`（豁免表 + gen-ci-runs + allow-new + fulltest 读表）、`.github/workflows/build.yml`（check-runs + 权限）、`docs/`（本卡/交接/验收物/台账 W92 段）。

## 二、P0 裁决（三项，本波必做）

1. **CI 差集断根**：`gen-ci-runs.py` 按 head 过滤产列表 → `register_late_anchor.py --check-runs` 判差集；`unit-tests` job 补 `actions: read` + `GITHUB_TOKEN`；契约⑥ 增例外。判据 = 无匹配 run ⇒ rc=1（判据未行使不放行）。
2. **测试面板归属**：豁免表 + `:core-kernel` 最小测试源集 + `fulltest.sh` 逐名比对（表外缺口列名）。
3. **ⓒ 五条改写**：到点必须显式给结论 + 呈用户；销案/删覆盖不自动执行。

## 三、功能与判据（用户字面 → 实现口径）

1. **④ 分享授权面**：`setClipData` + 纯函数 `sandboxShareSpec`；`grantRead`/`clipData` 恒 true 由单测钉；未知扩展名不猜。
2. **两条固定检查项**：① 复用同一份「什么是文本」白名单（预览与分享同口径）；② 越界靠配置表（FileProvider paths）不靠调用方自觉。
3. **不做**：③ 文件添加到对话框（`rememberFilePicker` 现役零调用点，接已有 picker + 能力闸门 + `AttachmentKind` 分流 ⇒ 后置 W93）；⑤ 会话管理（W3 前置）；⑦ 任务列表（`PlanUpdated` 零生产者）。

## 四、需用户裁决项（ⓓ，全部带截止波 + 到点预设）

| ID | 事项 | 截止波 | 到点预设 |
|---|---|---|---|
| W22-03 | journal / FreezeClock 二选一（顺延 19 波） | 用户给字面为止 | 维持顺延 |
| W5-02 | 端点清单读写失败链（代码面已闭，剩真机超窗 400 未行使） | 用户给字面为止 | **呈用户复核**：代码面已闭（`BudgetFormula.kt:35-40` 实证），是否改判真机面永久边界待字面；维持 OPEN、销账权在用户（W93 措辞订正：原写「改判」，性质变更属用户单点 W59 M1） |
| W9-08 | 400 CONTEXT_OVERFLOW 自愈闭环（需内核新路径） | 用户给字面为止 | 不做、维持 OPEN |
| W22-05 · W23-05 | 非对话模型两支合并 | 用户给字面为止 | 维持现状 |
| W22-02 · W23-02 | 注销 | 用户给字面为止 | 维持现状 |
| E4/③ | 文件添加到对话框 | W93 | 接已有 picker + 能力闸门 + 分流 |
| 沙箱归属 | per-session 隔离与否 | 用户给字面为止 | 全局单一 workspace（现役） |
| ⑤ 会话管理 | 批量/改名/置顶 | 用户给字面为止 | W96+ 单列 |
| 测试面板表述 | 豁免表是否可接受（不提高覆盖） | W92 交外审前 | 差值已归属，覆盖仍缺 |
| `actions: read` | 新增 job 级权限面 | W92 交外审前 | 仅读、job 级、不放宽顶层 |

## 五、四栏制

### ⓐ 永久边界（条件不成立，不得写成通过）
- 1M 满窗真压（R4）；MCP 端到端（`usesCleartextTraffic=false` 未解、0 server ⇒ ⛔vacuous）；二者「终局」表述；4B 不测；D 端点不代裁。

### ⓑ 已结案（裁决层关闭，不动状态列）
- ①② 应用内 md/HTML 源码预览（W91 追认现役，零代码）。

### ⓒ 条件触发钩子 + 跨波登记债（W92 改写：销案权归用户）
- **跨波登记债-1**：`--sync` 机械写三处｜截止 W94｜到点预设：**到点必须显式给 收 / 缓 / 不收 + 理由，并呈用户确认；销案 / 删覆盖一律不自动执行**。
- **跨波登记债-2**：`sensitive_scan` 双实现统一｜截止 W94｜到点预设：同上（「只做交叉用例」是建议不是预设结论）。
- **G6 三条禁边 selftest case**｜截止 W94｜到点预设：同上（净覆盖取舍需用户确认）。
- **G7 结构变异**｜截止 W94｜到点预设：同上（加一删一净 0 需用户确认）。
- **G24 新守卫 / G20 反向对账**｜触发信号 = 守卫脚本因其他原因必改｜到点预设：同上。

### ⓓ 待字面
见 §四。

## 六、判据与必红（本波）

| 判据 | 形态 | 必红样本 |
|---|---|---|
| `--allow-new` 旁路收窄 | rc=0/2 | 缺声明 ⇒ rc=2；声明≠实算 ⇒ rc=2 且不写册 |
| `gen-ci-runs` 按 head 过滤 | rc=0/1/2 | 排除当前 run 后无匹配 ⇒ rc=1；无 sha ⇒ rc=2 |
| CI 差集 | `--check-runs` rc=0 | 未登记 run ⇒ rc=1（`UNREGISTERED_RUN`） |
| 测试面板归属 | `fulltest` 输出 | 表外模块无 XML ⇒ warning 且列模块名 |
| 分享授权面 | `SandboxShareTest`（8 条） | `clipData`/`grantRead` 被删 ⇒ 第 6 条必红 |
| 端点标识（行级） | rc=0/1/2 | 注入新行 ⇒ 红；缺册/空扫 ⇒ rc=2 |

**EXPECTED_TESTS 同提交对账**：本波 Kotlin `@Test` 净增 **+12**（`SandboxShareTest` 8 + `AgentPolicyTest` 4），`build.yml` 同提交写 **990**。