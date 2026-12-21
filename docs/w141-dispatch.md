# W141 派单卡 — 五份外审核实修复 + W139-ⓓ-1 字面裁决落地 + UI 大改波收尾

> **波次定性**：用户字面「照片态卡片路径上的弱文本 三选一：scrim center 0.67/0.89；继续任务直至收尾」+ 五份外审报告（W139–W140 功能/深度/图片复核、W136–W140 五波审查、W140 功能改造与入仓图审查）全面分析核实。本波为 **UI 大改波收尾波**：处理完报告可修项后，项目转入「全面漏洞修复、bug 修复、性能优化、流畅度优化」后期阶段（入口见 handoff §八）。
> **BASE = `1b4d9d7e8ee9bac294c0cab26661b82832bd82a7`（W140 收尾批 / 证据面真 tip）**；W140 收尾批 `1b4d9d7` 双 run（Build `50509550118` / Secret `50509550164`，均 success，公开 API 实取 `created` 2026-12-19T16:12:55Z）由本波主批首笔补登 w105 §五。

## 一、五报告核实结论（逐条）

| 报告发现 | 核实 | 处置 |
|---|---|---|
| P2-1 / P2-V1：A 项宽屏限宽不彻底 —— `ChatBottomArea` 三段（StatusLine / 用量 / `ChatContextMeter`）仍 `fillMaxWidth` 贴屏幕右缘，与 520dp 居中输入栏错位（764dp→102dp / 840dp→140dp / 1280dp→360dp）；判据只钉三处、真机横屏帧不可达 | ✅ 成立（源码 `ChatScreen.kt` / `ChatContextMeter.kt` 的 `fillMaxWidth + CenterEnd` 与 `ChatInputSlot` 根列 `CenterHorizontally` 组合语义） | **修**：`ChatBottomArea` 整体包进 `widthIn(max = LandscapeContentMaxWidth).fillMaxWidth()` 限宽列（`ChatInputSlot`），四消费点共用同一列；判据 +1（`ChatContentWidthTest.bottomStatusRowsShareWidthLimitColumn`） |
| P2-1（深度报告）：W139「六面接线」漏第 7 个 ULTRA_THIN 弱文本面 —— `ChatTopBar.kt:84` 流式轮次指示胶囊无 `photoGuard`，模型浅 3.00 / 深 2.51 | ✅ 成立（全仓枚举 `ULTRA_THIN` 调用点：GlassChip / GlassIconButton（仅图标无文本）/ GlassSurface / GlassTextField / GlassTopBar / AppNavigationBars / ChatInputBar / ChatTopBar；仅 ChatTopBar 这一处含文本且未传 photoGuard，**无第 8 面**） | **修**：该胶囊补 `photoGuard = true`；`ultraThinWeakTextSurfacesUsePhotoGuard` 名单加 `ChatTopBar.kt` 并加「轮次胶囊调用链」作用域断言 |
| P3-1：`photoGuardColorState` 的 alpha 表达式未钉（变异 0.5f 仍绿） | ✅ 成立（测试只钉条件式/绘制，未钉 `wallpaperInputGuardAlpha` 取值） | **修**：`scrimWiringIsPinnedInSource` 补 `colors.wallpaperSolid.copy(alpha = wallpaperInputGuardAlpha(colors.isDark))` 消费钉 |
| P3-2：`resolveAnchoredOffset` 的 `placeAboveAnchor` 分支未钉（变异 false 仍绿） | ✅ 成立（纯函数分支无单测、接线钉只钉 `placeAboveAnchor = true` 字面） | **修**：函数提 `internal` + `require` 互斥 + 面板双维对称；`LiquidPopupTest` +4（placeAbove 端点 / 半实测 fallback / 互斥 require / y 下界） |
| P3：`placementOffsetBottomStart` y 无下界；`placeAtAnchor` 与 `placeAboveAnchor` 同时 true 静默取前者；`panelSize` 条件不对称 | ✅ 成立（低危：现役锚点 y≈2205 安全；但通用 API 应 fail-fast） | **修**：y `coerceAtLeast(marginPx)`；两 flag 同时 true `require` 失败；两分支统一判 `x>0 && y>0`；KDoc 注明「向下翻转需锚点高度，未做」 |
| P3：`StatusLine` chip 宽度逐秒抖动 / 附件名 chip 被删除钮压角 / D 面板静态近白 | ✅ 成立但均为观感/低危，不代裁 | **登记**（handoff §八 后期阶段候选；不在本波改） |
| 五波报告 §四.4①：W140 `placementOffsetBottomStart` KDoc「夹在 argin,」吃字符 | ⛔ **不成立**（现役树 `LiquidPopup.kt:108` 为 `x 夹在 [margin, rootWidth − panelWidth − margin]。`，全仓无 `argin,` 命中） | **证伪**（如实登记，不修） |
| 五波报告 §七待裁项（V9 残余 / V6 / N3 / N5 / V4 / V7 / 流程债等） | 属 ⓓ/ⓒ 或流程专项 | **不代裁**，列入后期阶段候选（handoff §八） |

## 二、W139-ⓓ-1 字面裁决落地（本波主修）

- 用户字面：**三选一：scrim center 0.67/0.89**。
- 实现：`GlassScaffold.wallpaperScrimCenterAlpha` 浅 **0.46→0.67**、深 **0.60→0.90**。
  - 报告给「≥0.67 / ≥0.89」；本仓判据同款模型实跑 **0.89 深色 subtle 4.471 仍差 0.03**（0.88→4.405 / 0.89→4.471 / 0.90→4.536）⇒ 取满足 AA 的最小实值 **0.90**，同笔 KDoc / 验收 / 台账登记（不静默偏离）。
- 复算（真实渐变卡底全矩阵）：浅 muted **5.708** / subtle **4.528**、深 muted **7.412** / subtle **4.536** ✓ 全 ≥4.5 → `cardWeakTextOnPhotoGlassRemainsBelowAaPendingRuling` 改名 `cardWeakTextOnPhotoGlassAboveAaAfterScrimCenterLever`，断言方向 <4.5 → ≥4.5，模型值 3.68/3.16/3.49/2.56 → **5.71/4.53/7.41/4.54**，**ⓓ 销账**。
- 副作用（如实登记）：无实底 ULTRA_THIN 深色 subtle 随 center 提档升至 4.53 ⇒ 「无实底 <4.5」负控改钉**旧档 0.60**（2.44），「实底 0.70 <4.5」负控同钉旧档（4.41）；判据非恒真语义保留。
- 连带更新：`scrimAlphasAreThemeAwarePinnedValues` 0.67/0.90；`photoGuardPlateKeepsUltraThinWeakTextAboveAa` 最劣值 5.83/4.85 → **6.14/4.96**；GlassScaffold / WallpaperFade KDoc 数字同笔。

## 三、修复面（5 个 main 文件，净 +9 行）

- `feature-chat/ChatInputSlot.kt`（+1）：`ChatBottomArea` 包进 520dp 限宽列；KDoc 压缩腾行。
- `feature-chat/ChatTopBar.kt`（±0）：轮次指示胶囊 `photoGuard = true`（注释并行为一行）。
- `core-design/GlassScaffold.kt`（−1）：`wallpaperScrimCenterAlpha` 0.67/0.90 + KDoc 订正。
- `core-design/WallpaperFade.kt`（±0）：KDoc 数字 0.67/0.90、6.14/4.96。
- `core-design/popup/LiquidPopup.kt`（+9）：y 下界夹 margin、`resolveAnchoredOffset` `internal` + require 互斥 + 双维对称、KDoc。
- 判据：`ChatContentWidthTest` +1；`LiquidPopupTest` +4；`WallpaperScrimContrastTest` 改名 1 + 改写/加钉；`WallpaperWiringTest` 七面名单 + 轮次胶囊作用域钉。新增 @Test **5**（1343→1348），改名 1，`EXPECTED_TESTS` 同笔 1348。

## 四、数字与闸门

- 全仓 **47776/49999（余 2223）**；core-design **10221/12600**、core-design-liquid 4377/4400、core-overlay 885/900、feature-chat **3518/3520（余 2）**、feature-settings 3427/3500、app 1599/1600（余 1）。
- arch-guard `PASS ok=28 vacuous=1 violation=0 fault=0`；fulltest **1348/0/0/0**（+5 新判据；EXPECTED_TESTS 1343→1348 同笔）；selftest **52/52 PASS**（独占后台，HEAD=BASE）；w55 14/22/11 持平；w46 三路 0（scanned=2464）；APK **72154364** B（sha256 `d396ae85…db004c9`，装机同值）；Python 单测 **203** 条；功能占比 **68.1%** ⚠️（<70%，如实登记；见 g9）；verify manifests=84 rows=1156 rc=0。
- 真机：照片壁纸 × 通透档，流式请求实拍；详见 g5 / 验收物 §三。

## 五、挂账

- **销账：W139-ⓓ-1**（scrim center 杠杆① 落地，模型 + 真机双证 ≥4.5；判据改 ≥4.5 正控）。
- 维持：W140-ⓓ-1（多行草稿高度上限）、W140-ⓓ-2（520dp 档位真机未定档，横屏 COMPACT 不可达）；ⓒ 全维持；StatusLine 抖动 / 附件 chip 压角 / D 面板静态近白登记为后期阶段候选。零新增 ⓓ。
