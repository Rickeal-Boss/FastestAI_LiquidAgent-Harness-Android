# W157 证据索引（evidence/raw/w157/）

wave = w157
base = 4a6d174ab78767eb6fecc7a69a28ccf11cf848f605e8503d1afe5438c82be276
code_tree = a4f79805d71679a179d56968296fadf54396957e5b3cb57e34145cdb529e9fac
final_evidence_tree = 83a706590f7db0dc15cab45cfbdf7e142a3cc4452640b5118bafb71669605163（证据批；收尾批 tip run 由下一波首笔补登记）
prev_final_evidence_tree = 4a6d174ab78767eb6fecc7a69a28ccf11cf848f605e8503d1afe5438c82be276

| 文件 | 内容 | 备注 |
|---|---|---|
| g1_guard.txt | arch-guard PASS ok=28 vacuous=1；48219/49999 | head=a4f7980 实跑 |
| g2_mutations_w157.txt | 1 组变异必红、还原哈希一致 | 见文件（自动化脚本实跑） |
| g3_fulltest.txt | 1416/0/0/0；166 测试文件 | head=a4f7980 实跑 |
| g4_apk.txt | versionCode 6 / 1.0.5-debug / sha256 d75b0163… / 装机回读同值 | 见文件 |
| g5_device.txt | 测试连接（解密路径）连接正常 / calculator 7006652 / FATAL=0 / p90 36ms | 见文件；设备序列号已脱敏 |
| aux_gates_w157.txt | w55 / w46 / verify-manifests / scripts 单测 rc=0 | 见文件 |
| ci_runs_w157.txt | 新仓 CI run 登记（主批 / W156 tip 补登记） | 见文件（收尾批回填 Release） |
| release_v1.0.5.txt | 正式版 v1.0.5 发布记录（资产摘要 / 签名） | 见文件（收尾批回填；正式包仅 CI 构建） |

## 口径注记

- 语料口径：本波 g1/g3 的 head 均为 `a4f7980…`（主批提交树、dirty=no 实跑）。
- g5 的设备序列号按 w46 口径脱敏为 `<device-serial>`；端点 host 为公开文档域。
- Keystore 解密耗时 ⛔不可稳定量化（R11 触发条件为冷启窗口）；本波以 JVM 判据 +
  变异闭环 + 真机功能行使（连接正常上屏）闭环。
- MCP 端到端 ⛔vacuous（既有用户裁决不测）。
