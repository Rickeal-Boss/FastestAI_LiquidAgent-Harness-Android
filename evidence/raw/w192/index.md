# W192 证据索引

wave = w192
head = 1d911b9a800450363ebd78a92bed0cfabd99e57ecdf31bd99103475900ab3f7e（批1 = 本波最后代码提交）
提交链：批1 1d911b9（代码终态）→ 文档批 → 证据批
发版：无（不打 tag、不跑 release.yml，versionCode 15 / 1.0.14 冻结）

| 纸 | 内容 |
|---|---|
| g1_guard_w192.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 49275/49999（余 724，+104）；core-context 1606/1650、core-agent 4179/6500、core-agent-loop 3092/3100、core-data 4332/4500、core-chat-state 1478/1500、core-chat 583/680、feature-settings 3500/3500、app 1600/1600；G13 211 |
| g2_mutations_w192.txt | 变异 15/15 必红（探针 A/B/C、MCP 留空撤销×2、记忆降序/单行、轨迹终态、FILTER、参数指纹节流、工具 schema 字符、停用技能、runRecovered、探测代次、尾部摘要剥离）；sha256 全字节还原一致 |
| g3_fulltest_w192.txt | fulltest 1580/0/0/0（21 模块 + 1 豁免；211 XML；+13 @Test；EXPECTED_TESTS 1580 / CURRENT_WAVE 192） |
| g4_apk_w192.txt | 终态 debug 包 71346720 B，sha256 9a18a50d… 装机回读一致；lint 59w2h（基线持平） |
| g5_device_w192.txt | 终态包：主链 777*13= → 10101（2.4k in / 111 out，98.7%，2464 cached）；logcat 26,064 行本次会话零崩溃/ANR；journal 成对 tools=1 |
| aux_gates_w192.txt | w46 终值 / w55 OK / 台账符号 / 行注记 NO_IDS / scripts 单测 / lint / verify-manifests |
| ci_runs_w192.txt | 批1 双 run 均公开 API success；证据批按节点补登 |
| MANIFEST_w192.txt | 本目录清单（gen-manifest.py 192 生成 + verify-manifests.py 复算） |
