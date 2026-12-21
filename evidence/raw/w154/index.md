# w154 证据索引（SHA-256 新仓 · W154 输入框高度封顶 + speak 泄漏修复 + Markdown 记忆化 + v1.0.2）

wave = w154
repo = FastestAI_LiquidAgent-Harness-Android（SHA-256）
base = 3f2964be7a2c411f1f4b31391fa0e052870a965410795b5d672269417caa42fe
code_tree = 1c9d33ce1476be52da999718123fa7137877b20030ac98baf394e9d82bd5dc4f
final_evidence_tree = 9de486d74893e7be7a0d40c2f5b2371d63e8cd1772c54e74c3bb1dbd8a190a66（证据批 B；CI / Release 登记批为文档提交）
prev_final_evidence_tree = 3f2964be7a2c411f1f4b31391fa0e052870a965410795b5d672269417caa42fe

## 纸清单

| 纸 | 内容 | 结果 |
|---|---|---|
| g1_guard.txt | arch-guard 全量实跑（29 守卫 + 变异自证壳；主批树 1c9d33c） | PASS ok=28 vacuous=1 violation=0 fault=0；48193/49999（余 1806）；feature-chat 3478/3520、core-agent 4158/6500 |
| g2_mutations_w154.txt | 现场变异自证（5 组：verticalScroll / heightIn max / speak 失败回收 / 线程退出 / Markdown remember） | 5/5 红；还原后文件 sha256 与变异前一致 |
| g3_fulltest.txt | fulltest 全量 JVM 测试（主批树 1c9d33c） | 1410/0/0/0（21 覆盖模块；164 测试文件） |
| g4_apk.txt | debug APK 产物与装机回读 | 70271240 B；sha256 d16a74ba…；装机回读同值；versionCode 3 / 1.0.2-debug |
| g5_device.txt | 真机行使（高度封顶 + 贴底跟随 / 拖离停跟随、分支草稿重置、重建回归） | 闭环通过；FATAL=0 |
| aux_gates_w154.txt | 辅助闸门（w55 / w46 / verify-manifests / scripts 单测） | rc=0（w46 首跑抓设备序列号 → 脱敏复跑通过） |
| ci_runs_w154.txt | 新仓 CI run 登记（Build / Secret scan / Release） | Build 50855549608 success（五 job）/ Secret 50855549502 success / Release 50856546777 success |
| release_v1.0.2.txt | 正式版 v1.0.2 发布记录（资产摘要 / 签名 / 远端核验） | tag v1.0.2 → 9de486d7；APK 3896298 B sha256 1591db1a…；AAB 5312664 B；mapping 47431428 B；versionCode 3 / 1.0.2 |
| MANIFEST_w154.txt | 本波证据清单 | 见文件 |

## 说明

- 语料口径：本波 g1/g3 的 head 均为 `1c9d33c…`（主批提交树、dirty=no 实跑）；g3 本波无带路径编译告警行。
- 正式包 v1.0.2 不本地构建：仅 tag `v1.0.2` 触发 CI 签名轨（Release workflow），资产经远端 API 核验。
- 真机行使的「行使矩阵 + 终版复验」双构建说明见 `g5_device.txt` 包与装机段。
