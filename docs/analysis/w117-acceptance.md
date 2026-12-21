# W117 验收物 — 判据精度与对账覆盖收口波（八份 W116 回执聚合 + ⑪ 全 40 位 + strict 化 + 冷启修复）

> 交付口径：本件 + `docs/w117-dispatch.md` + `docs/handoff-20261211-wave117.md` + `evidence/raw/w117/index.md` = **四处数字相等**，且自 W116 起由 `scripts/number-reconcile.py` 逐格机器比对（本波起含台账 W117 段专属句式 + verify 第 6 键；CI `unit-tests` job 末位执行，`--wave "$CURRENT_WAVE"` 显式波号 + 覆盖锚）。数字：arch-guard PASS ok=27 vacuous=1 violation=0 fault=0、行位 **43654/46000（余 2346）**、fulltest **1114/0/0/0** = EXPECTED_TESTS '1114'、selftest **52/52 PASS**、verify rows=747、scanned=1946、本波功能占比 13/40 = 32.5%、累计 **48/159 = 30.2%** ⚠️、journal 见 g5。

## 一、交付摘要

| # | 项 | 状态 | 说明 |
|---|---|---|---|
| 1 | ⑪ 外部锚 40 位化（E-117-01，S1，4 源） | ✅ | w105 §五 head 列全量回填 40 位 hex（37 行 + 本波 2 行）；`TABLE_HEX_CELL` 收紧 `^[0-9a-f]{40}$`；全串比对；⑪″ git 对象库锚（cat-file + HEAD 祖先）；「改一位必红」单测兑现（末位变异 / 7 位前缀负控 / 伪造 sha / 非祖先四负控） |
| 2 | 台账入 spec（E-117-02，S1，4 源） | ✅ | W116 段 `scanned=PENDING` → 1928；台账以 W117 段专属句式入 spec（窄 pattern `raw/w117/\`）\*\*：` 锚定，不击中历史波值） |
| 3 | 数字对账覆盖统一（E-117-03，S2，5 源） | ✅ | 派单卡 6→5 指标订正；w117 spec 增 `verify` 第 6 键（交付件首次携带 verify 数字）；`func_cum`/`selftest_pass` 完整元组（只改百分比必红，单测在位） |
| 4 | 覆盖锚 + strict-source（E-117-04，S2，2 源） | ✅ | `--expect-checks 6` / `--expect-targets 30`（CI 常量对账，漏登 target ⇒ rc=2）；源多值 FAULT（同值重复正控 + 异值负控 + `--selftest` 六形态） |
| 5 | 波号钉死（E-117-05，S2，2 源） | ✅ | `CURRENT_WAVE: '117'` + `--expect-wave`（verify-manifests）+ `--wave "$CURRENT_WAVE"`（number-reconcile 弃 latest）；忘 bump ⇒ fail-closed 红 |
| 6 | ⑩ 内容锚（E-117-06，EXT-E 唯一 P1） | ✅/ⓒ | ⑩′ 纸 `at` ≥ BASE 提交时间（git 可用即判，M10′ 旧纸改标签必红；单测 tmp git 仓两态）；**ⓒ**：CI 执行来源认证（selftest attestation）待字面——本波不宣称 ⑩ 为执行来源验证 |
| 7 | 口径订正（E-117-08，P2，4 源） | ✅ | 第四层→第五层（4 处）、8→9 条勘误、g0–g9→g0–g10、S1 分布 2/2/2、head+tree→head+commit、交付锚标题；w116 锁件 9 条勘误登记不回改 |
| 8 | ⑩⑪⑫ ⑥层判据（W116 四条全数保留） | ✅ | ⑨ CASES 独立锚（48/52）+ ⑩ 纸↔树绑定 + ⑪ 承接链 + ⑫ latest↔MANIFEST；W117 全链零 FAULT（g8） |
| 9 | G10 例外 cap + 治理面（E-117-10/13，EXT-F） | ✅ | `G10_EXCEPTION_CAPS`（LiquidBottomTabs.kt=1012，追加即红）+ selftest 独立控制（静默 OK——计数口径冻结）+ 拆分承诺入台账 ⓒ + `core-chat-history` 出处注 + reconcile 口径注释 |
| 10 | 冷启窗口修复（E-117-11，EXT-H §三） | ✅ | `ActiveSessionRegistry` 就绪门（activate 开闸 / settle 兜底 / awaitSettled）+ `AppContainer.toolRegistryWhenReady` + bootstrap finally 开闸 + 工具页 suspend provider；JVM 2 用例（awaitSettled 挂起语义 / settle 失败兜底）+ 真机回归（冷启 / rotate / 分支后 14 工具、无挂起） |
| 11 | 契约㉒ W116 收尾批双 run 首笔补登 | ✅ | `48808806958`（Build，五 job 全 success）/ `48808806931`（Secret）@ `fda365d` 补入 w105/w111 §五（40hex，公开 API 实取 15:01:38Z）；本波 tip 由 W118 首笔补登记 |
| 12 | MCP | ⛔vacuous | 用户明示不测 |

## 二、边界四栏（ⓐ/ⓑ/ⓒ/ⓓ）+ 常驻八件

| 栏 | 内容 | 本波状态 |
|---|---|---|
| ⓐ 永久边界 | 1M 满窗真压 / MCP vacuous / 46000 硬顶（第 3 次也是最后一次扩容，触顶只拆不拓）/ 本仓纯 API 不含端侧推理 | 维持 |
| ⓑ 已结案 | ⑪ 全 40 位 + git 锚、⑩′ at 锚、strict-source + 覆盖锚、波号钉死、台账入 spec、verify 第 6 键、G10 例外 cap、冷启修复、口径订正、契约㉒ W116 补登 | 本波新增 |
| ⓒ 条件钩子 | **⑩ 执行来源认证**（CI selftest attestation，EXT-E 结案条件，流程变更待字面）；**LiquidBottomTabs 拆分承诺**（W2U-2 出口，cap 1012 锚定，触发/出口/复核见台账 W117 段）；`number-reconcile` 登记表自签余量（M11 残余：离线副本树退回登记表对账）；D3 消费者 / D4 终点对账（骨架已落另批）；B7 端点方差；B10 真机毫秒窗口；`--verify-all` 前置遮蔽 run 差集（既有结构余量） | 维持 + 登记 |
| ⓓ 待字面 | **≥70% 累计核算周期/截止波/未达标补救（累计 30.2% ⚠️，连续四波）**；**两阶段推送偏离 `new.md`「单笔 push 最干净」的追认（连续三波）**；policy.yaml 格式；A5；CPM；会话列表 UI；隐私重写；锁件回改追认；tip 三选项终局；销账三件套；UI 大改具名波号 | **不代裁** |

**常驻八件**与派单卡 §〇 表逐项一致（权威面四处：派单卡 §〇 = 本件 §二 = 交接 §五 = 台账 W117 段）。

## 三、四态判定（关键项）

| 判据 | 四态 | 依据 |
|---|---|---|
| 判据 ⑪′ 全 40 位全串 | ✅ 必红 | 末位改一位 / 只共享前 7 位 ⇒ 必红（新单测）；登记表 37+2 行全 40hex |
| 判据 ⑪″ git 对象库锚 | ✅ 必红 | 伪造 sha（对象库不存在）/ 非祖先 commit ⇒ 必红（tmp git 仓单测）；副本树 NOTE 降级（离线口径如实） |
| 判据 ⑩′ at 内容锚 | ✅ 必红 | 纸 at 早于 BASE 提交时间 ⇒ 必红（tmp git 仓单测）；旧纸改标签形态覆盖 |
| 波号钉死 | ✅ fail-closed | 发现纸波号 ≠ `--expect-wave` ⇒ FAULT（正负控实跑）；number-reconcile 显式波号 |
| 数字对账 strict 化 | ✅ 非恒真 | `--selftest` 六形态全 PASS（同值重复 rc=0 / 异值 rc=2 / 比例篡改 rc=1 / 漏登 rc=2 / 覆盖锚 rc=2）；w116 锁定 spec 在新脚本下仍 5/20/0/0 rc=0 |
| 判据 ⑨⑩⑪⑫（W116 四条） | ✅ 保留 | g8 全链零 FAULT；M8/M9/M10 负控继承 |
| 冷启修复 | ✅ JVM 判别性 + 真机回归 | 门闩挂起语义 2 用例；真机冷启 / rotate / 分支后工具页 14 工具、无挂起、journal 成对；窗口本体不可靠复现（与外审同，如实） |
| 功能占比 ≥70% | ⚠️ 呈字面 | 本波 13/40 = 32.5%；累计 48/159 = 30.2% ⚠️ |
| D3 / D4 | ⛔ 不适用（骨架） | 无生产消费者 / 无 run 终点对账，另批 |
| MCP 端到端 | ⛔vacuous | 用户明示不测 |

## 四、数字摘要（单源，来自证据件）

| 闸 | 值 | 证据件 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；22 模块；G9 十面一致 caps锚=294e1578；**43654/46000（余 2346）** | `g1_archguard_w117.txt` |
| fulltest | tests=1114 failures=0 errors=0 skipped=0 | `g3_fulltest_w117.txt` |
| selftest | 52/52 PASS（独占；CASES 48 + 控制 4，g10-exc 静默 OK） | `g6_selftest_w117.txt` |
| 编译 | BUILD SUCCESSFUL；APK 70111220 B；sha256 `54d33e22b4f1f8abbbb1508320e82416fab1ad8136db4454188b9fba2911353b` | `g4_build_w117.txt` |
| w55 / w46 | rc=0 / 三路 0（scanned=1946） | `g2` / `g7` |
| 真机 | 冷启 / rotate / 分支后工具页 14 工具；run journal 成对；tmp 0；装机 sha256 比对一致；deviceLogTail 2 行脱敏 | `g5_device_w117.txt` |
| selftest-paper | W117 纸零 FAULT（⑥层判据在链） | `g8_selftest_paper_w117.txt` |
| 数字对账 | 6 指标 0 mismatch；`--selftest` 六形态全 PASS | `g10_number_reconcile_w117.txt` |
| 功能占比 | 本波 13/40 = 32.5%；累计 **48/159 = 30.2%** ⚠️ | `g9_funcshare_w117.txt` |
| verify | verify rows=747（rc=0） | `verify_manifests_w117_final.txt` |
| 契约㉒ | W116 收尾批 2 行（40hex）+ W117 主批 2 行（收尾批同波补录）；正控 rc=0 / 负控 rc=1 | `g0_ci_runs_w117.txt` |

## 五、守恒与边界

- 22 模块；零新增 G 编号 / CI job / Gradle 模块 / 挂账号；台账状态列零动（216/53/153/10）；段 91 → 92；零销账。
- `LINE_CAPS` 22 条与 caps 锚 `294e1578` 一字未动；`TOTAL_LINE_CAP=46000` 未动；本波 src/main 净增 40 ⇒ 全仓 43654（余 2346）。
- `MANIFEST_w105–w116` 锁件逐字节未改（`git diff` 核验）；本波证据只入 `evidence/raw/w117/`。
- 隐私：不截图；deviceLogTail 过脱敏门；整段 logcat 未回灌；端点 / 型号 / serial / 凭据 / 本机路径不复述。