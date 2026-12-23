# W168 证据包

- wave = w168
- head = 575b38cb9b34d5ca5d97ee163117568689cf5bc44aaf3ddb1f86e1249762df15（主批，干净树实跑）
- at = 2026-12-23T17:30Z
- dirty = 0（闸门均在干净树上实跑）

| 文件 | 内容 |
|---|---|
| g1_guard_w168.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 48459/49999（余 1540） |
| g2_mutations_w168.txt | 变异 3/3 必红（m1 速度投影 / m2 常量 0 回退 / m3 checked 恒 false）+ sha256 还原一致 |
| g3_fulltest_w168.txt | fulltest 1437/0/0/0（21 模块） |
| g4_apk_w168.txt | debug APK sha256 b1d58bcc… / 69,583,602 B / versionCode 13 / 1.0.12-debug / 装机回读一致 |
| g5_device_w168.txt | F2 checked 翻转（true→false→true）+ F1 fling 100ms 快扫顺势开 + calculator/流式回归 + FATAL=0 |
| aux_gates_w168.txt | verify 终值（收尾批回填，18 份 149 行 rc=0）/ w46 scanned=1222 rc=0 / 脚本单测 203 / w55 OK |
| ci_runs_w168.txt | 新仓 CI run 登记（首推双 success + W167 tip 补登记 + 停发正式版说明） |

final_evidence_tree = 见收尾批提交
