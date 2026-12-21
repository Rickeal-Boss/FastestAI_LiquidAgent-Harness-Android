# W133 验收物 — 外审三报告核实修复波（A/B/D/E/F/G + 抽屉左缘手势热修 + W129 顶栏横向汇聚 + 真机复验 + 推送 CI）

## 一、逐项验收（A–H + 用户追加两项）

| 项 | 判据 | 结论 |
|---|---|---|
| A 同组 pop 方向（P1） | `popSlideDirection` 纯函数：同 topIndex 固定 −1、跨组沿用 `slideDirection`；`AppNavHost` popEnter/popExit 改调；`AppNavigationTest` 改 2 + 新增 1（同组 5 例 / 偏移 −1080,+1080 / push 仍 +1） | ✅ JVM 全绿；真机转场中段帧未捕到（如实） |
| B `cover >= 1f` 闸门（P2） | `foregroundRepaintEnabled(...) = hasDrawerReveal && reveal > 0f && cover >= 1f`；`OverlayBlurMathTest` 新增（(true,1,0.5)/(true,1,0.999)/(true,0.5,0.3) false；0.01,1 true） | ✅ JVM |
| C 条带重绘子树风险（P2） | 有内容对话页 + 抽屉中段真机量化：带底缘 y280-292 vs y296-308 均值差 0.47（≤2）；带内 mean\|dy\| 0.507 vs 带下 0.282；无清晰文字 | ⚠️ 本次场景未复现；代码语义风险仍登记 |
| D CARD/BUBBLE 死档 + 材质映射判据（P2） | `GlassGlowTier` public + `glowTierFor` + `glassShadow(tier=)` + `liquidGlass`/`LiquidGlassSurface` 的 `glowTier`；`GlassCard→CARD`、`GlassBubble→BUBBLE`；`GlassGlowTest` +2（五材质映射带驱动 + 消费形态） | ✅ JVM + 真机 `shot_w133_chat_bubbles`（BUBBLE 档观感） |
| E 档位钳制判据（P2） | `CAP_PRESETS` internal；`CapPresetsClampTest` 断言 6 档 size/升序/去重/落 MIN..MAX/coerceIn 等值；删 settings 旧四档测；persistence 六档 | ✅ JVM |
| F 展开态半截残行（P2） | 展开态收起端点行（`if (!capExpanded)`）+「模型配置」常显；`CapExpandRowStructureTest` 新增用例；真机 `shot_w133_endpoint_cap_expanded`（模型配置整行可见、无残行） | ✅ JVM + 真机 |
| G 注释/措辞/glowState（P3） | 0.88/0.528 数字订正；「全高渐变淡入淡出」措辞；`glow` 入 `rememberUpdatedState` | ✅（0 行净变化） |
| H 硬顶语义/观察项 | docs-only / 观察 | 登记、不改代码 |
| 抽屉左缘手势热修（用户报告） | `drawerDragStartsAt` 按下点判据（`awaitFirstDown`）+ `systemGestureExclusion` 左缘带 + `EDGE_SWIPE_WIDTH` 64dp；`LiquidDrawerShellTest` +2；真机：修复前 90/100/110 无效、≤70 被系统截走；修复后 80/100/150 开抽屉、30 仍归系统 | ✅ JVM + 真机 |
| W129 顶栏横向汇聚（用户订正） | `revealConvergeX`/`revealConvergeWidth`/`DRAWER_REVEAL_MERGE_WIDTH_DP=56dp`；`RevealTopBarRow` 自定义 Layout（layout 阶段读 provider；p=0 等价旧 Row）；`DrawerRevealTest` +2；`GlassSplitStructureTest` 单用例同步；真机 `shot_w133_drawer_converge_mid1/2` | ✅ JVM + 真机中段帧 |

## 二、常驻八件表（权威面 = 派单卡 §〇 = 本表 = 交接 §五 = 台账 W133 段）

| # | 事项 | 终态 |
|---|---|---|
| 1 | 行数硬顶 | **46965/49999（余 3034）**；相对 BASE 新增 +267 / 删除 −125 / 净增 +142；app 1598/1600（余 2）、feature-chat 3516/3520（余 4）、core-design 9692/12600、core-design-liquid 4377/4400、core-overlay 784/900、feature-settings 3325/3500 |
| 2 | tip run 递归死结 | W132 收尾批 `99d3035` 双 run（Build `50086928315` / Secret `50086928139`，success）本波主批补登；本波收尾批含 evidence ⇒ 主批 tip 双 run 由收尾批同波登记；本波收尾批 tip run 由下一波首笔补登（契约㉒） |
| 3 | 销账三件套 | 维持挂账、零销账 |
| 4 | 隐私历史重写 | 不动、不 force-push；截图 7 张裁切/马赛克脱敏入仓（端点列表行与顶栏胶囊端点副标题马赛克） |
| 5 | 分支隔离新语义（A5） | 未动 |
| 6 | g6 纸 head↔树绑定 | 主批 head=BASE `99d3035` / 无 commit 行；收尾批回填主批 sha；收尾批 CI 全量对账 |
| 7 | 方向 2 剩余口径 | 功能占比 **129/267 = 48.3%** ⚠️（<70%：Kdoc 密集；逐波如实登记）；累计 ⚠️ 待字面 |
| 8 | UI 大改放行门禁 | 用户字面显式（暂时）越过（ⓐ 形态登记，非清账）；A–E 核销状态不变 |

## 三、数字面（全部证据件实取）

| 闸 | 实测 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；**46965/49999（余 3034）** | `g1` |
| fulltest | **1296/0/0/0**（+9） | `g3` |
| selftest | **52/52 PASS**（独占；HEAD=BASE 仓根直跑） | `g6` |
| 编译/装机 | BUILD SUCCESSFUL；APK **72072568** B；`aa4463e10ee9735208338f02443ad0bd259bc1f453b05f3f29601df11dac7e29`；装机逐字节一致 | `g4` |
| w55 / w46 | 14 锚点 / 22 认领 / 11 哨兵（持平）；三路 0（scanned=2325） | `g2` / `g7` |
| verify | manifests=76 rows=1017 rc=0（终态见收尾批绿纸） | `verify` |
| Python | **203** 条 | `g10` |
| 功能占比 | **129/267 = 48.3%** ⚠️ | `g9` |

**机器对账锚句（number-reconcile target 用）**：`arch-guard` PASS ok=28 vacuous=1 violation=0 fault=0。**46965/49999（余 3034）**；`fulltest` **1296/0/0/0**；selftest **52/52 PASS**（独占）；w46 三路 0（scanned=2325）；APK **72072568** B；Python **203** 条；功能占比 **48.3%**。

## 四、真机行使（7 张裁切/马赛克脱敏截图）

- `shot_w133_endpoint_cap_collapsed.png`：端点弹窗一段收起态（端点行马赛克；上下文窗口档位 / 1M；模型配置行完整）。
- `shot_w133_endpoint_cap_expanded.png`：F 修复正控 —— 展开态端点行收起，6 档 + ✓ 1M + 箭头向上，「模型配置」整行完整可见（无半截残行）。
- `shot_w133_chat_bubbles.png`：对话气泡（用户 + 助手思考块）BUBBLE 档观感；端点副标题马赛克。
- `shot_w133_drawer_converge_mid1.png`：抽屉中段 p≈0.30 —— 顶栏 ☰ 右移、actions 左移、标题胶囊收窄。
- `shot_w133_drawer_converge_mid2.png`：p≈0.43 —— actions 继续向中心靠拢、标题胶囊更窄。
- `shot_w133_drawer_open.png`：抽屉全开（状态栏浅色图标、三段缝细线、亮蓝新建对话）。
- `shot_w133_drawer_band_mid.png`：有内容对话页 + 抽屉中段（C 条带取证，带底缘亮度差 0.47）。
- 未捕到 / 未行使（如实）：A 同组 pop 转场中段帧；收敛 p→1 中心小胶囊帧（被抽屉覆盖）；B/E 为 JVM 判据；对话框遮罩/深色主题未复测；A 线逐档 halo 调参未做；未回灌整段 logcat。

## 五、如实订正

1. 旧 W131 g5 记「拼接缝 ~57%」为估读，实测 x=716/1080 = 66.3%；旧锁件不回改，本波新文档订正。
2. `GlassSplitStructureTest.topBarButtonsAreNotUnderTheTitleBarGlass` 随 W133 汇聚（Row→Layout、去 weight(1f)、gap 由 measure 承担）同步为语义等价新形态判据。
3. 手势热修：`EDGE_SWIPE_WIDTH` 40→64dp（扣除系统手势区后保留 ~40dp 起拖带）；`systemGestureExclusion` 在部分系统上仍不阻止系统返回截走最左 ~24dp（真机如实）。
4. `SandboxFilesScreen` 同型违规按用户裁决「后面再修」，不修不销账；ⓓ/ⓒ 待字面项不代裁。
