# W123 验收物 — 功能波末波（排期内五问题清零 + W122 外审功能项收口）

> 与派单卡 §〇 / 交接 §五 / 台账 W123 段同数字。**BASE = `02376781b02d7ad42b9a0c45e1c0b70e0acde372`**；
> **代码树 = `88de689d9856537eef719614203849567ce84650`**（收尾批6，本波唯一绿 Build 链起点）；
> **最终证据树 = `b716ea3`**（收尾批8，attest 40hex 修正后全链绿；终批 `dafdf3d` 仅文档订正，
> 其 tip run 由 W124 首笔在 index `prev_final_evidence_tree` 承接）。
> 判据为四态：`✅ 通过` / `⚠️ 部分` / `⛔ 不适用` / `⛔ vacuous`（未被行使）。「未触发」≠「已验证通过」。

## 一、功能验收（本波主体）

| # | 项 | 用户/台账字面 | 实际 | 判定 |
|---|---|---|---|---|
| 1 | B7 `skill_create` 模型侧（三次 tools=0） | 排期内五问题之一 | 根因证伪：journal 新 `mode=` 字段首跑即定位 `mode=PLAN`（设备默认模式持久化为计划 ⇒ WRITE 工具被模式收窄出工具面，与端点无关）。切执行后正控：调用 → 审批卡 → 允许 → `w123-probe/SKILL.md` 落盘 frontmatter 正确 | ✅（根因订正 + 正控） |
| 2 | B7 残余：弱提示词自发调用 | — | 本次正控为题面直给；「不具名工具时自发调用」未单独验证 | ⚠️（如实） |
| 3 | B10 审批等待中停止（真机窗口） | 排期内五问题之一 | 窗口 = 宽窗口（非毫秒）。真机 bug：底栏停止键被审批卡「本会话允许相同调用」整宽按钮盖住（可点区重叠实测）⇒ 想停止的点按**误授权**（两次复现 tools=1）。修复 = 卡上「停止运行」；复测 `run_settled … tools=0 cancelled=true`、技能未创建 | ✅（真 bug 修复 + 复测） |
| 4 | B10 残余：底栏几何 | — | 卡片仍整宽覆盖底栏（未改版式）；可达路径由卡上显式动作提供；W125 版式重排时应复核 | ⚠️（如实登记） |
| 5 | 注入面排他性 | W111 偶然率 1/8 / W112 非排他 | 错位标题双控：正控「titled six」⇒ plan_update 命中 index 12（标题-序号错位，猜测必错）；负控「titled twenty」⇒ tools=0、零状态变更 ⇒ 行为由注入段驱动 | ✅（双控） |
| 6 | `PlanStateHolder` 并发窗 | W110 无 JVM 多线程判据 | `PlanStateHolderConcurrencyTest` 2 条：懒加载竞态（8 线程同起 + 慢 persister，全员同一非空快照）+ 写写并发（交错写 + 读侧全程良构 + 唯一 IN_PROGRESS + 尾写落盘） | ✅（JVM 承重） |
| 7 | 分支单向门 | W110 回不到父对话 | 单层回退：分支前暂存父对话（身份/气泡/压缩/模式），溢出菜单「回到父对话」恢复；真机验证父 cid / 气泡 / 计划块全恢复、回退后菜单消失（一次性）；TOCTOU 落盘成功才切 | ✅ |
| 8 | F1 条件清错 | W122 外审 P2 | `errorAfterCompressSuccess` 只清 noop/NO_ENDPOINT 两码；无关错误保留；JVM 5 条 | ✅（JVM 承重） |
| 9 | F2 `cut_after` 实取值 | W122 外审 P2 | auto/manual 两写点取 `outcome.compression?.headBubbleCount`；单位 = 气泡序号入 KDoc | ✅（JVM 承重） |
| 10 | F3 `!= OFF` true 侧表驱动 | W122 外审 P2 | 两 style × 五档全表（仅 OFF ⇒ false，含 FOLLOW_PROVIDER 默认档正控） | ✅ |
| 11 | F4/F5 KDoc + 负控 | W122 外审 P3 | thinkingMode 字段 KDoc 与 undo KDoc 订正；旧二值形态负控补齐 3/3 | ✅ |
| 12 | MCP 端到端 | 用户明示不测 | 未测（W124 排期） | ⛔ vacuous（按指令） |
| 13 | 发现 A 真机面 | W122 口径延续 | 设备端点全 `reasoningStyle=NONE` ⇒ 不可达 | ⛔ vacuous（如实） |

## 二、常驻八件表（权威面 = 派单卡 §〇 = 本表 = 交接 §五 = 台账 W123 段）

| # | 事项 | 终态 |
|---|---|---|
| 1 | 行数 46000 冻结 | **43980/46000（余 2020）**；本波 +226（功能 145 / KDoc 81）；LINE_CAPS 与 caps 锚未动 |
| 2 | tip run 递归死结 | W122 收尾批双 run 本波首笔补登（公开 API 实取）；本波 tip 由 W124 首笔补 |
| 3 | 销账三件套 | 零销账（216/53/153/10 零动） |
| 4 | 隐私历史重写 | 未动、不 force-push |
| 5 | A5 分支隔离 | 未动（分支回退按现役语义，单层同沙箱） |
| 6 | g6 纸 head↔树 | ⑩ + 仓外真值源延续；CI 实取两行入 g0 纸 |
| 7 | 方向 2 占比 | 本波 145/226 = 64.2% ⚠️；累计 **223/477 = 46.8%** ⚠️ |
| 8 | UI 大改门禁 | ⛔（A–E 未核销；本波仅功能动作入口，非版式） |

## 三、闸门（机器输出）

| 闸 | 值 |
|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0（29 条，22 模块，caps 锚 294e1578） |
| fulltest | **1136/0/0/0**（= EXPECTED_TESTS '1136'） |
| selftest | **52/52 PASS**（独占） |
| 编译 / APK | BUILD SUCCESSFUL；APK **71268704** B；sha256 `72783a37…13a6af`；装机逐字节一致 |
| w55 | rc=0（22 认领 / 14 样本 / 11 哨兵） |
| w46 + 端点名 | 三路 0（scanned=2049）；unregistered=0 |
| verify-manifests | verify rows=828（rc=0） |
| number-reconcile | 8/40/0/0（spec_sha 见 numbers.json） |
| Python 单测 | **203** OK |

## 四、真机判据明细（g5 摘要）

| 项 | 关键证据 | 判定 |
|---|---|---|
| B7 根因 | `run_started … mode=PLAN`（journal 新字段首跑定位） | ✅ 根因订正 |
| B7 正控 | skill_create 调用 → 审批卡 → 允许 → `w123-probe/SKILL.md` frontmatter 正确 | ✅ |
| B10 病灶 | 卡上「本会话允许相同调用」可点区 [114,1278][966,1422] 与底栏停止键 [870,1284][1014,1428] 重叠；两次误授权（tools=1） | ✅ 定位 |
| B10 修复复测 | 卡 → 停止运行 → `tools=0 cancelled=true`、`w123-halt` 未创建、卡清除 | ✅ |
| 注入面正控 | 12 步错位计划，「titled six」⇒ index 12 DONE，余 11 步 PENDING | ✅ |
| 注入面负控 | 「titled twenty」⇒ tools=0、零状态变更、已 DONE 步保持 | ✅ |
| 分支回退 | 分支（新 cid / 同沙箱 / 计划 1/12）→ 回到父对话（父 cid / 气泡 / 计划恢复 / 菜单消失） | ✅ |
| 回归六项 | 冷启空态 / 工具页 14 / 沙箱文件页 / journal 478 行 0 孤儿 / 装机身份 / 无 FATAL | ✅ |

## 五、未行使与边界（如实）

- B7 弱提示词自发调用 ⚠️；B10 底栏几何未改版式 ⚠️；F1/F2 与 PlanStateHolder 并发真机面 ⛔vacuous
  （JVM 承重）；MCP / 发现 A 真机 ⛔vacuous；W122 治理层 P2/P3 按用户字面忽略。
- ≥70% 累计口径（周期 / 截止波 / 补救）待用户字面，不代裁。
