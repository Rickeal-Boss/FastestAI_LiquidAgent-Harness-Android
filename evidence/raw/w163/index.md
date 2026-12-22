# W163 证据包

- wave = w163
- head = 4523187380d2750414e01aa20705b11168e9b9e4bea3ff7b1bb2e006c027d02e（主批，单笔）
- at = 2026-12-22T20:15Z
- dirty = 0（闸门均在干净树上实跑）

| 文件 | 内容 |
|---|---|
| g1_guard_w163.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 48348/49999 |
| g2_mutations_w163.txt | 变异 3/3 必红（XML 断言消息核对）+ sha256 还原一致 |
| g3_fulltest_w163.txt | fulltest 1426/0/0/0 |
| g4_apk_w163.txt | debug APK sha256 6e75666d… / versionCode 9 / 1.0.8-debug / 装机回读一致 |
| g5_device_w163.txt | 抽屉全路径功能回归 + 开合帧测量（热态 p90 21-23ms 满帧）+ FATAL=0 |
| aux_gates_w163.txt | verify 13 份 102 行 rc=0 / w46 scanned=1168 / 脚本单测 203 / w55 OK |
| ci_runs_w163.txt | 新仓 CI run 登记（Build / Secret scan / Release） | 已登记（首推/版本/Release 全 success） |
| release_v1.0.9.txt | 正式版 v1.0.9 发布记录（资产摘要 / 签名） | 已登记（APK d531f75a… v3 Verifies） |

final_evidence_tree = 9f701d25322d8bedce5cc2cce06bd45fc671029d14ba2fe524642b4f04499eca
