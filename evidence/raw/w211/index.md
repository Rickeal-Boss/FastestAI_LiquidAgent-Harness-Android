# W211 证据索引

wave = w211
head = 7e7116d10f3a57ea3c9337ce3ddb4bd00a27a123b53f69492d7d41ad42103c50（批1 代码修复 = 本波代码提交）
at = 2026-12-30T08:30Z（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w211.txt | 干净树 arch-guard 全量输出（PASS ok=28；G10 26 模块 48232/49999） |
| g2_mutations_w211.txt | 变异必红 11/11（m1–m11；注入 → 实跑 → 原字节还原） |
| g3_fulltest_w211.txt | 干净树 fulltest 终值（1706/0/0/0） |
| g4_apk_w211.txt | 终态 APK（71626212 B，sha256 55377343…） |
| g5_device_w211.txt | 真机全链（空态 / 按端点标签 / 导出 / 清空 / journal 140/140） |
| aux_gates_w211.txt | w55 / w46 / verify_contract_status / ledger-symbol / scripts 单测 230 / row-annotations 211 / verify-manifests |
| ci_runs_w211.txt | 本波代码批 runs（推送后回填） |
| MANIFEST_w211.txt | 清单（finalize-evidence 生成并复算） |

无 release_vX（不发正式版）。
