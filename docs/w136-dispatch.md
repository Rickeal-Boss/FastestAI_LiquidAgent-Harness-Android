# W136 派单卡 — 五份外审核实修复波 + 探路件待裁项落地（照片态护读 / 状态机 / O1 收口）

> **波次定性**：用户字面「读取记忆及上波 handoff 交接文档……现在启动下一波，对刚才的报告（五份）全面分析及核实是否需要处理；然后执行分支探路的内容；老规矩进行本地功能 adb 调试（工作空间里编译工具），UI 可边视觉看边继续改准确；老规矩推仓库及 CI 构建」。
> **BASE = `d22828f`（W135 收尾批 / 最终证据树）**；W135 收尾批双 run（Build `50322363697` / Secret `50322364095`，均 success，`created` 2026-12-18T15:05:07Z / 15:05:06Z，公开 API 实取）本波主批首笔补登 w105 §五。
> 终态 **47538/49999（余 2461）**；`@Test` 1328（+10）；`fulltest` **1328/0/0/0**；selftest **52/52 PASS**（独占）；w46 三路 0（scanned=2381）；APK **71220796** B；Python 单测 **203** 条；功能占比 52/106 = **49.1%** ⚠️。

## 〇、常驻八件表（权威面 = 本表 = 验收物 §二 = 交接 §五 = 台账 W136 段）

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数硬顶 | **49999（第四次扩容延续）** | **47538/49999（余 2461）**；相对 BASE 新增 +106 / 删除 −34 / 净 +72；app 1598/1600（余 2，HarnessApp KDoc 再压腾行）、feature-chat 3516/3520（余 4）、core-design 10003/12600、core-design-liquid 4377/4400（余 23）、core-overlay 883/900、feature-settings 3452/3500、core-data 3717/4500；不结转、触顶只拆不拓（未调上限） |
| 2 | tip run 递归死结 | 契约㉒ 三分支 | W135 收尾批 `d22828f` 双 run 本波主批首笔补登；本波收尾批含 evidence ⇒ 主批 tip 双 run 由收尾批同波登记；收尾批 tip 由下一波首笔补登 |
| 3 | 销账三件套 | 呈字面、不代裁 | 维持挂账、零销账（本波新增 ⓒ 三条见 §四） |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；本波 8 张截图全部马赛克脱敏入仓（端点副标题马赛克）；设备型号/serial 不入纸 |
| 5 | 分支隔离新语义（A5） | 呈字面、不代裁 | 未动 |
| 6 | g6 纸 head↔树绑定 | ⑩ attestation + 仓外真值源延续 | 主批 g6 head=BASE `d22828f`、无 commit 行；收尾批回填主批 sha；收尾批 CI 全量对账 |
| 7 | 方向 2 剩余口径 | 本波实算 | 功能占比 **52/106 = 49.1%** ⚠️（<70%：功能行 52 / KDoc 46 / 空行 8；护读 scrim 与状态机注释密度高，逐波如实登记）；累计 ⚠️ 待字面 |
| 8 | UI 大改放行门禁 | 用户字面显式（暂时）越过（ⓐ 形态登记，非清账） | 不涉放宽；A–E 核销状态不变 |

## 一、五份外审逐条核实与裁决表

审查对象 = W135（`7300ddd` + `66cbe42` + `d22828f`）。五份报告：R1「W134-W135两波审查-Android线」/ R2「W135功能与图片视觉审查」/ R3「W135_功能改造审查与入仓图片视觉审查」/ R4「W135-深度审查报告」/ R5「W135-图片UI复核」。

### 1.1 主裁决表（报告出处 / 核实 / 本波修? / 方案 / 判据）

| 项 | 报告 | 核实 | 本波 | 方案 | 判据 |
|---|---|---|---|---|---|
| 照片壁纸下 `WallpaperFade` 整体跳过（`if (LocalWallpaperImage.current != null) return`）⇒ W131 P1/P2 防叠印/防压字在新场景回归：标题残字、齿轮压字、空态文字 1.72~2.81:1、卡片文字 3.07~4.11:1 | R2 P2-2/P2-V1/P2-V2 / R3 P2-B / R4 P2-1 / R5 P2 | ✅ 成立（`SettingsScreen.kt` 早退实锤；W135 applied 帧标题区中灰占比 0.9015；`GlassWallpaper` KDoc「文字可读性交给照片本身」为旧假设，W135 后照片可由用户任选） | **修** | 三层护读：① `GlassWallpaper` 照片态叠主题感知垂直渐变 scrim（`wallpaperScrimEdgeAlpha/CenterAlpha`：浅 0.50/0.36、深 0.62/0.55，单源 wallpaperSolid）；② `WallpaperFade` 照片态以 plateau `WALLPAPER_FADE_PHOTO_ALPHA=0.72` 发射同一渐隐（恢复 W131 P1/P2）；③ `GlassEmptyState` 照片态实底护读带（浅 0.78 / 深 0.88） | `WallpaperScrimContrastTest`（新）6 条：WCAG 模型（极端条纹三色 + 黄圆，主文本 ≥4.5）+ alpha 钉值 + 源码形态钉（scrim 消费 / 垂直渐变 / 护读带）+ WallpaperFade plateau 钉；真机空态标题 **8.21:1**（W135 同位置 1.72~2.81）、标题区中灰占比 **0.0095**（W135 0.9015）、深色主题 **8.64~12.26:1** |
| 壁纸状态机缺「读取中」：`applied = LocalWallpaperImage.current != null` 派生 ⇒ 选图后解码窗口期确定性闪「无法读取所选图片，已回落默认壁纸」 | R2 P2-1 / R3 P3-1 / R1 #3 / R4 P3 | ✅ 成立（DataStore 回显先行、解码异步滞后；KDoc 把「读取中」并入失败态） | **修** | `LocalWallpaperDecoding`（core-design，与 `LocalWallpaperImage` 同族）；`HarnessApp` 解码窗口置 true；`WallpaperRows` 副标题抽四态纯函数 `wallpaperSubtitleRes(hasWallpaper, decoding, applied)`（默认/读取中/已应用/失败）+ `settings_wallpaper_reading` 文案 | `WallpaperWiringTest`：状态机行为判据（四态 + decoding 优先级）+ 接线钉（provide / 窗口置位）；真机中间帧未捕获（解码 < 截图往返，10.23MB 源 ×6 连拍仍应用态）——如实登记不冒充取证 |
| O1 `frozen = !isScrollInProgress` 静止期冻结旧帧：`recorded` 只在尺寸变化时失效 ⇒ 静止期内容变更（换壁纸/预设/开关/主题）重放旧帧；且 KDoc「滚动中会冻在旧画面上」与真实语义相反；实测收益≈0（静止 3s 0 帧） | R3 P2-A / R4 P3-5 / R2 P3-1 | ✅ 成立（`ProgressiveVeil` 守卫 `(!frozen || recorded.get() != size)` 实锤；零收益 + 真风险） | **修（回退）** | 移除 `frozen` 接线（`SettingsHeader` 删 frozen 参）；`ProgressiveVeil.frozen` 参数保留（API 稳定）、KDoc 场景订正（「重放帧的失效条件只有尺寸变化」）；负控钉防无内容代际方案时悄悄接回 | `WallpaperWiringTest.settingsScreenDoesNotReintroduceFrozenWithoutGenerationKey`（负控）+ KDoc 形态钉 |
| 状态栏判据点集在 p=0.5 用白图标断言，但 `isOpen` 是 p>0.5 才切浅色 ⇒ 该帧实际深图标 ≈3.94:1；过渡带旧登记 4.2~4.47 低估 | R2 P2-3 | ✅ 成立（按判据同款 WCAG 模型复算：p=0.499 深 3.99 / p=0.5 深 3.94 / p=0.51 白 4.87；旧登记 4.2~4.47 确低估） | **修** | 白图标断言点集 0.51/0.63/0.7/0.85/1；p=0.5 边界帧显式断言（深图标 3.94±0.04、≥3:1 非文本阈）；KDoc 过渡带数字订正 **3.94~4.47** | `LiquidDrawerShellTest` 扩断言（点集分色 + 边界帧 + 负控保持）；`LiquidDrawerShell.kt` KDoc 同步 |
| 壁纸 fail-soft 判据盲区（变异「接受截断源」「解码异常改 throw」全绿，m19/m20） | R4 P3-1 | ✅ 成立（两条护栏无判据） | **修** | 源码形态钉：`if (bounded.truncated) return@withContext null` / `catch (t: Throwable) { null }` / `CancellationException` 透传 / 空源 null | `WallpaperDecoderTest.decodeFailSoftBranchesArePinnedInSource`（+1） |
| 「已应用」副标题判据盲区（`applied` 恒 true 变异绿，m21） | R4 P3-2 | ✅ 成立（只钉接线字符串不钉状态语义） | **修** | 随状态机四态行为判据收口（上条） | `WallpaperWiringTest` 状态机判据（+1） |
| `FALLBACK_MAX_EDGE_PX = 2560` 死常量（全仓仅定义处命中） | R2 P3-3 / R3 P3-3 | ✅ 成立 | **修（删）** | 删除常量 + 判据钉防复活 | `WallpaperDecoderTest` 断言 `!source.contains("FALLBACK_MAX_EDGE_PX")` |
| `takePersistableUriPermission` 失败被吞 ⇒ 不支持持久授权的 provider 上重启后永久失败态；无效 uri 每次启动重试 32MB 级读取 | R2 P3-4 / R3 P3-2 / R1 P4 | ✅ 成立（`runCatching` 后仍写 uri） | **ⓒ 维持** | 降级语义如实注记（当次可读、重启失败可「恢复默认」退出）；「自动清键 / 不写 uri」改语义需字面，不代裁 | 挂账 ⓒ（W136-ⓒ-1） |
| `revealConvergeWindowP` 钳制下限 0.05 与 `revealConvergeProgress` 除法守卫 0.01 口径不一致；极窄屏「整枚可见」在钳制区失效无判据 | R2 P3-2 / R3 P3-4 | ✅ 成立（两处兜底实锤） | **修** | progress 守卫统一 0.05（与窗口钳制同源）+ 极窄窗口行为判据（capsuleLeft 为负 ⇒ 钳 0.05；windowP=0.05 时 reveal=0.05 融合完成） | `DrawerRevealTest.convergeWindowClampFloorMatchesProgressGuard`（+1） |
| EXIF 方向未读（竖拍照片可能横置/倒置） | R1 #2 / R4 P3-4 | ✅ 成立（KDoc 自报取舍） | **ⓒ 挂账** | 功能限制登记；修复需 ExifInterface 依赖论证（G4a 黑名单面），不擅引 | 挂账 ⓒ（W136-ⓒ-2） |
| 状态栏图标不随照片亮度自适应（V9 族；蓝条 2.51:1） | R1 #1 / R4 P3-3 / R5 P3 | ✅ 成立（`syncDrawerStatusBarIcons` 只按主题切换） | **ⓓ 呈字面** | 本波全局 scrim 部分缓解（照片态右带底被 scrim 压暗/提亮）；「按壁纸亮度取样切图标色」属 V9 族修法候选，待字面 | 挂账 ⓓ（V9 族延续） |
| app KDoc 压缩腾行应存档 docs（P3）；app 1598/1600 余 2 | R1 #4 / R4 P3-6 | ✅ 成立 | **部分** | 本波 HarnessApp KDoc 再压 4 行（解码状态 +5 行的腾挪）；完整版存档 P3 维持 | `g1`（app 1598/1600） |
| DrawerReveal KDoc「[ergeW]」笔误 | R1 P4 | ❌ **未复现**（全仓 grep `\ [ergeW\]` 零命中；现役 KDoc 无此形态） | 不处理 | 证伪记录在案 | — |
| 汇聚中段「Liq...」截断过程态（观察级）；胶囊终态无文字 ⓓ | R1 #5 / R3 P3-7 | 观察 | 维持 ⓓ | 不代裁 | — |
| `takePersistableUriPermission` 不释放旧授权（系统 128 上限累积） | R1 P4 | ✅ 成立 | **ⓒ 挂账** | 换图时释放旧授权属行为变更，随 ⓒ-1 同批裁决 | 挂账 ⓒ（W136-ⓒ-3） |
| O1 无实测收益、无行为判据 | R4 P3-5 / R2 P3-1 | ✅ 成立 | 随 P2-3 回退收口 | 已并入上条 | — |
| 壁纸端到端只有正控（解码失败负控未做） | R4 P3-6 / R2 | ✅ 成立 | **如实维持** | fail-soft 护栏本波以源码形态钉 + 状态机判据覆盖（判据层面）；真机损坏 uri 注入留后续波（不冒充） | `g5` §三 |
| 判据空转螺旋流程纪律：「判据入库前变异自证」是否立为波次门禁 | R1 §七-7 | 流程问题 | **ⓓ 呈字面** | 本波延续 W135 实践：新增判据全部变异自证（形态钉删护栏必红 / 模型判据负控）；是否立为门禁待字面 | 挂账 ⓓ |
| 图片面维持项（V4 截断 / N3 色温 / N5 末卡渐隐 / V7 开关玻璃底 / 发送键对比度 / 马赛克伪影） | R1 §四 / R5 §三 | 维持 | **ⓓ/ⓒ 维持** | 不代裁（V6 染色滑条域第四波催办延续） | — |

### 1.2 分支探路待裁项处置（用户字面「执行分支探路的内容」）

W136 探路件（`_w136-settings-wallpaper-probe/`）①② 已于 W135 落地；本波执行其剩余 ⓓ 项与五报告指向的收口：

| 探路件 ⓓ 项 | 本波处置 |
|---|---|
| app 腾行方式（a 压 KDoc / b 外提 composable / c 拆模块） | **a 执行**：HarnessApp KDoc 压缩 4 行（W130/E · W132-C · W135 先例），解码状态 +5 行净腾挪后 app 1598/1600 不超 |
| 照片壁纸下 `WallpaperFade` 不发射（探路件 §五 #4 合理假设） | **升格为 P2 修复**（五报告共识）：照片态 0.72 plateau 发射（见 §1.1 第一行） |
| 壁纸行 UI 形态（缩略图 vs 纯文字） | 维持 W135 纯文字行 + 副标题（本波副标题升级四态） |
| 解码失败提示形态（行内 vs Snackbar） | 维持行内副标题（W135 裁决） |
| 需求② O2/O3 | **呈字面**：gfxinfo 数据已在仓（g11/g12，W135），滚动成本指向 S3/整页布局；O2 动录制层架构、O3 动全仓玻璃观感，均需字面裁决，不擅改 |

### 1.3 反证与如实订正

- R1「DrawerReveal KDoc [ergeW] 笔误」：全仓 grep 未复现（现役树无此形态），证伪记录。
- R2 过渡带复算（p=0.499 深 3.99 / p=0.5 深 3.94）与本波独立复算一致（同模型同参数）；旧登记 4.2~4.47 确低估，已订正 KDoc 与判据。
- R3「O1 静止期冻旧帧」与本波源码复核一致（`recorded` 只在尺寸变化失效）；「标题残字」双归因（冻帧 vs WallpaperFade 跳过）经真机复验：残字 = 照片态渐隐失效所致（回退 frozen 后残字同样消失，且 WallpaperFade 恢复发射后标题区 0.0095），归一为 P2-1。
- 「读取中」中间帧：10.23MB 噪声源 + 14.7KB 源 ×10 连拍均未捕到（解码窗口 < 截图往返 ≈0.7s）——如实登记，行为由 JVM 状态机判据覆盖。

## 二、改动清单（文件域）

| 文件 | 改动 |
|---|---|
| `core-design/.../GlassScaffold.kt` | 新增 `LocalWallpaperDecoding`；`GlassWallpaper` 照片态叠主题感知护读 scrim（`wallpaperScrimEdgeAlpha/CenterAlpha` internal 纯函数 + `Brush.verticalGradient`） |
| `core-design/.../GlassIndicators.kt` | `GlassEmptyState` 照片态实底护读带（浅 0.78 / 深 0.88，wallpaperSolid 单源） |
| `core-design/.../DrawerReveal.kt` | `revealConvergeProgress` 除法守卫 0.01→0.05（与窗口钳制同源） |
| `core-design-liquid/.../ProgressiveVeil.kt` | KDoc 场景订正（重放帧失效条件 = 尺寸变化；旧帧风险如实） |
| `core-overlay/.../LiquidDrawerShell.kt` | KDoc 过渡带数字订正（4.2~4.47 → 3.94~4.47） |
| `core-data/.../WallpaperDecoder.kt` | 删 `FALLBACK_MAX_EDGE_PX` 死常量 |
| `app/.../HarnessApp.kt` | 解码状态 `wallpaperDecoding` + provide `LocalWallpaperDecoding`；KDoc 压缩腾行（1598/1600） |
| `feature-settings/.../SettingsScreen.kt` | `WallpaperFade` 照片态 0.72 plateau 发射（删整体跳过）；O1 frozen 接线回退（`SettingsHeader` 删 frozen 参） |
| `feature-settings/.../WallpaperRows.kt` | 副标题四态纯函数 `wallpaperSubtitleRes` + 读取中文案；持久授权降级语义如实注记 |
| `feature-settings/.../strings.xml` | +`settings_wallpaper_reading` |
| 测试 | `WallpaperScrimContrastTest`（新，6）/ `WallpaperDecoderTest` +1 / `WallpaperWiringTest` +2（状态机 + frozen 负控；原 3 条改造）/ `DrawerRevealTest` +1 / `LiquidDrawerShellTest` 扩断言（±0 @Test） |
| `build.yml` | `EXPECTED_TESTS '1328'`、`CURRENT_WAVE '136'`、`RECONCILE_SPEC_SHA` 同笔 |
| `docs/w105-dispatch.md` | W135 收尾批双 run 补登（主批首笔） |

## 三、真机行使计划（g5）

1. 照片壁纸可读性：条纹测试图（锐利 1080×2400 + 噪声 2048×3072 两源）→ 对话页空态 / 顶栏 / 设置页卡片 / 底部坞带四层像素量化（目标 ≥4.5:1；对照 W135 报告实测值）。
2. 深色主题照片态：`cmd uimode night yes` 全链复验（W135 登记未复测面），验后复原。
3. 「读取中」中间帧：选图后连拍（两源 ×10）——捕到即取证，捕不到如实登记。
4. 壁纸端到端回归：默认 → 应用 → 重启持久 → 恢复默认（W135 链路不回归）。
5. deviceLogTail（app 进程尾部，脱敏去噪）。

## 四、边界与守恒

- 0 新增模块 / 0 新增 Gradle 依赖 / 0 scripts/** 改动 / 0 新 CI job；`TOTAL_LINE_CAP 49999` 不动。
- 本波新增挂账：ⓒ W136-ⓒ-1（持久授权失败降级 + 无效 uri 重试）/ ⓒ-2（EXIF 方向）/ ⓒ-3（旧授权不释放 128 上限）；ⓓ V9 族照片态对比自适应（呈字面）+「变异自证立为门禁」（呈字面）。零销账。
- ⓓ/ⓒ 维持：V6 染色滑条域三选一（第四波催办）｜N3 抽屉色温（第六波）｜N5 末卡渐隐带｜V4 胶囊截断｜V7 开关玻璃底｜发送键对比度｜设置页 O2/O3｜output/C.md、D.md 移出 + w132c 并入（ⓒ）｜OverlayDialogCaptureTest 扫描器（ⓒ）｜SandboxFilesScreen 同型违规（用户裁决「后面再修」）。
- 隐私：本波 8 张截图全部马赛克脱敏（端点副标题）；不回灌整段 logcat（deviceLogTail 34 行去噪脱敏）；设备 serial / 型号不入文档；壁纸 uri 不入日志；测试大图验后已从设备删除。

## 五、收尾契约

- `evidence/raw/w136/index.md` 五段形态；`code_tree` 主批 pending → 收尾批回填；`final_evidence_tree` 恒 pending 由下一波承接；`prev_final_evidence_tree = d22828f`（须在 w105 §五 表 head 列命中——本波主批同波补登 W135 收尾批双 run）。
- `numbers.json` 8 指标 × 5 载体 = 40 targets；`RECONCILE_SPEC_SHA` 随波重算；verify manifests=79 rows=1076 rc=0；spec-w136 资产**主批推送前**上传 release（W135 实摔：asset 落在 CI 检查窗后 = verify_spec_truth 404 红）。
- 主批（代码 + 判据 + 证据 + 文档 + build.yml 常量 + 补登 W135 收尾双 run）→ 收尾批（code_tree 回填 + 主批双 run 登记 + 终态绿纸 + spec 资产替换）。
- 常驻：零销账（本波新增 ⓒ×3 如上）；累计 ≥70% 口径 / 隐私历史重写 / 销账三件套 / A–E 核销维持待字面。
