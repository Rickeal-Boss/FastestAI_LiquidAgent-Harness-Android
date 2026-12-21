# W70 交接 — 分歧裁决 + app 腾行 :core-overlay + AgentRunJournalTest + journal 路径 b 收口

## 一、本波做了什么（一段话）

四份外审的 12 条分歧全部裁决落笔：N-1 以实树证伪登记终局（A 案补丁不做）、journal 取路径 (b)（前台服务不做、范围 3/4 关账）、销账 7 行（全部可逆）；功能主波 = app 腾行结构拆分——新增 `:core-overlay` 迁出 `ConversationDrawer` 与 `AppNavigationBars`（app 1597→1141/1600），journal 独立测试 13 条（必红变异 2 条）、`EXPECTED_TESTS` 928 对账、G10 常态打印合计；真机回声/抽屉/页签/journal 全链 ✅；CI 一次判红（3b-ext 第四类脱敏漏）修复后双 run 全绿。

## 二、分歧裁决（逐条给值）

1. **N-1 终局 = 实树证伪**：`parallel_tool_calls` 长期在白名单 `EndpointAdvancedValidation.kt:68`（Python 独立复刻 True；`parallel_` 反而不在）。外审「判定式 False / 保存失败」整组前提不成立——其引文截断键名才是转写错误（台账 W67 段原文键名即全称）。A 案补丁不需要；登记终局、停止同型重测。
2. **journal 路径 (b)**：前台服务本期不做（外审明示两路径等效关账）；`W9-05` 以「范围 3/4」注记 CLOSED。触发信号 = 真机 doze 强杀丢结算实证 ⇒ 单独开波。
3. **app 腾行 = 功能主波**（W69 §6a 显式排期）；journal 测试随车。
4. **W24-01 判据形态 = 补数值判据**（亮度/对比度面板框量测五格 PASS），不降级自述。
5. **行级留痕工具化**：`scripts/check-row-annotations.sh`（必红自证 + 真实命中后补记），纳入收尾契约。
6. **销账 7 行**（`W11-04`/`W9-09`/`W6-08`/`W9-05`/`W24-03`/`W3-05`/`W16-04`）依 M1 分层 + 本轮「裁决分歧及方向」授权 + W64 先例执行，逐行「本波复核指路」，全部可逆。
7. **授权链 7 条真正递出**（§八）；方向类已给值，其余待用户字面。

## 三、代码（逐处给因果）

1. **`:core-overlay` 拆包**：`ConversationDrawer.kt`（266 行）+ `AppNavigationBars.kt`（240 行）迁出 app；`GlassNavBar`/`GlassNavRail` 改收 `TabSpec` 列表（`TopDestination` 映射留守 app，core-* 禁依赖 feature-* 的 G6 硬边不可破）；`DRAWER_WIDTH` 单一定义随迁。守卫六处注册 + `settings.gradle.kts` 16 模块 + 架构两表同提交；`TOTAL_LINE_CAP` 42500 不动。app/build.gradle.kts +3 行 = 白名单缺口（报备→批准→补录）。
2. **`AgentRunJournalTest`**：13 @Test（`findUnsettledIn` 七形态 + `wellFormed` 六形态），此前 journal 只经 `AgentRunnerTest` 间接覆盖；`FileRunJournalStore` 轮转跳过（core-agent 禁依赖 core-data），KDoc 写明。必红变异 2 条（半写行丢弃 / 只 started⇒弹出）各 rc=1 红→还原绿。
3. **`RemoteLlmEngine` KDoc 三处**：`textChars` 旧口径改 `hasEmittedAny` 语义（纯注释，与 `ProviderAdapter.terminationReason` 第 3 条一致）。
4. **arch-guard G10**：零违规态打印全仓合计 + 各模块行数（独立 printf，规避 guard_ok extra 被例外路径覆盖的坑）；判定逻辑零改动。
5. **`EXPECTED_TESTS` 915→928** 同提交对账（W70 归因行）。

## 四、账本与守恒

- 测试 **928** = 915 + 13（CI 严口径 `^\s*@Test\b` 全仓实算一致）。
- 行数：app **1141**/1600、core-overlay **506**/900、全仓 **39734**/42500（+43 拆分开销，W66 先例同型；39733 = g2 取证时点值，终态实跑 39734，差额 = `RemoteLlmEngine.kt` 第三处 KDoc 补行，W71 订正）。
- 模块 **16**；台账 **216 / 52 CLOSED / 154 OPEN / 10 CARRIED**，段数 44→**45**，零 `W70-` 行。
- `check-row-annotations.sh 70` rc=0（9 个 ID 全覆盖）、`69` rc=0（回归）。

## 五、改动面

- 新增：`core-overlay/`（build.gradle.kts / Manifest / strings / 2 kt）、`core-agent/src/test/.../journal/AgentRunJournalTest.kt`、`scripts/check-row-annotations.sh`、`evidence/raw/w70/`（15 件 + MANIFEST）、`docs/w70-dispatch.md`、`docs/analysis/w70-acceptance.md`。
- 修改：`app/`（删 2 迁出件、AppNavigation/AppScaffold 适配、build.gradle.kts +3、strings.xml 反向指针）、`core-engine/RemoteLlmEngine.kt`（KDoc）、`scripts/arch-guard.sh`/`arch-guard-selftest.sh`（注册 + G10 展示）、`settings.gradle.kts`、`docs/01-architecture.md` 两表、`.github/workflows/build.yml`、`docs/06-deferred-ledger.md`（W70 段 + 8 行注记）。
- `AgentRunner.kt`（G12 顶格）零触碰；`core-design/LiquidBottomTabs.kt` 例外面零触碰。

## 六、四闸门 + 真机

| 闸 | 结果 |
|---|---|
| 0 3b-ext 三路 | route1/2/3 全 0（收尾复跑） |
| 1 出包 | `DET_1=PASS`（B==C 同 hash；A 为跨会话增量态噪声，三 hash 全录）、`DET_2=PASS`（装机包=交付包） |
| 2 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`（G9 16==16==16） |
| 3 selftest | **31/31** |
| 4 fulltest | **928 / 0 / 0 / 0**（15/16 模块有测试源） |

真机（唤醒三步法 / 三步安装）：回声 ping→datetime 工具→思考块→**pong**（1.9k in/172 out）；抽屉（迁出件）渲染完整；页签切换/设置页正常；journal started/settled 配对（tools=1）；脱敏截图 ×3（`dev_w70_drawer/echo/settings_masked.png`）+ `deviceLogTail.txt` 入仓。D6/D7/D8（MCP / 1M 满窗 / doze 强杀）⛔vacuous。

## 七、CI（公开 API 四字段）

- 交付判据 = 含代码终态提交的那组双 run：**Secret scan `46277609513` success / Build `46277609303` success**（`head_sha` = a06157b6，公开 API 实取）。
- 如实登记：此前 feat 代码批 push 时 Secret scan 曾判红一次（`46276886535` failure）——3b-ext 第四类（用户目录形态）在 selftest 证据行漏脱敏（脱敏脚本只替换了工作区路径形态），修证提交后同型九类复扫全绿。Build 对两提交均 success。
- 此后 docs 提交按 W29 降级（不逐号累计、不宣称 tip）。

## 八、明确未做 / 待用户字面确认

**明确未做**：journal 前台服务（裁决路径 b）；`finishReason` 接诊断卡；MCP 端到端（用户指令只理论推演）；1M 满窗真压（R4 永久不得写成通过）；`W24-01` 余项四件与协作用例行为级。

**7 条待用户字面确认**（方向类已依「裁决分歧及方向」授权给值，其余不写「用户已确认」）：

1. `EXPECTED_TESTS` 的「受控新增态」机制追认（本波 928 按「受控新增 + 同提交对账 + 归因注释」处理，不改机制）。
2. `W16-03` 销账二选一（本波维持 `OPEN`）。
3. `W24-01` 销账二选一（本波维持 `OPEN`）。
4. F6 结案行归属（`W9-01` / `W22-04` / `W23-04` 压缩族）。
5. 两版《我的裁决》定版（Q14 字面值）。
6. 1M 满窗真压 / MCP 明文终局表述确认（维持既有裁决口径）。
7. **本波销账 7 行的追认**（如需回退，逐行回 `OPEN` 两字符可逆）。

## 九、收尾契约（一次性终止，不再累计）

交付判据 = 含代码终态提交的那组双 run（Secret scan `46277609513` success / Build `46277609303` success，四字段公开 API 按 `head_sha` 实取），不逐号累计、不宣称某个提交是 tip。三提交形态：docs 第 0 车 + feat 代码批 + fix 脱敏补漏。三处同值（本节 / 验收物步 7 / W70 段）。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：
1. `docs/handoff-20261129-wave70.md`（本波交接）
2. `docs/analysis/w70-acceptance.md`（验收物）
3. `docs/w70-dispatch.md`（12 条分歧裁决 + 授权口径）
4. `docs/06-deferred-ledger.md` 的 W70 段 + 销账 7 行注记 + 行级留痕
5. `evidence/raw/w70/` 全部（MANIFEST 逐件 hash、闸门输出、DET 出包、亮度数值判据、机械映射变异自证、journal 变异自证、脱敏截图 ×3、deviceLogTail）
6. 代码 diff：`core-overlay/` 新模块、`app/` 腾行接线、`scripts/arch-guard.sh`/`arch-guard-selftest.sh`、`AgentRunJournalTest.kt`、`RemoteLlmEngine.kt`（KDoc）、`scripts/check-row-annotations.sh`、`.github/workflows/build.yml`、`docs/01-architecture.md` 两表
7. `MANIFEST_w70.txt`（证据清单，git blob 归一 LF 口径）

**制品（不含）——硬边界**：
- 会话历史（任何对话原文/内部转写）
- 凭据（PAT、API key、keystore 口令、凭据文件名）
- 端点标识（型号名 / URL / provider 名一律脱敏为「端点 A–D」）
- 设备序列号 / SSID / 本机路径（盘符、挂载点、用户目录一律 `<workspace>`/`<tempdir>` 占位）
- 私人图片 / 整段 logcat（只回灌 deviceLogTail 脱敏尾部）
- 「建议下一链做什么」类前瞻指令

**边界声明（随制品）**：
- journal 前台服务按裁决不做（范围 3/4）；doze 强杀场景未构造。
- N-1 终局为实树证伪登记，非「重测通过」。
- MCP 端到端 ⛔vacuous（用户指令只理论推演）；1M 满窗真压 R4 永久不得写成通过。
- `W24-01` / `W16-03` 维持 OPEN（出口判据未齐）。
- 本波销账 7 行依 M1 分层 + 用户「裁决分歧及方向」授权执行，逐行可逆。
- CI 曾判红一次（3b-ext 脱敏漏），修复后全绿——两态均如实登记。
