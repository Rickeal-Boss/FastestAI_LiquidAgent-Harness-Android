# W139 派单卡 — 五份外审报告核实修复波（照片态护读 / 接线消费点钉 / 顺序钉 / 守底带渐隐）

> **波次定性**：用户字面「读取记忆及上波 handoff 交接文档……现在启动上一波的修复波，对刚才的报告（五份）全面分析及核实是否需要处理；老规矩进行本地功能 adb 调试（工作空间里编译工具），UI 可边视觉看边继续改准确；老规矩推仓库及 CI 构建」。
> **BASE = `b8a0d5054894ce3b7dd92bfb85b226f8e4f18f40`（W138 最终收尾 / 证据面真 tip）**。
> 五份报告：W136-W138 深度审查报告 / W136-W138 图片 UI 复核 / W135-W138 审查报告含截图视觉审查 / W138 功能改造审查与入仓图片视觉审查 / W136-W138 功能与图片视觉审查。逐条回源码 + 真机核实后按 P2 全修、P3 择修处置。

## 一、五份报告核实结论与裁决

| # | 报告主张 | 核实 | 处置 |
|---|---|---|---|
| P2-1a | 输入栏 / 顶栏胶囊 / 未选 chip 等 **ULTRA_THIN（0.09）** 玻璃上的弱文本（onGlassSubtle / onGlassMuted）在极端照片 + 通透档下仅 2.56~3.35:1（模型 2.89/2.44），守底带在胶囊之后不可见 | ✅ 成立（模型复算：无实底 ULTRA_THIN 0.09 × 中心 scrim 0.46/0.60 最劣 subtle 2.89/2.44、muted 3.32/3.28，全 <4.5） | **修复**：`liquidGlass(photoGuard = true)` 照片态护读实底（wallpaperSolid × wallpaperInputGuardAlpha 0.78/0.88，叠在玻璃底色之上、内容与描边之下）—— 六个弱文本面接线（GlassChip 未选 / GlassTextField / GlassTopBar 标题胶囊 / ChatInputBar 输入胶囊 / GlassSurface 附件条 / AppNavigationBars 未选页签）；模型最劣浅 subtle 5.83 / 深 subtle 4.85 ✓；真机 6.06/6.18/4.95/4.95 ✓ |
| P2-1b | 卡片路径（THIN/REGULAR + 真实渐变底）muted / subtle 仍 <4.5（浅 muted 3.68 / subtle 3.16；深 muted 3.49 / subtle 2.56），且矩阵只断言主文本 | ✅ 成立（真实渐变底全矩阵复算逐位吻合） | **不代裁 ⓓ（W139-ⓓ-1）+ 判据钉死模型值**：三条杠杆均涉全局配色/观感 —— ① scrim center 0.46→≥0.67（浅）/ 0.60→≥0.89（深）② 卡底渐变填充 0.21→≥0.69 ③ 弱文本照片态不降 alpha（≥0.97/≥0.89）；`cardWeakTextOnPhotoGlassRemainsBelowAaPendingRuling` 钉住 3.68/3.16/3.49/2.56（落地任一杠杆即红 ⇒ 同笔销账）；`GlassScaffold` KDoc 盘点措辞与 C2 结论统一 |
| P2-2 | 接线判据「只钉声明不钉消费」：5 组现场变异全绿（删 `scrim?.let(::drawRect)` / `WallpaperFade` 照片分支改 `else base` / 删 `decodedUri = …` / `WallpaperRows` `decoding = false` / `isDark = false`） | ✅ 成立 | **修复**：全部升级为消费点钉 —— `scrim?.let(::drawRect)` / `val isDark = LocalGlassColors.current.isDark` / `val color = if (photo) base.copy(alpha = WALLPAPER_FADE_PHOTO_ALPHA) else base` / `decodedUri = wallpaperUri.ifBlank { "" }` / `decoding = LocalWallpaperDecoding.current` / `photoGuardColorState` 绘制期读 + `drawRoundRect(color = photoGuardColor…)` |
| P2-2c | release 顺序钉 `indexOf("releaseOldGrant()") < indexOf("takePersistableUriPermission(")` 被函数定义自身同名字串满足：两处调用一起删只留死函数仍绿 | ✅ 成立 | **修复**：定义恰 1 + 调用恰 2（计数钉）+ launcher 区间钉（`substring(launcherStart, takeIdx)` 含 `releaseOldGrant()`）+ 恢复默认行 `onClick = { releaseOldGrant(); onClearWallpaper() }` 形态钉 |
| P3-1(报告1) | 横屏 COMPACT `if (compactHeight) 1f else 0.7f` 改 0.7f 全绿 | ✅ 成立 | 新增 `chatMessageListCompactHeightBranchPinnedInSource`（1f/0.7f + 16dp/40dp 三处消费钉） |
| P3-2(报告1) | 守底带 `wallpaperInputGuardAlpha(glassColors.isDark)` 写死 `(false)` 仍绿 | ✅ 成立 | 消费点钉 `wallpaperInputGuardAlpha(glassColors.isDark)` 进两测试类 |
| P3-3 | 守底带顶缘硬边（浅 Δ46 / 深 Δ34，1–2px 台阶） | ✅ 成立 | **修复**：`Modifier.photoInputGuard(color, fadePx)` 顶缘 10dp 线性渐隐（`drawWithCache` + `onDrawBehind`）；真机逐 2px 最大差 5 / 4（≈2.5/px、2/px） |
| P3-4 | 空态护读带硬边矩形 / 发送键对比度 | 观感维持项（发送键 W131 起用户裁决维持） | 维持登记，不代裁 |
| P3-5 | 行数预算贴线（app 1599/1600） | 记录 | 本波 app 零改动维持 1599/1600；feature-chat 3517/3520（余 3）；core-overlay 885/900；core-design 10126/12600 |
| P3-6 | 功能占比连续多波 <70% | 成立（口径） | 本波 **41.1%** ⚠️（37/90，KDoc/注释占 49）—— 如实登记 |
| P3-7 | KDoc 措辞（`GlassScaffold` 盘点口径 / `WallpaperFade` 0.72 贴线 0.74 留余） | 成立 | 已订正 |
| 常量耦合 | `wallpaperInputGuardAlpha` 复用空态护读带常量（档位独立） | 成立（报告 P3-1） | 拆独立常量 `WALLPAPER_INPUT_GUARD_ALPHA_LIGHT=0.78f` / `DARK=0.88f` 各自钉值 |
| P3-7(报告4) | 遗留治理项（output/C.md、w132c、历史 number-reconcile） | 维持 | 不代裁 |

## 二、修复面（10 个 main 文件 + 2 个测试文件，+90/−17，净 +73）

- `core-design/.../LiquidGlassModifier.kt`：`liquidGlass(photoGuard: Boolean = false)` + `photoGuardColorState()`（`rememberUpdatedState` 绘制期读 —— DrawBackdropElement.equals 只比 backdrop/exportedBackdrop，重组不一定触发 update，直接捕获会停在首帧 null，真机实测）→ `drawGlassSurface(… photoGuardColor)` 在玻璃底色后 `drawRoundRect`。
- `core-design/.../WallpaperFade.kt`：独立常量 `WALLPAPER_INPUT_GUARD_ALPHA_LIGHT/DARK` + `Modifier.photoInputGuard(color, fadePx)`（顶缘渐隐）+ KDoc 订正（0.72 贴线/0.74 留余）。
- `core-design/.../GlassChip.kt` / `GlassTextField.kt` / `GlassTopBar.kt` / `GlassSurface.kt`：弱文本 ULTRA_THIN 面 `photoGuard = true / !selected`（GlassSurface 透传 `photoGuard`）。
- `core-design/.../GlassScaffold.kt`：KDoc 盘点口径订正（仅 KDoc）。
- `core-overlay/.../AppNavigationBars.kt`：未选页签 `photoGuard = !selected`。
- `feature-chat/.../ChatInputBar.kt`：输入胶囊 `photoGuard = true`（KDoc 注释压缩守恒 G11 方法上限 132）。
- `feature-chat/.../ChatInputSlot.kt`：守底带 `.background(guardColor)` → `.photoInputGuard(guardColor, guardFadePx)`（10dp 渐隐）。
- 判据：`WallpaperScrimContrastTest.kt`（+2：`photoGuardPlateKeepsUltraThinWeakTextAboveAa`、`cardWeakTextOnPhotoGlassRemainsBelowAaPendingRuling`；升级消费点钉）；`WallpaperWiringTest.kt`（+2：`chatMessageListCompactHeightBranchPinnedInSource`、`ultraThinWeakTextSurfacesUsePhotoGuard`；release 计数+区间钉；decoding/decodedUri/WallpaperFade/isDark 消费钉）。

## 三、数字与闸门

- 全仓 **47680/49999（余 2319）**；core-design 10126/12600、core-design-liquid 4377/4400、core-overlay 885/900、feature-chat 3517/3520、feature-settings 3427/3500、app 1599/1600。
- arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；fulltest **1334/0/0/0**（+4 新判据；EXPECTED_TESTS 1330→1334 同笔）；selftest **52/52 PASS**（独占后台）；w55 14 锚点 / 22 认领 / 11 哨兵持平；w46 三路 0（scanned=2426）；APK **72153500** B（sha256 3d24a922…c225fda，装机逐字节一致）；Python 单测 **203** 条；功能占比 **41.1%** ⚠️；verify manifests=82 rows=1123 rc=0。

## 四、真机行使

5 张打码脱敏截图（照片壁纸 × 通透档 × 明暗 × 对话/设置/顶部）；修复后量化：浅色顶栏副标题 6.06:1、浅色输入占位 6.18:1、深色顶栏副标题 4.95:1、深色输入占位 4.95:1（模型合成色与真机字形像素逐值吻合）；守底带顶缘渐隐逐 2px 最大差 5/4（W138 硬边 Δ46/Δ34）；带内 (231,229,212)/(16,22,35) ≈ W138（Δ≤1）；scrim 边缘未回归。验后复原默认壁纸 / 浓郁档 / 删测试图 / night no。卡片弱文本偏淡（ⓓ）与未行使项如实登记（见 g5）。

## 五、挂账

- 新增 ⓓ×1 = W139-ⓓ-1 照片态卡片路径弱文本（muted/subtle 3.16~3.68 / 2.56~3.49 <4.5：scrim center / 卡底填充 / 弱文本 alpha 三选一，涉全局配色/观感，待字面裁决）。
- ⓒ 维持：W137-ⓒ-2 解码峰值内存 ~80MB；U3 旋转重建 / U4 一帧残影 / U7 硬切 / U8 release 静默失败 / U9 异步读；W136-ⓒ-1 持久授权降级；W136-ⓒ-2 EXIF 方向。
- 零销账。

## 六、CI 实况

主批 `8129141` 双 run 均 success（Build `50489644014` 五 job 全 success / Secret `50489644008` success；首推即绿 = 唯一绿 Build 代码提交 / code_tree）；spec-w139 资产**主批前**上传（release 489084818 / asset 905969922）；收尾批回填 code_tree + 同波登记主批双 run（w105 §五），全部 run 如实登记；收尾批自身 run 由下一波首笔承接。
