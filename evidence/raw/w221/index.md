# W221 证据索引

wave = w221
head = ac111b199a4198d4282bb265cd0cf3e88c76c68c69a4abcb0c91788e9b6be32f（代码批终态 tip = ac111b1；首笔 599da5c；批1 a6dcab2；BASE = c9baa43）
at = 2027-01-02T02:00Z（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w221.txt | arch-guard 全量输出（PASS ok=28 vacuous=1；G10 27 模块 48048/49999；P2 修复 + G11 拆分后最终树） |
| g2_mutations_w221.txt | 变异必红（GEN_RE POSIX 盘符挂载形第十二态两条负控：m1 删 POSIX_RE 段 / m2 删探针清理行，2/2 RED，三态 sha 留痕） |
| g3_fulltest_w221.txt | fulltest 终值（1769/0/0/0，239 XML，24 模块出 XML + 3 豁免；head 锚 ac111b1） |
| g4_apk_w221.txt | 终态 APK（70006931 B，sha256 e2190036…；净态构建确定性删包×2 A==B；三步法装机 Success） |
| g5_device_w221.txt | 真机行使（结构化回归 14 项 + P2/P3 修复复验 + 最终包重装全项通过；W14-11 视觉复测 ✅PASS） |
| aux_gates_w221.txt | w55 / check_endpoint_names / ledger-symbol / verify_contract_status / verify-wave-anchors / verify_ledger_stats / check-row-annotations 221 / scripts 单测 / w46 / verify-manifests 终值 |
| ci_runs_w221.txt | W221 推送双 run（Build/Secret，收尾批回填） |
