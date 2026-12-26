# W186 证据索引

wave = w186
head = 85dae1cbf6652d0627127c4ba022df6dfe187190cf828aeb63d41d82fa3f8d90（批2 = 本波最后代码提交）
提交链：95d9343（首笔，契约㉒补登 W185 tip e2bef11）→ ddfc26a（批1，P2-1 删除链取消窗口真值复核 + g6/g7）→ 85dae1c（批2，P3-1/P3-3/P3-4 + g5 + 常量 1541/186）→ 证据批 → 收尾批
发版：无（不打 tag、不跑 release.yml、versionCode 15 / 1.0.14 冻结）

| 纸 | 内容 |
|---|---|
| g1_guard_w186.txt | arch-guard PASS ok=28 vacuous=1 violation=0；全仓 49024/49999（余 975）；core-chat-state 1497/1500、feature-chat 3520/3520（卡线）、feature-settings 3497/3500、app 1596/1600、core-data 4165/4500 |
| g2_mutations_w186.txt | 变异 10/10 必红（m1–m10；单点注入 + 清旧 XML + --tests 精确过滤；sha256 全还原一致） |
| g3_fulltest_w186.txt | fulltest 1541/0/0/0（21 模块 + 1 豁免；202 个 TEST-*.xml；+4 @Test；EXPECTED_TESTS 1541 / CURRENT_WAVE 186） |
| g4_apk_w186.txt | debug 包 71,371,244 B，sha256 e6ba1e44… 装机回读一致；lint 59 warnings 2 hints（0 errors，基线持平） |
| g5_device_w186.txt | 真机：冷启 3 样本 WaitTime 1052/1040/1027ms（TotalTime 1042/1032/1025）；主链 777*13=→10101、新对话→88*3=→264；导入链 SAF w186_import.jsonl→2 气泡上屏→续发 1+1=→2→切页签保留；TempW186 列表页删除链（清单 0 命中、secret .bin 消失）；journal 202 行 101/101 配平；FATAL=0/ANR=0 |
| aux_gates_w186.txt | w46 scanned / w55 OK / 台账符号 refs=81/126 / scripts 205 / lint 59w2h / verify-manifests 36 份 292 行 rc=0 |
| ci_runs_w186.txt | GitHub Actions run 四字段（公开 API 实查）：主批 head 85dae1c 双绿（Build 51918111036 / Secret 51918110962，首推即绿）+ 证据批 6fe85aa 双绿（Build 51918436079 / Secret 51918436108）；收尾批 tip 双 run 由 W187 首笔补登 |
| MANIFEST_w186.txt | 本目录九件清单（gen-manifest.py 186 生成 + verify-manifests.py 复算） |
