# W172 证据包

- wave = w172
- head = 75256118c1c1b331ff1e22bd08125ae85ed5600fc3dca51d1ac4e66c9a0e3df7（主批）
- at = 2026-12-24T04:44Z 附近（终值以 MANIFEST 复算为准）
- dirty = 0（干净树取证；debug 包 84705e34… 由主批代码构建并装机回读一致）

| 文件 | 内容 |
|---|---|
| g1_guard_w172.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0 |
| g2_mutations_w172.txt | 变异 2/2 必红 + sha256 还原一致（m1 coordinates 回退组合态 / m2 删 invalidateDraw） |
| g3_fulltest_w172.txt | fulltest 1443/0/0/0（21 模块，判据 +2） |
| g4_apk_w172.txt | debug APK 70532272 B sha256 84705e34…（构建与装机回读一致） |
| g5_device_w172.txt | 真机：三处遮盖带空闲/IME/滚动视觉保真 + calculator/模糊开关/抽屉回归 + FATAL=0 |
| aux_gates_w172.txt | verify / w46 / scripts 203 / w55 / G10 终值 |
| ci_runs_w172.txt | CI run 登记（证据批 / 收尾批双 run + W171 tip 补登记，收尾批回填） |
| index.md | 本索引 |
| MANIFEST_w172.txt | 逐件 sha256/行数清单（gen-manifest + verify-manifests） |

无 release 纸：2026-12-24 裁决停发正式版（无版本批、无 tag、无 Release）。

final_evidence_tree = 见收尾批提交
