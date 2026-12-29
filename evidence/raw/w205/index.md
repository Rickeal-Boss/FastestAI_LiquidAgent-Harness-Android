# W205 证据索引

wave = w205
head = 3092f9e（批2 = 本波 tip；批1 2def4d3 = 本波代码提交）
at = 2026-12-29T13:0x-13:3xZ（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w205.txt | 干净树 arch-guard 全量输出（PASS ok=28；G10 26 模块 49865/49999，G9 26 全对账） |
| g2_mutations_w205.txt | 变异必红（5/5 RED：m1 保留退回 / m2 来源分支删 / m3 sweep 无条件 WARN 双红 / m4 共享键分叉 / m5 装配右值回退；注入后 sha256 变化、原字节还原一致） |
| g3_fulltest_w205.txt | 干净树 fulltest 终值（1662/0/0/0，23+3=26 模块） |
| g4_apk_w205.txt | 终态 APK（71183844 B，sha256 4448bbe2…） |
| g5_device_w205.txt | 真机 ⓓ-④ 全链（装机回读一致 / 冷启 1327ms / m1 两态来源显示 / m2 编辑保留 conversationId 逐字节未变 / m3 新写入 conversationId==会话 id / journal 135/135 / FATAL 0） |
| aux_gates_w205.txt | w55（认领 23）/ w46（scanned=1656）/ verify-manifests（55 份 434 行）/ verify_contract_status（rc=0）/ scripts 单测（224 OK） |
| ci_runs_w205.txt | 首笔补登 W204 tip + 批1/批2 双 run 四字段 |
| MANIFEST_w205.txt | 清单（gen-manifest 生成 + verify-manifests 复算） |

无 release_vX（不发正式版）。真机判据 m1/m2/m3 全行使；设置页新建路径与 sweep「存在但 listFiles null」分支 vacuous 如实申报（见 g5 未行使段）。
