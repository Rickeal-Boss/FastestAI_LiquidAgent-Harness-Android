# W184 证据索引

wave = w184
head = 14cffa852ef82559c8adaab86d49eafdfc5ccae092843b49204589fc9b1f5353（G10 腾行批 = 代码终态）
提交链：c789d0d（首笔，契约㉒补登 W183 tip）→ 3b196fe（主批）→ 14cffa8（G10 腾行批）→ 证据批 → 收尾批
发版：无（不打 tag、不跑 release.yml、versionCode 15 / 1.0.14 冻结）

| 纸 | 内容 |
|---|---|
| g1_guard_w184.txt | arch-guard PASS ok=28 vacuous=1 violation=0；全仓 48942/49999（余 1057）；core-chat-state 1500/1500 卡线（主批 G10 违规 + 腾行批修复留史） |
| g2_mutations_w184.txt | 变异 2/2 必红（m-w184-1 / m-w184-2，sha256 全还原一致；红证取自 14cffa8 树） |
| g3_fulltest_w184.txt | fulltest 1531/0/0/0（21 模块 + 1 豁免；FT_RC=0；+2 @Test = NewConversationImportGuardTest） |
| g4_apk_w184.txt | debug 包 71,344,376 B，sha256 3754baa2… 装机回读一致；lint 59w2h 基线持平 |
| g5_device_w184.txt | 真机：冷启 3 样本 WaitTime ≈3020ms；F1 导入正常路径（300 条上屏）；F2 提前退出路径（压缩后 run 结束 → journal already_compressed）；主链 777*13=→10101、新对话 88*3=→264；journal 96/96 配平；FATAL=0/ANR=0；打字 p90 32ms |
| aux_gates_w184.txt | w46 scanned=1413 / w55 OK / 台账符号 refs=80/126 / scripts 205 / lint 59w2h / verify 33 份 268 行 rc=0 |
| ci_runs_w184.txt | 首笔 51819458609/51819458611 双绿；主批 Build 51821853754 FAILURE（G10 违规，如实留史）；G10 批 51823029330/51823029373 双绿；证据批/收尾批见更新行 |
| MANIFEST_w184.txt | 本目录九件清单（gen-manifest.py 184 生成 + verify-manifests.py 复算） |
