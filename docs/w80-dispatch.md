# W80 派单与分歧裁决 — 退避可打断真修 / 判据射程补齐 / 门禁形态加固 / 证据锚点订正

> 基线 `main b49a80f`（本地 ahead 1：W79 交付 tip `0f49d36` + 纯文档回填 `b49a80f`；远端 `0f49d36`）。
> 输入三份仓外审查件：《W79 深度审查与挂账分析及 W80 修补建议》（下称 R1）、《W76–W79 四波审查与挂账分析》（R2）、《W79 深度审查 · 挂账分析与 W80 路线修补建议》（R3）。
> 性质：本件只记**裁决与执行范围**；结果与证据见 `docs/analysis/w80-acceptance.md` 与 `evidence/raw/w80/`。
> 行号口径：`文件:行` 按基线 `b49a80f` 计；落笔后行号漂移，复核以引文内容为准。
> 隐私：不含端点标识（模型名 / URL / provider 名）、凭据、设备型号序列号、本机绝对路径、会话历史。

## 〇、外援通道状态

| 通道 | 结果 | 处置 |
|---|---|---|
| 专家团方案席（solution-strategist） | 本波**未派**：三份审查件已把分歧点逐条列到 `文件:行`，主理人可自裁 | 不派、不推断额度 |
| 子 Agent（android-developer / ci-workflow-specialist） | 两路并行、文件域互斥 | 主理人在收口前**不写**其文件域 |

## 一、三份报告的分歧裁决总表

| # | 议题 | R1 | R2 | R3 | 裁决 | 依据（现役树 / 实测） |
|---|---|---|---|---|---|---|
| 1 | W79 总体定性 | 代码零缺陷、证据链 1 P1 + 3 P2、挂账漏注记 | **达标**（强调 supersede / vacuous 两个结构性处置） | 代码 P0=0；证据与收尾 **3 条 P1** | **分面定性**：代码面达标；证据面不达标。三家对事实面无冲突，评分口径不同（R2 评方法与代码，R1/R3 评锚点与收尾） | 三份报告对同一事实的取值一致（40134/40143、6013550/6ea1848、1764/1741） |
| 2 | CI 四字段未回填 | P3「回填位为空」 | 已闭合（tip 双绿） | **P1-1** | **R1/R3 的基线过时**：两份审的是 `0f49d36`，未含 `b49a80f`（纯 .md 回填，三处同值）。**W80 开工前已闭合**，本波只需随推送带上、不重写历史结论 | `grep` 三处均含 `46817553244` / `46817553280`；本地 `ahead 1` |
| 3 | `g2` 是 W78 基线复跑 | **P1** | 只给 40134 vs 40143 差 | P1-3 附带 | **成立**。W79 四闸门取证于 `e692722`（代码提交前），交付树无 arch-guard 证据。W80 在交付树重跑并另存 `g2_arch_guard_w80_final.txt` | g2 第 3 行 head、+9 行来自两处 KDoc |
| 4 | 绿纸 head / 字节数 | P2 | 未提 | **P1-2** | **成立**。实测：纸内 `head = 6ea1848…`、blob 1741 B（LF）/ 内容 sha256 `1064f88e…`；三处文档写 `6013550…` / **1764 B**（CRLF 工作树口径）。W80 三处订正 + 显式双口径 | `head -1` / `git cat-file -s` / `wc -c` |
| 5 | `g0` head 文档值 | P2 | 未提 | P1-3 | **成立**。实物首行 `head = e692722… dirty=yes`；文档写 `6013550… dirty=yes`。W80 改为基线值 + 注明工作树内容 | `g0_secret_gate_w79.txt:1` |
| 6 | 本地 secret gate 通用盘符绿过 | **P2** | 只建议「形态表标注首判波号」（未测通用形态） | 未提 | **成立，R1 更精确**。八类形态硬编码，`E:/…` 与 `D:\…` 实测 GREEN。W80 本地 + CI **同口径**补通用形态，selftest 加两态 | 见 §三 探针表 |
| 7 | W79 首红根因「`git grep -F` 多 `-e` 与 CI 行为差异」 | 认为不成立 / 未证 | 采信 W79 登记 | 采信「很诚实」 | **证伪**。受控探针：同一文件同时含两形态，`git grep -nIF -e A -e B` **rc=0 命中**（多 `-e` 无漏检）。真因是路径拼写不在硬编码集合内。W80 在派单卡订正该句，并把它作为「门禁补通用形态」的直接动因 | 本波实测（探针文件已删） |
| 8 | 跨重试判据射程 | P3（闸级非引擎级） | 未提 | P2-4（同结论） | **成立**。W79 用例直接调 `AttemptCancellation`，不走 `RemoteLlmEngine` 重试循环。W80 补引擎级端到端用例 | 代码 |
| 9 | 阶段 3 只判「事件非空」 | P3 | 未提 | 未提（R3 把 W79 自捕列为加分） | **成立**。`Failed(CONFIG)` 也能让 `none{CANCELLED}` 平凡成立。W80 补 `Failed(NETWORK)` 断言 | 代码 |
| 10 | SSE 帧分隔符「最多 2 字节」 | **P3（事实错误）** | 采信「≤2B 口径」为加分 | 采信「承认 off-by-2 保守」为加分 | **R1 正确**。`extractFrame` 支持 `\r\n\r\n`（4 字节）⇒ 最坏值是内容 + 4。R2/R3 把错误口径当加分，属**采信未复算**。W80 改 KDoc + 补 CRLFCRLF 边界用例 | `SseEventParser.kt:134-163` 全文 |
| 11 | retry backoff 期间 stop 不打断 `delay` | P3（429 常见可升 P2） | 未提 | 未提 | **成立且值得真修**：`Retry-After` 上限 60s ⇒ 用户点停止后 UI 仍忙最多 60s。「请求不重发」成立，「停止即时收敛」不成立。W80 真修 + 判据 | `RemoteLlmEngine.kt:171` |
| 12 | cancel 窄窗 | 建议封口（W79 已反驳） | 认可不封 | 认可不封，建议登记为**长期边界** | **维持不封**，并按 R3 落成「长期边界」措辞（不再逐波写「另波处理」） | W78/W79 三层依据 |
| 13 | 台账治理 A1/A2（154→~40） | 建议（零工程量） | 未提 | 不采纳（M1 销账权 + M3 冻结） | **维持不采纳**。W80 零状态列改动、零新增 `W80-` 行 | 用户裁决权 |
| 14 | W81 是否开拆分三方波 | 建议 W81 | 未提 | 先订正证据基线再开 | **一致**：W80 只订正基线 + 小代码，不拆；`core-design` 余 0 是硬约束，W81 再议 | `arch-guard` 实测 |
| 15 | 3b-ext 形态表标注「首判波号」 | 未提 | **第 3 次建议** | 未提 | **采纳**（成本 0）：新增形态逐条带 `# 首判：Wxx`，并把「新证据入仓前必跑三路」写进收尾契约 | 报告 2 |

### 裁决后的一句话

**W79 的代码方向对、结构性处置（supersede / vacuous）对；错的是「处置动作自己制造的新证据」——重出一张纸后，说这张纸的三处话没跟。W80 不再做「判据升级→重新取证」的空转：只做 5 件能改变行为/能挡住下一次 CI 红的事（退避可打断、两条判据射程、SSE 口径、门禁形态），外加把三处锚点订正到实物值。**

## 二、执行范围（本波只做这些）

### A. 代码（真修，android-developer）

| # | 动作 | 文件 | 判据 / 验收 |
|---|---|---|---|
| A1 | retry 退避可被 `stop()` 打断：停止信号落在 `AttemptCancellation`（`resetForNewRun` 重建、`cancel()` 完成），retry 改 `awaitStopDuringBackoff(backoff)`，命中即 `Finished(CANCELLED)` | `AttemptCancellation.kt` + `RemoteLlmEngine.kt` | 新用例：首 attempt 429 + `Retry-After: 60`，退避中 stop ⇒ 服务端只收 1 次、2s 内 CANCELLED、无 `Failed` |
| A2 | 引擎级跨重试用例 | `RemoteLlmEngineBackoffStopTest.kt`（新，`stopDuringRetryBackoffDoesNotWaitForRetryAfter`） | 必红变异：删 `cancel()` 里的 `complete` / 退回 `delay` ⇒ 超时判红 |
| A3 | 阶段 3 补 `Failed(NETWORK)` 断言 | `EngineRunResetWiringTest.kt` | 死端口路径必须产出 NETWORK；CONFIG 失败不能冒充 |
| A4 | SSE 帧分隔符口径 2 → **4 字节** + CRLFCRLF 边界用例（`crlfSeparatorCostsFourBytesAgainstTheFrameLimit`） | `SseEventParser.kt` / `SseEventParserTest.kt` | 内容 = 上限-4 过、上限-3 抛 |
| A5 | `AttemptCancellation` KDoc 去掉「目前无独立行为判据」 | `AttemptCancellation.kt` | 文档与两级用例一致 |

> **G10 约束下的实现偏差（如实登记）**：停止信号原计划放在 `RemoteLlmEngine` 私有字段，但该文件 W79 后 498/500，直接加会顶爆单文件上限（实测 522）。改为落在 `AttemptCancellation`（≈87/500，模块 `core-engine` 1830/2600），`RemoteLlmEngine` 仅留 6 行调用 —— 服务端行为不变，且「退避窗口」与「Call 登记窗口」同属一个取消闸，语义更内聚。最终 `RemoteLlmEngine.kt` **499/500**。

### B. 门禁（ci-workflow-specialist）

| # | 动作 | 文件 | 验收 |
|---|---|---|---|
| B1 | 本地 + CI 3b-ext 补通用形态：任意盘符（正/反斜杠）、UNC、`/mnt/[a-z]/`、`/(home\|Users)/<name>/`；保留原八类 | `scripts/w46-local-secret-gate.sh` / `.github/workflows/secret-scan.yml` | 8 正例全 RED、3 反例全 GREEN；`--selftest` rc=0；默认全扫 rc=0 |
| B2 | 新形态逐条标 `# 首判：W80` | 同上 | 报告 2 第 3 次建议落地 |

### C. 证据与文档（主理人）

| # | 动作 | 落点 | 验收 |
|---|---|---|---|
| C1 | 绿纸锚点三处订正：head `6ea1848…`、字节 **1741 B（LF blob）**，并写明「工作树 CRLF 1764 B 不是锚点」 | 台账 W79 段 / `w79-acceptance.md` 步 7 / `handoff-20261202-wave79.md` §九 | 四字段与 `git hash-object` + `git show … \| sha256sum` + `git cat-file -s` 全等 |
| C2 | `g0` 描述改 `head=e692722…（W78 基线）dirty=yes` | 验收物步 4 / 交接 §六 | 与实物首行一致 |
| C3 | 交付树重跑 arch-guard，另存 `g2_arch_guard_w80_final.txt` | `evidence/raw/w80/` | 全仓 / 模块 / G12 与实际一致、`ok=27 vacuous=1 violation=0` |
| C4 | W19-09 行内 W80 注记（补 W79 两条裁决 + 本波 off-ledger 两项 + cancel 窄窗长期边界）；W80 段点名 W19-09 | 台账 | `check-row 80` rc=0 |
| C5 | 派单卡 §六 blob id `b2baaf79…` → `8bb09417…`；W79 段 40134 加时点注记 | `w79-dispatch.md` / 台账 W79 段 | 与实物一致 |
| C6 | W79 首红根因句订正（多 `-e` 证伪 → 形态拼写） | 本件 §一 #7 + 交接 | 不写成用户可见缺陷 |

### D. 真机（主理人）

| # | 动作 | 判据 |
|---|---|---|
| D1 | 四个免费池端点逐个行使（含 W79 未行使的两格） | 逐字回声 / 语义等价，如实登记未达 |
| D2 | 停止收敛（流式中的「停止」→ UI 回「发送」） | 回归 W77/W79，不退化 |
| D3 | journal 增量与配对 | 本波 run 数 = 新增行数/2，零孤儿 |
| D4 | 脱敏截图 + `deviceLogTail` | 应用栏整条打码、带内单色 / 带外差分 0 |

### E. 不做（明写）

- 不在本波开拆分三方波（`core-design` 余 0，须独立重构波）。
- 不动 154 行 `OPEN` 状态列、不新增 `W80-` 行、不新增 G 编号 / CI job。
- 不测 MCP 端到端（用户本轮明确只作理论推演）。
- 不写 1M 满窗真压为通过（R4 永久边界）。
- 不补「发现 A」判据（真机无 supporting-style 端点，⛔vacuous）。
