# W135 派单卡 — 四份外审核实修复波 + 设置页自定义壁纸/负载优化探路件落地

> **波次定性**：用户字面「读取记忆及上波 handoff 交接文档……现在启动下一波，对刚才的报告（四份）全面分析及核实是否需要处理；然后执行分支探路的内容；老规矩进行本地功能 adb 调试（工作空间里编译工具），UI 可边视觉看边继续改准确；老规矩推仓库及 CI 构建」。
> **BASE = `502e8d8`（W134 收尾批 / 最终证据树）**；W134 收尾批双 run（Build `50283442295` / Secret `50283442260`，均 success，`created` 2026-12-18T11:13:12Z）本波主批首笔补登 w105 §五。
> 终态 **47476/49999（余 2523）**；`@Test` 1318（+12）；`fulltest` **1318/0/0/0**；selftest **52/52 PASS**（独占）；w46 三路 0（scanned=2364）；APK **71958832** B；Python 单测 **203** 条；功能占比 244/359 = **68.0%** ⚠️。

## 〇、常驻八件表（权威面 = 本表 = 验收物 §二 = 交接 §五 = 台账 W135 段）

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数硬顶 | **49999（第四次扩容延续）** | **47476/49999（余 2523）**；相对 BASE 新增 +359 / 删除 −130 / 净 +229；app 1598/1600（余 2）、feature-chat 3516/3520（余 4）、core-design 9925/12600、core-design-liquid 4377/4400（余 23）、core-overlay 882/900、feature-settings 3426/3500、core-data 3719/4500；不结转、触顶只拆不拓（app 本轮以 KDoc 压缩腾行，未调上限） |
| 2 | tip run 递归死结 | 契约㉒ 三分支 | W134 收尾批 `502e8d8` 双 run 本波主批首笔补登；本波收尾批含 evidence ⇒ 主批 tip 双 run 由收尾批同波登记；收尾批 tip 由下一波首笔补登 |
| 3 | 销账三件套 | 呈字面、不代裁 | 维持挂账、零销账 |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；本波 8 张截图全部裁切/马赛克脱敏入仓（端点副标题马赛克）；设备型号/serial 不入纸 |
| 5 | 分支隔离新语义（A5） | 呈字面、不代裁 | 未动 |
| 6 | g6 纸 head↔树绑定 | ⑩ attestation + 仓外真值源延续 | 主批 g6 head=BASE `502e8d8`、无 commit 行；收尾批回填主批 sha；收尾批 CI 全量对账 |
| 7 | 方向 2 剩余口径 | 本波实算 | 功能占比 **244/359 = 68.0%** ⚠️（<70%：功能行 244 / KDoc 97 / 空行 18；逐波如实登记）；累计 ⚠️ 待字面 |
| 8 | UI 大改放行门禁 | 用户字面显式（暂时）越过（ⓐ 形态登记，非清账） | 不涉放宽；A–E 核销状态不变 |

## 一、四份外审逐条核实与裁决表

审查对象 = W134（`95465de` + `6b7352e` + `502e8d8`）。四份报告：R1 深度审查报告（功能面）/ R2 功能与图片视觉审查 / R3 功能改造审查与入仓图片视觉审查 / R4 图片 UI 复核。

### 1.1 主裁决表（报告出处 / 核实 / 本波修? / 方案 / 判据）

| 项 | 报告 | 核实 | 本波 | 方案 | 判据 |
|---|---|---|---|---|---|
| 状态栏 scrim 只修 p=1 终态，中途 p≈0.5–0.85 浅色图标对比不足（p=0.63 实测 2.86:1） | R1 P2-5 / R2 P2-1 / R3 P2-1 / R4 P2 | ✅ 成立（图标在 isOpen=blurProgress>0.5 即切浅色；旧曲线 0.5×p 此刻仅 0.25；复算 p=0.5 2.36:1、p=0.63 2.86:1、p=0.8 4.14:1） | **修** | `drawerStatusBarScrimAlpha(p)=0.5×(p/DRAWER_STATUS_BAR_SCRIM_RAMP_END_P)^4`，`RAMP_END_P=0.5` 与图标切换点对齐 ⇒ p≥0.5 满值 0.5；四次方让深色图标期（p<0.5）背景保持亮 | `LiquidDrawerShellTest` +1：p=0.5/0.63/0.7/0.85/1 白图标 ≥4.5:1、p≤0.48 暗图标 ≥4.5:1、旧曲线负控 3.01:1 <4.5；真机 p≈0.63 帧 **5.74:1** |
| 条带渐隐判据旁路纯函数：`bandFadeAlpha` 无生产调用，改 shader/换实现判据全绿 | R1 P2-A / R2 P2-2 / R3 P2-1 | ✅ 成立（`repaintTopBarBand` 内联 `LinearGradientShader(colors/stops)` 另写一份；退化语义亦与纯函数不一致） | **修** | 生产直接消费纯函数：渐隐三色阶由 `bandFadeAlpha(0/fadeTop/band)` 生成、色标由 `bandFadeStops(fadeTop, band)` 生成；`TOP_BAR_BAND_FADE_DP` 转 internal 供判据同源引用；补源码形态钉（saveLayer/DstIn/色阶消费/调用点） | `OverlayBlurMathTest` +2：`bandFadeStops` 色标/退化 + 生产接线源码钉；变异改色阶为常量或退回裸 clipRect 必红 |
| 可见窗 0.55 按「屏幕中心」推导而非「胶囊左缘」，p=0.55 时胶囊左缘已被盖 39px（真机只露 36%） | R1 P2-C / R2 P2-3 / R3 P2-3 / R4 §二-2 | ✅ 成立（胶囊 168px 居中 [456,624]，完整可见需 p≤0.507；W134 0.55 覆盖 39px） | **修** | `revealConvergeWindowP(screen, drawer, merge)=(screen−merge)/2/drawer`（参考机型 1080/900/168 ⇒ 0.5067）随屏宽自适应；经 `LocalDrawerRevealConvergeWindow` 由抽屉壳按实测屏宽/抽屉宽/胶囊宽下发；`revealConvergeProgress`/`revealTopBarGeometry`/`drawerReveal`/`drawerRevealContentFade` 全链接 windowP | `DrawerRevealTest` +3（胶囊左缘推导/多屏宽左缘≥右缘/几何终点 titleW=168；标题淡出纯函数；接线钉）；`GlassSplitStructureTest` 增 `progress = p` / `windowP` 接线钉；真机 p≈0.507 帧整枚胶囊完整可见 |
| 保存常数自 oracle：把 `DRAWER_REVEAL_CONVERGE_WINDOW_P` 改 1f 判据全绿 | R1 P2-3 | ✅ 成立（测试以被测常量作窗口断言） | **修** | 判据改用独立规格锚（`(1080−168)/2/900`、`revealConvergeWindowP` 显式断言 0.5067 与 0.55 上界） | `DrawerRevealTest`：`convergeWindowDerivedFromCapsuleLeftEdgeAcrossScreens` |
| 汇聚几何接线无行为判据：`progress = p` → `0f` 全绿 | R1 P2-2 | ✅ 成立（`GlassSplitStructureTest` 只 `contains("revealTopBarGeometry(")`） | **修** | 区间钉增 `progress = p,`、`windowP = windowP,`、`val windowP = LocalDrawerRevealConvergeWindow.current` | `GlassSplitStructureTest.topBarButtonsAreNotUnderTheTitleBarGlass` 扩断言 |
| 排除区形态钉只查字符串存在：`.height(GESTURE_EXCLUSION_HEIGHT)` 改回 `.fillMaxHeight()` 绿 | R1 P2-B | ✅ 成立（常量定义/KDoc 也含 `GESTURE_EXCLUSION_HEIGHT` 字样） | **修** | 断言收紧到空白归一后的链式形态 `.height(GESTURE_EXCLUSION_HEIGHT) .width(EDGE_SWIPE_WIDTH) .systemGestureExclusion()` + `GESTURE_EXCLUSION_HEIGHT.value ∈ 1..200`（转 internal） | `LiquidDrawerShellTest.drawerEdgeGestureUsesDownPositionAndExcludesSystemBackZone` 扩断言（变异 fillMaxHeight 必红） |
| 状态栏 scrim 删调用仍绿（只钉常量值） | R1 P2-4 | ✅ 成立（删 `StatusBarScrimOverlay(...)` 整块判据绿） | **修** | 断言钉调用形态 `StatusBarScrimOverlay( alpha = drawerStatusBarScrimAlpha(state.blurProgress), statusBarPx = statusBarPx,` + 旧线性曲线禁复活 | 同上（`LiquidDrawerShellTest` 扩断言） |
| `convergeFade` 单点改 false 绿（只 `contains` 一处） | R1 P3-2 | ✅ 成立（nav/actions 两处只查存在） | **修** | 计数断言 `Regex("convergeFade = true")` == 2 | `GlassSplitStructureTest` 扩断言 |
| 标题淡出函数体改 no-op 绿 | R1 P3-3 | ✅ 成立（只钉调用点名字） | **修** | 抽纯函数 `drawerRevealContentAlpha(reveal, windowP)` + modifier 必须消费它（区间钉）+ 行为判据（端点/单调） | `DrawerRevealTest` +1 + 接线钉 |
| 汇聚帧 p 标注不符（标 0.40/0.55 实 0.44/0.63） | R1 P3-4 / R4 P2 | ✅ 成立 | **订正** | 本波以像素实测右缘反推并登记（p025=0.25/p040=0.40/p0507=0.507/p063=0.63，右缘 224/359/455/566px 误差 ≤1px） | `g5` 表与截图清单 |
| g9 基数与终态差一行（+348/−66 vs +349/−67） | R1 P3-5 | ✅ 成立（修复批后工作树取值） | **修** | 本波 g9 直接按终态工作树重算（+359/−130 含新增文件） | `g9` |
| gfxinfo 原始日志未入仓（只有叙述） | R1 P3-6 | ✅ 成立 | **修** | 本波 `g11`/`g12` 入仓 dumpsys gfxinfo 原件（设置页滚动 + 抽屉慢拖基线） | `g11` / `g12` |
| 功能占比 49.7% < 70%；app 1598/1600、feature-chat 3516/3520 贴线 | R1 P3-7 | ✅ 成立 | **如实登记** | 本波功能占比 68.0% ⚠️（仍 <70%，待字面）；app 走 KDoc 压缩（−42/+18，终态 1598/1600 未调上限）；新增文件放 feature-settings/core-data 不挤 app | `g9` / `g1` |
| 遗留未动：output/C.md、D.md 移出 + w132c 并入；OverlayDialogCaptureTest 扫描器 | R1 P3-8 | 延续 | **ⓒ 维持** | 证据治理专项（击穿已锁 MANIFEST 行风险），本波不冒险 | 无 |
| 图片面：W134 8 图视觉结论（P3 观察维持：V4 截断/发送键对比度等） | R2 / R3 / R4 | 视觉审查无新 P2；W133 两图补脱敏已收口 | **维持 ⓓ** | V4 胶囊截断 / V6 染色滑条域 / N3 色温 / N5 末卡渐隐 / V7 开关玻璃底 / 发送键对比度均维持待字面 | 无 |

### 1.2 探路件落地裁决（用户字面「执行分支探路的内容」）

| 探路件项 | 探路结论 | 本波处置 | 判据 / 证据 |
|---|---|---|---|
| ① 设置页自定义壁纸（选图覆盖默认壁纸） | 可行性高，管线 80% 就绪（`LocalWallpaperImage` / `GlassScaffold` 透传 / `GlassWallpaper(backgroundImage)` / `WallpaperFade` 照片态全已有）；缺 provider / DataStore key / UI 入口三处 + `AppScaffold` 兜底未透传 | **全量落地（四段接线）**：`SettingsRepository.wallpaperUri`（空串=删键）+ `WallpaperDecoder`（BoundedRead 32MB + inJustDecodeBounds + 2 幂降采样按屏最长边）+ `HarnessApp` 根组合解码/provide + `AppScaffold` 兜底透传 + `WallpaperRows`（SAF OpenDocument + takePersistableUriPermission + 恢复默认）挂外观组 + `SettingsRoute`/`SettingsViewModel` 接线 + strings | `WallpaperDecoderTest` +2、`SettingsRepositoryPersistenceTest` +1、`WallpaperWiringTest` +3；真机全链（选图→应用→重启持久→恢复默认）+ 4 张截图 |
| ① 的 ⓓ 待裁项（app 腾行方式等） | 探路件 §五列 6 项待字面 | **合理假设并注明**：选 a（压 KDoc 腾行，W130/E · W132-C 先例，不调上限）；壁纸行用文字行+副标题（解码失败行内提示，无缩略图）；照片壁纸下 `WallpaperFade` 不发射按 W131 口径延续 | 见 `docs/analysis/w135-acceptance.md` §五 |
| ② 设置页掉帧负载优化 | 嫌疑 S1/S2/S3；O1（`ProgressiveVeil.frozen = !scrollState.isScrollInProgress`）为最小零风险步，可与①同批；O2/O3 明确「必须先有真机帧率数据再动」 | **O1 落地 + 真机帧率数据补齐**：O1 接线 + 结构钉；真机 gfxinfo 原件入仓（设置页滚动 50th **77ms** / Janky **84.47%**；同机抽屉慢拖基线 20ms / 8.74%；静止 3s 0 帧）⇒ 滚动成本主因不在静态重录路径，指向 S3（≈10 玻璃节点逐帧重采样）/整页布局；O2/O3 未擅改观感，数据与建议呈字面 | `WallpaperWiringTest` 含 frozen 接线钉；`g11` / `g12` / `g5` #7 |

### 1.3 反证与如实订正

- R1 四份报告中「状态栏中途 2.86:1」经按判据同款 WCAG 算式复算成立（模型 p=0.63 旧曲线 3.01:1、真机帧 2.86:1，颜色取样微差；均 <4.5）。
- R1「p=0.55 胶囊仅露 36%」与 W134 mid2 帧（右缘 563–566px）相符；本波 p≈0.507 新帧右缘 455px，整枚胶囊可见。
- 探路件 W136 基线校准差异（≈46936 vs 46965）沿用其留痕，不再追溯。
- 暗图标边界如实：scrim 四次方曲线下 p∈(0.49,0.5) 为图标切换前一帧级过渡带（4.2~4.47 <4.5，>3:1 非文本阈值）；连续曲线无法同时满足深/浅两色 4.5:1（需底色 ≤112 与 ≥116 不交），已在 KDoc 与判据点集（0.5/0.63/0.7/0.85/1 与 ≤0.48）如实限定。

## 二、改动清单（文件域）

| 文件 | 改动 |
|---|---|
| `core-design/.../OverlayBackdropBlur.kt` | `TOP_BAR_BAND_FADE_DP` internal；新增 `bandFadeStops(fadeTop, band)`；`repaintTopBarBand` 消费 `bandFadeAlpha` 三色阶 + `bandFadeStops`（不再内联常量） |
| `core-design/.../DrawerReveal.kt` | 新增 `revealConvergeWindowP` + `LocalDrawerRevealConvergeWindow`；`DRAWER_REVEAL_CONVERGE_WINDOW_P` 改为参考机型推导值（0.5067）；`revealConvergeProgress`/`revealTopBarGeometry` 增 windowP 参；新增 `drawerRevealContentAlpha`；`drawerReveal`/`drawerRevealContentFade` 消费 window 与纯函数 |
| `core-design/.../GlassTopBar.kt` | `RevealTopBarRow` 读 `LocalDrawerRevealConvergeWindow` 并传 `windowP = windowP` |
| `core-overlay/.../LiquidDrawerShell.kt` | `GESTURE_EXCLUSION_HEIGHT` internal；`DRAWER_STATUS_BAR_SCRIM_RAMP_END_P` + `drawerStatusBarScrimAlpha`（四次方曲线）并接入 `StatusBarScrimOverlay`；`convergeWindowFor` + provider 下发 `LocalDrawerRevealConvergeWindow`；KDoc 压缩守 400/900 |
| `core-data/.../SettingsRepository.kt` | `KEY_WALLPAPER_URI` + `wallpaperUri: Flow<String>` + `setWallpaperUri`（空串删键） |
| `core-data/.../WallpaperDecoder.kt`（新） | SAF uri → 降采样 `Bitmap`（BoundedRead 32MB 封顶 / inJustDecodeBounds / sampleSize 2 幂 / 失败 null fail-soft） |
| `app/.../HarnessApp.kt` / `AppScaffold.kt` | 根组合 collect uri + LaunchedEffect 解码 + provide `LocalWallpaperImage`；兜底 `GlassWallpaper(backgroundImage = LocalWallpaperImage.current)`；app KDoc 压缩腾行（终态 1598/1600） |
| `feature-settings/.../WallpaperRows.kt`（新） | 外观组两行：自定义壁纸（SAF + 持久权限）/ 恢复默认（仅已设时） |
| `feature-settings/.../SettingsScreen.kt` | 外观组接 `WallpaperRows`；`SettingsHeader(frozen=)` 传 `ProgressiveVeil(frozen=)`；`EndpointsCard` 外提守 G11；新参 `wallpaperUri`/`onPickWallpaper`/`onClearWallpaper` |
| `feature-settings/.../SettingsRoute.kt` / `SettingsViewModel.kt` / `strings.xml` | 回显/写盘接线；5 条壁纸文案资源 |
| 测试 | `OverlayBlurMathTest` +2 / `DrawerRevealTest` +3 / `LiquidDrawerShellTest` +1 / `WallpaperDecoderTest` +2（新）/ `WallpaperWiringTest` +3（新）/ `SettingsRepositoryPersistenceTest` +1；`GlassSplitStructureTest`、`LiquidDrawerShellTest` 既有用例扩断言（±0 @Test） |
| `build.yml` | `EXPECTED_TESTS '1318'`、`CURRENT_WAVE '135'`、`RECONCILE_SPEC_SHA` 同笔 |
| `docs/w105-dispatch.md` | W134 收尾批双 run 补登（主批首笔） |

## 三、真机行使计划（g5）

1. 状态栏中段对比度：p≈0.63 保持帧 → 右侧背景众数 × 白图标像素对比（目标 ≥4.5:1）。
2. 汇聚可见窗：p≈0.25 / 0.40 / 0.507 / 0.63 四帧（motionevent 保持手势）→ 胶囊收窄、终点整枚可见、被盖边界。
3. 设置页自定义壁纸：外观组默认态 → SAF 选图（1080×2400 测试图）→ 已应用回显 + 像素 → force-stop 重启持久 → 恢复默认。
4. 设置页滚动 / 抽屉慢拖 gfxinfo 原件入仓。

## 四、边界与守恒

- 0 新增模块 / 0 新增 Gradle 依赖 / 0 scripts/** 改动 / 0 新 CI job；`TOTAL_LINE_CAP 49999` 不动。
- ⓓ/ⓒ 维持：V6 染色滑条域三选一（第四波催办，仍不代裁）｜N3 抽屉色温（第六波）｜N5 末卡渐隐带｜V4 胶囊截断｜V7 开关玻璃底｜发送键对比度（用户已裁决维持）｜SandboxFilesScreen 同型违规（用户裁决「后面再修」）｜output/C.md、D.md 移出 + w132c 并入（证据治理专项 ⓒ）｜OverlayDialogCaptureTest 扫描器（ⓒ）｜设置页 O2/O3（本波补数据，呈字面）。
- 隐私：本波 8 张截图全部裁切/马赛克脱敏（端点副标题马赛克）；不回灌整段 logcat；设备 serial / 型号不入文档；壁纸 uri 不入日志。

## 五、收尾契约（新方式）

- `evidence/raw/w135/index.md` 五段形态；`code_tree` 主批 pending → 收尾批回填；`final_evidence_tree` 恒 pending 由下一波承接。
- `numbers.json` 8 指标 × 5 载体 = 40 targets；`RECONCILE_SPEC_SHA` 随波重算；spec-w135 资产主批前上传 release（verify_spec_truth 仓外真值源）。verify 终态 manifests=78 rows=1057。
- 主批（代码 + 判据 + 证据 + 文档 + build.yml 常量 + 补登 W134 收尾双 run）→ 收尾批（code_tree 回填 + 主批双 run 登记 + 终态绿纸 + spec 资产替换）。
- 常驻：零销账、零新增挂账号；累计 ≥70% 口径 / 隐私历史重写 / 销账三件套 / A–E 核销维持待字面。
