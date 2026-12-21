# W134 派单卡 — 五份外审核实修复波（条带底缘渐隐 / 汇聚可见窗+胶囊融合 / 手势方向锁+排除区拆分+状态栏 scrim / 遗留判据 + 真机复验 + 推送 CI）

> **波次定性**：用户字面「读取记忆及上波 handoff 交接文档……现在深度分析外审报告（五份）并核实是否需要修复；老规矩进行本地功能 adb 调试（工作空间里编译工具），推仓库及 CI 构建」。老规矩本地编译 + 真机 adb 视觉行使 + 推送 CI。
> **BASE = `2e13e24`（W133 收尾批 / 最终证据树）**；W133 收尾批双 run（Build `50252744403` / Secret `50252744462`，均 success，`created` 2026-12-18T07:59:51Z）本波主批首笔补登 w105 §五。
> 终态 **47247/49999（余 2752）**；`@Test` 1306（+10）；`fulltest` **1306/0/0/0**；selftest **52/52 PASS**（独占）；w46 三路 0（scanned=2342）；APK **72079748** B；Python 单测 **203** 条；功能占比 **173/348 = 49.7%** ⚠️。

## 〇、常驻八件表（权威面 = 本表 = 验收物 §二 = 交接 §五 = 台账 W134 段）

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数硬顶 | **49999（第四次扩容延续）** | **47247/49999（余 2752）**；相对 BASE 新增 +348 / 删除 −66；app 1598/1600（余 2）、feature-chat 3516/3520（余 4）、core-design 9878/12600、core-design-liquid 4377/4400（余 23）、core-overlay 880/900（余 20）、feature-settings 3325/3500；不结转、触顶只拆不拓 |
| 2 | tip run 递归死结 | 契约㉒ 三分支 | W133 收尾批 `2e13e24` 双 run（Build `50252744403` / Secret `50252744462`）本波主批首笔补登；本波收尾批含 evidence ⇒ 主批 tip 双 run 由收尾批同波登记 |
| 3 | 销账三件套 | 呈字面、不代裁 | 维持挂账、零销账 |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；本波补脱敏：W133 两张截图（chat_bubbles / converge_mid1 端点副标题残字）从原图重盖马赛克 + MANIFEST_w133 重生成复验 rc=0 |
| 5 | 分支隔离新语义（A5） | 呈字面、不代裁 | 未动 |
| 6 | g6 纸 head↔树绑定 | ⑩ attestation + 仓外真值源延续 | 主批 g6 head=BASE `2e13e24`、无 commit 行；收尾批回填主批 sha；收尾批 CI 全量对账 |
| 7 | 方向 2 剩余口径 | 本波实算 | 功能占比 **173/348 = 49.7%** ⚠️（<70%：判据 + KDoc 密集；逐波如实登记）；累计 ⚠️ 待字面 |
| 8 | UI 大改放行门禁 | 用户字面显式（暂时）越过（ⓐ 形态登记，非清账） | 不涉放宽；A–E 核销状态不变 |

## 一、五报告逐条核实与裁决表

### 1.1 主裁决表（报告出处 / 核实 / 本波修? / 方案 / 判据）

| 项 | 报告 | 核实 | 本波 | 方案 | 判据 |
|---|---|---|---|---|---|
| 条带底缘硬切亮线 | R1 P2-1 / R2 P2（图）/ R3 §一 | ✅ 成立（W133 的「未复现」结论被 13 行均值稀释：按 296-304 vs 306-10 复算 Δ≈6.8，x=520 台阶 +20） | **修** | `OverlayBackdropBlur` 条带重绘改 saveLayer + 纵向梯度 DST_IN：渐隐区上方全清晰、底部 12dp 线性让位给缩略图，底缘无硬切；`bandFadeAlpha` 纯函数 | `OverlayBlurMathTest` +2（端点/单调/退化不除零）+ 真机带底缘逐行梯度实测 |
| 汇聚可见窗不可达 + 非单一胶囊 | R3 P1-1 / R4 P1-1 | ✅ 成立（可见窗 p≈0.55，线性映射到 p=1 才融合；p=1 三段仅中心对齐、宽度不一、alpha 地板 0.15） | **修** | `revealConvergeProgress`（p/0.55 可见窗映射）+ `revealConvergeFadeOut`（nav/actions 收束点前淡出）+ `revealTopBarGeometry`（布局算式纯函数）；标题段不再消隐（胶囊 = 终态可见物）、标题文字 `drawerRevealContentFade` 渐隐；终态 = 56dp 居中小胶囊 | `DrawerRevealTest` +4（可见窗映射 / p=0 等价旧 Row 逐项 / 可见窗终点三段中心重合+titleW=融合宽 / 淡出端点单调）+ 真机汇聚帧 |
| 手势方向锁缺失 | R4 P2-2 | ✅ 成立（`slopAccum += dx` 只看横向累计，斜向缓慢滚动过 slop 即误触并打断内容滚动） | **修** | `drawerDragDirectionLocked(dxAccum, dyAccum, touchSlop)`：|dx| 越 slop 且严格 > |dy| 才起拖；纵向主导放弃手势（未消费 ⇒ 列表照常滚） | `LiquidDrawerShellTest` +1（横向/纵向/等量/未越 slop 八例）+ 真机斜向滚动回归 |
| 排除区/起拖带耦合 + 排除未生效 | R1 P3-1 / R4 P2-4 | ✅ 成立（全高 64dp 申报被平台 ~200dp 上限静默钳掉；W133 真机中段 down.x=30 仍被截走；注释/判据按「已排除」措辞失实） | **修** | 排除区收窄到顶部 200dp 矩形（诚实形态）；KDoc/测试措辞改为「效果随系统而异，主修复 = 按下点判据 + 64dp 带」 | `LiquidDrawerShellTest` 源码钉同步（GESTURE_EXCLUSION_HEIGHT）+ 真机 top/mid 两处 down.x=30 对照 |
| 64dp 带宽无判据 | R1 P3-2 | ✅ 成立（变异 40dp 全绿） | **修** | `EDGE_SWIPE_WIDTH` 改 internal；`edgeSwipeUsablePx(edgeSwipePx, systemGesturePx)` 纯函数 | `LiquidDrawerShellTest` +1（64−24=40 ≥40；负控 40dp→16 <40） |
| 汇聚接线无行为判据 | R1 P3-3 / R3 P2-2 | ✅ 成立（变异 p=0f 全绿；形态钉退化成全文件 contains） | **修** | 布局算式抽 `revealTopBarGeometry` 纯函数；`RevealTopBarRow` 只做「量+调它+place」；`GlassSplitStructureTest` 形态钉收回函数区间 | `DrawerRevealTest` 几何三态 + `GlassSplitStructureTest` 区间钉（revealTopBarGeometry / convergeFade=true / drawerRevealContentFade） |
| 汇聚 p 标注与几何不符 | R1 P3-4 / R2 P3 | ✅ 成立（mid1 实为 ≈0.37、mid2 ≈0.54，纸面 0.30/0.43） | **登记订正** | 旧锁件不回改（W131 57%→66.3% 同款先例）；订正值记本波文档与台账 | 文档订正（无代码） |
| inflate 预算判据空转 | R1 P3-5 | ✅ 成立（`GlassGlowCallSitesTest` 全仓零命中（仅注释引用）；变异改回节点尺寸全绿） | **修** | `GlassLayerBudgetInflateTest` 补 `ShadowModifier` 源码形态钉（`allows(size.width + padX, size.height + padY)`）；删虚假注释 | `GlassLayerBudgetInflateTest` +1（形态钉 + v1 形态负控） |
| W132 四条 P3 遗留 | R1 P3-6 | 部分成立 | **修一 / 登记三** | GlassTintPairTest 禁用态补三端（修）；`output/C.md`、`D.md` 移出 + `w132c` 并入 w132 清单 = 证据治理专项（击穿已锁 MANIFEST 行风险，ⓒ 待专项）；OverlayDialogCaptureTest 扫描器 lambda 外中转（ⓒ） | 禁用态三端断言（既有用例扩断言） |
| 状态栏右侧白图标 1.82:1 | R2 P2（遗留，W132 P2-3） | ✅ 成立（三波截图同帧命中：右侧露带 (187,183,173) 上白图标 (244,244,243) = 1.82:1） | **修** | 抽屉 scrim 之上加状态栏区加深渐变（实色 statusBar + 12dp 渐隐；面板画在其后 ⇒ 只加深右侧露带）；`DRAWER_STATUS_BAR_SCRIM_ALPHA = 0.5f` | `LiquidDrawerShellTest` +1（WCAG 复合：scrim 后 ≥4.5:1；旧态 1.82 负控）+ 真机 drawer_open 帧实测 |
| 汇聚性能面（layout 每帧重排） | R4 P2-3 | ⚠️ 代码语义成立（零重组 ≠ 零重测量；Text 每帧重排） | **登记 + 真机量化** | 不改实现（可见窗映射后 q 更早到 1，重排窗口反而缩短）；真机 gfxinfo 慢拖对照如实登记 | g5 gfxinfo 实测（本波） |
| C 条带性能面（drawContent 绕开 W89 优化） | R3 P2-1 | ⚠️ 代码语义成立（clipRect 不减遍历成本） | **登记 + 真机量化** | 渐隐实现保持单次 drawContent 重放（次数与 W133 持平）；真机 gfxinfo 对照 | g5 gfxinfo 实测（本波） |
| CapPresets 守卫链差一格 | R3 P2-3 | ✅ 成立（JVM 判据未覆盖 onPickCap→guard→writeCap 生产链） | **真机行使** | 真机选 192K/256K 档 + 重进复读 | g5 档位选档节 |
| 染色 alpha 滑条域（V6，第三波催办） | README 线 V6（P2） | ✅ 成立（判据域 1.0 档 vs 运行时滑条全域；0.9 档 3.97/3.98 双破 4.5） | **ⓓ 不代裁** | 三选项（染色件同跳 intensity / 判据按滑条域验算 / 滑条 <1 钳上限）均涉产品行为变更，呈用户裁决 | 无（待字面） |
| 抽屉色温 / 末卡渐隐带 / 胶囊截断 / 开关玻璃底 / 发送键对比度 | README 线 N3/N5/V4/V7 + R2 P3 | 延续/新观察 | **ⓓ/ⓒ 维持** | N3 第五波、N5 权衡、V4 三选一、V7 观感级、发送键用户已裁决维持 | 无（登记） |
| 合并拓扑 / 证据目录残留 | README 线 V8 | 流程观察 | **ⓒ 登记** | 下波统一；w132c 归档口径随证据治理专项 | 无 |

### 1.2 反证与如实订正

- R1「`EDGE_SWIPE_WIDTH` 40dp 变异全绿」复核成立——本波 `edgeSwipeUsablePx` 判据落地后该变异必红（16dp < 40dp 阈值）。
- R1「`RevealTopBarRow` p=0 全绿变异」复核成立——本波几何三态判据落地后，p=0 等价旧 Row 由 JVM 逐项断言。
- R2 P2「条带 5px 亮带」与 R4 P3-4「带底缘差 0.067 未复现」结论相反——以 R1 的逐行复算（296-304 vs 306-310 = 201.1 vs 207.9）+ 本波真机复测为准；R4 的 13 行窗口同样把亮线均值稀释。
- W133 两张截图端点副标题残字（R4 P2-V2）：从原图重盖马赛克（chat_bubbles 副标题 y228-270 / converge_mid1 y190-245），MANIFEST_w133 两行 sha 重算，verify rc=0。

## 二、改动清单（文件域）

| 文件 | 改动 |
|---|---|
| `core-design/.../OverlayBackdropBlur.kt` | 条带重绘 saveLayer + 渐变 DST_IN 渐隐；`TOP_BAR_BAND_FADE_DP` / `bandFadeAlpha`；`repaintTopBarBand` 抽取（G11） |
| `core-design/.../DrawerReveal.kt` | `DRAWER_REVEAL_CONVERGE_WINDOW_P` / `DRAWER_REVEAL_CONVERGE_FADE_START` / `revealConvergeProgress` / `revealConvergeFadeOut` / `RevealTopBarGeometry` / `revealTopBarGeometry` / `drawerReveal(convergeFade=)` / `drawerRevealContentFade` |
| `core-design/.../GlassTopBar.kt` | `RevealTopBarRow` 改调 `revealTopBarGeometry`；标题段去消隐（终态胶囊）；nav/actions `convergeFade = true`；标题文字 `drawerRevealContentFade` |
| `core-overlay/.../LiquidDrawerShell.kt` | `drawerDragDirectionLocked` 方向锁；`GESTURE_EXCLUSION_HEIGHT`（排除区收窄 200dp）；`EDGE_SWIPE_WIDTH` internal + `edgeSwipeUsablePx`；`DRAWER_STATUS_BAR_SCRIM_ALPHA` + `StatusBarScrimOverlay`；`syncDrawerStatusBarIcons` 抽取（G11） |
| 测试 | `OverlayBlurMathTest` +2 / `DrawerRevealTest` +4 / `LiquidDrawerShellTest` +3 / `GlassLayerBudgetInflateTest` +1；`GlassSplitStructureTest`、`GlassTintPairTest` 既有用例扩断言 |
| `build.yml` | `EXPECTED_TESTS '1306'`、`CURRENT_WAVE '134'` 同笔 |
| `evidence/raw/w133/` | 两张截图补脱敏 + MANIFEST_w133 两行重算（verify rc=0） |

## 三、真机行使计划（g5）

1. 条带底缘渐隐：有内容对话页 + 抽屉中段截图 → 逐行梯度实测（判据：渐隐区内最大行间 Δ 显著低于硬切阈值，无 5px 亮线）。
2. 汇聚可见窗：p≈0.2 / 0.4 / 0.55 三帧 → 胶囊收窄可见、actions 淡出、终态 56dp 居中胶囊（可见窗内完成）。
3. 斜向滚动回归：左缘斜向滚动列表 → 抽屉不误触、列表照常滚。
4. 左缘手势回归：x=80/100/150 开抽屉；x=30 归系统（预期）；排除区 top（y≈100）vs mid（y≈1200）两处 down.x=30 对照。
5. 状态栏对比度：抽屉全开截图 → 右侧露带白图标对比度实测 ≥4.5:1。
6. 档位守卫链：选 192K/256K → 重进复读（P2-3 补格）。
7. gfxinfo：抽屉慢拖 10s → janky% 对照（条带重绘 + 汇聚 layout 成本量化，如实登记）。

## 四、边界与守恒

- 0 新增模块 / 0 新增 Gradle 依赖 / 0 scripts/** 改动；`TOTAL_LINE_CAP 49999` 不动。
- ⓓ/ⓒ 维持：V6 滑条域三选一（第三波催办，本波仍不代裁）｜N3 抽屉色温（第五波）｜N5 末卡渐隐带｜V4 胶囊截断｜V7 开关玻璃底｜发送键对比度（用户已裁决维持）｜SandboxFilesScreen 同型违规（用户裁决「后面再修」）｜output/C.md、D.md 移出 + w132c 并入（证据治理专项，ⓒ）｜OverlayDialogCaptureTest 扫描器（ⓒ）。
- 隐私：本波截图全部裁切/马赛克脱敏（端点列表行 / 顶栏胶囊副标题 / 端点编辑页表单字段不入仓）；不回灌整段 logcat；设备 serial / 型号不入文档。

## 五、收尾契约（新方式）

- `evidence/raw/w134/index.md` 五段形态；`code_tree` 主批 pending → 收尾批回填；`final_evidence_tree` 恒 pending 由下一波承接。
- `numbers.json` 8 指标 × 5 载体 = 40 targets；`RECONCILE_SPEC_SHA` 随波重算；spec-w134 资产主批前上传 release（verify_spec_truth 仓外真值源）。verify 终态 manifests=77 rows=1036。
- 主批（代码 + 判据 + 证据 + 文档 + build.yml 常量 + 补登 W133 收尾双 run）→ 收尾批（code_tree 回填 + 主批双 run 登记 + 终态绿纸 + spec 资产替换）。
- 常驻：零销账、零新增挂账号；累计 ≥70% 口径 / 隐私历史重写 / 销账三件套 / A–E 核销维持待字面。
