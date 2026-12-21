# W142 证据索引 — 全面漏洞修复 / bug 修复 / 性能优化 / 流畅度优化（后期阶段首波）

> **唯一外审入口**：外审只读本文件；不得要求外审读会话历史或工作区散落文件。

## ① 波次元信息

- **wave**：w142（掉帧根因修复 + P0 bug ×2 + 解码性能债销账，2026-12-20）

base = ee2087002c2f143fb4d7ab01c88cf40ea2230bf6

code_tree = 5647ab39b3990eea12e9ac12ef26345861ce2e37

final_evidence_tree = pending

prev_final_evidence_tree = ee2087002c2f143fb4d7ab01c88cf40ea2230bf6

- **prev_final_evidence_tree** 说明：`ee20870` = W141 收尾批（W141 波次最后提交 = 本波 BASE，⑯-c 幂等）；W141 收尾批双 run `50543961497`（Build，五 job 全 success）/`50543961582`（Secret scan，success，公开 API 实取，`created` 2026-12-19T21:48:38Z），已由本波主批首笔补登 w105 §五。
- **修复面**：F1 backdrop 录制缓存（`DrawBackdropNode`，stamp+尺寸双键，纯 content 重绘跳过重录；`needsBackdropRecord` 纯函数 + 四态单测）+ F2 StatusLine 秒数补位/tnum + F3 附件删除钮徽章式半悬空 + F4 `WallpaperDecoder` 流式两段解码（ⓒ-2 销账）；4 个 main 文件净 +46，终态 **47805/49999（余 2194）**；新增 @Test 9（1348→1357）；**销账 W137-ⓒ-2**，新增 ⓒ×1（W142-ⓒ-1 流式重录候选），零新增 ⓓ。
- **CI 实况**：主批 `107e994` 双 run Build `50560047025`（**failure 如实登记**——verify-manifests BAD：主批内 numbers.json 收窄 verify 源 pattern 发生在 gen-manifest 之后 ⇒ MANIFEST 哈希过期）/ Secret `50560047092`（success）；修复批1 `5647ab3` 双 run Build `50560926010`（**success，五 job 全绿 = 本波唯一绿 Build 代码提交 = code_tree 回填对象**）/ Secret `50560925956`（success）；均公开 API 实取，红 run 不销不掩，w105 §五 全部登记。spec-w142 release `489573264`：asset 主批前上传（id 908322667），numbers.json 收窄后替换（旧 DELETE + 新 908347740，pending 版对账 OK），收尾批替换为 code_tree 回填版（新 asset id 见本行更新）。本波收尾批自身 tip run 由下一波首笔按契约㉒ 补登记。
- **承接链**：本波 `prev_final_evidence_tree` = `ee20870`（W141 收尾批，40hex，w105 §五 补登行命中）。

## ② 证据件清单

| 件 | 内容 |
|---|---|
| `g1_archguard_w142.txt` | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 47805/49999（余 2194；core-design-liquid 4398/4400、feature-chat 3520/3520、core-data 3722/4500、app 1599/1600） |
| `g2_w55_w142.txt` | w55 14 锚点 / 22 认领 / 11 哨兵（持平） |
| `g3_fulltest_w142.txt` | fulltest 1357/0/0/0（+9 新判据；独占跑） |
| `g4_build_w142.txt` | localbuild 构建日志（APK 72154364 B；sha256 8d444226…0d7d，装机实测同值） |
| `g5_device_w142.txt` | 真机行使：gfxinfo 三段隔离前后对照（流式 p90 48→36 / 滚动 p50 14→8 / 打字 p90 32→23、每键 6.6→2.2 帧）；等待期 90fps 恒渲消除；脱敏记录；StatusLine 进位帧与附件条帧未行使如实 |
| `g6_selftest_w142.txt` | arch-guard-selftest 52/52 PASS（独占后台；HEAD=BASE） |
| `g7_secretgate_w142.txt` | w46 三路 0（scanned=2465） |
| `g9_funcshare_w142.txt` | 功能占比 61.1%（+54 行：func 33 / kdoc 19 / blank 2；<70% ⚠️ 如实登记） |
| `g10_python_tests_w142.txt` | Python 单测 203 条 OK |
| `verify_manifests_w142_final.txt` | 终态 verify 输出（回填后） |
| `shot_w142_wait_pre.png` | 修前等待态：三点指示器 90fps 恒渲期（7s，每帧 14ms） |
| `shot_w142_wait_post.png` | 修后等待态（F1 后仅 content 重绘） |
| `shot_w142_stream_post.png` | 修后流式吐字（光标 ▍） |
| `shot_w142_done_post.png` | 修后落定态 |
| `shot_w142_attach_menu.png` | 附件弹出菜单（LiquidPopup，F3 关联） |
| `numbers.json` | 8 指标 × 3 载体；RECONCILE_SPEC_SHA 随波重算 |
| `MANIFEST_w142.txt` | gen-manifest 产物（逐件 sha256） |

## ③ 落地面摘要

- **F1（P0 性能）**：`DrawBackdropNode.draw()` 此前每次重绘无条件 `recordLayer` 重录 backdrop+blur——流式吐字每 120ms 变文本 ⇒ 全量重录（p90=48ms = 预算 4.3 倍）；等待期三点指示器 90fps 恒渲（14ms/帧）；打字每键重录（p90=32ms）。修后 stamp+尺寸双键缓存，`needsBackdropRecord` 纯函数裁决（`||`↔`&&`、`!=`↔`==` 变异必红）。
- **F2（P0 bug）**：`chat_status_waiting` `%1$ds`→`%1$2ds` + StatusLine `fontFeatureSettings="tnum"`——9→10 进位时 chip 宽度恒定（修前逐秒跳宽）。
- **F3（P0 bug）**：删除钮 `align(TopEnd)` → `align(TopEnd).offset(x = 8.dp, y = (-8.dp))` 徽章式半悬空 + 条顶 padding 10dp——整钮叠角盖缩略图/chip 内容（外审「压角」）根除。
- **F4（P1 性能）**：`BoundedRead.bytes`（≤32MB byte[]）+ `decodeByteArray` → `openFileDescriptor` 预检 + `openInputStream`×2 + `decodeStream`——解码峰值从「源字节+位图」降到「位图」（ⓒ-2 销账）。

## ④ 未行使（如实）

- StatusLine 9→10 进位帧未捕（端点首字快，等待窗口 <1s；宽度恒定由 JVM 判据两钉承担）。
- 附件条删除钮徽章真机帧未捕（LiquidPopup focusable 弹层经 adb 盲点交互不稳定 + 系统选择器在测机不可用；几何修复由源码钉判据承担）。
- 打字 p90=23ms 仍超 11.1ms 预算（输入框玻璃 offscreen 重合成，独立取证候选）；冷启动/首帧未测；APK 体积未动。
- W142-ⓒ-1（流式跟随重录）登记不扩面；ⓒ 其余全维持；ⓓ 全维持不代裁。

## ⑤ 数字速查

`arch-guard` PASS ok=28；**47805/49999（余 2194）**；`fulltest` **1357/0/0/0**；selftest **52/52 PASS**；w46 三路 0（scanned=2465）；APK **72154364** B；Python **203**；功能占比 **61.1%** ⚠️；verify manifests=85 rows=1172 rc=0。
