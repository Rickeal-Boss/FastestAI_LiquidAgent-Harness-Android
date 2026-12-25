# W176 证据包

- wave = w176
- head = d20b20798158d3e2d15109d17760003f3a9173fcc23bbc57550716a32fb9bd40（主批；BASE = c6c75dd W175 收尾批）
- at = 2026-12-25T02:45:00Z 附近
- dirty = 0（干净树取证；debug 包 a49b245e… 由代码终态构建并装机回读一致）

| 文件 | 内容 |
|---|---|
| g1_guard_w176.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 48781/49999（余 1218） |
| g2_mutations_w176.txt | 非等价变异 5/5 必红 + 1 等价探针（GREEN 如实登记）+ sha256 还原 |
| g3_fulltest_w176.txt | fulltest 1495/0/0/0（21 模块出 XML，判据 +6） |
| g4_apk_w176.txt | debug APK 71023032 B sha256 a49b245e…（构建与装机回读一致，版本 1.0.14-debug） |
| g5_device_w176.txt | 冷启 3029ms、777*13→10101、失败轨迹卡显示脱敏原因（新行为端到端）、新对话 12+34→46、journal 82/82 配平、FATAL=0/ANR=0 |
| aux_gates_w176.txt | verify / w46 三路 / w46 符号门 / scripts 203 / w55 / lint / G10 终值 |
| ci_runs_w176.txt | 契约㉒ W175 tip 双 run 补登 + 本波 main 推送 Build/Secret 双绿（无 Release） |
| index.md | 本索引 |
| MANIFEST_w176.txt | 逐件 sha256/字节清单（gen-manifest + verify-manifests） |

本波不发正式签名版（无版本批、无 tag、无 release.yml 运行）；正式版 v1.0.14 见 w174 证据包。

final_evidence_tree = 见本波收尾批（最终 tip 不硬写自指 sha）
