# W145 证据索引（index）

wave = w145
base = cf895bacda97c41957f672df7b192d77cfb24e0f
code_tree = d39ecce34d50ec7d7b379b961ef476fc5becf685
final_evidence_tree = pending
prev_final_evidence_tree = cf895bacda97c41957f672df7b192d77cfb24e0f
at = 2026-12-20T16:50Z
---

## ① 波次构成

- **BASE** = `cf895ba`（W144 收尾批5 = W144 波次最后提交，⑯-c 幂等）。W144 收尾批4 `a5cd07e` 双 run 与收尾批5 Secret run `50638278610` 由本波主批按契约㉒ 补登 w105 §五。
- **修复面**：F1 effectOutput 合成缓存守卫（去恒真 -1 哨兵 + 合成前 topLeft 归零）；F2 打字路径隔离（BasicTextField graphicsLayer + NoisePathCache/drawPath）；F3 skillMenuDismissed 重置迁本地 text；F4 EXIF IFD offset 越界钳制 + orientationTransform 全 8 档纯函数；F5 MANIFEST_w144 重生成 + ChatScreen 尾换行。
- **判据**：+5 = **1380**；fulltest **1380/0/0/0**（161 suites）。
- **数字**：全仓 **48016/49999（余 1983）**；core-design-liquid 4399/4400 余 1、feature-chat 3519/3520 余 1、core-design 10292/12600、core-data 3856/4500；APK **72684272** B（sha256 `1cebcd705406…8f7c`）。
- **真机**：打字 24 键 gfxinfo 73 帧 / janky 43.84% / p50 19 / p90 30 / p95 42 / p99 61，GPU p90 7ms；同代码前两次 p90 28/29；静态帧目检无回归；不回灌截图。

## ② 证据件清单

| 件 | 内容 |
|---|---|
| g1_guard.txt | arch-guard 全量实跑（PASS ok=28 vacuous=1 violation=0 fault=0） |
| g3_fulltest.txt | 全量 161 suites / 1380 tests / 0 failures（+5 判据明细） |
| g4_apk.txt | sha256 1cebcd70…（装机 pm path 回读同值）与构建/装机明细 |
| g5_typing.txt | 真机打字 gfxinfo 三次 + 对照 W144 + 静态帧目检 + 未行使 |
| g6_selftest_w145.txt | arch-guard-selftest 52/52 PASS（BASE clone 独占后台；标准头 + 原始输出） |

## ③ CI 实况

- **CI 实况**：主批 `d39ecce` Build `50655918519` 五 job 全 success（Arch guard / Unit tests / Lint / Assemble / Secret scan） / Secret `50655918528` success（公开 API 实取 completed/success/push，`created` 2026-12-20T17:20:10Z）；首推即绿。收尾批回填 code_tree 并补登主批双 run；收尾批 tip run 由下一波首笔按契约㉒ 补登记。红 run 不销不掩。
