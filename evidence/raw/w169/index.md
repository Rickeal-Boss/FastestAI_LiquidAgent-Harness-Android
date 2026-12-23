# W169 证据包

- wave = w169
- head = （证据批提交后回填）
- at = 2026-12-24T02:25Z 附近（终值以 MANIFEST 复算为准）
- dirty = 0（零代码改动波：闸门在干净树上实跑；装机 = W168 构建产物 b1d58bcc…，回读一致）

| 文件 | 内容 |
|---|---|
| g1_guard_w169.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0 |
| g3_fulltest_w169.txt | fulltest 1437/0/0/0（与 W168 基线一致，21 模块） |
| g5_device_w169.txt | 真机性能基线复测（打字 p90 20ms / 滚动 p90 16ms）+ W168-F1/F2 回归 + calculator + FATAL=0 |
| aux_gates_w169.txt | verify / w46 / scripts 203 / w55 终值 |
| ci_runs_w169.txt | 证据批 3f985c7 Build 51409312438 / Secret 51409312170 双绿 + W168 tip 补登记 |
| ci_runs_w169.txt | CI run 登记（证据批 / 收尾批双 run + W168 tip 补登记） |

无 g2_mutations：零代码改动波，无判据变更 ⇒ 无变异行使（W164 先例，如实登记）。
无 g4_apk：无新构建；装机包 = W168 证据批 g4 同一 sha256（b1d58bcc…），回读见 W168 g4。
无 release 纸：2026-12-24 裁决停发正式版。

final_evidence_tree = 见收尾批提交
