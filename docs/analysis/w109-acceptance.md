# W109 验收物 — 判据加固收口波（G9 第 10 面 caps 审阅基线锚 + 第三载体落地 + 外审 P2/P3 收口）

> 基线 `3532d06`（W108 tip）。**0 生产 Kotlin 行 + 0 新拆分 + 1 条判据脚本主改 + 1 个新基线生成脚本 + 1 个新审阅锚文件 + 1 条 selftest 主改（+2 独立树正控）+ 11 件证据 + 5 份 docs**（含本验收物 / 派单卡 / 交接 / 台账段 / 功能性问题清单）。全仓 **43463/43500 一字不动**（余 37 不结转）。
> 判定四态 `✅/⚠️/⛔/⛔vacuous`；未触发 ≠ 通过。

## 一、用户输入 → 执行对账

| # | 要求 | 结果 |
|---|---|---|
| 1 | 读记忆 + 上波 handoff + 五份审查件 | ✅ 全读；五份报告逐条回源码/实跑核实，方案席未派（判据/docs 域属主理人机构记忆；用户「不仓促」+ 429 风险规避，如实登记） |
| 2 | 「不要仓促，仔细一步步处理」 | ✅ 串行：判据设计 → 变异矩阵 5 态 → G9 定向 selftest → fulltest 独占 → selftest 全套独占 → 编译 → 真机 → 推仓；每步实证后才进下一步 |
| 3 | 修复遗留（五份报告的 W109 路线） | ✅ 第三锚补「双载体同改全绿」；契约㉒ 补登 W108 tip；方向落纸 + 功能性问题清单；P2/P3 收口 |
| 4 | MCP 暂不测试 | ✅ ⛔vacuous（按指令） |
| 5 | 本地编译 → adb 真机 → 推仓库 + CI | ✅ 见 §四 / §五 |
| 6 | 回灌脱敏 deviceLogTail / 不回灌整段 logcat / 不回灌凭据账号 | ✅ 见 §四 g5；3 行过 pre_send_gate.sh PASS |
| 7 | 收尾契约 + 外审制品清单 | ✅ 四处数字相等（§八）；清单落工作区根（不入库） |

## 二、常驻八件表 + 四栏制

### 2.1 常驻八件表（权威面 = 派单卡 §〇 = 本验收物 = 交接 §五 = 台账 W109 段）

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数 43500 冻结 | 用户明示不解冻 | 43463/43500 与 W108 逐字相同；余 37 不结转 |
| 2 | tip run 递归死结闭环方式 | 呈用户字面、不代裁 | 三选项仍待；本波按分支①补 W108 tip 双 run |
| 3 | 销账三件套 | 呈用户字面、不代裁 | 维持挂账，本波不开 |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push |
| 5 | 分支隔离新语义 | 呈用户给值 | 规则值已落纸，不冒充已实现 |
| 6 | g6 head↔树绑定截止波 | 呈用户给波号 | 本波纸 52/52 自洽；绑定仍无截止波 |
| 7 | 方向2 剩余口径 | 呈用户排期输入、不代裁 | cap 微调防复发判据本波加固；425 行用途仍未定，挂账不销 |
| 8 | UI 大改放行门禁（本波新增） | 用户已给方向字面 | 落纸常驻第八件；门槛 = `docs/analysis/w109-functional-backlog.md` A–E 全类核销；四态 ⛔ 顺延 |

### 2.2 四栏制边界

- ⓐ 永久边界：1M 满窗真压 / MCP vacuous / 内核级 400 真机面 / 43500 不解冻 —— 维持。
- ⓑ 已结案：维持前波结案项，不翻案。
- ⓒ 条件钩子：g6 纸内三件自洽（本波 52/52 完整纸 + `--selftest-paper` 自洽 OK）+ head↔树绑定仍无截止波；cap 第三锚本波落地（由 ⓒ 手工可选建议升为机器判据的 G9 第 10 面，零新增 G 编号）。
- ⓓ 待字面：常驻八件表 #2/#3/#4/#5/#6/#7/#8 七件呈用户字面/排期，不代裁；**不把「腾行已兑现」写成「缺口可销」**，六面 0/4 不销账。

## 三、代码与判据落点（逐条可 grep）

| 面 | 文件 | 改动 |
|---|---|---|
| 守卫链 | `scripts/arch-guard.sh` | G9 第 10 面 caps 审阅基线锚；预算表解析收窄 §二；注释删不存在的探针引用/写入格式契约；OK 串 `预算表对值=N` → `预算表行/值对账/caps锚` 分列 |
| 守卫自测 | `scripts/arch-guard-selftest.sh` | +2 独立树正控（D3 双载体 / 缺锚 FAULT），CASES 46→48，全套 50→52 |
| 新脚本 | `scripts/gen-caps-baseline.sh` | 22 条 cap → LC_ALL=C sort → sha256 审阅锚生成器（可复现，重生成逐字节一致） |
| 新锚 | `scripts/caps-baseline.sha256` | `caps_sha256=<64hex>` 审阅基线；三载体同改之一 |
| 契约㉒ | `docs/w105-dispatch.md` | §五 追加 W108 tip 双 run 两行 + 【W109 补登】注（W106/W107/W108 注保留） |
| 订正 | `docs/analysis/w107-acceptance.md:12` / 台账 W103 段 | 424 分源集第四处 / head 口径第四处，均带【W109 订正】 |
| 表化 | `docs/06-deferred-ledger.md` W108 段 | 七件表 prose → 表（原 prose 保留为历史形态） |
| 方向 | `docs/analysis/w109-functional-backlog.md` | 功能性问题清单（A 治理/B 功能/C 判据/D MiniMax/E 硬行位）+ 放行门禁 |

**零新增 G 编号 / 模块 / CI job / 挂账号 / 生产 Kotlin 行**；TOTAL_LINE_CAP 43500、22 条 cap 值、ChatViewModel 500/500 一字不动。

## 四、判据（机器输出，`evidence/raw/w109/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；22 模块；G9 `预算表行=22 值对账=22 caps锚=294e1578`；43463/43500 | `g1_archguard_w109.txt` |
| G9 定向 selftest | 5/5 PASS（ghost include / LINE_CAPS 缺行 / 预算表单边抬高 / **双载体同改基线不动** / **缺锚 FAULT**） | `g8_mutation_w109.txt` |
| 变异矩阵 | 5 态：D3⇒VIOLATION / 缺锚⇒FAULT / 单边 LINE_CAPS⇒VIOLATION / 单边预算表⇒VIOLATION / 合法三载体同改⇒PASS；还原 sha 一致 | `g8_mutation_w109.txt` |
| 第三锚可复现 | `gen-caps-baseline.sh` 重生成与现基线逐字节一致 | `g1_capsanchor_w109.txt` |
| fulltest | 1076/0/0/0（20 模块 + 2 豁免；独占，118 个 TEST-*.xml） | `g3_fulltest_w109.txt` |
| 本地编译 | BUILD SUCCESSFUL（1m24s）；APK 68914134 字节（与 W108 同字节） | `g4_build_w109.txt` |
| 真机 | 冷启发送正控；journal 414→416（本波 1 对 0 孤儿，`inputChars=18 tools=0 cancelled=false`）；deviceLogTail 3 行过脱敏门、整段 logcat 未回灌、不截图 | `g5_device_w109.txt` |
| selftest 全套 | 52/52 PASS（48 CASES + 4 独立控制；1549s；独占不与 fulltest 并发）；`--selftest-paper` total=52 pass=52 自洽 OK | `g6_selftest_w109.txt` |
| w55 | 22/14/11 rc=0 | `g2_w55_w109.txt` |
| 隐私门禁 | 三路 0 rc=0（scanned=1804） | `g7_secretgate_w109.txt` |
| verify-manifests | 51 manifests / 664 rows / 663 ok / 0 bad / selfref=1 / rc=0（+1/+11 与 W108 50/653 对账） | `verify_manifests_w109_final.txt` |
| check-anchors | scanned=59 checked=45 ok=45 mismatches=0 empty=14（不变） | 本纸登记（原脚本输出，未单独入链） |
| verify-all | all rows=34 ok=34 bad=0 rc=0（不变） | 本纸登记 |
| CI 四字段 | W108 tip 双 run 补登；差集正控 rc=0 / 负控 rc=1（仓外副本，假 id 不入纸） | `g0_ci_runs_w109.txt` |

并发纪律：selftest 与 fulltest 串行独占；证据件均在提交前基线生成（`head = 3532d06…`、`dirty = yes`）。

## 五、CI 四字段（权威登记面 = `docs/w105-dispatch.md` §五）

| run id | 类型 | head | 说明 |
|---|---|---|---|
| `48262275497` | Build | `3532d06` | W108 tip（W109 首笔补登；分支① 含 evidence ⇒ 双行；五 job 全 success） |
| `48262275288` | Secret scan | `3532d06` | W108 tip（同上） |
| 本波 tip | Build + Secret | 本波提交 | 由 W110 首笔按契约㉒ 补登记；本波不硬写本波 tip |

## 六、未完成（如实，不写「维持现状」）

- 六面生产代码批1–4：⛔ 未开工（本令只指遗留修补；清单 B1 目标波号【建议 w110 起】呈用户具名）。
- UI 大改：⛔ 延迟 + 本波首次落纸为常驻第八件；门槛 = 功能性问题清单 A–E 全类核销，具名波号待用户字面。
- MCP 端到端：⛔vacuous（明示不测）；`branch()` 生产入口与分支 UI：⛔ 另挂。
- `skill_create` 模型侧 / `toolsGraph` 严格 per-session / RunnerCache 并发 BUSY：⛔ 未做。
- 冷启首帧窗口 / 等待窗口内 stop / 门闩 stop 静默吞消息：⚠️ 未行使（毫秒窗口 adb 不可构造）。
- `ChatViewModel.kt` 单文件行位：⛔ 仍 500/500。
- g6 head↔树绑定：⚠️ 无截止波（本波纸 52/52 自洽 + `--selftest-paper` 通过）。
- 方案席 spawn：本波未派（判据/docs 域属主理人机构记忆；用户「不仓促」+ 429 风险规避；如实登记，不伪装三席复核）。

## 七、边界与守恒

- 0 功能增量；生产 Kotlin 零行；`TOTAL_LINE_CAP 43500` 不解冻、全仓 43463 零净增。
- 模块 22；`@Test` 1076；零新增 G 编号 / CI job / 模块 / 挂账号；段 83 → 84；状态列零动（216/53/153/10）。
- MANIFEST_w105/w106/w107/w108 锁件一字未动；W108 已入链证据件不回改（订正走 `g0_errata_index_w109.txt`）。
- 契约㉒：本波 tip run 由 W110 首笔补登记；本波不硬写本波 tip。
- 隐私：不截图；deviceLogTail 3 行过脱敏门、整段 logcat 未回灌；端点标识 / 设备型号 / serial / 凭据 / 本机路径不复述。
- handoff 正文零复合挂账编号（G20）。

## 八、四处数字相等（收尾契约）

| 数字 | 派单卡 | 验收物（本件） | 交接 | 台账段 |
|---|---|---|---|---|
| 全仓 43463/43500 | §六 | §七 | §六 | 段正文 |
| 模块 22 | §六 | §七 | §六 | 段正文 |
| `@Test` / fulltest 1076 | §四 | §四 | §四 | 段正文 |
| selftest 52/52 | §四 | §四 | §四 | 段正文 |
| arch-guard 27/1/0/0 | §四 | §四 | §四 | 段正文 |
| verify 51/664/663 | §四 | §四 | §四 | 段正文 |
