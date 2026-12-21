# W79 派单与分歧裁决 — 证据归属 supersede / 取消判据补强 / 判据边界订正

> 基线 `main e692722d3976`（W78 终态，6 提交；交付锚 `d8ed1b6`，双 run `46709697936` / `46709697999` 全绿）。
> 输入四份仓外审查件：《W78 深度审查·挂账分析与 W79 路线修补建议》《W78 深度审查—取消窗口封口与上波 P1 断根及 g0 声明射程核验》《W78 逐行深度审查与历史挂账处置方案》《W19–W78 跨度审查 + W74–W78 逐行深审》。
> 性质：本件只记**裁决与执行范围**；结果与证据见 `docs/analysis/w79-acceptance.md` 与 `evidence/raw/w79/`。
> 行号口径：下文 `文件:行` 一律按**基线 `e692722`** 计；W79 落笔后台账行号会漂移，复核以引文内容为准。
> 隐私：不含端点标识、凭据、设备型号、本机绝对路径与会话历史。

## 〇、外援通道状态（如实登记）

| 通道 | 结果 | 处置 |
|---|---|---|
| 专家团方案席（solution-strategist） | spawn 成功但 17m56s 后 **429 token plan entitlement exhausted**，零落盘 | 按派单铁律主理人接手补完，**不重试 spawn** |
| particle-free-agent-pool（用户指定「打杂任务全交」） | 环境检查 `ready`，但 4 个子 Agent **全部 404**：`This model is unavailable for free. The paid version is available now`（`particle-ai/particle-1:free` 上游免费档下架） | 按 skill 错误码处理：免费路由不可用 ⇒ 停止分发、主理人接手；**未改 `models.json`、未回显 key** |

两条通道均非本仓代码缺陷，登记为环境事实，不推断为账户额度问题（404 文案明确是「免费档不可用」，不是 quota）。

## 一、四份报告的裁决总表

| # | 报告论断 | 裁决 | 依据（现役树实核） | 动作 | 四态 |
|---|---|---|---|---|---|
| 1 | 报告① P1：`journal_pair_w77_recount.txt` 与 W76 `journal_pair_w76.txt` 对同一 runId 归属互斥、未 supersede | **成立** | `journal_pair_w76.txt:3,10` =「W76 终态 48 行 / 新增 7 对」含 `6cace7c7…`；`journal_pair_w77_recount.txt:5,10-11` = 同一 runId「W76 48 行快照之后的第 25 对波间 run」。两件实物已读 | 在台账 **W76 段 + W77 段**各补一句 supersede（该 runId 以 W78 recount 归属为准）；**不改任何证据件字节**（W78 MANIFEST 21 件已锚定，改字节需重跑 verify + 更新绿纸锚点链） | ✅ 可复核（两件第 3/10/11 行实读） |
| 2 | 报告① P2-1：绿纸双 hash 值对但 blob id 无复算入口 | **成立** | W78 段原文只给 `git show HEAD:… \| sha256sum`；实算 blob id `d697116f…` = `git hash-object` 值 | W78 段 / handoff §九 补两条命令并列：`git hash-object`（40 位 blob id）+ `git show … \| sha256sum`（内容 sha256） | ✅ |
| 3 | 报告① P2-2：同波两笔代码提交方向反转未留订正记录 | **成立** | `0748118` 注释「停止按钮由 isBusy 驱动」在 `d8ed1b6` diff 中删除；全树 `isBusy` 14 处命中零 UI 消费者 | W78 台账段 + handoff §三补过程注记「主批误判 → 修复批回位」，不回改历史原文 | ✅ |
| 4 | 报告① P2-3/4：派单卡 §七数字旧值、build.yml 中间态 954 | **弱成立** | `w78-dispatch.md:151` 已有「读数以验收物与 g2 为准，本表不再逐值回填」声明；`build.yml:216-217` 的 954 是真实计量过程（951+3=954、954+1=955） | 派单卡加「W79 终值对照」抬头（40129→40134、1792→1795），**不删原表、不删 build.yml 注释**（删过程记录反而丢失对账链） | ⚠️ 口径标注非缺陷 |
| 5 | 报告① P2-5：`stop()` 跨重试无独立行为判据 | **成立** | `AttemptCancellation.kt:21-22` KDoc 自述「目前无独立行为判据」；`AttemptCancellationTest` 三条只覆盖首次尝试 | 新增 1 条 `@Test`「stop 后每次 register 立即 cancel + beginRun 复位后不再粘滞」；两条必红变异实测 | ✅ 行为级 |
| 6 | 报告① P2-6：`beginRun` 直连契约无机械判据 | **成立** | `LlmEngine.kt:71` KDoc 声明直连调用方须自行调 `beginRun`，生产接线已有 `EngineRunResetWiringTest` 钉住 | KDoc 明确标「契约级（非行为级），不冒充已验证」，不补判据（避免判据升级循环） | ⚠️ 明示边界 |
| 7 | 报告① P2-7：「四纸同 head」少算两件 | **成立** | 实读 g0/g2/g3/g4/绿纸/`changed_files_report` 六件第 1 行全 `d8ed1b6` | handoff §九 + 台账 W78 段改「六纸同 head」 | ✅ |
| 8 | 报告③ P3：`maxFrameBytes` KDoc 写「单帧上限」但实现含分隔空行 | **成立（仅文档）** | `SseEventParser.kt:48-52` KDoc 无分隔符口径；`:206` 断言按 buffer 字节 | KDoc 补「帧 = 内容 + 分隔空行（≤2 字节），上限保守 2 字节；正常帧 KB 级不受影响」，**不改代码与阈值** | ✅ 文档级 |
| 9 | 报告③ P3：`EngineRunResetWiringTest` 阶段 3 空事件假绿 | **成立** | `:96-99` 只断言 `none{isCancelledFinish()}`，第二次 run 零事件时平凡成立 | 补 `assertTrue(recording.events.isNotEmpty())`；变异强制 false ⇒ 判红 | ✅ 假绿封堵 |
| 10 | 报告④第 0 车：M2 `loadSkillNames` 仍 `catch (t: Throwable)` | **不成立（引文过时）** | 现役 `ChatSkillInput.kt:28-30` 已有 `catch (c: CancellationException) { throw c }` 前置，再 `catch (Throwable)` 是磁盘 IO 兜底，与正例一致；全仓 20+ 处 `catch(Throwable)` 多为工具结果兜底（前置 CE 重抛），一刀切会造成口径分裂 | **不改**，登记为「已闭合、报告引文时点差」 | ⛔ 不适用 |
| 11 | 报告④第 0 车：发现 A（非 OR style 无条件发 `enable_thinking:true`） | **成立但属方向项，本波不代裁** | `OpenAiCompatibleAdapter.kt:253/259` 无条件 true 属实；`ReasoningBody.kt:32` 仅 OR style 按 `effectiveThinkingMode` 三态。修法需联动 ① wire 语义 ② `hardOffDowngraded`（`EndpointCapabilities.kt:278-279` + `canHardOff` 要求 OR style）③ UI 文案 `adv_hard_off_downgraded` | 登记为 M1 方向项；潜伏面（非 OR style + supportsReasoning 组合是否真实存在）未证，不写成用户可见缺陷；**不补判据**（补判据会锁死当前 wire 行为） | ⚠️ 方向待用户 |
| 12 | 报告①②：cancel() 窄窗（isStreaming 置位到 activeRun 登记之间）封口 | **成立但不封，维持登记** | 主理人自检：`AgentRunner.kt:118-125` 全是**同步无挂起点**代码；生产 `ChatViewModel` 的 `run()`/`stop()` 都在 `viewModelScope`（Main dispatcher，单线程无抢占），另有 `runGate` 四次早退兜住。报告①建议的「预登记句柄」会让 `cancel()` 在 `beginRun()` 复位**之前**调 `engine.stop()`，反被复位抹掉——与 W78 刚封住的 P1-3 直接冲突；且同步窗口无法在 JVM 构造必红变异（违反「一个行为一条必红」铁律） | 维持 W78 原文「未封、另波处理」；不写「已修复」；本注记给出不封的技术依据 | ⚠️ 未封（有据） |

## 二、台账结构治理（报告③ A1/A2/A3）——不采纳

| 建议 | 裁决 | 理由 |
|---|---|---|
| A1 合并承接链把 OPEN 154→~40 | **不采纳** | 改状态列 114 行 = 大规模销账/降级，属 M1「方向变更 + 销账权」；用户本轮未给字面。报告③自己也写「合并 ≠ 销账」，但状态列从 OPEN 转 CARRIED 就是状态变更，不能只说「登记形态」 |
| A2 永久边界 1M/MCP/git 转 CARRIED | **不采纳** | 同上；且 R4「1M 永久不得写通过」是独立裁决，转成 CARRIED 不等于写通过但会改变挂账计数语义，需用户字面 |
| A3 验收物 schema 校验脚本入 CI | **不采纳（本波）** | 新增 CI job 触发 M3 冻结净 0；且「判据升级→重编→重取证」正是用户明令禁止的循环。如后续解除禁令需独立开波 |

## 三、本波代码批（唯一代码提交）

| 文件 | 改动 | 判据 |
|---|---|---|
| `core-engine/.../AttemptCancellationTest.kt` | +1 `@Test`：`stopDuringAnAttemptCancelsEveryLaterRegistrationUntilRunStart` | 两条必红变异（register stopped 分支失效 / cancel 不置 stopped）均 rc=1，还原 sha256 一致 |
| `core-data/.../EngineRunResetWiringTest.kt` | 阶段 3 补 `events.isNotEmpty()` 假绿断言 | 变异强制 false ⇒ rc=1 |
| `core-net/.../SseEventParser.kt` | KDoc 补「帧含分隔空行」口径 | 文档级，不改行为 |
| `core-agent/.../engine/LlmEngine.kt` | KDoc 补「直连契约非行为级」标注 | 文档级 |
| `.github/workflows/build.yml` | `EXPECTED_TESTS` 955→**956**（+1 行为用例，同提交对账） | `^\s*@Test\b` 严格口径 |

**守卫面未动**：`LINE_CAPS` / `TOTAL_LINE_CAP` / `VACUOUS_BASELINE` / 模块数 / CI job 数 / 任何阈值常量。

## 四、本波记录批

- 台账 W76 段 + W77 段：journal 归属 supersede；W78 段：绿纸双 hash 入口 + 六纸措辞 + busyState 过程注记。
- `handoff-20261201-wave78.md`：§九 双 hash 入口 + 六纸订正；§三 过程补记。
- `docs/w78-dispatch.md`：§七 终值对照抬头（不改原表）。

## 五、边界声明

- MCP 仅理论推演 ⛔vacuous（用户本轮明确「暂不测试」）；1M 满窗 R4 永久不得写通过；doze 路径 (b) 关账。
- 销账权在用户：`W24-01` / `W16-03` / `W3-04` / `W6-05` / `W9-07` 状态列不动、零 `W79-` 行。
- handoff 不把推断写成事实：未触发的判据写「未触发」，不写「通过」；环境失败（429/404）写事实，不推断为额度问题。
- 外审报告原文不整件入档；制品不含会话历史 / 凭据 / 端点标识 / 设备序列号 / 本机路径 / 整段 logcat /「建议下一链做什么」。


## 六、CI 首次判红与脱敏断根（如实登记）

- 首推 tip `6ea1848` 的 Secret scan run `46816662163` 判红，失败 step = `3b-ext`（gitleaks / trufflehog / Install trufflehog 均 success，非凭据命中）；Build `46816662212` success。
- 本地 `bash scripts/w46-local-secret-gate.sh` 三路 0、`git grep` 复现绿，但 CI 仍红；rerun（attempt 2）仍红 ⇒ 确定性命中而非基础设施抖动。逐字节复扫 tracked 树定位根因：`evidence/raw/w79/g2_arch_guard_w79.txt:2` 与 `g3_selftest_w79.txt:3-4` 三行含本机工作区绝对路径（盘符挂载形态，按隐私纪律分段拼装、此处不写字面），属 W49 同型「证据入仓带本机路径」红线。
- 处置：三行脱敏为 `<workspace>` 占位符（W68 先例），全树八类字面 + hostname 态复扫 0 命中；重出 MANIFEST 与绿纸（首版 blob `a294b9e5…` 作废，中间态 `b2baaf79…`；**终值 `8bb09417…`** —— W80 复核订正，派单卡当时未随 `b416be9` 更新），三处 hash 登记同步更新；重推复核。
- **不写**：不写「CI 首红是抖动」、不写「门禁假阳」——命中真实存在，是本地复刻 `git grep -F` 多 `-e` 路径与 CI Linux 行为差异导致漏检。**W80 复核（W81 补登，不改本句历史结论）**：该「多 `-e` 行为差异」说法经受控探针**证伪** —— 同一文件同时含两形态时 `git grep -nIF -e A -e B` rc=0 正常命中，多 `-e` 无漏检；真因是路径**拼写不在硬编码集合内**（详见 `w80-dispatch.md` §一 #7 与门禁脚本形态段注释）。本句保留为 W79 当波结论，读时以本复核为准。
