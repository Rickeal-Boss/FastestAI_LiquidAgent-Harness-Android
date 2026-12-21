# W147 证据索引 — a11y role 修复 + 设置子页面/技能面板真机行使（后期阶段第 6 波）

wave = w147
head = c6311acb63d803810d038d3dd925d899754f7635
code_tree = ab2c50b29b4dad12f60e81217a62640ef84e0f18
final_evidence_tree = pending
prev_final_evidence_tree = c6311acb63d803810d038d3dd925d899754f7635
base = c6311acb63d803810d038d3dd925d899754f7635

## 修复与行使摘要

- F1（P3 a11y）：菜单条目 clickable 补 `role = Role.Button`（SkillMentionPanel @ 面板条目 + ChatTopBar OverflowItem；与 ConversationDrawer.DrawerEntryRow 同口径）；判据 +2 → 1383；feature-chat 顶格（KDoc 同笔腾 2 行）。
- 行使：设置全部子页（端点/技能/记忆/工具/沙箱/MCP）；技能开关重启持久化；技能面板实弹（@ 触发 5 技能 + 点选插入；订正 W146 g5「设备无 skill 条目」误判，W146 证据不回改）；端点探测双路径（设备全局 DNS 故障窗口错误正确上屏 → WiFi 重置恢复 → 连接正常 1428ms）；F1 新包 @ 面板冒烟无回归。
- 全量 1383/0/0/0（161 suites）；全仓 48017/49999（余 1982；feature-chat 3520/3520 顶格）；arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；APK 72684272 B（sha256 b6e72847…，装机回读同值）；selftest 52/52 PASS（BASE clone c6311ac）。

## 证据纸清单

| 文件 | 内容 |
|---|---|
| g1_guard.txt | arch-guard 全量实跑（PASS ok=28 vacuous=1 violation=0 fault=0；行数合计见纸） |
| g3_fulltest.txt | 全量 JVM 单测（161 suites；机器格式行见纸） |
| g4_apk.txt | APK 产物（sha256 b6e72847…；字节数见纸，装机回读同值） |
| g5_typing.txt | 真机行使（设置子页面 / 技能面板 / 开关持久化 / 探测双路径 / DNS 诊断） |
| g6_selftest_w147.txt | arch-guard-selftest（BASE clone c6311ac；52/52 PASS） |

## 数字对账

numbers.json 三检查 × 三 target（handoff / ledger / index；key = line_cap / fulltest / apk_bytes，pattern 形态见 numbers.json 本体）。覆盖面指纹 = `a8f739835c1fc47ef96f6af0c5bc9d15d71679845f57fbe1ab934089bbcddf3a`（CI `RECONCILE_SPEC_SHA` 同值）。

## CI 实况

- **CI 实况**：主批 `ab2c50b` Build `50711821556` 五 job 全 success（Arch guard (29 guards + mutation selftest) / Unit tests 1383 / Lint / Assemble / Secret scan） / Secret `50711821549` success（公开 API 实取 completed/success/push，`created` 2026-12-21T02:05:39Z）；首推即绿（首推遇代理 502 重试后成功，非 CI 红）。收尾批回填 code_tree 并补登主批双 run；收尾批 tip run 由下一波首笔按契约㉒ 补登记。红 run 不销不掩。
