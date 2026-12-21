# W140 证据索引 — 分支探路四项 UI 优化落地波

> **唯一外审入口**：外审只读本文件；不得要求外审读会话历史或工作区散落文件。

## ① 波次元信息

- **wave**：w140（分支探路四项 UI 优化落地波，2026-12-19）

base = c87dba912954f8578b7f4a880b89b21d41817d49

code_tree = 32cef96795204c15cc244768f45f68706549a81c

final_evidence_tree = pending

prev_final_evidence_tree = c87dba912954f8578b7f4a880b89b21d41817d49

- **prev_final_evidence_tree** 说明：`c87dba9` = W139 收尾批（W139 波次最后提交 = 本波 BASE，⑯-c 幂等）；W139 收尾批双 run `50490090177`（Build，五 job 全 success）/`50490090127`（Secret scan，success，公开 API 实取，`created` 2026-12-19T12:57:01Z），已由本波主批首笔补登 w105 §五。
- **修复面**：分支探路报告四项 UI 优化（B / A / D / C）落地；11 个 main 文件（+262/−175），终态 **47767/49999（余 2232）**；新增 @Test 9（1334→1343），改名 2；新增 ⓓ×2（多行输入上限 / 宽屏 520dp 档位真机未定档），零销账。
- **CI 实况**：主批 `32cef96` 双 run 实取（公开 API，`created` 2026-12-19T16:07:31Z）：Build `50508987267` 五 job 全 success（Unit tests / Lint baseline / Arch guard (29 guards + mutation selftest) / Assemble Debug / Secret scan）= 唯一绿 Build 代码提交（code_tree）；Secret `50508987227` failure 如实登记（台账符号指路自检 RED：W140 段旧测试名反引号，修复批1 去引号后绿）。修复批1 `6d9a742`（docs-only 不触发 Build）Secret `50509202060` success（`created` 2026-12-19T16:09:39Z）。spec-w140 资产主批前上传（release 489231531 / asset 906661803，主批 sha 版）。收尾批自身 run 由下一波首笔按契约㉒ 补登记。
- **承接链**：本波 `prev_final_evidence_tree` = `c87dba9`（W139 收尾批，40hex，w105 §五 补登行命中）。

## ② 证据件清单

| 件 | 内容 |
|---|---|
| `g1_archguard_w140.txt` | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 47767/49999（余 2232；core-design 10213/12600、core-design-liquid 4377/4400、core-overlay 885/900、feature-chat 3517/3520、feature-settings 3427/3500、app 1599/1600） |
| `g2_w55_w140.txt` | w55 14 锚点 / 22 认领 / 11 哨兵（持平） |
| `g3_fulltest_w140.txt` | fulltest 1343/0/0/0（+9 新判据；独占跑） |
| `g4_build_w140.txt` | localbuild 构建日志（APK 72154364 B；sha256 186a350e…ea32，装机实测同值） |
| `g5_device_w140.txt` | 真机行使：B IME 让位归零（+ 钮 x 138 vs 306，Δ168px=56dp）；D 240dp 玻璃 blob 向上展开；C 守底带移除（底部 (179,188,153) vs W139 奶油带 (231,229,212)）+ 附件名 chip 局部小底 (231,229,211) 外侧 (177,187,150)；脱敏与复原记录；A 未行使 |
| `g6_selftest_w140.txt` | arch-guard-selftest 52/52 PASS（独占后台；HEAD=BASE） |
| `g7_secretgate_w140.txt` | w46 三路 0（scanned=2444） |
| `g9_funcshare_w140.txt` | 功能占比 74.4%（+262 行：func 195 / kdoc 63 / blank 4；≥70% ✓） |
| `g10_python_tests_w140.txt` | Python 单测 203 条 OK |
| `shot_w140_chat_ime_light.png` | 键盘弹起：输入栏满宽、左缘让位归零（+ 钮 x=138；端点副标题打码） |
| `shot_w140_chat_photo_light.png` | 照片壁纸 × 通透档：全宽守底带已移除（底部回落条纹底）；输入胶囊护读实底保留（打码） |
| `shot_w140_attach_menu.png` | 附件菜单 LiquidPopup 玻璃 blob 向上展开于 + 钮上方（照片态，打码） |
| `shot_w140_chat_photo_dark.png` | 照片壁纸 × 通透档 × 深色：守底带移除、胶囊实底保留（打码） |
| `shot_w140_attach_chip.png` | 照片壁纸 × 通透档：文本附件名 chip 局部圆角小底（打码） |
| `numbers.json` | 8 指标 × 5 载体；RECONCILE_SPEC_SHA 随波重算 |
| `MANIFEST_w140.txt` | gen-manifest 产物（逐件 sha256） |
| `verify_manifests_w140_final.txt` | 终态 verify 输出：manifests=83 rows=1139 rc=0 |

## ③ 落地面摘要

- **B（IME 让位归零）**：`LiquidTabDockState.kt` `dockLeadingOffsetPx(raw, imeVisible)` + `dockLeadingInset()` 内部读 `WindowInsets.ime`（`derivedStateOf { getBottom(density) > 0 }`）；IME 可见 ⇒ 左缘让位 0；与 `ChatInputSlot` 纵向底垫归零对称。
- **A（宽屏限宽）**：`WindowSizeClass.kt` `LandscapeContentMaxWidth = 520.dp`；`AppScaffold.kt` Top 页签条 `.widthIn(max = …)`；`ChatMessageList.kt` 空态卡 `GlassEmptyState(modifier = Modifier.widthIn(max = …))`；`ChatInputBar.kt` 顶层 Column `widthIn(max = …)` + `ChatInputSlot` 列居中。
- **D（附件菜单 LiquidPopup）**：`LiquidPopupProgress.placementOffsetBottomStart(...)` + `placeAboveAnchor` 模式（`resolveAnchoredOffset` 外提守 G11）；`ChatTopBar.kt` `OverflowItem` 提 `internal`；`ChatInputBar.kt` `AttachMenu` 换壳 `LiquidPopup`（focusable、锚点回调持续更新、`liquidTriggerFx`、空菜单不展开、禁 `DropdownMenu`）。
- **C（守底带移除 + chip 化）**：删 `ChatInputSlot.kt` 全宽守底带；`WallpaperFade.kt` `Modifier.photoGuardChip(horizontal = 8.dp, vertical = 2.dp)`（非照片态零绘制零内边距）；`ChatScreen.kt` StatusLine/用量、`ChatContextMeter.kt`、`ChatInputBar.kt` 附件名四处 chip；删死代码 `photoInputGuard`；胶囊 `photoGuard = true` 与其余五面不动。
- **判据**：新增 9 条（`DockInsetTest` +2 / `ChatContentWidthTest` 3 / `LiquidPopupTest` +2 / `AttachMenuLiquidPopupTest` 2）；改名改写 2 条（`chatBottomChipsKeepBareTextAboveAa` / `chatBottomBareTextChipsWired`）。

## ④ 未行使（如实）

- **A 宽屏真机帧 ⛔ 未行使**：横屏 COMPACT 本机不可达（`user_rotation` 需 WRITE_SETTINGS，实测被拒）；520dp 档位为默认取值未真机定档（W140-ⓓ-2）。
- StatusLine / 用量 / meter 实况帧未截（免费池额度不为本波消耗；JVM 模型 + 源码钉 + 附件名 chip 真机帧覆盖）；键盘开合中菜单跟随中间帧未截。
- W140-ⓓ-1 多行草稿输入高度上限（探路 §3.3 顺带项，本波未做）；W139 及以前挂账维持、零销账。

## ⑤ 数字速查

`arch-guard` PASS ok=28；**47767/49999（余 2232）**；`fulltest` **1343/0/0/0**；selftest **52/52 PASS**；w46 三路 0（scanned=2444）；APK **72154364** B；Python **203**；功能占比 **74.4%**；verify manifests=83 rows=1139 rc=0。
