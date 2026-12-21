# W139 验收物 — 五份外审报告核实修复波

> BASE = `b8a0d5054894ce3b7dd92bfb85b226f8e4f18f40`（W138 最终收尾批）。用户字面「现在启动上一波的修复波，对刚才的报告（五份）全面分析及核实是否需要处理……老规矩进行本地功能 adb 调试……推仓库及 CI 构建」。
> 证据面：`evidence/raw/w139/`（唯一外审入口 = index.md）。

## 一、验收清单

| # | 验收项 | 判据 / 证据 |
|---|---|---|
| 1 | 五份报告逐条核实（源码 + 模型 + 真机） | P2-1a / P2-1b / P2-2 / P2-2c 全部成立；P3-1/P3-2/P3-3/常量耦合/措辞 成立并择修；P3-4/P3-5/P3-7 维持登记；W139-ⓓ-1 呈字面裁决 |
| 2 | P2-1a 修复：ULTRA_THIN 弱文本照片态护读实底 | `liquidGlass(photoGuard=true)`：模型 ULTRA_THIN 0.09 × 三预设 × 上下填充 × 极端条纹/纯黑白最劣 浅 subtle 5.83 / muted 7.91、深 subtle 4.85 / muted 8.24 ✓；负控 无实底 2.89/2.44 <4.5、深实底 0.70 仅 4.41 <4.5；真机 6.06/6.18/4.95/4.95 ✓ |
| 3 | P2-1b 处置：卡片弱文本 ⓓ + 判据钉死 | `cardWeakTextOnPhotoGlassRemainsBelowAaPendingRuling` 钉 3.68/3.16/3.49/2.56（<4.5）；三条杠杆数值入 KDoc；零代裁（未改全局配色） |
| 4 | P2-2 修复：接线声明钉 → 消费点钉 | 5 组变异点逐一改钉：`scrim?.let(::drawRect)`、`val isDark = LocalGlassColors.current.isDark`、`val color = if (photo) base.copy(alpha = WALLPAPER_FADE_PHOTO_ALPHA) else base`、`decodedUri = wallpaperUri.ifBlank { "" }`、`decoding = LocalWallpaperDecoding.current`；+ COMPACT `if (compactHeight) 1f else 0.7f` + `wallpaperInputGuardAlpha(glassColors.isDark)` |
| 5 | P2-2c 修复：release 顺序钉射程 | 定义恰 1 / 调用恰 2 计数钉 + launcher 区间（`substring(launcherStart, takeIdx)` 含 `releaseOldGrant()`）+ `onClick = { releaseOldGrant(); onClearWallpaper() }` 行钉 |
| 6 | P3 择修：守底带顶缘渐隐 / 常量解耦 / 措辞 | `Modifier.photoInputGuard` 10dp 渐隐（真机逐 2px 最大差 5/4，W138 硬边 Δ46/Δ34）；`WALLPAPER_INPUT_GUARD_ALPHA_LIGHT/DARK` 独立常量；GlassScaffold/WallpaperFade KDoc 订正 |
| 7 | 闸门链 | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0（**47680/49999（余 2319）**；core-design 10126/12600、core-overlay 885/900、feature-chat 3517/3520、feature-settings 3427/3500、app 1599/1600）；fulltest **1334/0/0/0**（+4 新判据）；selftest **52/52 PASS**（独占后台）；w55 14/22/11 持平；w46 三路 0（scanned=2426）；APK **72153500** B（sha256 3d24a922…c225fda，装机逐字节一致）；Python 单测 **203** 条；verify manifests=82 rows=1123 rc=0 |
| 8 | 真机行使 | 5 张打码脱敏截图；浅色顶栏副标题 6.06:1 / 输入占位 6.18:1、深色 4.95:1 / 4.95:1；守底带带内 (231,229,212)/(16,22,35)（Δ≤1）；验后恢复默认壁纸 ✓ / 浓郁档 ✓ / 删测试图 ✓ / night no ✓ |
| 9 | 文档账实 | 五报告裁决表入 dispatch；台账 W139 段（新增 ⓓ 一项、零销账、机器锚句）；w105 §五 补登 W138 最终收尾批 Secret run + 本波 run；spec-w139 资产主批前上传 |
| 10 | 推送 / CI | 主批推送 + CI 四字段对账；`EXPECTED_TESTS 1334` / `CURRENT_WAVE 139` / `RECONCILE_SPEC_SHA` 同笔 |

## 二、判据自证（模型复算与负控）

- 无实底 ULTRA_THIN 模型：浅色纯黑 center subtle **2.89** / muted 3.32；深色纯白 center subtle **2.44** / muted 3.28（复现 W138 真机 3.35/2.56 同族；报告 2.89/2.44 一致）。
- 实底后：浅 subtle **5.83** / muted 7.91；深 subtle **4.85** / muted 8.24（4.5 门槛 +2.6% 余量）。
- 实底 0.70 深色最劣 **4.41** <4.5（负控：0.88 非随手值）；0.74 恰过（4.52）—— 取 0.78/0.88（与守底带同源、留余）。
- 卡片弱文本（真实渐变底全矩阵）：浅 muted 3.68 / subtle 3.16、深 muted 3.49 / subtle 2.56（ⓓ 模型钉值）。
- 守底带 0.72 深色 edge subtle 4.47~4.50 贴线（KDoc 订正 0.72 贴线 / 0.74 留余）；0.78/0.88 后 5.88/4.85（edge）。
- 消费点钉变异（修复后口径）：删 `scrim?.let(::drawRect)` / `isDark = false` / WallpaperFade 改 `else base` / 删 `decodedUri = …` / `decoding = false` / `photoGuard` 删任一处 / 删 `drawRoundRect(color = photoGuardColor…)` / 删 `releaseOldGrant()` 任一调用 / `releaseOldGrant` 后置 / COMPACT 改回 `0.7f` / `wallpaperInputGuardAlpha(false)` 写死 —— 均有对应必红断言（消费点钉，非声明级）。

## 三、未行使与挂账（如实）

- 卡片路径弱文本（onGlassMuted / onGlassSubtle）仍 <4.5：**W139-ⓓ-1**，三条杠杆涉全局配色/观感，呈字面裁决。
- Chip / 附件条 / 导航项 ULTRA_THIN 实底：JVM 矩阵 + 接线钉覆盖；真机帧未单独截取（设置页无 chip）。
- StatusLine / 用量 / 上下文 meter 实况文本帧未行使（免费池额度不为本波消耗）；横屏 COMPACT 真机不可达（ColorOS 权限策略）；「读取中」中间帧未捕获（解码 < 截图往返）。
- ⓒ 维持：W137-ⓒ-2 解码峰值内存 ~80MB；U3 旋转重建 / U4 一帧残影 / U7 硬切 / U8 release 静默失败 / U9 异步读；W136-ⓒ-1 持久授权降级；W136-ⓒ-2 EXIF 方向。零销账。

## 四、机器对账锚句（number-reconcile target 用）

`arch-guard` PASS ok=28 vacuous=1 violation=0 fault=0。**47680/49999（余 2319）**；`fulltest` **1334/0/0/0**；selftest **52/52 PASS**（独占后台）；w46 三路 0（scanned=2426）；APK **72153500** B；Python 单测 **203** 条；功能占比 **41.1%**。
