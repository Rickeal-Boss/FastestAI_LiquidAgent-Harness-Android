# W141 证据索引 — 五份外审核实修复 + W139-ⓓ-1 裁决落地 + UI 大改波收尾

> **唯一外审入口**：外审只读本文件；不得要求外审读会话历史或工作区散落文件。

## ① 波次元信息

- **wave**：w141（五份外审核实修复 + 卡片弱文本裁决落地 + UI 大改波收尾，2026-12-20）

base = 1b4d9d7e8ee9bac294c0cab26661b82832bd82a7

code_tree = 4c982fb694613ad77dcd777bc869f63f85cd87f4

final_evidence_tree = pending

prev_final_evidence_tree = 1b4d9d7e8ee9bac294c0cab26661b82832bd82a7

- **prev_final_evidence_tree** 说明：`1b4d9d7` = W140 收尾批（W140 波次最后提交 = 本波 BASE，⑯-c 幂等）；W140 收尾批双 run `50509550118`（Build，五 job 全 success）/`50509550164`（Secret scan，success，公开 API 实取，`created` 2026-12-19T16:12:55Z），已由本波主批首笔补登 w105 §五。
- **修复面**：五份外审 P2×2 全修（A×C 520dp 对齐 / 第 7 个 ULTRA_THIN 轮次胶囊 photoGuard）+ W139-ⓓ-1 杠杆① scrim center 0.67/0.90（销账）+ P3 择修（alpha 消费钉 / resolveAnchoredOffset 分支与互斥 / y 下界）；5 个 main 文件净 +9，终态 **47776/49999（余 2223）**；新增 @Test 5（1343→1348），改名 1；**销账 W139-ⓓ-1**，零新增 ⓓ。
- **CI 实况**：主批 `b97ee12` 双 run Build `50539749495`（**failure 如实登记**——`register_late_anchor --verify-all` DRIFT L1423，主批全局替换 scanned 时误伤台账 W90 历史 sha 两处）/ Secret `50539749497`（success）；修复批1 `f2648b0` 双 run Build `50541148245`（**failure 如实登记**——UNREGISTERED_RUN，主批双 run 未登记）/ Secret `50541148293`（success）；修复批2 `4c982fb` 双 run Build `50543155405`（**success，五 job 全绿 = 本波唯一绿 Build 代码提交 = code_tree 回填对象**）/ Secret `50543155273`（success）；均公开 API 实取，红 run 不销不掩，w105 §五 全部登记。spec-w141 release `489449435`：asset 主批前上传（id 907712255，code_tree=pending 版对账 OK），收尾批替换为 code_tree 回填版（旧件 DELETE + 同名新件 POST，新 asset id **907838774**）。本波收尾批自身 tip run 由下一波首笔按契约㉒ 补登记。
- **承接链**：本波 `prev_final_evidence_tree` = `1b4d9d7`（W140 收尾批，40hex，w105 §五 补登行命中）。

## ② 证据件清单

| 件 | 内容 |
|---|---|
| `g1_archguard_w141.txt` | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 47776/49999（余 2223；core-design 10221/12600、core-design-liquid 4377/4400、core-overlay 885/900、feature-chat 3518/3520、feature-settings 3427/3500、app 1599/1600） |
| `g2_w55_w141.txt` | w55 14 锚点 / 22 认领 / 11 哨兵（持平） |
| `g3_fulltest_w141.txt` | fulltest 1348/0/0/0（+5 新判据；独占跑） |
| `g4_build_w141.txt` | localbuild 构建日志（APK 72154364 B；sha256 d396ae85…db004c9，装机实测同值） |
| `g5_device_w141.txt` | 真机行使：轮次胶囊浅 6.16 / 深 4.89（模型 6.14/4.96）；StatusLine / 用量 / meter 深 4.95 / 4.99 / 8.69；设置卡副标题浅 4.64 / 深 4.85；底部条纹 (178,188,154)/(48,61,48)；脱敏与复原记录；A 宽屏帧未行使 |
| `g6_selftest_w141.txt` | arch-guard-selftest 52/52 PASS（独占后台；HEAD=BASE） |
| `g7_secretgate_w141.txt` | w46 三路 0（scanned=2464） |
| `g9_funcshare_w141.txt` | 功能占比 68.1%（+69 行：func 47 / kdoc 22 / blank 0；<70% ⚠️ 如实登记） |
| `g10_python_tests_w141.txt` | Python 单测 203 条 OK |
| `verify_manifests_w141_final.txt` | 终态 verify 输出（回填后） |
| `shot_w141_chat_photo_light.png` | 照片壁纸 × 通透档浅色：center 0.67 后空态卡/输入胶囊可读；顶栏副标题胶囊裁切脱敏 |
| `shot_w141_chat_photo_dark.png` | 照片壁纸 × 通透档深色：胶囊实底保留、底部条纹回落（脱敏） |
| `shot_w141_round_light.png` | 流式轮次指示胶囊（第 7 面）浅色：6.16:1 + 用量/meter 实况 chip |
| `shot_w141_round_dark.png` | 流式轮次胶囊深色 4.89:1 + StatusLine「正在等待…2s」4.95 / 用量 4.99 / meter 8.69 |
| `shot_w141_settings_photo_light.png` | 设置页照片态浅色：「已应用自定义壁纸」副标题 4.64:1（W139-ⓓ-1 真机兑现） |
| `shot_w141_settings_photo_dark.png` | 设置页照片态深色：副标题 4.85:1 |
| `numbers.json` | 8 指标 × 5 载体；RECONCILE_SPEC_SHA 随波重算 |
| `MANIFEST_w141.txt` | gen-manifest 产物（逐件 sha256） |

## ③ 落地面摘要

- **A×C 交叉**：`ChatInputSlot.kt` 内层 `widthIn(max = LandscapeContentMaxWidth).fillMaxWidth()` 包住 `ChatBottomArea`；三段状态行与输入栏共用 520dp 居中列（竖屏 360dp 不变）；`ChatContentWidthTest.bottomStatusShareWidthLimitColumn` 判据。
- **第 7 面**：`ChatTopBar.kt` 轮次胶囊 `photoGuard = true`；`ultraThinWeakTextSurfacesUsePhotoGuard` 七面名单 + 调用链作用域钉；全仓 `ULTRA_THIN` 枚举无第 8 个含文本面。
- **W139-ⓓ-1 杠杆①**：`wallpaperScrimCenterAlpha` 0.46/0.60 → **0.67/0.90**（0.89 深 subtle 4.471 差 0.03 ⇒ 取满足 AA 最小实值 0.90）；卡片弱文本 3.68/3.16/3.49/2.56 → 5.71/4.53/7.41/4.54；判据改名 `cardWeakTextOnPhotoGlassAboveAaAfterScrimCenterLever` 改 ≥4.5 正控；**销账**。
- **P3**：photoGuard alpha 消费钉；`resolveAnchoredOffset` internal + require 互斥 + 双维对称 + `LiquidPopupTest` +4；`placementOffsetBottomStart` y 下界夹 margin；负控改钉旧档 0.60（2.44 / 4.41）。
- **证伪**：五波报告「KDoc 吃字符 `argin,`」在现役树不成立（`LiquidPopup.kt:108` 完整 `[margin, rootWidth − panelWidth − margin]`）。

## ④ 未行使（如实）

- A 宽屏 520dp 真机帧 ⛔ 未行使（横屏 COMPACT 本机不可达，W140-ⓓ-2 维持）；StatusLine 浅色实况帧未截（深色已实拍）；键盘开合中菜单跟随中间帧未截。
- 观感类登记为后期阶段候选：StatusLine chip 逐秒抖动 / 附件名 chip 压角 / D 面板静态近白。
- W140-ⓓ-1 多行草稿输入高度上限维持；ⓒ 全维持。销账 W139-ⓓ-1；零新增 ⓓ。

## ⑤ 数字速查

`arch-guard` PASS ok=28；**47776/49999（余 2223）**；`fulltest` **1348/0/0/0**；selftest **52/52 PASS**；w46 三路 0（scanned=2464）；APK **72154364** B；Python **203**；功能占比 **68.1%** ⚠️；verify manifests=84 rows=1156 rc=0。
