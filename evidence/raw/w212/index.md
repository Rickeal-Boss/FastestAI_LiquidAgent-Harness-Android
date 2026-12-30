# W212 证据索引

wave = w212
head = f54e3c9ebceab78818f45f4d5849f8047128ee10bfebb7175edf25856340aedf（批1 代码提交 = 本波代码提交）
at = 2026-12-30T10:45Z（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w212.txt | 干净树 arch-guard 全量输出（PASS ok=28；G10 26 模块 48232/49999） |
| g2_mutations_w212.txt | 变异必红 8/8（m1–m8；注入 → 实跑 → 原字节还原） |
| g3_fulltest_w212.txt | 干净树 fulltest 终值（1713/0/0/0） |
| g4_apk_w212.txt | 终态 APK（71408268 B，sha256 3a96b762…） |
| g5_device_w212.txt | 真机全链（冷启 / GlassConfirmDialog 清空确认 / 用量回读 / journal 141/141） |
| aux_gates_w212.txt | w55 / w46 / verify_contract_status / ledger-symbol / scripts 单测 230 / row-annotations 212 / verify-manifests |
| ci_runs_w212.txt | 本波 runs（推送后回填） |
| MANIFEST_w212.txt | 清单（finalize-evidence 生成并复算） |

无 release_vX（不发正式版）。
