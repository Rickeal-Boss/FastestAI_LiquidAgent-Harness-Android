# W136 验收物 — 五份外审核实修复波 + 探路件待裁项落地（照片态护读 / 状态机 / O1 收口）

## 一、逐项验收（外审五报告核实面 + 分支探路待裁项）

| 项 | 判据 | 结论 |
|---|---|---|
| 照片壁纸全局护读 scrim（R2 P2-2/P2-V1/P2-V2 / R3 P2-B / R4 P2-1 / R5 P2） | `GlassWallpaper` 照片态叠主题感知垂直渐变 scrim（浅 0.50/0.36、深 0.62/0.55，wallpaperSolid 单源）；`WallpaperScrimContrastTest` 6 条（WCAG 模型：极端条纹三色 + 黄圆主文本 ≥4.5 / alpha 钉值 / 源码形态钉） | ✅ JVM 全绿 + 真机：空态标题 **8.21:1**（W135 同位置 1.72~2.81）、副标题 **6.95:1**、顶栏 **7.32:1**；深色主题 **8.64~12.26:1** |
| 设置页 WallpaperFade 照片态恢复发射（W131 P1/P2 回归修复） | 照片态 plateau `WALLPAPER_FADE_PHOTO_ALPHA=0.72`（默认壁纸态恒 1.0 实底无缝）；早退整体跳过禁复活（负控钉）；标题联合对比模型 ≈13:1 | ✅ 真机 applied 帧标题区中灰占比 **0.0095**（W135 applied 帧 0.9015 —— 残字叠印消失）；底部坞带齿轮落在干净实底（`shot_w136_settings_dock_photo.png`） |
| 空态护读带（GlassEmptyState 照片态） | 浅 0.78 / 深 0.88 实底带（wallpaperSingle 源）；JVM 模型 muted/subtle ≥4.5 | ✅ 浅色 muted 8.21 / subtle 6.95；深色 muted/subtle ≥4.5（8.64 / 模型 4.55） |
| 壁纸解码状态机「读取中」（R2 P2-1 / R3 P3-1 / R1 #3 / R4 P3） | `LocalWallpaperDecoding` + `HarnessApp` 窗口置位 + `WallpaperRows` 四态纯函数 `wallpaperSubtitleRes`（默认/读取中/已应用/失败 + decoding 优先级）+ `settings_wallpaper_reading`；行为判据 + 接线钉 | ✅ JVM 全绿；真机中间帧未捕获（10.23MB 源 ×6 + 14.7KB ×4 连拍均已是应用态 —— 解码窗口 < 截图往返，如实登记不冒充取证） |
| O1 frozen 回退（R3 P2-A / R4 P3-5 / R2 P3-1） | `frozen = !isScrollInProgress` 接线移除；`ProgressiveVeil` KDoc 场景订正（重放帧失效条件 = 尺寸变化）；负控钉防无代际方案接回 | ✅ 真机设置页目视无回归（O1 本就零收益）；负控判据落地 |
| 状态栏判据点集分色（R2 P2-3） | 白图标点集 0.51/0.63/0.7/0.85/1；p=0.5 边界帧显式断言（深图标 3.94±0.04、≥3:1 非文本阈）；KDoc 过渡带订正 **3.94~4.47**（旧 4.2~4.47 低估） | ✅ JVM 全绿（负控 3.01 保持）；抽屉零行为改动不重复分帧 |
| 壁纸 fail-soft 判据盲区（R4 P3-1，m19/m20） | 源码形态钉：truncated→null / catch(Throwable)→null / CancellationException 透传 / 空源 null | ✅（删护栏 / 改 throw 变异必红，判据层面） |
| 「已应用」副标题判据盲区（R4 P3-2，m21） | 四态状态机行为判据（含 decoding 优先级） | ✅（applied 恒 true 变异必红） |
| `FALLBACK_MAX_EDGE_PX` 死常量（R2/R3 P3-3） | 删除 + `!source.contains(...)` 防复活钉 | ✅ |
| 窗口兜底口径统一（R2 P3-2 / R3 P3-4） | `revealConvergeProgress` 守卫 0.01→0.05 与 `revealConvergeWindowP` 钳制同源；极窄窗口行为判据（capsuleLeft 为负 ⇒ 钳 0.05） | ✅ |
| 壁纸端到端回归（W135 链路） | 默认 → 应用（两源）→ 重启持久 → 恢复默认；深色主题全链 | ✅ 8 张截图 + 像素量化（`g5`） |
| 截止/常量 | 见 §三数字面 | ✅ |

## 二、常驻八件表（权威面 = 派单卡 §〇 = 本表 = 交接 §五 = 台账 W136 段）

| # | 事项 | 终态 |
|---|---|---|
| 1 | 行数硬顶 | **47538/49999（余 2461）**；相对 BASE 新增 +106 / 删除 −34 / 净 +72；app 1598/1600（余 2）、feature-chat 3516/3520（余 4）、core-design 10003/12600、core-design-liquid 4377/4400（余 23）、core-overlay 883/900、feature-settings 3452/3500、core-data 3717/4500 |
| 2 | tip run 递归死结 | W135 收尾批 `d22828f` 双 run（Build `50322363697` / Secret `50322364095`，success）本波主批补登；本波收尾批含 evidence ⇒ 主批 tip 双 run 由收尾批同波登记；本波收尾批 tip run 由下一波首笔补登（契约㉒） |
| 3 | 销账三件套 | 维持挂账、零销账；新增 ⓒ×3（W136-ⓒ-1 持久授权降级 / ⓒ-2 EXIF 方向 / ⓒ-3 旧授权不释放）+ ⓓ×2（V9 族照片态对比自适应 / 变异自证门禁） |
| 4 | 隐私历史重写 | 不动、不 force-push；本波 8 张截图马赛克脱敏入仓（端点副标题马赛克）；测试大图验后从设备删除 |
| 5 | 分支隔离新语义（A5） | 未动 |
| 6 | g6 纸 head↔树绑定 | 主批 head=BASE `d22828f` / 无 commit 行；收尾批回填主批 sha；收尾批 CI 全量对账 |
| 7 | 方向 2 剩余口径 | 功能占比 **52/106 = 49.1%** ⚠️（功能 52 / KDoc 46 / 空行 8）；累计 ⚠️ 待字面 |
| 8 | UI 大改放行门禁 | 用户字面显式（暂时）越过（ⓐ 形态登记，非清账）；A–E 核销状态不变 |

## 三、数字面（全部证据件实取）

| 闸 | 实测 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；**47538/49999（余 2461）** | `g1` |
| fulltest | **1328/0/0/0**（EXPECTED_TESTS '1328' 同笔；+10） | `g3` |
| selftest | **52/52 PASS**（独占；HEAD=BASE 仓根直跑） | `g6` |
| 编译/装机 | APK **71220796** B `802af9d0…f968`；装机逐字节一致 | `g4` |
| w55 / w46 | 14 锚点 / 22 认领 / 11 哨兵（持平）；三路 0（scanned=2381） | `g2` / `g7` |
| verify | manifests=79 rows=1076 rc=0（终态绿纸随收尾批） | `verify` |
| Python | **203** 条 | `g10` |
| 功能占比 | **52/106 = 49.1%** ⚠️ | `g9` |

判据增量对账：WallpaperScrimContrastTest +6（新）/ WallpaperDecoderTest +1 / WallpaperWiringTest +2（原 3 条改造为 5 条）/ DrawerRevealTest +1 = **+10** ✓；LiquidDrawerShellTest 扩断言（±0 @Test）。

## 四、真机行使（8 张马赛克脱敏截图 + 量化）

见 `evidence/raw/w136/g5_device_w136.txt`：照片态护读三层（全局 scrim / WallpaperFade plateau / 空态护读带）真机像素量化（空态 8.21:1、残字占比 0.9015→0.0095、深色 8.64~12.26:1）；「读取中」中间帧未捕获（解码 < 截图往返）如实登记；壁纸全链回归（默认→应用→重启持久→恢复默认）+ 深色主题全链；deviceLogTail 34 行脱敏去噪。

## 五、如实订正与边界

- R1「[ergeW] 笔误」**未复现**（全仓 grep 零命中）——证伪记录，不处理。
- 「标题残字」双归因（R3 冻帧 vs R2 WallpaperFade 跳过）：真机复验归一为照片态渐隐失效（回退 frozen 与恢复 WallpaperFade 发射后残字同样消失，占比 0.0095）；frozen 回退独立成立（零收益 + 冻旧帧风险 + KDoc 语义反了）。
- 「读取中」中间帧未捕获：两源 ×10 连拍均已是应用态；行为由 JVM 状态机判据覆盖，不冒充真机取证。
- 照片态 scrim 是「护读下限」非装饰层：浅色照片整体提亮（center 0.36）、深色压暗（center 0.55）——观感代价如实登记，用户可视觉复核；V9 族（按亮度自适应文字/图标色）ⓓ 呈字面。
- 抽屉 / 状态栏 scrim 真机分帧未重复行使（core-overlay 仅 KDoc 订正，零行为改动）；排除区本机不可正控（同 W133–W135）；对话框遮罩未复测；journal 本波无新 run。
- 持久授权失败降级 / EXIF 方向 / 旧授权不释放：ⓒ 三条新挂账（派单卡 §1.1），不代裁。
- ⓓ/ⓒ 维持清单见派单卡 §四；零销账。
