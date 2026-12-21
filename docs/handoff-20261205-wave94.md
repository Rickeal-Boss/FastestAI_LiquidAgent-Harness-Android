# W94 交接 — 内核自愈补缺（W9-08 收口）+ 功能车③（文本附件）

> 基线 `main 06171fd`（W93 批F tip）。本波 = 四份 W93 外审逐条裁决（见 `docs/w94-dispatch.md` §〇）；**不开纯登记波**：W9-08 三处缺口补完（代码面闭合）+ 功能车③（文本附件）双车；ⓒ 到期五条逐条给处置。现役仓 `harness-v2`。推仓与 CI 状态见 §七。

## 一、本波做了什么（一段话）

按用户「读记忆 + 上 5 波 handoff + OPEN 行 + 四份审查报告、深度分析裁决分歧及方向、API 节点多模型供测试（尽量一个、40rpm 免费端点、密钥留真机）、MCP 暂不测试仅理论推演、本地功能测试 + adb 调试、真机没问题推仓、handoff 不把推断写成事实、收尾契约 + 交外审制品清单」推进。**内核补缺（W9-08 收口）**：① 账行 `target` 改打 `forcedBudget`（原打未乘 0.6 的 `messageBudget`，排障按它读会得出相反结论）；② 缺口 B —— force 且无损放弃时换维度调 `HardBudgetShrinker.shrinkToCharCap`（「单轮 + 大批工具」是 400 最常见形态），`shrunk>0` 才算真动作，新账行 `overflow_shrink_inplace`；③ 缺口 C —— 自愈后仍 400 落第三态 `context overflow persisted after forced compress`，与 `not compressible` 互斥；④ 进度判据由「消息条数」改「字符量」（原地收缩一条不删，按条数判会漏）；⑤ `force` 绕过 `compressContext` 开关在 KDoc 声明（行为变更呈用户裁决，不改行为）。**新账行同批登记**（`DiagnosticLogSink.PROBE_FORMS` + `EXPECTED_CLAIMS 16→17`）断根 W93 批A 判红同型。**功能车③（文本附件）**：`rememberFilePicker`（原零调用点）→ `ChatViewModel.attachText` → `AttachmentImporter.importText`（原零调用方）接线；Add 按钮改 DropdownMenu 两项（图片受 `supportsVision` 闸门、文本恒可用）；`ConversationOps` 抽 `add()` 公共落点共用上限与失败路径。**ⓒ 到期处置**：G6 三条禁边 selftest **收**（32→35 条 case，35/35 PASS）；`--sync`/`sensitive_scan`/G7/G24·G20 给缓或不收并呈用户。Kotlin `@Test` 995→**998**、Python unittest 维持 **72**。

## 二、分歧裁决摘要（四份 W93 外审 20 条，全文见 `docs/w94-dispatch.md` §〇）

| # | 分歧 | 裁决 | 依据 |
|---|---|---|---|
| 1 | P1-1 契约⑯ 同波自摔（台账批A时点值、交接绿纸 head 过期） | **收** | 三处 prose 按机器输出订正；冻结件字节不动 |
| 2 | P1-2 账行 target 打错值 | **收** | 改打 `forcedBudget` + JVM 数值断言 |
| 3 | 发现① force 覆盖用户压缩开关 | **收（声明，不代裁）** | KDoc 写明唯一绕过路径；行为变更呈用户 |
| 4 | 发现② 自愈后仍 400 无第三态 | **收** | `OVERFLOW_PERSISTED` + 用例 |
| 5 | 发现③ force 未调 HardBudgetShrinker | **收（主车）** | 换维度原地收缩 + 账行 + 用例 |
| 6 | 新账行未登记（方案席自查，P0） | **收（必做）** | 同批 PROBE_FORMS + 基线 16→17，断根判红 |
| 7 | G6 三条禁边无 selftest（截止 W94） | **收** | 补 3 条 case 32→35，不再以「净数不变」顺延 |
| 8 | 行级留痕回退 / W9-08 行括号 | **收（部分）** | 五组未点名不做注记（避免击穿双键白名单）；括号本波修 |
| 9 | W91 两 run 只在散文 | **收** | §七 补表内行 |
| 10 | `gen-ci-runs` 窗口不足静默放行 | **缓（未触发）** | 本波 API 窗口充足；触发式钩子 |
| 11 | 批F tip 未登记 | **收** | §七 补表内行 |
| 12 | `late_anchor:.*<rid>` 假绿面 | **缓** | 现役 4 行不含 rid，未触发 |
| 13 | `FORCED_COMPRESS_TARGET_RATIO` 语义归属 | **缓** | 同包可见、非缺陷；core-agent 余 5 不容重构 |
| 14 | 真实 provider 400 帧级夹具 | **缓（触发式）** | 无真实样本，不冒充 |
| 15 | `sensitive_scan` 双实现统一（第四次提） | **缓** | 收交叉用例，不统一异构代码 |
| 16 | W5-02 构造性真机取证 | **缓（不代裁）** | 代码面已闭，性质改判待用户字面 |
| 17 | core-agent 余量最紧，动 loop/ 前先拆 | **收（硬约束）** | 净增 25、余 5；下波动 loop/ 前必拆 |
| 18 | :core-overlay 豁免出口 | **缓** | 豁免只归属差值，非覆盖 |
| 19 | 七件待字面 / D 端点 / 节奏 | **收（呈用户）** | ⓓ 十件不代裁 |
| 20 | 附观察（环境差异等） | **不收** | 非仓内缺陷 |

## 三、判据（真修，逐件实测）

| 项 | 旧态 | 修法 | 新态 |
|---|---|---|---|
| 账行 target | 打 `messageBudget`（错值） | 改打 `forcedBudget` + JVM 数值断言 | 8 条 JVM 用例全绿 |
| force 压不动 | 直接 `not_compressible` 不重发 | 换维度 `shrinkToCharCap`，`shrunk>0` 重发 | `overflow_shrink_inplace` 账行 + 二次请求更小 |
| 二次 400 | 落 `result.digest`（常 null） | 第三态 `OVERFLOW_PERSISTED` | 三态互斥用例绿 |
| 进度判据 | 消息条数（原地收缩漏判） | `calibrationChars` 字符量 | A2/缺口 B 用例绿 |
| 新账行认领 | 未登记 ⇒ Secret 红 | PROBE_FORMS + 基线 16→17 | w55 rc=0、17 条认领 |
| ③ 文本附件 | picker/importText 零调用点 | 接线 + DropdownMenu + `add()` 公共落点 | 真机 picker→chip→请求体含附件名 |
| G6 selftest | 三条新禁边无回归 case | 补 3 条变异 case | 32→35、35/35 PASS |
| `@Test` | 995 | +3（内核） | **998**（`EXPECTED_TESTS` 同提交） |

**零新增挂账号、状态列零动、零 `W94-` 行、零新增 G 编号 / CI job、`TOTAL_LINE_CAP` 与 `LINE_CAPS` 不动。**

## 四、「未美化判据」如实登记

1. **W9-08 三项补缺真机未行使**：三项均为 400 失败分支；真实 400 需「声明窗口 > 请求 且 provider 真实窗口 < 请求」，现役免费端点声明与真实同量级，IME 成本不可行。device 侧 `overflow_forced_compress` / `overflow_shrink_inplace` 均 0 命中 —— **未触发不是通过**；JVM 8 条已行使。
2. **缺口 B 触发形态订正（开发席回源核实）**：原假设 `[USER, MODEL(calls), TOOL(results)]` 会因 `safeCutIndex` 允许 USER 作硬边界而**成功压缩**（切点落 MODEL@1），走不到无损放弃；真正触发原地收缩的是 `[MODEL(calls), TOOL(results)]`（无 USER，切点回溯到 0 且首条非 TOOL ⇒ 返回 null）。测试用后者，已实测 `shrunk=2`。若要求「带 USER 也自愈」需改压缩器切点策略（core-context，本波授权面外）。
3. **③ 模型未逐字复述附件正文**：真机请求 prompt 1085→2404 证明正文进入请求体、模型准确回呼附件名；但模型选择用工具去 sandbox 找同名文件、未逐字复述正文 —— 模型侧行为，非 app 缺陷。正文拼接由 JVM `textAttachmentIsInlinedIntoTextPart` 钉住。
4. **本机 adb 不支持 install-create/write/commit 三步法**：改用 `pm install -r`（设备已唤醒故无挂起），数据/密钥保留；如实登记，不冒充三步法。
5. **`force` 绕过用户开关**：KDoc 声明语义，行为变更（是否尊重开关）呈用户裁决，本波不改。
6. **MCP 未测**：⛔vacuous，仅理论推演；1M R4 永久边界；4B / 第三方端点不测。
7. **分享字节闭环本波未重复真机**：W93 已闭（sha256 相等），沿用不冒充本波行使。
8. **`sensitive_scan` / `gen-ci-runs` 窗口 / `late_anchor` 假绿面**：ⓒ 缓 / 触发式，本波未触发。

## 五、账本与守恒

- 台账 **216 / 53 CLOSED / 153 OPEN / 10 CARRIED**（awk 实跑），段数 68→**69**，零 `W94-` 行。
- `check-row-annotations 93` rc=0（W93 段 2 个 ID 行内均有注记）。
- `verify-manifests`：全仓 **36 份 / 524 行 / ok=523 / selfref=1 / rc=0**（W94 MANIFEST 9 行；绿纸为后到件由 late_anchor 登记，不计入 MANIFEST）。
- `check-anchors`：**51/43/43/0/8**；`--verify-all`：**30/30 ok rc=0**。
- Python unittest **72/72**；Kotlin `@Test` **995→998**；全仓 main 40695→**40762/42500**（core-agent 6470→6495/6500 余 5、feature-chat 3482→3517/3520 余 3、feature-tools 1354/2600）。
- DET sha `5d841bcd…` / 68,610,218 B；journal **126/126 / 0 孤儿**。

## 六、四闸门 + DET + 真机

| 闸 | 结果 |
|---|---|
| 0 门禁默认态 | 3b-ext 三路全 0 rc=0 + 端点 scanned 1564 / exempt 1354 / unregistered 0 rc=0 + selftest GREEN（g0） |
| 1 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；40762/42500、G20 154、G12 183（g2） |
| 1b arch-guard selftest | **35/35 PASS（326s）**；三条 W89 补禁边首次入回归（g2b，含 `work = <workspace>` 脱敏） |
| 2 fulltest | **998/0/0/0**（17 模块 + 1 登记豁免） |
| 3 DET | 两轮真 clean 同 sha `5d841bcd…` / 68,610,218 B + 装机包拉回同值 |
| 4 verify-manifests | 36 份 / 524 行 / ok=523 / selfref=1 rc=0 |

真机（Android 13 有线 adb，唤醒三步法；设备型号属隐私边界不复述）：装 DET clean 包（`lastUpdateTime` 19:02:55；`endpoints.json` / `secrets/` 保留 ⇒ 密钥留设备零重录）；**③ 文本附件端到端** —— Add 按钮弹出菜单（本端点无视觉能力 ⇒ 只列「添加文本文件」）→ SAF PickActivity 选 `w94attach.txt`（25 B）→ 附件 chip `w94attac` → 题面 `read the attached file` → run `adbb99c0…` settled（activeMs=11794、tools=4）→ prompt 1085→2404 → 模型准确回呼附件名；**W9-08 真机未触发**（§四.1）；journal 126/126 零孤儿；MCP ⛔vacuous；1M R4；4B / 第三方端点不测；截图未回灌；整段 logcat / 凭据 / 未打码账号字段 / 端点标识零回灌。

## 七、推仓与 CI（公开 API 四字段）

**推送**：`06171fd..a714442`（批A 内核补缺）→ `a714442..076ab5a`（批B ③ 功能车 + EXPECTED_TESTS 998）→ 后续证据/文档批。PAT 只 URL inline 一次性、不落盘、不新增 remote；push 后回干净 URL。

**历史 tip run 补登记（W29：只声明存在、不累计、不宣称 tip）**：

| run id | workflow | status / conclusion / event | head | 归属 | 处置 |
|---|---|---|---|---|---|
| `47504318103` | Secret scan | completed / success / push | `06171fd…` | W93 批F tip | 本波补登记（契约⑥ 例外）；不作锚 |
| `47410555085` | Build | completed / success / push | `2bed94f…` | W91 批A 交付锚 | 本波补表内行（原只在 §七散文，`--check-runs` 收紧后不算登记） |
| `47410554851` | Secret scan | completed / success / push | `2bed94f…` | W91 批A 同锚 | 同上 |

**本波 CI（公开 API 四字段实取，不写「一次双绿」；failure 如实登记）**：

| run id | workflow | status / conclusion / event | head | 归属 | 处置 |
|---|---|---|---|---|---|
| `47514146790` | Secret scan | completed / **failure** / push | `1897f8a…` | W94 批E tip | 根因：g0 证据件文件名含 `secret` 字面 ⇒ late_anchor 行的 `sha256=<hex>` 被 gitleaks 熵规则判 generic-api-key；批F 改文件名 `g0_gate_default_w94.txt`（改形状，不加 allowlist）断根 |
| `47514146784` | Build | completed / **failure** / push | `1897f8a…` | W94 批E tip 的 Build | Unit tests 的差集步骤红：批E 两条 run 尚未登记（机器正确抓到中间批漏登记，本批补登记后断根） |
| `47514766302` | Secret scan | completed / success / push | `ee3720a…` | W94 批G tip | 改形状后 Secret 面复绿；按契约⑥由下一波声明，只声明存在不作锚 |
| `47514766303` | Build | completed / **failure** / push | `ee3720a…` | W94 批G tip 的 Build | 同一差集债（BASE_SHA = `1897f8a` 两条 run 未登记），本批补登记后下一 push 应复绿 |

**交付锚 = `b9d80e9`：Build `47515117095` success（五 job 全 success：Assemble / Arch guard + mutation selftest / Unit tests / Lint / Secret）+ Secret `47515117096` success。** 四字段：Build `47515117095` / completed / success / push / `b9d80e9…`；Secret `47515117096` / completed / success / push / 同 head（公开 API `?_t` cache-busting 实取）。

**本波红链如实（不写「一次双绿」）**：`47514146790` Secret failure（g0 文件名含 `secret` 字面 ⇒ late_anchor 熵命中，批F 改名断根）+ `47514146784` Build failure（差集抓到批E 两条 run 未登记，批H 补表内行断根）+ `47514766303` Build failure（同差集债，BASE_SHA=`1897f8a`）；四条全部真修复，交付锚双绿。批H tip 自身 run 按契约⑥由下一波声明。

<!-- W94-CI-ANCHOR -->

## 八、收尾契约（一次性终止，W94 版）

- ① `check-row-annotations 93` rc=0；② 状态列 awk 216/53/153/10、段 69、零 `W94-` 行；③ 脱敏 tracked + untracked 复扫 rc=0（门禁三路 + 端点标识）；④ `verify-manifests` rc=0 且 W94 绿纸入仓；⑤ 变更报告按「本波区间 + 提交批次」表述。
- ⑥ 含证据件的 docs 提交 run 只声明存在（W29）：不累计、不宣称 tip；**显式例外**：最后一批纯 `.md` 提交自身 tip run 由下一波声明，机器判据在下一波列为未登记不算判红。
- ⑦ 新增/修改的证据文本 + docs 文本按 3b-ext 形态自扫（evidence + docs 双面）。
- ⑧ **收尾批落盘后重跑 `check-anchors.py` 终态入证据**；head 由 `git rev-parse` 生成、at 由 `date -u` 生成，禁手写。
- ⑨ 描述句不得抄写被禁字面量：文档描述门禁命中一律写形态名。
- ⑩ 清单为证据批时点快照；后到件由 `register_late_anchor.py` 登记锚点，冻结件字节不动。
- ⑪ 不变式入 summary：`rows==ok+bad+selfref`、`checked==ok+mismatches`、`ok+bad==rows` 均机器可对账。
- ⑫ `EXPECTED_TESTS` 同提交对账：995→998（+3）。
- ⑬ 后到件四元组由脚本生成：`python scripts/register_late_anchor.py <wave> <path>`；`--verify <wave>` / `--verify-all` / `--check-runs <file>`。
- ⑭ **台账 / 交接不得以 `late_anchor` 起首写散文**（`LATE_START_RE` 会判 MALFORMED ⇒ `--verify-all` 红）。
- ⑮ **测试面板表述纪律**：豁免表只让差值有归属，不提高覆盖；不得表述成「已解决覆盖问题」。
- ⑯ **三处 prose 数字以当波机器输出为锚，同提交对账**；禁止沿用上一波基线值。
- ⑰ **新账行必同批登记**：AgentLogStore 固定形态账行新增 ⇒ 同步 `DiagnosticLogSink.PROBE_FORMS` + `w55` 的 `EXPECTED_CLAIMS`（W88/W89/W92/W93 连续四波同型返工，本波断根）。

**W94 绿纸锚点（当场登记）**：`evidence/raw/w94/verify_manifests_w94_final.txt` 入仓 git blob `546950afcbc483a4b40428480e7ea6bde9dcf948`、内容 sha256 `c181c837175337fc26c728259840d5b7ee7a065eb8ea4885374449b53e10dbd6` / **3267 B（LF blob 口径）/ 38 行**；summary `manifests=36 rows=524 ok=523 bad=0 selfref=1 faults=0 backslash=31 rc=0`（三处对账锚 = **36/524/523**）；纸内 `head = 1897f8a…`（批E 提交后重出；批F 改 g0 证据件文件名断根 gitleaks 命中后又重出一次，按契约 blob id 漂移已重算登记，非交付锚）。双命令：blob id = `git rev-parse :<path>`；内容 sha256 = `git cat-file blob | sha256sum`。

**W94 后到件四元组登记**（全部证据件，脚本生成；`late_anchor:` 起首行按契约⑭只在台账/交接独立行出现）：

late_anchor: path=evidence/raw/w94/verify_manifests_w94_final.txt sha256=c181c837175337fc26c728259840d5b7ee7a065eb8ea4885374449b53e10dbd6 bytes=3267 blob=546950afcbc483a4b40428480e7ea6bde9dcf948 head=1897f8a9e4a04b32b21162b3e7ae1d0987fc87ac at=2026-12-05T11:29:16Z
late_anchor: path=evidence/raw/w94/det_w94.txt sha256=ba7743bfe71de0a816b2a2c687355d73d982a2a4d067ef7cac1b913cc0749c76 bytes=1450 blob=cd34590172b505aefe41f3f6a4bdfd92b1419573 head=27563c58a755f51c1a0fa4221b77e7896aed5c96 at=2026-12-05T11:21:46Z
late_anchor: path=evidence/raw/w94/g2b_arch_guard_selftest_w94.txt sha256=bb7524c980e4fda46c3243ebd3c95b859e7e1bcb97efd201ea1aa711655ac185 bytes=3235 blob=eab955c9acd3c65021e957c7d2e0858cb37a9d3d head=27563c58a755f51c1a0fa4221b77e7896aed5c96 at=2026-12-05T11:21:46Z
late_anchor: path=evidence/raw/w94/device_probe_w94.txt sha256=b354ce03d06c8c1ee36c078e1975d70c2c0c5031b8dd49d7bf40dbde46a05882 bytes=2964 blob=aca6ae56ab943af4a65c0e9e960704cfedf40344 head=27563c58a755f51c1a0fa4221b77e7896aed5c96 at=2026-12-05T11:21:46Z
late_anchor: path=evidence/raw/w94/g0_gate_default_w94.txt sha256=d55a3fb0ad1d883902f3412833982ef244c7c5d2d819eadefa32bdafbf203c56 bytes=1031 blob=db088ff8a26d1a3cddb7c86ad08d13bab6f1d0ef head=27563c58a755f51c1a0fa4221b77e7896aed5c96 at=2026-12-05T11:21:47Z
late_anchor: path=evidence/raw/w94/g2_arch_guard_w94.txt sha256=a594406c460bf6d6faf3460049277a299e6e0a0b3db032f068c5947a7ebcf6af bytes=3778 blob=30f6848155ec94d65d2eab554b4d225cdd397d5e head=27563c58a755f51c1a0fa4221b77e7896aed5c96 at=2026-12-05T11:21:47Z
late_anchor: path=evidence/raw/w94/g4_fulltest_w94.txt sha256=3e73ee5b3c6d90ce86714842d1b6274c26bf983ad852b19a5c06f2a72076654a bytes=26930 blob=ec082a3d047c61bb055480219348482cb3f3111f head=27563c58a755f51c1a0fa4221b77e7896aed5c96 at=2026-12-05T11:21:47Z
late_anchor: path=evidence/raw/w94/g6_python_unittest_w94.txt sha256=29002f702137bfdf5e31637bf68b1c6edb87cc08aa2d8dfb56c278809bdb0e93 bytes=72 blob=af3e8c3b3e065d590356c5cadaed35ce95553da1 head=27563c58a755f51c1a0fa4221b77e7896aed5c96 at=2026-12-05T11:21:47Z
late_anchor: path=evidence/raw/w94/journal_tail_w94.txt sha256=0164c29cde81ce5f942b14eb91f447b1aefd48a115a999d5a67d7c583e254e45 bytes=172 blob=fc34cec5f60e06e78bce5bf2486647a9b6a6e7fc head=27563c58a755f51c1a0fa4221b77e7896aed5c96 at=2026-12-05T11:21:48Z
late_anchor: path=evidence/raw/w94/device_log_tail_w94.txt sha256=e0c739560a5c1a98f247176898621330e6a97283ca38c15d707d7f3f81be8bd3 bytes=1100 blob=789607fe008fe8077a1f54b99d86b3cf13f6d19f head=27563c58a755f51c1a0fa4221b77e7896aed5c96 at=2026-12-05T11:21:48Z


## 九、明确未做 / 边界（四栏制）

### ⓐ 永久边界（条件不成立，不得写成通过）
- **1M 满窗真压**（R4）：档位闸 + RoundHeadGate 双阻断未解除时，任何「已验 / 可用 / 满窗通过」表述判红。
- **MCP 端到端**：`usesCleartextTraffic=false` 否决未解、0 server ⇒ ⛔vacuous；不推断「MCP 不可用」。
- **1M / MCP 的「终局」表述**：二者不实现且不得写成通过。

### ⓑ 已结案（裁决层关闭，不动状态列）
- **①② 应用内 md/HTML 源码预览**（W91 追认现役，零代码）。

### ⓒ 条件触发钩子 + 跨波登记债（W94 到点处置）
- `--sync` 机械写三处｜**不收（永久降级单源引用 + 机器对账）**，呈用户确认后销案；不自动执行。
- `sensitive_scan` 双实现统一｜**缓**（收交叉用例，不统一异构代码），呈用户。
- G6 三条禁边 selftest｜**收**（补 3 条 case，32→35，35/35 PASS）。
- G7 结构变异｜**不收（已覆盖 m_g7 + m_g7_liquid）**。
- G24 新守卫（否决，M3 净 0）/ G20 反向对账（缓）｜触发式。
- 拆分必改面第 7 项「扫描面」+ 件数守恒断言｜触发式（本波不拆不增模块 ⇒ 无落点）。
- dispatch 的 Secret scan 不作验收依据｜触发式（本波未用 dispatch ⇒ 无落点）。
- `gen-ci-runs` 窗口不足 + 有命中定级、`late_anchor` 假绿面收紧｜新增触发式钩子（本波未触发）。

### ⓓ 待字面（带截止波 + 到点预设）
W22-03 / W5-02（建议改判待字面，呈用户复核）/ W9-08（本波代码面闭合，销账权仍在用户）/ W22-05·W23-05 / W22-02·W23-02 / 沙箱 per-session / ⑤ 会话管理 / ③（本波已做）/ 测试面板表述 / `actions: read`（保留）—— 全部销账权在用户，本波不代裁。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：① 本交接；② `docs/analysis/w94-acceptance.md`；③ `docs/06-deferred-ledger.md` 的 W94 段；④ `evidence/raw/w94/` 全部件（MANIFEST + 绿纸 + g0/g2/g2b/g4/g6 + det + device_probe + journal + device log tail）；⑤ `docs/w94-dispatch.md` 派单卡（裁决留痕）；⑥ 功能面 Kotlin diff（`ContextBudget` / `GenerationRound` / 自愈 3 条用例、`feature-chat` ③ 附件接线）；⑦ `DiagnosticLogSink` / `w55-probe-form-sync` 账行登记 diff；⑧ `arch-guard-selftest` 三条新 case diff。

**制品（不含）——硬边界**：会话历史 / 凭据 / 端点标识（型号名、URL、provider 名）/ 设备型号 / 本机路径 / 私人图片 / 整段 logcat / 截图 /「建议下一链做什么」类前瞻指令。

**边界声明**：CI 结论见 §七（不得把「纯 `.md` 提交无 Build run」读成构建失败）；MCP ⛔vacuous；1M R4 永久边界；「未触发」≠「已通过」；行级留痕 ≠ 销账（本波零销账）；W9-08 真机 400 未构成、device 侧零账行；③ 模型未逐字复述附件正文（模型侧行为）；W5-02 / W9-08 销账权与 ⓒ 处置权在用户；`core-agent` 余 5 行、`feature-chat` 余 3 行（下波动内核前先拆）。
