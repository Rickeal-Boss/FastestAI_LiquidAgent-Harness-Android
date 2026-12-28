# W198 证据索引

wave = w198
head = 12d2dd6feddeb1d678a087d3baca129f186090af2d289aa06a4e8e4fa14dea87（批1 = 本波最后代码提交）
提交链：首笔 75a57ce（契约㉒补登 W197 tip 双 run）→ 批1 12d2dd6（SseEventParser 游标化，本波最后代码提交）
发版：无（不打 tag、不跑 release.yml，versionCode 15 / 1.0.14 冻结）

| 纸 | 内容 |
|---|---|
| g1_guard_w198.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 49555/49999（+13，core-net 964→977）；G13 220 测试文件 |
| g3_fulltest_w198.txt | fulltest 1632/0/0/0（22 模块，220 XML）；+1 @Test（1631→1632）；EXPECTED_TESTS 1632 / CURRENT_WAVE 198 |
| g4_apk_w198.txt | 终态 debug 包 71318088 B，sha256 0b06e4b1… 装机回读一致；versionCode 15 / 1.0.14-debug |
| g5_device_w198.txt | 冷启 COLD 1095ms + 主链 777*13= → calculator 48ms → 10101（思考块实出）；logcat 14167 行 FATAL/ANR 0；journal 248 行 124/124 配平 |
| aux_gates_w198.txt | w55 OK 认领 22 / w46 scanned=1576 / verify_contract_status 32 行对账 / 行注记 198 / scripts 单测 224 / verify-manifests |
| ci_runs_w198.txt | 各批公开 API 实查四字段（待收尾批补登） |
| MANIFEST_w198.txt | 本目录清单（gen-manifest.py 198 生成 + verify-manifests.py 复算） |

说明：本波 g2 缺省 —— SseEventParser 游标化是行为等价性能优化，无独立必红变异（仅正控，如实申报）。
