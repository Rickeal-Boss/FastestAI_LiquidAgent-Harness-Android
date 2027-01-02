# W224 证据索引

wave = w224
head = 3a59a2ef7e3b69c7bc9e8890fa4ffda5ad3fd263ca184bfc89ec5d1ca8066d5c（代码批终态 tip = 批B 3a59a2e；首笔 0440cb2；批A cd41903；BASE = 37e9f4c）
at = 2027-01-02T07:05Z（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w224.txt | arch-guard 全量输出（PASS ok=28 vacuous=1；G10 27 模块 48158/49999） |
| g2_mutations_w224.txt | 变异必红（剪贴板开关装配钉：c1 AppContainer RunnerKey allowClipboard→false → FAILED failures=1；三态 sha 留痕） |
| g3_fulltest_w224.txt | fulltest 终值（1785/0/0/0，24 模块出 XML；head 锚 3a59a2e；EXPECTED_TESTS 1785 对账） |
| g4_apk_w224.txt | 终态 APK（71183013 B，sha256 f6410196…；装机逐字节一致；冷启 1305ms） |
| g5_device_w224.txt | 真机行使（剪贴板读取设置页开关双态 + 持久化 + 结构化回归 ✅） |
| aux_gates_w224.txt | w55 / w46 / check_endpoint_names / verify_contract_status / verify_ledger_stats / verify-wave-anchors / check-row-annotations 224 / scripts 单测 / verify-manifests 终值 |
| ci_runs_w224.txt | W224 CI run 登记（首笔补登 37e9f4c 双绿；本波 push head 双 run） |
