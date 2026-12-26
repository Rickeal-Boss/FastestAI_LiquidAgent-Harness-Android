# W185 证据索引

wave = w185
head = cfa3451cfee8f6d8b4c1698d6e0fe1dd37a3d8c28bba716ac25bf39786129092（w55 登记批 = 本波最后代码提交）
提交链：037b0f1（首笔，契约㉒补登 W184 tip）→ ebc3cce（批1 判据加固）→ 7110b5b（批2）→ c088dd9（批3）→ a293048（判据收紧 + build.yml 1537/185）→ cfa3451（w55 登记）→ 证据批 → 收尾批
发版：无（不打 tag、不跑 release.yml、versionCode 15 / 1.0.14 冻结）

| 纸 | 内容 |
|---|---|
| g1_guard_w185.txt | arch-guard PASS ok=28 vacuous=1 violation=0；全仓 48988/49999（余 1011）；core-chat-state 1499/1500、feature-chat 3520/3520、feature-settings 3497/3500（含批2/批3 腾行留史） |
| g2_mutations_w185.txt | 变异 11/11 必红（g1 g2 m3 g4 m5 m6 m7 m8 m9 m10 m11；sha256 全还原一致；m9 首跑 GREEN-BAD → 判据收窄后 RED 留史） |
| g3_fulltest_w185.txt | fulltest 1537/0/0/0（21 模块 + 1 豁免；FT_RC=0；+6 @Test） |
| g4_apk_w185.txt | debug 包 70,591,528 B，sha256 9b7dae89… 装机回读一致；lint 59w2h 基线持平 |
| g5_device_w185.txt | 真机：冷启 3 样本 WaitTime 1397/1292/1286ms（本轮回 TotalTime 1394/1289/1283）；主链 777*13=→10101、新对话 88*3=→264；带密钥临时端点 TempW185 列表页删除链实走（清单 0 命中、secrets 密文消失）；journal 196 行 98/98 配平；FATAL=0/ANR=0 |
| aux_gates_w185.txt | w46 scanned=1433 / w55 OK / 台账符号 refs=81/126 / scripts 205 / lint 59w2h / verify 35 份 284 行 rc=0 |
| ci_runs_w185.txt | 合并推送 head a293048：Build 51909496289 success / Secret 51909496487 FAILURE（w55 认领逃逸，留史）；cfa3451：Build 51910467601 / Secret 51910467635 双绿；证据批/收尾批见更新行 |
| MANIFEST_w185.txt | 本目录九件清单（gen-manifest.py 185 生成 + verify-manifests.py 复算） |
