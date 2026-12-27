# W193 证据索引

wave = w193
head = 73115cca346c67603374ce8e0ac8d1b7662ca2d2e1849d14dc42b4f481d354aa（批1 = 本波最后代码提交）
提交链：首笔 24afcfe（契约㉒补登）→ 批1 73115cc（代码终态）→ 文档批 8c84709 → 证据批 → 收尾批
发版：无（不打 tag、不跑 release.yml，versionCode 15 / 1.0.14 冻结）

| 纸 | 内容 |
|---|---|
| g1_guard_w193.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 49305/49999（余 694，+30）；core-chat 595/680、core-chat-state 1489/1500、core-context 1610/1650、core-agent-loop 3094/3100、core-data 4337/4500、feature-chat 3520/3520、feature-settings 3496/3500、app 1600/1600；G13 216 测试文件 |
| g2_mutations_w193.txt | 变异 13/13 必红（FILTERED 消费端、MCP 撤销非敏感头/大小写双键、run 快照×2、技能引用过滤、恢复落盘、装配钉、恢复 IO、no_endpoint 账、压缩账行、设置 load IO、activeEndpoint IO）；sha256 全字节还原一致 |
| g3_fulltest_w193.txt | fulltest 1594/0/0/0（21 模块 + 1 豁免；+14 @Test；EXPECTED_TESTS 1594 / CURRENT_WAVE 193） |
| g4_apk_w193.txt | 终态 debug 包 71244624 B，sha256 3e6b9d2c… 装机回读一致；lint 59w2h（基线持平） |
| g5_device_w193.txt | 终态包：主链 777*13= → 10101（2.4k in / 90 out，94.2%，2352 cached）+ 设置页冒烟；logcat 13,336 行本次会话零崩溃/ANR；journal 新 run 0ad30dd0… 成对（activeMs=7055 tools=1） |
| aux_gates_w193.txt | w46 终值 / w55 OK / 台账符号 / 行注记 NO_IDS / scripts 单测 / lint / verify-manifests |
| ci_runs_w193.txt | 首笔/批1 双 run 公开 API success；文档批/证据批按节点补登 |
| MANIFEST_w193.txt | 本目录清单（gen-manifest.py 193 生成 + verify-manifests.py 复算） |
