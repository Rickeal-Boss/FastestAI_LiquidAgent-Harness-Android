# W217 证据索引

wave = w217
head = 65194eaca719fff6e552b3b4a19680fc847adb2587d100660ee9d849654c15f0（批1 tip = 证据基线；首笔 c571c6d）
at = 2027-01-01T03:40Z（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w217.txt | arch-guard 全量输出（PASS ok=28 vacuous=1；G10 27 模块 48382/49999；app-ui 1201/1400；core-design 10649/12600） |
| g2_mutations_w217.txt | 变异必红 3/3（m1 backAction 短接 / m2 pressedScale 改常数 / m3 胶囊层加回 scaleX；三态 sha 留痕） |
| g3_fulltest_w217.txt | fulltest 终值（1736/0/0/0，236 XML，24 模块出 XML） |
| g4_apk_w217.txt | 终态 APK（72573357 B，sha256 3257c2ba…；干净树构建） |
| g5_device_w217.txt | 真机行使（安装 session 1966985205 / COLD 1282ms / 返回层级链 + 坞点设置 + 坞栏按压缩放 / journal 143:143 / FATAL 0） |
| aux_gates_w217.txt | w55 / w46 / verify_contract_status / scripts 单测 246 / selftest 56/56 / row-annotations 217 / verify-manifests / verify-wave-anchors 正负控 |
| ci_runs_w217.txt | W217 推送双 run（Build/Secret，证据批 push head） |
| MANIFEST_w217.txt | 清单（finalize-evidence 生成并复算） |

无 release_vX（不发正式版）。
