# W210 证据索引

wave = w210
head = 269b9364901f66bc24449daeea14a453f6aa6c5e8dfeb7413e71edcaa22fe8cf（批3 审查修复 = 本波代码提交）
at = 2026-12-30T06:0xZ（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w210.txt | 干净树 arch-guard 全量输出（PASS ok=28；G10 26 模块 47848/49999） |
| g2_mutations_w210.txt | 变异必红 8/8（m1–m8；注入 → 实跑 → 原字节还原） |
| g3_fulltest_w210.txt | 干净树 fulltest 终值（1691/0/0/0） |
| g4_apk_w210.txt | 终态 APK（70741904 B，sha256 baa2b1e0…） |
| g5_device_w210.txt | 真机全链（旧账本兼容 / 按端点 / 最近记录 / 导出 / 清空 / journal 139/139） |
| aux_gates_w210.txt | w55 / w46 / verify_contract_status / ledger-symbol / scripts 单测 230 / row-annotations 210 / verify-manifests |
| ci_runs_w210.txt | 本波代码批 runs（推送后回填） |
| MANIFEST_w210.txt | 清单（finalize-evidence 生成并复算） |

无 release_vX（不发正式版）。
