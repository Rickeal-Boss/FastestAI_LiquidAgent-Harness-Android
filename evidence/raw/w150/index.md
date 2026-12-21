# w150 证据索引

wave = w150
head = 0d596912aad42957326e9e9fce58bd99fb9e5cd4
code_tree = 16adb0981029c375c479bbad3433e0d5188f9b55
final_evidence_tree = 16adb0981029c375c479bbad3433e0d5188f9b55
prev_final_evidence_tree = 0d596912aad42957326e9e9fce58bd99fb9e5cd4
base = 0d596912aad42957326e9e9fce58bd99fb9e5cd4

## 纸清单

| 纸 | 内容 | 结果 |
|---|---|---|
| g1_guard.txt | arch-guard 全量实跑（29 守卫 + 变异自证壳） | PASS ok=28 vacuous=1 violation=0 fault=0；48024/49999（余 1975） |
| g3_fulltest.txt | fulltest 全量 JVM 测试 | 1389/0/0/0 |
| g4_apk.txt | debug APK 产物 | 72684272 B；sha256 0680a28f…（与 W149 同值——KDoc-only 改动编译产物等价）；装机回读同值 |
| g5_device.txt | 真机行使（工具循环 4 连击全链） | 5082/5555 全对；缓存 96.6%；gfx p90 30/GPU 6ms |
| g6_selftest_w150.txt | arch-guard-selftest（BASE clone 独占） | 52/52 PASS |
| verify_manifests_w150_final.txt | 收尾批终态全量复验（回填后） | 93 份全绿 rc=0 |

## 判据变化

- 1388 → **1389**（+1：`GenerationRoundTest.watchdogKDocMatchesFreezeClockReality` 源码钉）

## CI 实况

- 主批 `16adb098`：Build `50764476435` 五 job 全 success（Unit tests 1389 / Assemble Debug (JDK 21) / Arch guard (29 guards + mutation selftest) / Lint (baseline gate) / Secret scan） / Secret `50764476449` success（`created` 2026-12-21T08:54:45Z，公开 API 实取 completed/success/push）；首推即绿。收尾批回填 code_tree 并补登主批双 run；收尾批 tip run 由下一波首笔按契约㉒ 补登记。红 run 不销不掩。
