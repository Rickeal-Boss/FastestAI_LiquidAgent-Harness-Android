# W214 证据索引

wave = w214
head = bd9ad46cb31e16d7ba786d892f8143d37664c04791788eb17b5e0e08db65a64d（批2 tip = 证据基线；首笔 87e14d4 / 批1 a3164b5）
at = 2026-12-31T03:20Z（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w214.txt | arch-guard 全量输出（PASS ok=28 vacuous=1；G10 26 模块 48304/49999） |
| g2_mutations_w214.txt | 变异必红 10/10（m1–m4 同树重做 + x1–x6 新增；三态 sha 留痕） |
| g3_fulltest_w214.txt | fulltest 终值（1723/0/0/0，235 XML 汇总） |
| g4_apk_w214.txt | 终态 APK（72379848 B，sha256 eeba17ee…；装机三步法 session 1885616900） |
| g5_device_w214.txt | 真机三屏删除链（记忆 3→2 / MCP 新增→删除 / 沙箱 1→0；journal 142:142；FATAL 0） |
| aux_gates_w214.txt | w55 / w46 / verify_contract_status / scripts 单测 230 / selftest 56/56 / row-annotations 214 / verify-manifests |
| ci_runs_w214.txt | 契约㉒补登 W213 终态 tip e0ecc80 双 run（Build 52795462216 / Secret 52795462423） |
| MANIFEST_w214.txt | 清单（finalize-evidence 生成并复算） |

无 release_vX（不发正式版）。
