# W162 证据包索引

wave = w162
base = 97dedc12956332c8b2b8e2895580361cac413b2a335e37ff6d53e5c62a96c2b5
code_tree = 3f7f880cb32f28d6c15c168fc3de2bce643d313e136021a0467834a0b3167606
final_evidence_tree = 6ca6b51d95ab4881b0de2ad695ece4dc1fde805423f5b7e4aed79d5579782413
prev_final_evidence_tree = 97dedc12956332c8b2b8e2895580361cac413b2a335e37ff6d53e5c62a96c2b5

| 文件 | 内容 | 备注 |
|---|---|---|
| g1_guard_w162.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 48341/49999 | head=3f7f880（干净树实跑） |
| g2_mutations_w162.txt | 变异 2/2 必红（usage 命中率前置 / 合并 Row 结构钉）+ 还原 sha256 一致 | 自动化脚本实跑 |
| g3_fulltest_w162.txt | 1426/0/0/0（22 模块） | head=3f7f880 实跑 |
| g4_apk_w162.txt | debug versionCode 8 / 1.0.7-debug / sha256 dc3aa205… / 装机回读同值 | 见文件 |
| g5_device_w162.txt | 合并行上屏 / 新格式命中率前置 / calculator ×2 / 打字-滚动-流式帧统计 / FATAL=0 | 见文件；序列号已脱敏 |
| aux_gates_w162.txt | w46 scanned=1159 / verify 12 份 95 行 / scripts 单测 203 / w55 | 见文件（收尾批终值） |
| ci_runs_w162.txt | 新仓 CI run 登记（W161 tip 补登记 / 首推绿 / 版本提交绿 / Release） | 见文件（收尾批终值） |
| release_v1.0.8.txt | 正式版 v1.0.8 发布记录（资产摘要 / v3 签名 / aapt2 versionCode 9） | 见文件（收尾批回填） |

本波无删除面；新增 1 个现役证据包 w162（全文本，无图片）。
