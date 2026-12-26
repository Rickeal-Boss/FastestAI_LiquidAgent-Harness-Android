# W187 证据索引

wave = w187
head = c53e42138a67e23d9e79f58a539b9d58f9893a1e28a4b24d512f176484cc9cb8（批2 = 本波最后代码提交）
提交链：e10cbbb（首笔，契约㉒补登 W186 收尾批 tip 81d8459 双 run）→ 3887513（批1，P3-1/P3-2 + 判据 g2/c2）→ c53e421（批2，P3-3 + g1/g3 + 常量 1543/187 + 台账 W186 段去重）→ 证据批 → 收尾批
发版：无（不打 tag、不跑 release.yml、versionCode 15 / 1.0.14 冻结）

| 纸 | 内容 |
|---|---|
| g1_guard_w187.txt | arch-guard PASS ok=28 vacuous=1 violation=0；全仓 49045/49999（余 954）；core-chat-state 1498/1500、feature-chat 3520/3520（卡线）、feature-settings 3498/3500、app 1596/1600、core-data 4184/4500；G13 203 个测试文件 |
| g2_mutations_w187.txt | 变异 12/12 必红（m1–m12；单点注入 + 清旧 XML + --tests 精确过滤；sha256 全还原一致） |
| g3_fulltest_w187.txt | fulltest 1543/0/0/0（21 模块 + 1 豁免；203 个 TEST-*.xml；+2 @Test；EXPECTED_TESTS 1543 / CURRENT_WAVE 187） |
| g4_apk_w187.txt | debug 包 72,125,152 B，sha256 f62ed4f5… 装机回读一致；lint 59 warnings 2 hints（0 errors，基线持平） |
| g5_device_w187.txt | 真机：冷启 3 样本 COLD WaitTime 1046/1046/1033ms（TotalTime 1035/1037/1028）；主链 777*13=→10101、新对话→88*3=→calculator 44ms→264；TempW187 端点添加（40 B 密文）→列表页删除→清单 0 命中、密文消失；journal 206 行 103/103 配平；FATAL=0/ANR=0/崩溃 0 |
| aux_gates_w187.txt | w46 scanned=1454 rc=0 / w55 OK（+3 CLAIM_EXEMPT）/ 台账符号 refs=81/126 / scripts 205 OK / lint 59w2h / verify-manifests 37 份 300 行 rc=0 |
| ci_runs_w187.txt | GitHub Actions run 四字段（公开 API 实查）：主批 head c53e421 双绿（Build 51925592930 / Secret 51925592972，首推即绿）+ 证据批 82a4af1 双绿（Build 51926160338 / Secret 51926160311）；收尾批 tip 双 run 由 W188 首笔补登 |
| MANIFEST_w187.txt | 本目录八件清单（gen-manifest.py 187 生成 + verify-manifests.py 复算） |
