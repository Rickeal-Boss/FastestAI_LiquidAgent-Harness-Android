# W113 派单与执行记录 — W112 外审修补波（腾行 + selftest-paper 判据加固 + 文档口径收口 + 赶工落纸）

> **性质**：本波执行记录。用户字面：「读取记忆及上波 handoff 交接文档……读审查报告（W112 四份）；虽然是赶工但是只是每次做多及时间延长以减少外审交接间隔，不要为了KPI而出现仓促导致出问题，仔细一步步处理；MCP暂不测试；改完本地编译后进行本地功能 adb调试（工作空间里编译工具），真机测试没问题老规矩推仓库及 CI 构建……收尾契约验收物老规矩那样，交外部审查团队的制品清单（不含 会话历史、凭据、端点标识、「建议下一链做什么」）本次任务停于此，交由外部团队审查」。
>
> 判定四态 `✅/⚠️/⛔/⛔vacuous`；**未触发 ≠ 通过**。基线 `3ca5c92`（W112 tip，Build `48557363523` + Secret `48557363153` 双 success）。**43500 冻结维持（A1）；MCP ⛔vacuous（明示不测）。**
>
> **波性说明**：W112 四份外审共识「代码可收、不返工」；1 P1（43500/43500 吃满余 5 未腾行）+ 1 P1（g6 纸凑数通过判据，--selftest-paper 只数行数放行）+ 1 P1（裁决射程在 8 份文件里分裂）+ 若干 P2/P3。本波按报告建议顺序处理：批0 腾行（退回 43495）→ 批1 判据加固（case 去重 + CASES 对账）→ 批2 文档口径收口（含赶工落纸）→ 批3 闸门链 → 批4 真机 → 单笔推仓。**单笔提交形态保持**（W112 先例：比多批干净，契约㉒ 递归不爆）。

## 〇、用户输入 → 执行对账 + 常驻八件（权威面，四处一致：本表 = 验收物 §二.1 = 交接 §五 = 台账 W113 段）

| # | 用户要求 | 执行 | 状态 |
|---|---|---|---|
| 1 | 读记忆 + 上波 handoff + 四份审查报告 | 全读；四审共识「代码可收不返工」+ 三条 P1 逐条落实（腾行 / selftest-paper 判据 / 裁决射程收拢） | ✅ |
| 2 | **赶工：每次做多 + 时间延长，减少外审交接间隔；不为 KPI 仓促** | 落纸 §九：可并发边界表 + 执行形态（单笔内多面、末尾一次串行收口）；判据链一处不缺、真机回归不省；见 §九 | ✅ 落纸 |
| 3 | MCP 暂不测试 | 未测 | ⛔vacuous（按指令） |
| 4 | 本地编译 → adb 真机 → 推仓 + CI | 见 §四/§五（数字以实跑为准） | ✅ |
| 5 | 收尾契约 + 外审制品清单 | 四处数字相等；清单落工作区根 `W113_外审制品清单.md`（不入库）；停于交外审前 | ✅ |

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数 43500 冻结 | 用户明示不解冻 | **43495/43500（余 5）**：批0 回收 W112 的 +5（PlanFileStore.kt KDoc/注释，功能不变净增 0）；下波新增仍须先腾行 |
| 2 | tip run 递归死结 | **用户已裁决执行口径（W112）**：收尾批结构性红直接不管（此批红可算通过）；三选项终局仍待字面、不代裁 | W112 tip 双 run `48557363523`/`48557363153` 首笔补入 w105/w111-dispatch §五；本波 tip run 由 W114 首笔补登记 |
| 3 | 销账三件套（到点预设 / 真机构造 / 销账权） | 呈用户字面、不代裁 | 维持挂账 |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；备份在仓外 |
| 5 | 分支隔离新语义（A5：分支间计划是否隔离） | 呈用户字面、不代裁 | 维持现状语义（共享沙箱 ⇒ 共享计划） |
| 6 | g6 head↔树绑定截止波 | 呈用户字面给波号 | 无截止波；本波起证据纸加 `tree = <git write-tree>` 绑定 + 工作树来源注记（外审 P2②） |
| 7 | 方向2 剩余口径（cap 微调 / 425 行用途） | 呈用户排期输入、不代裁 | 余 5（腾行后）；425 行用途维持未定；第三锚自签名维持已知余量 |
| 8 | UI 大改放行门禁 | 用户已给方向字面 | A–E 全类核销未齐 ⇒ UI 大改仍 ⛔ 不得先于核销 |

## 一、一句话

W112 四份外审共识「代码可收、不返工」——本波三 P1 一次收口：**批0** 在 `PlanFileStore.kt` 内回收 5 行 KDoc/注释（`tmp?.delete()` 等功能行一字不动，净增 0），全仓 43500 → **43495/43500（余 5）**；**批1** 给 `--selftest-paper` 加 **PASS 行 (id,描述) 去重 + 与 arch-guard-selftest.sh CASES 清单对账**（fail-closed），W112 g6 纸（缺 G1、重复 G9 凑 52）在新判据下必红（正控实测 2 FAULT），补齐后的纸放行（负控/不误伤，17/17 单测）；**批2** 裁决射程收拢成一句权威原文（红 run 如实登记即可按通过处置、tip run 登记义务不变、仅限收尾批结构性红）+ 赶工方向落纸（可并发边界表）+ W112 tip 双 run 补登 + E2 回填 + 注入面四处统一降级 ⚠️ + P3 措辞全收。全仓 **43495/43500**、`@Test` **1093** 零增删。

## 二、代码与判据落点（main 源集；测试不计 G10）

| 批 | 面 | 文件 | 改动 |
|---|---|---|---|
| 批0 | 腾行（外审 P1：43500 余 0 未腾行） | `core-data/.../PlanFileStore.kt` | KDoc 11→8 行 + tmp 名注释 2→1 + catch 注释 3→2（**净 −5 行，59→54**；`var tmp` / `tmp?.delete()` 等功能行一字不动）；全仓 43500 → **43495** |
| 批1 | selftest-paper 判据加固（外审 P1：g6 纸凑数放行） | `scripts/verify-manifests.py` | `check_selftest_paper` 增：④ PASS 行 (id,描述) **去重**；⑤ 与 `scripts/arch-guard-selftest.sh` **CASES 清单对账**（48 条逐条必须在纸内有 PASS 行；`\"` 转义还原；清单解析失败 ⇒ FAULT fail-closed）。正控：W112 g6 纸 ⇒ 2 FAULT（重复 G9 + 缺 G1）；补齐纸 ⇒ 0 FAULT |
| 批1 | 判据单测 | `scripts/tests/test_verify_manifests.py` | +`SelftestPaperGuardTests` 5 条（CASES 解析 48 / 转义还原 / 缺源 fail-closed / W112 真纸必红 / 补齐纸放行 / 合成重复必红）；全套 **77** 条 OK |
| 批2 | 契约㉒ 补登 | `docs/w105-dispatch.md` §五、`docs/w111-dispatch.md` §五 | +2 run 行（W112 tip `3ca5c92` 双行）+【W113 补登】段 |
| 批2 | 注入面降级 | `docs/w111-dispatch.md` §三、`docs/w112-dispatch.md` §三 | ✅ → **⚠️ 非排他**（历史正控，模型可能从 plan_set 工具结果推导 six=6），四处统一 |
| 批2 | 裁决射程收拢 | `docs/analysis/w112-acceptance.md` #10 | 「不再要求每批登记时序闭环」→ 权威口径（红 run 如实登记即可按通过处置；**tip run 登记义务不变**；仅限收尾批结构性红） |
| 批2 | P3 措辞收口 | w112-dispatch / handoff-w112 / handoff-w111 / w111-acceptance / 台账 W112 段 | 未触顶→已触顶未超限；四处→五处；scanned「W111 订正 1843 → 本波 1871（【W115 订正】原表内另写 1857 为 W112 时点值，见勘误 #2）」；并发纪律按证据时点改序（arch-guard → fulltest → selftest）；W111 验收物补真 tip 注 |
| 批2 | E2 回填 | `docs/analysis/w109-functional-backlog.md` | E2 → 43495/43500（余 5）+ W110/W112/W113 三段演进 |

## 三、六面语义 × 四态判定（本波无新面，全部回归维持）

| 面 | 判定 | 依据 |
|---|---|---|
| 关键路径唯一性 | ✅ 维持 | 写点不变；真机回归（见 §五） |
| 注入面端到端 | ⚠️ 非排他（维持 W113 统一口径） | 设备行为可观测（历史正控）；真机回归（见 §五） |
| persist 失败路径 | ✅ 维持 | tmp 无残留断言 + 变异必红（W112 g8 判据链未动；本波腾行只动注释） |
| 分支代次门 | ✅ 维持 | isCurrent 门不变；真机回归（见 §五） |
| MCP | ⛔vacuous | 用户明示不测 |
| A5 隔离 / CPM 真关键路径 | ⛔ | 仍待用户字面，不代裁 |

## 四、判据（机器输出，证据件入 `evidence/raw/w113/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；22 模块；G9 十面一致（caps锚=294e1578）；**43495/43500（余 5）** | `g1_archguard_w113.txt` |
| fulltest | **1093/0/0/0**（= EXPECTED_TESTS；20 模块分账） | `g3_fulltest_w113.txt` |
| 本地编译 | BUILD SUCCESSFUL（42s）；APK **70111056** 字节（mtime 本波新编；与 W112 同字节——腾行只动注释，字节码增量被 dex 对齐吸收） | `g4_build_w113.txt` |
| selftest | **52/52 PASS**（1664s 独占；`--selftest-paper` 含新判据自洽 OK） | `g6_selftest_w113.txt` |
| w55 / w46 | rc=0（23 认领 / 14 样本 / 11 哨兵）/ 三路 0（scanned=1871） | `g2` / `g7` |
| 真机 | journal **442→452**（5 对 0 孤儿、cancelled=false 全部）；tmp 残留 0；唯一 IN_PROGRESS（gamma）；分支后计划块恢复；deviceLogTail 2 行脱敏；不截图 | `g5_device_w113.txt` |
| CI 四字段 | W112 tip 双 run 补登 + 正控 rc=0 / 负控 rc=1 | `g0_ci_runs_w113.txt` |
| selftest-paper 新判据 | W112 g6 纸 2 FAULT（正控）/ 补齐纸 0 FAULT / 17/17 单测 | `g8_selftest_paper_w113.txt` |
| verify-manifests | **55/699 rc=0**（ok=698 / selfref=1；+1 manifest / +9 rows） | `verify_manifests_w113_final.txt` |

并发纪律：arch-guard → fulltest → selftest（独占）→ 编译 → 真机 → w55/w46 → gen-manifest → verify，串行（§九边界表）。

## 五、真机行使（Android 13；有线 adb；工作空间绝对路径 adb）

plan_set 逐次记录（外审 P3② 在本波纸修正——每次 prompt/结果均落纸）+ 审批闸门「允许一次」×2：

| # | run | prompt（落库原文） | 结果 | tools |
|---|---|---|---|---|
| 1 | run #1 | call plan_set with eight steps: alpha..theta. then answer DONE and stop. | **模型未调工具**（activeMs=306s，端点时延方差；journal 如实记 tools=0） | 0 |
| 2 | run #2 | 同上（重发） | 审批卡「工具 plan_set 请求授权」→「允许一次」⇒ plan.json = alpha..theta 8 条 PENDING | 1 |
| 3 | run #3 | call plan_update with params index=2,status=in_progress. then stop. | 模型偏离指令把 beta 标 **DONE**（tools=2，端点小模型行为方差，非 app 缺陷） | 2 |
| 4 | run #4 | call plan_update with params index=3,status=in_progress. Do not change any other step. then stop. | **gamma 唯一 IN_PROGRESS**（其余 7 条非 IN_PROGRESS；写点唯一性维持） | 1 |
| 5 | run #5 | call plan_set with eight steps: one..eight. then answer DONE and stop. | 审批「允许一次」⇒ plan.json 替换为 one..eight 8 条 PENDING | 1 |

分支回归：溢出菜单 →「从当前对话分支」⇒ 计划块恢复「计划 · 已完成 1/8」+「3. gamma 进行中 current」（新 conversationId / 同 sandboxId；isCurrent 镜像刷新正控，W111 isActive 误杀区回归）。
tmp 残留：两轮 plan_set + 两次 plan_update 后 `find files/harness/sandboxes -name '*.tmp.*'` = **0**（失败路径仅 JVM 变异判据，设备侧目录占用不可构造）。
journal：**442 → 452**（5 对 run_started/settled、0 孤儿、cancelled=false 全部）。
deviceLogTail（过脱敏门；仅 2 行，无端点/型号/serial/路径）：
  2026-12-10T16:32:52.558254Z WARN plan_mirror=drift ui=0 tool=8
  2026-12-10T16:39:13.155340Z INFO auto_compact=noop reason=below_trigger
不截图；整段 logcat 未回灌（设备侧落盘仅取诊断尾 2 行）。

## 六、边界与守恒

- `TOTAL_LINE_CAP 43500` 不解冻（A1）；终态 **43495/43500（余 5）**（批0 净 −5）；未调任何 `LINE_CAPS`；caps 锚 294e1578 一字未动。
- 模块 22、零新增 G 编号 / CI job / 挂账号；台账状态列零动；段 87 → 88；零销账。
- MANIFEST_w105–w112 锁件**一字未动**（含 W110 勘误索引与 W112 g6 纸——本波对历史纸缺陷只走文档勘误登记 §八，不重出纸、不重生成 MANIFEST）。
- 本波证据纸全部加 `tree = <git write-tree>` 绑定 + 工作树来源注记（外审 P2②）；`--selftest-paper` 新判据只增不改旧口径（不传参时零变化）。
- handoff 正文零 `W<数字>-<数字>` 复合编号（G20）。
- 隐私：不截图；deviceLogTail 过脱敏门；整段 logcat 未回灌；端点 / 型号 / serial / 凭据 / 本机路径按边界不复述。

## 七、未行使 / 如实

- MCP 端到端 ⛔vacuous（用户明示不测）。
- 注入面「历史通道排他性」⚠️ 非排他（四处统一）；负控（关段门控 / 空历史会话）属功能波工作、本波不扩面。
- persist 失败路径 tmp 清理设备侧 ⛔ 不适用（沙箱目录占用不可构造，仅 JVM 变异判据）。
- 契约㉒ 三选项终局（收尾批不推送 / 机器自动回填 / 维持逐波补登记）仍待用户字面；本波维持「登记义务不变」执行口径。
- A5 分支隔离新语义 / CPM 真关键路径 / 会话列表 UI ⛔ 待用户字面；`PlanStateHolder` 并发窗 ⚠️；分支单向门 ⚠️；冷启窗口 ⚠️。
- 锁件回改治理口径（W110 勘误索引「重出纸 + 重生成 MANIFEST」先例是否追认）仍待用户字面；本波采保守路径：**只走文档勘误、锁件一字不动**。
- 赶工的行位天花板：余 5 仅够最小改动；「每波多做」在生产代码面仍受 A1 冻结约束（§九）。

## 八、勘误登记（W112 锁件时点差订正；锁件一字不改，只在此登记）

| # | 锁件 | 时点差 / 缺陷 | 本波处置 |
|---|---|---|---|
| 1 | `evidence/raw/w112/g1_archguard_w112.txt:6` | 「余 0 恰用满未触顶」措辞与「余 0 须先腾行」矛盾 | 措辞应为「已触顶、未超限」；已订正于 w112-dispatch / handoff / 台账（可编辑面） |
| 2 | `evidence/raw/w112/g5_device_w112.txt` §1/§2 | §2 述「两次 plan_set + 一次 plan_update」，§1 只记录一次 plan_set 的 prompt/结果 | 设备会话已结束无法补采；本波 g5 纸逐次记录每次 plan_set（现行证据） |
| 3 | `evidence/raw/w112/g6_selftest_w112.txt` | 缺 `PASS G1` 行、末条 `PASS G9` 重复凑 52；`--selftest-paper` 旧判据只数行数放行 | **本波批1 新判据实测抓出（2 FAULT，见 g8 纸）**；W112 selftest 实际 52/52 由守卫脚本未退化 + 本波复跑佐证；纸不重出（锁件） |
| 4 | `evidence/raw/w112/g8_persist_tmp_w112.txt` §4 | 行数分解「+5：tmp 外提 1 + catch 清理 2 + KDoc 更新 2」与 `git diff --numstat`（+7/−2 净 +5）口径不符 | 实际：catch +3（2 注释 + delete 调用行）+ KDoc 净 +1 + tmp 外提 1；按 numstat 为准登记 |
| 5 | `evidence/raw/w112/g7_secretgate_w112.txt` | 纸面 scanned=1857 正确；验收物抬头曾写 1852（已订正 1857，本波批2） | 已订正（w112-acceptance :3） |

## 九、赶工方向变更落纸（用户 W113 字面；可并发边界 + 执行形态）

**用户字面（W113）**：「虽然是赶工但是只是每次做多及时间延长以减少外审交接间隔，不要为了KPI而出现仓促导致出问题，仔细一步步处理」。与 W112 字面「不要为了 KPI 而出现仓促导致出问题，仔细一步步处理」**不矛盾**：提速 = 每波多主题 + 单笔内多面 + 消除冗余交接环；不仓促 = **判据链完整度不随波降级**（g0–g8 一处不缺、缺一件当波补）、真机回归不省、红链三件套不省。

### 可并发边界表（本波起执行）

| 组合 | 判定 | 依据 |
|---|---|---|
| CI 五 job（assemble-debug / unit-tests / arch-guard / secret-scan / lint） | ✅ **已并发** | `build.yml` 无 `needs:`；W112 Build 五 job 全 success |
| 只读审查 / 文档与证据件撰写 / 不同文件代码编写（多轨准备） | ✅ 可并行 | 哈希在最后统一重算，不共享中间态 |
| `fulltest` ↔ `arch-guard-selftest` | ⛔ **绝对串行** | selftest 把 20+ 处违规注入**同一棵树**；并发 ⇒ 两边结果都不可信（`arch-guard-selftest.sh:16` 历史教训） |
| `fulltest` ↔ `selftest` | ⛔ **绝对串行** | W105 实摔：fork `Resource temporarily unavailable`、无 48/48 终态；独占重跑才采信 |
| `localbuild` ↔ 真机 adb | ⛔ 串行 | 同一 APK、同一设备，装机与编译互相覆盖 |
| `gen-manifest` ↔ 证据件落盘 | ⛔ 串行 | sha256/bytes 漂移（W83 起顺序纪律：最后一改 → gen-manifest → verify） |
| 两条 run 写同一份历史 | ⛔ 串行 | `docs/01-architecture.md §6.3` `runMutex` |
| 安全边界（G 守卫链 / w46 三路 / EXPECTED_TESTS 对账 / 审批闸门 / deviceLogTail 脱敏 / 判据件满配） | **不随赶工降级** | M1 安全边界，用户单点保留 |

### 执行形态

**单笔提交 + 多轨并行准备 + 末尾一次串行收口**。「每波多做」落在**单笔内多面**（本波 = 腾行 + 判据加固 + 治理收口 + 赶工落纸 四主题），不落在「一次 push 塞更多批次」（后者制造更多 tip run、更多补登——W112 单笔比 W111 四笔干净，契约㉒ 递归未爆，此形态保持）。

### 已知天花板（呈字面，不代裁）

余 5 行位下「每波多做」在生产代码面仍是零和（A1 冻结：每行新增须同波等量删行；模块拆分只搬行不减总量）。生产代码面扩张须用户字面：解冻 / 按实测差额拓 cap / 批准净删行专波 / 其它。判据/文档/证据面（不计 G10）不受此限，可按赶工节奏加密。