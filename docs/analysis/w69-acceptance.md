# W69 验收物 — 断流裁决修复 / G10 行数口径真修 / W24-01 四态闭环

> 波次：**W69**｜基线 tip：`9448e09`（`main`）｜前序：W68
> 裁决卡：`docs/w69-dispatch.md`｜交接：`docs/handoff-20261129-wave69.md`
> 判定四态：`✅` 通过 / `⚠️` 部分 / `⛔` 不适用 / `⛔vacuous`（未行使）。「未触发」不写成通过。

## 步 1 · 分歧裁决（对应 `docs/w69-dispatch.md` 裁 1–6）

| # | 分歧 | 裁决 | 依据 | 落地位置 |
|---|---|---|---|---|
| 1 | W68 收尾计数 `4/6` vs 实态 `5/7` | **5 提交 / 7 条 run** + 一次性终止句 | `git rev-list --count b969d5e..9448e09` = 5；两份材料 run 枚举均 7 条 | W68 交接 §七/§九、W68 验收物步 7、台账 W68 段 |
| 2 | `W11-04` 陈旧字面删 or 留 | **不删**，加时点限定引文 | 删=销毁历史（违 W29）；裸留=冒充现状。两者可同时满足 | 台账 `W11-04` 行 |
| 3 | 确定性出包口径 | 闸 1 拆 `DET-1` / `DET-2` 两项固定判据 | 「跨周期不主张」是把适用面悄悄收窄的话术 | 闸 1 证据固定字段行 |
| 4 | 3b-ext 落盘前必跑 | 复用仓内三路脚本、显式判 `rc`、要求 `route1(tracked)=` 行 | `scan_tracked` 内部吞 `rc` ⇒ 无该行会退化成假绿 | `evidence/raw/w69/g0_secret_gate.txt` |
| 5 | 授权链 | 只写「用户泛授权」一层，不写成「已获用户确认」，列 7 条待确认 | 泛授权授权执行、不授权逐条数值确认 | 交接 §八 |
| 6a | `app` 腾行 | 顺延 W70；本波只立前置判据 | 腾行=新增模块，触 6 处守卫面 + 架构表，属独立结构波 | 台账 W69 段 |
| 6b | journal 测试模块化 | 顺延 | 前置=用户对计数机制字面追认 | 台账 W69 段 |
| 6c | 判据脚本必带必红 | **本波成文并执行** | 本波确有判据脚本改动（G10 口径 + selftest case） | 闸 3 与变异证据 |

## 步 2 · 代码修复 A（`W9-09` 断流裁决）

- **缺陷面（经复核收窄）**：`textChars` 由 `RemoteLlmEngine.track` 回填且**正文与思考都累加**（`emitFlushed` 亦走 `track`）⇒ 纯思考流本就走 LENGTH，不是缺陷格。真实可达缺口**只有一个**：只有 `tool_calls` 碎片、零字符的流被掐断 ⇒ 旧判据 `textChars == 0` 短路成 STOP。
- **修法**：第 3 条改 `!state.hasEmittedAny`（复用既有谓词，未新增字段、未改其定义与 5 处重试消费点）。
- **首轮前提被证伪并回退**：初版把缺口定位成「纯思考」并新增 `reasoningChars` + `hasEmittedContent`，被生产写点证伪后整体回退（思考态在真实路径不可达，拿它当必红样本 = 自造缺陷）。
- **判据**：`TerminationReasonTest` 4 条（1 必红 + 3 正控）。
- **必红**：退回 `textChars == 0` ⇒ **仅** `toolFragmentsOnlyIsTruncation` FAILED、`rc=1`；还原 sha256 `eee44903…` 逐字节一致，复跑 4 条全绿（`evidence/raw/w69/mutation_termination_*.txt`、`g4_termination_targeted.txt`）。
- **消费面（不越界）**：`TurnLoop` 的 `ToolCalls` 分支丢弃 `finishReason`、`RunState.finishReason` 无写点 ⇒ 该情形**用户可见行为不变**；本修复消除的是「引擎终帧裁决值为假」。接进诊断卡属另一条行为改动，另开波。
- 四态：`✅`（引擎层，JVM 行为级）；端到端 `⛔vacuous`（真机无法稳定构造该断流）。

## 步 3 · 代码修复 B（`W6-08` G10 行数口径）

- **事实**：`wc -l` 数换行符 ⇒ 缺尾换行的末行被静默漏算 1。唯一成因 = `core-agent/.../loop/CalibrationPolicy.kt`（`wc` 30 / `awk` 31，末字节 `}` 无 `\n`）。全仓 `src/main` 237 个 `.kt` 中缺尾换行**仅此 1 个**（台账原记「0 个」已订正）。
- **修法**：`arch-guard.sh` 新增 `count_lines()`（`awk 'END{print NR}'`）为唯一实现，G10 逐文件 + G12 门面改用。`LINE_CAPS`/`TOTAL_LINE_CAP`/`AGENT_RUNNER_CAP` 未动。
- **数值**：G10 合计 **39681**（同树旧口径必报 39680）；`core-agent 6328/6500`、`core-design 12565/12600`（余 35）、`core-kernel 449/450`（余 1）、`app 1597/1600`（余 3，本波未触碰）、G12 199。
- **判据（判据的判据）**：selftest 新增缺尾换行 case（301 行内容、末行无 `\n`）—— 旧口径数成 300 ⇒ 不红 ⇒ case FAIL；新口径 301 ⇒ 红；夹具三重自检 `awk`=301 / `wc`=300 / 末字节非空。
- 四态：`✅`（`g2` / `g3` / `mutation_g10_count_red.txt`）。
- **观察项（本波不新开挂账）**：G10 在「零违规」分支不打印合计行数（`detail` 里才有），故 39681 由 VERBOSE 行与逐模块值复算得到；建议 W70 让正常态也打印合计，属展示性改进、非判据缺陷。

## 步 4 · 闸门

| 闸 | 结果 | 证据 |
|---|---|---|
| 1 `assembleDebug` | 见固定字段行 `DET_1` / `DET_2` / `MUTATION_CYCLES` / `INSTALLED_SHA` / `FINAL_SHA` | `evidence/raw/w69/g1_assemble_deterministic.txt` |
| 2 `arch-guard` | `PASS ok=27 vacuous=1 violation=0 fault=0` | `evidence/raw/w69/g2_arch_guard_w69.txt` |
| 3 `selftest` | **31/31** | `evidence/raw/w69/g3_selftest_w69.txt` |
| 4 `fulltest` | **915 / 0 / 0 / 0**，15/15 模块 | `evidence/raw/w69/g5_fulltest_w69.txt` |

## 步 5 · 真机（W24-01 四态 + 回归）

| 格 | 形态 | 判定 | 证据 |
|---|---|---|---|
| D1 | 回声 ping → pong（1.8k in / 33 out） | ✅ | `dev_w24_light_preview.png`（同帧含回声与浅色预览） |
| D2 | 浅色 × 预览（思考块 2 行） | ✅ 米底深字、可辨 | `dev_w24_light_preview.png` |
| D3 | 深色 × 预览 | ✅ 深底浅字、无纯黑面板 | `dev_w24_dark_preview.png` |
| D4 | 浅色 × 全展开 | ✅ 长推理可读 | `dev_w24_light_expanded.png` |
| D5 | 深色 × 全展开 | ✅ 长推理可读 | `dev_w24_dark_expanded.png` |
| D6 | 展开动画中间帧 | ✅ 过渡期文字仍可辨 | `dev_w24_dark_midframe.png` |
| D7 | 断流 LENGTH 真机 | ⛔vacuous | 无法稳定构造「工具碎片吐一半断流」 |
| D8 | MCP 端到端 | ⛔vacuous | 用户指令本波不测，只作理论推演 |
| D9 | journal / 1M 满窗 | ⛔vacuous | 未行使；1M 永久不得写通过 |

**结论**：W24-01 四条缺陷形态（双层 THIN / 展开首帧零尺寸进 AGSL / 浅色黑底黑字）四态**均未复现**；状态仍 `OPEN`（销账权在用户）。

## 步 6 · 台账

- 216 行 / **45 CLOSED / 160 OPEN / 11 CARRIED**；段数 43 → **44**；零 `W69-` 行、零销账。
- 行级留痕：`W9-09`（代码已修 + 缺陷面订正 + 消费面边界）、`W6-08`（处方升级 + 「0 个」订正为 1 个）、`W24-01`（四态已行使）、`W11-04`（时点限定）。四行状态均 `OPEN`。

## 步 7 · 收尾计数

按裁 1 终止句：本波只声明**交付判据 = 代码提交 `3f517d6` 的那组双 run**（Secret scan `46264642688` success / Build `46264642785` success，四字段公开 API 按 `head_sha` 实取），不逐号累计、不宣称某提交是 tip；此后提交按 W29 降级。W68 历史计数已订正为 `5 提交 / 7 条 run`。三处同值。

## 边界（不写成通过）

1. W9-09 只到引擎终帧裁决；内核 `ToolCalls` 分支仍丢弃 `finishReason`，用户可见行为不变。
2. 真机四态只证明「缺陷未复现」，不构成销账。
3. `DET-2` 若为 `WARN` 必须写明「行为回归在包 X、交付包 Y 未装机」。
4. 1M 满窗真压、MCP 端到端未行使。
5. 销账权在用户，主理人不代裁。
