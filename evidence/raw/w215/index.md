# W215 证据索引

wave = w215
head = 26dc0af6baba51f5629375d82c165effa578d4bbab4c5fe1a249d14e611a47e2（批2 tip = 证据基线；首笔 530f08a / 批1 528e1f5）
at = 2026-12-31T06:55Z（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w215.txt | arch-guard 全量输出（PASS ok=28 vacuous=1；G10 26 模块 48304/49999） |
| g2_mutations_w215.txt | 变异必红 2/2（y1 扫描 B 泛化 / y2 扫描 C 调用点计数；三态 sha 留痕） |
| g3_fulltest_w215.txt | fulltest 终值（1725/0/0/0，235 XML 汇总） |
| g4_apk_w215.txt | 终态 APK（72379848 B，sha256 eeba17ee…；与 W214 同 sha） |
| g5_device_w215.txt | 真机回归冒烟（安装 session 1251461706 / COLD 1338ms / 设置页可达 / journal 142:142 / FATAL 0） |
| aux_gates_w215.txt | w55 / w46 / verify_contract_status / scripts 单测 243 / selftest 56/56 / row-annotations 215 / verify-manifests / verify-wave-anchors 正负控 |
| ci_runs_w215.txt | 契约㉒补登 W214 终态 tip 4bf1398 双 run（Build 52896573560 / Secret 52896573775） |
| MANIFEST_w215.txt | 清单（finalize-evidence 生成并复算） |

无 release_vX（不发正式版）。
