wave = w161
base = 9b78f8a47553a85b9ab05c5e79bcf90dca0a75eb684646d9f08fd9488d906194
code_tree = c6ae9225077282e27e5db66d4b75cebae35b3b32b053217d5cf4af66dafaa3c7
final_evidence_tree = 0746976c2fa8bd615997ab9e8eb209bcb6640db7fbda00af0b07ba0d0c5aa815
prev_final_evidence_tree = 9b78f8a47553a85b9ab05c5e79bcf90dca0a75eb684646d9f08fd9488d906194

| 文件 | 内容 | 备注 |
|---|---|---|
| g1_guard_w161.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 48334/49999；core-design-liquid 4499/4500 | head=ef23c00（干净树实跑） |
| g2_mutations_w161.txt | 变异 4/4 必红（effectDirty 绕冻结 / 释放指纹重置 / 零尺寸守卫 / 草稿恢复 guard）+ 还原 sha256 一致 | 自动化脚本实跑 |
| g3_fulltest_w161.txt | 1424/0/0/0（21 模块 / 168 测试文件） | head=ef23c00 实跑 |
| g4_apk_w161.txt | versionCode 8 / 1.0.7-debug / sha256 74387896… / 装机回读同值 | 见文件 |
| g5_device_w161.txt | calculator 123*456=56088（50ms，缓存 94.0%）/ FATAL=0 / 旧数据保留 | 见文件；序列号已脱敏 |
| aux_gates_w161.txt | w55 / verify-manifests / scripts 单测 203 / w46 rc=0 | 见文件（收尾批回填终值） |
| ci_runs_w161.txt | 新仓 CI run 登记（W160 tip 补登记 / 首推红与修复绿 / Release） | 见文件（收尾批终值） |
| release_v1.0.7.txt | 正式版 v1.0.7 发布记录（资产摘要 / v3 签名 / aapt2） | 见文件（收尾批回填） |

瘦身边界说明：本笔同批删除 1876 个在树文件（94 个历史证据包 + 341 张图片 + 150 份历史 handoff +
docs/analysis 134 + output 2）；非历史重写。W152–W160 现役 9 个证据包与 9 份 handoff 保留。
本波新增 1 个现役证据包 w161（全文本，无图片）。
