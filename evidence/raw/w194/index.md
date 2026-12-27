# W194 证据索引

wave = w194
head = b0ff3650743bf582f5d231e361e61f30c516be9ba41d975962f86bd38d786b66（批1 = 本波最后代码提交）
提交链：首笔 96ce72b（契约㉒补登）→ 批1 b0ff365（代码终态）→ 文档批 → 证据批 → 收尾批
发版：无（不打 tag、不跑 release.yml，versionCode 15 / 1.0.14 冻结）

| 纸 | 内容 |
|---|---|
| g1_guard_w194.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 49317/49999（余 682，+12）；core-context 1611/1650、core-data 4348/4500；顶格/贴线模块零变化；G13 216 测试文件 |
| g2_mutations_w194.txt | 变异 7/7 必红（enforce 默认参数 / activeEndpoint 半包 IO / MAX_DIGEST_CHARS 降档 / 停用集合消费点两处 / 契约矩阵 ✅ 存在性与 ⛔ 零引用）；sha256 全字节还原一致 |
| g3_fulltest_w194.txt | fulltest 1597/0/0/0（21 模块 + 1 豁免，216 XML；+3 @Test；EXPECTED_TESTS 1597 / CURRENT_WAVE 194） |
| g4_apk_w194.txt | 终态 debug 包 71244624 B，sha256 37822fc0… 装机回读一致；lint 59w2h（基线持平）；新 dex 含 disabledSkillSet |
| g5_device_w194.txt | 终态包：主链 777*13= → 10101（9.0s，calculator 34ms，2.4k in / 192 out，94.2%，2352 cached）+ 设置页冒烟 + 打字 gfxinfo 信息样本；logcat 25,402 行会话零 FATAL/ANR；journal 228 行 114/114 配平 |
| aux_gates_w194.txt | w55 OK 认领 22 / w46 scanned 终值 / verify_contract_status 32 行对账 / 台账符号 / 行注记 / scripts 单测 214 / lint / verify-manifests |
| ci_runs_w194.txt | 首笔/批1 双 run 公开 API success；文档批/证据批按节点补登 |
| MANIFEST_w194.txt | 本目录清单（gen-manifest.py 194 生成 + verify-manifests.py 复算） |
