# W111 派单与执行记录 — W110 外审修补波（判据链修复 + 六面语义补全 + 契约㉒ 两批口径收口）

> **性质**：本波执行记录。用户字面：「读取记忆及上波 handoff 交接文档……读审查报告（W110 深度审查四份）……**不要为了KPI而出现仓促导致出问题，仔细一步步处理；六面生产代码批1–4 开工；MCP暂不测试；改完本地编译后进行本地功能 adb调试（工作空间里编译工具），真机测试没问题老规矩推仓库及 CI 构建**……收尾契约验收物老规矩……本次任务停于此，交由外部团队审查」。
>
> 判定四态 `✅/⚠️/⛔/⛔vacuous`；**未触发 ≠ 通过**。基线 `100c3ec`（W110 tip）。**43500 不解冻（A1 维持）；MCP ⛔vacuous（明示不测）。**
>
> **波性说明**：六面批1–4 已于 W110 全部落地（✅ 可收不返工，四份外审共识）；本波按四份外审报告做**修补**——判据链修复（g6/g0 纸、契约㉒ 两批口径、八件表、ⓒ 栏）+ 六面语义补全（关键路径唯一性写点、注入面设备正控、persist 失败判据、分支代次门），不是六面重开。

## 〇、用户输入 → 执行对账 + 常驻八件（权威面，四处一致：本表 = 验收物 §二.1 = 交接 §五 = 台账 W111 段）

| # | 用户要求 | 执行 | 状态 |
|---|---|---|---|
| 1 | 读记忆 + 上波 handoff + 四份审查报告 | 全读；W110 四审共识「可收不返工」+ 判据链 P1/P2 清单逐条落实验 | ✅ |
| 2 | 不仓促 / 仔细一步步 | 串行：判据链修补 → 生产代码 → 测试 → 闸门 → 真机 → 推仓；真机抓出 isCurrent 回归并修复后重验 | ✅ |
| 3 | **六面生产代码批1–4 开工** | 批1–4 W110 已落地（✅）；本波补六面语义缺口：关键路径唯一性写点 / 注入面设备正控 / persist 失败判据 / 分支代次门（见 §二） | ✅ 修补落地 |
| 4 | MCP 暂不测试 | 未测 | ⛔vacuous（按指令） |
| 5 | 本地编译 → adb 真机 → 推仓 + CI | BUILD SUCCESSFUL（APK 70111056 字节）；真机注入正控 + 关键路径唯一性 + 分支回归（journal 426→436）；推送 + CI 见 §五 | ✅ |
| 6 | 收尾契约 + 外审制品清单 | 四处数字相等；清单落工作区根 `W111_外审制品清单.md`（不入库）；停于交外审前 | ✅ |

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数 43500 冻结 | 用户明示不解冻 | **43495/43500**（43491 + 9 行为新增 − 5 KDoc 收编）；余 5 不结转 |
| 2 | tip run 递归死结 | 呈用户字面、不代裁 | 三选项仍待；本波按「主批分支① + 收尾批分支②」补 W110 两批三 run |
| 3 | 销账三件套（到点预设 / 真机构造 / 销账权） | 呈用户字面、不代裁 | 维持挂账 |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；备份在仓外 |
| 5 | 分支隔离新语义（A5：分支间计划是否隔离） | 呈用户字面、不代裁 | 维持现状语义（共享沙箱 ⇒ 共享计划）；本波分支代次门不改隔离语义 |
| 6 | g6 head↔树绑定截止波 | 呈用户字面给波号 | 无截止波；本波纸 52/52 自洽（`--selftest-paper` OK） |
| 7 | 方向2 剩余口径（cap 微调 / 425 行用途） | 呈用户排期输入、不代裁 | 425 行用途未定，挂账不销；第三锚自签名登记为已知余量（勘误索引 §五.2） |
| 8 | UI 大改放行门禁 | 用户已给方向字面 | A–E 清单未全类核销 ⇒ UI 大改仍 ⛔ 不得先于核销 |

## 一、一句话

W110 四份外审的共识是「功能可收、判据链有静默降级」：本波把**判据链**补回 W109 水平（g6 纸补抬头 ⇒ `--selftest-paper` 自洽 OK；g0 纸补正/负控实跑；契约㉒ 按「主批 d805b51 双行 + 收尾批 100c3ec9 单行」补齐三 run 并四处统一；台账 W110 段补八件表；验收物 ⓒ 栏恢复原义；E1 497 / E3 426·212 / scanned 1830 / deviceLogTail 2 行逐一订正），再把**六面语义**补全（`plan_update` 置 in_progress 时写点把其他 IN_PROGRESS 降回 pending；`branchConversation` 补 isCurrent 代次门——真机抓出 isActive 恒假误杀刷新的回归并修复；`planTruth ?: mirror` 补不生效注释；persist 失败路径注入判据）。`@Test` 1091 → **1093**，全仓 **43495/43500**（KDoc 收编腾 5 行），真机注入面从「代码 + JVM」提升到「设备行为可证」。

## 二、代码落点（main 源集；测试不计 G10）

| 批 | 面 | 文件 | 改动 |
|---|---|---|---|
| 语义补全 | 关键路径唯一性 | `core-agent/.../PlanTools.kt` | `PlanStateHolder.update()`：置 in_progress 时写点把其他 IN_PROGRESS 降回 pending（「唯一 IN_PROGRESS = 当前节点」由代码保证，多值不再亮两行 ` current`）；KDoc 收编 −5 行（重复叙述合并，设计理由保留） |
| 语义补全 | 分支代次门 | `core-chat-state/.../ChatViewModel.kt` | `branchConversation()`：`syncPlanMirror` 传 `runGate.isCurrent(generation)`（**首版误用 isActive** —— `newConversation()` 置 accepting=false ⇒ 恒假，真机抓出分支后计划块消失，改 isCurrent 后修复）；`planTruth ?: _state.value.plan` 补「镜像兜底被段门控遮蔽不生效」注释 |
| 判据 | 唯一 IN_PROGRESS | `core-agent/.../PlanToolsTest.kt` | +1：`planUpdateDemotesOtherInProgressToKeepSingleCurrent`（变异：删降级循环必红） |
| 判据 | persist 失败注入 | `core-data/.../PlanFileStoreTest.kt` | +1：`persistFailureIntoOccupiedPathIsSilent`（目标被目录占用 ⇒ 静默不抛、目录不破坏；外审「契约有文档、无测试」收口） |
| 判据 | 期望值 | `.github/workflows/build.yml` | `EXPECTED_TESTS '1091' → '1093'`（同提交对账） |
| 判据链 | g6 纸订正 | `evidence/raw/w110/g6_selftest_w110.txt` | 补 cmd/at/note 抬头 ⇒ `--selftest-paper` total=52 pass=52 自洽 OK（52 条 PASS 行与数字一字未动；W111 格式订正入勘误索引 §五.5） |
| 判据链 | g0 纸订正 | `evidence/raw/w110/g0_ci_runs_w110.txt` | 补 W110 两批三 run 观测 + `--check-runs` 正控 rc=0 / 负控 rc=1（仓外副本；假 id 不入纸） |
| 判据链 | g5 时序 | `evidence/raw/w110/g5_device_w110.txt` | 补时序口径（真机用更早一轮构建的同字节产物；设备时钟与宿主同步经实测） |
| 判据链 | 勘误索引 | `evidence/raw/w110/g0_errata_index_w110.txt` | §五 补六条：批0 实删 27 行清单 / 第三锚自签名已知余量 / g5 时序 / build.yml 929 历史注释 / g6·g0 订正 / 注入面口径 |
| 判据链 | 契约㉒ | `docs/w105-dispatch.md` §五 | 表内补 5 行（W109 tip 双行 + W110 主批双行 + 收尾批单行）+【W111 补登】；四处契约㉒ 句统一（w110-dispatch / handoff / 台账 / 验收物） |
| 判据链 | 台账八件表 | `docs/06-deferred-ledger.md` | W110 段补 `| # | 事项 | 终态 | W110 处置 |` 八件表（外审 P2「四处一致」名实收口）；scanned 1830 / deviceLogTail 2 行订正 |
| 判据链 | 口径统一 | `docs/analysis/w110-acceptance.md`、`docs/w110-dispatch.md`、`docs/handoff-20261209-wave110.md`、`docs/analysis/w109-functional-backlog.md` | ⓒ 栏恢复 W109 同型口径（删 G24/`sensor_scan` 模板残留）；scanned 1816→1830；E1 496→497；E3 425/176→426/212；注入面证据口径标注 |

## 三、六面语义补全 × 四态判定

| 面 | 判定 | 依据 |
|---|---|---|
| 关键路径唯一性 | ✅ | 写点降级 + JVM 判据（变异必红）+ 真机：index=1 in_progress 后 two 回 PENDING、` current` 节点恰 1 |
| 注入面端到端 | ⚠️ 非排他 | 真机：模型按标题「six」定位 index=6（plan.json six=DONE；偶然率 1/8）——设备行为可观测；【W113 订正】原 ✅ 降级：模型可能从 `plan_set` 工具结果（历史通道）推导 six=6，正控未隔离历史通道，不作「注入面可证」排他结论（负控属功能波工作） |
| persist 失败路径 | ✅ | 注入判据：目标被目录占用 ⇒ 静默不抛 + 目录不破坏 |
| 分支代次门 | ✅ | isCurrent 门 + 真机分支回归 ×3（含进程重启后分支）；首版 isActive 回归由真机抓出并修复（g5 §4 如实记录） |
| MCP | ⛔vacuous | 用户明示不测 |
| A5 隔离 / CPM 真关键路径 | ⛔ | 仍待用户字面，不代裁 |

## 四、判据（机器输出，证据件入 `evidence/raw/w111/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；22 模块；G9 十面一致（caps锚=294e1578）；**43495/43500** | `g1_archguard_w111.txt` |
| fulltest | **1093/0/0/0**（= `EXPECTED_TESTS '1093'` 同笔；20 模块 + 2 豁免） | `g3_fulltest_w111.txt` |
| 本地编译 | BUILD SUCCESSFUL；APK **70111056** 字节 | `g4_build_w111.txt` |
| selftest 全套 | **52/52 PASS**（48 CASES + 4 独立控制，1617s 独占；`--selftest-paper` total=52 pass=52 自洽 OK） | `g6_selftest_w111.txt` |
| w55 | rc=0（23 认领 / 14 样本 / 11 哨兵） | `g2_w55_w111.txt` |
| w46 隐私门禁 | 三路 0 rc=0（scanned=1843；W112 订正，g7 实纸值） | `g7_secretgate_w111.txt` |
| 真机 | 注入正控 + 关键路径唯一性 + 分支回归；journal **426→436**（5 对 0 孤儿）；deviceLogTail 2 行脱敏；不截图 | `g5_device_w111.txt` |
| CI 四字段 | W110 两批三 run + W109 tip 双行补登（公开 API 实取）；正控 rc=0 / 负控 rc=1 | `g0_ci_runs_w111.txt` |
| verify-manifests | **53/681 rc=0**（+1 manifest / +8 rows 对账；W110 MANIFEST 订正重生成） | `verify_manifests_w111_final.txt` |

并发纪律：fulltest（05:34）→ selftest（05:40–06:07，1617s 独占）→ arch-guard 终态（06:12），串行无并发。

## 五、CI 四字段

| run id | 类型 | head | 说明 |
|---|---|---|---|
| `48331472320` | Build | `8140b57` | W109 tip（W111 首笔补登记；分支① 双行） |
| `48331472298` | Secret scan | `8140b57` | W109 tip（同上） |
| `48359758767` | Build | `d805b51` | W110 主批 tip（W111 首笔补登记；主批含 evidence/raw/w110 ⇒ Build+Secret 双行） |
| `48359758887` | Secret scan | `d805b51` | W110 主批 tip（同上） |
| `48360401385` | Secret scan | `100c3ec9` | W110 收尾批 tip（纯 docs ⇒ 仅 Secret 单行，契约㉒ 分支②） |
| `48487429788` | Build | `5fab0c3` | W111 主批 tip（同波修复提交内补登记；五 job 全 success） |
| `48487429868` | Secret scan | `5fab0c3` | W111 主批 tip（同上） |
| `48488023962` | Build | `a5c20e9` | W111 收尾批 tip（**Build failure** —— 结构性红因见 §五注；【W112 用户裁决】此批红按通过处置，不要求当波修复闭环） |
| `48488024014` | Secret scan | `a5c20e9` | W111 收尾批 tip（success） |
| `48489150420` | Build | `4934a46` | W111 修复批 tip（W112 首笔补登记；五 job 全 success） |
| `48489150404` | Secret scan | `4934a46` | W111 修复批 tip（W112 首笔补登记） |
| `48489883403` | Secret scan | `3891502` | W111 收尾补记 tip（W112 首笔补登记；纯 docs ⇒ 仅 Secret 单行；**真 tip**，原「最终 tip」误指 `4934a46`） |
| `48557363523` | Build | `3ca5c92` | W112 tip（W113 首笔补登记；单笔含 evidence ⇒ Build+Secret 双行；五 job 全 success） |
| `48557363153` | Secret scan | `3ca5c92` | W112 tip（同上） |
| `48603194239` | Build | `25b0ba0` | W113 tip（W114 首笔补登记；单笔含 evidence/raw/w113 ⇒ Build+Secret 双行；五 job 全 success） |
| `48603193594` | Secret scan | `25b0ba0` | W113 tip（同上） |
| `48761012225` | Build | `f2b7b1a` | W114 主批 tip（本波收尾批同波补登记；主批含 evidence/raw/w114 ⇒ Build+Secret 双行；五 job 全 success，首推即绿——CI verify step 首次行使 `--selftest-paper-latest`） |
| `48761012278` | Secret scan | `f2b7b1a` | W114 主批 tip（同上） |

**§五注（契约㉒ 第三分支）**：W111 为两批结构且收尾批含 evidence（.txt）⇒ Build 触发，verify step 查 BASE_SHA（= 主批 tip `5fab0c3`）的 run 登记 ⇒ 按旧口径「本波 tip 归下一波」必红（收尾批 Build 实红，红因为结构性坑非代码缺陷）。处置：主批 tip 双 run 与收尾批双 run 在修复提交内同波补登记（run 已完成、四字段公开 API 实取，事实补录）；契约㉒ 自 W112 起按三分支口径执行——**末批含 evidence ⇒ 主批 tip 双行 + 收尾批双行（主批 tip 须同波登记）；末批纯 docs ⇒ 收尾批 Secret 单行**。【W112 补登 + 用户裁决】W111 实为四批结构（主批 → 收尾 → 修复 → 收尾补记）：修复批 `4934a46` 双 run 与收尾补记真 tip `3891502` 的 Secret 单行（原交付件误称 `4934a46` 为「最终 tip」，外审 P1 第十二次循环）已由 W112 首笔补入 `docs/w105-dispatch.md` §五；**用户字面（W112）**：收尾批一含 evidence 就红「以简要的方式直接不管（即此批红也可以算通过）」——收尾批结构性红不要求当波修复闭环，红 run 如实登记即可。【W113 补登】W112 单笔 `3ca5c92` 双 run `48557363523`（Build，五 job 全 success）/ `48557363153`（Secret scan）已由 W113 首笔补入 `docs/w105-dispatch.md` §五（公开 API 实取 completed/success/push@`3ca5c922`，`created` 2026-12-10T13:32:10Z）；本波（W113）自身 tip run 由 W114 首笔补登记。【W114 补登 + 同波补录】W114 为两批结构（主批 `f2b7b1a` → 收尾批）：主批双 run `48761012225`（Build，五 job 全 success，首推即绿）/ `48761012278`（Secret scan）按契约㉒ 第三分支由**本波收尾批**同波补入本表（公开 API 实取 completed/success/push@`f2b7b1a0`，`created` 2026-12-11T10:09:55Z）；索引见 `evidence/raw/w114/g0_ci_runs_w114.txt`。本波收尾批 tip run 由 W115 首笔补登记。【W115 补登】W114 收尾批真 tip `09212c5` 双 run `48762681051`（Build）/ `48762680781`（Secret scan）已由 W115 首笔补入 `docs/w105-dispatch.md` §五（公开 API 实取 completed/success/push@`09212c542`，`created` 2026-12-11T10:20:22Z）。【W115 同波补录】W115 主批 `bcd4745` 双 run `48789750663`（Build，五 job 全 success）/ `48789750464`（Secret scan）由本波收尾批同波补入 `docs/w105-dispatch.md` §五（标准动作，公开 API 实取 completed/success/push@`bcd4745ec`，`created` 2026-12-11T13:12:36Z）。【W116 补登】W115 收尾批真 tip `2d686cc` 双 run `48791357815`（Build，五 job 全 success）/ `48791357728`（Secret scan）已由 W116 首笔补入 `docs/w105-dispatch.md` §五（公开 API 实取 completed/success/push@`2d686cc005`，`created` 2026-12-11T13:22:21Z）；**交付锚闭包改链式承接**——每批 `prev_final_evidence_tree` 钉上一批收尾批 commit 且须在 §五 命中（判据 ⑪），W115 终态 `2d686cc` 由 W116 index 承接，锁件不回改。本波（W116）自身 tip run 由 W117 首笔补登记。【W116 同波补录】W116 主批 `19bf7b0` 双 run `48807559801`（Build，五 job 全 success）/`48807559852`（Secret scan）由本波收尾批同波补入 `docs/w105-dispatch.md` §五（标准动作）。【W117 补登 + 登记表 40 位化】W116 收尾批 **真 tip** `fda365d` 双 run `48808806958`（Build，五 job 全 success）/ `48808806931`（Secret scan）由 W117 首笔补入 `docs/w105-dispatch.md` §五（公开 API 实取 completed/success/push@`fda365dc3`，`created` 2026-12-11T15:01:38Z）；同笔按 E-117-01 把 §五 head 列全量回填 40 位 hex，判据 ⑪ 收紧为全串比对 + git 对象库锚。本波（W117）自身 tip run 由 W118 首笔补登记。【W117 同波补录】W117 主批 `bb5f777` 双 run `48934539984`（Build，五 job 全 success）/`48934539969`（Secret scan）由本波收尾批同波补入 `docs/w105-dispatch.md` §五（公开 API 实取 completed/success/push@`bb5f7772766e`，`created` 2026-12-12T05:08:07Z）。【W118 补登】W117 收尾批 **真 tip** `c645a9a0` 双 run `48935124022`（Build，五 job 全 success）/ `48935123970`（Secret scan）已由 W118 首笔补入 `docs/w105-dispatch.md` §五（公开 API 实取 completed/success/push@`c645a9a00`，`created` 2026-12-12T05:14:31Z）；本波（W118）自身 tip run 由 W119 首笔补登记。【W118 同波补录】W118 主批 `4a657ce` 双 run `48956738300`（Build，五 job 全 success，首推即绿）/`48956738531`（Secret scan）由本波收尾批同波补入 `docs/w105-dispatch.md` §五（公开 API 实取）。

## 六、边界与守恒

- `TOTAL_LINE_CAP 43500` 不解冻（A1）；终态 **43495/43500**，余 5 不结转；未调任何 `LINE_CAPS`；`LINE_CAPS` 22 条与 caps 锚 294e1578 一字未动。
- 模块 22、零新增 G 编号 / CI job / 挂账号；台账状态列零动（216/53/153/10）；段 85 → **86**；零销账。
- MANIFEST_w105–w109 锁件与已入链证据件**一字未动**；W110 锁件中 g0/g5/g6 按「重出纸 + 重生成 MANIFEST」订正（外审明示路径），其余 6 件未动；本波证据入 `evidence/raw/w111/`，MANIFEST_w111 锁 8 件（绿纸 late arrival 不锁）。
- handoff 正文零 `W<数字>-<数字>` 复合编号（G20）。
- 隐私：不截图；deviceLogTail 仅 2 行且过脱敏门；整段 logcat 未回灌；端点标识 / 设备型号 / serial / 凭据 / 本机路径按边界不复述。

## 七、未行使 / 如实

- MCP 端到端 ⛔vacuous（用户明示不测）。
- `skill_create` 模型侧 / `toolsGraph` per-session / RunnerCache BUSY ⛔。
- 冷启首帧窗口 / 等待窗口内 stop ⚠️（毫秒窗口 adb 不可构造）。
- A5 分支隔离新语义 / CPM 真关键路径 / 会话列表 UI ⛔ 待用户字面。
- `PlanStateHolder` 并发窗仍无 JVM 多线程判据（`synchronized` 形态 + 真机重启/分支正控）⚠️。
- 分支单向门（无会话列表，回不到父对话）⚠️。
- W111 首版 isActive 代次门引入分支回归（真机抓出、isCurrent 修复、重验通过）——过程如实记录于 `g5_device_w111.txt` §4。
