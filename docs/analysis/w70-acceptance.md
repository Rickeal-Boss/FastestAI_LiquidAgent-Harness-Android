# W70 验收物 — 分歧裁决 / app 腾行 :core-overlay / AgentRunJournalTest / journal 路径 b 收口

## 步 1 · 分歧裁决（对应 `docs/w70-dispatch.md` 12 条）

| # | 分歧 | 裁决 | 依据 | 落地位置 |
|---|---|---|---|---|
| 1 | N-1「`parallel_tool_calls` 被白名单排斥」 | **实树证伪终局**：键长期在白名单（`EndpointAdvancedValidation.kt:68`），A 案补丁不做 | Python 独立复刻 True；台账 W67 段原文键名即全称，外审引文截断键名才是转写错误 | `docs/w70-dispatch.md` 裁 1；台账 W67 段对照 |
| 2 | journal 收尾路径 (a) 前台服务 vs (b) 范围收口 | **路径 (b)**：前台服务本期不做，范围 3/4 关账 | 外审明示两路径等效关账；接线落点受 G12 顶格约束 | `W9-05` 行 W70 注记 |
| 3 | 销账 7 行 | **销账**（全部可逆、逐行「本波复核指路」） | M1 分层 + 用户本轮「裁决分歧及方向」授权 + W64 条件销账先例 | 台账 7 行 |
| 4 | W24-01 陈旧句与数值判据 | **不删历史、加时点限定 + 补数值判据** | W29 不销毁历史；亮度/对比度面板框量测五格 PASS | `W24-01` 行；`evidence/raw/w70/luminance_probe*` |
| 5 | 段级宣称→行级留痕失守（四次复现） | **工具化**：`scripts/check-row-annotations.sh` 纳入收尾契约 | 人工列举不可靠；机械映射可必红 | 本步 6 实跑 |
| 6 | app 腾行排期 | **本波执行**（W69 §6a 显式排期的结构专波） | app 1597/1600 余 3 行；W66 `:core-chat` 同型先例 | 本步 2 |
| 7 | journal 测试模块化 | **本波执行**（独立 `AgentRunJournalTest`） | 此前只经 `AgentRunnerTest` 间接覆盖 | 本步 3 |
| 8 | RemoteLlmEngine KDoc 滞后 | **同步** `hasEmittedAny` 语义（含建议级第三处补词） | 与 `ProviderAdapter.terminationReason` 第 3 条一致 | 纯注释 diff |
| 9 | G10 常态打印 | **做**（展示性，判定逻辑零改动） | 39733/42500（g2 取证时点）常年不可见；终态实跑 39734 | 闸 2 输出 |
| 10 | 授权链 7 条 | 方向类给值、其余递出待字面 | 泛授权授权执行、不授权逐条数值确认 | handoff §八 |
| 11 | 收尾计数 | 沿 W69 一次性终止口径 | 不逐号累计、不宣称 tip | 本步 7 |
| 12 | 外审制品清单 | 按硬边界出（不含会话历史/凭据/端点标识/下一链建议） | 隐私卫生铁律 | handoff §十 |

## 步 2 · 代码主波（app 腾行 `:core-overlay`）

- 新模块 `:core-overlay`（`com.android.library` + Kotlin + Compose，包 `…core.overlay`）：
  `ConversationDrawer.kt` 266 行 + `AppNavigationBars.kt` 240 行（择机迁入**已完成**，
  `TabSpec` 参数化解耦 `TopDestination`；`ChatTabIcon`/`iconOf`/`topDestinationTabs` 映射留守 app）。
- `DRAWER_WIDTH` 随迁为单一定义（AppScaffold import）；8 条 `drawer_*` 文案随组件落
  core-overlay 资源（app 同名条目双侧同步注释已在场）。
- 守卫六处注册：`MODULES` / `LINE_CAPS`（`core-overlay|400|900`）/ `FORBIDDEN_EDGES`（14 行加边 + 自身 1 行）/ `MAIN_PATHS` / `CJK_SCAN_PATHS` / selftest `preflight()`；
  `settings.gradle.kts` 15→16 模块；`docs/01-architecture.md` 两张表加行（`TOTAL_LINE_CAP` 42500 不动）。
- `app/build.gradle.kts` +3 行（白名单缺口，报备→批准→补录）。
- 行数：app **1141**/1600（原 1597）、core-overlay **506**/900、全仓 **39734**/42500（39733 = g2 取证时点值，终态实跑 39734，差额 = `RemoteLlmEngine.kt` 第三处 KDoc 补行；W71 订正）。

## 步 3 · journal 测试 + KDoc + G10 展示

- `AgentRunJournalTest`（JUnit4，JVM）**13 @Test**：`findUnsettledIn` 七形态（配对/只 started 弹/孤立 settled 不弹/交错/半写行丢弃/空输入/分合流 trim）+ `wellFormed` 六形态（合法/非 32 hex/零次与两次 ` at=`/非数字尾与空尾/半写/前缀互斥）。
- **必红变异 2 条**（A 半写行丢弃、B 只 started⇒弹出）：各 rc=1 红→cp 还原→绿→`git diff` 空；证据 `evidence/raw/w70/mutation_agentrunjournal.txt`。
- `FileRunJournalStore` 有界轮转跳过（`core-agent` 禁依赖 `core-data` 的 G6 硬边），KDoc 写明。
- `RemoteLlmEngine` KDoc 三处 `hasEmittedAny` 语义同步（纯注释）。
- arch-guard G10 正常态打印「全仓合计 n/42500 + 各模块行数」（零判定逻辑改动；独立 printf 规避 guard_ok extra 覆盖坑）。

## 步 4 · 闸门

| 闸 | 结果 | 证据 |
|---|---|---|
| 1 `assembleDebug` | 见固定字段行 `DET_1` / `DET_2` | `evidence/raw/w70/g1_assemble_deterministic.txt` |
| 2 `arch-guard` | `PASS ok=27 vacuous=1 violation=0 fault=0`（G9 16==16==16） | `evidence/raw/w70/g2_arch_guard_w70.txt` |
| 3 `selftest` | **31/31** | `evidence/raw/w70/g3_selftest_w70.txt` |
| 4 `fulltest` | **928 / 0 / 0 / 0**（15/16 模块有测试源，core-overlay 无测试源集如实警示） | `evidence/raw/w70/g4_fulltest_w70.txt` |
| 0 `3b-ext` 三路 | route1/2/3 全 0（收尾复跑） | `evidence/raw/w70/g0_secret_gate.txt` |

出包字段：`DET_1=PASS`（B==C 同 hash，A 为跨会话增量态噪声，三 hash 全录）、`DET_2=PASS`（装机包=交付包）。交付 APK sha256 `77243ac919944c26acf4ee54faf3d15d309ca7802b3c35bf45398f554cfac792`。

## 步 5 · 真机（腾行改动面 + 回声 + journal）

| 格 | 形态 | 判定 | 证据 |
|---|---|---|---|
| D1 | 启动 + 页签条渲染（迁出 AppNavigationBars） | ✅ | 启动截图（打码版未入仓，判据口述于 handoff） |
| D2 | 抽屉开合（core-overlay 迁出件） | ✅ 渲染完整 | `dev_w70_drawer_masked.png` |
| D3 | 回声 ping→工具→思考块→pong（1.9k in/172 out） | ✅ | `dev_w70_echo_masked.png` |
| D4 | 页签切换→设置页（迁出 GlassNavBar） | ✅ | `dev_w70_settings_masked.png` |
| D5 | journal 落盘 started/settled 配对（tools=1） | ✅ | `deviceLogTail.txt` + run-journal 现场读 |
| D6 | MCP 端到端 | ⛔vacuous | 用户指令本波不测，只作理论推演 |
| D7 | 1M 满窗真压 | ⛔vacuous | 未行使；R4 永久不得写通过 |
| D8 | doze 强杀恢复（前台服务） | ⛔vacuous | 裁决路径 b 本期不做；触发信号开波 |

## 步 6 · 台账

- 216 行 / **52 CLOSED / 154 OPEN / 10 CARRIED**；段数 44 → **45**；零 `W70-` 行。
- 销账 7 行：`W11-04`/`W9-09`/`W6-08`/`W9-05`/`W24-03`/`W3-05`/`W16-04`（逐行「本波复核指路」，全部可逆）。
- 维持 OPEN：`W24-01`（W69 四态 + W70 数值判据留痕）、`W16-03`（W70 未动清单项留痕）。
- 机械校验：`check-row-annotations.sh 70` rc=0（9 个 ID 全覆盖）；`69` rc=0（回归）。

## 步 7 · 收尾计数

一次性终止口径：交付判据 = 含代码终态提交的那组双 run（Secret scan `46277609513` success / Build `46277609303` success，四字段公开 API 按 `head_sha` 实取），不逐号累计、不宣称某个提交是 tip；此后 docs 提交按 W29 降级。三提交形态：docs 第 0 车 + feat 代码批 + fix 脱敏补漏。三处同值（本步 / W70 段 / handoff §九）。

## 边界（不写成通过）

1. journal 前台服务按裁决不做（范围 3/4）；doze 强杀场景未构造 ⇒ ⛔vacuous。
2. N-1 为实树证伪登记，非「重测通过」；停止同型重测。
3. MCP 端到端 ⛔vacuous（用户指令只理论推演）；1M 满窗真压 R4 永久不得写成通过。
4. CI 曾判红一次（3b-ext 第四类用户路径字面漏脱敏，位置为 selftest 证据第 3 行），修证后同型复扫全绿——如实登记，不隐去。
5. `W24-01`/`W16-03` 维持 OPEN（出口判据未齐）；销账 7 行可逆，销账终裁权在用户。
