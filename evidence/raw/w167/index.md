# W167 证据包

- wave = w167
- head = 0279d9f1b06932f190c4a378b5805360303f23fdf6f9ad5a75264b3f51db80da（主批，单笔含 G10/G11 拆分 amend）
- at = 2026-12-23T14:40Z
- dirty = 0（闸门均在干净树上实跑）

| 文件 | 内容 |
|---|---|
| g1_guard_w167.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 48449/49999（余 1550） |
| g2_mutations_w167.txt | 变异 4/4 必红（F1' 接线：m1 传参 / m2 双写 / m3 回灌 / m4 回调）+ sha256 还原一致 |
| g3_fulltest_w167.txt | fulltest 1434/0/0/0（21 模块） |
| g4_apk_w167.txt | debug APK sha256 77e5a19f… / 71,724,620 B / versionCode 13 / 1.0.12-debug / 装机回读一致 |
| g5_device_w167.txt | F1' 开关（关/重启持久/重开恢复）+ 抽屉拖拽 38→15ms 关闸对照 + calculator/流式回归 + FATAL=0 |
| aux_gates_w167.txt | verify 终值（证据批后回填）/ w46 scanned=1214 rc=0 / 脚本单测 203 / w55 OK |

final_evidence_tree = 见收尾批提交
