# W208 证据索引

wave = w208
head = 82e049626314723208dcf966c4722e9b0b0e605d5ab0307620e846dcd9d55f50（批1 = 本波代码提交）
at = 2026-12-29T18:2xZ（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w208.txt | 干净树 arch-guard 全量输出（PASS ok=28；G10 26 模块 49323/49999） |
| g3_fulltest_w208.txt | 干净树 fulltest 终值（1675/0/0/0） |
| g4_apk_w208.txt | 无 APK 变更（终态 APK 同 W207 70741992 B db2b4950…） |
| g5_device_w208.txt | ⛔不适用（无真机面） |
| aux_gates_w208.txt | w55 / w46 / verify-manifests / verify_contract_status / scripts 单测（229） |
| ci_runs_w208.txt | W207 终态 tip 补登 + 本波代码批 runs |
| MANIFEST_w208.txt | 清单（gen-manifest 生成 + verify-manifests 复算） |

无 release_vX（不发正式版）。本波无独立变异（finalize-evidence 5 条行为用例承重）。
