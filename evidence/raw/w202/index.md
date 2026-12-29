# W202 证据索引

wave = w202
head = 5cab6ff（波号批 = 本波已推送 tip；代码终态 = 批1 87f5a41）
提交链：批1 87f5a41（三外审裁决修复面 + 7 必红变异，本波最后代码提交）→ 批2 40a6f7f（KDoc/文档/证据措辞订正）→ 波号批 5cab6ff（CURRENT_WAVE 202）
发版：无（不打 tag、不跑 release.yml，versionCode 15 / 1.0.14 冻结）

| 纸 | 内容 |
|---|---|
| g1_guard_w202.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 49754/49999（+16：core-data +57-41 净 +16；feature-settings 3500/3500 净 0 顶格维持）；3501 中间态如实记录 |
| g2_mutations_w202.txt | 7/7 RED：mx1–mx7（装配钉 2 / K/N 接线钉 2 / 提示词第 3 条 / 单次 all() / 清扫失败可见化）；三报告 GREEN 探针 q1/q2/q3 全部转红 |
| g3_fulltest_w202.txt | fulltest 1654/0/0/0（22 模块含 1 豁免，221 XML）；+6 @Test（1648→1654）；EXPECTED_TESTS 1654 同提交对账 |
| g4_apk_w202.txt | 终态 debug 包 71391960 B，sha256 949466fa…；三步安装法 Success（session 805829096） |
| g5_device_w202.txt | 冷启 COLD 1876ms + loadMemory 空态/数据两路 + 审批卡允许回归 + md 引用化 + memory_search 命中 + memory_rendered=1/1 两态 + journal 262 行 131/131 配平 + FATAL/ANR 0；sweep 失败账与 K<N 分支 ⛔vacuous（源码钉 + 变异承重） |
| aux_gates_w202.txt | w55 OK 认领 23 / verify_contract_status rows=32 bad=0 / 行注记 202 / scripts 单测 224 OK / w46 scanned=1621 unregistered=0 rc=0 |
| ci_runs_w202.txt | 批1/批2/波号批公开 API 实查四字段（Build 52453797018 真红 1 BAD 留史——g5 回改与 MANIFEST 重算分离，证据批消解；Secret 52453797040 success） |
| MANIFEST_w202.txt | 本目录清单（gen-manifest.py 202 生成 + verify-manifests.py 复算：52 份 418 行 ok=418 bad=0 rc=0，收尾批重算终值） |

说明：本波 7 组变异全红；三报告零证伪、一处定性冲突裁决（loadMemory 真缺陷）、一处重复建议 ⛔不适用。
