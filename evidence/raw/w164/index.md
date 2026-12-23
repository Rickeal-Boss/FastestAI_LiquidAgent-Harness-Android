# W164 证据包

- wave = w164
- head = 0f480a8aa9f9fb821556106ac1eb0d1e3d18d670220651a00de4bdf88d02c1b2（主批）/ 4d99a2c6b8cbfea1fd50f2547756cee25a9413d8175d1687d0b102eb5dd07e65（发布准备，tag v1.0.10 锚点）
- at = 2026-12-23T08:55Z
- dirty = 0（闸门均在干净树上实跑；fulltest/arch-guard 以 head=f07688e 基线跑，本波零代码改动）

| 文件 | 内容 |
|---|---|
| g1_guard_w164.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0 |
| g3_fulltest_w164.txt | fulltest 1426/0/0/0（与 W163 基线一致） |
| g4_apk_w164.txt | debug APK sha256 99437bd6… / 69,566,270 B / 装机回读一致 |
| g5_device_w164.txt | 真机全链回归（calculator/流式/页签坞/设置/工具/抽屉）+ 四项流畅度无回归 + FATAL=0 |
| aux_gates_w164.txt | verify 14 份 114 行 rc=0 / w46 scanned=1182 / 脚本单测 203 / w55 OK |
| ci_runs_w164.txt | 新仓 CI run 登记（首推/版本/Release 全 success + W163 tip 补登记） |
| release_v1.0.10.txt | 正式版 v1.0.10 发布记录（资产摘要 / 签名 v3 Verifies） |

无 g2_mutations：本波零代码改动，无判据变更 ⇒ 无变异行使（如实登记）。

final_evidence_tree = 见收尾批提交
