# W146 证据索引 — P1 回归修复 + 未行使面真机行使（后期阶段第 5 波）

wave = w146
head = 26f24e5a849fb41ac1ec7689f8e36746a6162f20
code_tree = 957420614fd45043511179ea9ad6652f824ed8d4
final_evidence_tree = pending
prev_final_evidence_tree = 26f24e5a849fb41ac1ec7689f8e36746a6162f20
base = 26f24e5a849fb41ac1ec7689f8e36746a6162f20

## 修复与行使摘要

- F1（P1 回归）：发送后输入框残留（W144-F2 失焦同步 × draft 跟随时序竞争；真机实摔 + 重启判别实锤本地态竞争）→ onSend 后立即 `text = ""`；判据 sendClearsLocalTextImmediately（源码钉 + 顺序负控）。
- 行使：EXIF orientation=6 壁纸复测 ✓（左蓝右红 = 旋转正确）；发送清空复测 ✓；流式 gfxinfo p90 28（长列表口径）；打字 p90 42（零代码变化归环境噪声）。
- 判据 +1 → 1381；全量 1381/0/0/0（161 suites）；全仓 48017/49999（余 1982；feature-chat 3520/3520 顶格）；arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；APK 72684272 B（sha256 a450fd23…，装机回读同值）；selftest 52/52 PASS（BASE clone 26f24e5）。

## 证据纸清单

| 文件 | 内容 |
|---|---|
| g1_guard.txt | arch-guard 全量实跑（PASS ok=28 vacuous=1 violation=0 fault=0；行数合计见纸） |
| g3_fulltest.txt | 全量 JVM 单测（161 suites；机器格式行见纸） |
| g4_apk.txt | APK 产物（sha256 a450fd23…；字节数见纸，装机回读同值） |
| g5_typing.txt | 真机行使（EXIF 复测 / 发送清空复测 / 流式与打字 gfxinfo / 目检） |
| g6_selftest_w146.txt | arch-guard-selftest（BASE clone 26f24e5；52/52 PASS） |

## 数字对账

numbers.json 三检查 × 三 target（handoff / ledger / index；key = line_cap / fulltest / apk_bytes，pattern 形态见 numbers.json 本体）。覆盖面指纹 = `c9b9dfa220fca25302d296d6d238c2727dc859d7072e716adeaa8888f8b0a241`（CI `RECONCILE_SPEC_SHA` 同值）。

## CI 实况

- **CI 实况**：主批 `9574206` Build `50690381983` 五 job 全 success（Arch guard (29 guards + mutation selftest) / Unit tests 1381 / Lint / Assemble / Secret scan） / Secret `50690382082` success（公开 API 实取 completed/success/push，`created` 2026-12-20T22:45:10Z）；首推即绿。收尾批回填 code_tree 并补登主批双 run；收尾批 tip run 由下一波首笔按契约㉒ 补登记。红 run 不销不掩。
