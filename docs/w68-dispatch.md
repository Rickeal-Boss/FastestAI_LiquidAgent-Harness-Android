# W68 派单卡 — 外审 P1 留痕补齐 + importSubtitle 双因合并 + jsonMode 让路可观测 + D7 真机补样

> 波次：W68（2026-11-29）｜前序锚：W67 tip `b969d5e`（交付锚 `584af64` 双 run 全绿）。
> 授权：用户本波指令「读记忆与上四波交接、OPEN 行，继续按裁决计划执行、全面推进；不要『判据升级→全空转→重新取证』零改动循环；深度裁决分歧；先本地 UI/功能测试与 adb 调试，据真机边测边改，没问题再推仓 + CI；NVIDIA 免费多模型端点密钥留真机，MCP 内网关闭暂不测；截图打码 + deviceLogTail，不灌整段 logcat/凭据；handoff 不把推断写成事实」。
> M1 裁决权分层：安全边界 / 方向变更 / 发版属用户单点，其余由主理人裁决并留痕。

## 一、三份 W67 外审件的分歧与裁决（第 0 车）

| 来源 | 核心主张 | 本波处置 |
|---|---|---|
| `W67-深度审查-jsonMode让路与stripDecoration哨兵及真机行使核验.md` | P1：W11-04 台账漏登记（代码已修仍留「本波未改」旧注记、验收漏登）；W68 首件补注记 | **采纳**：W11-04 + W18-09/W19-09/W20-09 四行补 W67/W68 双注记（裁 1） |
| `W67深度审查与W68路线修补建议.md` | P1-1 四行缺留痕；P1-2 授权链（用户两句话被 M1 覆盖）；P1-3 出口判据「4 条各自必红」与「3 变异 + 1 正控」不自洽；P2 build.yml 归因滞后 | P1-1 采纳（裁 1）；P1-2 沿用 M1 分层、不代裁销账（裁 2）；P1-3 本波两条新测试各配独立必红变异（裁 3）；P2 build.yml 补 W67 +4 / W68 +2 归因行（裁 4） |
| `harness-w67-brief.md` | P2 jsonMode 让路静默（用户无从知晓）；W68 出口含 @Test ≥915、jsonMode UI 提示、`nothing_to_drop` 前置判 | P2 采纳（裁 5）；`nothing_to_drop` 前置判属 W53 根因裁决、本波不动（登记）；@Test 按实际增量 909→911（不追 ≥915 的硬数） |

### 裁 1 · 补四行行级留痕（纯文档，0 销账 / 0 新开）

W67 段级写了三处真修复，但 `W11-04` / `W18-09` / `W19-09` / `W20-09` 四行零 W67 注记（审查席 P1-1，第三波复现「段级写了、行级没写」）。本波四行各补 W67 + W68 双注记，订正 W11-04「本波未改」陈旧注记；**状态一律维持 OPEN、零销账**——销账权在用户，主理人不代裁。同时把「本波 diff → 挂账行」机械映射写进收尾契约（本波三处代码改动逐条对应台账行，见验收物步 6）。

### 裁 2 · 授权链：M1 分层沿用，不代裁、不冒充确认

R1 `LINE_CAPS` 定性、`§2.5a` 悬空指针 0、`904→905`、`905→909`、外审 6 行 CLOSED 均沿用既有裁决，**不写成「用户已确认」**。本波 `EXPECTED_TESTS 909→911` 属真代码新增定向用例同提交对账，与 904 冻结的「请求体探针」裁决无关。本波不新开方向、不改阈值、不发版，M1 内由主理人裁定。

### 裁 3 · 两条新测试各配独立必红变异

`importSubtitleCountsMergeWhenBothDropped`：把 `importedSubtitleRes` 恢复成「只看 droppedBlank」的 else-if 掩盖形态 ⇒ 定向 FAILED（rc=1）。
`jsonModeToggleShowsYieldSubtitleWhenEnabled`：把 `if (e.jsonMode) R.string.adv_json_mode_yield` 恢复成恒 `adv_json_mode_sub` ⇒ 定向 FAILED（rc=1）。
两例还原后源码 sha256 逐字节一致（`47fa9480…` / `4dad2b3c…`）。**一条行为一条必红**，不做「3 变异覆盖 4 用例」的自述悬空。

### 裁 4 · `importSubtitle` 双因掩盖（W18-09/W19-09 遗留真缺陷）

`SessionImportRow.kt` 的 `importSubtitle` 原是 `if (droppedBlank>0) … else if (dropped>0) …`，两因同时 >0 时 role=tool 丢弃计数被空正文计数静默掩盖。修法：抽纯函数 `importedSubtitleRes` / `importedSubtitleArgs`，三态合一（合并资源三参 + 两单因回落 + 零丢弃），新增 strings 文案。**纯函数可 JVM 单测**（无需 Robolectric，解开 W67 裁 6「JVM 不可验证故顺延」的死结）。真机边界如实：导入成功即跳对话页、副标题只在瞬时存在（见验收物步 4）。

### 裁 5 · jsonMode 让路可观测性（brief P2）

`buildBody` 的 `&& tools.isEmpty()`(W11-04) 是静默让路。设置页 `capabilityToggles` 的 jsonMode 副标题在开关开启时切换为「工具调用优先：带工具的轮次不发 JSON 模式，仅无工具轮次生效」——不给用户「设置被丢弃」的错觉；关闭态维持原文案。一条 strings + 一处判断 + 一条必红用例。

### 裁 6 · D7 端到端补样（W67 遗留 ⚠️）

W67 D7 因 provider 超时未取到干净样本。本波用设备已配的 NV Lightning（jsonMode=true + supportsTools=true）设当前，发要求列文件的题面，验证 tools 生效、无 400、工具循环两轮；密钥留设备、端点标识不回灌。

### 裁 7 · 端点与 MCP 口径不变

NVIDIA 免费多模型端点仅用于真机行使，密钥留设备、不回灌；端点标识（型号名 / URL / provider）在证据里一律打码或占位符；MCP 内网设备关闭，端到端 `tools/list` 本波不测（⛔vacuous）；1M 满窗真压 R4 永久不写通过。

## 二、本波改动面（文件域切分，避免并行写冲突）

| 文件 | 动作 | 归属 |
|---|---|---|
| `feature-settings/.../SessionImportRow.kt` | 改（抽纯函数 + 合并副标题） | 主理人 |
| `feature-settings/.../EndpointAdvancedConfig.kt` | 改（jsonMode 副标题切换） | 主理人 |
| `feature-settings/src/main/res/values/strings.xml` / `strings_advanced.xml` | 改（两条文案） | 主理人 |
| `feature-settings/.../SettingsContractTest.kt` | 改（+2 测试） | 主理人 |
| `.github/workflows/build.yml` | 改（EXPECTED_TESTS 909→911 + W67/W68 归因） | 主理人 |
| `docs/06-deferred-ledger.md` | 改（四行双注记 + W68 段） | 主理人 |
| `docs/w68-dispatch.md` / `docs/analysis/w68-acceptance.md` / `docs/handoff-20261129-wave68.md` | 新增 | 主理人 |
| `evidence/raw/w68/**` | 新增 | 主理人 |

## 三、出口判据（本波必须同时成立）

1. 两条真代码修复落地，2 条新测试**各自有独立必红变异**，还原后 sha256 逐字节一致。
2. `@Test` 精确 911，`build.yml` 同提交改字面量 + 归因；四闸门全绿（assembleDebug 确定性双 hash / arch-guard `violation=0` / selftest 30/30 / fulltest 911-0-0-0）。
3. 真机：回声、jsonMode 让路 UI 提示、D7 tools 端到端、importSubtitle 导入行为 —— 逐条四态；副标题真机瞬时边界如实标 ⚠️；MCP/journal/1M ⛔vacuous。
4. 台账：状态列不变（216/45/160/11）、零新开 `W68-` 行、段数 43；四行双注记（不销账）。
5. 收尾契约三处数字相等；最终 tip 交 atom 实取、不硬写 sha。
