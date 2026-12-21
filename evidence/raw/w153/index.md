# w153 证据索引（SHA-256 新仓 · W153 草稿持久化 + 原子写残片判据 + 腾行 + README 重写）

wave = w153
repo = FastestAI_LiquidAgent-Harness-Android（SHA-256）
base = 1e3d152d5a113a233dd4410d78f786407dfdf555b5b02cd3585afb6f523e9dd4
code_tree = 27bc2f7720d3a47702a8999ae11e1d47ea0d017242fb6914eaec6215d42a894f
final_evidence_tree = d7f59d56918555f765bf826a7278adbe7682eaf8231933f95662c9746215a1df（证据批 B；CI / Release 登记批为文档提交）
prev_final_evidence_tree = 1e3d152d5a113a233dd4410d78f786407dfdf555b5b02cd3585afb6f523e9dd4

## 纸清单

| 纸 | 内容 | 结果 |
|---|---|---|
| g1_guard.txt | arch-guard 全量实跑（29 守卫 + 变异自证壳；主批树 27bc2f77） | PASS ok=28 vacuous=1 violation=0 fault=0；48077/49999（余 1922）；feature-chat 3429/3520、core-design 10398/12600、core-data 3889/4500 |
| g2_mutations_w153.txt | 现场变异自证（3 组：rememberSaveable / onDispose 同步 / JsonFileStore finally） | 3/3 红；还原后文件 sha256 与变异前一致 |
| g3_fulltest.txt | fulltest 全量 JVM 测试（主批树 27bc2f77） | 1405/0/0/0（21 模块；162 测试文件） |
| g4_apk.txt | debug APK 产物与装机回读 | 69533502 B；sha256 c15c3d17…；装机回读同值；versionCode 2 / 1.0.1-debug |
| g5_device.txt | 真机行使（Activity 重建 / 切页签草稿保留、新对话清空、发送闭环） | 闭环通过；无崩溃 |
| aux_gates_w153.txt | 辅助闸门（w55 / w46 / verify-manifests / scripts 单测） | 四路 rc=0 |
| ci_runs_w153.txt | 新仓 CI run 登记（Build / Secret scan / Release） | Build 50827809564 success（五 job）/ Secret 50827809676 success / Release 50828418268 success |
| release_v1.0.1.txt | 正式版 v1.0.1 发布记录（资产摘要 / 签名 / 真机冒烟） | tag v1.0.1 → d7f59d56；APK 3896298 B sha256 2f69b5bb…；AAB 5310033 B；mapping 47436880 B |
| MANIFEST_w153.txt | 本波证据清单 | 见文件 |

## 说明

- W152 遗留 P3-2 的受控回改：`evidence/raw/w152/g1_guard.txt` 与 `g3_fulltest.txt` 已在新仓 `c3db73c` 全新 clone 重跑替换（head 改为 `c3db73c…`，判定 / 计数不变：PASS ok=28 vacuous=1、1401/0/0/0），`MANIFEST_w152.txt` 同步重生成；订正记录见 `w152/index.md` 与 W153 handoff。
- 语料口径：本波 g1/g3 的 head 均为 `27bc2f77…`（主批提交树、dirty=no 实跑）；g3 的编译器告警行本地路径已按纪律脱敏为 `<workspace>`。
- 首推即绿：`d7f59d56` Build `50827809564` 五 job 全 success / Secret scan `50827809676` success；tag `v1.0.1` Release run `50828418268` success，正式资产已发布并完成真机升级冒烟。
