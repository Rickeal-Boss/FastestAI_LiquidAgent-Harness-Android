# W140 验收物 — 分支探路四项 UI 优化落地波

> BASE = `c87dba912954f8578b7f4a880b89b21d41817d49`（W139 收尾批 / 证据面真 tip）。用户字面「现在启动执行分支探路的内容；老规矩进行本地功能 adb 调试（工作空间里编译工具），UI 可边视觉看边继续改准确；老规矩推仓库及 CI 构建」。
> 证据面：`evidence/raw/w140/`（唯一外审入口 = index.md）。

## 一、验收清单

| # | 验收项 | 判据 / 证据 |
|---|---|---|
| 1 | B：IME 弹起输入栏左缘让位归零 | `dockLeadingOffsetPx(raw, true) = 0` / `raw.toInt().coerceAtLeast(0)`（截断与负值端点）`DockInsetTest` 2 条；源码钉 `WindowInsets.ime` + `imeInsets.getBottom(density) > 0` + `dockLeadingOffsetPx(provider(), imeVisible)`；真机 + 钮 x 138 vs 306（Δ168px=56dp） |
| 2 | A：宽屏限宽（页签条 / 空态卡 / 输入栏） | `LandscapeContentMaxWidth = 520.dp` 钉；`AppScaffold` Top 分支 `.align(TopCenter)` → `.widthIn(max…)` → `.fillMaxWidth()` 顺序钉；`GlassEmptyState(modifier = Modifier.widthIn(max…))`；`ChatInputBar` Column `widthIn(max…)` + `ChatInputSlot` `horizontalAlignment = CenterHorizontally`；`ChatContentWidthTest` 3 条（必红反证：改 999dp / 删 widthIn 必红） |
| 3 | D：附件菜单换壳 LiquidPopup | `placementOffsetBottomStart`：对齐/向上展开端点 (60,1882)、左右 clamp（1050→312、10→48）、退化 min>max 保持 60、y=anchorY−gap−panelHeight；`LiquidPopupTest` +2；`AttachMenuLiquidPopupTest` 2 条（`LiquidPopup(` + `placeAboveAnchor = true` + `focusable = true` + `liquidTriggerFx(active = expanded)` + `onGloballyPositioned` 早于 `LiquidPopup(` + 不含 `DropdownMenu`；空菜单 `visible = expanded && items.isNotEmpty()` 且点击不展开；locked 文案保留；`OverflowItem` internal）；真机弹 240dp 玻璃 blob 于 + 钮上方、点外收起 |
| 4 | C：移除对话页全宽守底带 + 四处裸压文本 chip 化 | `ChatInputSlot.kt` 不含 `photoInputGuard`/`photoGuardChip`/`LocalWallpaperImage`（全宽带不回归）；`WallpaperFade.kt` `photoGuardChip(horizontal = 8.dp, vertical = 2.dp)`：非照片态 `return this` 先于 `.padding(horizontal = horizontal, vertical = vertical)`（零绘制零内边距双行钉）、`wallpaperSolid.copy(alpha = wallpaperInputGuardAlpha(colors.isDark))`、`RoundedCornerShape(GlassDefaults.Tokens.radiusXs)`、`!fade.contains("fun Modifier.photoInputGuard(")`；四处消费：`ChatScreen` `photoGuardChip()`×2、`ChatContextMeter` ×1、`ChatInputBar` `photoGuardChip(horizontal = 6.dp)` ×1；WCAG 模型 5.91/4.87 正控 + 3.13 负控沿用；写回 `chatBottomChipsKeepBareTextAboveAa` / `chatBottomBareTextChipsWired`（@Test 数 ±0）；真机底部 y2380 回落条纹底 (179,188,153)、附件名 chip (231,229,211) 局部小底外侧 (177,187,150) |
| 5 | 输入胶囊与其余 photoGuard 面不动 | `photoGuardPlateKeepsUltraThinWeakTextAboveAa`、六面钉 `ultraThinWeakTextSurfacesUsePhotoGuard`、`cardWeakTextOnPhotoGlassRemainsBelowAaPendingRuling` 未动且全绿；`ChatInputBar` 输入胶囊 `photoGuard = true` 保留 |
| 6 | 闸门链 | arch-guard `PASS ok=28 vacuous=1 violation=0 fault=0`（**47767/49999（余 2232）**；core-design 10213/12600、core-design-liquid 4377/4400、core-overlay 885/900、feature-chat 3517/3520、feature-settings 3427/3500、app 1599/1600）；fulltest **1343/0/0/0**（+9 新判据）；selftest **52/52 PASS**（独占后台，HEAD=BASE，1878s）；w55 14/22/11 持平；w46 三路 0（scanned=2444）；APK **72154364** B（sha256 `186a350e…ea32`，装机 sha256 同值）；Python 单测 **203** 条；verify manifests=83 rows=1139 rc=0 |
| 7 | 真机行使 | 5 张打码脱敏截图（IME 帧 / 照片浅色 / 附件菜单 / 照片深色 / 附件 chip）；B Δ168px=56dp；C 底部 (179,188,153) vs W139 奶油带 (231,229,212)；胶囊实底 (232,230,211) ≈ 模型 (232.6,230.6,213.2)；chip 局部 (231,229,211) 外侧 (177,187,150)；验后复原默认壁纸 ✓ / 浓郁档 ✓ / 删测试图 ✓ / night no ✓ |
| 8 | 质量席复核收口 | P2×2 全修（删死代码 `photoInputGuard` + 常量 KDoc 双消费方；`photoGuardChip` 内边距收进修饰符非照片态零内边距；`LandscapeContentMaxWidth` KDoc 订正）；P3 登账（`@param` 合并行 / test indexOf 形态 / 余量 1 行已在 handoff 登记）；必红反证实做（chip 签名/early-return 两型变异均红后还原绿） |
| 9 | 文档账实 | 派单卡 / 验收物 / 交接 / 台账 W140 段 / w105 §五 补登 W139 收尾批双 run（主批）+ 主批双 run（收尾批）；`build.yml` EXPECTED_TESTS 1343 / CURRENT_WAVE 140 / RECONCILE_SPEC_SHA 同笔 |
| 10 | 推送 / CI | 主批 + 收尾批均为 40 位全 hex 登记；spec-w140 资产主批推送前上传；见 handoff §七 |

## 二、判据自证（模型与负控 / 变异）

- B：`dockLeadingOffsetPx(168f, true)=0`、`(-12f,false)=0`、`(84.9f,false)=84`；源码钉三处缺失任一即红。
- A：`ChatContentWidthTest` 断言 520dp 钉 + 顺序钉；实做改 `.widthIn(max = 999.dp)` ⇒ 红、还原绿（批1 实跑）；改回删 widthIn ⇒ 红（批3 实跑）。
- D：`placementOffsetBottomStart` 端点/clamp/退化手算复核；实做 `placeAboveAnchor = false` ⇒ 接线钉红；`(anchorY - gapPx - panelHeightPx)` 改 `+ gapPx` ⇒ 两条纯函数判据同红；还原绿。
- C：`photoGuardChip` 签名 `vertical = 2.dp` → `0.dp` 且 early-return 改 `return this.padding(…)` ⇒ 两条 chip 判据双红；只改 early-return 加 padding（签名保留）⇒ `chatBottomChipsKeepBareTextAboveAa` 红（非照片态零内边距钉生效）；还原绿。
- 模型沿用 W139：守底/chip 后浅色 5.91 / 深色 4.87（≥4.5）；负控无底浅色 3.13 <4.5；不改全局配色、不改 scrim 档（0.52/0.46、0.62/0.60 判据原样）。

## 三、未行使与挂账（如实）

- **A 宽屏真机帧 ⛔ 未行使**：横屏 COMPACT 本机不可达（`user_rotation` 需 WRITE_SETTINGS，实测被拒）；520dp 档位为默认取值未真机定档（**W140-ⓓ-2**）。
- **W140-ⓓ-1**：多行草稿输入高度上限（探路 §3.3 顺带项；本波未做）。
- StatusLine / 用量 / meter 实况帧未截（免费池额度不为本波消耗；chip JVM 模型 + 源码钉 + 附件名 chip 真机帧覆盖）；键盘开合中菜单跟随中间帧未截（打开帧 + 锚点回调源码钉覆盖）。
- 维持不动：全局 scrim 对话页减轻（移除守底带后底部 ≈0.52/0.62 半透，非全透）；顶栏标题胶囊限宽；设置页 `WallpaperFade` 层；W139-ⓓ-1 及以前 ⓒ。零销账。
- 余量登记：app 1599/1600（余 1）、feature-chat 3517/3520（余 3）——下波对两模块净增须先腾行（KDoc 压缩先例 W140）。

## 四、机器对账锚句（number-reconcile target 用）

`arch-guard` PASS ok=28 vacuous=1 violation=0 fault=0。**47767/49999（余 2232）**；`fulltest` **1343/0/0/0**；selftest **52/52 PASS**（独占后台）；w46 三路 0（scanned=2444）；APK **72154364** B；Python 单测 **203** 条；功能占比 **74.4%**；verify manifests=83 rows=1139 rc=0。
