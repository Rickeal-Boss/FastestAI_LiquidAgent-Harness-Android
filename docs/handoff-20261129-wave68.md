# W68 交接 — 外审 P1 留痕补齐 + importSubtitle 双因合并 + jsonMode 让路可观测 + D7 真机补样

## 一、本波做了什么（一段话）

按用户「继续按裁决计划全面推进、不要判据升级→全空转→重新取证的零改动循环；深度裁决分歧；先本地/真机测试，边测边改，没问题再推仓 + CI；NVIDIA 免费多模型端点密钥留真机，MCP 内网关闭暂不测；截图打码 + deviceLogTail」推进。本波是**真代码波**：三份 W67 外审件一致点名的 P1「四行行级留痕缺失」纯文档补齐（W11-04/W18-09/W19-09/W20-09 各补 W67+W68 双注记，订正 W11-04 陈旧「未改」注记，状态一律维持 OPEN、销账权在用户）；两处真代码修复 —— `importSubtitle` 双因掩盖（role=tool 丢弃计数被空正文计数静默掩盖，抽纯函数四态合一 + 合并文案）与 jsonMode 让路可观测性（设置页副标题切换让路说明）。新增 2 条测试各带**独立必红变异**，`@Test` 909 → 911。真机补齐 W67 遗留的 D7 干净样本：在 NV Lightning（jsonMode=true + tools=true）上端到端验证工具循环、无 400。四闸门全绿、确定性出包同 hash。

## 二、分歧裁决（逐条给值）

见 `docs/w68-dispatch.md` 裁 1–7 与 `docs/analysis/w68-acceptance.md` 步 1。要点：

- **裁 1 · 补四行留痕**：三份外审件一致点名 `W11-04`/`W18-09`/`W19-09`/`W20-09` 零 W67 注记（第三波复现「段级写了、行级没写」）。四行各补 W67+W68 双注记、订正陈旧注记，**零销账、零新开**，状态维持 OPEN（销账权在用户）。
- **裁 2 · 授权链**：沿用 M1 分层、既有裁决，不写成「用户已确认」、不代裁销账。本波不新开方向、不改阈值、不发版。
- **裁 3 · 一条行为一条必红**：两条新测试各配独立必红变异（恢复掩盖形态 / 去掉 UI 切换分支），还原 sha256 逐字节一致 —— 消除 W67 P1-3「3 变异覆盖 4 用例」的自述悬空。
- **裁 4 · importSubtitle 双因合并**：抽纯函数 `importedSubtitleRes`/`importedSubtitleArgs`（JVM 可测，解开 W67 裁 6「JVM 不可验证故顺延」死结），双因同时 >0 走合并资源，两单因 + 零丢弃为回落正控。
- **裁 5 · jsonMode 让路可观测**：设置页 jsonMode 开关开启时副标题切换为让路说明，关闭态维持原文案。
- **裁 6 · D7 补样**：用设备已配 NV Lightning（jsonMode=true + tools=true）设当前，端到端验证 tools 生效且无 400。
- **裁 7 · 端点/MCP 口径**：密钥留设备、端点标识不回灌、MCP 内网关闭不测、1M 满窗 R4 永不写通过。

## 三、代码（两处，逐处给因果）

| 文件 | 改动 | 为什么 |
|---|---|---|
| `feature-settings/.../SessionImportRow.kt` | `importSubtitle` 抽纯函数 `importedSubtitleRes`/`importedSubtitleArgs`，双因合并优先 + 两单因回落 + 零丢弃 | 原 `if (droppedBlank>0)…else if (dropped>0)` 在两因同时 >0 时只显示前者，role=tool 丢弃计数被静默掩盖（`W18-09`/`W19-09` 遗留） |
| `feature-settings/.../EndpointAdvancedConfig.kt` | jsonMode 开启时副标题切 `adv_json_mode_yield` | `buildBody` 的 `&& tools.isEmpty()`(W11-04) 是静默让路，UI 不提示会被当成设置被丢弃 |
| `feature-settings/.../strings.xml` / `strings_advanced.xml` | +2 文案 | 合并副标题三占位符 / 让路说明 |
| `feature-settings/.../SettingsContractTest.kt` | +2 测试 | 双因合并配平 / jsonMode 副标题切换，各带独立必红 |

`buildBody` / `decorate` / journal / 压缩 / 事件序列一字未动；`LINE_CAPS`/`TOTAL_LINE_CAP`/`VACUOUS_BASELINE`/`AGENT_RUNNER_CAP` 全未动。

## 四、账本与守恒

- 台账状态列实跑：**216 行 / 45 CLOSED / 160 OPEN / 11 CARRIED**，与 W67 逐值相等；段数 42 → **43**；零 `W68-` 行。
- `EXPECTED_TESTS` **909 → 911**（+2，同提交对账 + W67/W68 归因行）；`EXPECTED_CLAIMS` 15 未变；G20 从 143 → 146（W68 交接正文新增 `W11-04`/`W18-09`/`W19-09`/`W20-09` 四个已在台账内的 ID 字面，扫描计数增加、非新开挂账）。
- 行数：全仓 **39655/42500**；`feature-settings 3452/3500`（余 48）；`core-agent 6327/6500`、`feature-chat 3437/3520`、`core-chat 596/680` 未动。
- 四行行级留痕：`W11-04` / `W18-09` / `W19-09` / `W20-09` 各补 W67 + W68 双注记，状态维持 `OPEN`。

## 五、改动面

| 文件 | 动作 | 说明 |
|---|---|---|
| `SessionImportRow.kt` / `EndpointAdvancedConfig.kt` / 两份 strings / `SettingsContractTest.kt` | 改 | 两处真修复 + 2 测试 + 2 文案 |
| `.github/workflows/build.yml` | 改 | EXPECTED_TESTS 911 + W67 +4 / W68 +2 归因 |
| `docs/06-deferred-ledger.md` | 改 | 四行双注记 + W68 段 |
| `docs/w68-dispatch.md` / `docs/analysis/w68-acceptance.md` / 本交接 | 新增 | 裁决 / 验收 / 交接 |
| `evidence/raw/w68/**` | 新增 | 逐件见 `MANIFEST_w68.txt` |

## 六、四闸门 + 真机

- 闸 1 `assembleDebug`：删 APK 两轮独立重编 sha256 同为 `e961e8f9…`（确定性 ✓）。首次构建（真机安装用）hash `a9c8ae9b…` 在变异测试前，中间两次变异+精确还原后 Gradle 增量产物状态变化导致字节不同；真机用首次包装上且行为变化验证全部 W68 修复，源码一致，交叉证成立。
- 闸 2 `arch-guard`：`result=PASS ok=27 vacuous=1 violation=0 fault=0`；G9 `15==15==15`、G12 `199≤200`、G20 146。
- 闸 3 `selftest`：**30/30 PASS**（见 `evidence/raw/w68/g3_selftest_w68.txt`）。
- 闸 4 `fulltest`：**tests=911 failures=0 errors=0 skipped=0**，15/15 模块。
- 真机：D1 回声 ✅、D2 jsonMode 让路 UI 提示 ✅、D3 D7 工具端到端 ✅（W67 遗留补样）、D4 importSubtitle 双因合并 ⚠️部分（JVM 必红为判据主力，真机合并副标题瞬时无法稳定 dump）、D5 MCP/journal/1M ⛔vacuous。

## 七、CI（公开 API 四字段，curl 直连实时数据）

四字段公开 API 实取（curl 直连、非缓存）：

| run | workflow | status | conclusion | head_sha |
|---|---|---|---|---|
| `46254557296` | Build | completed | success | `0ac09b7` |
| `46254557292` | Secret scan | completed | **failure** | `0ac09b7` |
| `46254840322` | Secret scan | completed | success | `08b6580` |
| `46254840290` | Build | completed | success | `08b6580` |
| `46255221719` | Secret scan | completed | **failure** | `b35eff2` |
| `46255365506` | Secret scan | completed | success | `20f9e4c` |
| `46255684462` | Secret scan | completed | success | `9448e09` |

（`b35eff2`／`20f9e4c`／`9448e09` 三条为纯 `docs/**` 提交，Build 按 `paths-ignore` 未触发 —— 显式写「未触发」，不按缺行省略。）

主体代码提交 `0ac09b7` 的 Secret run 因 3b-ext 命中证据里的本机路径形态判红（本地预检时证据尚为 untracked、`git grep` 只扫 tracked 故漏扫）；脱敏修复提交 `08b6580` 双 run 全绿为**交付判据**。本次回填提交含 `docs/**` 与已推送 CI 后的计数订正；按本项目「最终 tip 交 atom 实取、不硬写 sha」纪律，回填写数不逐号追认。

## 八、明确未做

- `nothing_to_drop` 前置判（W53 根因裁决，冻结判据族、登记不动）。
- `W24-01` 余项四件、深浅判据级四态截图、协作用例行为级升级（维持 OPEN）。
- 销账：`W11-04`/`W16-03`/`W24-01`/journal 三条老号具落地条件但销账权在用户，不代裁。
- MCP 明文 G15b（R3-b 否决）、1M 满窗真压（R4 永久不写通过）、发版（暂缓）。
- D4 真机合并副标题瞬时存在、不写成「真机逐字验过」。

## 九、收尾契约（三处数字相等）

**W68 计数（一次性终止，W69 订正）**：`b969d5e..9448e09` = **5 提交 / 7 条 run**（`0ac09b7` 2、`08b6580` 2、`b35eff2` 1、`20f9e4c` 1、`9448e09` 1；两次 Secret 判红已修复，交付锚 `08b6580` 双绿）。**W69 起本口径不再累计**：W69 定稿提交按 W29 降级、不逐号回写、不计入上表、不宣称某个提交是 tip；任何 tip 以 `git rev-parse HEAD` 与 Actions 按 `head_sha` 实取为准。**不得为补链新建「收尾契约订正」提交。** handoff／验收物／台账三处同值；状态列维持 216 行／45 CLOSED／160 OPEN／11 CARRIED，零销账、零新开、零 `W68-` 行，段数 42 → 43。

## 十、交给外部审查团队的制品 + 边界声明

**制品**：本交接、`docs/analysis/w68-acceptance.md`、`docs/w68-dispatch.md`、`docs/06-deferred-ledger.md` 的 W68 段与四行双注记、`evidence/raw/w68/` 全部文件（含 `MANIFEST_w68.txt`）、`.github/workflows/build.yml` 归因行。

**不含**：会话历史 / 凭据 / 未打码账号字段 / 端点标识（型号名 / URL / provider 一律占位符或打码）/ 设备序列号 / SSID / 本机路径 / 私人图片 / 整段 logcat /「建议下一链做什么」。

**边界**：① 两条代码修复各有独立必红变异、还原逐字节一致，不冒充「正控即变异」；② D4 合并副标题真机瞬时存在、判据主力是 JVM 纯函数，不写成真机逐字验过；③ D7 干净样本取到、端点密钥始终留设备未回灌；④ 首次构建与最终双轮出包 hash 不同，成因如实登记、交叉证为真机行为变化；⑤ 台账状态列零变化，销账权仍在用户；⑥ 本波止于交接，交由外部团队审查。
