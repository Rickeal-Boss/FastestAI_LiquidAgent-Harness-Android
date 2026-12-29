# W203 证据索引

wave = w203
head = edd1939（批4 = 本波最后提交）
at = 2026-12-29T09:2xZ（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w203.txt | 干净树 arch-guard 全量输出（PASS ok=28；G10 26 模块 49781/49999） |
| g3_fulltest_w203.txt | 干净树 fulltest 终值（1655/0/0/0，23+3=26 模块） |
| g4_apk_w203.txt | 终态 APK（71391960 B，sha256 d2b9c0d3…） |
| g5_device_w203.txt | 真机实测（装机回读一致 / 冷启 1339ms / 主链 101101 / 逐屏核对 / journal 133/133） |
| aux_gates_w203.txt | w55（认领 23）/ w46（scanned=1639 rc=0）/ verify-manifests（52 份 418 行 rc=0）/ verify_contract_status（rc=0）/ scripts 单测（224 OK） |
| ci_runs_w203.txt | 首笔 + 批1-4 双 run 四字段（批1 双红真留史；批2/3/4 双绿） |
| MANIFEST_w203.txt | 清单（gen-manifest 生成 + verify-manifests 复算） |

无 g2（本波无独立变异：结构纯搬移，判据 = 每批 arch-guard 全绿 + fulltest 守恒 + CI 双绿 +
真机全链行使）；无 release_vX（不发正式版）。
