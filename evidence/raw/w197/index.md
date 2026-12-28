# W197 证据索引

wave = w197
head = c75f74fa4d9b1abbae8d745d607729c6b65f7b0034870454ead7465cbb314383（批1修正 = 本波最后代码提交）
提交链：首笔 e235161（契约㉒补登 W196 tip 双 run）→ 批1 95b4170 → 批1修正 c75f74f（本波最后代码提交）
发版：无（不打 tag、不跑 release.yml，versionCode 15 / 1.0.14 冻结）

| 纸 | 内容 |
|---|---|
| g1_guard_w197.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 49542/49999（+0）；G13 220 测试文件 |
| g2_mutations_w197.txt | 变异 5/5 必红（EndpointProbe 默认时限 / ChatRoute 重入刷新 / mcp-servers exclude 行 / 思考长度入参 / 附件 runCatching）；sha256 还原一致 |
| g3_fulltest_w197.txt | fulltest 1631/0/0/0（22 模块，220 XML）；+2 @Test（1629→1631）；EXPECTED_TESTS 1631 / CURRENT_WAVE 197 |
| g4_apk_w197.txt | 终态 debug 包 70530216 B，sha256 67dfdba9… 装机回读一致；versionCode 15 / 1.0.14-debug |
| g5_device_w197.txt | 冷启 1301ms + 主链 777*13= → calculator 41ms → 10101（思考块实出）+ 滚动 gfxinfo 105 帧 Janky 1 (0.95%)；logcat 13384 行 FATAL/ANR 0；journal 246 行 123/123 配平 |
| aux_gates_w197.txt | w55 OK 认领 22 / w46 scanned=1564 / verify_contract_status 32 行对账 / 行注记 197 OK NO_IDS / scripts 单测 224 / verify-manifests |
| ci_runs_w197.txt | 各批公开 API 实查四字段（待收尾批补登） |
| MANIFEST_w197.txt | 本目录清单（gen-manifest.py 197 生成 + verify-manifests.py 复算） |
