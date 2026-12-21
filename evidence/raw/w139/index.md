# W139 证据索引 — 五份外审报告核实修复波

> **唯一外审入口**：外审只读本文件；不得要求外审读会话历史或工作区散落文件。

## ① 波次元信息

- **wave**：w139（五份外审报告核实修复波，2026-12-19）

base = b8a0d5054894ce3b7dd92bfb85b226f8e4f18f40

code_tree = 8129141c6effb34c52bbc8c303895d7ddf13a059

final_evidence_tree = pending

prev_final_evidence_tree = b8a0d5054894ce3b7dd92bfb85b226f8e4f18f40

- **prev_final_evidence_tree** 说明：`b8a0d50` = W138 最终收尾批（W138 波次最后提交 = 本波 BASE，⑯-c 幂等）；W138 最终收尾批仅 Secret scan run `50479918137`（success；纯 docs 不触发 Build，公开 API 实取），已由本波首笔补登 w105 §五。
- **修复面**：五份外审报告 P2×4 全修 + P3 择修；10 个 main 文件（+90/−17，净 +73），终态 **47680/49999（余 2319）**；新增 ⓓ×1（照片态卡片路径弱文本，待字面裁决），零销账。
- **CI 实况**：主批 `8129141` 双 run 均 success（Build `50489644014` 五 job 全 success——主批即唯一绿 Build 代码提交 = code_tree / Secret `50489644008` success；首推即绿）；spec-w139 资产主批前上传（release 489084818 / asset 905969922，code_tree 主批 sha 版）；收尾批回填 code_tree 并登记主批双 run（w105 §五）；本波收尾批自身 run 由下一波首笔承接。
- **承接链**：本波 `prev_final_evidence_tree` = `b8a0d50`（W138 最终收尾批，40hex，w105 §五 补登行命中）。

## ② 证据件清单

| 件 | 内容 |
|---|---|
| `g1_archguard_w139.txt` | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 47680/49999（余 2319；core-design 10126/12600、core-overlay 885/900、feature-chat 3517/3520、feature-settings 3427/3500、app 1599/1600） |
| `g2_w55_w139.txt` | w55 14 锚点 / 22 认领 / 11 哨兵（持平） |
| `g3_fulltest_w139.txt` | fulltest 1334/0/0/0（+4 新判据；独占跑） |
| `g4_build_w139.txt` | localbuild 构建日志（APK 72153500 B；sha256 3d24a922…c225fda，装机实测同值） |
| `g5_device_w139.txt` | 真机行使：照片壁纸 × 通透档 × 明暗；ULTRA_THIN 弱文本实底 6.06/6.18/4.95/4.95；守底带顶缘渐隐（逐 2px 最大差 5/4）；脱敏声明；复原记录 |
| `g6_selftest_w139.txt` | arch-guard-selftest 52/52 PASS（独占后台；HEAD=BASE） |
| `g7_secretgate_w139.txt` | w46 三路 0（scanned=2426） |
| `g9_funcshare_w139.txt` | 功能占比 41.1%（37/90，L3 硬字符口径） |
| `g10_python_tests_w139.txt` | Python 单测 203 条 OK |
| `shot_w139_chat_photo.png` | 照片壁纸对话页（浅色 + 通透档；ULTRA_THIN 实底胶囊 + 守底带渐隐；端点副标题打码） |
| `shot_w139_chat_photo_dark.png` | 照片壁纸对话页（深色 + 通透档；深色实底胶囊 + 渐隐守底带；打码） |
| `shot_w139_settings_photo.png` | 照片壁纸设置页（浅色，外观组：通透选中 / 已应用自定义壁纸 / 恢复默认） |
| `shot_w139_settings_photo_dark.png` | 照片壁纸设置页（深色，外观组） |
| `shot_w139_settings_top.png` | 照片壁纸设置页顶部（端点名打码） |
| `numbers.json` | 8 指标 × 5 载体；RECONCILE_SPEC_SHA 随波重算 |
| `MANIFEST_w139.txt` | gen-manifest 产物（逐件 sha256） |
| `verify_manifests_w139_final.txt` | 终态 verify 输出：manifests=82 rows=1123 rc=0 |

## ③ 修复面摘要

- **P2-1a 修复**：`liquidGlass(photoGuard = true)` 照片态护读实底（wallpaperSolid × `WALLPAPER_INPUT_GUARD_ALPHA_LIGHT/DARK` 0.78/0.88，叠在玻璃底色之上、内容与描边之下）—— 6 个 ULTRA_THIN 弱文本面接线（未选 chip / 输入框 / 顶栏胶囊 / 对话输入胶囊 / 附件条 / 未选导航项）；模型最劣 浅 subtle 5.83 / 深 subtle 4.85；负控 无实底 2.89/2.44、实底 0.70 深色 4.41。
- **P2-1b 处置**：卡片路径 muted/subtle（3.68/3.16/3.49/2.56）<4.5 ⇒ **不代裁 ⓓ（W139-ⓓ-1）** + 模型值判据钉死；GlassScaffold KDoc 口径统一。
- **P2-2 修复**：接线声明级钉 → 消费点钉（`scrim?.let(::drawRect)` / `val isDark = LocalGlassColors.current.isDark` / WallpaperFade 照片分支 / `decodedUri = wallpaperUri.ifBlank { "" }` / `decoding = LocalWallpaperDecoding.current` / `photoGuardColorState` 绘制期读 + `drawRoundRect(color = photoGuardColor…)`）+ COMPACT 档钉 + 守底 isDark 实参钉。
- **P2-2c 修复**：release 顺序钉 → 定义恰 1 / 调用恰 2 计数钉 + launcher 区间钉 + 恢复默认行行钉。
- **P3 择修**：`Modifier.photoInputGuard` 10dp 顶缘渐隐；`WALLPAPER_INPUT_GUARD_ALPHA_LIGHT/DARK` 常量解耦；KDoc 措辞订正。

## ④ 未行使（如实）

- 卡片路径弱文本（onGlassMuted / onGlassSubtle）仍 <4.5：**W139-ⓓ-1**，三杠杆涉全局配色/观感，呈字面裁决。
- Chip / 附件条 / 导航项 ULTRA_THIN 实底：JVM 矩阵 + 接线钉覆盖；真机帧未单独截取（设置页无 chip）。
- StatusLine / 用量 / meter 实况文本帧未行使（免费池额度不为本波消耗）；横屏 COMPACT 真机不可达（ColorOS 权限策略）；「读取中」中间帧未捕获（解码 < 截图往返）。

## ⑤ 数字速查

`arch-guard` PASS ok=28；**47680/49999（余 2319）**；`fulltest` **1334/0/0/0**；selftest **52/52 PASS**；w46 三路 0（scanned=2426）；APK **72153500** B；Python **203**；功能占比 **41.1%**。
