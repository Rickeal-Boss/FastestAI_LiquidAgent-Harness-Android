# W199 证据索引

wave = w199
head = eb92d254582074edb9e7496c4f0214b0a3c279d1a8413f99318cb341b6df4e5e（批1 = 本波最后代码提交）
提交链：首笔 48e7b68（契约㉒补登 W198 tip 双 run）→ 批1 eb92d25（AttachmentImporter 缓存清理，本波最后代码提交）
发版：无（不打 tag、不跑 release.yml，versionCode 15 / 1.0.14 冻结）

| 纸 | 内容 |
|---|---|
| g1_guard_w199.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 49572/49999（+17，core-data 4384→4401）；G13 220 测试文件 |
| g3_fulltest_w199.txt | fulltest 1634/0/0/0（22 模块，220 XML）；+2 @Test（1632→1634）；EXPECTED_TESTS 1634 / CURRENT_WAVE 199 |
| g4_apk_w199.txt | 终态 debug 包 71318088 B，sha256 49ab58c9… 装机回读一致；versionCode 15 / 1.0.14-debug |
| g5_device_w199.txt | 冷启 COLD 1556ms + 主链 777*13= → calculator 52ms → 10101（思考块实出）；logcat 13887 行 FATAL/ANR 0；journal 250 行 125/125 配平 |
| aux_gates_w199.txt | w55 OK 认领 22 / w46 scanned=1585 / verify_contract_status 32 行对账 / 行注记 199 / scripts 单测 224 / verify-manifests |
| ci_runs_w199.txt | 各批公开 API 实查四字段（待收尾批补登） |
| MANIFEST_w199.txt | 本目录清单（gen-manifest.py 199 生成 + verify-manifests.py 复算） |

说明：本波 g2 缺省 —— AttachmentImporter 缓存清理两条新判据（行为测 + 接线源码钉）在批1 即已实跑绿；无单独变异记录（如实申报）。
