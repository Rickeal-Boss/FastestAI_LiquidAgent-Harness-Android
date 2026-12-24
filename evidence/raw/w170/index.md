# W170 证据包

- wave = w170
- head = 9119ef8323c79c92001b70c5f7ad5f585ea511a79972de24da0a9dcd943458b9（主批）
- at = 2026-12-24T03:52Z 附近（终值以 MANIFEST 复算为准）
- dirty = 0（干净树取证；debug 包 8d40e35a… 由主批代码构建并装机回读一致）

| 文件 | 内容 |
|---|---|
| g1_guard_w170.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0（全仓 48463/49999） |
| g2_mutations_w170.txt | 变异 2/2 必红 + sha256 还原一致（m1 布局快照回退 / m2 visible 去 remember） |
| g3_fulltest_w170.txt | fulltest 1439/0/0/0（21 模块，判据 +2） |
| g4_apk_w170.txt | debug APK 70532272 B sha256 8d40e35a…（构建与装机回读一致） |
| g5_device_w170.txt | 真机：F1 流式首帧贴底 + 流式 GPU A/B 归因 + calculator/F1/F2 回归 + FATAL=0 |
| aux_gates_w170.txt | verify / w46 / scripts 203 / w55 / G10 / G11 终值 |
| ci_runs_w170.txt | CI run 登记（证据批 / 收尾批双 run + W169 tip 补登记，收尾批回填） |
| index.md | 本索引 |
| MANIFEST_w170.txt | 逐件 sha256/行数清单（gen-manifest + verify-manifests） |

无 release 纸：2026-12-24 裁决停发正式版（无版本批、无 tag、无 Release）。

final_evidence_tree = 见收尾批提交
