# W127 证据索引 — UI 大改波（A/B/C/D 四线合并批）

> 唯一外审入口。五段形态（① 基线 ② 增量 ③ 已裁决常量与判据谱系 ④ 证据与制品 ⑤ 外审意见回执）。

base = e361916645bfde081199aa1090fed5cb23d1fef4
code_tree = 3b127d19579014a544dfde54be26ea85cab80f1d
final_evidence_tree = pending
prev_final_evidence_tree = e361916645bfde081199aa1090fed5cb23d1fef4

## ① 基线

- BASE（上一批真 tip）= `e361916`（W126 文档批 tip）。
- 契约㉒ 首笔补登（公开 API 实取 completed/success/push）：W126 收尾批 `b8ded6e` 双 run
  `49454713226`（Build，五 job 全 success）/ `49454713365`（Secret scan，success）；
  W126 文档批 tip `e361916` Secret 单 run `49457722408`（success；纯 docs 既定口径），入 w105 §五。
- **承接链（⑯-c）**：本波 `prev_final_evidence_tree` = BASE = `e361916`。
- 三术语：BASE / 代码树（主批 commit，收尾批回填）/ 最终证据树（收尾批 commit，由下一波承接）。

## ② 增量

- **A 线合并**（`w127-A`）：`LiquidBottomTabs` 1012 行拆为壳 / `LiquidTabGeometry` / `LiquidTabDragHost` /
  `LiquidTabLayers` 四文件（G10 例外/G11 选项摘除，selftest 控件改写）；`SpringSize` 三档 +
  `SizeBudgetHysteresis`（纯函数 + JVM 判据）；⑥ `PANEL_OFFSET_MAX_DP=12`；⑧ `RIM_SOFTEN_RADIUS=8dp/ALPHA=0.5f`。
- **B 线合并**（`w127-B`）：`LiquidTabDockState` 三态机（`dockPhase` + `derivedStateOf`）+ `TabDockHost`
  壳层浮层（同窗口 overlay blob）+ `twoStageBack` 外提至 AppNavigation + `dockLeadingInset` 输入栏让位；
  feature-chat 批0 瘦身 −16。
- **C 线合并**（`w128-C`）：GlassTopBar 三段独立（8dp）+ ChatTopBar 去 pressOnly + `LiquidPopup` 4 缺口
  （EmptyBackdrop / focusable / pivot 修正 / SCALE_FLOOR）+ 溢出菜单接入 + LiquidDialog actions 外置 8dp
  错峰淡入 + ConversationDrawer 三段与新建胶囊 + 结构判据。
- **D 线合并**（`w129-D`）：`TiltTransition`（22° / 300ms / 8×density / (0.5,0.25) + reduceMotion 归零）
  挂 CHAT/Diagnostics；`BranchReturnOpsTest` 读侧 characterization 判据；P1-1/P2-1 生产修复仍挂账。
- **合并解冲突**：仅 `.github/workflows/build.yml` 冲突，`EXPECTED_TESTS` 按四线增量求和 `1206`。
- **行数收敛**：合并峰值 46619/46000（超 619）+ app 1696/1600（超 96）⇒ 仅压缩本波新增/修改文件
  KDoc 与注释（功能代码与结构判据锚点零改动）；终态 45934/46000、app 1552/1600。
- **真机巡检**：7 张脱敏截图 + journal 尾 6 行 + 行使清单（g5）：顶栏三段 / 溢出菜单 / 页签坞 /
  抽屉 / 弹窗 actions 外置 / 设置页居中。
- **未捕到（如实）**：溢出菜单首帧 blob 逐帧与 0.27s 时长、3D rotationX 中间帧（screencap 时序）。

## ③ 已裁决常量与判据谱系

- ⑥ `PANEL_OFFSET_MAX_DP=12`（A 线）；⑧ `RIM_SOFTEN_RADIUS=8.dp / ALPHA=0.5f`（起步值）。
- C 线：按钮拆开段间 8dp；`SCALE_FLOOR=0.18f`；溢出菜单触摸目标 49dp（≥48dp）；Dialog actions 8dp + 50/180ms 错峰。
- D 线：`TILT_MAX_DEG=22f`、`TILT_MS=300`、`CAMERA_MULTIPLIER=8f`、`ORIGIN=(0.5,0.25)`。
- 判据谱系：`SpringSizeTest` 8｜`LiquidTabDockStateTest` 9｜`LiquidPopupTest` +6｜
  `GlassSplitStructureTest` 2｜`PressOnlyZeroHitTest` 1｜`TiltTransitionTest` 7（7/7 必红变异）｜
  `BranchReturnOpsTest` +1。

## ④ 证据与制品

| 件 | 内容 |
|---|---|
| `g1_archguard_w127.txt` | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；**45934/46000（余 66）**；app 1552/1600 |
| `g3_fulltest_w127.txt` | **1206/0/0/0**（EXPECTED_TESTS '1206' 同笔；+34 归因） |
| `g6_selftest_w127.txt` | **52/52 PASS**（独占；BASE 克隆 + 合并树内容） |
| `g4_build_w127.txt` | BUILD SUCCESSFUL；APK **71129804** B；`fee33d25…f2a2`；装机 sha256 逐字节一致 |
| `g5_device_w127.txt` | 7 张脱敏截图 + journal 尾 6 行 + 行使清单 + 未捕到如实 |
| `g2_w55_w127.txt` / `g7_secretgate_w127.txt` | 22 认领持平；三路 0（scanned=2165） |
| `g9_funcshare_w127.txt` | 新增行分类 **1504/2001 = 75.2%** ✅ |
| `g10_python_tests_w127.txt` | **203** 条（持平） |
| `verify_manifests_w127.txt` | manifests=69 rows=899 rc=0；backslash 31 持平 |
| `shot_w127_*.png` ×7 | 脱敏截图（无本机路径/凭据/账号字段/设备型号） |
| `MANIFEST_w127.txt` | 逐件 sha256（文本 LF 归一 / 二进制原始字节）；含 A 线 `evidence/raw/w127-A/` 5 件 |

## ⑤ 外审意见回执

- 本波为并行四线合并批，无新增外审报告；既有挂账口径保持不变（不代裁）。
- 合并后行数处置：仅 KDoc/注释压缩，未改功能与判据锚点（结构判据 `GlassSplitStructureTest` 代码文本未动）。
