# W225 证据索引

wave = w225
head = a65aa2d5652dfe3db9a7211c4208f05c4eab47268a28ee76f17b5eea6d67458c（代码批终态 tip = 批B2 a65aa2d；批A e6695e3；批B 705ce29；首笔 a5f69b3；BASE = 7f9fe62）
at = 2027-01-02T08:30Z（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w225.txt | arch-guard 全量输出（PASS ok=28 vacuous=1；G10 27 模块 48158/49999） |
| g2_mutations_w225.txt | 变异必红（ⓓ-① 扩表词条：c1 删 _WORDS 第 11 条 → SELF_FAULT 双响 → SELFTEST RESULT: RED；三态 sha 留痕） |
| g3_fulltest_w225.txt | fulltest 终值（1785/0/0/0，24 模块出 XML；head 锚 a65aa2d；EXPECTED_TESTS 1785 对账） |
| g4_apk_w225.txt | 终态 APK（71183013 B，sha256 f6410196…；装机逐字节一致；冷启 1295ms） |
| g5_device_w225.txt | 真机回归冒烟（设置页剪贴板行可见 / 开关双态 + 冷启 + 零 FATAL/ANR ✅） |
| aux_gates_w225.txt | w55 / w46 / check_endpoint_names / verify_contract_status / verify_ledger_stats / verify-wave-anchors / check-row-annotations 225 / scripts 单测 / verify-manifests 终值 |
| ci_runs_w225.txt | W225 CI run 登记（首笔补登 7f9fe62 双绿；本波 push head 双 run） |
