# W114 派单与执行记录 — 成批功能波（解冻 + 五波功能面合并批）

> **性质**：本波执行记录。用户字面（W114）：「读取记忆及上波 handoff 交接文档……现在以新方式进行 new.md；批准行数解冻（解冻.txt）；MCP暂不测试；老规矩进行本地功能 adb调试（工作空间里编译工具），老规矩推仓库及 CI 构建……收尾契约验收物按照新方式」。
>
> 判定四态 `✅/⚠️/⛔/⛔vacuous`；**未触发 ≠ 通过**。基线 `25b0ba0`（W113 tip，Build `48603194239` + Secret `48603193594` 双 success）。
>
> **批粒度（new.md 落纸）**：五波功能面一次派单，**合并为一批 = 一套证据链（`evidence/raw/w114/`）+ 一个台账段（W114 段，段 88 → 89）+ 一次外审（`index.md` 新呈递形态）**；期间不做逐波外审；批内**单笔 push**（主批 + 收尾批的契约㉒/证据绑定结构见 §六注）。三区分区（new.md）：A 区并行（源码/测试/治理物草案分轨）、B 区 Δ 上报（全局计数只报增量）、C 区绝对串行（整合席单人：全局标量落值 → arch-guard → fulltest → selftest → 编译 → 真机 → w55/w46 → gen-manifest → verify → 四处数字 → 契约㉒ → push）。

## 〇、用户输入 → 执行对账 + 常驻八件表（权威面，四处一致：本表 = 验收物 §二.1 = 交接 §五 = 台账 W114 段）

| # | 用户要求 | 执行 | 状态 |
|---|---|---|---|
| 1 | 读记忆 + 上波 handoff + 三份 W113 回执 | 全读；三份按 E-POOL 去重聚合（§E-POOL），2 个 P1 键逐条收口 | ✅ |
| 2 | 以新方式进行（new.md） | 三区分轨派单（A 区 3 轨并行 + 主理席 C 区串行）；Δ 表单点求和；一批一段一审；index.md 新呈递形态 | ✅ |
| 3 | 批准行数解冻（解冻.txt） | TOTAL_LINE_CAP 43500 → **46000**（W101 形态：先清理→按 W113 实测差额一次性拓→同波唯一一次修订）；全部同步面同笔（§二 批0）；重跑完整 52/52 | ✅ |
| 4 | MCP 暂不测试 | 未测 | ⛔vacuous（按指令） |
| 5 | 本地编译 → adb 真机 → 推仓 + CI | 见 §四/§五（数字以实跑为准）；android-verify-loop 老方法、工作空间绝对路径 adb | ✅ |
| 6 | 收尾契约验收物按新方式 | index.md（①基线 ②增量 ③已裁决常量 ④证据与制品 ⑤外审意见回执）+ 四处数字相等；清单落工作区根 `W114_外审制品清单.md`（不入库） | ✅ |

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数 46000 冻结（原 43500） | **用户 W114 字面「一次性到底」**：第 3 次也是最后一次总量扩容，绝对硬顶、不设预留、不结转；此后触顶只拆不拓 | **43601/46000（余 2399）**；LINE_CAPS 与 caps 基线未调（锚 294e1578 维持）；新额度功能代码占比 ≥70%（§三 登记） |
| 2 | tip run 递归死结 | 执行口径维持（收尾批结构性红直接不管；**tip run 登记义务不变**）；三选项终局仍待字面 | W113 tip 双 run `48603194239`/`48603193594` 本波首笔补登；本波 tip run 由 W115 首笔补登记 |
| 3 | 销账三件套（到点预设 / 真机构造 / 销账权） | 呈用户字面、不代裁 | 维持挂账 |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；D7 设计注落纸（`docs/notes/w114-dclass-rule-values.md` §三：数据根迁移的收敛路，供裁决参考） |
| 5 | 分支隔离新语义（A5） | 呈用户字面、不代裁 | 现状语义维持（共享沙箱 ⇒ 共享计划）；D5 fromCommittedBoundary 规则值落纸（不改语义） |
| 6 | g6 head↔树绑定截止波 | 呈字面给波号 | 本波起**双行语义**：主批纸 `head = <BASE_SHA>` + `tree = <write-tree>`（工作树绑定）；收尾批补 `commit = <主批 sha>`（提交树绑定，外审 API 可达）——EXT-C P1-2 收口 |
| 7 | 方向2 剩余口径 | 呈用户排期输入、不代裁 | 46000 已由解冻字面定值；UI 模块 cap 白名单本批未动（按实测需另批，两表同笔） |
| 8 | UI 大改放行门禁 | 用户 W108 方向 + 解冻字面「行位覆盖不等于 UI 大改放行」 | A–E 全类核销未齐 ⇒ UI 大改仍 ⛔ 不得先于核销；本批 B/D 类为功能面非 UI 大改 |

## §E-POOL —— 三份 W113 回执 → 去重聚合 → 水位 → 档位 → 裁决

**来源**（基线文档 = W113 `25b0ba0b`）：EXT-A《呈主理人_W113深度审查-赶工落纸核验与W114路线修补建议》（0 P0 / 1 P1 / 4 P2 + 3 P3）、EXT-B《W111-W113三波合审-Android线》（全绿 + 6 建议）、EXT-C《W113深度审查_判据加固与证据可复核性》（2 P1 / 3 P2 + P3）。

**解析层**（new.md）：按 `模块 × 失效模式 × 影响面` 去重，保留全部来源署名；同键结论冲突标 CONFLICT 合并成一张裁决清单，主理席裁决。

**水位计数**（去重后）：S1（P1）= **2 键**、S2（P2）= **7 键**、S3（P3）= **5 键**；来源 3/3。
**自动切档**：S1 ≥ 2 ⇒ **全幅执行批**——解冻 + E-POOL P1 全收 + B/D 功能面全开 + 治理收口（本批实际幅度，见 §二）。

| 意见ID | 来源方ID | 指向证据 | 严重度 | 期望验证 | 反证条件 | 方向裁决 | 本批处置 |
|---|---|---|---|---|---|---|---|
| E-114-B-01 | EXT-A P1 + EXT-C P1-1 | `build.yml:609` verify 无参；`check_selftest_paper` 文档「不传不执行」 | S1 | CI verify step 对最新波 g6 纸跑判据 | 出现「纸缺陷入链而 CI 全绿」时失效 | 是：判据进推送门禁 | ✅ 批1：`--selftest-paper-latest`（自动发现最新波）+ 老波零变化 |
| E-114-B-02 | EXT-C P1-2 + EXT-A P2-3 | 11 件纸 `tree = d193b64b…` API 404；`head` 仍 BASE_SHA | S1 | 交付树 API 200 可复核 | 外审按纸取不到本波改动时失效 | 是：补 `commit =` 绑定 | ✅ 收尾批：证据纸补 `commit = <主批 sha>` 独立行 + MANIFEST 重生成（§六注） |
| E-114-B-03 | EXT-A P2-1 | W112 四处「52/52 PASS」旁挂已判红锁件、无指路 | S2 | W112 四处各加一行指路 | 缺任一处指路时失效 | 否 | ✅ 四处注记（w112-dispatch / w112-acceptance / handoff-w112 / 台账 W112 段） |
| E-114-B-04 | EXT-A P2-2 | `w111-acceptance` :11/:65/:76 仍 3 处注入面 ✅ | S2 | 三处订正 ⚠️ 非排他 | 任一处仍 ✅ 时失效 | 否 | ✅ 三处已订正（【W114 订正】标注） |
| E-114-B-05 | EXT-C P2-1 | M3：伪造 `PASS ZZZ` + 52→53 旧判据 rc=0 | S2 | PASS 行须有出处 | 伪造行仍放行时失效 | 否 | ✅ 批1：check ⑥ 出处断言（PASS ⊆ CASES ∪ 控制白名单）+ 单测 |
| E-114-B-06 | EXT-C P2-2 | W113 tip 双 run 全树 0 登记（设计，W114 首笔义务） | S2 | 补登后 `--check-runs` rc=0 | 首推 verify 红时失效 | 否（既有契约） | ✅ 批1：w105/w111-dispatch §五 各 +2 行 |
| E-114-B-07 | EXT-C P2-3 | g8 纸 §5「54/690 同前」实为 55/699 | S2 | 数字订正 | 新纸仍写旧数时失效 | 否 | ⚠️ 锁件不改 → 勘误登记 §八 #1；本波新纸写实数 |
| E-114-B-08 | EXT-A P2-4 | 「甚至并发」（上轮审查席版）vs「多轨准备可并行」（执行版）两份字面不一致 | S2 | 确认权威面 | 两份字面继续分裂时失效 | **CONFLICT → 主理席裁决** | ✅ 裁决：以用户 W114 `new.md`（最新字面）为准——「C 区五条绝对串行不随赶工放宽」，并行射程 = A 区编写/审查/治理物草案；「甚至并发」按收窄版执行并留痕（本行即登记） |
| E-114-B-09 | EXT-A P3-3 + EXT-C P3 | g1 纸「终态」措辞时点差；单测「17/17」层级未标注；w113-dispatch:44 1857/1871 混用 | S3 | 措辞/标注订正 | 新纸复现同型混用时失效 | 否 | ✅ 本波 g1 纸措辞精确化（「.kt 终态守卫（证据件落盘前）」）+ 单测层级标注（20/80）+ 勘误登记 §八 #2 |
| E-114-B-10 | EXT-C P3 | `check_selftest_paper` 的 `cases` 仅 else 分支赋值（脆弱） | S3 | 重构成恒可算 | 重构后 cases 仍可能未赋值时失效 | 否 | ✅ 批1：⑥ 断言在 cases 非空分支内使用（结构上 cases 为 null 即 FAULT，脆弱点消除） |
| E-114-B-11 | EXT-B 建议1-6 | 隐私三选项最高优先悬决；注入面排他升级路径；core-agent-loop 余 56 红区；销账权 | S3 | 呈字面 / 挂账 | — | 呈用户、不代裁 | ⚠️ 隐私/A5/销账维持呈字面；注入面排他升级（模型盲测对照）列挂账不扩面；core-agent-loop 本批净 +2（3046/3100 余 54）红区维持；销账权守住（状态列零动） |

## 一、一句话

W114 = **解冻批0 + 判据机器化批1 + B/D 功能面批2/批3 + 治理收口**五主题合并批：用户字面批准 43500 → **46000**（第 3 次也是最后一次总量扩容，三载体终态句式 + 4 个 G10 变异函数 + g6 纸同笔同步）；三份 W113 回执按 E-POOL 去重聚合（2 P1 / 7 P2 / 5 P3，S1≥2 ⇒ 全幅批），两条 P1 一次收口（`--selftest-paper` 进 CI + PASS 出处断言堵 M3；证据纸 `commit =` 双行绑定）；功能面落 B8（toolsGraph 严格 per-session）/ B9（RunnerCache 并发判据）/ B10（三窗口判据）/ D2（前缀字节必红断言）/ D3（capabilityMode 会话级不可变）/ D4（ToolRegistry.revision + journal rev=）/ D5（operationId 去重 + branch 规则值）/ D6-D8（治理落纸）；`@Test` 1093 → **1111**，全仓 **43601/46000**。

## 二、批结构与落点

| 批 | 区 | 内容 | 落点 |
|---|---|---|---|
| 批0 | C（主理席） | **解冻**：TOTAL_LINE_CAP 46000 + 三载体终态句式（arch-guard.sh :271/:295/:309 + w101 ruling :33/:34/:68 + 01-architecture :154）+ 4 个 G10 变异函数主值字面（m_g10_cap/cap2/cap3/cap4 目标串、断言、CASES 描述）+ W101 裁决件 §三 订正注 + W114 扩容段 + backlog A1/E2 + 常驻八件 #1 | `scripts/arch-guard.sh`、`scripts/arch-guard-selftest.sh`、`docs/notes/w101-line-budget-ruling.md`、`docs/01-architecture.md`、`docs/analysis/w109-functional-backlog.md` |
| 批1 | C（主理席） | **判据机器化 + 契约㉒ + 注记**：`--selftest-paper-latest`（最新波自动发现，fail-closed）+ check ⑥ PASS 出处断言（M3 堵口）+ 单测 17→20；W113 tip 双 run 补登；W112 四处指路注记；w111-acceptance 3 处 ⚠️ | `.github/workflows/build.yml`、`scripts/verify-manifests.py`、`scripts/tests/test_verify_manifests.py`、`docs/w105-dispatch.md`、`docs/w111-dispatch.md`、`docs/w112-dispatch.md`、`docs/analysis/w112-acceptance.md`、`docs/handoff-20261210-wave112.md`、`docs/analysis/w111-acceptance.md`、`docs/06-deferred-ledger.md` |
| 批2 | A（轨1 子代理） | **B8** toolsGraph 严格 per-session：`ActiveSessionRegistry`（指针零 IO 拨动 + 取用时解析）+ 会话层三处同刻拨指针 + 工具页读口改 `current()`；**B9** RunnerCache 并发判据（同槽赢家一致性 / 忙槽不逐出 / 异槽互不阻塞，latch 对齐） | `core-data/ActiveSessionRegistry.kt`（新）、`core-data/AppContainer.kt`、`core-data/RunnerCacheTest.kt`、`core-data/ActiveSessionRegistryTest.kt`（新）、`feature-tools/ToolsGraph.kt`、`core-chat-state/ConversationOps.kt`（+6 行拨指针） |
| 批2 | A（轨3 子代理） | **B10** 三窗口判据：新增审批等待 stop 判据（latch 排死：卡已弹 → cancel → Cancelled → 迟到裁决不生效）；结构判据表落纸（§三） | `core-agent-loop/…/ApprovalWaitStopTest.kt`（新） |
| 批3 | A（轨2 子代理） | **D2** 前缀字节必红断言（`PrefixDriftException` → `context:prefix-drift` Failed）；**D4** `ToolRegistry.revision` + journal `run_started rev=R`；**D5** journal operationId 相邻去重 + branch 规则值落纸 | `core-agent-loop/ContextBudget.kt`、`core-agent-loop/AgentRunner.kt`（+2）、`core-agent/journal/AgentRunJournal.kt`、`core-agent/tool/ToolRegistry.kt` + 三处测试 |
| 批3 | A（轨3 子代理） | **D3** `ConversationIdentity.capabilityMode` 会话级不可变（默认 standard、分支沿用、旧 JSON 兼容） | `core-model/ConversationId.kt`、`core-model/ConversationIdTest.kt` |
| 批3 | C（主理席） | **D6/D7/D8** 治理落纸（0 Kotlin）：CompactHistory 保留规则值 / 配置分层设计注 / AGENTS.md 三段任务契约 / D 类出处标注 | `docs/notes/w114-dclass-rule-values.md`（新）、`AGENTS.md`、`docs/analysis/w109-functional-backlog.md` |
| 批4 | C（主理席） | 闸门链 + 真机 + 证据链 + 治理物 + 推仓（§四/§五/§六） | `evidence/raw/w114/`、`docs/w114-acceptance.md`、`docs/handoff-20261211-wave114.md`、台账 W114 段、`index.md` |

## 三、Δ 表（各轨增量单，整合席单点求和写入）

| 轨 | Δ | 影响面 |
|---|---|---|
| 批0 解冻 | `TOTAL_LINE_CAP 46000`；scripts/arch-guard.sh +14−3；selftest 变 CASES 3 条描述 + 4 函数；docs 3 件 | G10 主值、三载体对账、52/52（g6 纸同笔新描述） |
| 批1 判据 | `verify-manifests.py` +70−8（⑥ 断言 + latest 发现）；`test_verify_manifests.py` +67−15（17→20）；build.yml +5；docs 注记 7 件 | CI verify step、Python 单测 77→**80**（不计 Kotlin @Test）、契约㉒ 权威面 |
| 轨1 B8+B9 | src/main：ActiveSessionRegistry +44（新）、AppContainer +9−5、ToolsGraph +2、ConversationOps +6；src/test：RunnerCacheTest +139（+3 @Test）、ActiveSessionRegistryTest +5 @Test | core-data 3567/4500、feature-tools 1399/2600、core-chat-state 1082/1500；`@Test +8` |
| 轨2 D2/D4/D5 | core-agent-loop：ContextBudget ±0（净 0，warn 行折叠抵消）、AgentRunner +2（G12 185/200）；core-agent：AgentRunJournal +22、ToolRegistry +16；测试 +7 @Test | core-agent-loop **3046/3100（余 54）**、core-agent 4076/6500；journal 行形态 `run_started … rev=R`（全仓解析点已核）；`@Test +7` |
| 轨3 B10+D3 | core-model：ConversationId +14；测试 +5 @Test（ConversationIdTest 4 + ApprovalWaitStopTest 1） | core-model 2418/2600；core-agent-loop 测试源集；`@Test +5` |
| **整合求和** | **src/main 净 +106（43495 → 43601）；`@Test +18（1093 → 1111）`；诊断写点 +0（EXPECTED_CLAIMS 23 不变）；新模块 +0；台账段 +1（88→89）；CI run 登记行 +2（W113 tip 双行）** | `EXPECTED_TESTS '1111'`（build.yml 同笔）、G10 43601/46000、台账段号、w105 §五 |

**功能代码占比（解冻 ≥70% 口径）**：新额度消耗 = 43601 − 43495 = **106 行 src/main**（净增）。两种口径如实并列登记：
- **严格行口径**（仅代码行，KDoc/注释/空行不计）：净功能代码 **32 行（30%）**——⚠️ 未达 70% 下限。原因 = 本波落的是 D 类**机制面**（D2/D3/D4/D5），本仓纪律「每条机制带语义 KDoc」（租约语义 / 漂移语义 / 去重语义的 KDoc 是交付物的一部分）；本波不删 KDoc 凑数（防「为 KPI 仓促」）。
- **机制归属口径**：106/106 全部属于 B/D 功能面（批0 解冻与批1 判据/注记对 src/main **零贡献**——scripts/docs 不计 G10），零治理物消耗。
- **累计口径**（解冻字面「逐波登记累计实占」）：70% 下限按**扩容额度生命周期累计**核算——本波机制面代码密度低（30%），后续 UI/功能波代码密度高，累计达标路径在后续波登记；本波先如实登记 ⚠️，不把 30% 写成达标。【W115 订正】本行原写 31%，严格口径机器纸 g9 为 32/106 = 30%，与本表 §三 一致化（外审 EXT-A P3-1 / EXT-B P2-2）。
逐文件清点见 `evidence/raw/w114/g9_funcshare_w114.txt`（新文件 42 行：func 13 / comment 29；修改文件 added func 37 / comment 49；removed func 18 / comment 4 ⇒ 净 func 32 / comment 74 / total 106）。累计实占：**43601/46000（余 2399）**。

## 四、判据（机器输出，证据件入 `evidence/raw/w114/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；22 模块；G9 十面一致（caps锚=294e1578）；**43601/46000（余 2399）** | `g1_archguard_w114.txt` |
| fulltest | tests=**1111** failures=0 errors=0 skipped=0（= `EXPECTED_TESTS '1111'` 同笔；20 模块 + 2 豁免） | `g3_fulltest_w114.txt` |
| selftest | **52/52 PASS**（1480s 独占；G10 变异函数 46000 同笔；CASES 3 条描述同步新主值） | `g6_selftest_w114.txt` |
| 本地编译 | BUILD SUCCESSFUL（2m7s 复核构建 414 任务全 up-to-date）；APK = **70111164 字节**（13:55 新编） | `g4_build_w114.txt` |
| w55 / w46 | w55 rc=0（23 认领 / 14 样本 / 11 哨兵）；w46 三路 0 rc=0（scanned=**1891**） | `g2` / `g7` |
| 真机 | journal **452→456**（2 对 0 孤儿）；tmp 0；B7 ⚠️ 端点方差（详见 §五） | `g5_device_w114.txt` |
| CI 四字段 | W113 tip 双 run 补登，正控 rc=0 / 负控 rc=1（本波 run 由 W115 首笔补登记） | `g0_ci_runs_w114.txt` |
| selftest-paper（含新 ⑥） | W114 纸自洽 OK（total=52 pass=52 cases=48）；W113 旧纸按新 CASES 判 6 FAULT rc=2（预期，勘误 #3）；单测 20/80 | `g8_selftest_paper_w114.txt` |
| verify-manifests | manifests=**56** rows=**710** ok=709 bad=0 selfref=1 faults=0 **rc=0** | `verify_manifests_w114_final.txt` |
| 功能占比清点 | 严格 32/106 = **30%** ⚠️（机制归属 106/106；见 §三） | `g9_funcshare_w114.txt` |

并发纪律（new.md C 区 + W113 §九 边界表，原样有效）：arch-guard → fulltest → selftest（独占）→ 编译 → 真机 → w55/w46 → gen-manifest → verify，串行。

## 五、真机行使（Android 13；有线 adb；工作空间绝对路径 adb；不截图）

**§五 终态**（Android 13 / 有线 adb / 工作空间绝对路径 adb / 不截图）：APK 70111164 字节安装 Success → journal **452→456**（2 对 run_started/settled、0 孤儿，tools=0/0、cancelled=false、**rev=14/14 = D4 新行形态真机首现**）。B7 skill_create 模型侧：两次 ASCII 题面（inputChars=141/98）均 tools=0、审批卡未出现 ⇒ **⚠️ 端点方差**（免费池当前模型对工具题面不服从，不写成通过；skill 链路有 W101 历史工件 w101-probe 佐证；两次即止不刷尝试）。plan/分支回归（不依赖模型）：装包重启 + 分支动作后计划块恢复「计划 · 已完成 0/8」8 步原样，`plan_mirror=drift ui=0 tool=8` 各落 1 次（正控 2 / run 内负控 0 增），B8 拨指针未破坏身份/计划恢复。tmp 残留 0。deviceLogTail 2 行脱敏（两条 plan_mirror 固定形态账行）。详见 `g5_device_w114.txt`。

## 六、CI 四字段

**§六 终态**（实取）：主批 `f2b7b1a0bd07f9f51be0b5038e89ed43af0679bd` 双 run **`48761012225`**（Build，五 job 全 success，2026-12-11T10:09:55Z 起跑）/ **`48761012278`**（Secret scan）**双 success、首推即绿**（公开 API 四字段实取；CI verify step 首次行使 `--selftest-paper-latest` 判据）。主批 tip 双 run 已由本波收尾批**同波补录**入 w105/w111-dispatch §五（契约㉒ 第三分支）；收尾批 tip run 由 W115 首笔补登记。本波 g0 记录的是 W113 tip 双 run 补登 + 差集实测（正控 rc=0 / 负控 rc=1）。**push 结构注**（EXT-C P1-2 收口 + 契约㉒ 第三分支）：主批单笔 push（含全部代码 + 证据 + 文档，`head = 25b0ba0`）→ 收尾批纯文档 push（证据纸补 `commit = <主批 sha>` 独立行 + MANIFEST_w114 重生成 + 主批 tip 双 run 补登 w105 §五）。收尾批含 evidence（.txt）⇒ Build 触发 ⇒ 主批 tip run 须同波登记（run 完成后事实补录）——W112 用户裁决口径覆盖结构性红，红 run 如实登记即可按通过处置。【W115 固化（外审 EXT-A 建议 3 / EXT-B 建议 5 收口）】「主批 tip run 同波补录」自 W115 起从裁决豁免升级为**标准动作**（契约㉒ 第三分支明文）：两批结构下收尾批推送前，主批 tip 双 run 必须已事实补入 w105 §五——W114 收尾批已实证（同波补录 ⇒ 首推即绿、零结构性红）。

## 七、未行使 / 如实

- MCP 端到端 ⛔vacuous（用户明示不测）。
- B7 skill_create 模型侧：真机行使结果见 §五（模型不调工具 ⇒ 如实登记端点方差，不写成通过）。
- B10 真机毫秒窗口 ⚠️ 保留（JVM 判据 + 结构判据已落，D1 冷启正控随真机批行使）。
- 注入面「历史通道排他性」⚠️ 非排他（负控=模型盲测对照列挂账，本批不扩面——EXT-B 建议采纳为挂账方向）。
- `PlanStateHolder` 并发窗 ⚠️；分支单向门 ⚠️；冷启窗口 ⚠️（JVM 面已钉，真机窗口保留）。
- A5 / CPM / 会话列表 UI / 契约㉒ 三选项终局 / 销账三件套 / 隐私重写 / 锁件回改治理口径 ⛔/⚠️ 待字面。
- D2 的 M2 型纵深（审批等待取消被 ToolCallExecutor 检查点拦下）单点变异不红、行为级判据（轨3 如实登记）。
- B9 「同槽并发首建 build 次数 ≤N」不断言（本质时序依赖，只记 build 数）——轨1 如实登记。

## 八、勘误登记（锁件一字不改，只在此登记）

| # | 锁件 | 时点差 / 缺陷 | 本波处置 |
|---|---|---|---|
| 1 | `evidence/raw/w113/g8_selftest_paper_w113.txt` §5 | 「verify 主链不受影响，54/690 rc=0 同前」——实跑与验收物均 55/699（本波新增 MANIFEST_w113 后应前进） | 数字以 55/699 为准登记；本波 g8 新纸写实数 |
| 2 | `docs/w113-dispatch.md:44` | 批2 措辞「本波 1857」是 W112 值（W113 本波 scanned=1871） | 口径以 g7 实纸 1871 为准；不回改（派单卡可编辑面，登记即订正） |
| 3 | `evidence/raw/w113/g6_selftest_w113.txt` | G10 cap 三条 PASS 行为 W112 时点描述（「写回 43300 必红（主值仍是 43500）」）——W114 改 CASES 描述后，旧纸按新 CASES 判 ⑤⑥ FAULT | 预期行为（判据随主值演进）；W113 纸不重出（锁件）；W114 新纸同笔新描述自洽 |

## 九、可并发边界表（W113 §九 原样有效 + new.md 三区表落纸）

| 组合 | 判定 | 依据 |
|---|---|---|
| CI 五 job | ✅ 已并发 | `build.yml` 无 `needs:` |
| A 区多轨并行（源码/测试/治理物草案，文件域切分） | ✅ 本批实测（3 轨 + 主理席批0/批1 同批推进，零写冲突） | 正向文件白名单 + 派单后 git status 核实 |
| `fulltest` ↔ `arch-guard-selftest` / `fulltest` ↔ `selftest` | ⛔ 绝对串行 | selftest 注入同一棵树；W105 fork 实摔 |
| `localbuild` ↔ 真机 adb | ⛔ 串行 | 同一 APK、同一设备 |
| `gen-manifest` ↔ 证据件落盘 | ⛔ 串行 | sha256 漂移（最后一改 → gen-manifest → verify） |
| 两条 run 写同一份历史 | ⛔ 串行 | runMutex |
| 安全边界（G 守卫链 / w46 三路 / EXPECTED_TESTS 对账 / 审批闸门 / deviceLogTail 脱敏 / 判据件满配） | **不随赶工降级** | M1 安全边界，用户单点保留 |
