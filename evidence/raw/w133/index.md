# W133 证据索引 — 外审三报告核实修复波（A pop 方向 / B 覆盖闸 / D 死档接线 / E 钳制判据 / F 展开残行 / G 注释 + 抽屉左缘手势热修 + W129 顶栏汇聚 + 真机复验 + 推送 CI）

> 唯一外审入口。五段形态（① 基线 ② 增量 ③ 已裁决常量与判据谱系 ④ 证据与制品 ⑤ 外审/用户意见回执）。

base = 99d30351c93f529866df91b8a91d0e554205586e
code_tree = 8328abbff12287534c1a419eddcd129a1f9a2d36
final_evidence_tree = pending
prev_final_evidence_tree = 99d30351c93f529866df91b8a91d0e554205586e

## ① 基线

- BASE（上一批真 tip）= `99d3035`（W132 收尾批 / 最终证据树）。
- 契约㉒ 首笔补登（公开 API 实取 completed/success/push）：W132 收尾批 `99d3035` 双 run
  `50086928315`（Build，五 job 全 success）/ `50086928139`（Secret scan，success），
  `created` 2026-12-17T15:20:13Z，入 w105 §五。
- **CI 实况**：主批/收尾批逐批登记 w105 §五（本 index 随批更新）；收尾批 `code_tree` 回填主批
  Build 绿提交并替换 spec-w133 资产（code_tree 回填版）。
- **承接链（⑯-c）**：本波 `prev_final_evidence_tree` = BASE = `99d3035`。
- 三术语：BASE / 代码树（主批 commit，收尾批回填）/ 最终证据树（收尾批 commit，由下一波承接）。

## ② 增量

- **外审三报告核实修复**：A 同组 pop 方向（`popSlideDirection`；`AppNavHost` popEnter/popExit）；
  B `foregroundRepaintEnabled` 闸门 `cover >= 1f`；D `CARD/BUBBLE` 死档接线（`GlassGlowTier` public +
  `glowTierFor` + `liquidGlass`/`LiquidGlassSurface` 的 `glowTier` + `GlassCard`/`GlassBubble` 显式档位）；
  E `CAP_PRESETS` internal + `CapPresetsClampTest`（删 settings 旧四档测）；F 展开态收起端点行
  （`if (!capExpanded)`）；G 注释 0.88/0.528 / `GlassTriggerFx` 措辞 / `glow` 入 `rememberUpdatedState`；
  C 条带风险真机取证不改代码。
- **用户追加**：抽屉左缘手势热修（`drawerDragStartsAt` 按下点 + `awaitEachGesture` 循环 +
  `systemGestureExclusion` 左缘带 + `EDGE_SWIPE_WIDTH` 64dp）；W129 顶栏横向汇聚
  （`revealConvergeX`/`revealConvergeWidth`/`DRAWER_REVEAL_MERGE_WIDTH_DP=56dp`；`RevealTopBarRow` 自定义 Layout）。
- **判据 +9**：`AppNavigationTest` +1（改 2）、`OverlayBlurMathTest` +1、`GlassGlowTest` +2、
  `CapExpandRowStructureTest` +1、`CapPresetsClampTest` +1（新文件）、`LiquidDrawerShellTest` +2、
  `DrawerRevealTest` +2、`GlassSplitStructureTest` 单用例同步（±0）；删 `SettingsContractTest` 旧四档 1。
  `@Test` 1287 → **1296**。
- **行数**：相对 BASE 新增 +267 / 删除 −125 / 净增 +142；终态 **46965/49999（余 3034）**、
  app 1598/1600、feature-chat 3516/3520、core-design 9692/12600、core-design-liquid 4377/4400、
  core-overlay 784/900、feature-settings 3325/3500。
- **真机行使**：7 张裁切/马赛克脱敏截图（端点弹窗收起/展开、对话气泡、抽屉汇聚中段 ×2、抽屉全开、
  有内容对话+抽屉中段条带取证；端点列表行与顶栏胶囊端点副标题马赛克）。

## ③ 已裁决常量与判据谱系

- 硬顶：**49999**（第四次扩容延续）；不结转、触顶只拆不拓。
- pop 方向：同 topIndex 固定 −1；跨组沿用 `slideDirection`。
- 覆盖闸：`foregroundRepaintEnabled(hasDrawerReveal, reveal, cover) = has && reveal > 0f && cover >= 1f`。
- 柔光档位：`GlassGlowTier` 八档（CARD/BUBBLE 由 `GlassCard`/`GlassBubble` 显式消费）；
  `glassShadow(spec, ..., tier=)` → `glowTierFor`（显式优先、否则按 `shadowElevation` 映射）；
  `rememberGlassShadowState` 的 `glow`/`glowTier` 入 `rememberUpdatedState`。
- 档位钳制：`CAP_PRESETS` 六档（32K/128K/192K/256K/512K/1M）落 `MIN..MAX_MAX_CONTEXT_TOKENS` 且不被 `coerceIn` 钳制。
- 展开态：`for (endpoint in endpoints) if (!capExpanded)` 收起端点行；「模型配置」常显。
- 手势：`drawerDragStartsAt(downX, edgePx, isOpen)`（按下点）；`EDGE_SWIPE_WIDTH = 64.dp`；
  左缘带 `systemGestureExclusion`。
- 汇聚：`revealConvergeX` / `revealConvergeWidth`；目标宽 56dp；`RevealTopBarRow` 的 layout 阶段现读 provider（全局 p）。
- 判据谱系：`AppNavigationTest`｜`OverlayBlurMathTest`｜`GlassGlowTest`｜`CapPresetsClampTest`｜
  `CapExpandRowStructureTest`｜`GlassSplitStructureTest`｜`LiquidDrawerShellTest`｜`DrawerRevealTest`｜`SettingsContractTest`｜
  `SettingsRepositoryPersistenceTest`；`@Test` 1287 → **1296**（+9）。

## ④ 证据与制品

| 件 | 内容 |
|---|---|
| `g1_archguard_w133.txt` | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；**46965/49999（余 3034）**；app 1598/1600、feature-chat 3516/3520、core-design 9692/12600、core-overlay 784/900 |
| `g3_fulltest_w133.txt` | **1296/0/0/0**（EXPECTED_TESTS '1296' 同笔；+9） |
| `g6_selftest_w133.txt` | **52/52 PASS**（独占；HEAD=BASE 仓根直跑） |
| `g4_build_w133.txt` | BUILD SUCCESSFUL；APK **72072568** B；`aa4463e10ee9735208338f02443ad0bd259bc1f453b05f3f29601df11dac7e29`；装机逐字节一致 |
| `g5_device_w133.txt` | 7 张裁切/马赛克脱敏截图 + 行使清单 + 手势热修真机判据 + journal 尾 6 行 + 未捕到如实 |
| `g2_w55_w133.txt` / `g7_secretgate_w133.txt` | 14 锚点 / 22 认领 / 11 哨兵（持平）；三路 0（scanned=2325） |
| `g9_funcshare_w133.txt` | 新增行分类 **129/267 = 48.3%** ⚠️（<70%，逐波如实登记） |
| `g10_python_tests_w133.txt` | **203** 条 |
| `verify_manifests_w133_final.txt` | manifests=76 rows=1017 rc=0（终态见收尾批绿纸） |
| `shot_w133_*.png` ×7 | 脱敏截图（无本机路径/凭据/账号字段/设备型号/端点标识；端点列表行与顶栏胶囊端点副标题马赛克） |
| `MANIFEST_w133.txt` | 逐件 sha256（文本 LF 归一 / 二进制原始字节） |

## ⑤ 外审与用户意见回执

- 三份外审报告逐条回源码核实：A（R1 P1-1）✅ 修；B（R2 P2-1）✅ 修；C（R2 P2-2）⚠️ 真机取证未复现；
  D（R1 P2-1 / R2 P2-3）✅ 修；E（R1 P2-2）✅ 修；F（R1 P2-3 / P2-V1）✅ 修；G（P3）✅ 修；
  H（R3 观察）登记不改代码；两处反证（`GlassTriggerFx` 组合期重组不成立；`LiquidGlassSurface` 实测 10 处）。
- 用户字面「左滑拖动抽屉进入失效问题，只有返回时才能够拖动」+「触发段太过靠近系统手势了所以导致打架」：
  根因（`onDragStart.start` 是后-slop 位置 + 系统返回手势区重叠）与修复（按下点 + `systemGestureExclusion` + 64dp）真机复现/复验 ✅。
- 用户字面「W129 其实是需要将顶栏横向的往中间靠拢至完全融合为一个居中小胶囊」：`RevealTopBarRow` 汇聚 +
  56dp 小胶囊 + 真机中段帧 ✅。
- 如实未行使：A 同组 pop 转场中段帧；收敛 p→1 中心小胶囊帧（被抽屉覆盖）；B/E 为 JVM 判据；
  对话框遮罩/深色主题未复测；A 线逐档 halo 调参；未回灌整段 logcat。
- `SandboxFilesScreen` 同型违规按用户裁决「后面再修」（不修不销账）；ⓓ/ⓒ 维持；累计 ≥70% 口径 /
  隐私历史重写 / 销账三件套 / A–E 核销待字面。
