# W133 派单卡 — 外审三报告核实修复波（A 同组 pop 方向 P1 / B 覆盖闸 P2 / D 死档接线 P2 / E 钳制判据 P2 / F 展开残行 P2 / G 注释 P3 + 抽屉左缘手势热修 + W129 顶栏横向汇聚 + 真机复验 + 推送 CI）

> **波次定性**：用户字面「深度分析外审报告 并核实是否需要修复；老规矩进行本地功能 adb 调试（工作空间里编译工具），推仓库及 CI 构建」；期间用户真机报「左滑拖动抽屉进入失效问题，只有返回时才能够拖动」并确认「触发段太过靠近系统手势了所以导致打架」；以及对 W129 探路件订正「其实是需要将顶栏四按钮+胶囊横向的往中间靠拢至完全融合为一个居中小胶囊」。老规矩本地编译 + 真机 adb 视觉行使 + 推送 CI。
> **BASE = `99d3035`（W132 收尾批 / 最终证据树）**；W132 收尾批双 run（Build `50086928315` / Secret `50086928139`，均 success，`created` 2026-12-17T15:20:13Z）本波主批首笔补登 w105 §五。
> 终态 **46965/49999（余 3034）**；`@Test` 1296（+9）；Python 单测 **203** 条；功能占比 **129/267 = 48.3%** ⚠️。

## 〇、常驻八件表（权威面 = 本表 = 验收物 §二 = 交接 §五 = 台账 W133 段）

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数硬顶 | **49999（第四次扩容延续）** | **46965/49999（余 3034）**；相对 BASE 新增 +267 / 删除 −125 / 净增 +142；app 1598/1600（余 2）、feature-chat 3516/3520（余 4）、core-design 9692/12600、core-design-liquid 4377/4400、feature-settings 3325/3500、core-overlay 784/900；不结转、触顶只拆不拓 |
| 2 | tip run 递归死结 | 契约㉒ 三分支 | W132 收尾批 `99d3035` 双 run（Build `50086928315` / Secret `50086928139`）本波主批首笔补登；本波收尾批含 evidence ⇒ 主批 tip 双 run 由收尾批同波登记 |
| 3 | 销账三件套 | 呈字面、不代裁 | 维持挂账、零销账 |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；截图 7 张裁切/马赛克脱敏入仓 |
| 5 | 分支隔离新语义（A5） | 呈字面、不代裁 | 未动 |
| 6 | g6 纸 head↔树绑定 | ⑩ attestation + 仓外真值源延续 | 主批 g6 head=BASE `99d3035`、无 commit 行；收尾批回填主批 sha；收尾批 CI 全量对账 |
| 7 | 方向 2 剩余口径 | 本波实算 | 功能占比 **129/267 = 48.3%** ⚠️（<70%：三报告修复 + 手势热修 + 汇聚 KDoc 密集；逐波如实登记）；累计 ⚠️ 待字面 |
| 8 | UI 大改放行门禁 | 用户字面显式（暂时）越过（ⓐ 形态登记，非清账） | 不涉放宽；A–E 核销状态不变 |

## 一、三报告核实与修复面（A–H）

### 1.1 主裁决表（报告出处 / 核实 / 本波修? / 方案 / 判据）

| 项 | 报告 | 核实 | 本波 | 方案 | 判据 |
|---|---|---|---|---|---|---|
| A 同组 pop 方向 | R1 P1-1 | ✅ 成立（`slideDirection` 同 topIndex 得 +1 ⇒ 同组 pop 像前进） | **修** | 新增 `popSlideDirection`（同 topIndex 固定 −1、跨组沿用 `slideDirection`）；`AppNavHost` popEnter/popExit 改调；app 靠 KDoc 压缩腾行 | `AppNavigationTest` 2 改 + 新增 `popSlideDirectionSameGroupIsAlwaysMinusOne` |
| B `cover > 0f` 开闸 | R2 P2-1 | ✅ 成立（cover∈(0,1) 时原路径已 `drawContent()` ⇒ 条带画两遍；四断言只测两端） | **修** | `foregroundRepaintEnabled` 闸门 `cover >= 1f`；KDoc 同步 | `OverlayBlurMathTest` 新增 `cover未满格不得补绘`（0.5 / 0.999 / (0.5,0.3) false；0.01,1 true） |
| C 条带重绘整个子树 | R2 P2-2 | ⚠️ 源码成立但幅度受限（GlassScaffold 是 Column：带内只多 12dp 列表首行切片 + 同屏壁纸；壁纸平滑 ≈ 不可见） | **真机取证、不改代码** | 有内容对话页 + 抽屉中段真机量化（带底缘亮度差 0.47 ≤ 2；带内无清晰文字） | `g5` 第 7 张 + 像素实测（风险仍按代码语义登记） |
| D CARD/BUBBLE 死档 + 材质映射无判据 | R1 P2-1 / R2 P2-3 | ✅ 成立（八档只 6 档被消费；`glassShadow` 的 `when` 无判据） | **修** | `GlassGlowTier` public；`glowTierFor` 外提；`glassShadow(tier=)`；`liquidGlass`/`LiquidGlassSurface` 加 `glowTier`；`GlassCard`→CARD、`GlassBubble`→BUBBLE；`glowState`/`tierState` | `GlassGlowTest` +2（五材质→档位映射表驱动 + CARD/BUBBLE 消费形态） |
| E 档位判据钉旧四档 / 无钳制判据 | R1 P2-2 | ✅ 成立（settings 旧测钉已删 `ContextWindowRows` 四档；`CAP_PRESETS` 6 档无钳制一致性；`SettingsRepositoryPersistenceTest` 同漏 192K/256K） | **修** | `CAP_PRESETS` 改 internal；feature-chat 新 `CapPresetsClampTest`（6 档 size/升序/去重/落 MIN..MAX/coerceIn 等值）；删 settings 旧四档测；persistence 六档 | `CapPresetsClampTest` +1；settings −1 |
| F 展开态半截残行 | R1 P2-3 / P2-V1 | ✅ 成立（6 档撑高后「模型配置」被面板底缘裁成半截残行） | **修** | 展开态收起端点行（`for (endpoint in endpoints) if (!capExpanded)`）；`模型配置` 常显；feature-chat 净 −4 | `CapExpandRowStructureTest` 新增用例 + 真机 `shot_w133_endpoint_cap_expanded` |
| G 注释 / 措辞 | R1 P3 / R2 P3 | ✅ 4 处 0.92/0.552 漂移；`GlassTriggerFx`「扫过」措辞不准；`glow` 未包 State | **修** | 注释数字订正 0.88/0.528；措辞改「全高渐变淡入淡出」；`glow` 入 `rememberUpdatedState`（行数 0） | 既有判据同源常量（0 新增） |
| H 硬顶语义成文 / 观察项 | R3 | docs-only / 观察 | 登记（不改代码） | — | 台账/交接如实登记 |

反证两处（R1 论断不成立）：① R1 P3-2「`GlassTriggerFx` 的 `by animateFloatAsState` 在组合期逐帧重组」不成立——progress 的引用点全在 `graphicsLayer`/`drawWithContent` 绘制期 lambda，组合期零读（保持原样）。② R1「20+ LiquidGlassSurface 调用点」实测 10 处；`.liquidGlass` 12 处；逐点归类后只有 `GlassCard`/`GlassBubble` 需显式档位，其余落既有 6 个被消费档。

### 1.2 用户追加两项（真机报告 + W129 订正）

| 项 | 字面 | 根因/方案 | 判据 |
|---|---|---|---|
| 抽屉左缘手势失效 | 「左滑拖动抽屉进入失效，只有返回时才能够拖动」「触发段太过靠近系统手势了所以导致打架」 | ① `detectHorizontalDragGestures` 的 `onDragStart.start` 是越过 touchSlop 之后的位置（≈+32px）⇒ 40dp 起拖带可用区被吃一小半；② 系统返回手势区（真机 down.x≤70px）与左缘带重叠打架。修：`awaitFirstDown` 按下点判据（`drawerDragStartsAt`）+ 左缘带 `systemGestureExclusion` 申报 + `EDGE_SWIPE_WIDTH` 40→64dp | `LiquidDrawerShellTest` +2（按下点判据 + 源码形态）；真机 g5 手势节 |
| W129 顶栏消隐订正 | 「其实是需要将顶栏横向的往中间靠拢至完全融合为一个居中小胶囊」 | W130/H 只做了模糊/淡出/下沉，缺横向汇聚。修：`revealConvergeX` / `revealConvergeWidth` 纯函数 + `DRAWER_REVEAL_MERGE_WIDTH_DP=56dp`；`GlassTopBar` 的 Row 改 `RevealTopBarRow`（自定义 `Layout`，layout 阶段现读 provider；p=0 与原 Row 布局等价；三段全局 p 同源汇聚，错峰只留 alpha/blur） | `DrawerRevealTest` +2（横移端点/单调/钳制；收窄端点/防倒挂放大/单调）；`GlassSplitStructureTest.topBarButtonsAreNotUnderTheTitleBarGlass` 形态同步；真机 `shot_w133_drawer_converge_mid1/2` |

### 1.3 如实订正（G-4 等）

- R2 P3-2：W131 g5 记「拼接缝 ~57%」系估读；实测列梯度最大峰 x=716/1080 = 66.3%。旧锁件不回改，本波新文档订正。
- `GlassSplitStructureTest` 单用例：W133 汇聚改 Layout 后旧断言（title `weight(1f)` + 外层 Row `spacedBy(8.dp)`）与设计互斥 ⇒ 只改该用例（判据同步到新形态），其余用例/文件未动。
- `AppNavigationTest` 旧判据「四处转场各读一次 slideDirection=4」随 A 修复同步为 2+2。

## 二、改动清单（文件域）

- main 23 个 .kt 文件改动（+267/−125/净 +142）：app 2（`AppNavigation.kt`/`AppNavHost.kt`）；core-design 8（`DrawerReveal.kt`/`GlassTopBar.kt`/`GlassButton.kt`/`GlassChip.kt`/`GlassGlow.kt`/`GlassSurface.kt`/`GlassTriggerFx.kt`/`LiquidGlassModifier.kt`/`OverlayBackdropBlur.kt`）；core-overlay 1（`LiquidDrawerShell.kt`）；feature-chat 1（`ModelEndpointSheet.kt`）。
- test：改 8（AppNavigationTest / OverlayBlurMathTest / GlassGlowTest / GlassSplitStructureTest / CapExpandRowStructureTest / LiquidDrawerShellTest / DrawerRevealTest / SettingsContractTest / SettingsRepositoryPersistenceTest）+ 新 1（`CapPresetsClampTest.kt`）。
- 常量：`.github/workflows/build.yml` — `EXPECTED_TESTS '1296'`、`CURRENT_WAVE '133'`、`RECONCILE_SPEC_SHA` 随波。

## 三、本地 adb 调试与真机复验

- 构建：`bash scripts/localbuild.sh :app:assembleDebug` ⇒ APK **72072568** B，sha256 `aa4463e10ee9735208338f02443ad0bd259bc1f453b05f3f29601df11dac7e29`；`pm path` → `exec-out cat` sha256 与本地逐字节一致。
- 设备：Android 13（SDK 33）；1080x2400 / density 480（机型串属隐私边界，不复述）。
- 7 张裁切/马赛克脱敏截图（`evidence/raw/w133/shot_w133_*.png`）：端点弹窗收起/展开（展开态端点行收起、模型配置整行可见）、对话气泡（BUBBLE 档观感）、抽屉汇聚中段 ×2（p≈0.30/0.43）、抽屉全开、有内容对话页 + 抽屉中段（C 条带取证：带底缘亮度差 0.47）。
- 手势热修真机判据：修复前 down.x=90/100/110 无效、≤70 被系统截走；修复后 down.x=80/100/150 开抽屉、down.x=30 仍归系统返回（预期）；有效起拖带 ≈ 72..192px。
- 未捕到 / 未行使（如实）：A 同组 pop 转场中段帧；收敛 p→1 的中心小胶囊帧（被抽屉覆盖）；B/E 为 JVM 判据；对话框遮罩/深色主题未复测；A 线逐档 halo 调参未做。

## 四、闸门与证据（`evidence/raw/w133/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；**46965/49999（余 3034）**；app 1598/1600、feature-chat 3516/3520、core-design 9692/12600、core-overlay 784/900、core-design-liquid 4377/4400 | `g1` |
| fulltest | **1296/0/0/0**（EXPECTED_TESTS '1296' 同笔；+9） | `g3` |
| selftest | **52/52 PASS**（独占；HEAD=BASE 仓根直跑） | `g6` |
| 编译/装机 | BUILD SUCCESSFUL；APK **72072568** B；`aa4463e1…ac7e29`；装机逐字节一致 | `g4` |
| w55 / w46 | 14 锚点 / 22 认领 / 11 哨兵（持平）；三路 0（scanned=2325） | `g2` / `g7` |
| verify | manifests=76 rows=1017 rc=0 | `verify` |
| Python | **203** 条 | `g10` |
| 功能占比 | **129/267 = 48.3%** ⚠️ | `g9` |
| 真机 | 7 张裁切/马赛克脱敏截图 + 行使清单 + 未捕到如实 | `g5` |

## 五、收尾契约（新方式）

- `evidence/raw/w133/index.md` 五段形态；`code_tree` 主批 pending → 收尾批回填；`final_evidence_tree` 恒 pending 由下一波承接。
- `numbers.json` 8 指标 × 5 载体 = 40 targets；`RECONCILE_SPEC_SHA` 随波重算；spec-w133 资产主批前上传 release（verify_spec_truth 仓外真值源）。
- 主批（代码 + 判据 + 证据 + 文档 + build.yml 常量 + 补登 W132 收尾双 run）→ 收尾批（code_tree 回填 + 主批双 run 登记 + 终态绿纸 + spec 资产替换）。
- 常驻：零销账、零新增挂账号；累计 ≥70% 口径 / 隐私历史重写 / 销账三件套 / A–E 核销维持待字面；`SandboxFilesScreen` 同型违规按用户裁决「后面再修」（不修不销账）。
