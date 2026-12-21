# W128 证据索引 — UI 大改波修复波（外审回馈 + 用户三项界面回馈）

> 唯一外审入口。五段形态（① 基线 ② 增量 ③ 已裁决常量与判据谱系 ④ 证据与制品 ⑤ 外审/用户意见回执）。

base = eb3dfde9aad4117c32d7943c9b8a7c3c311011c1
code_tree = 7f8c6d284f78936eb26bf562c22da7a7f2cb806a
final_evidence_tree = pending
prev_final_evidence_tree = eb3dfde9aad4117c32d7943c9b8a7c3c311011c1

## ① 基线

- BASE（上一批真 tip）= `eb3dfde`（W127 收尾批 tip）。
- 契约㉒ 首笔补登（公开 API 实取 completed/success/push）：W127 收尾批 `eb3dfde` 双 run
  `49550540352`（Build，五 job 全 success）/ `49550540259`（Secret scan，success），`created` 2026-12-15T13:25:08Z，入 w105 §五。
- **承接链（⑯-c）**：本波 `prev_final_evidence_tree` = BASE = `eb3dfde`。
- 三术语：BASE / 代码树（主批 commit，收尾批回填）/ 最终证据树（收尾批 commit，由下一波承接）。

## ② 增量

- **功能修复（外审回馈）**：
  - P1-1 端点切换刷新：`ModelEndpointSheet` 写盘后回调 `onEndpointChanged` → `ChatRoute` 调 `viewModel.refreshEndpoint()`（顶栏 / 输入栏徽标 / contextLimit 同刷）。
  - P2-1 窗口档位守卫：二段上下文档位切换同走 `evaluateSwitch` + `decideSwitch`（BLOCKED 原因上屏 / CONFIRM `EndpointConfirmDialog` 二次确认；无活跃端点直接写）。
  - P2-2 抽屉宽度：`LiquidDrawerShell` 回填 `DRAWER_WIDTH` px（不再接全屏根宽）；`LiquidDrawerState.onWidthChanged` 已初始化按宽比例重锚。
- **视觉修复（外审回馈）**：`LiquidPopupProgress.placementOffsetTopEnd` 屏内 16dp clamp + 实底 0.96 + scrim 0.28；`LiquidDialog` 遮罩 `maxOf(overlayOpacity, 0.9f)`；`ChatInputBar` skill 面板 256dp + 实底 0.96 + `dockLeadingInset` 对齐；`ConversationDrawer` 段缝实底 0.5 + scrim 0.32→0.24；`AppScaffold` 底缘 `tintAlpha` 保底 0.16 + `veilHeight` 覆盖坞带；`GlassColorScheme` 遮罩文字对比度提升；`GlassTopBar` 左右 12→8dp；`ChatTopBar` 溢出锚点 `boundsInWindow`；空态/端点/设置副标题文案。
- **用户三项界面回馈（本波追加）**：
  1. 设置页顶栏去 Liquid：`GlassTopBar` 增 `titleGlass` / `collapseProgress`，设置页 `SettingsHeader` 无玻璃大标题（标题居中 + 副标题）+ 顶部 `ProgressiveVeil` 微模糊（录滚动内容视口；面积守卫 ≤4,000,000 px）；滚动 72dp 标题由居中平移左对齐、副标题淡出。
  2. Tab 三档预设通透率：`LiquidTabLayers` 面板/回显/胶囊三层 `blur = 8dp×blurK`、`lens = 24dp×refractionK`（胶囊 10/14dp×refractionK）、`onDrawSurface` 底色 alpha = `thick.backgroundAlpha × alphaK`（再叠预设 `alphaK` ⇒ 通透 0.23 / 均衡 0.36 / 浓郁 0.56）。
  3. 垂直拉伸恢复：`GlassPressLayer` 拉伸项 tanh 饱和（上限 ≈ maxScale/控件高 ≈ 8%）；`InteractiveHighlight` `PressSpring` 0.5/300→0.65/480、`OffsetSettleSpring` 0.5/300→0.72/540。
- **判据补强**：`GlassMaterialPresetTest` 4 条（三预设单调性 / `of()` 乘算与 coerce 区间 / BALANCED 恒等 / `fromStorage` 回落）；`LiquidPopupTest` +2（`contentAlphaEndpointsHaveZeroSlope`、`placementOffsetTopEndClampsLeftEdgeIntoMargin`）；`TiltTransitionTest`/`LiquidDrawerShellTest` 对齐实现。
- **行数收敛**：相对 BASE 净增 +10（+390 / −380）；终态 **45944/46000（余 56）**、app 1560/1600、core-design 8825/12600、core-design-liquid 4343/4400、core-overlay 715/900、feature-chat 3494/3520、feature-settings 3338/3500；`SettingsScreen` 抽出 `SettingsHeader` 后 120 行、`GlassTopBar` 120 行。
- **真机行使**：6 张裁切脱敏截图：设置页初始无玻璃大标题、滚动折叠左对齐、通透/浓郁两档坞展开（meanRGB 差均值 3.58）、拖动中 148×146→161×170、松手恢复 148×146。

## ③ 已裁决常量与判据谱系

- `GlassMaterialPreset`（W126）：`TRANSLUCENT(blurK 0.7/refractionK 1.25/alphaK 0.8/borderK 0.9)`、`BALANCED(1/1/1/1)`、`RICH(1.35/0.85/1.25/1.1)`；`LiquidTabLayers` 三档乘算 + Tab 底色 α 双乘 `alphaK`。
- 设置页折叠：`collapsePx = 72dp`；顶部 `headerHeight = topBarHeight + 12dp`；`veilMaxArea = 4_000_000 px`。
- 拉伸：`GlassPressLayer` tanh 饱和；`PressSpring(0.65f, 480f)`、`OffsetSettleSpring(0.72f, 540f)`；`LiquidDrawerState.scrimAlpha = 0.24`。
- 溢出菜单 clamp：`LiquidPopupProgress.SCREEN_MARGIN = 16dp`；菜单实底 0.96；`LiquidDialog` 遮罩保底 0.9。
- 判据谱系：`GlassMaterialPresetTest` 4｜`LiquidPopupTest` +2｜`LiquidDrawerShellTest`（scrim 0.24 + 宽度重锚）｜`TiltTransitionTest`（相机倍率名对齐）；`@Test` 1206 → **1212**（+6）。

## ④ 证据与制品

| 件 | 内容 |
|---|---|
| `g1_archguard_w128.txt` | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；**45944/46000（余 56）**；app 1560/1600；core-design 8825/12600；core-design-liquid 4343/4400；core-overlay 715/900；feature-chat 3494/3520；feature-settings 3338/3500 |
| `g3_fulltest_w128.txt` | **1212/0/0/0**（EXPECTED_TESTS '1212' 同笔；+6） |
| `g6_selftest_w128.txt` | **52/52 PASS**（独占；BASE 克隆 + 工作树内容；纸 head = BASE = index base） |
| `g4_build_w128.txt` | BUILD SUCCESSFUL；APK **71998088** B；`2f92049e188849bed5efc9c1fb2bc12e1854bf76b642e14d3a91c11ba78ec862`；装机 sha256 逐字节一致 |
| `g5_device_w128.txt` | 6 张裁切脱敏截图 + journal 尾 6 行 + 行使清单 + 未捕到如实 |
| `g2_w55_w128.txt` / `g7_secretgate_w128.txt` | 22 认领持平；三路 0（scanned=2183） |
| `g9_funcshare_w128.txt` | 新增行分类 **298/390 = 76.4%** ✅ |
| `g10_python_tests_w128.txt` | **203** 条（Ran 203 tests；持平） |
| `verify_manifests_w128.txt` | manifests=70 rows=916 rc=0；backslash 持平 |
| `shot_w128_*.png` ×6 | 脱敏截图（设置页初始/折叠、通透/浓郁坞、拖动中/恢复；无本机路径/凭据/账号字段/设备型号/端点标识） |
| `MANIFEST_w128.txt` | 逐件 sha256（文本 LF 归一 / 二进制原始字节） |

## ⑤ 外审与用户意见回执

- 外审 8 份报告回馈：功能面 P1-1 / P2-1 / P2-2 全部落地（见 §二）；视觉面溢出菜单定位/裁切/透字、弹窗实底、skill 面板、抽屉 scrim/缝、底缘 veil、对比度、文案均已处理；判据 6 条补强。
- 用户三项界面回馈：设置页去 Liquid 大标题 + 顶微模糊 + 居中→滚动左对齐 ✅；Tab 三档预设通透率（blur/lens/alpha 全族生效，真机两档 meanRGB 差 3.58）✅；垂直拉伸恢复（tanh 饱和 + 弹簧加快，真机 161×170 → 148×146）✅。
- 如实未行使：弹簧恢复逐帧曲线未高速录屏；顶微模糊强度未做 ≥6dp 像素梯度测量；流式中压缩项置灰与对话生成未跑；累计 ≥70% 口径 / 隐私历史重写 / 销账三件套待字面。
