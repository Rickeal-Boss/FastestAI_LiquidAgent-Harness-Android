# W195 证据索引

wave = w195
head = c1a581947df506822bdd8f2cc10a41b439bf86c61a8c2ab23a15f9c7593f75c9（批1修正 = 本波最后代码提交）
提交链：首笔 10e9973（契约㉒补登）→ 批1 8b83f7f → 批1修正 c1a5819（代码终态）→ 文档批 → 证据批 → 收尾批
发版：无（不打 tag、不跑 release.yml，versionCode 15 / 1.0.14 冻结）

| 纸 | 内容 |
|---|---|
| g1_guard_w195.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 49346/49999（余 653，+29）；G13 217 测试文件 |
| g2_mutations_w195.txt | 变异 9/9 必红（思考节流三处 + appendDeltas + 解冻调度 + 状态标记/替身机制/文件名字面量/禁用短语）；sha256 全字节还原一致 |
| g3_fulltest_w195.txt | fulltest 1601/0/0/0（21 模块 + 1 豁免，217 XML；+4 @Test；EXPECTED_TESTS 1601 / CURRENT_WAVE 195） |
| g4_apk_w195.txt | 终态 debug 包 71999912 B，sha256 0ae9dba6… 装机回读一致；lint CI baseline gate success；G10 49346/49999 |
| g5_device_w195.txt | 终态包主链 777*13= → 10101（思考块实出）+ 多轮工具链 + 设置页冒烟 + 滚动/打字 gfxinfo 信息样本；logcat 38072 行 FATAL/ANR 0；journal 238 行 119/119 配平 |
| aux_gates_w195.txt | w55 OK 认领 22 / w46 scanned 终值 / verify_contract_status 32 行对账 / 台账符号 / 行注记 / scripts 单测 221 / verify-manifests |
| ci_runs_w195.txt | 首笔/批1/批1修正公开 API 实查四字段（含批1 Secret 首红与修正转绿，不销不掩）；文档/证据/收尾批按节点补登 |
| MANIFEST_w195.txt | 本目录清单（gen-manifest.py 195 生成 + verify-manifests.py 复算） |
