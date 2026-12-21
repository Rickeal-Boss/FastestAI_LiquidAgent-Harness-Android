# W144 证据索引（index）

wave = w144
base = 071a6aa5c9a984647d871ddf9aba4e7183dd1caa
code_tree = da967a8a425505a740b2f57c7e55050d1673011b
final_evidence_tree = pending
prev_final_evidence_tree = 071a6aa5c9a984647d871ddf9aba4e7183dd1caa
at = 2026-12-20T09:35Z
---

## ① 波次构成

- **BASE** = `071a6aa`（W143 收尾批 = W143 波次最后提交，⑯-c 幂等）。W143 收尾批双 run（Build `50598826535` / Secret `50598826549`，双绿）由本波主批按契约㉒ 补登记 w105 §五（主批漏登、修复批补齐，如实）。
- **修复面**：F1 玻璃效果合成缓存（effectsKey + effectOutput ≤1M px² + Brush remember）；F2 输入栏打字本地化（每键 0 次 VM 写 + canSendLocally + skill 回填本地化）；F3 U8 销账（release/take 失败 log）。
- **判据**：+14 = **1375**；fulltest **1375/0/0/0**（161 suites）。
- **数字**：全仓 **47973/49999**（余 2026）；core-design-liquid 4399/4400 余 1、feature-chat 3520/3520 贴线、core-design 10261/12600（修复批拆 GlassRenderCache.kt 100 行外提，G10/G11 复位）；APK **72649712** B（sha `40d1e8fe…`）。
- **真机**：F1 debug log 实证（打字 10 键 RenderEffect 重建 0 次 / effectOutput 重合成 0 次）；打字 gfxinfo 三阶段（W143 30 → F1 36 → F2 32；p50=19 仍超 11.1ms，剩余 = TextField 固有 + 全树 draw + 调度，ⓒ 登记）。

## ② 证据件清单

| 件 | 内容 |
|---|---|
| g1_guard.txt | arch-guard 关键项 PowerShell 复算（Bash 工具间歇故障，完整脚本未本地跑；G10 三模块过 / G11 ChatInputBar 120≤132 / G16 新日志全英文） |
| g3_fulltest.txt | 全量 161 suites / 1375 tests / 0 failures（+14 判据明细） |
| g4_apk.txt | APK 72649712 B / sha256 40d1e8fe…（装机 pm path 逐字节一致） |
| g5_typing.txt | 真机行使：打字 gfxinfo 三阶段 + framestats 归因 + F1 debug log 实证 + 未行使如实 |
| g5_shot_typing.png | 打字态截图（多行输入 + 发送键可用态；顶栏端点带同色填充脱敏） |
| g6_selftest_w144.txt | arch-guard-selftest 52/52 PASS（独占后台 1994s；标准头 + 原始输出） |

## ③ CI 实况

- **CI 实况**：主批 `fd33cbb` 双红（Build `50611316362`：G10/G11 + selftest-paper-latest 缺 g6 纸；Secret `50611316377`：g5 设备标识形态）→ 修复批1 `1619cff`（G10 复位；G11 125>120 + g6 缺）→ 修复批2 `2ad177a`（**Arch guard 绿 = G10/G11 复位**；仅 Unit tests 缺 g6）→ 修复批3/4（paper-binding 双锚）→ 修复批5 `befd87c`（**BASE clone 重跑 selftest 52/52**，内嵌头=071a6aa=纸 head 自洽）→ 修复批6/7/8/9/10/11（paper-timeline 标准头 / UNREGISTERED_RUN 递归 ×5 / number-reconcile wave 字符串化 / 覆盖面指纹 Ordinal 修正 / :core-design 2 例源码钉迁移）→ **修复批12 `da967a8` Build `50634789920` 五 job 全绿 = 本波唯一绿 Build 代码提交（code_tree 回填对象）**→ 收尾批2/3（⑯-d dirty 行 + UNREGISTERED_RUN）→ **收尾批4 `a5cd07e` 双绿（Build `50637361734` / Secret `50637361683`）——⑩ attest-selftest OK run=50634789920 selftest=52/52 PASS + verify 87/1193 rc=0**。红 run 不销不掩。本波收尾批 tip run 由下一波首笔按契约㉒ 补登记。
