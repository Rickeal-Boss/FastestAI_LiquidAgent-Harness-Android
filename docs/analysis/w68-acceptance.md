# W68 验收物 — 外审 P1 留痕补齐 + importSubtitle 双因合并 + jsonMode 让路可观测 + D7 真机补样

> 基线：W67 tip `b969d5e`（交付锚 `584af64` 双 run 全绿）。
> 判定四态：✅ 通过 / ⚠️ 部分 / ⛔ 不适用 / ⛔ vacuous（判据未触发）。
> 本波性质：**真代码波**（两处 UI/功能缺陷修复 + 2 条新增测试）+ 台账留痕补齐 + D7 真机补样。

## 步 1 · 三份外审件的分歧裁决

| 稿 | 建议 | 本波处置 |
|---|---|---|
| `W67-深度审查…真机行使核验.md` | P1：W11-04 漏登记（代码已修仍留「未改」旧注记） | 采纳：四行补 W67/W68 双注记，订正陈旧注记，状态维持 OPEN（裁 1） |
| `W67深度审查与W68路线修补建议.md` | P1-1 四行留痕 / P1-2 授权链 / P1-3 出口判据不自洽 / P2 build.yml 归因 | 三项采纳（裁 1/3/4）；授权链沿用 M1 不代裁（裁 2） |
| `harness-w67-brief.md` | P2 jsonMode 静默；@Test ≥915；nothing_to_drop 前置判 | P2 采纳（裁 5）；nothing_to_drop 属 W53 根因、登记不动；@Test 按实际 909→911 |

详细裁决见 `docs/w68-dispatch.md` 裁 1–7。

## 步 2 · 代码改动面

| 文件 | 动作 | 说明 |
|---|---|---|
| `feature-settings/.../SessionImportRow.kt` | 改 | `importSubtitle` 拆出纯函数 `importedSubtitleRes` / `importedSubtitleArgs`；双因合并优先，两单因回落 + 零丢弃四态 |
| `feature-settings/.../EndpointAdvancedConfig.kt` | 改 | jsonMode 开关开启时副标题切 `adv_json_mode_yield`，关闭态维持 `adv_json_mode_sub` |
| `feature-settings/.../strings.xml` | 改（+1） | `settings_import_session_ok_blank_dropped`（三占位符） |
| `feature-settings/.../strings_advanced.xml` | 改（+1） | `adv_json_mode_yield` |
| `feature-settings/.../SettingsContractTest.kt` | 改（+2） | `importSubtitleCountsMergeWhenBothDropped`、`jsonModeToggleShowsYieldSubtitleWhenEnabled` |
| `.github/workflows/build.yml` | 改 | `EXPECTED_TESTS` 909 → **911**；补 W67 +4 / W68 +2 逐波归因行 |
| `docs/06-deferred-ledger.md` | 改 | 四行双注记 + W68 段 |
| `evidence/raw/w68/**` | 新增 | 见 `MANIFEST_w68.txt` |

**禁改核实**：`TOTAL_LINE_CAP` / `VACUOUS_BASELINE` / `AGENT_RUNNER_CAP` / `LINE_CAPS` 全未动；台账状态列未动；`AgentRunner.kt`、`buildBody`、journal / 压缩 / 事件序列一字未动。

## 步 3 · 判据与必红变异（每条都真跑）

| 判据 | 正控 | 必红变异 | 结果 |
|---|---|---|---|
| 双因合并文案资源 + 参数配平 | 两单因 / 零丢弃三态正控 | 恢复 `if (droppedBlank>0)…else if(dropped>0)` 掩盖形态 ⇒ `importSubtitleCountsMergeWhenBothDropped` FAILED | ✅ rc=1，还原 sha256 `47fa9480…` 逐字节一致 |
| jsonMode 开启显示让路副标题 | 资源登记正控 | 恒 `adv_json_mode_sub`（去掉 if 切换）⇒ `jsonModeToggleShowsYieldSubtitleWhenEnabled` FAILED | ✅ rc=1，还原 sha256 `4dad2b3c…` 逐字节一致 |

变异记录：`evidence/raw/w68/mutation_import_subtitle_red.txt` / `mutation_jsonmode_hint_red.txt`。两条各自独立必红，无「正控冒充变异」。

## 步 4 · 真机行使

| # | 判据 | 结果 | 四态 |
|---|---|---|---|
| D1 | 回声 / 基本功能（SuperVL） | `Received — echo check confirmed…`，1.8k in / 98 out，无 400 | ✅ |
| D2 | jsonMode 让路 UI 提示 | 编辑 Lightning（jsonMode=true），高级配置副标题逐字显示「工具调用优先：带工具的轮次不发 JSON 模式，仅无工具轮次生效」 | ✅ |
| D3 | D7 端到端 jsonMode × tools（W67 遗留补样） | Lightning（jsonMode=true + tools=true）设当前，要求列文件 ⇒ tool 结果气泡 + 正文，2.3k in / 180 out（2112 cached），日志无 400 / run failed，两轮 prefix 变化 | ✅ |
| D4 | importSubtitle 双因合并 | SAF 导入 4 行夹具（1 tool + 1 空正文 + 2 有效）⇒ 对话页恰 2 气泡，两因各自被丢弃；**合并文案真机瞬时无法稳定 dump**（成功即跳对话页、status 为 remember），判据主力为 JVM 纯函数 + 必红 | ⚠️ 部分 |
| D5 | MCP / journal 七形态 / 1M 满窗 | 内网关闭 / 本波无 journal 改动 / R4 永久不写通过 | ⛔vacuous |

原始记录：`evidence/raw/w68/device_probe_w68.txt`、`device_log_tail.txt`（探针行，非整段 logcat）、`dev_d7_toolcall_masked.png`（应用栏 y=130..330 全宽打码，verify+IEND+load 通过）。

## 步 5 · 四闸门（本机实跑）

| 闸 | 结果 |
|---|---|
| assembleDebug | 删 APK 两轮独立重编 sha256 同为 `e961e8f9…`（确定性 ✓）。首次构建 hash `a9c8ae9b…` 在变异测试前，经两次变异+精确还原后 Gradle 增量产物状态变化导致字节不同；真机用首次包装上且行为变化验证全部 W68 修复，源码一致 |
| arch-guard | `result=PASS ok=27 vacuous=1 violation=0 fault=0`；G9 `15==15==15`、G12 `199≤200`、G20 146 |
| selftest | **30/30 PASS**（以入仓 `g3_selftest_w68.txt` 实跑为准） |
| fulltest | **tests=911 failures=0 errors=0 skipped=0**，15/15 模块（feature-settings 31） |

行数（`src/main`，G10 口径）：全仓 **39655/42500**；`feature-settings 3452/3500`（余 48）；`core-agent 6327/6500`、`feature-chat 3437/3520`、`core-chat 596/680` 等未动。`@Test` 精确 **911**（909 + 2），`build.yml` 同提交改字面量。

## 步 6 · 台账（本波 diff → 挂账行机械映射）

- 状态列：**216 行 / 45 CLOSED / 160 OPEN / 11 CARRIED**（逐值不变，零销账、零新开）。段数 42 → **43**（W68 段）。`W68-` 行 0。
- **本波每处 `.kt` 修复对应台账行**：

| 本波改动 | 对应台账行 | 留痕 | 状态 |
|---|---|---|---|
| `SessionImportRow.kt` 双因合并 | `W18-09` / `W19-09` | W67 + W68 双注记 | OPEN |
| `EndpointAdvancedConfig.kt` jsonMode 提示 | `W11-04`（让路可观测延伸） | W67 + W68 双注记 | OPEN |
| W67 三处修复（补记） | `W11-04` / `W20-09` | W67 + W68 双注记（订正 W11-04「未改」陈旧注记） | OPEN |

全部不销账——销账权在用户，主理人不代裁。

## 步 7 · 本波计数

**W68 计数（一次性终止，W69 订正）**：`b969d5e..9448e09` = **5 提交 / 7 条 run**（`0ac09b7` 2、`08b6580` 2、`b35eff2` 1、`20f9e4c` 1、`9448e09` 1；两次 Secret 判红已修复，交付锚 `08b6580` 双绿）。**W69 起本口径不再累计**：W69 定稿提交按 W29 降级、不逐号回写、不计入上表、不宣称某个提交是 tip；tip 一律交 `git rev-parse HEAD` 与 Actions 按 `head_sha` 实取。

## 步 8 · 明确未做与边界

- **`nothing_to_drop` 前置判**（W53 根因裁决 §2.1）：属冻结判据族、本波不动、登记。
- **`W24-01` 余项四件**：深浅判据级四态截图 / 协作用例行为级升级仍未做，状态维持 OPEN。
- **销账**：`W11-04` / `W16-03` / `W24-01` / journal 三条老号均具落地条件但销账权在用户，不代裁。
- **MCP 明文 G15b**（R3-b 否决）、1M 满窗真压（R4 永久不得写通过）、发版：均未做。
- **D4 真机边界**：合并副标题瞬时存在、无法稳定 dump，不写成「真机逐字验过」；JVM 纯函数 + 必红为判据主力。
- **出包 hash 差异**：首次构建（真机安装用）与最终双轮确定性 hash 不同，成因如实登记（见步 5），真机行为变化为交叉证。
