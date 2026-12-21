# W155 证据索引（evidence/raw/w155/）

wave = w155
base = a26046b1d72db41e94730fbe7018d8dafa54d07805c5e6b3cca653ec427fd80e
code_tree = e400d5fff55c336541325732e1eb0e7d50ec5fcbf7437edf657cdc98c3cc40b4
final_evidence_tree = c748c22（证据批；收尾批 tip run 由下一波首笔补登记）
prev_final_evidence_tree = 1e3d152d5a113a233dd4410d78f786407dfdf555b5b02cd3585afb6f523e9dd4

| 文件 | 内容 | 备注 |
|---|---|---|
| g1_guard.txt | arch-guard PASS ok=28 vacuous=1；48209/49999；core-mcp 808/1400 | head=e400d5f 实跑 |
| g2_mutations_w155.txt | 2 组变异逐组必红、还原哈希一致 | 见文件 |
| g3_fulltest.txt | 1412/0/0/0；164 测试文件 | head=e400d5f 实跑 |
| g4_apk.txt | 69549886 B / sha256 f9ccbcf0…/ 装机回读同值 / versionCode 4 | 见文件 |
| g5_device.txt | 发送闭环 / calculator 探针 689976 / 缓存 96.7% / FATAL=0 | 见文件；端点标签已脱敏 |
| aux_gates_w155.txt | w55 / w46 / verify-manifests / scripts 单测 rc=0 | 见文件；w46 首跑抓端点标签脱敏复跑 |
| ci_runs_w155.txt | 新仓 CI run 登记（Build / Secret scan / Release） | 见文件（收尾批回填） |
| release_v1.0.3.txt | 正式版 v1.0.3 发布记录（资产摘要 / 签名） | 见文件（收尾批回填；正式包仅 CI 构建） |

## 口径注记

- 语料口径：本波 g1/g3 的 head 均为 `e400d5f…`（主批提交树、dirty=no 实跑）。
- g5 的端点标签按 w46 口径脱敏为 `<endpoint-label>`（form=model-name-or-vendor）。
- MCP 端到端 ⛔vacuous（既有用户裁决不测）；本波修复以 JVM 判据 + 变异闭环。
