# W204 证据索引

wave = w204
head = 943f048（批1 = 本波代码提交）
at = 2026-12-29T10:4xZ（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w204.txt | 干净树 arch-guard 全量输出（PASS ok=28；G10 26 模块 49841/49999，G13 225 测试文件） |
| g2_mutations_w204.txt | 变异必红（4/4 RED：m1 覆写 / m2 写入时读取 / m3 第 4 条钉 / m4 装配钉；主理人独立复核 m1/m4） |
| g3_fulltest_w204.txt | 干净树 fulltest 终值（1659/0/0/0，23+3=26 模块 225 XML） |
| g4_apk_w204.txt | 终态 APK（72363180 B，sha256 8ff714fc…） |
| g5_device_w204.txt | 真机 A 方案全链（装机回读一致 / 冷启 1351ms / m5 沉淀溯源 conversationId==会话 id / journal 134/134 / FATAL 0） |
| aux_gates_w204.txt | w55（认领 23）/ w46 / verify-manifests / verify_contract_status（rc=0）/ scripts 单测（224 OK） |
| ci_runs_w204.txt | 首笔 + 批1 双 run 四字段（双双绿） |
| MANIFEST_w204.txt | 清单（gen-manifest 生成 + verify-manifests 复算） |

无 release_vX（不发正式版）。判据 m5 真机仅正控（AllowForSession 分支 vacuous，见 g5 未行使段）。
