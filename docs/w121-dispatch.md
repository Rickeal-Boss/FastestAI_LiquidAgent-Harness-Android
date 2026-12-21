# W121 派单卡 — 裁决落地波（⑩ 轻量 attestation + 仓外真值源 + 判据收口：五份 W120 回执聚合 + 用户三裁决 + G24 单行函数锚 + ⑬ 注释过滤 + ⑯-d 假 sha fail-closed）

> **波次定性**：用户字面「读取记忆及上波 handoff 交接文档……现在继续；老规矩外审报告（五份 W120 报告）。
> 我对这连续呈请的裁决 @回功能.txt；MCP 暂不测试；老规矩进行本地功能 adb 调试（工作空间里编译工具），
> 老规矩推仓库及 CI 构建……收尾契约验收物」。
> **本波 = 三条用户裁决的落地波**：裁决 1（执行来源层）⑩ 轻量做 —— 复用现有 Arch guard job 的 run 做机器对账，
> 零新增 job / 权限 / CI 分钟；裁决 2（数值/覆盖层）引入仓外只读真值源 —— release `spec-w<N>` asset 承载四类真值；
> 裁决 3（治理）ⓒ 逐波呈请机制终止（一次性裁决 + 已知边界登记），E-120-14 转功能波排期（**W122 起功能波**）。
> 同时收口五份 W120 回执的波内 P1/P2：G24 ①′ 单行表达式体假绿（D 报告 P1）、⑬ 注释过滤（E 报告 P2-1）、
> G24 ② 行尾注释（E 报告 P2-2）、⑯-d 假 sha fail-closed（M 报告 P2-1）、CI step 名陈旧（M 报告 P3-1）。
> src/main 净增 **0 行**（零 Kotlin），`@Test` **1117** 不变，Python 判据单测 163 → **196**。
> **BASE = `baba574ff813e6e4e418ecb35e7f23c99b4e818a`**（W120 收尾批真 tip = 最终证据树）。

## 〇、常驻八件表（权威面 = 本表 = 验收物 §二 = 交接 §五 = 台账 W121 段）

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数 46000 冻结（第 3 次也是最后一次扩容） | 绝对硬顶、不结转、触顶只拆不拓 | **43703/46000（余 2297）**；本波 src/main 净增 0（零 Kotlin）；LINE_CAPS 22 条 + G10 例外表 1 张与 caps 锚未动 |
| 2 | tip run 递归死结 | 执行口径维持；三选项终局待字面 | W120 收尾批真 tip `baba574f` 双 run `48986759188` / `48986759285` 本波首笔补登（40hex，公开 API 实取）；本波 tip 由 W122 首笔补登记 |
| 3 | 销账三件套 | 呈字面、不代裁 | 维持挂账、零销账（216/53/153/10 零动） |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；本波零新增设备标识 |
| 5 | 分支隔离新语义（A5） | 呈字面、不代裁 | 未动 |
| 6 | g6 纸 head↔树绑定 | **⑩ 轻量 attestation 本波上线**（执行来源层）：run_id / conclusion / head_sha / selftest 汇总行 ↔ g6 纸 commit/内嵌执行头 ↔ w105 §五 登记表 机器对账；**仓外真值源**（数值/覆盖层）：release asset 四类真值对账 | 纸带 `wave`/`head`/`at`，index 四机器字段；⑩′⑪″⑯-d git 条件锚（离线 NOTE 降级如实标注） |
| 7 | 方向 2 剩余口径 | **本波按裁决 3 落纸**：零 Kotlin 波 0/0 不计入分母（分母冻结）为已确认口径；**W122 起转功能波**（E-120-14 排期落地） | 本波功能 0 行 / 净增 0 行；累计 **61/200 = 30.5%** ⚠️（分母冻结，解除条件 = 功能波实占） |
| 8 | UI 大改放行门禁 | ⛔（A–E 未核销；行位覆盖 ≠ 放行） | 未动（本波零 UI 改动） |

## 一、用户已给字面（回功能.txt 三裁决）→ 执行

| 裁决 | 用户字面 | 执行 |
|---|---|---|
| 裁决 1（执行来源层） | ⑩ 选择 ① **轻量做**：复用现有 `Arch guard (29 guards)` job 的 run，把 `run_id / conclusion / head_sha / selftest 汇总行` 与 g6 纸内嵌执行头、w105 §五 登记表做机器对账，零新增 job / 权限 / CI 分钟 | `scripts/attest-selftest.py`（新增）+ CI unit-tests 接线 + arch-guard job attestation 块（§三）；对 W120 真实 run 正控 + 七类负控 |
| 裁决 2（数值/覆盖层，独立） | **可引入仓外只读真值源**（numbers.json / RECONCILE_SPEC_SHA / CURRENT_WAVE / index 四字段的只读清单或签名 asset），处置 E-120-02「完全自洽收窄」残余；与裁决 1 正交 | `scripts/verify_spec_truth.py`（新增）+ release `spec-w<N>` asset（主批推送前上传）+ CI 对账 fail-closed（§三） |
| 裁决 3（治理） | ⓒ 逐波呈请机制改为「**一次性裁决 + 已知边界登记**」，不继续拖；**E-120-14 转功能波排期开始功能波** | ⑩ 从 ⓒ 转「已裁决 · 轻量形态落地」；逐波呈请终止（本波为最后一次）；W122 起功能波（首候选 = W9-03 缓存主线 / 发现 A，见交接 §七）；0/0 分母冻结口径随裁决写明 |
| 对 W120 审查件的更正 | P1-1「三选一解掉所有 ⓒ 残余」**撤回**（⑩ 只覆盖第 1 层）；「+26min/次」更正为「1632s 是本地独占串行实测，CI 既有 job 已跑同一套，绑定 ≈0 新增分钟」 | 勘误登记（§九）；本波交付件一律按更正后口径表述 |
| MCP | 「MCP暂不测试」 | ⛔vacuous（按指令） |
| 真机 | 「老规矩本地功能 adb 调试（工作空间编译工具）」 | android-verify-loop 老方法；零 Kotlin ⇒ 回归六项；deviceLogTail 脱敏回灌、不截图、不回灌整段 logcat |
| 推送 | 「老规矩推仓库及 CI 构建」 | 两阶段推送（主批 + 收尾批；用户前轮已字面追认） |
| 收尾 | 「收尾契约验收物」 | index.md 五段 + **BASE / 代码树 / 最终证据树**三术语 |

## 二、判据定义表（第九层延续 + ⑩ 轻量形态 + 仓外真值源）

**层号规则（各交付件一字不差复用）**：判据谱系第九层（W120）· 伪造成本抬升层 —— **锚号跨层稳定、升级不换号**。
W121 新增两个**跨层锚**：⑩ 轻量 attestation（执行来源层，W117 首提的 ⓒ 主锚本波落地）与
仓外真值源对账（数值/覆盖层，裁决 2）。两锚均**不宣称闭合全部层**：第 3 层（时间线）/ 第 5 层（措辞射程）
维持已知边界；第 4 层残余 = 「asset 与仓内同持写权限的攻击者可先改仓内、再替换 asset（两次动作、release 审计面可见）」，
如实登记不标 ✅。

| 锚 | 定义 | 落点 | 必红构造 |
|---|---|---|---|
| ⑩ 轻量 attestation（新增） | 收尾批阶段（index code_tree 已回填）：① head_sha == code_tree 的 Build run 必须 completed/success；② 其 Arch guard job 与 `Mutation selftest` step 均 success；③ job 日志 `selftest: <p>/<t> PASS` == g6 纸 `selftest <p>/<t> PASS`；④ 纸 `commit =` == code_tree、内嵌执行头 ∈ {纸 head, 纸 commit}；⑤ code_tree 在 w105 §五 以 40hex 命中。主批阶段 pending ⇒ NOTE；单提交波当前 run 不可自证 ⇒ NOTE（契约㉒ 同款口径） | `scripts/attest-selftest.py` + CI unit-tests step | CI 汇总行与纸数字不符 / run 失败 / step 跳过 / 纸树脱钩 / 未登记（七类负控全实跑） |
| 仓外真值源（新增，裁决 2） | release `spec-w<N>` asset（`spec.json`）四类真值与仓内逐项对账：current_wave ↔ build.yml；reconcile_spec_sha ↔ build.yml；numbers_sha256 ↔ numbers.json（LF 归一）；index 四字段 ↔ index.md（code_tree=pending ⇒ NOTE 跳过）。asset 缺失 / 不符 ⇒ rc=1/2 fail-closed | `scripts/verify_spec_truth.py` + release asset | 同笔改写仓内 spec_sha / numbers.json / 常量而仓外 asset 未动（五类负控全实跑） |
| ⑯-d 内容稳定（W120 延续 + W121 加固） | 白名单 = commit/at 身份行 + 追加行；**code_tree 必须是真实 git 提交对象**（假 sha ⇒ FAULT，不再逐纸 NOTE 空转）；check_index_anchors 补 code_tree 对象库 + HEAD 祖先锚 | `check_paper_content_stability` / `check_index_anchors` | 假 sha 同步改 index + 纸 commit（M 报告 P1 事实链 1） |
| ⑬ 函数体（W120 延续 + W121 加固） | 函数体 `run_guard` + `m_g10_exc` 实质调用只认**非注释行**（行尾注释仍算代码）；Bash 注释 = 首个非空白字符 `#` | `check_silent_control_script` | 两条实质调用注成 `# …`（E 报告 R1 实测旧实现全绿） |
| ⑮ 语义族（W120 延续） | 交付件内「全链零 FAULT」语义族同行必须带「声明绑定」或「条件成立」；词形/大小写边界 = 枚举锚固有边界（已知边界登记，不扩正则） | `check_claim_wording` | 裸「零 FAULT」变体 |
| G24 五锚（W120 延续 + W121 修取体） | ①/①′ 门面取体改**定义行精确判定**（单行表达式体 / 块体两形态；区间末行必须是本函数自己的 `^    }` 防吞后续函数）+ 剥行尾注释；② 排注释行 + 剥行尾注释；③/③′ 接线不变 | `arch-guard.sh g24` + `_g24_whenready_walks_gate` | 工具页门面改直读（D 报告 P1 实测旧锚 OK 假绿）/ 文件页直读 / 接线改绑 / 删等待 / 注释等待 / 行尾注释形态（六态全验） |
| ⑩″ 上界语义（定义格，W119 延续） | `at ≤ max(文件 mtime, 该文件最后提交时刻) + 900s` | `check_paper_timeline` | at 写远超容差的未来 |

## 三、代码与判据落点

| 面 | 文件 | 改动 |
|---|---|---|
| 裁决 1 | `scripts/attest-selftest.py`（**新增**） | ⑩ 轻量对账：run / jobs / step 结论 + 日志汇总行 + 纸 commit / 内嵌执行头 + 登记表；`--run-json/--jobs-json/--logs-file/--registry-file` 测试注入点；API 302 手动跟随（跨域不转发凭据，实测 urllib 转发被 Azure 401） |
| 裁决 1（CI） | `.github/workflows/build.yml` | arch-guard job：Mutation selftest 步骤 tee 留存 + 新增 `Emit selftest attestation block` 步骤（run_id / head_sha / 汇总行落 step summary，零权限）；unit-tests Verify step 增 `attest-selftest.py --wave $CURRENT_WAVE`（收尾批行使，零新增 job） |
| 裁决 2 | `scripts/verify_spec_truth.py`（**新增**） | 仓外真值对账：四类真值 + index 四字段；`--emit` 按工作树状态打印规范 spec（发布节律用）；`--spec-file` 离线/单测注入 |
| 裁决 2（发布） | release `spec-w121`（仓外） | 主批推送前：`--emit` 生成 spec.json → 上传 release asset（tag 指向创建时点 = 本波 BASE）；CI 对账 fail-closed；替换 asset 需独立 API 动作（release 审计面） |
| 判据 ⑯-d | `scripts/verify-manifests.py` | `check_paper_content_stability` 增 code_tree 对象存在性 fail-closed（假 sha ⇒ FAULT）；`check_index_anchors` 补 code_tree cat-file + merge-base 祖先锚 |
| 判据 ⑬ | 同上 | `check_silent_control_script` 函数体 token 只认非注释行 |
| 守卫 | `scripts/arch-guard.sh` | G24 ①/①′ 取体修复（`_g24_whenready_walks_gate`：定义行判定 + 块体兼容 + 区间末行防吞）+ ①/①′/② 剥行尾注释；守卫条数 29 不变 |
| CI（口径） | `.github/workflows/build.yml` | `CURRENT_WAVE '121'` / `EXPECTED_TESTS '1117'`（不变）/ `RECONCILE_CHECKS '8'` / `RECONCILE_TARGETS '40'` / `RECONCILE_SPEC_SHA` 重算；step 名 `Run arch guards (26 条判据)` → **29**（M 报告 P3-1）+ 注释行同改 |
| 单测 | `scripts/tests/` | verify 84 → 88（+4：⑬ 注释 2 / ⑯-d 假 sha 2）；`test_attest_selftest.py` **19**（新增）；`test_verify_spec_truth.py` **10**（新增）；全套 **196** |
| 登记表 | `docs/w105-dispatch.md` §五 | W120 收尾批真 tip `baba574f` 双 run 补登（W121 首笔，公开 API 实取） |
| 台账 | `docs/06-deferred-ledger.md` | W121 段（段 95 → 96）；裁决 3 治理落纸 |
| 勘误 | 交付件 | +26min 口径更正；「⑩ 只覆盖第 1 层」口径；0/0 分母冻结写明（§九） |

## 四、E-POOL 十一键（五份 W120 回执 + 用户裁决）

来源署名：A = 呈主理人件（W120深度审查_判据伪造成本抬升波_呈主理人）、M = EXT-M（判据第九层兑现度与 ⓒ 残余）、
专 = ⑩ 专题深度分析、B = 审查席（harness-w120-review）、D = 深度审查报告（G24 ①′ P1）。

| 键 | 来源 | 级别 | 失效模式 | 本波处置 | 状态 |
|---|---|---|---|---|---|
| E-121-01 | A-P1-1 + M-P1 + 专-§一 | **S1** | ⑩ 执行来源认证四波 ⓒ：g6 纸声称的 selftest 与 CI run 无机器绑定（A-S1 三构造全绿） | **用户裁决 1 ① 轻量做落地**：attest-selftest.py + CI 接线（§三）；对 W120 真实 run 正控 + 七类负控 | ✅ 轻量形态上线（第 1 层；第 3/4/5 层不并入本锚结案） |
| E-121-02 | M-P1 事实链 3 + A-M3 | **S1** | 完全自洽收窄：CURRENT_WAVE 同改 + 自洽 w121 假链 + 收窄 pattern + 同笔重算指纹 ⇒ 三条 CI 同款命令全绿 | **用户裁决 2 落地**：release asset 四类真值 + verify_spec_truth.py fail-closed（§三）；五类负控 | ✅ 锚上线（残余：asset 与仓内同持写权限者需两次动作，如实登记 ⚠️） |
| E-121-03 | A-P1-1 + 专-§八 + 裁决 3 | **S1** | ⓒ 逐波呈请机制（四波不决）；E-120-14 战略项待字面 | **用户裁决 3 落地**：呈请机制终止（本波为最后一次）；E-120-14 转功能波排期，**W122 起功能波**（交接 §七） | ✅ 治理收口 |
| E-121-04 | D-P1 + B-§二 | **P1** | G24 ①′ 单行表达式体函数取体错误：`sed` 区间吞到 agentRunnerFor 尾部，工具页门面改直读仍 OK（假绿） | `_g24_whenready_walks_gate`：定义行精确判定 + 块体兼容 + 区间末行防吞；六态变异全验（含 m4 工具页直读必红） | ✅ |
| E-121-05 | E-P2-1 | P2 | ⑬ 函数体锚 token 只查子串不排除注释：两条实质调用注成注释 ⇒ 三面全绿而静默控制空转（R1 实测） | token 只认非注释行 + 单测 2 条（仅注释必红 / 行尾注释仍算） | ✅ |
| E-121-06 | E-P2-2 | P2 | G24 ② 只排行首注释：`return read() // awaitSettled()` 行尾形态假绿（M2 实测） | ② 剥行尾注释（`sed 's|//.*||'`）+ 六态验证 case2b 必红 | ✅ |
| E-121-07 | M-P2-1 + M-P1 链1 | P2 | ⑯-d code_tree 假 sha ⇒ 逐纸「新建纸」NOTE 整锚空转仍 rc=0（实测） | code_tree `cat-file -e` fail-closed + check_index_anchors 补对象库/祖先锚 + 单测 2 条 | ✅ |
| E-121-08 | M-P3-1 | P3 | CI step 名 `Run arch guards (26 条判据)` 陈旧（job 名已 29） | step 名 + 注释行 29 | ✅ |
| E-121-09 | 专-§三/§九 | P2（口径） | 「+26min/次」把本地独占串行（1632s）误当成 CI 增量；CI arch-guard job 已在跑同一套（实测日志 38s） | 勘误登记（§九 #1）；本波起按更正口径表述 | ✅ 勘误 |
| E-121-10 | E-P2-3 | P2（口径） | 「0/0 不计入分母」是新口径，分母冻结需字面确认 | 随裁决 3 写明：零 Kotlin 波 0/0 不计入分母；分母冻结；解除条件 = 功能波实占（§九 #2） | ✅ 口径确认 |
| E-121-11 | M-P2-3 + B-§五 + D-§六 | 战略 | 功能占比 61/200 = 30.5% 连续七波 ⚠️；判据基建转功能主线节奏（W9-03 缓存主线 / 发现 A / ≥70% 周期） | **裁决 3：E-120-14 转功能波排期**；W122 起功能波，首候选 W9-03 缓存主线 / 发现 A（交接 §七列明）；0/0 口径见 E-121-10 | ✅ 排期落地（功能波开工 = W122） |

**边界登记（3 条，不扩正则 / 不加 job，写进定义格与交接 §七）**：⑯-d 追加行白名单 × ⑮ 扫描面交界
（证据纸措辞由 ⑮ 射程设计排除）；⑮ 词形/大小写边界（枚举锚固有）；第九层判据只在带 `--selftest-paper-latest`
路径行使（绿纸 rc=0 不可读作「第九层判过绿纸」）。

**不立项（2 条）**：M-P3-3 随件首页快照滞后（不作真值源，维持）；M-P1 事实链 2「主批即伪造 g6 纸」的
完整闭合（需 run 产物哈希 / OIDC 签名，属更强形态）—— ⑩ 轻量形态已绑 run 结论 + step 结论 + 日志汇总行 +
纸 commit/内嵌头，残余如实登记（见交接 §七）。

## 五、判据（机器输出，证据件入 `evidence/raw/w121/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；29 条；22 模块；G9 十面一致（caps 锚 294e1578）；**43703/46000（余 2297）**；G24 六态变异附记 | `g1` |
| fulltest | **1117/0/0/0**（skipped=0；= `EXPECTED_TESTS '1117'` 同笔） | `g3` |
| selftest | **52/52 PASS**（独占；g10-exc OK 行在链 = ⑬ 纸面锚正控） | `g6` |
| 编译 | BUILD SUCCESSFUL；APK **70487560** B；sha256 `d8115928…43fa9`（与 W119/W120 逐字节一致 = 零 Kotlin 预期形态） | `g4` |
| w55 / w46 | rc=0（23/14/11）/ 三路 0（scanned=2026） | `g2` / `g7` |
| 真机（回归六项） | 冷启 ✅ / 工具页 14 ✅ / 沙箱文件页加载 ✅ / journal 229/229 成对 0 孤儿 ✅ / 装机 sha256 逐字节 ✅ / deviceLogTail 脱敏 ✅ | `g5` |
| CI 四字段 | W120 收尾批双 run 补登（正控 rc=0 / 负控 rc=1）；W121 主批双 run 收尾批同波补录 | `g0` |
| selftest-paper + ⑩ + 仓外真值 | 本波纸 rc=0；⑩ attest 对 W120 真实 run 正控 rc=0 + 七类负控 rc=1；spec-truth 正控 rc=0 + 五类负控 rc=1 | `g8` |
| 数字对账 | 8 检查 / 40 targets / 0 mismatch；`--selftest` **10/10** | `g10` |
| Python 单测 | Python 单测 **196** 条（Ran 196 tests OK，skipped=0） | `g11` |
| 功能占比 | 本波 0/0（不适用、不计入分母）；累计 **61/200 = 30.5%** ⚠️（分母冻结） | `g9` |
| verify-manifests | verify rows=802（manifests 63 份） | 绿纸 |

## 六、收尾契约与三术语（新方式）

- 三术语：**BASE** = `baba574f`（W120 最终证据树）/ **代码树** = 本波主批 commit / **最终证据树** = 本波收尾批 commit。
- index 四机器字段：`base` / `code_tree`（主批回填）/ `final_evidence_tree`（恒 `pending`）/ `prev_final_evidence_tree`
  （= BASE，且与 `base` 相等 —— ⑯-c 幂等锚）。
- 收尾批动作：证据纸 `commit` 行回填主批 sha（同时更新 `at`）；index `code_tree` 回填；`MANIFEST_w121` 重生成；
  主批 tip 双 run 同波补录；绿纸终态重生成。**收尾批受 ⑯-d 约束**：除 commit/at 行与追加行外不得改写证据纸。
- **真值清单节律（本波起常驻）**：每波主批推送前 `python3 scripts/verify_spec_truth.py --wave <N> --emit > spec.json`
  → 上传 release `spec-w<N>` asset（PAT 走环境变量、不落盘）→ 主批 / 收尾批 CI 各对账一次。
  asset 缺失 ⇒ CI 红（fail-closed）；替换 asset = 独立 API 动作（release 审计面）。
- 两阶段推送：用户前轮已字面追认该形态。

## 七、排除项与残余（按指令 / 环境 / 如实）

- MCP 端到端 ⛔vacuous（用户指令「暂不测试」）。
- 1M 真压 ⛔（R4 永久不得写通过）；B7 端点方差 ⚠️（三次 tools=0）；B10 真机毫秒窗口 ⚠️；
  注入面排他性 ⚠️；`PlanStateHolder` 并发窗 ⚠️；分支单向门 ⚠️ —— 均不在本波射程。
- **⑩ 轻量形态的层边界（如实）**：只闭合第 1 层（执行来源）；第 2 层离线面（⑪″ git 条件锚）、
  第 3 层（时间线，at 取证→写入区间自由）、第 5 层（⑮ 词形射程）维持已知边界；
  第 4 层残余 = asset 与仓内同持写权限的攻击者可两次动作伪造（release 审计面可见），⚠️ 不标 ✅。
- **主批即伪造 g6 纸**（M 报告 P1 事实链 2）：⑩ 轻量已绑 run/step 结论 + 日志汇总行 + 纸 commit/内嵌头；
  完整闭合需 run 产物哈希 / OIDC 签名 / 独立 runner，属更强形态，维持登记不扩张。
- ⑯-a g0 run 绑定锚（附表 head 前缀 ∈ 定义域 + 补录必带 `created`）继续登记（本波 g0 已按该形态手写，判据未上线）。
- G24 selftest case（CASES 48 冻结）⇒ 判别性靠手工变异（本波六态）+ 五锚静态面，标 ⚠️（待 CASES 解冻字面）。
- **W122 起功能波**（裁决 3）：首候选 = W9-03 缓存主线（W9 欠到 W120）或发现 A（`adapter:253` 无条件
  `enable_thinking:true`）；≥70% 累计口径的核算周期随功能波实占重算，本波不代裁具体周期。

## 八、边界与守恒

- 模块 22、零新增 G 编号（G24 内部修取体，条数 29 不变）、零新增 CI job / Gradle 模块 / 挂账号；
  台账状态列零动（216/53/153/10）；段 95 → 96；零销账。
- `LINE_CAPS` 22 条与 caps 锚 294e1578 一字未动；`TOTAL_LINE_CAP=46000` 未动；本波 src/main 净增 0 ⇒ 全仓 43703（余 2297）。
- `MANIFEST_w105–w120` 锁件一字未动；本波证据入 `evidence/raw/w121/`；证据纸身份行为 `wave` + `head` + `dirty`
  （+ `at`），`commit` 由收尾批回填。
- 仓库内 tracked 树零设备标识 / 凭据 / 本机路径；新脚本零硬编码端点 / 凭据（PAT 只走环境变量 / 命令行一次性）。

## 九、勘误登记（不回改 W120 锁件）

| # | 位置 | 偏差 | 处置 |
|---|---|---|---|
| 1 | W120 呈主理人件 P1-1 / 建议顺序第 2 条 | 「三选一即可解掉本波与后续所有 ⓒ 残余」过度承诺（⑩ 只覆盖第 1 层；E-120-02 属第 4 层正交）；「如仅对 g6 纸做 CI attestation + run id 绑定，不全链 +26min」印象需修正（CI 已在跑同一 selftest，+26min 是本地独占口径） | 用户裁决已更正（回功能.txt）；本波交付件按更正口径表述；CI 实测 selftest step 38s（W120 主批 Arch guard job 日志）为 CI 增量 ≈0 的直接证据 |
| 2 | W120 g9 纸 / 台账 W120 段 | 「0/0 不适用、不计入分母」为新口径，分母冻结未经字面确认（E 报告 P2-3） | 随裁决 3 确认：零 Kotlin 波 0/0 不计入分母，分母冻结；解除条件 = 功能波实占；累计 61/200 = 30.5% ⚠️ 维持 |
| 3 | W120 各交付件「+26min/次」表述 | 同 #1（口径勘误） | 本波起统一表述为「1632s 本地独占串行；CI 既有 job 已跑同一套；绑定 ≈0 新增分钟」 |
| 4 | `.github/workflows/build.yml` step 名 | `Run arch guards (26 条判据)`，实际 29 条（M 报告 P3-1） | 改 29（同笔改注释行） |

## 十、隐私与取证纪律

- 不截图；deviceLogTail 经脱敏门（pre_send_gate PASS）；整段 logcat 未回灌；
  端点 / 型号 / 序列号 / 凭据 / 本机路径不复述（一律 `<workspace>` / `<local-proxy>` / `<设备序列号>`）。
- 真机探针：本波零 Kotlin ⇒ 未布新探针；回归六项沿用 W119/W120 口径。
- PAT 只活在 shell / 命令行一次性（release 上传 / API 实取），不落盘、不入仓、不入证据纸。
- 本文件与 index 中所有数字均来自证据纸；凡未实跑项标 ⚠️ / ⛔vacuous，不写通过。

## 十一、复核命令（外审按纸可直接复跑）

```bash
# 基态（离线副本树有 git NOTE；Python 单测离线 1 SKIP —— 带 git 仓库根全量行使，见 g11 纸 note）
python3 scripts/verify-manifests.py --selftest-paper-latest --expect-wave 121
python3 scripts/verify-manifests.py                          # 无 flag，⑫ 在链
python3 scripts/number-reconcile.py --wave 121 --expect-checks 8 --expect-targets 40 \
  --expect-spec-sha <RECONCILE_SPEC_SHA 常量值>
python3 scripts/number-reconcile.py --selftest                # 10/10
python3 scripts/register_late_anchor.py --check-runs evidence/raw/w121/g0_ci_runs_w121.txt
python3 -m unittest discover -s scripts/tests -p 'test_*.py'  # 196 条（离线副本树 1 SKIP）
bash scripts/arch-guard.sh                                     # ok=28 vacuous=1（29 条）
# ⑩ 轻量 attestation（需 GITHUB_TOKEN；对 W121 主批 run —— 收尾批后可跑）
GITHUB_TOKEN=<token> python3 scripts/attest-selftest.py --wave 121
# 仓外真值源（公开 asset，无 token）
python3 scripts/verify_spec_truth.py --wave 121
```

**负控清单（本波实测必红）**：⑩ attestation 七类（CI 汇总行数字不符 / run 失败 / Mutation step 跳过 /
未登记 / 缺汇总行 / head 漂移 / 无 run）+ 纸树脱钩 / 缺 commit 行 / 内嵌执行头越域 / 缺内嵌头；
仓外真值五类（spec_sha 篮改 / numbers_sha 篮改 / current_wave 篮改 / index.code_tree 篮改 / index.base 篮改）；
⑯-d 假 sha（index+纸 commit 同改假 sha ⇒ FAULT 而非 NOTE）；⑬ 两条实质调用注释化；
G24 六态（工具页直读 / 文件页直读 / 接线改绑 / 删等待 / 注释等待 / 行尾注释）。
