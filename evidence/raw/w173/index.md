# W173 证据包

- wave = w173
- head = f00e790（证据修正批，含主批 4dc3c8e / 证据批 c37fb47 / 修正批 4375ead；BASE = 5f52292）
- at = 2026-12-24T06:44:00Z
- dirty = 0（干净树取证；debug 包 2441fbed… 由主批代码构建并装机回读一致）

| 文件 | 内容 |
|---|---|
| g1_guard_w173.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 48557/49999 |
| g2_mutations_w173.txt | 变异 14/14 必红 + sha256 还原一致（含 IPv6 双点纵深防御探针如实记录） |
| g3_fulltest_w173.txt | fulltest 1458/0/0/0（21 模块，判据 +15） |
| g4_apk_w173.txt | debug APK sha256 2441fbed…（构建与装机回读一致） |
| g5_device_w173.txt | 真机：calculator 10101 / 正常与取消单次终态 / 设置与 MCP/技能页 / 打字与滚动帧率 / FATAL=0 |
| aux_gates_w173.txt | verify / w46 / scripts 203 / w55 / G10 终值 |
| ci_runs_w173.txt | 首推 Build 绿 / Secret 红（符号锚回归）+ 修正批双绿 + W172 tip 补登记 |
| index.md | 本索引 |
| MANIFEST_w173.txt | 逐件 sha256/行数清单（gen-manifest + verify-manifests） |

无 release 纸：2026-12-24 裁决停发正式版（无版本批、无 tag、无 Release）。

final_evidence_tree = 见收尾批提交
