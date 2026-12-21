# w151 证据索引

wave = w151
head = de6734fec5bd7884e2268c05c8478de737956645
code_tree = a7e463513004b3ad7e87c3462e4141a651ecb6b8
final_evidence_tree = a7e463513004b3ad7e87c3462e4141a651ecb6b8
prev_final_evidence_tree = de6734fec5bd7884e2268c05c8478de737956645
base = de6734fec5bd7884e2268c05c8478de737956645

## 纸清单

| 纸 | 内容 | 结果 |
|---|---|---|
| g1_guard.txt | arch-guard 全量实跑（29 守卫 + 变异自证壳） | PASS ok=28 vacuous=1 violation=0 fault=0；48042/49999（余 1957） |
| g3_fulltest.txt | fulltest 全量 JVM 测试 | 1391/0/0/0 |
| g4_apk.txt | debug APK 产物 | 72684272 B；sha256 00ab49a1…；装机回读同值 |
| g5_device.txt | 真机行使（导入双夹具 / 密钥原子写 / F3 回归实录） | 保存-删除全链通过；F3 中间态回归真机捕获同波修复；gfx p90 25 |
| g6_selftest_w151.txt | arch-guard-selftest（BASE clone 独占） | 52/52 PASS |
| verify_manifests_w151_final.txt | 收尾批终态全量复验（回填后） | 94 份全绿 rc=0 |

## 判据变化

- 1389 → **1391**（+2：`SessionImportParserTest.jsonlRejectsUnknownRoleEvenWhenBodyIsBlank` 变异必红 + `EndpointSecretStoreTest.atomicWriteOverwritesCleanlyWithoutTempResidue` 机制钉）

## CI 实况

- 主批 `a7e46351`：Build `50784959767` 五 job 全 success（Arch guard (29 guards + mutation selftest) / Secret scan (gitleaks + trufflehog) / Unit tests / Assemble Debug (JDK 21) / Lint (baseline gate)） / Secret `50784959954` success（`created` 2026-12-21T10:55:17Z，公开 API 实取 completed/success/push）；首推即绿。收尾批回填 code_tree 并补登主批双 run；收尾批 tip run 由下一波首笔按契约㉒ 补登记。红 run 不销不掩。
