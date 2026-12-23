# W165 证据包

- wave = w165
- head = 8f60efb989268edea29babaeecd986b64c1d02c1bf0e7e83ecbe5033265abd76（主批）/ f1d8f0ebc55fc2da05a89b535de537bd8baf0c8788ed29c79d74a0e320662093（发布准备，tag v1.0.11 锚点）
- at = 2026-12-23T11:50Z
- dirty = 0（闸门均在干净树上实跑）

| 文件 | 内容 |
|---|---|
| g1_guard_w165.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 48366/49999（余 1633） |
| g2_mutations_w165.txt | 变异 8/8 必红（新增 3 判据 + W163 消费点 5 钉 + AppScaffold 1 钉）+ sha256 还原一致 |
| g3_fulltest_w165.txt | fulltest 1429/0/0/0（21 模块） |
| g4_apk_w165.txt | debug APK sha256 bb753380… / 69582650 B / versionCode 11 / 1.0.10-debug / 装机回读一致 |
| g5_device_w165.txt | F1 场景目视 + F3 大字体两行回退 + calculator/流式/页签坞/工具/抽屉回归 + 四项流畅度（含流式交叉 A/B）+ FATAL=0 |
| aux_gates_w165.txt | verify 15 份 123 行 rc=0 / w46 scanned=1193 / 脚本单测 203 / w55 OK |
| ci_runs_w165.txt | 新仓 CI run 登记（首推/版本/Release 全 success + W164 tip 补登记） |
| release_v1.0.11.txt | 正式版 v1.0.11 发布记录（资产摘要 / 签名 v3 Verifies） |

final_evidence_tree = 见收尾批提交
