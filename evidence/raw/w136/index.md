# W136 证据索引 — 五份外审核实修复波 + 探路件待裁项落地（照片态护读 / 状态机 / O1 收口）

> 唯一外审入口。五段形态（① 基线 ② 增量 ③ 已裁决常量与判据谱系 ④ 证据与制品 ⑤ 外审/用户意见回执）。

base = d22828f9cc31d0b4693e3c89def81dfef23046be
code_tree = 9eb5ce342b752fe7062ff6a2f0072a6f63f5fa0d
final_evidence_tree = pending
prev_final_evidence_tree = d22828f9cc31d0b4693e3c89def81dfef23046be

## ① 基线

- BASE（上一批真 tip）= `d22828f`（W135 收尾批 / 最终证据树）。
- 契约㉒ 首笔补登（公开 API 实取 completed/success/push）：W135 收尾批 `d22828f` 双 run
  `50322363697`（Build，五 job 全 success）/ `50322364095`（Secret scan，success），
  `created` 2026-12-18T15:05:07Z / 15:05:06Z，入 w105 §五。
- **CI 实况**：主批 `dc64246` Build 红（Verify evidence manifests —— paper-timeline FAULT：g7 纸头 at 早于纸内 ts，修复批订正重跑；Secret scan `50375707904` success）；逐批登记见 w105 §五。
- **承接链**：本波 `prev_final_evidence_tree` = BASE = `d22828f`。
- 三术语：BASE / 代码树（主批 commit，收尾批回填）/ 最终证据树（收尾批 commit，由下一波承接）。

## ② 增量

- **五份外审核实修复**（R1 Android 线两波审查 / R2 功能与图片视觉 / R3 功能改造与入仓图片视觉 / R4 深度审查 / R5 图片 UI 复核）：
  - 照片壁纸护读三层：`GlassWallpaper` 照片态主题感知 scrim（浅 0.50/0.36、深 0.62/0.55，wallpaperSolid 单源）+
    `WallpaperFade` 照片态 plateau 0.72（恢复 W131 P1/P2 防叠印/防压字）+ `GlassEmptyState` 实底护读带（浅 0.78 / 深 0.88）；
    真机空态标题 **8.21:1**（W135 同位置 1.72~2.81）、标题残字占比 0.9015 → **0.0095**、深色 8.64~12.26:1。
  - 壁纸状态机「读取中」：`LocalWallpaperDecoding` + `HarnessApp` 解码窗口置位 + `WallpaperRows` 四态纯函数
    `wallpaperSubtitleRes`（默认/读取中/已应用/失败）+ `settings_wallpaper_reading`。
  - O1 frozen 接线回退：零收益（静止 3s 0 帧）+ 静止期冻旧帧（recorded 只在尺寸变化失效）+ KDoc 语义相反；
    `ProgressiveVeil.frozen` 参数保留、KDoc 订正；负控钉防无内容代际方案接回。
  - 状态栏判据点集分色：白图标断言 0.51 起（isOpen 在 p>0.5 才切浅色，p=0.5 该帧深图标 3.94:1）；
    过渡带订正 **3.94~4.47**（旧登记 4.2~4.47 低估）。
  - P3：fail-soft 源码形态钉（truncated / catch→null / 取消透传，m19/m20）；`FALLBACK_MAX_EDGE_PX` 死常量删除；
    `revealConvergeProgress` 守卫 0.01→0.05 与窗口钳制同源 + 极窄窗口判据；「已应用」副标题状态语义判据（m21）。
- **证伪**：R1「DrawerReveal KDoc [ergeW] 笔误」全仓 grep 零命中，未复现不处理。
- **判据 +10**：`WallpaperScrimContrastTest` +6（新：WCAG 模型 / alpha 钉值 / 源码形态钉 / WallpaperFade plateau 钉）、
  `WallpaperDecoderTest` +1（fail-soft 形态钉）、`WallpaperWiringTest` +2（状态机行为判据 + frozen 负控；原 3 条改造）、
  `DrawerRevealTest` +1（极窄窗口钳制）；`LiquidDrawerShellTest` 扩断言（±0 @Test）。`@Test` 1318 → **1328**。
- **行数**：相对 BASE 新增 +106 / 删除 −34 / 净 +72；终态 **47538/49999（余 2461）**、
  app 1598/1600、feature-chat 3516/3520、core-design 10003/12600、core-design-liquid 4377/4400、core-overlay 883/900、
  feature-settings 3452/3500、core-data 3717/4500。
- **真机行使**：8 张马赛克脱敏截图 + 像素量化（空态 8.21 / 副标题 6.95 / 顶栏 7.32 / 壁纸行 15.58 / 深色 8.64~12.26:1）+
  深色主题全链补验 + deviceLogTail 34 行脱敏（见 g5）。

## ③ 已裁决常量与判据谱系

- 硬顶：**49999**（第四次扩容延续）；不结转、触顶只拆不拓（app 以 KDoc 压缩腾行，未调上限）。
- 照片护读：`wallpaperScrimEdgeAlpha(isDark)`（浅 0.50 / 深 0.62）、`wallpaperScrimCenterAlpha(isDark)`（浅 0.36 / 深 0.55）、
  `WALLPAPER_FADE_PHOTO_ALPHA=0.72`（feature-settings internal）、GlassEmptyState plate（浅 0.78 / 深 0.88）。
- 壁纸状态机：`LocalWallpaperDecoding`、`wallpaperSubtitleRes(hasWallpaper, decoding, applied)` 四态、`settings_wallpaper_reading`。
- 状态栏：`DRAWER_STATUS_BAR_SCRIM_ALPHA=0.5f`、`DRAWER_STATUS_BAR_SCRIM_RAMP_END_P=0.5f`（判据点集 0.51 起白图标 /
  ≤0.48 深图标 / p=0.5 边界帧 3.94 显式断言）。
- 汇聚：`revealConvergeProgress` 除法守卫 0.05（与 `revealConvergeWindowP` 钳制同源）；`DRAWER_REVEAL_CONVERGE_WINDOW_P=0.5067` 不变。
- 解码：`WallpaperDecoder.MAX_SOURCE_BYTES=32MB`（`FALLBACK_MAX_EDGE_PX` 已删）；fail-soft 形态钉。
- O1：`frozen` 参数保留未接线（回退；负控钉在 `WallpaperWiringTest`）。
- 判据谱系：`WallpaperScrimContrastTest`｜`WallpaperDecoderTest`｜`WallpaperWiringTest`｜`DrawerRevealTest`｜
  `LiquidDrawerShellTest`；`@Test` 1318 → **1328**（+10）。

## ④ 证据与制品

| 件 | 内容 |
|---|---|
| `g1_archguard_w136.txt` | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；47538/49999（余 2461） |
| `g2_w55_w136.txt` | w55 14 锚点 / 22 认领 / 11 哨兵（持平） |
| `g3_fulltest_w136.txt` | fulltest 1328/0/0/0 |
| `g4_build_w136.txt` | BUILD SUCCESSFUL；APK 71220796 B；装机逐字节一致 |
| `g5_device_w136.txt` | 真机行使十项判定 + 8 张截图清单 + deviceLogTail（脱敏）+ 未行使如实 |
| `g6_selftest_w136.txt` | selftest 52/52 PASS（独占；HEAD=BASE 仓根直跑） |
| `g7_secretgate_w136.txt` | w46 三路 0（scanned=2381） |
| `g9_funcshare_w136.txt` | 功能占比 52/106 = 49.1% ⚠️ |
| `g10_python_tests_w136.txt` | Python **203** 条 |
| `shot_w136_*.png` | 8 张真机截图（马赛克脱敏） |
| `numbers.json` | 8 指标 × 5 载体 = 40 targets |
| `MANIFEST_w136.txt` | 本波证据清单（终态随收尾批） |
| `verify_manifests_w136_final.txt` | 终态 verify 输出：manifests=79 rows=1076 rc=0（收尾批替换 code_tree 回填版） |

## ⑤ 外审/用户意见回执

- 五份外审（R1–R5）：逐条核实处置见 `docs/w136-dispatch.md` §1.1 主裁决表；照片护读 / 状态机 / O1 / 状态栏点集四类 P2
  全部成立并修复；P3 成立项落地（fail-soft 钉 / 死常量 / 窗口口径 / 状态语义）；`[ergeW]` 笔误证伪未复现；
  持久授权降级 / EXIF / 旧授权不释放立 ⓒ×3；V9 族 + 变异自证门禁 ⓓ 呈字面。
- 用户字面「执行分支探路的内容」：W136 探路件剩余 ⓓ 项处置（app 腾行=压 KDoc 执行 / 照片态 WallpaperFade=升格 P2 /
  壁纸行与提示形态=维持 / O2/O3=呈字面）。
- ⓓ 待字面：V6 染色滑条域三选一（第四波催办）｜N3 抽屉色温（第六波）｜N5 末卡渐隐带｜V4 胶囊截断｜V7 开关玻璃底｜
  设置页 O2/O3 深改｜V9 族照片态对比自适应｜变异自证门禁；ⓒ：W136-ⓒ-1/2/3｜output/C.md、D.md 移出 + w132c 并入
  （证据治理专项）｜OverlayDialogCaptureTest 扫描器；`SandboxFilesScreen` 同型违规按用户裁决「后面再修」。
