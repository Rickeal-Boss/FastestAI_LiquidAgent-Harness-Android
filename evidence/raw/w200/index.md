# W200 证据索引

wave = w200
head = 8b4b51d49216260545068e8476a00d2e6e7d1af2ec9ac3cbcfdb06cf8bd4a189（批1 = 本波最后代码提交）
提交链：首笔 0eb2385（契约㉒补登 W199 tip 双 run）→ 批1 8b4b51d（外审收口 + 性能/流畅度三件 + 6 必红变异，本波最后代码提交）
发版：无（不打 tag、不跑 release.yml，versionCode 15 / 1.0.14 冻结）

| 纸 | 内容 |
|---|---|
| g1_guard_w200.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 49643/49999（+71：core-net +4 / core-data +4 / core-design +63 / feature-chat 净 0）；G13 221 测试文件 |
| g2_mutations_w200.txt | 6/6 RED：G15c 删 conversation.json（m01）/ 注释化 mcp-servers（m02）→ arch-guard 红；SseEventParser 删回收块 → 容量断言红（m03）；GlassImageThumb 直通 → 源码钉红（m04）；pruneCache 去过滤 → 行为测红（m05）；picker 去 onFailure → 源码钉红（m06） |
| g3_fulltest_w200.txt | fulltest 1641/0/0/0（22 模块，221 XML）；+7 @Test（1634→1641）；EXPECTED_TESTS 1641 同提交对账 |
| g4_apk_w200.txt | 终态 debug 包 70738012 B，sha256 ef2969ff… 装机回读一致；versionCode 15 / 1.0.14-debug |
| g5_device_w200.txt | 冷启 COLD 1284ms + 主链两轮（calculator 45ms → 10101 → 思考块 → 10101）+ 滚动 p90 13ms + logcat 13543 行 FATAL/ANR 0 + journal 254 行 127/127 配平；缩略图缓存真机 vacuous（端点未开 vision，JVM 判据承重） |
| aux_gates_w200.txt | w55 OK 认领 22 / w46 scanned=1594 / verify_contract_status 32 行对账 / 行注记 199 / scripts 单测 224 |
| ci_runs_w200.txt | 各批公开 API 实查四字段（批1 首跑 trufflehog 假红 → rerun 双绿，红 run 留史；待收尾批补登） |
| MANIFEST_w200.txt | 本目录清单（gen-manifest.py 200 生成 + verify-manifests.py 复算） |

说明：本波 6 组变异全红（外审 q1/q3 两条 GREEN 探针经判据升级后均转红）。
