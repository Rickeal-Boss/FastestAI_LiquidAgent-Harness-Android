# W218 证据索引

wave = w218
head = 56e5548ef493ac0bb8a84d910daa5f31f1025658b443f659967ea03c7589f269（代码批终态 tip = 批6b 56e5548；首笔 c451aea；BASE = 6db6858）
at = 2027-01-01T07:38Z（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w218.txt | arch-guard 全量输出（PASS ok=28 vacuous=1；G10 27 模块 48580/49999；core-chat-state 1285/1500、core-data 4164/4500、AgentRunner 170/200） |
| g2_mutations_w218.txt | 变异必红 9/9（Tab 坞 m1–m5 / 结构化输出 s1–s4；三态 sha 留痕，restored_ok 全 True） |
| g3_fulltest_w218.txt | fulltest 终值（1765/0/0/0，239 XML，24 模块出 XML） |
| g4_apk_w218.txt | 终态 APK（72633705 B，sha256 00858eb0…；干净树 56e5548 构建） |
| g5_device_w218.txt | 真机行使（Tab 坞修前复现 16 帧 + 修后核对 / 页签点击回落根链 / 结构化输出 UI+D1+D2 / journal 145:145 / FATAL 0） |
| aux_gates_w218.txt | w55 / check_endpoint_names / ledger-symbol / verify_contract_status / verify-wave-anchors 正负控 / scripts 单测 246 / selftest 57/57 / row-annotations 218 / verify-manifests 终值 |
| ci_runs_w218.txt | W218 推送双 run（Build/Secret，收尾批回填） |
