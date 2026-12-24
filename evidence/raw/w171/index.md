# W171 证据包

- wave = w171
- head = 2536e2cde60e25da7974824019900985b62d6d26b9de711d7557ee073dc14f60（主批）
- at = 2026-12-24T04:22Z 附近（终值以 MANIFEST 复算为准）
- dirty = 0（干净树取证；debug 包 397baff0… 由主批代码构建并装机回读一致）

| 文件 | 内容 |
|---|---|
| g1_guard_w171.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0（全仓 48383/49999） |
| g2_mutations_w171.txt | 变异 2/2 必红 + sha256 还原一致（m1 touchOffset 回退组合态 / m2 删 invalidateDraw） |
| g3_fulltest_w171.txt | fulltest 1441/0/0/0（21 模块，判据 +2） |
| g4_apk_w171.txt | debug APK 70532272 B sha256 397baff0…（构建与装机回读一致） |
| g5_device_w171.txt | 真机：玻璃高光视觉保真（mean_diff 16.52）+ 点击/开关/calculator/抽屉回归 + FATAL=0 |
| aux_gates_w171.txt | verify / w46 / scripts 203 / w55 / G10 终值 |
| ci_runs_w171.txt | CI run 登记（证据批 / 收尾批双 run + W170 tip 补登记，收尾批回填） |
| index.md | 本索引 |
| MANIFEST_w171.txt | 逐件 sha256/行数清单（gen-manifest + verify-manifests） |

无 release 纸：2026-12-24 裁决停发正式版（无版本批、无 tag、无 Release）。

final_evidence_tree = 见收尾批提交
