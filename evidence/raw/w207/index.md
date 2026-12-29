# W207 证据索引

wave = w207
head = b7675b4b5ca2593e7370409041045313ec6ba5cedf317194931d4f832c107e6b（批1 = 本波代码提交）
at = 2026-12-29T17:4xZ（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w207.txt | 干净树 arch-guard 全量输出（PASS ok=28；G10 26 模块 49315/49999） |
| g3_fulltest_w207.txt | 干净树 fulltest 终值（1675/0/0/0） |
| g4_apk_w207.txt | 终态 APK（70741992 B，sha256 db2b4950…） |
| g5_device_w207.txt | 真机冒烟（Token 用量屏 7.9k / 3 次 / 缓存命中 2.4k；usage.json 回读 / journal 138/138 / FATAL 0） |
| aux_gates_w207.txt | w55 / w46 / verify-manifests / verify_contract_status / scripts 单测（终值见文件） |
| ci_runs_w207.txt | W206 终态 tip 补登 + 本波代码批 runs |
| MANIFEST_w207.txt | 清单（gen-manifest 生成 + verify-manifests 复算） |

无 release_vX（不发正式版）。本波无独立变异（判据加固 + 文案显示）。
