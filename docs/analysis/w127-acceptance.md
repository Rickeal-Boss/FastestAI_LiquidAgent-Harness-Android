# W127 验收物 — UI 大改波（A/B/C/D 四线合并批）

## 一、功能验收（合并四线）

| 项 | 判据 | 结论 |
|---|---|---|
| A 线 · W2U-2 拆分 + 弹簧基建 + ⑥⑧ | `LiquidBottomTabs` 1012 → 壳 + Geometry + DragHost + Layers 四文件（G10 例外/G11 摘除，selftest 控件改写）；`SpringSize` 三档 + `SizeBudgetHysteresis`；`PANEL_OFFSET_MAX_DP=12`；`RIM_SOFTEN_RADIUS=8dp/ALPHA=0.5f` | ✅ JVM `SpringSizeTest` 8 条；arch-guard G10/G11 复测通过；⚠️ `SizeBudgetHysteresis` 生产挂接未做（core-design-liquid 封死，如实） |
| B 线 · ④ 页签坞收口 | `LiquidTabDockState` 三态机（`dockPhase` 纯函数 + `derivedStateOf`）；`TabDockHost` 单按钮 ↔ 双轴 blob 展开；`twoStageBack` 外提；`dockLeadingInset` 输入栏让位 | ✅ `LiquidTabDockStateTest` 9 条 + 真机全链（展开/不自动收/两次点击切页/点外收/返回键先收坞/输入栏联动） |
| C 线 · 玻璃视觉修正 | GlassTopBar 三段独立（8dp）+ ChatTopBar 去 pressOnly；LiquidPopup 4 缺口（EmptyBackdrop/focusable/pivot/SCALE_FLOOR）+ 溢出菜单接入；LiquidDialog actions 外置 8dp + 错峰淡入；ConversationDrawer 三段 + 新建胶囊 | ✅ 判据 9 条（LiquidPopupTest 6 + GlassSplitStructureTest 2 + PressOnlyZeroHitTest 1）；真机：顶栏/溢出菜单/弹窗/抽屉/设置页居中；⚠️ 溢出菜单首帧 blob 逐帧未高速录屏 |
| D 线 · 3D 透视转场 | `TiltSpec`（22° / 300ms / 8×density / TransformOrigin(0.5,0.25) + reduceMotion 归零）挂 CHAT/Diagnostics 两页；子图页属跨模块尾项 | ✅ `TiltTransitionTest` 7 条（7/7 必红变异实测）+ 真机页面切换正常；⚠️ rotationX 中间帧未捕到（如实） |
| 四线合并 | 四个分支并入 `main`，仅 `build.yml` 冲突按增量求和解 | ✅ 1206 测试全绿；真机装 `fee33d25…f2a2` 逐字节一致 |

## 二、常驻八件表（权威面 = 派单卡 §〇 = 本表 = 交接 §五 = 台账 W127 段）

| # | 事项 | 终态 |
|---|---|---|
| 1 | 行数 46000 冻结 | **45934/46000（余 66）**；`app` 1552/1600、`core-design` 8805/12600、`core-overlay` 705/900、`feature-chat` 3503/3520；合并峰值 46619 ⇒ KDoc 压缩净回落（净增 +372） |
| 2 | tip run 递归死结 | W126 `b8ded6e` 双 run + `e361916` Secret 单 run 本波首笔补登；本波 tip 由下一波首笔补 |
| 3 | 销账三件套 | 维持挂账、零销账 |
| 4 | 隐私历史重写 | 不动、不 force-push；截图脱敏入仓 |
| 5 | 分支隔离新语义（A5） | 未动 |
| 6 | g6 纸 head↔树绑定 | ⑩ attestation + 仓外真值源延续；收尾批对账 |
| 7 | 方向 2 剩余口径 | 本波新增行分类 **1504/2001 = 75.2%** ✅；累计 ⚠️（待字面） |
| 8 | UI 大改放行门禁 | ⛔（A–E 未核销）——**用户显式越过**（路径 B 续用） |

## 三、数字面（全部证据件实取）

| 闸 | 实测 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；**45934/46000** | `g1` |
| fulltest | **1206/0/0/0**（+34：A +8 / B +9 / C +9 / D +8） | `g3` |
| selftest | **52/52 PASS**（独占） | `g6` |
| 编译/装机 | BUILD SUCCESSFUL；APK **71129804** B；`fee33d25…f2a2`；装机逐字节一致 | `g4` |
| w55 / w46 | 22 认领持平；三路 0（scanned=2165） | `g2` / `g7` |
| verify | manifests=69 rows=899 rc=0（W127 MANIFEST 入链） | `verify` |
| Python | **203** | `g10` |
| 功能占比 | 新增行 **1504/2001 = 75.2%** ✅ | `g9` |

## 四、真机行使（7 张脱敏截图）

- 顶栏三段独立（`shot_w127_topbar`）；溢出菜单弹出（`shot_w127_overflow`）；页签坞展开（`shot_w127_dock_expanded`）；抽屉三段（`shot_w127_drawer`）；切换端点弹窗 actions 外置（`shot_w127_dialog_actions`）；设置页标题居中（`shot_w127_settings`）；页签坞点外收起（`shot_w127_dock_outside_closed`）。
- 未捕到 / 未行使（如实）：溢出菜单首帧 blob 逐帧与 0.27s 时长；3D rotationX 中间帧；流式中「压缩上下文」置灰；≥6dp 像素梯度逐像素测量。
