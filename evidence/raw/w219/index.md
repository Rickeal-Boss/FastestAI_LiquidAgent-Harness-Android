# W219 证据索引

wave = w219
head = bbf86e552c70f56c9e23aa6a1a0a1ab4c1ddfb518fe24347ef0750c1dc0ae61d（代码批终态 tip = bbf86e5；首笔 c88d69a；BASE = 966957f）
at = 2027-01-01T11:56Z（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w219.txt | arch-guard 全量输出（PASS ok=28 vacuous=1；G10 27 模块 48618/49999；core-design 10811/12600、core-design-liquid 3464/4500、core-model 2384/2600） |
| g2_mutations_w219.txt | 变异必红（批B 6 / 批C 3 / 批D 2；reviewer 4 条独立复核 RED） |
| g3_fulltest_w219.txt | fulltest 终值（1769/0/0/0，239 XML，24 模块出 XML） |
| g4_apk_w219.txt | 终态 APK（71707117 B，sha256 841befb5…；干净树 bbf86e5 构建） |
| g5_device_w219.txt | 真机行使（W6-05 clipboard get 被 policy 拦 / set 仍弹审批卡；W14-11 再测 ⛔vacuous 端点 503→403） |
| aux_gates_w219.txt | w55 / check_endpoint_names / ledger-symbol / verify_contract_status / verify-wave-anchors 正负控 / scripts 单测 264 / row-annotations 219 / verify_ledger_stats / verify-manifests 终值 |
| ci_runs_w219.txt | W219 推送双 run（Build/Secret，收尾批回填） |
