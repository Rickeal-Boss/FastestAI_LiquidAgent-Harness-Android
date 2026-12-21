# W135 证据索引 — 四份外审核实修复波 + 设置页自定义壁纸/负载优化探路件落地

> 唯一外审入口。五段形态（① 基线 ② 增量 ③ 已裁决常量与判据谱系 ④ 证据与制品 ⑤ 外审/用户意见回执）。

base = 502e8d88c6967b5d76dc99c4f19c90936b5992fe
code_tree = 66cbe42f3a6b35015d9217069e101392505e912f
final_evidence_tree = pending
prev_final_evidence_tree = 502e8d88c6967b5d76dc99c4f19c90936b5992fe

## ① 基线

- BASE（上一批真 tip）= `502e8d8`（W134 收尾批 / 最终证据树）。
- 契约㉒ 首笔补登（公开 API 实取 completed/success/push）：W134 收尾批 `502e8d8` 双 run
  `50283442295`（Build，五 job 全 success）/ `50283442260`（Secret scan，success），
  `created` 2026-12-18T11:13:12Z，入 w105 §五。
- **CI 实况**：主批 `7300ddd` Build 红（verify_spec_truth asset 404，如实登记 w105 §五）；修复批 `66cbe42` Build 绿（run `50321128523`，五 job 全 success）＝**唯一绿 Build 代码提交**；收尾批回填 `code_tree = 66cbe42` 并替换 spec-w135 资产（code_tree 回填版）。逐批登记见 w105 §五。
- **承接链**：本波 `prev_final_evidence_tree` = BASE = `502e8d8`。
- 三术语：BASE / 代码树（主批 commit，收尾批回填）/ 最终证据树（收尾批 commit，由下一波承接）。

## ② 增量

- **四份外审核实修复**（W134 报告 R1 深度审查 / R2 功能与图片视觉 / R3 功能改造与入仓图片视觉 / R4 图片 UI 复核）：
  - 状态栏中段对比度：`drawerStatusBarScrimAlpha(p)=0.5×(p/0.5)^4`（`DRAWER_STATUS_BAR_SCRIM_RAMP_END_P=0.5`
    与 isOpen 图标切换点对齐）——p≈0.63 白图标压半暗壁纸 2.86:1 → 真机 **5.74:1**；判据覆盖 0.5/0.63/0.7/0.85/1 与暗图标期 p≤0.48。
  - 条带渐隐同源：`repaintTopBarBand` 消费 `bandFadeAlpha`（三色阶）+ `bandFadeStops`（色标），不再内联第二套；
    `TOP_BAR_BAND_FADE_DP` internal；源码形态钉（saveLayer / DstIn / 调用点）。
  - 汇聚可见窗按胶囊左缘推导：`revealConvergeWindowP(screen, drawer, merge)=(screen−merge)/2/drawer`（参考 1080/900/168
    ⇒ 0.5067），经 `LocalDrawerRevealConvergeWindow` 由抽屉壳下发；真机 p≈0.507 整枚 56dp 胶囊完整可见。
  - 判据接线钉：`progress = p` / `windowP = windowP` / `convergeFade = true` 计数 2 / `StatusBarScrimOverlay` 调用 /
    排除区链式形态 `.height(GESTURE_EXCLUSION_HEIGHT) .width(EDGE_SWIPE_WIDTH) .systemGestureExclusion()` /
    标题淡出纯函数 `drawerRevealContentAlpha`；可见窗常量独立规格锚。
- **探路件落地（W136 探路件：设置页自定义壁纸 + 负载优化）**：
  - 自定义壁纸四段接线：`SettingsRepository.wallpaperUri`（空串删键）+ `WallpaperDecoder`（BoundedRead 32MB +
    inJustDecodeBounds + 2 幂降采样按屏最长边）+ `HarnessApp` 根组合 provide + `AppScaffold` 兜底透传 +
    `WallpaperRows`（SAF OpenDocument + takePersistableUriPermission + 恢复默认）+ `SettingsRoute`/`SettingsViewModel`。
  - 负载 O1：`frozen = !scrollState.isScrollInProgress` → `ProgressiveVeil(frozen=)`；真机 gfxinfo 原件入仓
    （`g11` 设置页滚动 50th 77ms / Janky 84.47%；`g12` 抽屉慢拖 20ms / 8.74%）。
- **判据 +12**：`OverlayBlurMathTest` +2（bandFadeStops / 生产接线形态钉）、`DrawerRevealTest` +3（胶囊左缘推导多屏宽 /
  标题淡出纯函数 / 接线钉）、`LiquidDrawerShellTest` +1（状态栏中段对比度 + 旧曲线负控）、`WallpaperDecoderTest` +2、
  `SettingsRepositoryPersistenceTest` +1（wallpaper uri 往返 + 删键）、`WallpaperWiringTest` +3（根组合 provide / 兜底透传 /
  设置页接线 + frozen）；`GlassSplitStructureTest`、`LiquidDrawerShellTest` 既有用例扩断言（±0 @Test）。`@Test` 1306 → **1318**。
- **行数**：相对 BASE 新增 +359 / 删除 −130 / 净 +229；终态 **47476/49999（余 2523）**、
  app 1598/1600、feature-chat 3516/3520、core-design 9925/12600、core-design-liquid 4377/4400、core-overlay 882/900、
  feature-settings 3426/3500、core-data 3719/4500。
- **真机行使**：8 张裁切/马赛克脱敏截图（壁纸默认/应用/恢复/重启持久 4 张 + 抽屉 p=0.25/0.40/0.507/0.63 4 张）+
  像素/对比度/gfxinfo 量化（见 g5 / g11 / g12）。

## ③ 已裁决常量与判据谱系

- 硬顶：**49999**（第四次扩容延续）；不结转、触顶只拆不拓（本波 app 以 KDoc 压缩腾行，未调上限）。
- 状态栏：`DRAWER_STATUS_BAR_SCRIM_ALPHA=0.5f`、`DRAWER_STATUS_BAR_SCRIM_RAMP_END_P=0.5f`、`drawerStatusBarScrimAlpha(p)`（四次方爬升）。
- 条带：`TOP_BAR_BAND_FADE_DP=12f`（internal）、`bandFadeAlpha`、`bandFadeStops`、`repaintTopBarBand` 单次 drawContent + saveLayer + DstIn。
- 汇聚：`revealConvergeWindowP`（`DRAWER_REVEAL_CONVERGE_WINDOW_P` = 参考值 0.5067）、`LocalDrawerRevealConvergeWindow`、
  `revealConvergeProgress(reveal, windowP)`、`revealTopBarGeometry(..., windowP)`、`drawerRevealContentAlpha`；
  `DRAWER_REVEAL_CONVERGE_FADE_START=0.6`、`DRAWER_REVEAL_MERGE_WIDTH_DP=56`。
- 手势：`EDGE_SWIPE_WIDTH=64.dp`（internal）、`GESTURE_EXCLUSION_HEIGHT=200.dp`（internal）、`drawerDragDirectionLocked`、`edgeSwipeUsablePx`。
- 壁纸：`KEY_WALLPAPER_URI`（空串删键）、`WallpaperDecoder.MAX_SOURCE_BYTES=32MB` / `FALLBACK_MAX_EDGE_PX=2560`、
  `ProgressiveVeil(frozen)` 接线。
- 判据谱系：`OverlayBlurMathTest`｜`DrawerRevealTest`｜`GlassSplitStructureTest`｜`LiquidDrawerShellTest`｜
  `WallpaperDecoderTest`｜`SettingsRepositoryPersistenceTest`｜`WallpaperWiringTest`；`@Test` 1306 → **1318**（+12）。

## ④ 证据与制品

| 件 | 内容 |
|---|---|
| `g1_archguard_w135.txt` | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；47476/49999（余 2523） |
| `g2_w55_w135.txt` | w55 14 锚点 / 22 认领 / 11 哨兵（持平） |
| `g3_fulltest_w135.txt` | fulltest 1318/0/0/0 |
| `g4_build_w135.txt` | BUILD SUCCESSFUL；APK 71958832 B；装机逐字节一致 |
| `g5_device_w135.txt` | 真机行使十项判定 + 8 张截图清单 + 未行使如实 |
| `g6_selftest_w135.txt` | selftest 52/52 PASS（1679s 独占；HEAD=BASE 仓根直跑） |
| `g7_secretgate_w135.txt` | w46 三路 0（scanned=2364） |
| `g9_funcshare_w135.txt` | 功能占比 244/359 = 68.0% ⚠️ |
| `g10_python_tests_w135.txt` | Python **203** 条 |
| `g11_gfxinfo_settings_scroll_w135.txt` | 设置页滚动 gfxinfo 原件（50th 77ms / Janky 84.47%） |
| `g12_gfxinfo_drawer_drag_w135.txt` | 抽屉慢拖 gfxinfo 原件（50th 20ms / Janky 8.74%） |
| `shot_w135_*.png` | 8 张真机截图（裁切/马赛克脱敏） |
| `numbers.json` | 8 指标 × 5 载体 = 40 targets |
| `MANIFEST_w135.txt` | 本波证据清单（终态随收尾批） |
| `verify_manifests_w135_final.txt` | 终态 verify 输出：manifests=78 rows=1057 rc=0（收尾批） |

## ⑤ 外审/用户意见回执

- 四份外审（R1 深度审查 / R2 功能与图片视觉 / R3 功能改造与入仓图片视觉 / R4 图片 UI 复核）：逐条核实处置见
  `docs/w135-dispatch.md` §1.1 主裁决表；状态栏中段 / 条带旁路 / 可见窗 / 接线钉四类 P2 全部成立并修复，
  g9 基数与 gfxinfo 原件两项 P3 本波订正，其余 ⓓ/ⓒ 维持。
- 用户字面「执行分支探路的内容」：探路件 ① 自定义壁纸全量落地并经真机端到端行使；② 负载 O1 落地 + 真机 gfxinfo 数据补齐，
  O2/O3 属观感/架构取舍呈字面（探路件 §五待裁项的本波合理假设见验收物 §五）。
- ⓓ 待字面：V6 染色滑条域三选一（第四波催办）｜N3 抽屉色温（第六波）｜N5 末卡渐隐带｜V4 胶囊截断｜V7 开关玻璃底｜
  设置页 O2/O3 深改；ⓒ：output/C.md、D.md 移出 + w132c 并入（证据治理专项）｜OverlayDialogCaptureTest 扫描器；
  `SandboxFilesScreen` 同型违规按用户裁决「后面再修」。
