# W191 证据索引

wave = w191
head = 19d16c589ee22bc7e458ea0f185f788477cb3192afd45eeb686c7477a4fb187b（批1修正 = 本波最后代码提交）
提交链：85da491（首笔契约㉒）→ ebc691a（批1）→ 19d16c5（批1修正，Phase 3 复审 P1/P2 fix-forward，代码终态）→ 证据批 → 收尾批
发版：无（不打 tag、不跑 release.yml，versionCode 15 / 1.0.14 冻结）

| 纸 | 内容 |
|---|---|
| g1_guard_w191.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 49171/49999（余 828，+61）；core-data 4294/4500、core-chat-state 1472/1500、core-design-liquid 4498/4500、feature-settings 3500/3500、feature-chat 3519/3520、core-agent-loop 3093/3100（G12 188/200）、app 1596/1600；G13 210 |
| g2_mutations_w191.txt | 变异 28/28 必红（外审 p1–p4 全转红 + Phase 3 复审 m26/m27/m28 必红）；单点注入 + 清 XML + XML 失败确认 + sha256 字节还原全一致 |
| g3_fulltest_w191.txt | fulltest 1567/0/0/0（21 模块 + 1 豁免；210 XML；+18 @Test；EXPECTED_TESTS 1567 / CURRENT_WAVE 191） |
| g4_apk_w191.txt | 终态 debug 包 71375496 B，sha256 4d765cd07a61… 装机回读一致；lint 59w2h（基线持平） |
| g5_device_w191.txt | 终态包：主链 10101、压缩账单份 WARN、MCP adb reverse 抓包四步 + **跨 URL 改址不留发旧 token** + 冷启剥占位零泄露 + 删除 []；批1包（玻璃代码同源）811 帧打字 p90 32ms；logcat 20,994 行零崩溃/ANR；journal 110/110 配平 |
| aux_gates_w191.txt | w46 终值 / w55 OK / 台账符号实跑 / 行注记 NO_IDS / scripts 单测 / lint / verify-manifests 固定点 |
| ci_runs_w191.txt | 首笔、批1、批1修正双 run 均公开 API success；证据批收尾批按节点补登；代码交付锚批1修正 Build 51971664729 / Secret 51971664708 双绿 |
| MANIFEST_w191.txt | 本目录八件清单（gen-manifest.py 191 生成 + verify-manifests.py 复算） |
