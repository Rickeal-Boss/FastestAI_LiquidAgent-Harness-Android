# W222 证据索引

wave = w222
head = e7bf34f2a8408a566b5033faf809d043490acbc38664ff75cfb151f3739b6340（代码批终态 tip = 批C e7bf34f；首笔 4a97a0f；批B ac12d97；批D1 a9e8849；批D2 1149a3b；BASE = e34e577）
at = 2027-01-02T04:20Z（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w222.txt | arch-guard 全量输出（PASS ok=28 vacuous=1；G10 27 模块 48101/49999；八页遮挡 + 单源常量后最终树） |
| g2_mutations_w222.txt | 变异必红（GEN_RE 引号闭合分支：c1 删引号分支 → STATE12f 必红，1/1 RED，三态 sha 留痕） |
| g3_fulltest_w222.txt | fulltest 终值（1781/0/0/0，24 模块出 XML；head 锚 e7bf34f；EXPECTED_TESTS 1781 对账） |
| g4_apk_w222.txt | 终态 APK（71183013 B，sha256 d629d41f…；装机逐字节一致；三步法装机 Success；冷启 1377ms） |
| g5_device_w222.txt | 真机行使（十页收起态遮挡 + 展开态玻璃带 + 结构化回归全 ✅；端点两页 bounds 一致：列表页逐字一致 / 编辑页补全写法、位置不变） |
| aux_gates_w222.txt | w55 / w46 / w46 selftest / check_endpoint_names / verify_contract_status / verify_ledger_stats / verify-wave-anchors / check-row-annotations 222 / scripts 单测 / verify-manifests 终值 |
| ci_runs_w222.txt | W222 CI run 登记（首笔补登 5b36220 双绿 + e34e577 Secret；本波 push head 双 run 由 W223 首笔回填） |
