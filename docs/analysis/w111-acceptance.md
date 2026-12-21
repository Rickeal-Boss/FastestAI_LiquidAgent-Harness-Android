# W111 验收物 — W110 外审修补波（判据链修复 + 六面语义补全）

> 交付口径：本件 + `docs/w111-dispatch.md` + `docs/handoff-20261210-wave111.md` + 台账 W111 段 = **四处数字相等**（43495/43500、1093、52/52、PASS ok=27 vacuous=1 violation=0 fault=0、journal 426→436、APK 70111056）。

## 一、交付摘要

| # | 项 | 状态 | 数字 |
|---|---|---|---|
| 1 | 判据链修补（外审 P1/P2） | ✅ | g6 `--selftest-paper` 自洽 OK；g0 正控 rc=0/负控 rc=1；契约㉒ 三 run 补齐 + 四处统一；台账八件表；ⓒ 栏恢复 |
| 2 | 关键路径唯一性（写点保证） | ✅ 代码 + JVM + 真机 | two 降回 PENDING；` current` 节点恰 1 |
| 3 | 注入面端到端正控 | ⚠️ 非排他（【W114 订正】原 ✅） | 模型按标题 six 定位 index=6（six=DONE，偶然率 1/8）；模型可能从 plan_set 工具结果（历史通道）推导，正控未隔离历史通道（W113 四处统一口径） |
| 4 | persist 失败路径判据 | ✅ JVM | 目录占用 ⇒ 静默不抛 |
| 5 | 分支代次门（isCurrent） | ✅ 代码 + 真机 | 分支回归 ×3；首版 isActive 回归真机抓出并修复 |
| 6 | MCP | ⛔vacuous | 用户明示不测 |

## 二、边界四栏（ⓐ/ⓑ/ⓒ/ⓓ）

| 栏 | 内容 | 本波状态 |
|---|---|---|
| ⓐ 永久边界 | 1M 满窗真压 / MCP vacuous / 43500 不解冻 | 维持 |
| ⓑ 已结案 | W102–W109 判据基建（G9 十面 = 五方一致 + 三载体防篡改）；W110 六面批1–4 功能落地 | 维持 |
| ⓒ 条件钩子 | g6 纸内三件自洽（52/52 完整纸 + `--selftest-paper` 自洽 OK）+ head↔树绑定仍无截止波；cap 第三锚落地（自签名余量登记勘误索引 §五.2） | 维持（W110 ⓒ 栏误换的 G24/`sensor_scan` 模板残留已删，恢复 W109 同型口径） |
| ⓓ 待字面 | A5 分支隔离新语义 / CPM 真关键路径 / 会话列表 UI / 冷启窗口 / g6 绑定 / tip 死结 / 销账三件套 / 隐私重写 | 不代裁 |

## 二.1 常驻八件表（权威面 = 派单卡 §〇 = 交接 §五 = 台账 W111 段）

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数 43500 冻结 | 用户明示不解冻 | **43495/43500**（+9 行为 −5 收编）；余 5 不结转 |
| 2 | tip run 递归死结 | 呈字面、不代裁 | 三选项仍待；本波按「主批分支① + 收尾批分支②」补 W110 三 run |
| 3 | 销账三件套 | 呈字面、不代裁 | 维持挂账 |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push |
| 5 | 分支隔离新语义 | 呈字面给值 | 维持现状语义；isCurrent 门不改隔离语义 |
| 6 | g6 head↔树绑定截止波 | 呈字面给波号 | 纸 52/52 自洽；绑定无截止波 |
| 7 | 方向2 剩余口径 | 呈排期输入、不代裁 | 425 行用途未定；第三锚自签名登记为已知余量 |
| 8 | UI 大改放行门禁 | 方向已给 | A–E 全类核销未齐 ⇒ **UI 大改仍不得放行** |

## 三、判据（机器输出）

| 闸 | 实测 | 件 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；G9 十面一致；G10 **43495/43500**；G11 OK（例外 7 条） | `g1_archguard_w111.txt` |
| fulltest | tests=**1093** failures=0 errors=0 skipped=0（20 模块 + 2 豁免） | `g3_fulltest_w111.txt` |
| selftest | **52/52 PASS**（1617s，`--selftest-paper` 自洽 OK） | `g6_selftest_w111.txt` |
| 编译 | BUILD SUCCESSFUL；APK **70111056** 字节 | `g4_build_w111.txt` |
| w55 | 23 认领 / 14 样本 / 11 哨兵 rc=0 | `g2_w55_w111.txt` |
| w46 | 三路 0 / scanned=1843（W112 订正，g7 实纸值）/ rc=0 | `g7_secretgate_w111.txt` |
| 真机 | journal **426→436**（5 对 0 孤儿）；注入正控 + 唯一性 + 分支回归 | `g5_device_w111.txt` |
| verify-manifests | **53/681 rc=0** | `verify_manifests_w111_final.txt` |
| 契约㉒ | W110 三 run + W109 双 run 补入权威面；正控 rc=0 / 负控 rc=1；本波主批 tip 双 run 双 success + 收尾批 Build failure（结构性红因，见 §六）+ Secret success，四 run 同波补登记（契约㉒ 第三分支）；【W113 注】本波修复批 `4934a46` 双 run + 收尾补记真 tip `3891502` Secret `48489883403` 的补登记见 `docs/w105-dispatch.md` §五【W112 补登 + 用户裁决】 | `g0_ci_runs_w111.txt` |

## 四、外审问题收口（逐条）

| # | 来源 | 问题 | 处置 | 四态 |
|---|---|---|---|---|
| 1 | A-P2① / C-P1① | g6 纸缺 cmd/note 抬头 ⇒ `--selftest-paper` FAULT | 补抬头三行（数字与 PASS 行不动）⇒ 自洽 OK；重生成 MANIFEST_w110 | ✅ |
| 2 | C-P1② | 验收物 ⓒ 栏被换成 G24/`sensor_scan` 模板残留 | 恢复 W109 同型口径；勘误索引登记 | ✅ |
| 3 | C-P2③ / D-P2-1 | g0 纸无 `--check-runs` 正/负控 | 补实跑输出（正控 rc=0 / 负控 rc=1 仓外副本） | ✅ |
| 4 | C-P2④ / D-P1 | 契约㉒ 漏收尾批 run `48360401385`，四处口径不一 | w105-dispatch §五 表内补三 run（主批双行 + 收尾单行）+ W109 双行；四处统一 | ✅ |
| 5 | C-P2⑤ / D-P2-2 | 台账 W110 段无八件表 | 补 `| # | 事项 | 终态 | W110 处置 |` 表（prose 保留为历史形态） | ✅ |
| 6 | C-P2⑥ | 批0「只删重复叙述」与实删 27 行判据性指涉不符 | 勘误索引 §五.1 补实删清单（按文件计数），改口径为「KDoc 收编含判据指涉合并」 | ✅ |
| 7 | C-P2⑦ | 第三锚自签名顺延未登记 | 勘误索引 §五.2 登记为已知余量（属方向2 排期输入） | ✅（登记） |
| 8 | A-P3① / D-P2-5 | E1 496 vs 实测 497；E3 旧值 425/176 | backlog 改 497/500（余 3）、426/212 | ✅ |
| 9 | A-P3② | g5 时间早于 g4 未注明 | g5 抬头补时序口径（更早一轮构建同字节产物；设备时钟实测同步）；勘误 §五.3 | ✅ |
| 10 | A-P3③ / B-建议1 | 注入面缺设备可证正控；persist 失败无判据 | 真机 six→index=6 正控 + PlanFileStoreTest 注入判据 | ⚠️（【W114 订正】正控属实但非排他，见 §三 #3；persist 判据 ✅） |
| 11 | A-P3④ / D-P3 | 「唯一 IN_PROGRESS」未约束未测；deviceLogTail 3 vs 2 行 | 写点降级 + JVM 变异判据 + 真机；台账统一 2 行 | ✅ |
| 12 | C-P3② | `planTruth ?: mirror` 回退形态与「不取镜像」字面冲突 | 注释澄清「段门控遮蔽、兜底不生效」 | ✅ |
| 13 | C-P3③ / D-P3③ | `branchConversation` 的 syncPlanMirror 无代次门 | 传 isCurrent 门；**首版 isActive 恒假误杀刷新被真机抓出，修复重验** | ✅ |
| 14 | D-P3① | build.yml:214「维持 929」历史残留 | 勘误 §五.4 登记（W74 历史注释块，不改 CI 文件） | ✅（登记） |

## 五、真机行使（Android 13；有线 adb）

| # | 项 | 判定 | 观测 |
|---|---|---|---|
| 1 | plan_set 回归 | ✅ | 审批卡「允许一次」→ plan.json 8 条 PENDING |
| 2 | 注入面端到端 | ⚠️ 非排他（【W114 订正】原 ✅） | `mark the step titled six as done` ⇒ six=DONE，其余 PENDING（index 命中依赖 system 计划段；历史通道未隔离，W113 四处统一口径） |
| 3 | 关键路径唯一性 | ✅ | index=2 后 `two current`；index=1 后 `one current` 恰 1 节点、two 回 PENDING |
| 4 | 分支回归（isCurrent） | ✅ | conversationId 换新 / sandboxId 沿用 / 计划块恢复 + `plan_mirror=drift ui=0 tool=8` 账；含进程重启后分支 |

## 六、未行使 / 边界（不得写成通过）

- **CI 收尾批 Build failure（结构性红因，非代码缺陷）**：收尾批 `a5c20e9` 含 evidence（.txt）⇒ Build 触发 ⇒ verify step 查 BASE_SHA（主批 tip `5fab0c3`）的 run 登记 ⇒ 按旧契约「本波 tip 归下一波」未登记 ⇒ rc=1 红（`48488023962`）。五 job 中仅 Unit tests（verify step）红，Arch guard / Lint / Assemble / Secret 全绿；主批 `5fab0c3` Build 五 job 全 success。处置：主批 + 收尾批四 run 同波补登记（事实补录），契约㉒ 增补第三分支（收尾批含 evidence ⇒ 主批 tip run 须同波登记），W112 起执行；红 run 如实登记不删。

- MCP 端到端 ⛔vacuous（用户明示不测）。
- `skill_create` 模型侧 / `toolsGraph` per-session / RunnerCache BUSY ⛔。
- 冷启首帧窗口 / 等待窗口内 stop ⚠️（毫秒窗口 adb 不可构造）。
- A5 分支隔离新语义 / CPM 真关键路径 / 会话列表 UI ⛔ 待用户字面。
- `PlanStateHolder` 并发窗：JVM 无多线程判据，靠 `synchronized` 形态 + 真机重启/分支正控 ⚠️。
- 分支单向门（无会话列表，回不到父对话）⚠️ 能力边界。
- 注入面正控依赖模型按标题定位（偶然率 1/8）；复述通道回复正文不在 dump 树，未作判据（g5 §2 注）。

## 七、守恒

- 0 新增 G 编号 / CI job / Gradle 模块 / 挂账号；模块 22；`@Test` 1093；台账 216/53/153/10 零动；段 86。
- `LINE_CAPS` 22 条与 `caps-baseline.sha256` 一字未动（caps 锚 294e1578 不变）；`TOTAL_LINE_CAP 43500` 不变。
- MANIFEST_w105–w109 锁件未动；W110 锁件仅 g0/g5/g6 按外审明示路径订正重生成。
