# W120 派单卡 — 判据伪造成本抬升波（五份 W119 回执聚合 + G24 五锚 + ⑯-d 稳定锚 + 指纹命中数 + ⑬ 函数体 + ⑮ 语义族）

> **波次定性**：用户字面「读取记忆及上波 handoff 交接文档……现在继续以新方式进行；老规矩外审报告（五份）；
> MCP 暂不测试；老规矩进行本地功能 adb 调试（工作空间里编译工具），老规矩推仓库及 CI 构建；收尾契约验收物按照新方式」。
> 本波为**伪造成本抬升波**：五份 W119 回执去重聚合 14 键（S1=3 ⇒ 全幅批），把「同源自签伪造」的单笔成本逐锚抬升；
> ⑩ attestation 主锚维持 ⓒ（第四次呈请登记，不代裁）。一批 = 一套证据链 + 一个台账段（段 94 → 95）+ 一次外审（index.md 五段形态）。
> src/main 净增 **0 行**（零 Kotlin），`@Test` **1117** 不变，Python 判据单测 151 → **163**。
> **BASE = `04c51d2ca03037f384f91ab56a2fa7384600a950`**（W119 收尾批真 tip = 最终证据树）。

## 〇、常驻八件表（权威面 = 本表 = 验收物 §二 = 交接 §五 = 台账 W120 段）

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数 46000 冻结（第 3 次也是最后一次扩容） | 绝对硬顶、不结转、触顶只拆不拓 | **43703/46000（余 2297）**；本波 src/main 净增 0（零 Kotlin）；LINE_CAPS 22 条 + G10 例外表 1 张与 caps 锚未动 |
| 2 | tip run 递归死结 | 执行口径维持；三选项终局待字面 | W119 收尾批真 tip `04c51d2c` 双 run `48969215141` / `48969215195` 本波首笔补登（40hex）；本波 tip 由 W121 首笔补登记 |
| 3 | 销账三件套 | 呈字面、不代裁 | 维持挂账、零销账（216/53/153/10 零动） |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；本波零新增设备标识 |
| 5 | 分支隔离新语义（A5） | 呈字面、不代裁 | 未动 |
| 6 | g6 纸 head↔树绑定 | **本波升级为判据第九层**：⑯-d 收尾批内容稳定锚 / ⑬ 函数体实质锚 / ⑮ 语义族 / 指纹命中数锚（expect_hits）/ G24 五锚 | 纸带 `wave`/`head`/`at`，index 四机器字段；⑩′⑪″⑯-d git 条件锚（离线 NOTE 降级如实标注） |
| 7 | 方向 2 剩余口径 | 呈字面、不代裁 | 本波功能 0 行 / 净增 0 行；累计 **61/200 = 30.5%** ⚠️（连续七波）；「判据基建转功能主线节奏」待用户字面（E-120-14） |
| 8 | UI 大改放行门禁 | ⛔（A–E 未核销；行位覆盖 ≠ 放行） | 未动（本波零 UI 改动） |

## 一、用户已给字面 → 执行

| 方向项 | 用户字面 | 执行 |
|---|---|---|
| 新方式 | 「以新方式进行」 | 五份回执 E-POOL 去重聚合（保留来源署名，CONFLICT 主理席裁决）+ 一批一段一审 + index.md 五段 |
| 外审 | 五份 W119 深度报告 | 全读 → E-POOL 14 键 → 逐条收口（见 §四） |
| MCP | 「MCP暂不测试」 | ⛔vacuous（按指令） |
| 真机 | 「老规矩本地功能 adb 调试（工作空间编译工具）」 | android-verify-loop 老方法；零 Kotlin ⇒ 回归六项；deviceLogTail 脱敏回灌、不截图、不回灌整段 logcat |
| 推送 | 「老规矩推仓库及 CI 构建」 | 两阶段推送（主批 + 收尾批；用户前轮已字面追认该形态） |
| 收尾 | 「收尾契约验收物按照新方式」 | index.md 五段 + **BASE / 代码树 / 最终证据树**三术语 |

## 二、判据定义表（第九层 · 伪造成本抬升层）

**层号规则（各交付件一字不差复用）**：判据谱系第九层（W120）· 伪造成本抬升层 —— **锚号跨层稳定、升级不换号**；
层号只标「本波新增 / 加固」的锚集。W119 及以前称第八层；W120 起一律称第九层，禁止再用「第八层」指代本波。
第九层的**定性边界（如实）**：本层不闭合「仓内可写文本同源自签」的根（⑩ attestation 仍 ⓒ），
只把每条伪造路线所需的**同笔自洽改写字段数**逐锚抬升；完全自洽收窄 / 同改的残余逐条登记（⚠️ 不标 ✅）。

| 锚 | 定义 | 落点 | 必红构造 |
|---|---|---|---|
| ⑯-d 内容稳定 | 本波每张在 code_tree 提交时已存在的证据纸：code_tree 版本除身份行（`commit =` / `at =`）外的每一行必须按原顺序出现在工作树版本（允许追加、不允许改写/删除/重排）；**终态绿纸不在面内**（按设计收尾批重生成） | `check_paper_content_stability`（⑩″ 同路径接线） | 收尾批改写纸内工具 ts（W119 g7 现场形态）/ 删除既有行 |
| ⑬ 函数体 | 定义恰 1 + 顶层调用恰 1（W119）**+ 函数体必须含 `run_guard` 与 `m_g10_exc` 实质调用**（W120） | `check_silent_control_script` | 函数体整段换 `: # no-op`（定义/调用计数不变） |
| ⑮ 语义族 | 交付件内每处「全链零 FAULT」**语义族**（`全链零 FAULT` / `零 FAULT` / `全链 0 FAULT` / `全链零FAULT` 等）同行必须带「声明绑定」或「条件成立」 | `check_claim_wording`（`UNBOUNDED_CLAIM_RE`） | 写裸「零 FAULT」/「全链 0 FAULT」（W119 精确锚放行的三变体） |
| 指纹命中数 | 每个 target 必须声明 `expect_hits`（≥1 整数，**进指纹**）；实际命中数 != 声明 ⇒ FAULT | `number-reconcile._spec_fingerprint` + target 校验 | 收窄 pattern + 同笔重算指纹常量但漏改命中数（第 10 形态） |
| G24 五锚 | ① 沙箱文件页门面走 readWhenSettled；**①′ 工具页门面走 readWhenSettled**；② 实现体含非注释 `awaitSettled()` 且取体 ≥2 行；③ AppNavHost 文件页绑 WhenReady；**③′ AppNavHost 工具页绑 WhenReady** | `arch-guard.sh g24` | 工具页门面改回不等闸直接读（M3）/ AppNavHost 工具页改绑（M4）/ `awaitSettled()` 注释化（S2-2） |
| ⑩″ 上界语义（定义格，W119 延续） | `at ≤ max(文件 mtime, 该文件最后提交时刻) + 900s` —— mtime / 最后提交都是「纸最长可能存在的时刻」而非「纸内容生成时刻」；at 与 ⑩′ 共用字段，取证→写入区间自由 | `check_paper_timeline` | at 写远超容差的未来（次日） |

## 三、代码与判据落点

| 面 | 文件 | 改动 |
|---|---|---|
| 判据 ⑯-d | `scripts/verify-manifests.py` | 新增 `check_paper_content_stability`（面 = 本波证据纸减绿纸；code_tree vs 工作树子序列比对；git 不可用 / code_tree=pending ⇒ NOTE 降级）；`PAPER_IDENTITY_LINE` 常量 |
| 判据 ⑬ | 同上 | `check_silent_control_script` 增函数体实质锚（`run_guard` + `m_g10_exc` 必在体） |
| 判据 ⑮ | 同上 | `UNBOUNDED_CLAIM`（精确串）→ `UNBOUNDED_CLAIM_RE`（语义族正则） |
| 口径注记 | 同上 | docstring 增「`--expect-wave` 是纸波号断言、不占位置 `--wave`」注记（E-120-12） |
| 指纹命中数 | `scripts/number-reconcile.py` | target 校验增 `expect_hits`（≥1 整数，缺 / 非法 ⇒ FAULT）；实际命中数 != 声明 ⇒ FAULT；`_spec_fingerprint` 纳入 expect_hits；`--selftest` 九 → **十形态**（增「收窄+bump 漏改命中数必红」） |
| 守卫 | `scripts/arch-guard.sh` | G24 三锚 → **五锚**（补 ①′ 工具页门面 / ③′ 工具页接线；② 排除注释行）；抬头注释 28 → 29 条（陈旧计数订正）；守卫条数 29 不变 |
| 单测 | `scripts/tests/` | verify 76 → 84（+8：⑯-d 4 / ⑬ 2 / ⑮ 2）；number-reconcile 15 → 19（+4）；全套 **163** |
| CI | `.github/workflows/build.yml` | `CURRENT_WAVE '120'` / `EXPECTED_TESTS '1117'`（不变）/ `RECONCILE_CHECKS '8'` / `RECONCILE_TARGETS '40'` / `RECONCILE_SPEC_SHA` 重算（指纹含 expect_hits）；job 名 `28 guards` → `29 guards`（E-120-10） |
| 勘误 | `docs/w105-dispatch.md` §五 / `docs/06-deferred-ledger.md` | W119 收尾批双 run 补登；台账 W119 段 verify 单测数 78 → 76 |

## 四、E-POOL 十四键（五份回执去重；S1=3 ⇒ 全幅批）

来源署名：A = EXT-M（判据第八层兑现度与 ⓒ 主锚射程）、B = 审查席（harness-w119-review）、C = 深度审查报告、
D = debug-pro（挂账分析）、E = 呈主理人件。

| 键 | 来源 | 级别 | 失效模式 | 本波处置 | 状态 |
|---|---|---|---|---|---|
| E-120-01 | A-S1-1/2/3 + E-P1-1/P1-2 同源 | **S1** | 全部锚共用仓内可写文本：CURRENT_WAVE 同改 + 假链全绿 / prev+base 同改全绿 / 旧纸 + 内嵌执行头同步改全绿 | ⑩ attestation 维持 ⓒ（CI 流程变更待字面，**第四次呈请登记**）；本波以 ⑯-d / 命中数锚 / G24 五锚抬升单笔伪造成本；残余如实登记 | ⚠️ 主锚待字面（不宣称闭环） |
| E-120-02 | E-P1-2 | **S1** | 指纹 v2 deliberate bump：收窄 pattern + 同笔重算 `RECONCILE_SPEC_SHA` ⇒ 权威面错数脱离检查（C2 实测全链 rc=0） | `expect_hits` 命中数锚（进指纹）+ `--selftest` 第 10 形态 | ✅（完全自洽收窄 = E-120-01 残余，⚠️） |
| E-120-03 | E-P1-1 | **S1** | ⑩″ 下界两面同改：at 与纸内工具 ts 同改即双绿（W119 收尾批 g7 现场实证，未登记） | ⑯-d 内容稳定锚（白名单 = commit/at 行 + 追加）+ g7 勘误登记（§九 #1） | ✅ 锚上线（W119 现场偏差按锁件登记） |
| E-120-04 | B-M3/M4 | S2（守卫盲区） | G24 只保护沙箱文件页：工具页 `toolRegistryWhenReady` / AppNavHost 工具页绑定改坏不报错（冷启默认会话缺陷可从工具页复发） | G24 补 ①′ / ③′ 两锚（五锚） | ✅ |
| E-120-05 | A-S2-2 + E-P2-2 | S2 | G24 ② 注释形态假绿（`awaitSettled()` 注成注释子串仍在） | ② 排除注释行；语义删除由 ：core-data 3 用例承担（双面分工不变） | ✅ |
| E-120-06 | A-S2-1 | S2 | ⑬ 只查定义/调用数：函数体整段 no-op 化全绿 | 函数体实质锚（`run_guard` + `m_g10_exc`） | ✅ |
| E-120-07 | A-S2-4 | S2 | ⑮ 精确字符串锚：「零 FAULT」「全链 0 FAULT」「全链零FAULT」三变体全放行（判据描述用，非宣称；声明绑定见 §二 ⑮ 行） | `UNBOUNDED_CLAIM_RE` 语义族 | ✅ |
| E-120-08 | A-S2-3 + E-P2-1 | S2/P3 | ⑩″ 上界语义比宣称宽（mtime+900s = 纸最长存在时刻；at 取证→写入区间自由） | 定义格补语义（§二末行）；不宣称「上界已堵未来」 | ✅ 文档化 |
| E-120-09 | C-P2 | P2 | 台账 W119 段 verify 单测数写 78，实测 76 | 回填 76 | ✅ |
| E-120-10 | C-P3-1 | P3 | CI job 名「28 guards」实际 29 条 | job 名 + arch-guard 抬头注释同步 29 | ✅ |
| E-120-11 | E-P2-3 | P3 | 复核命令离线 SKIP 标注丢失（g11 纸 / §十一） | 补「离线 1 SKIP、带 git 全量行使」注记 | ✅ |
| E-120-12 | C-P3-2 | P3 | `--expect-wave` 与位置参数 `--wave` 两名易混 | verify docstring 注记 | ✅ |
| E-120-13 | C-P3-3 | P3 | 交接「外审制品清单」指向工作区不存在文件（连续多波） | W120 交接删该指向（外审唯一入口 = index） | ✅ |
| E-120-14 | D-§四/§五 + C-P3-5 | 战略 | 功能占比 61/200 = 30.5% 连续七波 ⚠️；判据基建转功能主线节奏；W9-03 缓存主线（W9 欠到 W119）；发现 A（adapter:253 无条件 enable_thinking） | **呈字面不代裁**（用户裁决项，见交接 §七） | ⚠️ 待字面 |

**不立项（2 条）**：A-P3-1 ⑭ 窄规则形态边界（`scanned: PENDING` 冒号形 / 小写包围）= 有意收窄防误伤，设计取舍维持；
A-P3-2 skipped 口径 = 环境面已如实标注（g11 纸 + §十一 双注记，E-120-11 收口）。

**CONFLICT 裁决（2 处，主理席留痕）**：
1. C「可接收、不需要返工」vs A/E 的 S1/P1 —— **不冲突，均采**：C 认可本波判据兑现（「承诺基本兑现」），
   A/E 指的是 ⓒ 根上的残余攻击面（同笔自签构造）。本波按 A/E 修**可机器化**部分，ⓒ 根维持并第四次呈请。
2. D「判据基建转功能主线（第 0 步用户决策）」vs A/B/E 的判据收口建议 —— **张力呈字面**：本波按用户指令
   做外审收口（判据小批）；「转节奏 / ≥70% 口径 / 功能波排期」在交接 §七列明待用户字面，主理席不代裁。

## 五、判据（机器输出，证据件入 `evidence/raw/w120/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；29 条（G24 五锚）；22 模块；G9 十面一致（caps 锚 294e1578）；**43703/46000（余 2297）** | `g1` |
| fulltest | **1117/0/0/0**（skipped=0；= `EXPECTED_TESTS '1117'` 同笔） | `g3` |
| selftest | **52/52 PASS**（独占；g10-exc OK 行在链 = ⑬ 纸面锚正控） | `g6` |
| 编译 | BUILD SUCCESSFUL（up-to-date）；APK **70487560** B；sha256 `d8115928…43fa9`（与 W119 逐字节一致 = 零 Kotlin 预期形态） | `g4` |
| w55 / w46 | rc=0（23/14/11）/ 三路 0（scanned=2003） | `g2` / `g7` |
| 真机（回归六项） | 冷启 ✅ / 工具页 14 ✅ / 沙箱文件页加载 ✅ / journal 229/229 成对 0 孤儿 ✅ / 装机 sha256 逐字节 ✅ / deviceLogTail 2 行脱敏 ✅ | `g5` |
| CI 四字段 | W119 收尾批双 run 补登（正控 rc=0 / 负控 rc=1）；W120 主批双 run 收尾批同波补录 | `g0` |
| selftest-paper | 本波纸 rc=0（⑯-d / ⑬ 函数体 / ⑮ 语义族 / 命中数锚在链；离线 git NOTE 如实标注） | `g8` |
| 数字对账 | 8 检查 / 40 targets / 0 mismatch；`--selftest` **10/10** | `g10` |
| Python 单测 | Python 单测 **163** 条（Ran 163 tests OK，skipped=0） | `g11` |
| 功能占比 | 本波 0/0（不适用、不计入分母）；累计 **61/200 = 30.5%** ⚠️ | `g9` |
| verify-manifests | verify rows=788（manifests 62 份） | 绿纸 |

## 六、收尾契约与三术语（新方式）

- 三术语：**BASE** = `04c51d2c`（W119 最终证据树）/ **代码树** = 本波主批 commit / **最终证据树** = 本波收尾批 commit。
- index 四机器字段：`base` / `code_tree`（主批回填）/ `final_evidence_tree`（恒 `pending`）/ `prev_final_evidence_tree`
  （= BASE，且与 `base` 相等 —— ⑯-c 幂等锚）。
- 收尾批动作：证据纸 `commit` 行回填主批 sha（同时更新 `at`）；index `code_tree` 回填；`MANIFEST_w120` 重生成；
  主批 tip 双 run 同波补录；绿纸终态重生成。**收尾批受 ⑯-d 约束**：除 commit/at 行与追加行外不得改写证据纸。
- 两阶段推送：用户前轮已字面追认该形态。

## 七、排除项（按指令 / 环境）

- MCP 端到端 ⛔vacuous（用户指令「暂不测试」）。
- 1M 真压 ⛔（R4 永久不得写通过）；B7 端点方差 ⚠️（三次 tools=0）；B10 真机毫秒窗口 ⚠️；
  注入面排他性 ⚠️；`PlanStateHolder` 并发窗 ⚠️；分支单向门 ⚠️ —— 均不在本波射程。
- ⑩ 执行来源认证 ⓒ（CI selftest attestation + run id 绑定约 +26min/次，流程变更待字面；**第四次呈请**）。
- ⑯-a g0 run 绑定锚（附表 head 前缀 ∈ 定义域 + 补录必带 `created`）继续登记（本波 g0 已按该形态手写，
  判据未上线）。
- G24 selftest case（CASES 48 冻结）⇒ 判别性靠手工变异 + 五锚静态面，标 ⚠️（待 CASES 解冻字面）。

## 八、边界与守恒

- 模块 22、零新增 G 编号（G24 内部扩锚，条数 29 不变）、零新增 CI job / Gradle 模块 / 挂账号；
  台账状态列零动（216/53/153/10）；段 94 → 95；零销账。
- `LINE_CAPS` 22 条与 caps 锚 294e1578 一字未动；`TOTAL_LINE_CAP=46000` 未动；本波 src/main 净增 0 ⇒ 全仓 43703（余 2297）。
- `MANIFEST_w105–w119` 锁件一字未动；本波证据入 `evidence/raw/w120/`；证据纸身份行为 `wave` + `head` + `dirty`
  （+ `at`），`commit` 由收尾批回填。
- 仓库内 tracked 树零设备标识 / 凭据 / 本机路径。

## 九、勘误登记（不回改 W119 锁件）

| # | 位置 | 偏差 | 处置 |
|---|---|---|---|
| 1 | `evidence/raw/w119/g7_secretgate_w119.txt` | 收尾批把纸内工具输出 ts 从 `11:32:41Z` 改写为 `11:23:37Z`（未登记；E-P1-1 现场形态） | 锁件不回改；⑯-d 本波上线并对 W119 终态实跑抓到（`g8` 纸记 2 FAULT：g7 + g0）；本波起同型改写必红 |
| 2 | `evidence/raw/w119/g0_ci_runs_w119.txt` | 收尾批改写 ③ 负控行（去除假 run id 字面；W119 收尾批 message 已登记该动作） | 锁件不回改；⑯-d 抓到，按「已登记的收尾批动作」归档；本波 g0 不再改写既有行 |
| 3 | W119 交接 §九 | 「外审制品清单 = 工作区根 W119_外审制品清单.md」指向工作区不存在的文件（C-P3-3，连续多波） | W120 交接删该指向；外审唯一入口 = 仓内 `evidence/raw/w120/index.md` |
| 4 | `docs/06-deferred-ledger.md` W119 段批1 | verify 单测数写「55 → 78」，实测 76（C-P2） | 回填 76（docs 非锁件） |
| 5 | `.github/workflows/build.yml` arch-guard job 名 | 「28 guards + mutation selftest」，实际 29 条（C-P3-1） | 改 29 guards |
| 6 | `scripts/arch-guard.sh` 抬头注释 | 「28 条判据」，实际 29 条（同型陈旧计数） | 改 29 条 |

## 十、隐私与取证纪律

- 不截图；deviceLogTail 2 行经脱敏门（pre_send_gate PASS）；整段 logcat 未回灌；
  端点 / 型号 / 序列号 / 凭据 / 本机路径不复述（一律 `<workspace>` / `<local-proxy>` / `<设备序列号>`）。
- 真机探针：本波零 Kotlin ⇒ 未布新探针；沙箱文件页空态（W119 清理态延续）。
- 本文件与 index 中所有数字均来自证据纸；凡未实跑项标 ⚠️ / ⛔vacuous，不写通过。

## 十一、复核命令（外审按纸可直接复跑）

```bash
# 基态（离线副本树有两条 git NOTE；Python 单测离线 1 SKIP —— 带 git 仓库根全量行使，见 g11 纸 note）
python3 scripts/verify-manifests.py --selftest-paper-latest --expect-wave 120
python3 scripts/verify-manifests.py                          # 无 flag，⑫ 在链
python3 scripts/number-reconcile.py --wave 120 --expect-checks 8 --expect-targets 40 \
  --expect-spec-sha <RECONCILE_SPEC_SHA 常量值>
python3 scripts/number-reconcile.py --selftest                # 10/10
python3 scripts/register_late_anchor.py --check-runs evidence/raw/w120/g0_ci_runs_w120.txt
python3 -m unittest discover -s scripts/tests -p 'test_*.py'  # 163 条（离线副本树 1 SKIP）
bash scripts/arch-guard.sh                                     # ok=28 vacuous=1（29 条）
```

**负控清单（本波实测必红）**：⑯-d 收尾批改写纸内工具 ts / ⑯-d 删除既有行 / ⑬ 函数体 no-op 化 /
⑮ 裸宣称三变体（「零 FAULT」「全链 0 FAULT」「全链零FAULT」—— 本行为判据描述，声明绑定见 §二 ⑮ 行）/
收窄 pattern + 同笔 bump 漏改命中数（第 10 形态）/
target 缺 expect_hits / ⑩″ g0 追加晚于 at 的 created（W119 延续）/ ⑫ 造 w121 假链跑无 flag（W119 延续）/
JVM 注释 `awaitSettled()`（G24 静态锚 + :core-data 用例双面）。
