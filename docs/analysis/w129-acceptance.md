# W129 验收物 — 界面回馈波（去端点徽标 / 输入栏贴按钮 / 顶栏胶囊入口 / 设置页去重）

## 一、界面回馈验收

| 项 | 判据 | 结论 |
|---|---|---|
| 去除输入栏下端点显示与文字 | `ChatInputBar` 删 `EndpointBadge`、`endpointLabel`；`ChatBottomArea`/`ChatInputSlot`/`ChatScreen` 参数链去除；`chat_endpoint_none` 文案删除 | ✅ 真机首屏底部无「当前端点名」文案（`shot_w129_chat_aligned`） |
| 输入栏下移与坞按钮齐平 + 微缩 | 玻璃底边与 48dp 坞按钮底边同高（导航栏上沿 + 10dp）：`bottomBarHeight 72→56dp`、外圈纵 8→6dp / 横 12→16dp、收起底垫 4dp = 10−6；水平净空 2dp | ✅ 真机像素测量玻璃底缘 2318px = 按钮底缘 2318px（密度 3.0），无重叠 |
| 展开动画重算 | `LocalDockProgress` + `dockBottomReservePx`：收起 4dp → 展开 84dp 随 `dockState.progress` 逐帧抬升（布局阶段现读，不重组）；`TabDockHost` 与 `ChatInputSlot` 共用 `TabDockButtonBottomMargin=10dp` | ✅ `DockInsetTest` 3 条；真机中段帧与展开终态不压面板（`shot_w129_dock_lift_mid` / `shot_w129_dock_expanded`） |
| 端点切换入口改顶部 Liquid 胶囊 | `GlassTopBar` `onTitleClick`/`titleClickLabel`（clickable 在 gestureModifier 前）；`ChatTopBar` 接线；`ChatScreen` 顶栏传入 | ✅ 真机点「LiquidHarness…」胶囊打开「模型与端点」抽屉（`shot_w129_capsule_entry` / `shot_w129_capsule_sheet`） |
| 设置页上下文窗口整组移除 | `SettingsScreen` 删 `ContextCard`/`ContextWindowRows`/`windowLabel`/`onSetContextWindow`；`SettingsRoute` 去接线；4 条文案移除；抽屉二段保留唯一档位入口（少 6 行玻璃） | ✅ `SettingsContractTest` +1；真机能力卡后直接外观卡、滚动仅外观/关于/诊断（`shot_w129_settings_top` / `shot_w129_settings_scrolled`） |

## 二、常驻八件表（权威面 = 派单卡 §〇 = 本表 = 交接 §五 = 台账 W129 段）

| # | 事项 | 终态 |
|---|---|---|
| 1 | 行数 46000 冻结 | **45851/46000（余 149）**；app 1550/1600、core-design 8839/12600、core-design-liquid 4343/4400、core-overlay 715/900、feature-chat 3464/3520、feature-settings 3271/3500、core-chat-state 1417/1500；相对 BASE 净增 −93（+93 / −186） |
| 2 | tip run 递归死结 | W128 收尾批 `b410955` 双 run（Build `49586031170` / Secret `49586030838`，均 success）本波主批补登；本波收尾批含 evidence ⇒ 主批 tip 双 run 收尾批同波登记；本波收尾批 tip run 由 W130 首笔补登 |
| 3 | 销账三件套 | 维持挂账、零销账 |
| 4 | 隐私历史重写 | 不动、不 force-push；截图 7 张裁切脱敏入仓 |
| 5 | 分支隔离新语义（A5） | 未动 |
| 6 | g6 纸 head↔树绑定 | 主批 head=BASE `b410955` / commit=pending；收尾批回填主批 sha + 终态绿纸；CI 全量对账 |
| 7 | 方向 2 剩余口径 | 功能占比 **67/93 = 72.0%** ✅；累计 ⚠️ 待字面 |
| 8 | UI 大改放行门禁 | ⛔（A–E 未核销）—— 用户显式派界面回馈波（路径 B 续用） |

## 三、数字面（全部证据件实取）

| 闸 | 实测 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；**45851/46000** | `g1` |
| fulltest | **1216/0/0/0**（+4：DockInsetTest 3 / SettingsContractTest 1） | `g3` |
| selftest | **52/52 PASS**（独占；BASE 克隆 + 工作树内容） | `g6` |
| 编译/装机 | BUILD SUCCESSFUL；APK **72007664** B；`13db30a4c1c7e1dc5e006579072d7d8b07789ee5307a990a38519cb057cdca81`；装机逐字节一致 | `g4` |
| w55 / w46 | 22 认领持平；三路 0（scanned=2197） | `g2` / `g7` |
| verify | manifests=71 rows=934 rc=0 | `verify` |
| Python | **203** 条 | `g10` |
| 功能占比 | **67/93 = 72.0%** ✅ | `g9` |

**机器对账锚句（number-reconcile target 用）**：`arch-guard` PASS ok=28 vacuous=1 violation=0 fault=0。**45851/46000（余 149）**；`fulltest` **1216/0/0/0**；selftest **52/52 PASS**（独占）；w46 三路 0（scanned=2197）；APK **72007664** B；Python **203** 条；功能占比 **72.0%**。

## 四、真机行使（7 张裁切脱敏截图）

- `shot_w129_chat_aligned.png`：对话首屏底部（无端点徽标/文字；输入栏玻璃底与坞按钮底齐平，水平 2dp 净空）。
- `shot_w129_capsule_entry.png`：顶部 Liquid 标题胶囊（副标题端点名已马赛克）。
- `shot_w129_capsule_sheet.png`：点胶囊打开端点抽屉头部（标题「模型与端点」+ 副标题，端点行未入证据）。
- `shot_w129_dock_lift_mid.png` / `shot_w129_dock_expanded.png`：坞展开动画中段单帧（输入栏随进度抬升）/ 展开终态（升到 84dp 垫上，不压面板）。
- `shot_w129_settings_top.png` / `shot_w129_settings_scrolled.png`：设置页（端点名已马赛克）能力卡后直接外观卡；滚动仅外观/关于/诊断，无上下文窗口组。
- 未捕到 / 未行使（如实）：顶栏胶囊按压高光/弹簧逐帧未高速录屏；对话生成与端点切换刷新链路未重跑（W128 已验证）。
