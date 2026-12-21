# w149 证据索引

wave = w149
head = 997dab41e683d7a07d960f55280112eba0c77cbd
code_tree = e93600ee423d758732338c1c532b2fd10de67ba4
final_evidence_tree = e93600ee423d758732338c1c532b2fd10de67ba4
prev_final_evidence_tree = 997dab41e683d7a07d960f55280112eba0c77cbd
base = 997dab41e683d7a07d960f55280112eba0c77cbd

## 纸清单

| 纸 | 内容 | 结果 |
|---|---|---|
| g1_guard.txt | arch-guard 全量实跑（29 守卫 + 变异自证壳） | PASS ok=28 vacuous=1 violation=0 fault=0；48024/49999（余 1975） |
| g3_fulltest.txt | fulltest 全量 JVM 测试 | 1388/0/0/0（162 suites） |
| g4_apk.txt | debug APK 产物 | 72684272 B；sha256 0680a28f…；装机回读同值 |
| g5_device.txt | 真机行使（长回答流式 + 打字基线） | 30 行全渲染；流式 p90 29 / GPU 7ms；打字 p90 18 |
| g6_selftest_w149.txt | arch-guard-selftest（BASE clone 独占） | 52/52 PASS |
| verify_manifests_w149_final.txt | 收尾批终态全量复验（回填后） | 92 份全绿 rc=0 |

## 判据变化

- 1387 → **1388**（+1：`DeltaTrackerTwoHitTest.incrementalFastPathSkipsBufferCopy` 源码钉）

## CI 实况

- 主批 `e93600ee`：Build `50754127264` 五 job 全 success（Assemble Debug (JDK 21) / Lint (baseline gate) / Arch guard (29 guards + mutation selftest) / Unit tests 1388 / Secret scan） / Secret `50754127229` success（`created` 2026-12-21T07:46:48Z，公开 API 实取 completed/success/push）；首推即绿。收尾批回填 code_tree 并补登主批双 run；收尾批 tip run 由下一波首笔按契约㉒ 补登记。红 run 不销不掩。
