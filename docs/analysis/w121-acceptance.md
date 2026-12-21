# W121 验收物 — 裁决落地波（⑩ 轻量 attestation + 仓外真值源 + 判据收口）

> **本件 + 派单卡 + 交接 + index = 四处数字相等**，由 `number-reconcile`（8 指标 / 40 目标）逐格机器比对。
> 本件不写任何未实跑数字；四态一律 `✅ / ⚠️ / ⛔ / ⛔vacuous`，未触发不等于通过。

## 一、一句话

W117–W120 四波把「仓内可写文本同源自签」的每条伪造路线成本逐锚抬升，但 ⑩ 执行来源认证与
E-120-02 完全自洽收窄两条 S1 残余始终挂在「待字面」。本波 = **用户三条裁决的落地波**：
裁决 1 ⑩ 轻量做（复用既有 Arch guard job run，`run_id / conclusion / head_sha / selftest 汇总行`
↔ g6 纸 commit / 内嵌执行头 ↔ w105 §五 登记表机器对账，零新增 job / 权限 / CI 分钟）；
裁决 2 引入仓外只读真值源（release `spec-w<N>` asset 承载 current_wave / RECONCILE_SPEC_SHA /
numbers_sha256 / index 四字段，CI 对账 fail-closed）；裁决 3 治理收口（ⓒ 逐波呈请机制终止、
E-120-14 转功能波排期 **W122 起功能波**）。同时收口五份 W120 回执的波内 P1/P2：
G24 ①′ 单行表达式体取体假绿（D 报告 P1，六态变异修复验证）、⑬ 注释过滤（E 报告 P2-1）、
G24 ② 行尾注释（E 报告 P2-2）、⑯-d 假 sha fail-closed（M 报告 P2-1）、CI step 名陈旧（M 报告 P3-1）。
`43703/46000（余 2297）`，零 Kotlin、零新增功能行。

## 二、常驻八件表

| # | 事项 | 终态 | 本波 |
|---|---|---|---|
| 1 | 行数 46000 冻结 | 绝对硬顶、不结转 | **43703/46000（余 2297）**；净增 0（零 Kotlin） |
| 2 | tip run 递归死结 | 执行口径维持 | W120 收尾批 `baba574f` 双 run `48986759188` / `48986759285` 首笔补登；本波 tip 归 W122 |
| 3 | 销账三件套 | 呈字面 | 216/53/153/10 零动、零销账 |
| 4 | 隐私历史重写 | 三选项待裁 | 不动 |
| 5 | 分支隔离新语义 | 呈字面 | 未动 |
| 6 | 纸↔树绑定 | ⑩ 轻量 attestation + 仓外真值源上线 | run/step 结论 + 日志汇总行 + 纸 commit/内嵌头 + 登记表 对账；release asset 四类真值对账 |
| 7 | 方向 2 占比 | **裁决 3 落纸** | 本波 0/0（不适用、不计入分母，分母冻结）；累计 **61/200 = 30.5%** ⚠️；**W122 起功能波** |
| 8 | UI 大改门禁 | ⛔ | 未动 |

## 三、判据实跑（四态）

| 项 | 结果 | 证据 | 四态 |
|---|---|---|---|
| arch-guard（G24 修取体） | PASS ok=28 vacuous=1 violation=0 fault=0；29 条；43703/46000 | `g1` | ✅ |
| G24 判别性（六态） | 工具页直读 / 文件页直读 / 接线改绑 / 删等待 / 注释等待 / 行尾注释 ⇒ 全部 VIOLATION；基态 OK | `g1` 附记 | ⚠️（无 selftest case，CASES 48 冻结） |
| ⑩ attestation（正控，真实 run） | `attest-selftest.py --wave 120` ⇒ rc=0（W120 主批 run `48986133357`，Arch guard job 日志 `selftest: 52/52 PASS` 与 g6 纸逐值相等；纸 commit / 内嵌执行头 / 登记表全命中） | `g8` | ✅ |
| ⑩ attestation（负控七类 + 纸锚四类） | 汇总行数字不符 / run 失败 / Mutation step 跳过 / 未登记 / 缺汇总行 / head 漂移 / 无 run；纸树脱钩 / 缺 commit 行 / 内嵌头越域 / 缺内嵌头 ⇒ 全部 FAULT rc=1 | `g8` | ✅ |
| 仓外真值源（正控） | `verify_spec_truth.py --spec-file <emit 产物>` ⇒ rc=0（四类真值 + index 四字段逐项相等） | `g8` | ✅ |
| 仓外真值源（负控五类） | spec_sha / numbers_sha / current_wave / index.code_tree / index.base 篮改 ⇒ 全部 FAULT rc=1 | `g8` | ✅ |
| fulltest | 1117/0/0/0（skipped=0） | `g3` | ✅ |
| selftest 全套 | 52/52 PASS（独占；g10-exc OK 行在链） | `g6` | ✅ |
| 编译 + APK | BUILD SUCCESSFUL；APK **70487560** B；sha256 `d8115928…43fa9`（与 W119/W120 逐字节一致 = 零 Kotlin 预期形态） | `g4` | ✅ |
| 装机身份 | 装机 sha256 与本地 APK 逐字节一致 | `g5` | ✅ |
| w55 / w46 | rc=0（23/14/11）/ 三路 0（scanned=2026） | `g2` / `g7` | ✅ |
| 真机回归六项 | 冷启 ✅ / 工具页 14 ✅ / 沙箱文件页加载 ✅ / journal 229/229 成对 0 孤儿 ✅ / 装机 sha256 ✅ / deviceLogTail 脱敏 ✅ | `g5` | ✅ |
| CI 四字段 | W120 收尾批双 run 补登正控 rc=0 / 负控 rc=1；W121 主批双 run 收尾批同波补录 | `g0` | ✅ |
| selftest-paper | 本波纸 rc=0（⑯-d / ⑬ 函数体 / ⑮ 语义族 / 命中数锚在链；离线 git NOTE 如实标注） | `g8` | ✅ |
| 数字对账 | 8 检查 / 40 targets / 0 mismatch；`--selftest` **10/10** | `g10` | ✅ |
| Python 判据单测 | Python 单测 **196** 条（Ran 196 tests OK，skipped=0；离线副本树 1 SKIP 环境面） | `g11` | ✅ |
| verify-manifests | verify rows=802（manifests 63 份） | 绿纸 | ✅ |
| 功能占比 | 本波 0/0（不适用、不计入分母）；累计 61/200 = 30.5% | `g9` | ⚠️（分母冻结；解除 = 功能波实占，W122 起） |
| MCP 端到端 | 按指令不测 | — | ⛔vacuous |
| ⑩ 执行来源认证 | **轻量形态落地**（第 1 层）；第 2/3/5 层已知边界维持；第 4 层残余两次动作 ⚠️ | `g8` + index §③ | ✅（轻量）/ ⚠️（残余） |
| E-120-14 战略项 | 裁决 3：转功能波排期，W122 起功能波 | 派单卡 §四 / 交接 §七 | ✅（排期） |

## 四、本波新增判据的必红构造（全部实跑）

| 判据 | 变异 | 结果 |
|---|---|---|
| ⑩ attestation | CI 汇总行数字与 g6 纸不符（51/52 vs 52/52） | rc=1 FAULT |
| ⑩ attestation | run conclusion=failure / Mutation step=skipped | rc=1 FAULT |
| ⑩ attestation | code_tree 未登记 / head_sha 漂移 / 无 Build run / 日志缺汇总行 | rc=1 FAULT |
| ⑩ attestation | 纸 commit != code_tree（纸树脱钩）/ 缺 commit 行 / 内嵌执行头越域 / 缺内嵌头 | rc=1 FAULT |
| 仓外真值源 | asset reconcile_spec_sha 篮改（同笔改仓内常量而 asset 未动） | rc=1 FAULT |
| 仓外真值源 | asset numbers_sha256 / current_wave / index.code_tree / index.base 篮改 | rc=1 FAULT |
| ⑯-d 假 sha | index code_tree + 纸 commit 同步改 40hex 假 sha（真实 git 仓构造） | rc=2 FAULT（旧实现逐纸 NOTE 空转 rc=0） |
| ⑯-d 白名单正控 | 真 code_tree + 收尾批新建纸 | rc=0（NOTE 通道保留，不误伤） |
| ⑬ 注释过滤 | 两条实质调用注成 `# …`（定义/调用/纸面 OK 行不动，E 报告 R1 形态） | rc=2 FAULT（旧实现三面全绿） |
| ⑬ 行尾注释 | `m_g10_exc "$T" # 注入变异` | rc=0（行尾注释仍算代码，不误伤） |
| G24 ①′ | 工具页门面改直读（D 报告 P1 形态） | VIOLATION（旧锚 OK 假绿） |
| G24 ① | 文件页门面改直读 | VIOLATION |
| G24 ③′ | AppNavHost 工具页改绑 | VIOLATION |
| G24 ② | `awaitSettled()` 删除 / 行首注释 / 行尾注释（`return read() // awaitSettled()`） | VIOLATION（三形态全红） |
| ⑩″ 下界（延续） | g0 追加晚于 `at` 的 `created` | rc=2 |
| ⑫ 钉波（延续） | 造自洽 `w122` 假链后跑无 flag 命令 | rc=2 |

## 五、边界

- 模块 22；零新增 G 编号（G24 内部修取体，条数 29 不变）/ CI job / Gradle 模块 / 账号；台账状态列零动；段 95 → 96；零销账。
- 两阶段推送：用户前轮已字面追认；**真值清单节律**（release asset 主批前上传）本波起常驻（派单卡 §六）。
- **⑩ 轻量形态层边界（如实）**：只闭合第 1 层（执行来源）。第 2 层离线面（⑪″ git 条件锚）、
  第 3 层（时间线）、第 5 层（⑮ 词形射程）维持已知边界；第 4 层残余 = asset 与仓内同持写权限的攻击者
  可「改仓内 + 替换 asset」两次动作伪造（release 审计面可见），⚠️ 不标 ✅；独立清单仓 / 保护分支
  required check / OIDC 签名属更强形态，维持登记不扩张。
- **主批即伪造 g6 纸**（M 报告 P1 事实链 2）：⑩ 轻量已绑 run/step 结论 + 日志汇总行 + 纸 commit/内嵌头；
  完整闭合需 run 产物哈希 / OIDC 签名 / 独立 runner，维持登记不扩张。
- 待字面（不代裁）：≥70% 累计口径的核算周期（随功能波实占重算）/ ⑯-a g0 run 绑定 / G24 selftest case
  （CASES 解冻）/ policy.yaml / A5 / 隐私历史重写 / tip 三选项终局 / 销账三件套 / UI 大改具名波号 /
  E-POOL CONFLICT 清单化机制 / LiquidBottomTabs 拆分排期。
