# W226 证据索引

wave = w226
head = 28e825a67bf86b9da942454b9249bbcbc85d8bcc09b92867d68a9ef84caf299f（代码/文档批终态 tip = 批A 28e825a；首笔 81f5c9e；BASE = bb21225）
at = 2027-01-02T10:44Z（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w226.txt | arch-guard 全量输出（PASS ok=28 vacuous=1；G10 27 模块 48158/49999） |
| g2_mutations_w226.txt | 变异必红（ⓓ-② finalize 第 4 步：c1 `|| exit $?`→`|| true` → test_anchors_failure_propagates FAILED；三态 sha 留痕） |
| g3_fulltest_w226.txt | fulltest 终值（1785/0/0/0，24 模块出 XML；EXPECTED_TESTS 1785 对账） |
| g4_apk_w226.txt | 终态 APK（71183013 B，sha256 f6410196…；装机逐字节一致；冷启 1047ms） |
| g5_device_w226.txt | 真机实测（剪贴板双态 / file_write 审批 / 逐页 UI 视觉巡检 / 零 FATAL·ANR） |
| aux_gates_w226.txt | w55 / w46 / check_endpoint_names / verify_contract_status / verify_ledger_stats / verify-wave-anchors / check-row-annotations 226 / scripts 单测 / verify-manifests 终值 |
| ci_runs_w226.txt | W226 CI run 登记（首笔补登 W225 收尾批 bb21225 双绿；证据批 push head 双 run 待回填） |
