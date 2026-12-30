# W209 证据索引

wave = w209
head = 2a93fe810fea2a82018526be604f2b7882097d7ebdc75696ab8cba4907ccbc83（批1 = 本波代码提交）
at = 2026-12-30T02:4xZ（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w209.txt | 干净树 arch-guard 全量输出（PASS ok=28；G10 26 模块 49379/49999） |
| g3_fulltest_w209.txt | 干净树 fulltest 终值（1678/0/0/0） |
| g4_apk_w209.txt | 终态 APK（71401520 B，sha256 94c15970…） |
| g5_device_w209.txt | 真机冒烟（Token 用量屏 7.9k/3 次、新脚注上屏、l2Runs=0 不显示行、COLD 1341ms） |
| aux_gates_w209.txt | w55 / w46 / verify-manifests / verify_contract_status / scripts 单测 |
| ci_runs_w209.txt | W208 终态 tip 补登 + 本波代码批 runs |
| MANIFEST_w209.txt | 清单（finalize-evidence 生成并复算） |

无 release_vX（不发正式版）。本波无独立变异（L2 链路由新 @Test 3 条承重）。
