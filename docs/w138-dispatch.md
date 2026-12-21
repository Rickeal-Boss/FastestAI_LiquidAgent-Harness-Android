# W138 派单卡 — 三席自主审查修复波（持续自主审查 + 修复 + 真机）

> **波次定性**：用户字面「现在进行持续自主审查（派三个子Agent）并修复及真机测试」。
> 三席并行只读审查 W137 代码改动（`9a33134` 终态面上 `2a4214a..9a33134` 的代码提交族），报告落工作区 `_scratch_w138/review/`（不入仓）；
> 主理人对全部「必红」主张亲自复核后落修复。**BASE = `9a33134`（W137 收尾批；绿 Build 代码提交 = `792c091` 重跑 attempt 2 五 job success）**。

## 一、三席审查结论

| 席 | 类型 | P1 | P2 | P3 | 报告 |
|---|---|---|---|---|---|
| seat1-quality | 代码质量与守卫面 | 0 | 1 | 6 | `review/seat1-code-quality.md` |
| seat2-criteria | 判据与数值裁决 | **2** | 2 | 6 | `review/seat2-criteria.md` |
| seat3-ui | Compose 实现与运行时 | 0 | 1 | 9 | `review/seat3-ui-runtime.md` |

**审查通过面**（三席交叉确认）：expect_hits 40/40 无撞形；历史负控有效（判据非恒真）；判据源码钉与实现逐字一致；WiringTest 钉与实现一致；纯绿/纯蓝/棋盘由单调性覆盖；decoding 派生态无帧隙；模块边界零泄漏；G10 双钉结构合规（零余量是风险不是违规）。

## 二、裁决与修复表（P1 全修 + P2 全修 + P3 择修）

| ID | 级别 | 主张 | 裁决 | 处置 |
|---|---|---|---|---|
| C1 (席2) | **P1** | 卡片路径按均匀 tint@0.22 建模，真实填充是纵向渐变（顶 glassTint@base → 底 glassTintElevated@base×0.72）：浅色+纯黑真实卡底 0.40 仅 4.25、TRANSLUCENT 档 3.98 —— **双双破 4.5** | ✅ 成立（主理人复现：4.2154/3.9448；且发现 seat2 的 0.4196 阈值系旧 cream 所致，订正后 0.4196 仅 4.458 仍不够） | scrim 浅色 center **0.40→0.46**（材质{REGULAR 0.22/THIN 0.21}×预设{0.8/1.0/1.25} 六格卡底最劣 **4.663** ✓）；判据改按**渐变底全矩阵**建模 + LiquidGlassModifier 形状钉 |
| C2 (席2) | **P1** | ⓒ「裸压 scrim 文本不存在」盘点**不成立**：对话底栏槽位 StatusLine / 用量 / 上下文 meter 三处经无背景 ChatInputSlot 裸压（浅色 edge+纯黑 subtle 3.15、深色 subtle 2.46） | ✅ 成立（主理人复现 3.1267/2.4682；且深色 muted 3.32 比席位报的 3.99 更劣） | ChatInputSlot 根 Column 挂**照片态守底带**（wallpaperSolid，浅 0.78 / 深 0.88 与空态护读带同源）；主理人复算否掉 seat2 的 0.72 方案（深色 subtle 0.72 仅 **4.4973** 破线）→ 0.78/0.88（浅 5.91 / 深 4.87）；新增判据专测 + 接线钉；ⓒ 盘点结论改写 |
| U1 (席1) / P2-1 (席3) | P2 | take/release 顺序颠倒：①授权已耗尽设备先 take 后 release 无法自愈；②重选同一张图（SAF 返回同 uri）时 take→release 净效果把刚取的授权释放掉 | ✅ 成立 | `releaseOldGrant()` 移到 `takePersistableUriPermission` **之前**（runCatching 容忍已失效）；WiringTest 加顺序钉（indexOf 比较） |
| C3 (席2) | P2 | KDoc 数字四处失真：4.66→4.63、卡 4.79/4.75 互斥、C5 6.40 过期 | ✅ 成立（根因 = P3-6 cream 误取） | 全部按订正后 cream 重算：edge 纯黑 4.57、深色 center 4.57、plateau0 6.61、卡底（0.46 渐变）4.66 |
| C4 (席2) | P2 | 空态判据缺极端档：深色+纯白单层口径仅 4.37 会误红（真实双层 4.84） | ✅ 成立（主理人复现 4.3701/4.8365） | 四色族保留单层弱口径（第二防线语义），纯黑/纯白极端档补**真实双层**断言 |
| P3-3 (席1) / U6 (席3) | P3 | `scrim!!` 脆弱（构建条件与判空同源但靠 `!!` 维系） | ✅ 成立 | `scrim?.let(::drawRect)` |
| P3-6 (席1) | P3 | cream 常量 (247,243,232) ≠ wallpaperSolid 实值 0xFFF6F1E4=(246,241,228) | ✅ 成立（**C3 根因实锤**：seat2 全部复算值 4.63/4.95/4.46/6.70 与旧 cream 精确吻合） | 测试常量订正；全链数字随真值重算 |
| P3-5 (席1) | P3 | 全局 scrim 负控只有浅色 | ✅ 成立 | 补深色负控（无 scrim 纯白底 1.09 < 4.5） |
| P3-4 (席1) | P3 | GlassEmptyState KDoc「唯一传 actions 的调用点固定 2 个」措辞当不变量 | ✅ 成立（现役 2 个：对话空态/沙箱错误横幅，但随调用方增减） | KDoc 改「现役 2 个…勿当不变量」 |
| U5 (席3) | P3 | IntSize 在 onDrawBehind 内每帧分配 | ✅ 成立 | dstSize 提进 drawWithCache cache 阶段（与 W137 U1 同族） |
| P3-1 (席1) | P3 | app 1599/1600、feature-chat 3519/3520 双钉零余量 | 成立（风险非违规） | 本波 feature-chat 压 KDoc/格式腾行（3519→3514，余 6）；app 未动（1599） |
| U2/U3/U4/U7/U8/U9/U10 (席3) | P3/记录 | 失败重选同 uri / 旋转重建 / 一帧残影 / 硬切 / release 静默失败 / release 同步写+异步读 / item 级 WindowSizeClass | 部分成立、部分固有局限 | U2 由 U1 顺序修复覆盖（重选同图不再丢授权）；U10 维持（item 作用域正确）；其余如实登记 ⓒ |

## 三、修复面（9 文件：8 改 1 增，+297/−126/净 +171）

- `core-design/GlassScaffold.kt`：center 0.46 + `scrim?.let` + dstSize cache + KDoc 数字订正
- `core-design/WallpaperFade.kt`（**新增**）：`WallpaperFade` + `WALLPAPER_FADE_PHOTO_ALPHA` 自 feature-settings **上收公开单源** + `wallpaperInputGuardAlpha`（0.78/0.88，复用空态护读带常量）
- `core-design/GlassIndicators.kt`：actions KDoc 订正
- `feature-settings/SettingsScreen.kt`：删本地 WallpaperFade + 常量（−38 行），import 改 core-design（调用点零改动）
- `feature-settings/WallpaperRows.kt`：release 前置（U1/P2-1）
- `feature-chat/ChatInputSlot.kt`：照片态守底带（C2）
- `feature-chat/ChatMessageList.kt`：KDoc/格式压缩腾行（−21 行，守 3520 顶）
- 判据：`WallpaperScrimContrastTest.kt`（渐变底全矩阵 + 守底专测含负控 + 双层极端档 + 深色负控 + cream 真值 + 形状钉）、`WallpaperWiringTest.kt`（上收钉迁移 + release 顺序钉 + 守底接线钉）

## 四、行数与闸门

- 全仓 **47607/49999（余 2392）**；app **1599/1600**、feature-chat **3514/3520**（余 6）、feature-settings 3427/3500、core-design 10058/12600
- arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；fulltest **1330/0/0/0**（+2 新判据；首跑 core-engine 抖动 1 例隔离复跑通过后独占重跑全绿）；w55 持平（14/22/11）；w46 三路 0（scanned=2411）；APK **72148976 B**（sha256 e38c204a… 装机逐字节一致）；Python **203**；selftest **52/52 PASS**（2390s 独占，见 g6）；功能占比 **52.3%** ⚠️（58/111）；verify manifests=81 rows=1107 rc=0；verify manifests=81 rows=1107 rc=0

## 五、真机行使

5 张打码脱敏截图（照片壁纸 × 通透档 × 明暗两态 × 对话/设置）；守底带像素级对账：
浅色带内 (231,230,212) vs 模型 (231.4,229.6,211.6)、深色带内 (16,21,34) vs 模型 (15.4,21.3,33.9) —— Δ<1/通道；
scrim 边缘档未回归（绿条+scrim 浅 (177,187,151) / 深 (48,61,47) 与模型吻合）。StatusLine 实况帧未行使（如实登记，JVM 判据 + 负控覆盖）。

## 六、挂账

- ⓒ 改写：W137-ⓒ-1「裸压文本为零」**由 C2 证伪并修复**（守底带）；新增裸压场景仍须护读评估
- ⓒ 维持：解码峰值内存 ~80MB（decodeStream 重构）；U3 旋转重建 / U4 一帧残影 / U7 硬切 / U8 release 静默失败 / U9 异步读
- P3-1 双钉零余量：app 1599/1600 维持贴线；feature-chat 本波腾出 6 行
- 维持：V6 / N3 / N5 / V4 / V7 / 发送键对比度 / O2/O3 / output+C.D.md / OverlayDialogCaptureTest / SandboxFilesScreen / V9 族照片态自适应 / 变异自证门禁
