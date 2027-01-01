# W220 证据索引

wave = w220
head = 5f7889cd90ffe1144420c45031acab7dc5542e689f06b01af0ef465fea02f1e4（代码批终态 tip = 5f7889c；首笔 a4de596；BASE = 80d7872）
at = 2027-01-01T15:22Z（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w220.txt | arch-guard 全量输出（PASS ok=28 vacuous=1；G10 27 模块 48028/49999；腾行后 48618→48028） |
| g2_mutations_w220.txt | 变异必红（finalize step 3 3b-ext 复扫两条负控：m1 传播 / m2 缺脚本检查，2/2 RED，三态 sha 留痕） |
| g3_fulltest_w220.txt | fulltest 终值（1769/0/0/0，24 模块出 XML；告警行路径脱敏 `<workspace>`） |
| g4_apk_w220.txt | 终态 APK（72467669 B，sha256 feb888a9…；干净树 5f7889c 构建；三步法装机 Success） |
| g5_device_w220.txt | 真机行使（W14-11 多模态真图再测第 2 次 ✅PASS：左红方块/右绿圆 → 语义回读「Left is red, right is green.」；端点配置与 UI 视觉核对） |
| aux_gates_w220.txt | w55 / check_endpoint_names / ledger-symbol / verify_contract_status / verify-wave-anchors 正负控 / scripts 单测 266 / row-annotations 220 / verify_ledger_stats / w46 / verify-manifests 终值 |
| ci_runs_w220.txt | W220 推送双 run（Build/Secret，收尾批回填） |
