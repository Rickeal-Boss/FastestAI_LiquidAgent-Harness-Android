# W190 证据索引

wave = w190
head = d0be8957dfdaa37d651e9b9363ff4ae25a516c4296cffda36d324cf3b08a2a6d（批1 修正 = 本波最后代码提交）
提交链：917fb29（首笔，契约㉒补登 W189 收尾批 tip 12b9ad2 双 run）→ ea849e4（批1，MCP/P II/玻璃守卫/日志/压缩）
 → d0be895（批1 修正，w55 形态）→ 证据批 → 收尾批
发版：无（不打 tag、不跑 release.yml，versionCode 15 / 1.0.14 冻结）

| 纸 | 内容 |
|---|---|
| g1_guard_w190.txt | arch-guard PASS ok=28 vacuous=1 violation=0；全仓 49110/49999（余 889，+57）；core-data 4215/4500、core-chat-state 1493/1500、core-design-liquid 4498/4500、feature-settings 3500/3500、feature-chat 3519/3520、app 1596/1600；G13 205 个测试文件；G16 0 |
| g2_mutations_w190.txt | 变异 7/7 必红（m1–m7：Failed→Ok(-1)、refreshMcp 失败判据、mcp_missing→read_failed、占位符过滤删除、玻璃三节点 record 守卫删）；单点注入 + 清旧 XML + --tests 精确过滤；sha256 全还原一致 |
| g3_fulltest_w190.txt | fulltest 1549/0/0/0（21 模块 + 1 豁免；205 个 TEST-*.xml；+4 @Test；EXPECTED_TESTS 1549 / CURRENT_WAVE 190） |
| g4_apk_w190.txt | debug 包 71,374,216 B，sha256 d00c9828… 装机回读一致；lint 59w2h（基线持平） |
| g5_device_w190.txt | 真机：冷启 3 WaitTime 1491/1043/1031ms；主链 777*13=→calculator 30ms→10101（2.4k in / 40 out，94.2% cached）；MCP 不可达 TempW190 全链（保存/刷新/开关关开/删除，均「连接失败」+「操作失败，请重试。」+ lastToolsJson=""，删除后 []）；journal 216 行 108/108 配平；logcat 12,852 行 FATAL=0/ANR=0；打字 gfxinfo 41 帧 p50 21/p90 31/p99 53ms（GPU p50 7/p90 9） |
| aux_gates_w190.txt | w46 终值 / w55 OK（22 认领）/ 台账符号实跑 / 行注记 / scripts 单测 205 OK / lint 59w2h / verify-manifests 40 份 324 行 rc=0 |
| ci_runs_w190.txt | GitHub Actions run 四字段（公开 API 实查）：首笔 917fb29 Build success / Secret failure（trufflehog 安装 infra）；批1 ea849e4 Build success / Secret failure（w55 PROBE_FORMS，已修）；批1 修正 d0be895 双绿（Build 51959257651 / Secret 51959257634） |
| MANIFEST_w190.txt | 本目录八件清单（gen-manifest.py 190 生成 + verify-manifests.py 复算） |
