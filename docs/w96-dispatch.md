# W96 派单卡 — 审查债核修波（forcedCap 拆双量 / 改尺 / carrier 硬化 / 判据回归）

> 基线 `main 79287ab`（W95 批E tip）。本波承接四份 W95 外审报告的**分歧裁决 + 审查债核修**；不开功能车、不调上限、零销账。
> 裁决以现役源码逐条核实为准（证据优先、证伪优先、时点差证伪），不照搬报告结论。判定四态 ✅/⚠️/⛔/⛔vacuous。

## 〇、四份报告分歧裁决（主理人 + 方案席独立复核，11/12 预判一致 + 4 处精修）

| # | 分歧 | 裁决 | 根因 / 出口 |
|---|---|---|---|
| 1 | forcedCap 量纲（报告①P1-1 vs ③④「修法成立」） | ✅ 采纳①：拆 `compressCharCap`（整请求口径）/`shrinkCharCap`（body 口径） | `compress(charBudget)` 是整请求口径（`ContextCompressor.kt:91,153-155`），减 system 后塌成 1 ⇒ L1 char 维退化；③「修法成立」只核 shrinker 一路，被行为级测试掩盖。出口：C.1 账行 char_budget 判别必红 |
| 2 | carrier 载体（报告①③ vs ②「值得肯定」） | ✅ 采纳硬化：最小充分集机读 + 固定白名单(W9-08/W5-02) + 行内零注记反向断言 | 原脚本只查文件存在+形态，任意 ID 假绿。R4 四要素全文作人读要求、不逐字机读。出口：三变异必红 |
| 3 | 可见性 5 处 internal→public（报告②） | ⚠️ 登记采纳 / G 编号守卫驳回 | 铁律 M3 冻结净 0、零新增 G 编号。清单登记本波做；ClipboardTool 构造器暂不回退（生产封装风险 > 收益，KDoc 已说明） |
| 4 | calibrationChars→promptChars（报告③P2-4） | ✅ 采纳：进度判据改尺，保 998 | `GenerationRound:119,121` 仍用裸 calibrationChars（只算文本），纯图片被丢误判无进展。`calibrationCharsForRound`（cpt 标定）职责不同、不动。出口：C.2 纯图片重发判别必红 |
| 5 | 批E tip run `47530926918` | ✅ P0 优先级 0：交接 §七表内补登 | 批D 查 BASE_SHA ⇒ 下次 BASE=批E tip，差集必抓；API 实取 Secret/success/79287ab |
| 6 | G6 两禁边入 CASES | ✅ 采纳：35→37（35 变异 + 2 VAC） | 脚本用动态计数、无 EXPECTED 常量；只对账文档数字 |
| 7 | 端点数字第四次风险（报告③P1-1） | ✅ 采纳：g0_final 收尾重跑落 head/at、双值、删未落地表述 | 1584=批A时点 / 1587=W95终态 / 1588=W96终态local |
| 8 | W93 段 30/30（报告①P1-3） | ✅ 登记不追改；驳回回改历史段 | 现役台账段已被 W94 追认自洽；冻结铁律 > 回改 |
| 9 | 六件中间态跨波债（报告①§2.4） | ✅ 本卡 §二逐件表 | 零新增挂账号，与 ⓓ 九件同构 |
| 10 | 拆分三方 / W16-03 销账 | ⛔ 销账权在用户，状态列零动，只呈 | 216/53/153/10 维持 |
| 11 | 两处同批/顺序 | ✅ 同批同提交，calibration 优先（改尺在前） | 同处 overflow 链路，拆开有中间态回归 |
| 12 | 真机范围 | ✅ 回归确认定位 | forcedCap/改尺属 JVM 判据层，真机 ⛔vacuous；overflow_* 0 命中 |

**4 处精修（方案席）**：①「塌成1⇒L1恒放弃」夸张定性已订正为「char 维退化，targetChars 有 floor」；②无 EXPECTED=35 常量，只对账文档数字；③保 998 可行（改造既有用例形态，不新增 @Test）；④carrier 不做成「全文 vs 两 ID」二选一，取最小充分集第三态。

## 一、代码核修（Phase2，android-developer）

| 文件 | 改动 | 判别 | 四态 |
|---|---|---|---|
| `ContextBudget.kt` | 拆 compressCharCap/shrinkCharCap 双量；KDoc 订正（无夸张定性） | C.1 账行 char_budget>30000（旧态=1）必红 | ✅ |
| `GenerationRound.kt` | 进度判据两处 calibrationChars→promptChars | C.2 纯图片被丢后仍重发（旧尺不重发）必红 | ✅ |
| `GenerationRoundOverflowRecoveryTest.kt` | 既有 `inPlaceShrink...` 内补 C.1/C.2 断言 + requestChars 改 promptChars；不新增 @Test | 反向判别两态必红，恢复后复绿 | ✅（C.3 辅助同源 ⚠️ 随覆盖） |

行数：core-agent-loop main 净增 5 行（2912→2917/3100）；单文件 ContextBudget/GenerationRound 均 398<400。998 守恒、零新增 G 编号、上限零动。

## 二、六件中间态跨波债逐件表（报告①§2.4；零新增挂账号）

| # | 债 | 本波处置 | 到点值 / 截止波 |
|---|---|---|---|
| 1 | forcedCap compress 侧语义错配 | ✅ 本波修（§一） | 已销（判别 C.1） |
| 2 | carrier 载体内容未校验 | ✅ 本波硬化（§三） | 已销（三变异必红） |
| 3 | W93 段 30/30 错值 + 三处数字落空 | ✅ 本波在 W96 段显式登记（冻结件不追改） | 已销（登记闭合） |
| 4 | 批E tip run 未登记 | ✅ 本波 §七补表内行 | 已销（API 实取） |
| 5 | 两条新禁边未入 selftest CASES | ✅ 本波入表 35→37 | 已销（两 case 真响） |
| 6 | gen-ci-runs 窗口定级「未触发」错登 | ✅ 交接 §九 ⓒ 改登「W95 批B+C 实摔已触发」 | 已销（与 §七一致） |

## 三、判据硬化（Phase4，ci-workflow-specialist）

- `check-row-annotations.sh`：固定白名单 `W9-08 W5-02` + 结案语义锚「永久不得写成通过」+ 反向断言（前移至 covered 判定前）。三变异必红（空 carrier / 白名单外 ID / 行内补注记），正控 rc=0，还原 sha256 一致。
- `arch-guard-selftest.sh`：G6 两条回环禁边入 CASES，35→37（35 变异 + 2 VAC），37/37 PASS（434s）。

## 四、ⓓ 九件（沿用 W95 裁决，本波不翻案）

W22-03（W97 / 维持并列）｜W5-02（①同裁：条件触发+永久不得写成通过）｜W9-08（①同裁）｜W22-05·W23-05（集拍=维持）｜W22-02·W23-02（集拍=维持）｜沙箱 per-session（W97 / 维持 per-run）｜⑤ 会话管理（W97 / 维持现状）｜测试面板表述（集拍=维持 W92 纪律）｜`actions: read`（W97 / 保留最小权限）。

## 五、边界与未做（如实）

- W9-08 真机 400 自愈：device 侧 `overflow_forced_compress`/`overflow_shrink_inplace` **0 命中**；未触发 ≠ 通过；JVM 判据已行使；永久边界。
- 真机：单模型逐字回声 `PONGW96`（run d20c6773，tools=0）+ 第一 run c8e47f48 非逐字如实登记 + 自动压缩 below_trigger + 手动压缩 noop（均在迁移后路径）。
- MCP ⛔vacuous（仅理论推演、本波不测）；1M 满窗 R4 永久边界；4B / 第三方端点不测；截图不回灌、整段 logcat / 凭据 / 端点标识 / 账号字段零回灌。
- 分享字节闭环 / 停止三证沿用 W93/W92，不冒充本波行使。
- 报告③P3 悬空 KDoc（AgentRunJournal / ChatViewModel）：本波不扩 .kt 写入面，登记为待字面（截止 W97，到点值=随相关波次订正）。

## 六、可见性放宽清单（报告②；5 处，01-architecture.md 登记）

`ChatSkillInput`(object) / `NO_ENDPOINT` / `RUN_SETUP_FAILED` / `MANUAL_COMPRESS_NOOP` / `ClipboardTool` 构造器 —— W95 拆模块致 `internal`(按 Gradle 模块隔离) 跨模块不可见而提升 public，KDoc 已写原因，语义未变。本波只登记、不加 G 编号守卫。
