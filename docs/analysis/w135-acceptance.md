# W135 验收物 — 四份外审核实修复波 + 设置页自定义壁纸/负载优化探路件落地

## 一、逐项验收（外审四报告核实面 + 探路件落地）

| 项 | 判据 | 结论 |
|---|---|---|
| 状态栏中段对比度（R1 P2-5 / R2 P2-1 / R3 P2-1 / R4 P2） | `drawerStatusBarScrimAlpha(p)=0.5×(p/0.5)^4`，`RAMP_END_P=0.5` 对齐 isOpen 图标切换点；`LiquidDrawerShellTest` +1：p=0.5/0.63/0.7/0.85/1 白图标 ≥4.5:1、p≤0.48 暗图标 ≥4.5:1、旧曲线负控 3.01 <4.5；调用形态钉 | ✅ JVM 全绿 + 真机 p≈0.63 帧 **5.74:1**（1080px 屏右缘 566px：背景众数 (104,102,96) × 白图标 (255,255,255)；W134 同进度实测 2.86:1） |
| 条带渐隐同源 + 生产接线（R1 P2-A / R2 P2-2 / R3 P2-1） | `repaintTopBarBand` 消费 `bandFadeAlpha`（三色阶 1→1→0）与 `bandFadeStops`；`OverlayBlurMathTest` +2（色标/退化 + 源码形态钉 saveLayer/DstIn/调用点） | ✅ JVM 全绿（变异改色阶常量 / 退回裸 clipRect ⇒ 必红，判据层面） |
| 可见窗按胶囊左缘推导（R1 P2-C / R2 P2-3 / R3 P2-3 / R4 §二-2） | `revealConvergeWindowP`（参考 0.5067，随屏宽自适应）；`LocalDrawerRevealConvergeWindow` 下发；`DrawerRevealTest` +3（独立规格锚 / 多屏宽左缘 ≥ 右缘 / 标题淡出纯函数 / 接线钉）；`GlassSplitStructureTest` 增 `progress = p` · `windowP = windowP` · 计数 2 | ✅ JVM 全绿 + 真机 p≈0.507 帧（右缘 455px）：整枚 56dp 胶囊在抽屉右侧完整可见（W134 p=0.55 仅露 36%） |
| 排除区形态钉收紧（R1 P2-B） | `.height(GESTURE_EXCLUSION_HEIGHT) .width(EDGE_SWIPE_WIDTH) .systemGestureExclusion()` 链式形态钉 + `value ∈ 1..200` | ✅ 判据落地（改回 fillMaxHeight 必红）；系统层效果仍 ⛔ 本机不可正控（同 W134） |
| 状态栏 scrim 接线钉（R1 P2-4） | `StatusBarScrimOverlay( alpha = drawerStatusBarScrimAlpha(state.blurProgress), statusBarPx = statusBarPx,` 调用形态钉 + 旧线性曲线禁复活 | ✅ 判据落地（删层 / 复活旧曲线必红） |
| 可见窗常量独立规格锚（R1 P2-3） | 判据显式断言 `revealConvergeWindowP(1080,900,168)=0.5067`、与常量等值、<0.55 | ✅（把常量改成 1f ⇒ 必红） |
| 标题淡出函数体（R1 P3-3） | `drawerRevealContentAlpha` 纯函数行为判据 + modifier 函数体消费钉 | ✅ |
| 残留 P2/P3：g9 基数 / gfxinfo 原件 / 功能占比 | 本波 g9 按终态树重算（+359/−130 含新文件）；`g11`/`g12` gfxinfo 原件入仓；功能占比 68.0% ⚠️ | ✅ 登记 |
| 探路件① 设置页自定义壁纸 | DataStore `wallpaperUri`（空串删键）+ `WallpaperDecoder`（32MB 封顶 / 降采样按屏最长边）+ `HarnessApp` provide + `AppScaffold` 兜底透传 + `WallpaperRows`（SAF + 持久权限 + 恢复默认）；判据 `WallpaperDecoderTest` +2 / `SettingsRepositoryPersistenceTest` +1 / `WallpaperWiringTest` +3 | ✅ JVM 全绿 + 真机端到端（默认 → 选图应用 → 重启持久 → 恢复默认，4 张截图与像素实测） |
| 探路件② 设置页掉帧负载优化（O1） | `frozen = !scrollState.isScrollInProgress` 透传 `ProgressiveVeil(frozen=)` + 结构钉；真机 gfxinfo 原件（`g11` 滚动 77ms / Janky 84.47%；`g12` 抽屉慢拖 20ms / 8.74%；静止 0 帧） | ⚠️ 部分：O1 接线落地；滚动掉帧主因不在静态重录路径（数据指向 S3 玻璃节点重采样 / 整页布局），O2/O3 呈字面未擅改 |
| 截止/常量 | 见 §三数字面 | ✅ |

## 二、常驻八件表（权威面 = 派单卡 §〇 = 本表 = 交接 §五 = 台账 W135 段）

| # | 事项 | 终态 |
|---|---|---|
| 1 | 行数硬顶 | **47476/49999（余 2523）**；相对 BASE 新增 +359 / 删除 −130 / 净 +229；app 1598/1600（余 2）、feature-chat 3516/3520（余 4）、core-design 9925/12600、core-design-liquid 4377/4400（余 23）、core-overlay 882/900、feature-settings 3426/3500、core-data 3719/4500 |
| 2 | tip run 递归死结 | W134 收尾批 `502e8d8` 双 run（Build `50283442295` / Secret `50283442260`，success）本波主批补登；本波收尾批含 evidence ⇒ 主批 tip 双 run 由收尾批同波登记；本波收尾批 tip run 由下一波首笔补登（契约㉒） |
| 3 | 销账三件套 | 维持挂账、零销账 |
| 4 | 隐私历史重写 | 不动、不 force-push；本波 8 张截图裁切/马赛克脱敏入仓（端点副标题马赛克） |
| 5 | 分支隔离新语义（A5） | 未动 |
| 6 | g6 纸 head↔树绑定 | 主批 head=BASE `502e8d8` / 无 commit 行；收尾批回填主批 sha；收尾批 CI 全量对账 |
| 7 | 方向 2 剩余口径 | 功能占比 **244/359 = 68.0%** ⚠️（功能 244 / KDoc 97 / 空行 18）；累计 ⚠️ 待字面 |
| 8 | UI 大改放行门禁 | 用户字面显式（暂时）越过（ⓐ 形态登记，非清账）；A–E 核销状态不变 |

## 三、数字面（全部证据件实取）

| 闸 | 实测 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；**47476/49999（余 2523）** | `g1` |
| fulltest | **1318/0/0/0**（EXPECTED_TESTS '1318' 同笔；+12） | `g3` |
| selftest | **52/52 PASS**（1679s 独占；HEAD=BASE 仓根直跑） | `g6` |
| 编译/装机 | APK **71958832** B `edaf7d31…f511`；装机逐字节一致 | `g4` |
| w55 / w46 | 14 锚点 / 22 认领 / 11 哨兵；三路 0（scanned=2364） | `g2` / `g7` |
| verify | manifests=78 rows=1057 rc=0（含 w135 21 rows） | `verify` |
| Python | **203** 条 | `g10` |
| 功能占比 | **244/359 = 68.0%** ⚠️ | `g9` |

判据增量对账：OverlayBlurMathTest +2 / DrawerRevealTest +3 / LiquidDrawerShellTest +1 / WallpaperDecoderTest +2 / SettingsRepositoryPersistenceTest +1 / WallpaperWiringTest +3 = **+12** ✓；GlassSplitStructureTest、LiquidDrawerShellTest 既有用例扩断言（±0 @Test）。

## 四、真机行使（8 张裁切/马赛克脱敏截图 + 量化）

见 `evidence/raw/w135/g5_device_w135.txt`：状态栏 p≈0.63 对比 5.74:1、汇聚可见窗 p≈0.507 整枚胶囊可见、壁纸全链（默认→应用→重启持久→恢复默认）、gfxinfo 原件（`g11` 设置页滚动 50th 77ms / Janky 84.47%；`g12` 抽屉慢拖 20ms / 8.74%）。

## 五、如实订正与边界

- ⓓ 探路件待裁项的本波合理假设（已在派单卡 §1.2 注明，不代裁终局）：app 腾行选「压 KDoc」（先例 W130/E、W132-C，终态 1598/1600 未调上限）；壁纸行用文字行 + 行内副标题（无缩略图）；照片壁纸下 `WallpaperFade` 不发射按 W131 口径延续；O2/O3 未做（补真机帧数据呈字面）。
- 暗图标过渡带 p∈(0.49,0.5) 4.2~4.47（<4.5、>3:1 非文本阈）：连续曲线无法同时满足深/浅 4.5:1（底 ≤112 vs ≥116 不交），判据按 0.5/0.63/0.7/0.85/1 与 ≤0.48 取点并登记。
- 壁纸解码失败回落默认：fail-soft 代码路径 + 结构判据，未在真机注入损坏 uri 负控。
- 设置页滚动掉帧：O1 只消静态路径（原本静止 0 帧）；滚动态 77ms/84.47% 如实入仓，根因指向 S3/整页布局，未擅改观感。
- 汇聚 p→1 终态帧被抽屉覆盖（同 W133/W134 如实）；排除区本机不可正控（同 W134）；对话框遮罩/深色主题未复测；journal 本波无新 run。
- ⓓ/ⓒ 维持清单见派单卡 §四；零销账、零新增挂账号。
