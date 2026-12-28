# W196 证据索引

wave = w196
head = 7ca4e7262e462b8da51f29e708012cfb52665e24d7fb2fcbfd887858e50ded8d（批1修正 = 本波最后代码提交）
提交链：首笔 c835aa3（契约㉒补登）→ 批1 77f7875 → 批2 96f8287 → 批3 2efefef → 批4 4971c01 → 批1修正 7ca4e72
发版：无（不打 tag、不跑 release.yml，versionCode 15 / 1.0.14 冻结）

| 纸 | 内容 |
|---|---|
| g1_guard_w196.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 49542/49999（较 W195 +196）；G13 219 测试文件 |
| g2_mutations_w196.txt | 变异 16/16 必红（首轮 15/16，m08 收紧断言后复跑 RED）；sha256 全字节还原一致 |
| g3_fulltest_w196.txt | fulltest 1629/0/0/0（22 模块，219 XML）；+28 @Test（1601→1629）；EXPECTED_TESTS 1629 / CURRENT_WAVE 196 |
| g4_apk_w196.txt | 终态 debug 包 69770754 B，sha256 55eb33db… 装机回读一致；lint CI baseline gate success；G10 49542/49999 |
| g5_device_w196.txt | 终态包主链 777*13= → 10101（思考块实出）+ 抽屉新建对话重置 + 多轮 12*12=/7*8= + 设置页冒烟 + 滚动/打字 gfxinfo 信息样本；logcat 43157 行 FATAL/ANR 0；journal 122/122 配平 |
| aux_gates_w196.txt | w55 OK 认领 22 / w46 scanned 终值 / verify_contract_status 32 行对账（含 LIVE/MECHANISM 基线）/ 台账符号 / 行注记 / scripts 单测 224 / verify-manifests |
| ci_runs_w196.txt | 各批公开 API 实查四字段（首笔/批1/批2/批3/批4/批1修正 + 后续文档/证据/收尾按节点补登） |
| MANIFEST_w196.txt | 本目录清单（gen-manifest.py 196 生成 + verify-manifests.py 复算） |
