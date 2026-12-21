# W140 派单卡 — 分支探路四项 UI 优化落地波（B IME 让位 / A 宽屏限宽 / D 附件菜单 LiquidPopup / C 守底带移除 + chip 化）

> **波次定性**：用户字面「读取记忆及上波 handoff 交接文档……现在启动执行分支探路的内容；老规矩进行本地功能 adb 调试（工作空间里编译工具），UI 可边视觉看边继续改准确；老规矩推仓库及 CI 构建」。
> **BASE = `c87dba912954f8578b7f4a880b89b21d41817d49`（W139 收尾批 / 证据面真 tip）**；W139 收尾批 `c87dba9` 双 run（Build `50490090177` / Secret `50490090127`，均 success）由本波主批首笔补登 w105 §五。
> **探路件**：`_branch-ui-scout/2026-12-19-四项UI优化探路报告.md`（工作区文件、未入仓；solution-strategist 复核 18✅ / 2 微偏 / 0⛔）。本波按该报告第 6 节三批串行落地，再经质量席只读复核收口（P2×2 + P3 择修）。

## 一、四项需求与落地

| 项 | 需求 | 根因（源码实证） | 落地 | 判据 |
|---|---|---|---|---|
| B | 键盘展开时输入栏左侧横向补空 | `dockLeadingInset` 只感知坞进度不感知 IME；键盘盖住坞按钮但让位仍 56dp（与 `ChatInputSlot` 纵向底垫 IME 归零不对称） | `LiquidTabDockState.kt`：`dockLeadingOffsetPx(rawInsetPx, imeVisible)` 纯函数 + `dockLeadingInset()` 内部读 `WindowInsets.ime`（`remember(imeInsets, density) { derivedStateOf { getBottom(density) > 0 } }`），IME 可见 ⇒ 让位归零 | `DockInsetTest` +2（端点/负值/截断纯函数 + 接线源码钉） |
| A | 横屏部分区域排版优化 | Top 页签条 / 空态卡 / 输入栏三处 `fillMaxWidth` 在 ~764dp 宽下无限拉伸 | `WindowSizeClass.kt` 新增 `LandscapeContentMaxWidth = 520.dp`；`AppScaffold.kt` Top 页签条在 `.align(TopCenter)` 与 `.fillMaxWidth()` 之间插 `.widthIn(max = …)`（app 压注释 3 行守 1599/1600）；`ChatMessageList.kt` `GlassEmptyState(modifier = Modifier.widthIn(max = …))`；`ChatInputBar.kt` 顶层 Column `.widthIn(max = …)` + `ChatInputSlot` 列 `horizontalAlignment = CenterHorizontally` | `ChatContentWidthTest` 3 条（档位常量 520 钉 + 页签条/空态卡限宽 + 输入栏限宽居中） |
| D | 附件弹出统一玻璃视觉 | `AttachMenu` 用 M3 白底 `DropdownMenu`，与全 app 的 LiquidPopup blob 语言割裂 | `LiquidPopup.kt` 新增 `placementOffsetBottomStart(anchorX, anchorY, rootWidthPx, panelWidthPx, panelHeightPx, gapPx, marginPx)` 纯函数 + `placeAboveAnchor` 模式（`resolveAnchoredOffset` 外提守 G11）；`ChatTopBar.kt` `OverflowItem` 提 `internal` 同包复用；`ChatInputBar.kt` `AttachMenu` 换壳 `LiquidPopup`（`focusable = true`、锚点 `onGloballyPositioned` 持续更新、`liquidTriggerFx(active = expanded)`、`visible = expanded && items.isNotEmpty()` 空菜单不展开且点击不展开、locked 态文案逐字保留、禁 `DropdownMenu`） | `LiquidPopupTest` +2（对齐/向上展开端点 + 左右 clamp/退化）+ `AttachMenuLiquidPopupTest` 2 条（换壳 + 禁回退 / 空菜单 + 锚点更新序） |
| C | 对话页底部护读层移除，仅保留设置页 | 全宽守底带（0.78/0.88）叠全局 scrim 底部 ≈0.89 近不透（截图 #4/#5 不透） | 删 `ChatInputSlot.kt` 全宽守底带（`photoInputGuard`/`guardColor`/`guardFadePx` + 失效 import）；`WallpaperFade.kt` 新增 `Modifier.photoGuardChip(horizontal = 8.dp, vertical = 2.dp)`（局部圆角小底 = wallpaperSolid × `wallpaperInputGuardAlpha(isDark)` + radiusXs；非照片态 `return this` 零绘制零内边距）；四处裸压文本 chip 化（`ChatScreen` StatusLine + usage、`ChatContextMeter`、`ChatInputBar` AttachmentStrip 附件名 6dp）；删死代码 `photoInputGuard`；输入胶囊 `photoGuard = true` 与其余五面不动 | 改写 `chatBottomChipsKeepBareTextAboveAa`（全宽守底带不回归 + chip 生产/四消费点 + WCAG 模型 5.91/4.87 与负控 3.13 沿用 + 非照片态零内边距双行钉）与 `chatBottomBareTextChipsWired`（同 + 旧照片接线移除） |

## 二、修复面（11 个 main 文件 + 4 个改测试 + 2 个新测试，+262/−175）

- 主线：`core-design/LiquidTabDockState.kt`（B 纯函数 + IME 接线）、`core-design/WindowSizeClass.kt`（A 常量）、`core-design/WallpaperFade.kt`（C `photoGuardChip` + 删 `photoInputGuard` + 常量 KDoc 双消费方）、`core-design/popup/LiquidPopup.kt`（D `placementOffsetBottomStart` + `placeAboveAnchor` + `resolveAnchoredOffset`）、`app/ui/AppScaffold.kt`（A 页签条限宽）、`feature-chat/ChatMessageList.kt`（A 空态卡限宽）、`feature-chat/ChatScreen.kt`（C StatusLine/用量 chip）、`feature-chat/ChatContextMeter.kt`（C meter chip）、`feature-chat/ChatInputBar.kt`（D AttachMenu + C 附件名 chip + A 输入栏限宽）、`feature-chat/ChatInputSlot.kt`（C 删全宽带 + 列居中）、`feature-chat/ChatTopBar.kt`（D OverflowItem internal）。
- 判据：`DockInsetTest` +2；新建 `ChatContentWidthTest` 3 条；`LiquidPopupTest` +2；新建 `AttachMenuLiquidPopupTest` 2 条；`WallpaperScrimContrastTest`（改名 1 条 + 改写）；`WallpaperWiringTest`（改名 1 条 + 改写）。新增 @Test 共 9（1334→1343），改名 ±0，EXPECTED_TESTS 同笔 1343。
- 质量席收口：删零调用 `photoInputGuard`（全宽带移除后死代码）；`photoGuardChip` 把内边距收进修饰符（非照片态零内边距 ⇒ 默认壁纸态不动布局）；`LandscapeContentMaxWidth` KDoc 订正为「宽屏一律（横屏为主场景；平板/展开同受 520dp）」。

## 三、数字与闸门

- 全仓 **47767/49999（余 2232）**；core-design 10213/12600、core-design-liquid 4377/4400、core-overlay 885/900、feature-chat 3517/3520（余 3）、feature-settings 3427/3500、app 1599/1600（余 1）。
- arch-guard `PASS ok=28 vacuous=1 violation=0 fault=0`；fulltest **1343/0/0/0**（+9 新判据；EXPECTED_TESTS 1334→1343 同笔）；selftest **52/52 PASS**（独占后台，HEAD=BASE）；w55 14 锚点 / 22 认领 / 11 哨兵持平；w46 三路 0（scanned=2444）；APK **72154364** B（sha256 `186a350e…ea32`，装机 sha256 实测同值）；Python 单测 **203** 条；功能占比 **74.4%**（≥70% ✓，+262 行中 func 195 / kdoc 63 / blank 4）；verify manifests=83 rows=1139 rc=0。

## 四、真机行使（adb 有线，ColorOS 1080×2400）

- **B（IME 让位归零）**：键盘弹起时「添加附件」钮 x=138（无键盘 x=306），Δ168px=56dp=`TabDockButtonSize` ⇒ 让位归零、输入栏占满全宽；收键盘回 x=306（`shot_w140_chat_ime_light.png`）。
- **D（附件菜单 LiquidPopup）**：点 + 弹 240dp 玻璃 blob 于 + 钮上方（面板中心 (248,248,249) 玻璃面，非 M3 白底），项「添加图片 / 添加文本文件」；点外收起（`shot_w140_attach_menu.png` + 暗色帧）；无 `DropdownMenu`。
- **C（守底带移除 + chip）**：照片壁纸 × 通透档：底部 y2380 (179,188,153)/(179,189,153) = 条纹 × edge scrim（W139 奶油守底带 (231,229,212) 已消失）；输入胶囊护读实底仍在 (232,230,211) ≈ 模型 (232.6,230.6,213.2)；附件名 chip「w140_not」处 (231,229,211) ≈ 模型 chip (231.2,229.3,211.1)，紧邻外侧 (177,187,150) = 条纹底 ⇒ 局部小底非全宽（`shot_w140_chat_photo_light.png` / `shot_w140_attach_chip.png` / 暗色帧）。设置页 `WallpaperFade` 保留（未改）。
- **A（宽屏限宽）**：⛔ 未行使 —— 横屏 COMPACT 本机不可达（`settings put system user_rotation 1` 被 `WRITE_SETTINGS` 拒绝；W137 起已知）。仅 JVM 常量/接线判据，520dp 档位为默认取值；如实登记。
- 验后复原：恢复默认壁纸 ✓、浓郁档 ✓、删测试图（w140_stripes.png / w140_note.txt）✓、night no ✓。截图 5 张已打码脱敏（顶栏端点副标题矩形遮罩 (200,236)-(575,308)）。

## 五、挂账与未行使

- 新增 ⓓ×2：**W140-ⓓ-1** 多行草稿输入高度上限（探路 §3.3 顺带项，现无 maxLines/上限，建议 `heightIn(max ≈ 200.dp)` + `verticalScroll`；本波未做）；**W140-ⓓ-2** 宽屏限宽 520dp 档位（独立常量；横屏 COMPACT 不可达 ⇒ 未真机定档，待横屏可达时复核 480/520）。
- 维持不动（探路 ⓓ）：C 全局 scrim 对话页减轻（本波未动，移除守底带后底部由 ≈0.89 近不透 → ≈0.52/0.62 半透）；顶栏标题胶囊限宽（不动 `revealTopBarGeometry`）；设置页层（保留）；W139-ⓓ-1 照片态卡片弱文本；W139 及以前 ⓒ 全部维持。零销账。
- ⛔ 未行使：A 宽屏真机帧（横屏不可达）；StatusLine / 用量 / meter 实况帧（免费池额度不为本波消耗，chip 判据用 JVM 模型 + 源码钉；附件名 chip 已真机实拍）；键盘开合中菜单跟随中间帧（静态锚点更新已由源码钉 + 打开帧覆盖）。

## 六、推送 / CI

- 主批 `32cef96` 双 run 实取（`created` 2026-12-19T16:07:31Z）：Build `50508987267` 五 job 全 success（= 唯一绿 Build 代码提交 = code_tree）；Secret `50508987227` **failure 如实登记**（w46-ledger-symbol-check：旧测试名反引号 RED）。
- 修复批1 `6d9a742`（docs-only 不触发 Build）Secret `50509202060` success（`created` 2026-12-19T16:09:39Z）。
- spec-w140 主批推送前上传：release 489231531 / asset 906661803（code_tree 主批 sha 版）。收尾批回填 code_tree + g6 `commit =` 行并同波登记三 run（w105 §五）；收尾批自身 run 由下一波首笔承接。
