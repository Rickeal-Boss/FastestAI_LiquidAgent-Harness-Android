# W86 派单卡 — 代码波：SSE retryMillis 消费 / 4B 模型智商判定 / 分歧裁决

> 基线 `main e63cd0b`（W85 CI 回填 tip）。现役仓 `harness-v2`。
> 四份外审（呈主理人线 R1 / 深度线 R2 / 深夜线 R3 / 校验器自账线 R4）；分歧逐条裁决见 §二。
> **本波定性：W85 后第一个代码波**。连续三波（W83/W84/W85）零 `.kt` 后首次落生产代码：SSE `retry:` 帧的 `retryMillis` 消费（A-9，积压十四波）。新增 3 个 Kotlin @Test（958→961）、零阈值变更、零新增 Gradle 模块 / CI job、不动状态列、不新增 `W86-` 行。

---

## 一、用户裁决与输入（逐字登记，不推断）

| 项 | 用户逐字/脱敏转述 | 本波落实 |
|---|---|---|
| 节奏 U5 | 「依旧不要『判据升级→全空转→重新取证』零改动循环」 | 本波落真 `.kt` 行为变化：`retryMillis` 从零消费到驱动退避，必红变异 M1-M5 有实跑红证据；不扩张门禁/判据面 |
| 模型 4B | 「额外测试 NV Bolt E4B 这类 4B 模型，如果是模型智商问题则未来不测」 | 同波同机对照组三题 vs 4B 三题四态判定，实测判模型侧智商问题（详见 §三/验收物） |
| 端点 U3 | 「API 免费多模型节点多个模型供测试（all 40rpm, free endpoint），密钥留真机」（脱敏转述） | 真机对照组 + 4B Endpoint 行使；密钥留设备不回灌；证据用代称 |
| MCP U4 | 「MCP 暂不测试，仅作理论推演」 | ⛔vacuous 维持，不新增端到端判据 |
| 流程 | 「先本地功能测试及 adb 调试（工作空间里编译工具），真机测试没问题老规矩推仓库及 CI 构建」 | 本地闸门链全绿 → 真机闭环 → 推仓 → CI 四字段 |
| 唤醒 | 「设备先唤醒屏幕，记忆三步法」 | KEYCODE_WAKEUP + KEYCODE_MENU + swipe，醒屏确认后才装包/点按 |
| 回灌 | 「按往常回灌脱敏 deviceLogTail，不回灌截图/整段 logcat/凭据/未打码账号字段」 | deviceLogTail 仅判据行（run cancelled 三行脱敏时间戳）；端点标识/密钥零回灌 |
| 交接 U6 | 「handoff 不把推断写成事实」 | 推断标【推断】；实测/外审值/推断分栏 |
| 制品边界 | 「交外审制品清单不含会话历史、凭据、端点标识、建议下一链做什么」 | 交接 §十 硬边界；本卡片 §三 判定用代称 |

**未给值、本波悬置（不代裁）**：`core-design` 模块级拆分；`core-kernel` 二选一；发现 A；两版《我的裁决》定版；账本体检波（A-11）；`empty=8` 分类；终态锚搬 CI（R1 §7.2）；`--redact-hits` 门禁显示层掩码。

---

## 二、外审分歧逐条裁决（四份报告，主理人裁定）

| # | 分歧 | 裁决 | 依据 |
|---|---|---|---|
| 1a | 3b-ext 受控占位符白名单（R2 P3-5 vs W85 B-1「维持纪律」） | **维持否决**，采纳对 B-1 理由①②的批评（理由③被本波证据证伪，改写为「收窄扫描面=洞 + 与 CI 不可绕过口径不一致」） | W47/W82/W83 收窄即成洞；方案席逐条核实 |
| 1b | `--redact-hits` 显示层掩码（R2 §7.3） | **本波不做，登记后续候选** | 本波聚焦真代码波，门禁脚本改动稀释主线、触发额外 selftest 与 secret-scan 风险（主理人覆盖方案席「加」的建议） |
| 2 | 终态锚搬 CI / build.yml 加 evidence-anchors job（R1 §7.2 称最高杠杆） | **本波不落地**，整体悬置待用户方向字面；只采纳「防手写」内核（head/at 由 git/date 生成） | 改 job 数=方向变更，按 M1 保留单点授权；与 `w85-dispatch.md:5`「零新增 CI job」和 R1 §7.5「不回改已锚字节」冲突；将来落地形态=并入现有 unit-tests job |
| 3 | W16-03 拆分 / core-kernel 二选一 / 发现 A / 两版定版 | **全部悬置，不写第 16 段仪式注记** | 用户未给值；销账权与排期权在用户（知识库 §10） |
| 4a | journal 计数不自洽（R1 P3-1） | **随批文字订正**：贴机器实跑值；`journal-audit.py` 登记后续候选，不新建 | 新建工具=重演 U5「判据升级→零改动循环」 |
| 4b | P2-4「真收」名不副实 | **随批**：验收物每项写「已交付(路径行号)/部分(差什么)/未做」 | R1 §7.1「证据修补不单独立波」；W86 不单开第四个收口波 |
| 5 | W85 自身后到件未登记（呈主理人 P1-1/P1-2） | **随批**：新件登记 + 旧件注记，字节不动 | R1 §7.5 回改已锚会连锁重锚；W85 冻结件字节不动 |
| 6 | retryMillis 纯 retry 帧窄修解析器（方案席 v2 主张） | **本波不改解析器**，登记已知边界；引擎侧同帧消费已是真行为变化 | 主理人先裁决「必须窄修」→开发席实证「同帧可达、真行为变化、窄修扰动 958 中 SseEventParserTest」→主理人撤销窄修（证伪优先） |
| 7 | M4（`:319` 改 null）变异 | **如实登记 VACUOUS**：`:319` 进入条件已保证 hasEmittedAny=true ⇒ shouldRetry 的 !emittedText 恒 false ⇒ 引擎不重发、该字段从不进 backoffMillis | 开发席实证 + 主理人复核控制流；不冒充通过 |
| 8 | M1 归属（KDoc「均已实跑」vs 审查席「M1 未跑」） | **采信开发席证据**（其此前已跑 M1：RED 505ms + sha 还原）；主理人补跑为独立复核（RED 506ms + sha 还原），双证据叠加；P1-1 撤销 | 双方证据澄清，非虚报 |

**裁决分布**：方向=代码波 1（retryMillis）/ 否决 2（1a/1b）/ 悬置 5（2/3/4a脚本/6 解析器窄修/部分证据层）/ 随批 3（4a文字/4b/5）/ 实证澄清 2（7/8）。

---

## 三、执行路线（代码批 + 证据批 + 收尾批）

| 批 | 内容 | CI 预期 |
|---|---|---|
| 1 代码批 | `RemoteLlmEngine.kt`（合并函数 + SSE 捕获 + 五处 Retryable）/ `RemoteLlmEngineSseRetryTest.kt`（3 @Test）/ `build.yml` EXPECTED_TESTS 958→961 | Build 跑（.kt 改动）+ Secret 跑 |
| 2 证据批 | `evidence/raw/w86/` 16 件（g0/g2/g2b/g3/g4/g5/g6/check_anchors×2/det/device_probe/device_log_tail/journal_tail/changed_files_report/MANIFEST + 2 脱敏前诊断件） | Secret 跑；Build 跑（evidence/raw/* 触发） |
| 3 收尾批 | w86-dispatch + w86-acceptance + handoff + 台账 W86 段 + 绿纸 | Secret 跑；Build 按 paths-ignore 跳过（纯 .md） |

### 3.1 必红变异清单（实跑，红→还原→绿 + sha 逐字节一致）

| 变异 | 判据 | 结果 |
|---|---|---|
| M1 删 SSE 捕获行 | 正控1 `sseRetryFrameDrivesBackoffOnZeroOutputRateLimit` | RED（506ms，回落 500ms 首档）— 开发席先跑 505ms，主理人独立复核 506ms |
| M2 merge 翻成 `sse ?: http` | 正控2 `httpRetryAfterHeaderWinsOverSseRetryFrame` + 纯函数 | RED（3080ms） |
| M3 `:276` 改回 null | 正控1 | RED（503ms） |
| M4 `:319` 改回 null | — | **VACUOUS**（如实登记，不冒充通过） |
| M5 `awaitStopDuringBackoff` → `delay` | 既有 `RemoteLlmEngineBackoffStopTest` | RED（TimeoutCancellationException） |

还原态 sha = `3bcbb9f042356d11c228deeb93721ddaf481ff4ce7f1bf9db17af04dbf3a9f04`，全程 cp 备份仓库外、零 git 写命令。

### 3.2 已知边界（如实登记）

- 纯 `retry:` 帧（无 data 行）被 `SseEventParser.decodeFrame():204` 的 `!hasData` 丢弃，retryMillis 到不了引擎；本波按裁决不动解析器，正控用「retry 与 data 同帧」合法形态。登记后续候选，不写成通过。
- `:319`/`:359` 的合并值属数据一致性改动、当前不被引擎退避循环消费（shouldRetry 的 !emittedText 判不可重试），不冒充行为判据。

---

## 四、风险与历史坑

1. **绿纸 blob 漂移**：收尾批后算 blob、内容 sha256 先登记（W79 三饮教训）。
2. **DET 口径**：删包重建两次比 sha（本波 `e1ec0bb1…` 两次同值）；装机包 pm path 拉回比同值。
3. **行尾 LF**：绿纸 LF 口径；证据件 Python 归一 LF。
4. **3b-ext / 端点标识脱敏**：全证据目录 16 件复扫零命中；g2/g2b 归档抬头本机路径脱敏为 `<workspace>`；门禁默认态三路全 0、selftest GREEN。
5. **subagent 写冲突**：≤4 路；审查轮 vs 开发轮隔离；主理人 M1 变异与成员 stand down 同步。
6. **@Test 严格计数**：958→961，同提交对账 `build.yml` EXPECTED_TESTS。
7. **行数闸门**：RemoteLlmEngine.kt 458/500（余 42），core-engine 1878/2600，全仓 40252/42500。
8. **真机时序**：停止三证首次跨工具调用点停止过晚（cancelled=false）判操作问题，重取在同脚本内动态 dump 坐标闭环成功（cancelled=true）；不写成 app 缺陷。
9. **号段**：非用户给值不新增 `W86-` 行；handoff 禁 `W[0-9]+-[0-9]+` 字面（G20）。
