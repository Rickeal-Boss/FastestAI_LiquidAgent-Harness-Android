# W216 证据索引

wave = w216
head = 604d4c37bf21c632216fb0f73908a5bace568517bd41914d1887bee6d3ddd482（批2 tip = 证据基线；首笔 0a29f13 / 批1 5fc40bb）
at = 2026-12-31T08:50Z（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w216.txt | arch-guard 全量输出（PASS ok=28 vacuous=1；G10 27 模块 48334/49999；app-ui 1163/1400；app 442/1600） |
| g2_mutations_w216.txt | 变异必红 3/3（m1 提示词句删除 / m2 锚句载体回退 / m3 G24 路径回退；三态 sha 留痕） |
| g3_fulltest_w216.txt | fulltest 终值（1726/0/0/0，235 XML，24 模块出 XML） |
| g4_apk_w216.txt | 终态 APK（72571617 B，sha256 dba09469…；:app-ui 拆分后干净树构建） |
| g5_device_w216.txt | 真机行使（安装 session 1738438035 / COLD 1287ms / 导航回归 + memory_write 审批卡链 / journal 143:143 / FATAL 0） |
| aux_gates_w216.txt | w55 / w46 / verify_contract_status / scripts 单测 246 / selftest 56/56 / row-annotations 216 / verify-manifests / verify-wave-anchors 正负控 + 负控的负控 |
| ci_runs_w216.txt | W216 推送双 run（Build/Secret，证据批 push head） |
| MANIFEST_w216.txt | 清单（finalize-evidence 生成并复算） |

无 release_vX（不发正式版）。
