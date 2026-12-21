# W137 证据索引 — 三席自主审查修复波

> **唯一外审入口**：外审只读本文件；不得要求外审读会话历史或工作区散落文件。

## ① 波次元信息

- **wave**：w137（三席自主审查修复波，2026-12-19）

base = f4fc54d98b7bddd239dc7cd487d8e3d0a5c14734

code_tree = 792c0910021153a723ad476aa529deef7d70038c

final_evidence_tree = pending

prev_final_evidence_tree = f4fc54d98b7bddd239dc7cd487d8e3d0a5c14734

- **prev_final_evidence_tree** 说明：`f4fc54d` = W136 文档收尾批（W136 波次最后提交 = 本波 BASE，⑯-c 幂等）；W136 绿 Build 代码提交 `5c3c857919…` 五 job 全 success 见 w105 §五。
- **CI 实况**：主批 `2a4214a` 双 run 红（Build `50414587156`：index-anchors 四字段形态 + paper-timeline at 未来；Secret `50414587000`：g5 设备序列号）—— 修复批订正后重跑；W136 修复批3 双 run（`50387470784` / `50387470797`，五 job 全 success）本波首笔补登 w105 §五；spec-w137 资产主批前上传。
- **承接链**：本波 `prev_final_evidence_tree` = `5c3c857`（登记于 w105 §五 修复批3 行，40hex 命中）。

## ② 证据件清单

| 件 | 内容 |
|---|---|
| `g1_archguard_w137.txt` | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 47579/49999（app 1599/1600、feature-chat 3519/3520 贴线合规） |
| `g2_w55_w137.txt` | w55 14 锚点 / 22 认领 / 11 哨兵（持平） |
| `g3_fulltest_w137.txt` | fulltest 1328/0/0/0（独占跑） |
| `g4_build_w137.txt` | localbuild 构建日志（APK 72145024 B；sha256 1742695c… 重录 / 23548c50… 装机一致，zip 元数据差异如实注明） |
| `g5_device_w137.txt` | 真机行使：纯黑/纯白/深色量化（7.81/5.71/4.96、9.59/6.71/11.59、8.27/6.67）+ 副标题序列 + 横屏不可达登记 + deviceLogTail 脱敏 |
| `g6_selftest_w137.txt` | arch-guard-selftest 52/52 PASS（独占后台；HEAD=BASE） |
| `g7_secretgate_w137.txt` | w46 三路 0（scanned=2381） |
| `g9_funcshare_w137.txt` | 功能占比 45.7%（37/81，L3 硬字符口径） |
| `g10_python_tests_w137.txt` | Python 单测 203 OK |
| `shot_w137_chat_black.png` | 纯黑壁纸对话页照片态（浅色；端点副标题马赛克） |
| `shot_w137_chat_white.png` | 纯白壁纸对话页照片态（浅色；马赛克） |
| `shot_w137_chat_white_dark.png` | 纯白壁纸对话页照片态（深色；马赛克） |
| `shot_w137_settings_black_top.png` | 纯黑壁纸设置页顶部（无敏感区） |
| `numbers.json` | 8 指标 × 5 载体；RECONCILE_SPEC_SHA 随波重算 |
| `MANIFEST_w137.txt` | gen-manifest 产物（逐件 sha256） |
| `verify_manifests_w137_final.txt` | 终态 verify 输出：manifests=80 rows=1091 rc=0（收尾批替换 code_tree 回填版） |

## ③ 修复面摘要

- **P2×4 全修**：C1 scrim 档位按纯黑/纯白复校 + 极端档入组；U1 Brush cache 提升；U2 横屏 COMPACT 契约兑现；Q1 护读带 alpha const 同源。
- **P3 择修 ×8**：U3+Q2 decoding 派生重构；U4 release 旧授权（W136-ⓒ-3 已修复待销账）；Q3 行数订正；Q4/C3 笔误与悬空引用；U7 KDoc 补注；C6/C8 判据补钉；C2/C4/C5 注明。
- **判据自证**：判据测试当场抓住主理人算术错误（浅色 0.40 对纯黑初算 5.07 → 实测 3.03），依实测修正声明。

## ④ 未行使（如实）

- 横屏 COMPACT 真机不可达（ColorOS 权限策略）——JVM 断点单测 + 几何推演覆盖。
- 「读取中」中间帧未捕获（解码 < 截图往返）——终态序列 + 派生态源码钉覆盖。
- 抽屉/状态栏分帧未重复行使（core-overlay 零改动）。

## ⑤ 数字速查

`arch-guard` PASS ok=28；**47579/49999（余 2420）**；`fulltest` **1328/0/0/0**；selftest **52/52 PASS**；w46 三路 0（scanned=2381）；APK **72145024** B；Python **203**；功能占比 **45.7%**。
