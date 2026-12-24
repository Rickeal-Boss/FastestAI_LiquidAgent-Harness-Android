# W175 证据包

- wave = w175
- head = 697ece16543ff76347626837cc60b2d9cb272d3c11aebd2ff4dc3afde87d4bc7（代码终态 = 主批 b664037 + 修正批 697ece1；BASE = af3cfef W174 收尾批）
- at = 2026-12-24T16:42:00Z 附近
- dirty = 0（干净树取证；debug 包 12a8a339… 由代码终态构建并装机回读一致）

| 文件 | 内容 |
|---|---|
| g1_guard_w175.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 48712/49999（余 1287） |
| g2_mutations_w175.txt | 非等价变异 23/23 必红 + sha256 还原（6 条源码消费点钉如实标注） |
| g3_fulltest_w175.txt | fulltest 1489/0/0/0（21 模块出 XML，判据 +15） |
| g4_apk_w175.txt | debug APK 70110696 B sha256 12a8a339…（构建与装机回读一致，版本 1.0.14-debug） |
| g5_device_w175.txt | 工具 run 777*13→10101、新对话立即发送 12+34→46、沙箱 __error__ 渲染与删除三连点、journal 79/79 配平、FATAL=0/ANR=0 |
| aux_gates_w175.txt | verify / w46 三路 / w46 符号门 / scripts 203 / w55 / lint / G10 终值 |
| ci_runs_w175.txt | 契约㉒ W174 tip 双 run 补登 + 本波 main 推送 Build/Secret 双绿（无 Release） |
| index.md | 本索引 |
| MANIFEST_w175.txt | 逐件 sha256/字节清单（gen-manifest + verify-manifests） |

本波不发正式签名版（无版本批、无 tag、无 release.yml 运行）；正式版 v1.0.14 见 w174 证据包。

final_evidence_tree = 见本波收尾批（最终 tip 不硬写自指 sha）
