# W189 证据索引

wave = w189
head = f0701d76e9aeb016f682185d145cfe978e5f3ed37ce639d7b1e2285b7e5f5eba（批1 = 本波最后代码提交）
提交链：2aa2b48（首笔，契约㉒补登 W188 收尾批 tip bee1095 双 run）→ f0701d7（批1，
 P3-1/P3-2 收口 + 判据 1545/189 + 文档口径订正）→ 证据批 → 收尾批
发版：无（不打 tag、不跑 release.yml、versionCode 15 / 1.0.14 冻结）

| 纸 | 内容 |
|---|---|
| g1_guard_w189.txt | arch-guard PASS ok=28 vacuous=1 violation=0；全仓 49053/49999（余 946，净 0）；core-data 4189/4500、core-chat-state 1498/1500、feature-chat 3519/3520、feature-settings 3495/3500；G13 203 个测试文件 |
| g2_mutations_w189.txt | 变异 8/8 必红（m1–m8：saveMcp 成功 null 早退/return@launch/onDone + toggleMcp 写失败块/读不到配置刷新 + refreshMcp recordSync 守卫/失败上屏/失败判据）；单点注入 + 清旧 XML + --tests 精确过滤；sha256 全还原一致 |
| g3_fulltest_w189.txt | fulltest 1545/0/0/0（21 模块 + 1 豁免；203 个 TEST-*.xml；+1 @Test；EXPECTED_TESTS 1545 / CURRENT_WAVE 189） |
| g4_apk_w189.txt | debug 包 72,127,168 B，sha256 384100ba… 装机回读一致；lint 59w2h（基线持平） |
| g5_device_w189.txt | 真机：冷启 3 WaitTime 3026/3019/3019ms（ROM 无 TotalTime）；主链 777*13=→10101、新对话→88*3=→264；MCP 不可达服务器 TempW189 全链（保存/刷新/开关关开三路径均「连接失败」+ 中文错误条 + lastToolsJson="" 不写 cached 0，删除后 []）；端点 TempW189 添加-删除链（42B 密文消失）；journal 214 行 107/107 配平；logcat 44,868 行 FATAL=0/ANR=0；打字 gfxinfo 62 帧 p50 19/p90 25/p99 48ms |
| aux_gates_w189.txt | w46 终值 / w55 OK（22 认领）/ 台账符号实跑 / 行注记 / scripts 单测 205 OK / lint 59w2h / verify-manifests 39 份 316 行 rc=0 |
| ci_runs_w189.txt | GitHub Actions run 四字段（公开 API 实查）：首笔 2aa2b48 双绿 + 批1 f0701d7 双绿 + 证据批/收尾批双 run（收尾批 tip 由 W190 首笔补登） |
| MANIFEST_w189.txt | 本目录八件清单（gen-manifest.py 189 生成 + verify-manifests.py 复算） |
