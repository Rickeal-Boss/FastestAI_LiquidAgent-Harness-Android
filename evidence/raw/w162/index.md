# W162 证据包索引

wave = w162
head = 3f7f880cb32f28d6c15c168fc3de2bce643d313e136021a0467834a0b3167606（主批 = handoff 预置同笔）
at = 2026-12-22T15:17:16Z（g1 生成时点）
dirty = no（闸门实跑于干净树）

| 文件 | 内容 |
|---|---|
| g1_guard_w162.txt | arch-guard 全量输出（PASS ok=28 vacuous=1 violation=0 fault=0；48341/49999） |
| g3_fulltest_w162.txt | fulltest 全量输出（1426/0/0/0） |
| g2_mutations_w162.txt | 新判据变异验证（2/2 必红 + sha256 还原一致） |
| g4_apk_w162.txt | debug APK sha256 / size / badging / 装机核验 |
| g5_device_w162.txt | 真机证据（排版合并上屏 / calculator / 打字-滚动-流式帧统计 / FATAL=0） |
| aux_gates_w162.txt | w46 + scripts 单测 + w55 |
| ci_runs_w162.txt | 新仓 CI run 登记（Build / Secret scan / Release） |
| release_v1.0.8.txt | 正式版 v1.0.8 发布记录（资产摘要 / 签名） |
| MANIFEST_w162.txt | 本证据包清单（gen-manifest.py 162 生成） |

CI 实况与 Release 记录由收尾批回填。
