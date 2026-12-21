# W148 证据索引 — a11y role 收尾 + footprint 流式守卫 + 渲染链路真机行使（后期阶段第 7 波）

wave = w148
head = 2a02f60668bd0a72766c21cc8f9cb748f76f2569
code_tree = 475dfd6d4f66c91ed126d7ce308b6fa55a2b6b6b
final_evidence_tree = pending
prev_final_evidence_tree = 2a02f60668bd0a72766c21cc8f9cb748f76f2569
base = 2a02f60668bd0a72766c21cc8f9cb748f76f2569

## 修复与行使摘要

- F1（P3 a11y）：clickable 文本行补 `role = Role.Button` 收尾（气泡操作行 / 工具轨迹组卡 / 端点抽屉四行；W147 同类余量）；判据 +3；feature-chat 顶格（KDoc 同笔腾 3 行）。
- F2（微性能）：`observeSessionFootprint` 加 `distinctUntilChanged`（bubbles 引用 + compression 值相等即跳过）——流式 120ms flush 不再每窗全量重建 history；判据 +1。
- 行使：工具 run 三连（56088 与时间戳全对，缓存命中 94.8%）；流式期组卡 `计算 3/3 ▸` + 点按展开；思考块双切换（W24-01 闭环）；检查 JSON Invalid 分支行列号；Markdown 开关粗体（测后还原 OFF）；端点抽屉档位/守卫/配置二段；打字 p90 40 / GPU 6ms、流式 p90 40 / GPU 4ms（噪声带内无回归）。
- 全量 1387/0/0/0；全仓 48025/49999（余 1974；feature-chat 3520/3520 顶格）；arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；APK 72684272 B（sha256 33b7ed57…，装机回读同值）；selftest 52/52 PASS（BASE clone 2a02f606）。

## 证据纸清单

| 文件 | 内容 |
|---|---|
| g1_guard.txt | arch-guard 全量实跑（PASS ok=28 vacuous=1 violation=0 fault=0；行数合计见纸） |
| g3_fulltest.txt | 全量 JVM 单测（机器格式行见纸） |
| g4_apk.txt | APK 产物（sha256 33b7ed57…；字节数见纸，装机回读同值） |
| g5_device.txt | 真机行使（工具 run / 组卡展开 / 思考块 / Markdown / 端点抽屉 / gfxinfo） |
| g6_selftest_w148.txt | arch-guard-selftest（BASE clone 2a02f606；52/52 PASS） |

## 数字对账

numbers.json 三检查 × 三 target（handoff / ledger / index；key = line_cap / fulltest / apk_bytes，pattern 形态见 numbers.json 本体）。覆盖面指纹 = CI `RECONCILE_SPEC_SHA` 同值（随本波 numbers.json 定稿重算登记）。

## CI 实况

- **CI 实况**：主批 `475dfd6d` Build `50742595700` 五 job 全 success（Assemble Debug / Lint (baseline gate) / Arch guard (29 guards + mutation selftest) / Unit tests 1387 / Secret scan） / Secret `50742595940` success（公开 API 实取 completed/success/push，`created` 2026-12-21T06:24:05Z）；首推即绿。收尾批回填 code_tree 并补登主批双 run；收尾批 tip run 由下一波首笔按契约㉒ 补登记。红 run 不销不掩。
