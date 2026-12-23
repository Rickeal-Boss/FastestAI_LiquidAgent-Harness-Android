# W166 证据包

- wave = w166
- head = 5322b5a430da006a7621ddc967b6f09584fbdf48378be4a4cf341d13ba91bc2e（主批，单笔）
- at = 2026-12-23T12:50Z
- dirty = 0（闸门均在干净树上实跑）

| 文件 | 内容 |
|---|---|
| g1_guard_w166.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 48390/49999（余 1609） |
| g2_mutations_w166.txt | 变异 7/7 必红（F1 3 / F2 3 / F3 1）+ sha256 还原一致 |
| g3_fulltest_w166.txt | fulltest 1432/0/0/0（21 模块） |
| g4_apk_w166.txt | debug APK sha256 5e496b1a… / 70531224 B / versionCode 12 / 1.0.11-debug / 装机回读一致 |
| g5_device_w166.txt | 功能回归（calculator/流式/F2 预览截断与展开/F1 场景/F3 指示器/页签坞/抽屉）+ 四项流畅度（含流式交叉 A/B）+ FATAL=0 |
| aux_gates_w166.txt | verify 16 份 130 行 rc=0 / w46 scanned=1205 rc=0 / 脚本单测 203 / w55 OK |

final_evidence_tree = 见收尾批提交
