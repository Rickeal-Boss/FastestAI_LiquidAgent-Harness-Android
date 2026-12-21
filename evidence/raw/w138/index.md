# W138 证据索引 — 三席自主审查修复波

> **唯一外审入口**：外审只读本文件；不得要求外审读会话历史或工作区散落文件。

## ① 波次元信息

- **wave**：w138（三席自主审查修复波，2026-12-19）

base = 9a33134afc700c1a23181481982d1f87f4067a34

code_tree = f84bdef3a2b2e8fddc920e6906c14b46e42994cb

final_evidence_tree = pending

prev_final_evidence_tree = 9a33134afc700c1a23181481982d1f87f4067a34

- **prev_final_evidence_tree** 说明：`9a33134` = W137 收尾批（W137 波次最后提交 = 本波 BASE，⑯-c 幂等）；W137 绿 Build 代码提交 `792c091`（重跑 attempt 2）五 job 全 success 见 w105 §五。
- **CI 实况**：主批 `92889b3` 双 run 红（Build `50448449901`：paper-timeline 纸头缺失 + selftest-paper 抬头 + index-anchors 承接链；Secret `50448449849` success）；修复批1 `8a7d5d1` 双 run 红（Build `50449186525`：paper-binding g6 commit 行提前 + paper-timeline g10/verify；Secret `50449186597` success）；修复批2 `6c9e7ba` 双 run 红（Build `50449496760`：UNREGISTERED_RUN 修复批1 双 run；Secret `50449496821` success）；修复批3 `31b0ca9` 纯 docs（Secret `50449972111` success，Build 按 paths-ignore 跳过）；修复批4 `f84bdef` **双 run 全绿（Build `50450621096` 五 job success = 本波唯一绿 Build 代码提交 / Secret `50450621093` success）**；spec-w138 资产主批前上传 + 收尾批替换（code_tree 回填版）。
- **承接链**：本波 `prev_final_evidence_tree` = `9a33134`（W137 收尾批，40hex，w105 §五 W137 收尾批行命中）。

## ② 证据件清单

| 件 | 内容 |
|---|---|
| `g1_archguard_w138.txt` | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 47607/49999（app 1599/1600、feature-chat 3514/3520 余 6、feature-settings 3427/3500、core-design 10058/12600） |
| `g2_w55_w138.txt` | w55 14 锚点 / 22 认领 / 11 哨兵（持平） |
| `g3_fulltest_w138.txt` | fulltest 1330/0/0/0（+2 新判据；独占重跑；首跑 core-engine 抖动 1 例隔离复跑通过后全绿） |
| `g4_build_w138.txt` | localbuild 构建日志（APK 72148976 B；sha256 e38c204a… 装机逐字节一致） |
| `g5_device_w138.txt` | 真机行使：照片壁纸 × 通透档 × 明暗两态守底带像素对账（浅 (231,230,212) / 深 (16,21,34)，模型 Δ<1/通道）+ StatusLine 未行使登记 + 脱敏声明 |
| `g6_selftest_w138.txt` | arch-guard-selftest 52/52 PASS（独占后台；HEAD=BASE） |
| `g7_secretgate_w138.txt` | w46 三路 0（scanned=2411） |
| `g9_funcshare_w138.txt` | 功能占比 52.3%（58/111，L3 硬字符口径） |
| `g10_python_tests_w138.txt` | Python 单测 203 OK |
| `shot_w138_chat_photo.png` | 照片壁纸对话页（浅色 + 通透档；守底带可见；端点副标题打码） |
| `shot_w138_chat_photo_dark.png` | 照片壁纸对话页（深色 + 通透档；深色守底带；打码） |
| `shot_w138_settings_photo.png` | 照片壁纸设置页（浅色，外观组 + 底部坞带实底） |
| `shot_w138_settings_photo_dark.png` | 照片壁纸设置页（深色，外观组 + 坞带） |
| `shot_w138_settings_top.png` | 照片壁纸设置页顶部（端点名打码） |
| `numbers.json` | 8 指标 × 5 载体；RECONCILE_SPEC_SHA 随波重算 |
| `MANIFEST_w138.txt` | gen-manifest 产物（逐件 sha256） |
| `verify_manifests_w138_final.txt` | 终态 verify 输出：manifests=81 rows=1107 rc=0（收尾批替换 code_tree 回填版） |

## ③ 修复面摘要

- **P1×2 全修**：C1 卡片路径改真实渐变底建模（scrim 浅色 center 0.40→0.46，材质×预设六格最劣 4.663）；C2 对话底栏守底带（ChatInputSlot 照片态 wallpaperSolid 0.78/0.88，深色 subtle 4.87）。
- **P2×2 全修**：U1/P2-1 release 前置（+顺序钉）；C3 KDoc 数字重算（根因 = P3-6 cream 误取，seat2 复算值链实锤）。
- **结构上收**：`WallpaperFade` + plateau 常量上收 core-design 公开单源（新文件）；`wallpaperInputGuardAlpha` 复用空态护读带常量。
- **判据**：渐变底全矩阵 + 形状钉 + 守底专测（含负控）+ 接线钉 + 空态双层极端档 + 深色负控。

## ④ 未行使（如实）

- StatusLine / 用量 / meter 实况文本帧未行使（免费池额度不为本波消耗）——守底带整带覆盖 + JVM 判据（含负控）钉。
- 横屏 COMPACT 真机不可达（ColorOS 权限策略，同 W137 登记）。
- 「读取中」中间帧未捕获（解码 < 截图往返，同 W136/W137 登记）。

## ⑤ 数字速查

`arch-guard` PASS ok=28；**47607/49999（余 2392）**；`fulltest` **1330/0/0/0**；selftest **52/52 PASS**；w46 三路 0（scanned=2411）；APK **72148976** B；Python **203**；功能占比 **52.3%**。
