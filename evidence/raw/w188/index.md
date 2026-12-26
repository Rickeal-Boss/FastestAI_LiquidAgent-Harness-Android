# W188 证据索引

wave = w188
head = c355097ece3c254528cffae5c583284ac1f8fb4dd41100aa46afc0d3ae3d75d1（批1 = 本波最后代码提交）
提交链：1a2a19f（首笔，契约㉒补登 W187 收尾批 tip d36db09 双 run）→ c355097（批1，P3-1 p1–p4 判据/行为测 + MCP toggle 对称收口 + ConversationOps 拆分 + 文档卫生 + 常量 1544/188）→ 证据批 → 收尾批
发版：无（不打 tag、不跑 release.yml、versionCode 15 / 1.0.14 冻结）

| 纸 | 内容 |
|---|---|
| g1_guard_w188.txt | arch-guard PASS ok=28 vacuous=1 violation=0；全仓 49053/49999（余 946）；core-data 4187/4500、core-chat-state 1498/1500（ConversationOps 382 + SessionIdentityState 126）、feature-chat 3519/3520、feature-settings 3498/3500；G13 203 个测试文件 |
| g2_mutations_w188.txt | 变异 7/7 必红（m1–m7：p1/p2/p3/p4 四绿探针转红 + MCP toggle 开启注册 / refreshMcp 读失败 / saveMcp 读失败）；单点注入 + 清旧 XML + --tests 精确过滤；sha256 全还原一致 |
| g3_fulltest_w188.txt | fulltest 1544/0/0/0（21 模块 + 1 豁免；203 个 TEST-*.xml；+1 @Test；EXPECTED_TESTS 1544 / CURRENT_WAVE 188） |
| g4_apk_w188.txt | debug 包 72,126,244 B，sha256 035ec428… 装机回读一致；lint 59 warnings 2 hints（0 errors，基线持平） |
| g5_device_w188.txt | 真机：冷启 3 COLD WaitTime 1341/1288/1043ms（TotalTime 1337/1284/1038）；主链 777*13=→10101、新对话→88*3=→calculator 2ms→264；TempW188 添加（42 B 密文）→列表页删除→清单 0 命中、密文消失；MCP 页 0 服务器空态；journal 210 行 105/105 配平；logcat 36,762 行 FATAL=0/ANR=0；打字 gfxinfo 54 帧 p50 19/p90 29/p99 48ms（GPU p90 9ms） |
| aux_gates_w188.txt | w46 终值 / w55 OK（22 认领）/ 台账符号实跑 / 行注记 / scripts 单测 205 OK / lint 59w2h / verify-manifests 38 份 308 行 rc=0 |
| ci_runs_w188.txt | GitHub Actions run 四字段（公开 API 实查）：首笔 1a2a19f 双绿（Build 51930149873 / Secret 51930149813）+ 批1 c355097 双绿（Build 51931491561 / Secret 51931491517）；证据批/收尾批由收尾批补登，收尾批 tip 双 run 由 W189 首笔补登 |
| MANIFEST_w188.txt | 本目录八件清单（gen-manifest.py 188 生成 + verify-manifests.py 复算） |
