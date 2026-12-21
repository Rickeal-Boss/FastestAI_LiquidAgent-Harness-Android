# W129 派单卡 — 界面回馈波（去端点徽标 / 输入栏贴按钮 / 顶栏胶囊入口 / 设置页去重）

> **波次定性**：用户字面「去除对话框下面的端点显示及文字（当前端点名），将对话框下移动至与按钮齐平（注意可能出现重叠，对话框可继续微缩小。然后动画大概率需要重新计算）。端点切换改为顶部 Liquid 胶囊（LiquidHarness……）为入口；把设置页面的上下文窗口整个全部移除（功能重复且能够降低渲染负载）」；沿用老规矩本地编译 + 真机 adb 视觉行使 + 推仓库及 CI 构建。
> **BASE = `b410955`（W128 收尾批 / 最终证据树）**；W128 收尾批双 run（Build `49586031170` / Secret `49586030838`）本波主批首笔补登 w105 §五。
> 终态 **45851/46000（余 149）**；`@Test` 1212 → **1216**（+4），Python 单测 **203** 条；功能占比 **67/93 = 72.0%**。

## 〇、常驻八件表（权威面 = 本表 = 验收物 §二 = 交接 §五 = 台账 W129 段）

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数 46000 冻结（绝对硬顶） | 只拆不拓 | **45851/46000（余 149）**；app 1550/1600、core-design 8839/12600、core-design-liquid 4343/4400、core-overlay 715/900、feature-chat 3464/3520、feature-settings 3271/3500、core-chat-state 1417/1500；相对 BASE 净增 −93（新增 +93 / 删除 −186） |
| 2 | tip run 递归死结 | 契约㉒ 三分支 | W128 收尾批 `b410955` 双 run（Build `49586031170` success / Secret `49586030838` success）本波主批首笔补登；本波收尾批含 evidence ⇒ 主批 tip 双 run 由本波收尾批同波登记 |
| 3 | 销账三件套 | 呈字面、不代裁 | 维持挂账、零销账 |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；截图 7 张裁切脱敏入仓（端点名/当前端点行马赛克） |
| 5 | 分支隔离新语义（A5） | 呈字面、不代裁 | 未动 |
| 6 | g6 纸 head↔树绑定 | ⑩ attestation + 仓外真值源延续 | 主批 g6 head = BASE = `b410955`、commit = pending；收尾批回填主批 sha；收尾批 CI 全量对账 |
| 7 | 方向 2 剩余口径 | 界面回馈波 | 本波新增行功能占比 **67/93 = 72.0%** ✅（≥70%）；累计口径 ⚠️ 待字面 |
| 8 | UI 大改放行门禁 | ⛔（A–E 未核销） | 用户显式继续派界面回馈波（路径 B 续用）；不等于 A–E 核销 |

## 一、用户已给字面 → 执行

| 方向项 | 用户字面 | 执行 |
|---|---|---|
| 去端点徽标 | 「去除对话框下面的端点显示及文字（当前端点名）」 | 删除 `ChatInputBar.EndpointBadge` 与 `endpointLabel` / `onOpenEndpointPicker` 参数链；`chat_endpoint_none` 文案一并移除 |
| 输入栏下移贴按钮＋微缩 | 「将对话框下移动至与按钮齐平（注意可能出现重叠，对话框可继续微缩小）」 | `GlassTokens.bottomBarHeight 72→56dp`；`GlassBottomBar` 外圈纵 `8→6dp`、横 `12→16dp`；`ChatInputSlot` 收起态底垫 = `TabDockButtonBottomMargin`−`GlassBottomBarVerticalMargin` = 4dp ⇒ 玻璃底边与 48dp 坞按钮底边同为导航栏上沿 +10dp，水平净空 2dp |
| 展开动画重算 | 「然后动画大概率需要重新计算」 | `LiquidTabDockState` 增 `LocalDockProgress` + 纯函数 `dockBottomReservePx`；`AppScaffold` 下发 `dockState.progress`；`ChatInputSlot` 布局阶段现读进度，底垫 4dp→84dp 随坞展开逐帧抬升（不重组）；`TabDockHost` 共用 `TabDockButtonBottomMargin` |
| 端点切换入口 | 「端点切换改为顶部 Liquid 胶囊（LiquidHarness……）为入口」 | `GlassTopBar` 增 `onTitleClick` / `titleClickLabel`（`clickable` 在 `gestureModifier` 前）；`ChatTopBar` 传 `onOpenEndpointPicker`；`ChatScreen` 顶栏接线（原输入栏下角徽标入口移除） |
| 设置页去上下文窗口 | 「把设置页面的上下文窗口整个全部移除（功能重复且能够降低渲染负载）」 | `SettingsScreen` 删除 `ContextCard` / `ContextWindowRows` / `windowLabel` 与 `onSetContextWindow` 参数；`SettingsRoute` 去接线；`feature-settings` 4 条上下文文案移除；端点抽屉二段保留唯一档位入口（减少 6 行玻璃渲染） |
| 本地 adb 调试 | 「工作空间里编译工具……边视觉看边改准确」 | 本地构建 APK **72007664** B `13db30a4…cdca81`，装机 sha256 逐字节一致；7 张裁切脱敏截图 + 动画中段单帧 |
| 推送 / CI | 「老规矩推仓库及 CI 构建」 | 主批（代码 + 证据 + 文档 + build.yml 常量）→ 收尾批（code_tree 回填 + 主批双 run 登记 + 终态绿纸）；release `spec-w129` 资产主批前上传、收尾批更新 |
| 收尾契约 | 「收尾契约验收物」 | index 五段 + 三术语 + 证据链 + 台账 W129 段 |

## 二、改动清单

| 面 | 项 | 落点 | 验证 |
|---|---|---|---|
| 输入区 | 端点徽标去除 | `ChatInputBar` 删 `EndpointBadge`；`ChatBottomArea` / `ChatInputSlot` / `ChatScreen` / `ChatBottomSlot` 参数链去除 | 真机底部截图 `shot_w129_chat_aligned` 无端点文案 |
| 布局 | 输入栏贴按钮底对齐 + 微缩 | `GlassTokens.bottomBarHeight=56`；`GlassBottomBarVerticalMargin=6`；`GlassBottomBar` padding(16,6)；`TabDockButtonBottomMargin=10`；`ChatInputSlot` 底垫 4dp | 真机测量：玻璃底缘与按钮底缘同高、水平 2dp 净空 |
| 动画 | 展开进度抬升底垫 | `LocalDockProgress` + `dockBottomReservePx(collapsedPx, expandedPx, progress)`；`ChatInputSlot` `layout{}` 逐帧读；`AppScaffold` provide | `DockInsetTest` 3 条；真机 `shot_w129_dock_lift_mid` / `shot_w129_dock_expanded` |
| 入口 | 顶部 Liquid 胶囊作为端点切换入口 | `GlassTopBar` `onTitleClick`/`titleClickLabel`；`ChatTopBar` 传 `onOpenEndpointPicker`；`ChatScreen` 传顶栏；`ChatRoute` 注释 | 真机点胶囊开「模型与端点」抽屉（`shot_w129_capsule_entry` / `shot_w129_capsule_sheet`） |
| 设置页 | 上下文窗口整组移除 | `SettingsScreen` 删 `ContextCard`/`ContextWindowRows`/`windowLabel`/`onSetContextWindow`；`SettingsRoute` 去接线；`feature-settings/strings.xml` 删 4 文案；`ModelEndpointSheet` 注释唯一真源化 | `SettingsContractTest` 新增 1 条；真机 `shot_w129_settings_top` / `shot_w129_settings_scrolled` |
| 判据 | +4 | `DockInsetTest` 3（收起贴底 / 中点线性与展开 / 钳制非负）+ `SettingsContractTest.settingsScreenHasNoDuplicateContextWindowSection` 1 | fulltest **1216/0/0/0**（`EXPECTED_TESTS '1216'` 同笔） |
| 文案 | 设置副标题 | 维持「端点 · 上下文 · 外观 · 关于」 | 截图 |

## 三、行数与判据

- 硬顶 46000：相对 BASE 新增 +93 / 删除 −186 / 净增 −93（移除端点徽标与设置页上下文窗口组占大头）；终态 **45851/46000（余 149）**。
- 方法体积：`GlassTopBar` 119 行（≤120）、`AppScaffold.ShellContent` 111 行（≤120）、`AppScaffold` 文件 341 行（≤350）；G11 例外 5 条不动。
- 判据新增：`DockInsetTest` 3 条（`collapsedEqualsAlignWithButtonBottom` / `expandedEqualsReservePanelBand` / `progressClampedAndNeverNegative`）；`SettingsContractTest` +1（`settingsScreenHasNoDuplicateContextWindowSection`）。

## 四、闸门与证据（`evidence/raw/w129/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；**45851/46000（余 149）** | `g1` |
| fulltest | **1216/0/0/0**（EXPECTED_TESTS '1216' 同笔） | `g3` |
| selftest | **52/52 PASS**（独占；BASE 克隆 + 工作树内容） | `g6` |
| 编译/装机 | BUILD SUCCESSFUL；APK **72007664** B；`13db30a4c1c7e1dc5e006579072d7d8b07789ee5307a990a38519cb057cdca81`；装机逐字节一致 | `g4` |
| w55 / w46 | 22 认领持平；三路 0（scanned=2197） | `g2` / `g7` |
| verify | manifests=71 rows=934 rc=0 | `verify` |
| Python | **203** 条 | `g10` |
| 功能占比 | **67/93 = 72.0%** ✅ | `g9` |
| 真机 | 7 张裁切脱敏截图 + journal 尾 6 行 + 行使清单 | `g5` |

**机器对账锚句（number-reconcile target 用）**：`arch-guard` PASS ok=28 vacuous=1 violation=0 fault=0。**45851/46000（余 149）**；`fulltest` **1216/0/0/0**；selftest **52/52 PASS**（独占；BASE 克隆 + 工作树内容）；w46 三路 0（scanned=2197）；APK **72007664** B；Python 单测 **203** 条；功能占比 **72.0%**。

## 五、未行使 / 如实边界

- 顶栏胶囊按压高光/弹簧逐帧未高速录屏；坞展开动画中段为设备端单帧采样（非逐帧时间线）。
- 对话生成/端点切换刷新链路本波未重跑（入口迁移，W128 已验证刷新逻辑）；端点名与当前端点行在证据图中已马赛克。
- 累计 ≥70% 口径 / 隐私历史重写 / 销账三件套等待字面，不代裁；`W129` 段零新增挂账号 / 零销账。

## 六、交外审制品

**唯一入口 = 仓内 `evidence/raw/w129/index.md`**（五段形态）。不含：会话历史 / 凭据 / 账号字段 / 端点标识 / 设备型号 / 本机路径 / 整段 logcat /「建议下一链做什么」。
