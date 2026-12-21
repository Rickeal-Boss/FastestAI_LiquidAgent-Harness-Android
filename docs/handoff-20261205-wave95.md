# W95 交接 — 结构专波：两模块下沉（`:core-agent-loop` / `:core-chat-state`）

> 基线 `main 6c51332`（W94 批J tip）。本波 = 四条字面裁决的落地（见 `docs/w95-dispatch.md` §〇）：
> **结构专波**一次完成两处下行拆分 + W94 遗留 P1-2 随批修；不开功能车、不开纯登记波。
> 现役仓 `harness-v2`。推仓与 CI 状态见 §七。

## 一、本波做了什么（一段话）

按用户「读记忆 + 上波 handoff + OPEN 行 + 四份 W94 审查报告、深度分析裁决分歧及方向、API 节点单模型供测试（40rpm 免费端点、密钥留真机）、MCP 暂不测试仅理论推演、本地功能测试 + adb 调试、真机没问题推仓、handoff 不把推断写成事实、收尾契约 + 交外审制品清单」推进。**主车（结构专波）**：`core-agent` 6495/6500（余 5）⇒ `loop/` 17 文件 2683 行 + `AgentRunner`/`AgentRunnerCancel` 224 行下沉 `:core-agent-loop`（实占 2912，上限 400/3100）；`feature-chat` 3517/3520（余 3）⇒ 运行状态层 7 文件 1371 行下沉 `:core-chat-state`（实占 1379，上限 500/1500）。**拆分参数订正**：`AgentRequest.kt` 留在 `:core-agent`（`AgentPromptComposer` 引用；随门面搬走会形成回环）。**7 处必改面一次过**：`MODULES` 18→20 + `settings` include 18→20（面1）、`LINE_CAPS` 仅新增两条/既有 18 条一字不动（面2）、`MAIN_PATHS`（面3）、`CJK_SCAN_PATHS`（面4）、`FORBIDDEN_EDGES` 20 行 + 两条回环禁边（面5）、selftest `preflight()` 与 `AGENT_RUNNER`/`m_g23` 路径（面6）、**第 7 项扫描面** = G9 扩为五方一致 + 逐模块「在各扫描面存在」断言。另同步 `01-architecture.md` 两表与拓扑块、`AGENTS.md` 模块表、`w55` 两处写点路径、`check-row-annotations` 的 `--latest` 与「段 + 派单卡」载体形态（W94 收尾写错波次的断根）。**P1-2 随下沉同批修**：`forcedCap` 先减 system 份额再传给 `shrinkToCharCap`；既有 `inPlaceShrinkResendsWhenNoMessageCanBeDropped` 的 system 改 40k 字符作判别形态（不新增 @Test，保 998）。Kotlin `@Test` 维持 **998**；Python unittest **72**。

## 二、四条裁决与 W94 遗留处置

| # | 裁决 | 落地 |
|---|---|---|
| ① | W9-08 不销账；真机面改判「条件触发 + 永久不得写成通过」（R4 句式），与 W5-02 同裁；状态维持 OPEN + 结案注记，**行内不追加第 4 段注记** | 结案注记只落台账 W95 段 + `docs/w95-dispatch.md` §三；两行状态列零动；`check-row-annotations` 判据改为支持「段 + 派单卡」载体（带 carrier 存在性校验） |
| ② | 两触顶模块同一结构专波拆；7 处必改面；`LINE_CAPS` / `TOTAL_LINE_CAP 42500` 不动；W16-03 维持 OPEN；出口 G2 violation=0 + 998 + 35/35 + 单向边 | 见 §一/§三/§六；挂账状态列零动 |
| ③ | 剩余处置照 W94（收 12 / 缓 7 / 不收 1 不再翻案）；`--sync` 与 `sensitive_scan` 字面销案，不自动执行 | 两项归 ⓑ 裁决层关闭；不跑 `--sync`、不统一双实现；零新增工具链面 |
| ④ | ⓓ 其余 9 件：集拍给值，或具名截止波 + 到点值 | `docs/w95-dispatch.md` §五：4/5/8 集拍「维持」，1/6/7/9 截止波 W97 + 到点值；W5-02 / W9-08 由 ① 同裁 |

**W94 遗留随批**：P1-1（收尾波次号）由 `--latest` 断根；P1-2（`forcedCap` 量纲）随下沉同批修；P2-1（行级注记判据）改为载体形态；P2-5（文案/边界口径）随本波文档订正；P2-2/P2-3/P2-4 按 W94 报告口径分别处置（run 登记见 §七、端点数字双标注见 `g0`、标注小错随批订正）。

## 三、判据（真修，逐件实测）

| 项 | 旧态 | 修法 | 新态 |
|---|---|---|---|
| `core-agent` 触顶 | 6495/6500（余 5） | `loop/` + 门面下沉 `:core-agent-loop` | **3592/6500**（余 2908）；新模块 2912/3100 |
| `feature-chat` 触顶 | 3517/3520（余 3） | 运行状态层下沉 `:core-chat-state` | **2146/3520**（余 1374）；新模块 1379/1500 |
| 拆分第 7 面 | include/数组/目录三方一致 | G9 扩为五方 + 逐模块存在断言 | `include=20 == 数组=20 == 目录=20 == MAIN_PATHS=20 == 禁边表=20；CJK=19` |
| 回环禁边 | `core-agent ↛ core-agent-loop`、`core-data ↛ core-chat-state` 未入表 | 两条禁边入 `FORBIDDEN_EDGES` | 注入变异必红（§六），还原 sha256 一致 |
| `forcedCap` 量纲 | `0.6 × min(charCap, full)`（含 system） | 再减 `promptChars(system)` | 40k system + 24k 工具批仍可收缩重发（既有用例扩断言） |
| `ClipboardTool` 构造器 | `internal`（跨模块测试不可见） | 提升为公开（语义不变，仍只作无 Context 判定） | selftest / fulltest 编译绿 |
| 收尾自检波次 | 手写波次号（W94 写错 93） | `check-row-annotations --latest` | 从台账最后一段自动取；本波 `W95` rc=0 |

**零新增挂账号、状态列零动、零 `W95-` 行；`LINE_CAPS` 既有条目与 `TOTAL_LINE_CAP 42500` 零动；零新增 G 编号 / CI job。**

## 四、「未美化判据」如实登记

1. **W9-08 真机 400 未构成**：device 侧 `overflow_forced_compress` / `overflow_shrink_inplace` 零命中 —— **未触发不是通过**；JVM 8 条已行使；真机面按 ① 永久边界（R4）。
2. **真机只测一个免费端点**（用户指令）：单模型逐字回声 `w95echo`（run `c69793f1…`，tools=0，activeMs=4299）。
3. **另一条工具 run 达轮次上限**：题面未加工具约束时，模型自主探索 sandbox 并请求 `file_write` 审批；拒绝后继续至 11 个工具、达轮次上限（run `ca8f4a46…`，settled、cancelled=false）—— **模型侧 agentic 行为，非 app 缺陷**；审批卡渲染/拒绝路径因此真机行使。
4. **手动压缩为 no-op**：本会话仅 2 条气泡，「没有可压缩的内容」是正确处置；日志 `manual_compress=noop reason=manual compress: nothing to drop`（路径在迁移后的 `:core-chat-state` 真机执行）。
5. **包名保留**（`core.agent` / `core.agent.loop` / `feature.chat`）：拆的是构建边界不是 API 面；`ChatSkillInput` / `ChatViewModel` 两处常量因跨模块可见性由 `internal` 提升为公开（已在 KDoc 标注 W95 原因）。
6. **MCP 未测**：⛔vacuous，仅理论推演；1M R4 永久边界；4B / 第三方端点不测。
7. **分享字节闭环 / 停止三证**：本波未重复 / 未行使，沿用既有证据，不冒充本波行使。
8. **首次 fulltest 曾因增量编译残留出现 72 条 `NoSuchMethodError`**：`gradle clean` 后同命令 998/0/0/0；本波在 `:core-agent-loop` 测试编译另有一处真实 `internal` 可见性缺口（`ClipboardTool` 构造器），已修为公开。两者分开登记，不混为「环境问题」。

## 五、账本与守恒

- 台账 **216 / 53 CLOSED / 153 OPEN / 10 CARRIED**（awk 实跑），段 69→**70**，零 `W95-` 行。
- `check-row-annotations --latest` rc=0（W95 段 2 个 ID：行内注记 0 / 段 + 派单卡载体 2）。
- `verify-manifests` **37/535/ok=534/bad=0/selfref=1 rc=0**；`check-anchors` **54/44/44/0/10**；`--verify-all` **31/31 ok rc=0**（W95 绿纸后到件登记后）。
- Python unittest **72/72**；Kotlin `@Test` **998**（零增删）；全仓 main **40779/42500**。
- DET sha `134bc4ab…` / 68,610,218 B（两轮真 clean 同 sha + 装机包拉回同值）；journal **128/128 / 0 孤儿**。

## 六、四闸门 + DET + 真机

| 闸 | 结果 |
|---|---|
| 0 门禁默认态 | 3b-ext 三路全 0 rc=0 + 端点门禁 `scanned=1584 / legacy_exempt=1354 / unregistered=0` rc=0（`g0_gate_default_w95.txt`） |
| 1 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；40779/42500、G20 154、G12 183（g2） |
| 1b arch-guard selftest | **35/35 PASS（286s）**（g2b，含 `work = <workspace>` 脱敏） |
| 2 fulltest | **998/0/0/0**（19 模块 + 1 登记豁免） |
| 3 DET | 两轮真 clean 同 sha `134bc4ab…` / 68,610,218 B + 装机包拉回同值 |
| 4 verify-manifests | **37 / 535 / ok=534 / bad=0 / selfref=1 rc=0**（`verify_manifests_w95_final.txt`） |

真机（Android 13 有线 adb，唤醒三步法；设备型号属隐私边界不复述）：装 DET clean 包（`lastUpdateTime` 21:36:45；`endpoints.json` / `secrets/` 保留 ⇒ 密钥留设备零重录）；**单模型逐字回声** `w95echo`；**多轮工具 run**（审批拒绝 + 轮次上限）；**手动压缩 no-op** 与 **自动压缩评估 below_trigger**；journal 128/128 零孤儿；MCP ⛔vacuous；1M R4；4B / 第三方端点不测；截图未回灌；整段 logcat / 凭据 / 未打码账号字段 / 端点标识零回灌。

## 七、推仓与 CI（公开 API 四字段）

**推送**：`6c51332..66c71cb`（批A：两模块下沉 + 7 处必改面 + P1-2 + 判据脚本同步）。

| run id | workflow | status / conclusion / event | head | 归属 | 处置 |
|---|---|---|---|---|---|
| `47515697184` | Secret scan | completed / success / push | `6c51332` | W94 批J tip | **W94 漏登记，本波补表内行**（W94 审查 P2-2）；CI `--check-runs` 首跑即抓到，按契约⑯本波断根 |
| `47515463595` | Secret scan | completed / success / push | `a20147c` | W94 批I | 同上补登记（W94 审查 P2-2 点名） |
| `47515117095` | Build | completed / success / push | `b9d80e9` | W94 交付锚 | 同上补表内行（原只在散文） |
| `47515117096` | Secret scan | completed / success / push | `b9d80e9` | W94 交付锚 | 同上补表内行（原只在散文） |
| `47527458544` | Secret scan | completed / success / push | `66c71cb` | W95 批A | 本波首条 Secret run |
| `47527458559` | Build | completed / **failure** / push | `66c71cb` | W95 批A | **根因：W94 批J tip run `47515697184` 未登记**（`--check-runs` 差集抓到的正是它）⇒ 批B 补表内行；单测/装配/lint/arch-guard 四 job 全 success，只有 Unit tests job 的 check-runs 步骤红 |
| `47529741025` | Secret scan | completed / success / push | `6b89417` | W95 批B+C tip | 批B+C 合并 push 的 Secret 面 |
| `47529741004` | Build | completed / **failure** / push | `6b89417` | W95 批B+C tip | **根因：`--check-runs` 把一次 push 里的「中间提交」也当成历史 tip 逐个要求 run**（`94d8c31` 从未单独 push ⇒ 无 run）⇒ `gen-ci-runs` 在 API 窗口不足时判 FAULT。批D 修口径：只查 `BASE_SHA`；其余四 job success |
| `47530302720` | Build | completed / success / push | `7626469` | **W95 交付锚（批D）** | 五 job 全 success（Assemble / Arch guard + mutation selftest / Unit tests / Lint / Secret）；Unit tests 的 check-runs 只查 `BASE_SHA=6b89417`，两条 run 已在表内 |
| `47530302695` | Secret scan | completed / success / push | `7626469` | W95 交付锚（批D） | 同 head 双绿 |

> **交付锚 = `7626469`：Build `47530302720` success + Secret `47530302695` success（公开 API 四字段实取，`?_t` cache-busting）。**
> 红链如实（不写「一次双绿」）：批A Build 红（W94 漏登记 run，批B 补表断根）、批B+C Build 红（中间提交被当历史 tip 的假红，批D 修口径断根）；两条均真判据、真修复。
> **最后一批纯 `.md` 提交（批E：本表回填）自身 tip run 由下一波声明**（契约⑥）。

<!-- W95-CI-ANCHOR -->

## 八、收尾契约（一次性终止，W95 版）

- ① `bash scripts/check-row-annotations.sh --latest` rc=0（自动取台账最后一段，杜绝手写波次号）；② 状态列 awk `216/53/153/10`、段 70、零 `W95-` 行；③ 脱敏 tracked + untracked 复扫 rc=0（门禁三路 + 端点标识）；④ `verify-manifests` rc=0 且 W95 绿纸入仓；⑤ 变更报告按「本波区间 + 提交批次」表述。
- ⑥ 含证据件的 docs 提交 run 只声明存在（W29）：不累计、不宣称 tip；**显式例外**：最后一批纯 `.md` 提交自身 tip run 由下一波声明。
- ⑦ 新增/修改的证据文本 + docs 文本按 3b-ext 形态自扫（evidence + docs 双面）。
- ⑧ 收尾批落盘后重跑 `check-anchors.py` 终态入证据；head 由 `git rev-parse` 生成、at 由 `date -u` 生成，禁手写。
- ⑨ 描述句不得抄写被禁字面量：文档描述门禁命中一律写形态名。
- ⑩ 清单为证据批时点快照；后到件由 `register_late_anchor.py` 登记锚点，冻结件字节不动。
- ⑪ 不变式入 summary：`rows==ok+bad+selfref`、`checked==ok+mismatches`、`ok+bad==rows` 均机器可对账。
- ⑫ `EXPECTED_TESTS` 同提交对账：**998 不变**（纯结构拆分 + 既有用例扩断言，零新增 @Test）。
- ⑬ 后到件四元组由脚本生成：`python scripts/register_late_anchor.py <wave> <path>`；`--verify <wave>` / `--verify-all` / `--check-runs <file>`。
- ⑭ 台账 / 交接不得以 `late_anchor` 起首写散文（`LATE_START_RE` 会判 MALFORMED ⇒ `--verify-all` 红）。
- ⑮ 测试面板表述纪律：豁免表只让差值有归属，不提高覆盖；不得表述成「已解决覆盖问题」。
- ⑯ 三处 prose 数字以当波机器输出为锚，同提交对账；禁止沿用上一波基线值。
- ⑰ 新账行必同批登记：`DiagnosticLogSink.PROBE_FORMS` + `w55` 的 `EXPECTED_CLAIMS`（本波零新账行 ⇒ 17 条不变）。
- ⑱ **新增 / 拆分模块必过第 7 面**：G9 五方一致断言（`include == MODULES == 目录 == MAIN_PATHS == FORBIDDEN_EDGES`，CJK = 模块数 − 1）+ 两条回环禁边变异必红（本波新增纪律）。

**W95 绿纸锚点（当场登记）**：`evidence/raw/w95/verify_manifests_w95_final.txt` 内容 sha256 `94b1882caeeedcb15c65f0bec7c5470f3dcaf9eb9440c37e1f005beadd2cafbb` / **3353 B（LF blob 口径）**；summary `manifests=37 rows=535 ok=534 bad=0 selfref=1 faults=0 backslash=31 rc=0`（三处对账锚 = 37/535/534）；纸内 `head = 66c71cb…`（批A 提交后重出，非交付锚）。入仓 git blob `0ac129a7e82d02756efd7f3ca0b64a4c836e8451`；四元组登记见 `docs/w95-dispatch.md` §八与台账 W95 段。

## 九、明确未做 / 边界（四栏制）

### ⓐ 永久边界（条件不成立，不得写成通过）
- **1M 满窗真压**（R4）：档位闸 + RoundHeadGate 双阻断未解除时，任何「已验 / 可用 / 满窗通过」表述判红。
- **MCP 端到端**：`usesCleartextTraffic=false` 否决未解、0 server ⇒ ⛔vacuous；不推断「MCP 不可用」。
- **1M / MCP 的「终局」表述**：二者不实现且不得写成通过。
- **W9-08 / W5-02 真机面**（本波新增）：条件触发 + 永久不得写成通过（R4 句式）；W9-08 真机 400 未构成、device 侧零账行。

### ⓑ 已结案（裁决层关闭，不动状态列）
- **①② 应用内 md/HTML 源码预览**（W91 追认现役，零代码）。
- **`--sync` 机械写三处**：本波字面销案（不自动执行）。
- **`sensitive_scan` 双实现统一**：本波字面销案（不自动执行）。

### ⓒ 条件触发钩子 + 跨波登记债
- G6/G7/G24·G20 守卫、`gen-ci-runs` 窗口不足定级、`late_anchor` 假绿面收紧｜触发式（本波未触发）。
- 拆分必改面第 7 项「扫描面」｜**本波已落地**（G9 五方一致 + 变异自证）。
- W94 收尾写错波次号｜**本波断根**（`--latest`）。

### ⓓ 待字面（带截止波 + 到点值）
W22-03（W97 / 维持并列）｜W22-05·W23-05（集拍 = 维持）｜W22-02·W23-02（集拍 = 维持）｜沙箱 per-session 归属（W97 / 维持 per-run）｜⑤ 会话管理（W97 / 维持现状）｜测试面板表述（集拍 = 维持 W92 纪律）｜`actions: read`（W97 / 保留最小权限）｜W5-02·W9-08（① 同裁）。详见 `docs/w95-dispatch.md` §五。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：① 本交接；② `docs/analysis/w95-acceptance.md`；③ `docs/06-deferred-ledger.md` 的 W95 段；④ `evidence/raw/w95/` 全部件（MANIFEST + 绿纸 + g0/g2/g2b/g4/g6 + det + device_probe + journal + device log tail + mutation）；⑤ `docs/w95-dispatch.md` 派单卡（四条裁决落地 + ⓓ 值）；⑥ 结构拆分 diff（`core-agent-loop/` / `core-chat-state/` 全量 + 7 处必改面 + G9 五方断言）；⑦ `check-row-annotations` 载体形态与 `--latest` diff；⑧ P1-2 `forcedCap` 量纲修正 + 既有用例扩断言 diff。

**制品（不含）——硬边界**：会话历史 / 凭据 / 端点标识（型号名、URL、provider 名）/ 设备型号 / 本机路径 / 私人图片 / 整段 logcat / 截图 /「建议下一链做什么」类前瞻指令。

**边界声明**：CI 结论见 §七（不得把「纯 `.md` 提交无 Build run」读成构建失败）；MCP ⛔vacuous；1M R4 永久边界；「未触发」≠「已通过」；行级留痕 ≠ 销账（本波零销账）；W9-08 / W5-02 真机面永久不得写成通过；`LINE_CAPS` 既有条目与 `TOTAL_LINE_CAP 42500` 零动；`core-agent` / `feature-chat` 余量已回到 2908 / 1374。
