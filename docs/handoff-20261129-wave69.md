# W69 交接 — W9-09 断流裁决修复 + G10 行数口径真修 + W24-01 四态闭环 + 收尾递归终止

## 一、本波做了什么（一段话）

按用户「继续按裁决计划全面推进、不要判据升级→全空转→零改动循环；先本地/真机测试，边测边改，没问题再推仓 + CI；MCP 暂不测只做推演；截图打码 + deviceLogTail」推进。本波是**真代码波**，两处**判据/裁决正确性**修复：① `terminationReason()` 第 3 条由 `textChars == 0` 改 `!hasEmittedAny` —— 只有 `tool_calls` 碎片、零字符的流被掐断时，旧判据把「截断」标成「模型不想说」（裁决值为假）；② `arch-guard` 的 G10/G12 行数口径由 `wc -l`（数换行符）改为 `count_lines()`（`awk 'END{print NR}'`，数记录），修掉三份外审连续三波点到的「文档 39655 / 实测 39656 稳定差 1」。外加 W24-01 的**判据级四态**真机闭环（浅/深 × 预览/全展开，另加展开动画中间帧，四态全 ✅ 缺陷未复现），并把 W68 收尾计数按「一次性终止」订正为 `5 提交 / 7 条 run`。四闸门全绿。

## 二、分歧裁决（逐条给值）

见 `docs/w69-dispatch.md` 裁 1–6。要点：

- **裁 1 · 收尾递归终止**：W68 实态 **5 提交 / 7 条 run**（`0ac09b7` 2、`08b6580` 2、`b35eff2` 1、`20f9e4c` 1、`9448e09` 1）。三处（W68 交接 §九 / W68 验收物步 7 / 台账 W68 段）统一改值并加终止句：**W69 起本口径不再累计**，定稿提交按 W29 降级、不逐号回写、不宣称某提交是 tip、不得为补链新建「收尾契约订正」提交。
- **裁 2 · `W11-04` 陈旧字面**：**不删**。报告一要求删、报告二要求保留，两方都成立 ⇒ 取「加限定」：`W12 时点记录（历史原文，已被 W67 覆盖，勿作现状读）：「本波未改（不塞进单波）」`。删字面会让历史上「当时确实未改」不可复核，且与 W29 历史不回改冲突。
- **裁 3 · 确定性出包**：闸 1 拆两项固定判据 `DET-1`（同源双编同 hash）/ `DET-2`（装机包 = 交付包），**禁止**用「跨周期不主张」这类话术替代判据（话术 = 把闸门适用面悄悄收窄）。
- **裁 4 · 3b-ext 落盘前必跑**：复用仓内 `scripts/w46-local-secret-gate.sh` 三路（tracked / untracked / ignored），要求 `rc=0` 且 `route1(tracked)=` 行与 `OK no sensitive leak…` 行同时在场；不手写 `git grep`、不用 `--ci-semantics`、不要求 stage。
- **裁 5 · 授权链**：用户本轮指令是**泛授权**（「继续按照前面的裁决计划执行」），只作执行授权；**只到「泛授权」一层** —— 不把本波任何动作写成「已获用户确认」；逐条数值确认仍待办，清单见 §八。
- **裁 6 · README 线三项**：`app` 腾行顺延（属 W70 结构专波；本波只立「`app/src/main` 新增 > 3 行即判红」前置判据，本波 ⛔vacuous）；journal 测试模块化顺延（前置 = 用户对计数机制的字面追认）；「判据脚本必带必红」本波成文并执行（本波确有判据脚本改动）。

## 三、代码（两处，逐处给因果）

| 文件 | 改动 | 为什么 |
|---|---|---|
| `core-engine/.../provider/ProviderAdapter.kt` | `terminationReason()` 第 3 条 `textChars == 0` → `!hasEmittedAny`；订正 `textChars` / `hasEmittedAny` / `flushPending()` 三处 KDoc | `textChars` 由 `RemoteLlmEngine.track` 回填且**正文与思考都累加**（`emitFlushed` 亦走 `track`）⇒「零正文」与「零产出」的唯一缺口是**工具碎片**（`toolCallFragments` 不进 `textChars`）。只有 `tool_calls` 碎片时被掐断，旧判据标 STOP，把截断说成「模型不想说」 |
| `scripts/arch-guard.sh` | 新增 `count_lines()`（`awk 'END{print NR}'`），G10 逐文件、G12 门面改用它；头注「行数口径四要素」 | `wc -l` 数换行符，缺尾换行的末行被静默漏算 1。本仓实证 `CalibrationPolicy.kt` `wc`=30 / `awk`=31，全仓差 1 就是它 |
| `scripts/arch-guard-selftest.sh` | 新增 G10 缺尾换行 case（301 行、末行无 `\n`）+ 夹具三重自检 | 判据的判据：旧口径数成 300 ⇒ 不红 ⇒ case FAIL；新口径 301 ⇒ 红 |
| `.github/workflows/build.yml` | `EXPECTED_TESTS` 911 → 915 + W69 归因行 + W68 悬空引用改两个实名文件 | 同提交对账；W68 注释原引 `mutation_mustred.txt`（不存在） |
| `core-engine/src/test/.../TerminationReasonTest.kt` | 新增 4 条（1 必红 + 3 正控） | 一条行为一条必红 |

`buildBody` / `decorate` / journal / 压缩 / 事件序列 / 15 模块结构一字未动；`LINE_CAPS`/`TOTAL_LINE_CAP`/`AGENT_RUNNER_CAP`/`VACUOUS_BASELINE` 全未动。

## 四、账本与守恒

- 台账状态列实跑：**216 行 / 45 CLOSED / 160 OPEN / 11 CARRIED**，与 W68 逐值相等；段数 43 → **44**；零 `W69-` 行。
- `EXPECTED_TESTS` **911 → 915**（+4，同提交对账 + W69 归因行）；`EXPECTED_CLAIMS` 15 未变；G20 数值以 `arch-guard` 实跑为准（本波正文新增的 ID 字面均已在台账内，扫描计数增加、非新开挂账）。
- 行数（口径修正后）：全仓 **39681**（同树旧口径必报 39680）；`core-agent 6328/6500`、`core-design 12565/12600`（余 35，最紧）、`core-kernel 449/450`（余 1）、`app 1597/1600`（余 3，本波未触碰）、`feature-settings 3452/3500`、`feature-chat 3437/3520`、`core-chat 596/680`。
- 四行行级留痕：`W9-09` / `W6-08` / `W24-01` / `W11-04`，状态一律维持 `OPEN`。

## 五、改动面

| 文件 | 动作 | 说明 |
|---|---|---|
| `ProviderAdapter.kt` / `TerminationReasonTest.kt` | 改 / 新增 | 断流裁决修复 + 4 测试 |
| `scripts/arch-guard.sh` / `arch-guard-selftest.sh` | 改 | `count_lines` 口径 + 缺尾换行 case |
| `.github/workflows/build.yml` | 改 | 915 + 归因 + 悬空引用订正 |
| `docs/02-roadmap.md` | 改 | `GenerationRound` 280 → 358（旧估算订正） |
| `docs/06-deferred-ledger.md` | 改 | 四行注记 + W11-04 时点限定 + W68 段计数 + W69 段 |
| `docs/handoff-20261129-wave68.md` / `docs/analysis/w68-acceptance.md` | 改 | 计数统一为 5/7 + §七 CI 表补到 7 行 |
| `docs/w69-dispatch.md` / `docs/analysis/w69-acceptance.md` / 本交接 | 新增 | 裁决 / 验收 / 交接 |
| `evidence/raw/w69/**` | 新增 | 逐件见 `MANIFEST_w69.txt` |

## 六、四闸门 + 真机

- 闸 1 `assembleDebug`：`DET-1` 同源双编 hash 见 `evidence/raw/w69/g1_assemble_deterministic.txt`（固定字段行 `DET_1=` / `DET_2=` / `MUTATION_CYCLES=` / `INSTALLED_SHA=` / `FINAL_SHA=`）。
- 闸 2 `arch-guard`：`result=PASS ok=27 vacuous=1 violation=0 fault=0`；G9 `15==15==15`、G10 合计 39681、G12 `199 ≤ 200`。
- 闸 3 `selftest`：**31/31 PASS**（原 30 + 本波缺尾换行 1 条）。
- 闸 4 `fulltest`：**tests=915 failures=0 errors=0 skipped=0**，15/15 模块。
- 真机：D1 回归 ping→pong ✅；D2 浅色预览 ✅；D3 深色预览 ✅；D4 浅色全展开 ✅；D5 深色全展开 ✅；D6 展开动画中间帧 ✅（无整块黑面板、文字全程可辨）；D7 断流 LENGTH ⛔vacuous（无法稳定构造「工具碎片吐一半就断流」）；D8 MCP ⛔vacuous（用户指令本波不测）；D9 journal/1M ⛔vacuous。

## 七、CI（公开 API 四字段）

交付判据 = 唯一代码提交 **`3f517d6`** 的**双 run 全绿**。四字段由 Actions 公开 API 无过滤 runs 列表按 `head_sha` 实取（curl 直连，非缓存）：

| run | workflow | status | conclusion | head_sha |
|---|---|---|---|---|
| `46264642688` | Secret scan | completed | success | `3f517d6` |
| `46264642785` | Build | completed | success | `3f517d6` |

按裁 1「一次性终止」，本波**只声明这一组交付判据**，不逐号累计、不宣称某提交是 tip、也不为回填另开「收尾契约订正」提交；此后任何提交（含纯文档回填）按 W29 降级只声明、不回写此表。

## 八、明确未做 / 待用户字面确认

**未做**

- `app` 腾行（拆 `:core-nav`/`:core-overlay`）：顺延至 W70 结构专波；本波只立前置判据。
- journal 测试模块化：顺延，前置为用户对计数机制的字面追认。
- 把 `finishReason` 接进诊断卡/账本（让工具轮截断对用户可见）：属另一条行为改动，需先枚举事件路径矩阵，本波不扩面、不代裁。
- `nothing_to_drop` 前置判（W53 冻结判据族，登记不动）。
- 销账：`W11-04`/`W16-03`/`W24-01`/journal 三条老号具落地条件但销账权在用户。
- MCP 明文 G15b（R3-b 否决）、1M 满窗真压（R4 永久不写通过）、发版（暂缓）。

**待用户字面确认（7 条，沿用「不代裁」）**

1. `EXPECTED_TESTS` 的「905 起受控新增态」机制追认（三线一致提请）。
2. 本波新基线 **915** 是否仍按「受控破例 + 同提交对账 + 归因注释」处理。
3. R1 拆分后重分配（`feature-chat` 4000→3520 + `core-chat` 680）的 M1 分层定性。
4. 三处口径：`§2.5a` 悬空指针 0 / `904→905` / 外审 6 行 `CLOSED`。
5. 四行（`W11-04`/`W18-09`/`W19-09`/`W20-09`）+ journal 三条老号 + `W16-03` 的「销账 / 继续保留」二选一。
6. F6 结案行归属（`W9-01`/`W22-04`/`W23-04` 压缩族）。
7. 1M 满窗真压、MCP 明文 G15b、两版《我的裁决》定版。

## 九、收尾契约（一次性终止，不再累计）

**本波计数口径（W69 起生效）**：只声明**交付判据 = 代码提交的那组双 run**（Secret + Build，四字段公开 API 按 `head_sha` 实取），不逐号累计、不宣称某个提交是 tip；定稿提交按 W29 降级。W68 的历史计数已订正为 `5 提交 / 7 条 run` 并同处写明终止句。三处（本交接 §七/§九、验收物步 7、台账 W69 段）同值。

## 十、交给外部审查团队的制品 + 边界声明

**制品**：本交接、`docs/analysis/w69-acceptance.md`、`docs/w69-dispatch.md`、`docs/06-deferred-ledger.md` 的 W69 段与四行注记、`evidence/raw/w69/` 全部文件（含 `MANIFEST_w69.txt`）、`.github/workflows/build.yml` 归因行、`scripts/arch-guard.sh` / `arch-guard-selftest.sh` 的 diff。

**不含**：会话历史 / 凭据 / 未打码账号字段 / 端点标识（型号名 / URL / provider 一律占位符或打码）/ 设备序列号 / SSID / 本机路径 / 私人图片 / 整段 logcat /「建议下一链做什么」。

**边界**：① W9-09 只到引擎终帧裁决，`TurnLoop` 的 `ToolCalls` 分支仍丢弃 `finishReason` ⇒ 用户可见行为不变，不写成「截断已可观测」；② `DET-2` 的包身份见闸 1 证据，不等则写 `WARN`；③ 真机四态只证明「缺陷未复现」，不销账；④ 1M 满窗真压与 MCP 端到端本波未行使；⑤ 台账状态列零变化，销账权仍在用户；⑥ 本波止于交接，交由外部团队审查。
