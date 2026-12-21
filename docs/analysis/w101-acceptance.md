# W101 验收物 — 清理 / 扩容 / 遗留缺陷修复 / 批 E–F

> 基线 `main da54baca`；**代码锚 `9eced44`**（5 提交：清理 → 扩容 → 遗留修复 → E+F → 判据收尾），
> 交付锚 `31a8563`（文档/证据批，Build `47884554864` + Secret `47884555162` 双 success），
> 收尾登记批 `60150f8`（纯文档，Build 0 run；Secret `47885438183` 由 W102 首笔补登记）。
> （W102 订正：原抬头写「交付 tip `b588601`（4 提交）」，漏了 `9eced44` 判据收尾与两笔文档批，
> 与外审「四个口径」对账后统一为上述三锚。）
> 本件只登记**已行使**的判据；未行使的一律 ⛔ 并写原因。
> 数字来源：`evidence/raw/w101/` 五件 + CI 公开 API 四字段。
> 判定四态 ✅ / ⚠️ / ⛔ / ⛔vacuous；**未触发 ≠ 通过**。

## 一、逐项判定

| # | 项 | 判定 | 证据 / 说明 |
|---|---|---|---|
| 1 | 清理：20 个零引用声明删除 | ✅ 判据 | 全仓 grep 逐符号复核（含测试）；G10 42500→42423（`9c5b87d`） |
| 2 | 扩容：单点改、单独成提交、判据面不动 | ✅ | `d8702ea` 只改 `TOTAL_LINE_CAP` + 两处文档；G10 双上限 / G11 例外表 / w55 基线原样 |
| 3 | 扩容额度按实测差额 | ✅ | 先压缩 73 行再修订 43300→43500；见裁决件 §五 |
| 4 | D1 身份切换 TOCTOU | ✅ 结构 + 真机 | `rotate` 先落盘再切内存态；真机新对话后 `conversation.json` 双 id 换新且文件存在（§g5-2b） |
| 5 | D2 默认模式（新对话路径） | ✅ 真机 | 参数页选「计划」→ 新对话 → run 弹出 `plan_set` 审批卡（工具面已收窄到 PLAN） |
| 6 | D2 默认模式（冷启首会话） | ✅ 真机 | force-stop 后不点新对话直发 ⇒ 同样弹 `plan_set` 卡 ⇒ init 回写 state 生效 |
| 7 | D2 写盘 | ✅ 真机取证 | DataStore 解码 `agent_mode` = `PLAN` |
| 8 | P1-1 沙箱页根 = 当前会话 | ✅ 真机 | 标记文件落在 `sandboxes/<sid>/workspace/` ⇒ 页面「树状 · 共 1 项」显示它（旧实现读全局根应为空） |
| 9 | P1-1 分享可用 | ✅ 真机 | 点「分享」打开系统面板，无失败 Toast ⇒ FileProvider 接受新子树 |
| 10 | D3 `w55` 认领两处账行 | ✅ 判据 | 两处改字面量；`EXPECTED_CLAIMS 20→22`；w55 rc=0（22 认领） |
| 11 | D7 逐出后 MCP 重放 | ⛔vacuous（真机） / ✅ 结构 | 建表清标 + run 前重放；用户明示不测 MCP ⇒ 无真机行使 |
| 12 | A4 RunnerCache 分槽 | ✅ 判据 / ⚠️ 真机 | 2 条单测（跨沙箱不共用 / 有界且不逐在途）；真机未构造并发 BUSY |
| 13 | G11 同名重载洞 | ✅ 变异实测 | 追加 `ChatInputBar(extra: Int)` ⇒ VIOLATION「例外键不唯一（同名声明 2 处）」；还原 sha256 一致；selftest 新增用例 |
| 14 | G11 方法名提取（扩展函数） | ✅ | 例外键由接收者类型改为真实方法名（`runAttempt` / `gestureModifier`），cap 表同步 |
| 15 | 批 E：`plan_set` 解析与上限 | ✅ 判据 | 去列表标记 / 空行忽略 / 13 步拒绝且不落状态 / 标题截断 120 |
| 16 | 批 E：`plan_update` 五格 | ✅ 判据 | 五格全解析（大小写与连字符宽容）/ 未知值拒绝 / 越界给可执行提示 |
| 17 | 批 E：事件 → UI 全链路 | ✅ 真机 | 计划块「计划 · 已完成 1/8」+ 六行 + 「另有 2 条未显示」；a11y 标签「完成 / 待办」 |
| 18 | 批 E：PLAN 工具面 | ✅ 真机 | PLAN 模式只出现只读工具（`skill_load` 无卡）+ `plan_set`（弹卡）；`plan_update` 不弹 |
| 19 | 批 E：提示词切回工具形态 | ✅ 结构 | `MODE_PLAN` 要求 `plan_set`；W100 的降级注记撤回 |
| 20 | 批 F：`skill_create` 校验与落盘 | ✅ 判据 | 往返解析 / 非法名不落盘 / 描述与正文上限 / 不覆盖同名（4 条） |
| 21 | 批 F：UI 新建 → 列表 → 冷启 | ✅ 真机 | `w101-probe` 创建后立即进列表；`SKILL.md` 76 B 且 frontmatter 正确；冷启仍在 |
| 22 | 批 F：`skill_create` 走审批 | ✅ 结构 | `requiresConfirmation=true` + WRITE；免审开关不覆盖（`WORKSPACE_FULL_ALLOW` 只含四件工作区工具）；模型侧调用真机未行使 ⚠️ |
| 23 | 新模块六处必改面 | ✅ | G9：include=21 == 数组=21 == 目录=21 == MAIN_PATHS=21 == 禁边=21；CJK=20（app 豁免） |
| 24 | `arch-guard` 全绿 | ✅ | **PASS ok=27 vacuous=1 violation=0 fault=0**；全仓 **43417/43500** |
| 25 | Kotlin `@Test` 对账 | ✅ | **1072** = `build.yml EXPECTED_TESTS` |
| 26 | `fulltest` | ✅ | **1072 / 0 / 0 / 0**（19 模块 + 2 登记豁免） |
| 27 | 本地编译 | ✅ | `:app:assembleDebug` BUILD SUCCESSFUL |
| 28 | 真机运行账本 | ✅ | `run-journal.jsonl` 374 行；末尾两条 `run_settled` 均 `cancelled=false`（tools=4 / tools=1） |
| 29 | CI 四字段（含上一 tip 补登记） | ✅ | `da54baca` 双 success（补登记）、`b588601` 1 红 1 绿（红因归因）、`31a8563` 双 success（同波补登记）；表见 dispatch §五 |

## 二、未行使（如实）

| 项 | 状态 | 原因 |
|---|---|---|
| MCP 端到端（含 D7 重放） | ⛔vacuous | 用户明示「MCP 暂不测试」 |
| RunnerCache 并发 BUSY | ⚠️ 部分 | 真机两次 run 先后完成，未构造「旧 run 未结束 + 新会话首条」 |
| PLAN → AGENT 继续执行 | ⛔vacuous | 范围外；真实任务须切模式后再跑一轮 |
| 计划 `blocked` / `skipped` | ⛔vacuous（真机） | 真机只出现 待办 / 完成；另**三**格仅单测（W102 订正：原写「另两格」，见 `g5` 同句） |
| `skill_create` 经模型调用 | ⚠️ 部分 | 真机走 UI 表单；模型侧工具路径仅单测 |
| `branch()` UI / `toolsGraph` 严格 per-session | ⛔ 未做 | 本波范围外 |

## 三、结论

**可交付外审**：清理与扩容顺序有机器证据（42423 → 扩容 → 43417）；七项遗留缺陷全部落地，
其中 4 项（D1 / D2 两路径 / P1-1 两半 / E 全链路 / F 全链路）有真机行使；两批功能的新增判据
14 条单测全绿。**不宣称**：MCP 可用、并发 BUSY 已解、`branch()` 已接。
