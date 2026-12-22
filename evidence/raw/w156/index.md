# W156 证据索引（evidence/raw/w156/）

wave = w156
base = b70e02fa1d6295e040f448ad6517ccb40f77248d95d765f2b9ab2739e6e9b319
code_tree = 5ba470d48cd34834b3e3d95570c8917844ebd3ef4ee97b1a48c8fcb21b581f11
final_evidence_tree = b4268516b44437c334b197a4ca75b0be788be8e7f98e41cc3fc58a02f9e042e6（证据批；收尾批 tip run 由下一波首笔补登记）
prev_final_evidence_tree = b70e02fa1d6295e040f448ad6517ccb40f77248d95d765f2b9ab2739e6e9b319

| 文件 | 内容 | 备注 |
|---|---|---|
| g1_guard.txt | arch-guard PASS ok=28 vacuous=1；48219/49999；core-chat-state 1425/1500、feature-settings 3443/3500 | head=5ba470d 实跑 |
| g2_mutations_w156.txt | 3 组变异逐组必红、还原哈希一致 | 见文件（自动化脚本实跑） |
| g3_fulltest.txt | 1415/0/0/0；166 测试文件 | head=5ba470d 实跑 |
| g4_apk.txt | versionCode 5 / 1.0.4-debug / sha256 2a8190bb… / 装机回读同值 | 见文件 |
| g5_device.txt | 发送闭环 / calculator 689976 / 3×新建对话 / MCP 刷新 / FATAL=0 / p90 40ms | 见文件；设备序列号已脱敏 |
| aux_gates_w156.txt | w55 / w46 / verify-manifests / scripts 单测 rc=0 | 见文件；w46 终值 scanned=2633 |
| ci_runs_w156.txt | 新仓 CI run 登记（主批 / 证据批 / W155 tip 补登记） | 见文件 |
| release_v1.0.4.txt | 正式版 v1.0.4 发布记录（资产摘要 / 签名） | 见文件（收尾批回填；正式包仅 CI 构建） |

## 口径注记

- 语料口径：本波 g1/g3 的 head 均为 `5ba470d…`（主批提交树、dirty=no 实跑）。
- g5 的设备序列号按 w46 口径脱敏为 `<device-serial>`。
- MCP 端到端 ⛔vacuous（既有用户裁决不测）；本波修复以 JVM 判据 + 变异闭环 +
  设置页 MCP 刷新动作行使（w63probe / w124probe 离线，刷新路径本身无崩溃）。
- 本波新增变异面 3 组（A / B / B+C），自动化脚本 `_scratch_w156_mut.py` 一次跑完
  （改 → 跑 → 还原 → sha256 assert），脚本在仓外不入仓。
