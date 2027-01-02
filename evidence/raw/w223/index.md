# W223 证据索引

wave = w223
head = 7b3372ae088f562dd3b733305205712c9ec2ecb4a36792a562fe606404af9ce1（代码批终态 tip = 批B 7b3372a；首笔 7ac48a9；批A 34a9c5a；BASE = 6d5b523）
at = 2027-01-02T05:05Z（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w223.txt | arch-guard 全量输出（PASS ok=28 vacuous=1；G10 27 模块 48101/49999） |
| g2_mutations_w223.txt | 变异必红（CI/本地正则同步单测：c1 CI 侧 POSIX_RE {2,}→{3,} → FAILED；1/1 RED，三态 sha 留痕） |
| g3_fulltest_w223.txt | fulltest 终值（1781/0/0/0，24 模块出 XML；head 锚 7b3372a；EXPECTED_TESTS 1781 对账） |
| g4_apk_w223.txt | 终态 APK（71183013 B，sha256 d629d41f…；与 W222 同哈希；装机逐字节一致；冷启 1320ms） |
| g5_device_w223.txt | 真机行使（视觉链路复测 ✅ + 审批拒绝路径 ✅ + 11 页 UI 巡检 ✅ + 结构化回归 ✅） |
| aux_gates_w223.txt | w55 / w46 / check_endpoint_names / verify_contract_status / verify_ledger_stats / verify-wave-anchors / check-row-annotations 223 / scripts 单测 / verify-manifests 终值 |
| ci_runs_w223.txt | W223 CI run 登记（首笔补登 6d5b523 双绿；本波 push head 双 run） |
