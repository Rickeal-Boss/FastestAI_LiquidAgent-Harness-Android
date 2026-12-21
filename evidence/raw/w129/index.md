# W129 证据索引 — 界面回馈波（去端点徽标 / 输入栏贴按钮 / 顶栏胶囊入口 / 设置页去重）

> 唯一外审入口。五段形态（① 基线 ② 增量 ③ 已裁决常量与判据谱系 ④ 证据与制品 ⑤ 外审/用户意见回执）。

base = b4109556955f8409b536b51e4723f3136da27b32
code_tree = 0b07a27a1f078e35b66314c182c5a3b5b1e1b868
final_evidence_tree = pending
prev_final_evidence_tree = b4109556955f8409b536b51e4723f3136da27b32

## ① 基线

- BASE（上一批真 tip）= `b410955`（W128 收尾批 / 最终证据树）。
- 契约㉒ 首笔补登（公开 API 实取 completed/success/push）：W128 收尾批 `b410955` 双 run
  `49586031170`（Build，五 job 全 success）/ `49586030838`（Secret scan，success），入 w105 §五。
- **承接链（⑯-c）**：本波 `prev_final_evidence_tree` = BASE = `b410955`。
- 三术语：BASE / 代码树（主批 commit，收尾批回填）/ 最终证据树（收尾批 commit，由下一波承接）。

## ② 增量

- **用户五项界面回馈**：
  1. 去端点徽标：`ChatInputBar` 删 `EndpointBadge` / `endpointLabel` / `onOpenEndpointPicker` 参数链；`ChatBottomArea`/`ChatInputSlot`/`ChatScreen` 清理；`chat_endpoint_none` 移除。
  2. 输入栏下移贴按钮 + 微缩：`GlassTokens.bottomBarHeight 72→56dp`；`GlassBottomBar` 外圈纵 8→6dp、横 12→16dp；`TabDockButtonBottomMargin=10dp`；`ChatInputSlot` 收起底垫 4dp（=10−6）⇒ 玻璃底缘与 48dp 坞按钮底缘同为导航栏上沿 +10dp，水平净空 2dp。
  3. 展开动画重算：`LiquidTabDockState` 增 `LocalDockProgress` + 纯函数 `dockBottomReservePx`；`AppScaffold` 下发 `dockState.progress`；`ChatInputSlot` 布局阶段现读底垫 4dp→84dp 随坞展开逐帧抬升（不重组）；`TabDockHost` 共用 `TabDockButtonBottomMargin`。
  4. 端点切换入口：`GlassTopBar` 增 `onTitleClick` / `titleClickLabel`（`clickable` 在 `gestureModifier` 前）；`ChatTopBar` 传 `onOpenEndpointPicker`；`ChatScreen` 顶栏接线（原输入栏下角徽标入口移除）。
  5. 设置页去上下文窗口：`SettingsScreen` 删 `ContextCard` / `ContextWindowRows` / `windowLabel` / `onSetContextWindow`；`SettingsRoute` 去接线；feature-settings 4 条上下文文案移除；端点抽屉二段为唯一档位入口（少 6 行玻璃渲染）。
- **判据补强**：`DockInsetTest` 3 条（`collapsedEqualsAlignWithButtonBottom` / `expandedEqualsReservePanelBand` / `progressClampedAndNeverNegative`）；`SettingsContractTest` +1（`settingsScreenHasNoDuplicateContextWindowSection`）；`@Test` 1212 → **1216**（+4）。
- **行数收敛**：相对 BASE 新增 +93 / 删除 −186 / 净增 −93；终态 **45851/46000（余 149）**、app 1550/1600、core-design 8839/12600、core-design-liquid 4343/4400、core-overlay 715/900、feature-chat 3464/3520、feature-settings 3271/3500、core-chat-state 1417/1500；`GlassTopBar` 119 行、`ShellContent` 111 行、`AppScaffold` 文件 341 行。
- **真机行使**：7 张裁切脱敏截图（输入栏贴底无徽标、顶部胶囊、抽屉头部、动画中段、展开终态、设置页顶/滚动态；端点名与当前端点行已马赛克）。

## ③ 已裁决常量与判据谱系

- 输入栏几何：`GlassTokens.bottomBarHeight=56dp`；`GlassBottomBarVerticalMargin=6dp`；`GlassBottomBar` padding(horizontal=16dp, vertical=6dp)；`TabDockButtonBottomMargin=10dp`；收起底垫 `10−6=4dp`；展开底垫 `LocalBottomBarOverlay=84dp`。
- 底垫插值：`dockBottomReservePx(collapsedPx, expandedPx, progress) = (collapsed + (expanded−collapsed) × progress.coerceIn(0,1)).roundToInt().coerceAtLeast(0)`（p 3× 密度：4dp=12px、84dp=252px、中点 132px）。
- 顶栏胶囊：`onTitleClick` 非空时 `Modifier.clickable(interactionSource=null, indication=null, onClickLabel=titleClickLabel, role=Role.Button)` 顺序在 `liquidGlass` 之后、`gestureModifier` 之前。
- 判据谱系：`DockInsetTest` 3｜`SettingsContractTest` +1；`@Test` 1212 → **1216**（+4）。

## ④ 证据与制品

| 件 | 内容 |
|---|---|
| `g1_archguard_w129.txt` | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；**45851/46000（余 149）**；app 1550/1600；core-design 8839/12600；core-design-liquid 4343/4400；core-overlay 715/900；feature-chat 3464/3520；feature-settings 3271/3500；core-chat-state 1417/1500 |
| `g3_fulltest_w129.txt` | **1216/0/0/0**（EXPECTED_TESTS '1216' 同笔；+4） |
| `g6_selftest_w129.txt` | **52/52 PASS**（独占；BASE 克隆 + 工作树内容；纸 head = BASE = index base） |
| `g4_build_w129.txt` | BUILD SUCCESSFUL；APK **72007664** B；`13db30a4c1c7e1dc5e006579072d7d8b07789ee5307a990a38519cb057cdca81`；装机 sha256 逐字节一致 |
| `g5_device_w129.txt` | 7 张裁切脱敏截图 + journal 尾 6 行 + 行使清单 + 未捕到如实 |
| `g2_w55_w129.txt` / `g7_secretgate_w129.txt` | 22 认领持平；三路 0（scanned=2197） |
| `g9_funcshare_w129.txt` | 新增行分类 **67/93 = 72.0%** ✅ |
| `g10_python_tests_w129.txt` | **203** 条（Ran 203 tests；持平） |
| `verify_manifests_w129.txt` | manifests=71 rows=934 rc=0 |
| `shot_w129_*.png` ×7 | 脱敏截图（无本机路径/凭据/账号字段/设备型号/端点标识；端点名/当前端点行马赛克） |
| `MANIFEST_w129.txt` | 逐件 sha256（文本 LF 归一 / 二进制原始字节） |

## ⑤ 外审与用户意见回执

- 用户五项界面回馈：去输入栏下端点显示/文字 ✅；输入栏下移与按钮齐平并微缩（玻璃 72→56dp、底缘同高、净空 2dp）✅；展开动画底垫随进度重算（4dp→84dp，中段/终态截图）✅；端点切换入口改顶部 Liquid 标题胶囊（点开抽屉）✅；设置页上下文窗口整组移除（少 6 行玻璃）✅。
- 如实未行使：顶栏胶囊按压高光/弹簧逐帧未高速录屏；坞展开中段为设备端单帧采样；对话生成与端点切换刷新链路未重跑；累计 ≥70% 口径 / 隐私历史重写 / 销账三件套待字面。
