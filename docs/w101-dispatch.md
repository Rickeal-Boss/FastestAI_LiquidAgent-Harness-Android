# W101 派单与执行记录 — 清理 → 扩容 → 遗留缺陷修复 → 批 E/F

> **性质**：本波执行记录（不是提案）。用户字面：「读取记忆及上波 handoff → 继续按计划 →
> 修复上一波遗留问题 → 批 E–F（42500/42500 先审查清理而后可拓展上限）；MCP 暂不测试；
> `memory_write` 可留在「工作区完全读写」免审集合；改完本地编译 + 真机 adb；推仓库 + CI；
> 停于外部审查」。
>
> 判定四态 `✅/⚠️/⛔/⛔vacuous`；**未触发 ≠ 通过**；不代裁 ⓓ、不把 ⓒ 写成已销账。

## 〇、用户输入 → 执行对账（三态）

| # | 用户要求 | 执行 | 状态 |
|---|---|---|---|
| 1 | 读记忆 + 上波 handoff + 四份审查件 | 全读；数字逐项回源实跑（42500/42500、1058、43/43、27/1/0/0 与审查线一致；`core-agent-loop` 3036 vs 实跑 3037 为时点差） | ✅ |
| 2 | 深度分析并裁决分歧、给方向 | §二 逐条裁决（13 项分歧，含 2 处与审查线不同） | ✅ |
| 3 | 修上一波遗留问题 | D1/D2/P1-1/D3/D4/D5/D6/D7 + A4 全落（§三 批 A/B） | ✅ |
| 4 | **先审查清理** | 清理批：删 20 个零引用声明 −77 行；两处顶格文件结构拆分（`AppContainer`、`ChatViewModel`）；技能页拆出新模块 | ✅ |
| 5 | **而后可拓展上限** | 先清理 → 再单点扩容（42500→43300→实测修订 43500）；上限只改一个数，判据面一字未动 | ✅ |
| 6 | 批 E：`plan_set`/`plan_update` + 五格 | 工具（含审批）+ `PlanStateHolder` + 事件 + 五格 UI + 提示词切回工具形态；真机行使 | ✅ |
| 7 | 批 F：`skill_create` + 自由添加 | `SkillWriter` + `skill_create`（WRITE + 审批）+ 新模块技能页「新建」；真机行使 | ✅ |
| 8 | MCP 暂不测试 | 未测；D7 只有代码路径 + 单测（分槽/逐出），端到端 ⛔vacuous | ✅（按指令） |
| 9 | `memory_write` 留免审集合 | 本波**不动**免审集合（用户字面）；台账 ⓓ 该项按「用户已裁」登记，不销行 | ✅ |
| 10 | 本地编译 → 真机 adb → 推仓库 + CI | `assembleDebug` 成功；真机 6 组观测；push `da54bac..b588601`；CI 四字段见 §五 | ✅ |
| 11 | 收尾契约 + 外审制品清单 | 交接 / 本件 / 验收物 / 台账段四处数字相等；清单见 `W101_外审制品清单.md` | ✅ |

## 一、基线（开工前实跑，不采信报告数字）

| 项 | 值 |
|---|---|
| 起点 | `main da54baca`（W100 证据批修正 tip，Build `47848342646` + Secret `47848342625` 双 success） |
| 模块 | 20；`@Test` 1058；`EXPECTED_CLAIMS` 20 |
| arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 **42500/42500（余 0）** |
| 顶格 | `feature-settings 3497/3500`、`AppContainer.kt 400/400`、`ChatViewModel.kt 497/500`、`RunState.kt 400/400` |

## 二、分歧裁决（四份审查件逐条）

| # | 分歧 | 裁决 | 依据 |
|---|---|---|---|
| 1 | 行数包络三数（34 / 21 / 0） | **以实跑 0 为准**；34/21 属过程估值写进终态散文，本波在交接/台账显式标时点 | 开工实跑 42500/42500 |
| 2 | 「先清理」是删注释还是结构拆分 | **结构拆分**；但清理批用**零引用声明删除**（−77）先挣出行位，不删事实性 KDoc | E/F 前必须让总量回 42500 以下 |
| 3 | 扩容额度（报告建议 +600） | **采纳方向、不采纳数字**：先清理 → +800 → E/F 实测后修订 +200（最终 43500） | E/F 实测 773 vs 估 620；见 `docs/notes/w101-line-budget-ruling.md` |
| 4 | F 的 UI 落点（新模块 vs settings 扩容） | **新模块 `feature-skills`（21 个模块）**；`feature-settings` 上限 3500 不动 | settings 3497/3500 顶了三波，继续糊住会让下一次设置页改动再撞 |
| 5 | 计划工具是否都走审批 | **`plan_set` 弹卡、`plan_update` 不弹**（与审查线建议不同） | 逐步弹卡 = 审批疲劳；`plan_set` 才是「把计划摆到用户面前」的确认点 |
| 6 | 五格状态定义 | pending / in_progress / done / **blocked** / skipped；`BLOCKED` 为新增格 | 四格描述不了「卡住待用户处理」；`when` 穷尽是唯一防漏机制 |
| 7 | `memory_write` 移出免审 | **本波不动**（用户已裁「可留在免审集合」） | 团队无权缩小用户字面裁决面 |
| 8 | 隐私品牌名口径 | **本波不清**（源码 6 处；历史 docs/evidence 106 处） | 裁 6 明示「本波不动、回呈用户定范围」；清历史会破 MANIFEST/证据锚 |
| 9 | G11 同名重载洞 | **采纳修法**：新增「例外方法名在文件内必须唯一」判据 + selftest 用例 | 扩容后该洞会生效（130 行同名重载曾骗过 cap 表） |
| 10 | RunnerCache 跨 key BUSY | **采纳**：槽位改 `endpoint × sandbox`，空闲上限 4、在途永不逐出；+2 单测 | 新对话首条消息被 `GateRejected(BUSY)` 是用户可感知缺陷 |
| 11 | `branch()` UI / `toolsGraph` 严格 per-session | **未做**（本波范围外；如实登记） | 用户本波指令聚焦遗留修复 + E/F |
| 12 | 审查线「`plan_set`/`plan_update` 均走审批」 | 部分不采纳（见 #5），理由已写进工具 KDoc | 分歧不辩论、写清代价 |
| 13 | 行数修订是否「二次加」 | **只此一次**：先压缩 73 行（冗余 KDoc + 未接线入口），再按实测修订；W102 冻结 | 自定护栏写进裁决件 §五 |

## 三、批次与落点

| 提交 | 批 | 内容 |
|---|---|---|
| `9c5b87d` | 清理批 | 删 20 个零引用声明（`GlassTokens` 10 令牌 / `LiquidMotion` 6 项 / `rememberAudioPicker` / `EndpointProbe.supports` / `McpToolSources.registeredNames` / `OverlayBlurState.anyActive`）⇒ 42423 |
| `d8702ea` | 扩容裁决 | `TOTAL_LINE_CAP` 42500→43300（后修订 43500）；`docs/01-architecture.md` + `docs/notes/w101-line-budget-ruling.md` |
| `8194535` | 遗留修复 | D1 身份 TOCTOU（先落盘再切内存态）、D2 默认模式写口/读口（`setDefaultMode` + init 回写 state）、P1-1 沙箱根（`file_paths.xml` + `sandboxRoot` provider + `activeSandboxRoot`）、D7 MCP 重放（`mcpSyncedSandboxes` + `needsMcpSync`）、D3 `w55` 字面量（`EXPECTED_CLAIMS 20→22`）、A4 RunnerCache 分槽、`AppContainer`/`ChatViewModel` 拆分、G11 重载洞 |
| `b588601` | 批 E+F | 计划工具 + 五格 + 提示词；`SkillWriter` + `skill_create` + `feature-skills` 新模块 |
| `9eced44` | 判据收尾 | G11 方法名提取修正（扩展函数）+ 例外键唯一性判据 + 第 44 条自测用例 |

## 四、判据（机器输出；证据见 `evidence/raw/w101/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | **PASS ok=27 vacuous=1 violation=0 fault=0**；21 模块五方一致；全仓 **43417/43500** | `g1_archguard_w101.txt` |
| 守卫自测 | **44/44 PASS**（含 W101 新增「G11 例外键唯一性」用例，417s） | `g6_selftest_w101.txt` |
| w55 | **22 认领 / 14 渲染 / 11 哨兵 rc=0** | `g2_w55_w101.txt` |
| fulltest | **1072 / 0 / 0 / 0**（19 模块 + 2 豁免） | `g3_fulltest_w101.txt` |
| 本地编译 | `:app:assembleDebug` **BUILD SUCCESSFUL** | `g4_build_w101.txt` |
| 真机（Android 13） | 默认模式「新对话 / 冷启首会话」两条路径、五格计划块、新建技能落盘+列表+冷启、沙箱页+分享 | `g5_device_w101.txt` |
| `@Test` | **1072**（`build.yml EXPECTED_TESTS` 同提交对账） | — |
| `EXPECTED_CLAIMS` | **22** | `scripts/w55-probe-form-sync.sh` |

## 五、CI 四字段（契约㉒：上一 tip 补登记）

| run | workflow | status / conclusion | head | 说明 |
|---|---|---|---|---|
| `47848342646` | Build | completed / success / push | `da54baca` | **W100 tip 补登记**（上一波只登记到 `549d185`） |
| `47848342625` | Secret scan | completed / success / push | `da54baca` | 同上 |
| `47877364389` | Build | completed / **failure** / push | `b588601` | **真红**：`--check-runs` 差集 —— 上一 tip（`da54baca`）两条 run 未进 docs 表；本件即补登记件 |
| `47877364388` | Secret scan | completed / success / push | `b588601` | 同 head 绿 |
| `47884554864` | Build | completed / success / push | `31a8563` | **文档/证据批**（五 job 全 success） |
| `47884555162` | Secret scan | completed / success / push | `31a8563` | 同 head 绿 |
| `47885438183` | Secret scan | completed / success / push | `60150f8` | **收尾登记批**（纯文档，Build 0 run 属 `paths-ignore`；W102 首笔补登记） |

> **红因归因**：推送顺序设计失误（代码批先推、登记件后落），差集判据抓到的正是它该抓的形态
> ——「上一 tip 未登记」，不是假红。修复 = 本件 §五 补两条行 + 文档批重新推送后复核。
>
> **同波补登记**：`31a8563` 的双 run 已由本批（纯文档提交）补入表内 —— 这正是 W98 之后
> 被 W100 回退的「最后一批 tip 同波声明」口径，本波恢复：最后一批若为**纯文档**，它自身
> 不会再触发 Build（`paths-ignore`），因此可以在下一提交里安全登记上一 tip 的 run，不构成自指。
> 本批（登记批）自身的 Secret run 仍由下一波首推补登记（物理事实：提交里写不进自己的 run id）。
>
> 自查：表内行覆盖 `da54bac` / `b588601` / `31a8563` / `60150f8` 全部 7 条 run。
> （W102 订正：原写「6 条」漏了收尾批自身的 Secret run —— 证据件 `ci_runs_w101.txt`
> 取数早于该批，只到 `b588601`；本表为**权威登记面**，证据件为时点快照，二者关系见
> `docs/w102-dispatch.md` §五。）

## 六、未行使（如实，不写「维持现状」）

- **MCP 端到端**（含 D7 重放）：用户明示不测 ⇒ ⛔vacuous（只有代码路径 + 单测）。
- **RunnerCache 并发 BUSY 窗口**：真机两次 run 先后完成，未构造并发 ⇒ ⚠️ 部分（单测覆盖分槽/逐出）。
- **PLAN → AGENT 继续执行**：未行使 ⛔vacuous。
- **计划 `blocked` / `skipped` 两格真机**：真机只出现 待办 / 完成 ⇒ 另**三**格仅单测覆盖（`in_progress` / `blocked` / `skipped`；W102 订正：原写「另两格」）。
- **`skill_create` 经模型调用**：真机走的是 UI 表单（同一 `SkillWriter`），模型侧工具路径仅单测 ⚠️。
- **`branch()` UI / `toolsGraph` 严格 per-session**：未做。

## 七、交外审制品

见工作区根 `W101_外审制品清单.md`（含本件、交接、验收物、台账段、`evidence/raw/w101/` 全部件与代码 diff）。

**不含**：会话历史 / 凭据 / 端点标识（端点名、模型名、URL、provider）/ 设备型号与序列号 / 本机路径 / 截图 / 整段 logcat / 「建议下一链做什么」。
