# W110 验收物 — 六面生产代码批1–4（功能波）

> 交付口径：本件 + `docs/w110-dispatch.md` + `docs/handoff-20261209-wave110.md` + 台账 W110 段 = **四处数字相等**（43491/43500、1091、52/52、PASS ok=27 vacuous=1 violation=0 fault=0、journal 416→424、APK 70110468）。

## 一、交付摘要

| # | 项 | 状态 | 数字 |
|---|---|---|---|
| 1 | 批0 腾行收编（行位前置） | ✅ | 43463 → 43491（终态）；非注释行零改动（ChatScreen 一处等价抽取守 G11） |
| 2 | 批1 真值源持久化 | ✅ 代码 + JVM + 真机 | `plan.json` 8 条落盘 / 重启恢复 |
| 3 | 批2 注入 + 宿主核验 | ✅ 代码 + JVM + 真机 | 段门控 JVM 判据；`plan_mirror=drift ui=0 tool=8` 正控 1 次 / 负控 0 增 |
| 4 | 批3 可展开 + 关键路径 | ✅ 代码 + JVM + 真机 | 6↔8 行展开收起；`current` 节点数 1 |
| 5 | 批4 分支拓扑 | ✅ 代码 + JVM(复用) + 真机 | conversationId 换新 / sandboxId 沿用 / 计划共享 |
| 6 | 方案席 P1×3 + 审查席 P1×1 / P2×2 | ✅ 全部修复 | 见 §四 |
| 7 | MCP | ⛔vacuous | 用户明示不测 |

## 二、边界四栏（ⓐ/ⓑ/ⓒ/ⓓ）

| 栏 | 内容 | 本波状态 |
|---|---|---|
| ⓐ 永久边界 | 1M 满窗真压 / MCP vacuous / 43500 不解冻 | 维持 |
| ⓑ 已结案 | W102–W109 判据基建（G9 十面 = 五方一致 + 三载体防篡改） | 维持 |
| ⓒ 条件钩子 | g6 纸内三件自洽（52/52 完整纸 + `--selftest-paper` 自洽 OK）+ head↔树绑定仍无截止波；cap 第三锚落地 | 维持（【W111 订正】本栏 W110 组稿时被误换成「G24·G20 触发式 / `sensor_scan` 统一」模板残留 —— G24 仓内不存在、`sensor_scan` 全树无此物；恢复 W109 同型口径。g6 纸格式回退已订正：`--selftest-paper` total=52 pass=52 自洽 OK） |
| ⓓ 待字面 | A5 分支隔离新语义 / CPM 真关键路径 / 会话列表 UI / 冷启窗口 / g6 绑定 / tip 死结 / 销账三件套 / 隐私重写 | 不代裁；本波按现状语义落地并登记 |

## 二.1 常驻八件表（权威面 = 派单卡 §〇 = 交接 §五 = 台账 W110 段）

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数 43500 冻结 | 用户明示不解冻 | 批0 收编后 43491/43500；余 9 不结转 |
| 2 | tip run 递归死结 | 呈字面、不代裁 | 按分支①补 W109 tip 双 run |
| 3 | 销账三件套 | 呈字面、不代裁 | 维持挂账 |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push |
| 5 | 分支隔离新语义 | 呈字面给值 | 批4 按现状语义落地；隔离不发明 |
| 6 | g6 head↔树绑定截止波 | 呈字面给波号 | 纸 52/52 自洽；绑定无截止波 |
| 7 | 方向2 剩余口径 | 呈排期输入、不代裁 | 行位由批0 解决；425 行用途未定 |
| 8 | UI 大改放行门禁 | 方向已给 | B1–B4 落地、E1 前置解除；**A–E 全类核销未齐 ⇒ UI 大改仍不得放行** |

## 三、判据（机器输出）

| 闸 | 实测 | 件 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；G9 十面一致；G10 **43491/43500**；G11 OK（例外 7 条） | `g1_archguard_w110.txt` |
| fulltest | tests=**1091** failures=0 errors=0 skipped=0（20 模块 + 2 豁免） | `g3_fulltest_w110.txt` |
| selftest | **52/52 PASS**（1557s，60 s 级独立树正控含 G9 caps 锚两条） | `g6_selftest_w110.txt` |
| 编译 | BUILD SUCCESSFUL；APK **70110468** 字节 | `g4_build_w110.txt` |
| w55 | 23 认领 / 14 样本 / 11 哨兵 rc=0 | `g2_w55_w110.txt` |
| w46 | 三路 0 / scanned=1830 / rc=0（【W111 订正】四处曾写 1816，按 g7 实纸统一为 1830） | `g7_secretgate_w110.txt` |
| 真机 | journal **416→424**；四批逐面正控；`plan_mirror` 正控 1 / 负控 0 | `g5_device_w110.txt` |
| verify-manifests | **52/673/672 rc=0**（绿纸 late arrival，不入锁） | `verify_manifests_w110_final.txt` |
| 契约㉒ | W110 两批三 run（主批 `d805b51` 双 run + 收尾批 `100c3ec9` Secret 单行）由 W111 首笔补入 `w105-dispatch.md` §五 权威登记面；g0 纸正控 rc=0 / 负控 rc=1（仓外副本） | `g0_ci_runs_w110.txt` |

## 四、审查席与方案席问题收口（逐条）

| # | 来源 | 问题 | 处置 | 四态 |
|---|---|---|---|---|
| 1 | 方案席 P1 | 行位 43502 超限 | 批0 收编至 43491 | ✅ |
| 2 | 方案席 P1 | 注入源取 UI 镜像（重启/分支后失效） | 改工具侧真值 + 对账 + 落账 | ✅ |
| 3 | 方案席 P1 | holder `loaded` 先置位后读盘 | synchronized 双检 + 先填 steps | ✅ |
| 4 | 方案席 P2 | 注入段缺 `plan_set` 门控（ASK 指向不存在工具） | 门控 + JVM 判据 | ✅ |
| 5 | 方案席 P2 | `remember(plan)` 每次 update 复位 | `remember(plan.size)` | ✅ |
| 6 | 方案席 P2 | 关键路径纯视觉（vacuous） | `isCurrentPlanStep` + ` current` 后缀 + JVM 判据 | ✅ |
| 7 | 方案席 P2 | 分支清镜像但共享沙箱 ⇒ 计划「消失」 | 分支落盘后 `syncPlanMirror` | ✅ |
| 8 | 方案席 P3 | `▶` 宽字形破坏符号列 | 回退 `>`，强调走 fontWeight | ✅ |
| 9 | 审查席 P1 | `syncPlanMirror` 恢复后缺代次门 ⇒ 跨会话串台且不自愈 | `isActive` 谓词 + runOnce 复检 | ✅ |
| 10 | 审查席 P2 | 门控无 JVM 判据 | `planSectionOmittedWhenPlanToolsNotOffered` | ✅ |
| 11 | 审查席 P2 | tmp 固定名 + 无跨实例锁 ⇒ 半写被 rename | 唯一 tmp 名（nanoTime） | ✅ |
| 12 | 审查席 P3×13 | 死分支 / KDoc 与代码相反 / 段容量 7→8 / import 序 / 缩进 / 归因注释 8 vs 15 / w55 注释 1 vs 2 处 / 批0 口径 / 两处判据指涉 / persist 失败无判据 / 注释措辞 | 除 `persist` 失败判据（⚠️ 登记）外全部修复；口径与指针漂移入勘误索引 | ✅ / ⚠️ |

## 五、真机行使（Android 13；有线 adb）

| # | 项 | 判定 | 观测 |
|---|---|---|---|
| 13 | 批1 落盘 | ✅ | `plan.json` 8 条（PENDING） |
| 14 | 批1 重启恢复 + 批2 核验 | ✅ | 重启后首 run `plan_mirror=drift ui=0 tool=8`；计划块恢复 |
| 15 | 批2 负控 | ✅ | 紧随再发一条，`plan_mirror` 计数不增 |
| 16 | 批3 可展开 | ✅ | 「展开另有 2 条」→ 8 行 +「收起」 |
| 17 | 批3 关键路径 | ✅ | `content-desc` 含 ` current` 的节点 == 1 |
| 18 | 批4 分支 | ✅ | conversationId 换新 / sandboxId 沿用 / 模板沿用 / 计划块保留 |
| 19 | 审批闸门 | ✅ | `plan_set` 授权卡「允许一次」→ tools=1 结算 |

## 六、未行使 / 边界（不得写成通过）

- MCP 端到端 ⛔vacuous（用户明示不测）。
- `skill_create` 模型侧 / `toolsGraph` per-session / RunnerCache BUSY ⛔。
- 冷启首帧窗口 / 等待窗口内 stop ⚠️（毫秒窗口 adb 不可构造）。
- A5 分支隔离新语义 / CPM 真关键路径 / 会话列表 UI ⛔ 待用户字面。
- `PlanFileStore.persist` 失败路径无**注入判据**（契约有文档，测试未覆盖 IO 失败）⚠️。
- 分支单向门（无会话列表，回不到父对话）⚠️ 能力边界。
- `PlanStateHolder` 并发窗：JVM 无多线程判据，靠 `synchronized` 形态 + 真机重启正控 ⚠️。
- 批0 删掉两处判据性指涉（W11-03 引用 / G23+selftest 提醒）：机器判据仍绿，代码侧线索消失，勘误索引登记 ⚠️。

## 七、守恒

- 0 新增 G 编号 / CI job / Gradle 模块 / 挂账号；模块 22；`@Test` 1091；台账 216/53/153/10 零动；段 85。
- `LINE_CAPS` 22 条与 `caps-baseline.sha256` 一字未动（caps 锚 294e1578 不变）；`TOTAL_LINE_CAP 43500` 不变。
- MANIFEST_w105–w108 锁件未动；W109 证据件未回改。
