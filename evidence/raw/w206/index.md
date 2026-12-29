# W206 证据索引

wave = w206
head = 7c0bd28ad54e6c3f5d402a302ba952dd946499850a11ce33e416bf691ca6e72c（批1+批2 代码提交 = 本波代码 tip）
at = 2026-12-29T16:3x-16:4xZ（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w206.txt | 干净树 arch-guard 全量输出（PASS ok=28；G10 26 模块 49315/49999，G9 26 全对账） |
| g2_mutations_w206.txt | 变异必红（6/6 RED：m1 ledger 累加 / m2 store 覆写 / m3 reportUsage 早退 / m4 来源分支对调 / m5 备份排除缺失 G15c / m6 usageSink 装配删） |
| g3_fulltest_w206.txt | 干净树 fulltest 终值（1675/0/0/0，23+3=26 模块） |
| g4_apk_w206.txt | 终态 APK（70741992 B，sha256 8a3dd37a…） |
| g5_device_w206.txt | 真机 Token 用量全链（空态→1/2/3 次 run 累计 / usage.json 回读 / 记忆页 360dp 布局与 48dp 按钮 / journal 138/138 / FATAL 0） |
| aux_gates_w206.txt | w55 / w46 / verify-manifests / verify_contract_status / scripts 单测（终值见文件） |
| ci_runs_w206.txt | 首笔（契约㉒补登 5e6cf0c）/ 本波代码批双 run 四字段 |
| MANIFEST_w206.txt | 清单（gen-manifest 生成 + verify-manifests 复算） |

无 release_vX（不发正式版）。真机判据 m1/m2/m3/m4 行使；估算/取消/坏文件/1.3x 字体 ⛔vacuous 如实申报（JVM 判据承重）。
