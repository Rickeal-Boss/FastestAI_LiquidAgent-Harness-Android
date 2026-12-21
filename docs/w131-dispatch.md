# W131 派单卡 — 外审修复波（W128–W130 六份外审逐条核实 + P1/P2 修复 + 判据 + 真机复验）

> **波次定性**：用户字面「现在深度分析外审报告 @（六份）并核实是否需要修复；老规矩进行本地功能 adb 调试（工作空间里编译工具），推仓库及 CI 构建。老方法 adb 用工作空间绝对路径；按往常回灌脱敏截图与 deviceLogTail，不回灌整段 logcat，不回灌凭据/未打码账号字段。收尾契约验收物按照新方式」。
> **BASE = `535e83d`（W130 收尾批 / 最终证据树）**；W130 收尾批双 run（Build `49974814058` / Secret `49974814063`）本波主批首笔补登 w105 §五。
> 终态 **46331/49999（余 3668）**；`@Test` 1247 → **1252**（+5），Python 单测 **203** 条；功能占比 **76/206 = 36.9%** ⚠️（修复波判据/KDoc 密集，≥70% 核算周期 ⓓ 待字面）。

## 〇、常驻八件表（权威面 = 本表 = 验收物 §二 = 交接 §五 = 台账 W131 段）

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数硬顶 | **49999（第四次扩容）** | **46331/49999（余 3668）**；app 1599/1600、core-design 9169/12600、core-design-liquid 4343/4400、core-overlay 745/900、feature-chat 3477/3520、feature-settings 3325/3500、core-chat-state 1417/1500；相对 BASE 净增 +112（新增 +206 / 删除 −94）；app 曾触顶 1600，按 W130/E 先例 KDoc 压缩腾行（未调上限）；不结转、触顶只拆不拓纪律延续 |
| 2 | tip run 递归死结 | 契约㉒ 三分支 | W130 收尾批 `535e83d` 双 run（Build `49974814058` success / Secret `49974814063` success）本波主批首笔补登；本波收尾批含 evidence ⇒ 主批 tip 双 run 由本波收尾批同波登记 |
| 3 | 销账三件套 | 呈字面、不代裁 | 维持挂账、零销账 |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；截图 9 张裁切脱敏入仓（端点行/顶栏端点副标题马赛克；端点管理列表页与编辑页表单字段未入仓） |
| 5 | 分支隔离新语义（A5） | 呈字面、不代裁 | 未动 |
| 6 | g6 纸 head↔树绑定 | ⑩ attestation + 仓外真值源延续 | 主批 g6 head = BASE = `535e83d`、commit = pending；收尾批回填主批 sha；收尾批 CI 全量对账 |
| 7 | 方向 2 剩余口径 | 修复波实算 | 本波新增行功能占比 **76/206 = 36.9%** ⚠️（<70%：每个修复点/判据按仓规携带 KDoc 论证——逐行居中算式、坞展开来源判别、禁用态对比度算式等；逐波登记不掩盖）；累计口径 ⚠️ 待字面 |
| 8 | UI 大改放行门禁 | 用户字面显式（暂时）越过（2026-12-16 ⓐ 形态登记，非清账） | 本波为修复波（含设置页视觉修复）；A–E 核销状态不变 |

## 一、外审六份逐条核实与处置（P1/P2 全修，P3 修快赢 + 如实登记）

> 外审输入：图片UI视觉审查（P1=2/P2=4/P3=4）、莫斯线（N1–N4）、入仓图片审查（P2×4/P3×6）、现状审查忽略治理层（P1-1 延续 + P2×3 + P3×9）、图片UI复核（P1×1/P2×4/P3×3）、深度审查报告（P2×3/P3×6）。逐条核实结论与处置：

| 级别 | 外审项 | 核实结论 | 本波处置 |
|---|---|---|---|
| P1 | 设置页折叠标题与滚动内容叠影（三份图审 + 莫斯 N1 一致） | ✅ 实锤：`SettingsHeader` 只有 ProgressiveVeil（24dp 模糊 + 0.16 白罩，「轮廓在、仍可辨」），标题 `titleGlass=false` 无实底 | **修复**：新增 `WallpaperFade(VeilEdge.Top)` 壁纸同色实底渐隐（照片壁纸时不发射），折叠标题不再压字；真机 `shot_w131_settings_scrolled` 复验 |
| P1 | 设置页底部「坞按钮遮挡 + veil 糊字」（图审 P1-1 / 深审 P2-3 / 入仓 P2-3 / 莫斯 N2） | ✅ 实锤：列表只有末尾 padding、中段正文从钮下穿过；56dp 钮压「外观」卡首字 | **修复**：`WallpaperFade(VeilEdge.Bottom)` 底部坞带实底渐隐（正文进坞带前淡出）+ 列表底垫 24→32dp；真机 `shot_w131_settings_bottom` 复验 |
| P2 | 设置页 0f 标题不居中（中心 361≠540；深审 P2-2 / 复核 P2 / 入仓 P2-4） | ✅ 实锤：`titleCollapseLayout` 整列居中 + 列内 `Alignment.Start`，短行挂列左缘 | **修复**：逐行偏移 `collapseLineShift`（每行按自身宽度算 `(maxW−w)×0.5×(1−p)`），0f 行内居中、1f 左对齐；真机 `shot_w131_settings_top` 复测中心 ≈540 |
| P2 | 设置页副标题仍列「上下文」（图审 P2-1） | ✅ 实锤：W129 删了 ContextCard，副标题枚举没同步 | **修复**：`settings_subtitle` → 「端点 · 外观 · 关于」 |
| P2 | 染色按钮禁用态对比度塌陷（浅 4.29 / 深 2.66；深审 P2-1） | ✅ 实锤：`intensity=0.6` 填充褪色 + 内容色走 `onGlassSubtle`，深色连 3:1 都不到 | **修复**：禁用染色按钮内容色改走 `onGlass`（浅=墨字/深=白字）；实算六组 7.45/9.91/7.04（浅）、5.62/4.70/5.69（深）全档 ≥4.5；抽 `GLASS_TINT_DISABLED_INTENSITY` 常量单源；真机像素实测填充 #82A3E7 / 文字 #10121A |
| P2 | 坞自动展开：dockActive 门压掉动画窗内返回、reduceMotion 下选完即收被抵消（现状 P2-1 / 深审 P3-1） | ✅ 实锤（订正外审射程）：返回键在收起动画窗内被坞 BackHandler 拦截，真实竞态窗 ≈1 帧（非 180ms）；reduceMotion 路径 `snapTo` 无动画窗 ⇒ `dockActive` 恒 false，「选完即收」确实会被抵消 | **修复**：① `DockAutoExpandOnSwitch` 改**来源判别**（`previousDockTarget && !dockTarget` = 坞内点选收起不重开；其余切换照常展开）——同时修掉 reduceMotion 竞态；② 返回路径显式补展开 `shouldExpandDockOnBack`（验收链「设置页系统返回 ⇒ 对话页 + 坞自动展开」的显式实现）；判据 +3（2 行为 + 1 形态钉） |
| P2 | 抽屉全开状态栏黑图标压深面板 3.33:1（复核 #5 / 图审 P3-4） | ✅ 实锤（截图目视 + 像素） | **修复**：`LiquidDrawerShell` 内 `LaunchedEffect(isOpen, darkTheme)` 切 `APPEARANCE_LIGHT_STATUS_BARS`（minSdk 31 框架 API，零新依赖）；真机 `shot_w131_drawer_open` 复验白图标 |
| P2 | H 线消隐「中段帧=常态帧」证据不符（入仓 P2-1 / 图审 P2-3 / 复核 #8） | ✅ 实锤：W130 中段帧确实落在 p≈0（reveal ≤ 0.12 时标题段进度 0），图不能支撑主张 | **补证**：本波长按拖拽 40% 处捕获 `shot_w131_reveal_mid`——顶栏三段错峰模糊可见（标题段强于 actions 段）；W130 锁件证据不回改，本帧为独立新证 |
| P2 | E 线 1:1 平移联系表无中段（入仓 P2-2 / 现状 P2-2） | ✅ 实锤：0.5s/帧 screencap 慢于 400ms 转场，24 帧只有一次硬跳变 | **补证**：本波页签切换后 ~180ms 捕获 `shot_w131_transition_mid`——两页同速拼接缝在屏宽 ~57% 处、无交叉淡入 |
| P2 | 坞展开中段矩形硬边亮区（复核 #4） | ⚠️ 部分实锤（W129 帧上存在；终态无）；本波 motionevent 长拖复验未复现 | **保留 ⚠️**：待后续中段帧复核，不盲修（如实登记） |
| P2 | 顶栏标题胶囊截断「LiquidHar…」（图审 P2-2 / 复核 #7 / 莫斯 N4） | ✅ 实锤（三波延续）；但属设计取舍（4 键争宽 + 胶囊即端点入口） | **ⓓ 待字面**：缩字号自动适配 / 缩短品牌 / 收纳按钮三选一，不代裁 |
| P2 | 预设档差异弱 + 染色跳过 alphaK（图审 P2-4） | ✅ 属实但为 W132 用户裁决（「彩色的是玻璃，不是塑料」+ alphaK² 有意二次乘算） | **维持设计**：alphaK² 注释标明「有意」；差异弱为调参项 ⓓ；补 `shot_w131_preset_balanced` 均衡档对照 |
| P3 | LiquidDialog 注释 0.8 与实现 0.9 不一致（深审 P3-5） | ✅ 实锤 | **修复**：注释订正 0.9 + `GlassConfig.overlayOpacity` KDoc 注明「对话框另有 0.9 保底」 |
| P3 | LiquidTabLayers alphaK² 双源（深审 P3-4） | ✅ 属实（有意二次乘算） | **修复**：两处注释标明「二次乘算为有意」+ 风险说明 |
| P3 | TiltTransition KDoc 漂移（现状 P3-2） | ✅ 实锤（slide 改 400ms、fade 全删） | **修复**：KDoc 对齐实况（tilt 300ms 在平移前 3/4 收敛） |
| P3 | revealElementProgress count≥9 边界（现状 P3-1） | ✅ 实锤（span 托底 ⇒ count≥9 末段到不了 1；现役 count=3 安全） | **修复**：KDoc 限定 count≤8 + 判据钉 count=9/10 真实边界 |
| P3 | pop 方向判据只验源码形态（深审 P3-2：变异 `* -dir` 仍绿） | ✅ 实锤（本次实跑复现） | **修复**：抽 `slideOffsetPx` 纯函数，新增行为判据 `popOffsetsMirrorPushForSameRoutePair`（push/pop 符号镜像断言，符号反转必红） |
| P3 | 坍展开中段双气泡残影（复核 #6 / 图审 P3-2） | ✅ 实锤（cross-fade ~100ms 双影） | **修复**：按钮淡出提前到 progress 0.5 前完成（`alpha=(1−progress)×2` 钳 1），残影窗口 ~180ms→~90ms |
| P3 | G 线染色判据只覆盖启用态 / 调用点语义表（深审 P3-3 / 现状 P2-3） | ✅ 属实 | **部分修复**：禁用态复合判据已补（本波 P2 项）；调用点语义表升级列 ⓒ 挂账 |
| P3 | 冷启恢复自动展开一次（深审 P3-1 问题3） | ✅ 属实（首帧 route 未解析 → CHAT→SETTINGS 伪切换）；影响仅冷启首帧一次 blob 展开 | **⚠️ 登记**（外观级，与竞态修复解耦，待后续波） |
| P3 | G 线 15 处染色逐处正控缺（入仓 P3-3 / 现状 P2-3） | ✅ 属实（仅 2 处入仓正控） | **部分补证**：本波真机补禁用态 + 删除键（Danger 启用）像素正控；其余逐色相轮巡仍 ⓒ |
| P3 | W125 身份挂起窗口（现状 P1-1 延续） | ✅ 延续挂账（本波 56→11 文件净差异不含 core-chat-state/core-data） | **维持挂账**（销账权用户） |
| P3 | SpringSize 零挂接 / skill 面板点外收起正控 / 手感数值判据（现状 P3-4/5/6） | ✅ 延续 | **⚠️ 登记**（验证链欠账，不阻塞） |
| P3 | W131/W132 注释波号（深审 P3-6 / 现状 P3-8） | ✅ 属实（线编号惯例）；本波即 W131 ⇒ W131 注释自然对齐，W132 为探路件编号 | **登记不改写**（19 处注释改写 = 噪音 diff） |
| P3 | 发送键对比度 1.9:1（图审 P3-1） | ✅ 属实；用户 G 线裁决 2 明文「维持现状」 | **不修**（用户裁决） |
| P3 | 页签坞指示胶囊未随染色统一（图审 P3-3） | ✅ 属实（不在 15 调用点射程） | **ⓓ 待字面** |

## 二、改动清单

| 面 | 项 | 落点 | 判据 |
|---|---|---|---|
| 设置页 P1×2 | 顶部/底部壁纸同色渐隐 + 底垫 32dp | `SettingsScreen.kt`（`WallpaperFade` 新私有组件） | 真机截图 ×3 |
| 设置页 P2 | 副标题删「上下文」 | `strings.xml` | `SettingsContractTest` 负控沿用 |
| 顶栏 P2 | 折叠标题逐行居中 | `GlassTopBar.kt`（`collapseLineShift` 替换整列 `titleCollapseLayout`） | 真机像素中心 ≈540；`GlassSplitStructureTest` 结构锚沿用 |
| 染色 P2 | 禁用态内容色 onGlass + 强度常量单源 | `GlassButton` / `GlassIconButton` / `LiquidGlassModifier` | `GlassTintPairTest.disabledTintedFillCompositeContrastMeetsAa`（6 组 ≥4.5） |
| 坞展开 P2 | 来源判别 + 返回补展开 | `AppNavigation.kt`（`DockAutoExpandOnSwitch` 重写 + `shouldExpandDockOnBack`） / `AppScaffold.kt` | `DockAutoExpandTest` +2（行为 + 接线形态钉） |
| 抽屉 P2 | 状态栏图标随开合切换 | `LiquidDrawerShell.kt`（框架 `WindowInsetsController`） | 真机 `shot_w131_drawer_open` |
| pop 方向 P3 | `slideOffsetPx` 纯函数 + 符号行为判据 | `AppNavHost.kt` / `AppNavigationTest` | `popOffsetsMirrorPushForSameRoutePair` |
| H 线 P3 | count≥9 边界 KDoc + 判据 | `DrawerReveal.kt` / `DrawerRevealTest` | `revealElementProgressCountNineBoundaryIsHonest` |
| 注释收口 P3 | LiquidDialog 0.9 / alphaK² 有意 / TiltTransition 漂移 | `LiquidDialog.kt` / `GlassConfig.kt` / `LiquidTabLayers.kt` / `TiltTransition.kt` | 无行为变化（注释/常量单源） |
| 坞残影 P3 | 按钮淡出提前 | `TabDockHost.kt` | `TabDockHostGeometryTest` 锚随形更新 |
| 常量 | `EXPECTED_TESTS '1252'`、`CURRENT_WAVE '131'`、`RECONCILE_SPEC_SHA` 随 numbers.json 更新 | `.github/workflows/build.yml` | CI 对账 |

## 三、本地 adb 调试与真机复验

- 构建：`bash scripts/localbuild.sh :app:assembleDebug` ⇒ APK **71160304** B `25e1ecb752a3cd6d7e90ed34f15ccba6ef3177e5df6d0d94eaf489a619019b81`；`pm path` → `exec-out cat` sha256 与本地逐字节一致。
- 复验链：设置页三态（顶/滚/底）→ 抽屉全开状态栏 → 选完即收 + 返回自动展开 → 端点编辑禁用态像素采样 → 均衡档 → H 线长拖中段 → E 线转场中段。
- 截图 9 张入仓（端点行/顶栏端点副标题马赛克；端点管理列表页与编辑页表单字段未入仓）。

## 四、闸门与证据（`evidence/raw/w131/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；**46331/49999（余 3668）** | `g1` |
| fulltest | **1252/0/0/0**（EXPECTED_TESTS '1252' 同笔；+5） | `g3` |
| selftest | **52/52 PASS**（独占；head=BASE 工作树直跑） | `g6` |
| 编译/装机 | BUILD SUCCESSFUL；APK **71160304** B；`25e1ecb752a3cd6d7e90ed34f15ccba6ef3177e5df6d0d94eaf489a619019b81`；装机逐字节一致 | `g4` |
| w55 / w46 | 22 认领持平；三路 0（scanned=2264） | `g2` / `g7` |
| verify | manifests=73 rows=972 rc=0（W131 MANIFEST 19 rows 入链；终态绿纸随收尾批） | `verify` |
| Python | **203** 条 | `g10` |
| 功能占比 | **76/206 = 36.9%** ⚠️（修复波 KDoc 密集件；逐波如实登记） | `g9` |
| 真机 | 9 张裁切脱敏截图 + journal 尾 6 行 + 行使清单 + 未捕到如实 | `g5` |

## 五、收尾契约（新方式）

- `evidence/raw/w131/index.md` 五段形态（① 基线 ② 增量 ③ 已裁决常量与判据谱系 ④ 证据与制品 ⑤ 外审/用户意见回执）；`code_tree` 主批 pending → 收尾批回填；`final_evidence_tree` 恒 pending 由下一波承接。
- `numbers.json` 8 指标 × 5 载体 = 40 targets；`RECONCILE_SPEC_SHA` 随波重算；spec-w131 资产主批前上传 release（verify_spec_truth 仓外真值源）。
- 主批（代码 + 证据 + 文档 + build.yml 常量 + spec 资产）→ 收尾批（code_tree 回填 + 主批双 run 登记 + 终态绿纸）。
