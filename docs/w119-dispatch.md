# W119 派单卡 — 判据射程真实化波（五份 W118 回执聚合 + 门闩判据下沉 + ⑩″/⑬/⑭/⑫/⑮/⑯ 扩面 + 指纹含 pattern + 数字面收口）

> **波次定性**：用户字面「读取记忆及上波 handoff 交接文档……现在继续以新方式进行；老规矩外审报告（五份）；
> MCP 暂不测试；老规矩进行本地功能 adb 调试（工作空间里编译工具），老规矩推仓库及 CI 构建；关于『主批 + 收尾批』
> 的可以依照前面四波这样，不强制单笔 push……收尾契约验收物按照新方式」。本波为**射程真实化波**：五份 W118 回执
> 去重聚合 10 键（原始 41 条，S1=4）⇒ 全幅批；一批 = 一套证据链 + 一个台账段（段 93 → 94）+ 一次外审（index.md 五段形态）。
> src/main 净增 8 行（功能 0 / KDoc 7 / 空行 1，纯重构），`@Test` 1116 → **1117**。
> **BASE = `44b1a7bdce275aecd98731b187724ece1594c577`**（W118 收尾批真 tip）。

## 〇、常驻八件表（权威面 = 本表 = 验收物 §二 = 交接 §五 = 台账 W119 段）

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数 46000 冻结（第 3 次也是最后一次扩容） | 绝对硬顶、不结转、触顶只拆不拓 | **43703/46000（余 2297）**；本波 src/main 净增 8（功能 0 / KDoc 7 / 空行 1）；LINE_CAPS 22 条 + G10 例外表 1 张与 caps 锚未动 |
| 2 | tip run 递归死结 | 执行口径维持；三选项终局待字面 | W118 收尾批真 tip `44b1a7bd` 双 run 本波首笔补登（40hex）；本波 tip 由 W120 首笔补登记 |
| 3 | 销账三件套 | 呈字面、不代裁 | 维持挂账、零销账（216/53/153/10 零动） |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；本波零新增设备标识 |
| 5 | 分支隔离新语义（A5） | 呈字面、不代裁 | 未动 |
| 6 | g6 纸 head↔树绑定 | **本波升级为判据第八层**：⑩″ 全纸扩面 + 上界 / ⑬ 脚本锚 / ⑭ 扩面 / ⑫ 钉波 / ⑮ 措辞 / ⑯-b 内嵌执行头 / ⑯-c 承接幂等 / 指纹含 pattern | 纸带 `wave`/`head`/`at`，index 四机器字段；⑩″⑬⑭⑮⑯ 纯文本锚 + ⑩′⑪″ git 条件锚（离线 NOTE 降级如实标注） |
| 7 | 方向 2 剩余口径 | 呈字面、不代裁 | 本波功能 0 行 / 净增 8 行；累计 **61/200 = 30.5%** ⚠️（连续六波）；周期 / 截止波 / 补救 / 是否违约未裁 |
| 8 | UI 大改放行门禁 | ⛔（A–E 未核销；行位覆盖 ≠ 放行） | 未动（本波零 UI 改动） |

## 一、用户已给字面 → 执行

| 方向项 | 用户字面 | 执行 |
|---|---|---|
| 新方式 | 「以新方式进行」 | 五份回执 E-POOL 去重聚合（保留来源署名，CONFLICT 主理席裁决）+ 一批一段一审 + index.md 五段 |
| 外审 | 五份 W118 深度报告 | 全读 → E-POOL 10 键 → 逐条收口（见 §四） |
| MCP | 「MCP暂不测试」 | ⛔vacuous（按指令） |
| 真机 | 「老规矩本地功能 adb 调试（工作空间编译工具）」 | android-verify-loop 老方法；deviceLogTail 脱敏回灌、不截图、不回灌整段 logcat |
| 推送 | 「主批 + 收尾批可以依照前面四波，不强制单笔 push」 | 两阶段推送（主批 + 收尾批）；**用户字面已追认，本项从待字面清单撤销** |
| 收尾 | 「收尾契约验收物按照新方式」 | index.md 五段 + **BASE / 代码树 / 最终证据树**三术语 |

## 二、判据定义表（第八层）

| 锚 | 定义 | 落点 | 必红构造 |
|---|---|---|---|
| ⑩″ 时间线 | 本波**全部证据纸**（`g<N>_*.txt` + 终态绿纸）：`at ≥ 纸内最晚 ts`（下界）且 `at ≤ max(文件 mtime, 该文件最后提交) + 900s`（上界）；缺 at / 坏格式即 FAULT | `check_paper_timeline` | g0 追加 `created` 晚于 at / g6 at 写次日 / 删绿纸 at |
| ⑬ 静默控制 | ① 纸面：g6 纸必须含 `OK G10 例外行数上限` 行；② **脚本**：`run_g10_exc_control` 定义恰 1 + 顶层调用恰 1 | `check_paper_binding` + `check_silent_control_script` | 删调用（保持 OK 行）/ 注释调用 |
| ⑭ 占位符 | index + 四交付件 + `numbers.json` + 全部证据纸 + 台账**本波段**；字面族 `*_PLACEHOLDER` / 大写 `*_SHA`（allowlist 仅 CI 指纹常量）/ `<指标>=PENDING` | `check_placeholders` | 各面注入占位字面 / 台账本波段写 `scanned 列写成 PENDING` |
| ⑫ 钉波 | 无 flag 全仓扫描读 `CURRENT_WAVE`；存在更大波号目录 ⇒ FAULT | `check_no_future_waves` | 造自洽 `w120` 假链后跑无 flag 命令 |
| ⑮ 措辞 | 交付件内每处「全链零 FAULT」同行必须带「声明绑定」或「条件成立」 | `check_claim_wording` | 写裸「全链零 FAULT」 |
| ⑯-b 内嵌执行头 | g6 纸内 `arch-guard-selftest: head = <40hex> at = <ISO>` 恰 1 行；head ∈ {纸 head, 纸 commit}；内嵌 at ≤ 纸 at | `check_paper_binding` | 复制旧纸改四行 + 手写 OK 行（内嵌 head 仍旧波） |
| ⑯-c 承接幂等 | `prev_final_evidence_tree == base`（上一批最终证据树就是本批 BASE） | `check_index_anchors` | 把 prev 回指本波主批（M11′） |
| 指纹 v2 | 指纹 = 每条 check 的源 pattern + 每个 target 的 (file, pattern) 规范化集合 sha256 | `number-reconcile._spec_fingerprint` | 等数量收窄 pattern + 另一处写坏数字 |

**层号规则（各交付件一字不差复用）**：判据谱系第八层（W119）· 射程真实化层 —— **锚号跨层稳定、升级不换号**；
层号只标「本波新增 / 加固」的锚集。W118 及以前称第七层；W119 起一律称第八层，禁止再用「第七层」指代本波。

## 三、代码与判据落点

| 面 | 文件 | 改动 |
|---|---|---|
| 判据 ⑩″ | `scripts/verify-manifests.py` | 新增 `check_paper_timeline`（面 = 本波全部证据纸；下界 + 上界）；`EVIDENCE_PAPER` / `AT_UPPER_TOLERANCE_SEC` 常量 |
| 判据 ⑬ | 同上 | 新增 `check_silent_control_script`（定义恰 1 / 调用恰 1） |
| 判据 ⑭ | 同上 | `check_placeholders` 扩面（numbers.json / 证据纸 / 台账段）+ `PLACEHOLDER_PENDING_ASSIGN` 窄规则 + allowlist 收窄 |
| 判据 ⑫ | 同上 | 新增 `check_no_future_waves`（`wave is None` 分支接线，读 `CURRENT_WAVE`） |
| 判据 ⑮ | 同上 | 新增 `check_claim_wording`（`UNBOUNDED_CLAIM` + `BOUNDED_MARKERS`） |
| 判据 ⑯-b/c | 同上 | `check_paper_binding` 增内嵌执行头锚；`check_index_anchors` 增 `prev == base` |
| 指纹 v2 | `scripts/number-reconcile.py` | `_spec_fingerprint` 纳入 pattern；`--selftest` 八形态 → **九形态**（增「收窄 pattern 必红」） |
| 守卫 | `scripts/arch-guard.sh` | 新增 **G24**（三锚：门面走 `readWhenSettled` / 实现体含 `awaitSettled()` 且取体 ≥2 行 / AppNavHost 绑 WhenReady）；抬头 28 → 29 条 |
| 单测 | `scripts/tests/` | verify 55 → 76（+21：⑩″ 5 / ⑬ 3 / ⑫ 2 / ⑮ 2 / ⑭ 4 / ⑯-b 3 / ⑯-c 2 / 台账与 allowlist ...）；number-reconcile 断言 8/8 → 9/9；全套 **151** |
| Kotlin | 4 文件 | `ActiveSessionRegistry.readWhenSettled`（+10）；`AppContainer` 两门面（+7/−9）；`SandboxGateTest` 迁 `:core-data`（删 79 / 增 91）；`AppNavHost` 未动 |
| CI | `.github/workflows/build.yml` | `CURRENT_WAVE '119'` / `EXPECTED_TESTS '1117'` / `RECONCILE_CHECKS '8'` / `RECONCILE_TARGETS '40'` / `RECONCILE_SPEC_SHA` 重算 |
| 勘误 | `docs/w105-dispatch.md` §五 / `docs/w118-dispatch.md` / 台账段 92 | 补登 W118 收尾批双 run；APK 字节数与 Python 单测条数回填；命令改 `-s scripts/tests -p 'test_*.py'`；台账 `scanned` 中间值回填 |

## 四、E-POOL 十键（五份回执去重，S1=4 ⇒ 全幅批）

| 键 | 来源 | 级别 | 失效模式 | 本波处置 | 状态 |
|---|---|---|---|---|---|
| E-119-01 | L-S1-1 / A-P1-2 | S1 | 仓内可写文本可同步自签（旧纸复制 + 改四行；prev 回指主批） | ⑯-b 内嵌执行头 + ⑯-c 承接幂等；⑩ attestation 仍 ⓒ | ⚠️ 子锚闭环、主锚待字面 |
| E-119-02 | A-P1-2 / B-P1-1 / L-S1-2 | S1 | ⑩″ 只挂 g6，g0 / 绿纸同型违规不响；at 可写未来 | `check_paper_timeline` 扩面 + 上界 | ✅ |
| E-119-03 | B-P2-1 / L-S2-3 | S2 | ⑬ 纸面 OK 行可手写；删脚本调用不被察觉 | 脚本锚 + 纸面锚双面 | ✅ |
| E-119-04 | A-P3-3 / B-P2-2 / L-S2-4 | S2 | ⑭ 只扫四交付件；不扫 numbers / 证据纸 / 台账；PENDING 不判；allowlist 过宽 | 扩面 + 窄规则 + 收窄 | ✅ |
| E-119-05 | L-S1-3 / B-P2-3 | S1 | 等数量收窄 pattern ⇒ 被改坏数字脱离检查 | 指纹 v2 + 第 9 形态 | ✅ |
| E-119-06 | L-S2-1 | S2 | 无 flag 全仓 verify 纳入更大波号假链 | ⑫ 以 CURRENT_WAVE 钉波 | ✅ |
| E-119-07 | A-P1-1 / B-P1-2 / L-P3-3 | S1 | 门闩 JVM 判据测测试内纯函数；删生产 `awaitSettled()` 全绿 | 生产唯一实现 + 3 用例直测生产符号 + G24 | ✅（G24 判别性标 ⚠️ 手工变异） |
| E-119-08 | L-S2-5/S2-6 / B-P2-4 / A-P3-6 | S2 | 措辞降级未落实；APK / Python 单测数字分裂；命令不可跑 | ⑮ 措辞锚 + apk_bytes / py_unittests 入 spec + 勘误回填 | ✅ |
| E-119-09 | A-P2-1 | P3 | 台账段 92 行内 g7 中间值 1960 | 回填 1965 | ✅ |
| E-119-10 | A-P3-4/P3-5 / B-§六 / Android 关注点 | P3 | 层号无规则；外审清单指向失效；族谱缺一页；selftest 双跑未制度化 | 层号规则化（§二）；其余登记 | ⚠️ 部分（不可机器化项如实登记） |

**不立项（4 条）**：外审清单「工作区不存在」= 时点差证伪（本波读时时文件已在）；两阶段推送 = 用户本轮已追认、关闭；
一次性全局闸 = W117 已登记 P3 观察不修；build.yml 常量可改 = 并入 E-119-01 射程。

**CONFLICT 裁决（1 处，主理席留痕）**：Android 线判「W118 全落」vs A/B/L 三线判 2 条 P1 + 5 条 S1/S2。
**裁决：以 A/B/L 为准** —— 三线的依据是变异实测（删生产 `awaitSettled()` 后 BUILD SUCCESSFUL、g0 at 复发可复现、
收窄 pattern 后 rc=0），Android 线依据是测试 KDoc 自述与纸面互读，不构成反证。方向：**是**（门闩判据下沉 + 射程扩面）。

## 五、判据（机器输出，证据件入 `evidence/raw/w119/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；29 条（含 G24）；22 模块；G9 十面一致（caps 锚 294e1578）；**43703/46000（余 2297）** | `g1` |
| fulltest | **1117/0/0/0**（skipped=0；= `EXPECTED_TESTS '1117'` 同笔） | `g3` |
| selftest | **52/52 PASS**（独占；CASES 48 + 控制 4；g10-exc 静默 OK 行在链 = ⑬ 纸面锚正控） | `g6` |
| 编译 | BUILD SUCCESSFUL；APK **70487560** B；sha256 `d8115928…43fa9`；与装机逐字节一致 | `g4` / `g5` |
| w55 / w46 | rc=0（23/14/11）/ 三路 0（scanned=1984） | `g2` / `g7` |
| 真机 | 冷启文件页区分度正控（default 探针不复显 + 当前会话探针复显 1 项）+ rotate（旧 1 / 新 0）+ 工具页 14 + journal 229/229 + 装机 sha256 + 探针清理 | `g5` |
| CI 四字段 | W118 收尾批双 run 补登（正控 rc=0 / 负控 rc=1）；W119 主批双 run 收尾批同波补录 | `g0` |
| selftest-paper | 本波纸 rc=0（第八层判据在链；离线两条 git NOTE 如实标注） | `g8` |
| 数字对账 | 8 检查 / 40 targets / 0 mismatch；`--selftest` **9/9** | `g10` |
| Python 单测 | Python 单测 **151** 条（Ran 151 tests OK，skipped=0） | `g11` |
| 功能占比 | 本波 0/8；累计 **61/200 = 30.5%** ⚠️ | `g9` |
| verify-manifests | verify rows=774（rc=0，manifests 61 份） | 绿纸 |

## 六、收尾契约与三术语（新方式）

- 三术语：**BASE** = `44b1a7bd`（W118 最终证据树）/ **代码树** = 本波主批 commit / **最终证据树** = 本波收尾批 commit。
- index 四机器字段：`base` / `code_tree`（主批回填）/ `final_evidence_tree`（恒 `pending`）/ `prev_final_evidence_tree`
  （= BASE，且与 `base` 相等 —— ⑯-c 幂等锚）。
- 收尾批动作：证据纸 `commit` 行回填主批 sha（同时更新 `at`）；index `code_tree` 回填；`MANIFEST_w119` 重生成；
  主批 tip 双 run 同波补录；绿纸终态重生成。
- 两阶段推送：**用户本轮已字面追认**（「可以依照前面四波这样，不强制单笔 push」），从待字面清单撤销。

## 七、排除项（按指令 / 环境）

- MCP 端到端 ⛔vacuous（用户指令「暂不测试」）。
- 1M 真压 ⛔（R4 永久不得写通过）；B7 端点方差 ⚠️（三次 tools=0）；B10 真机毫秒窗口 ⚠️；
  注入面排他性 ⚠️；`PlanStateHolder` 并发窗 ⚠️；分支单向门 ⚠️ —— 均不在本波射程。
- ⑩ 执行来源认证 ⓒ（CI selftest attestation + run id 绑定约 +26min/次，流程变更待字面）。
- ⑯-a g0 run 绑定锚（附表 head 前缀 ∈ 定义域 + 补录必带 `created`）登记下波（本波 g0 已按该形态手写，
  但判据未上线）。

## 八、边界与守恒

- 模块 22、零新增 CI job / Gradle 模块 / 挂账号；台账状态列零动（216/53/153/10）；段 93 → 94；零销账。
- `LINE_CAPS` 22 条与 caps 锚 294e1578 一字未动；`TOTAL_LINE_CAP=46000` 未动；本波 src/main 净增 8 ⇒ 全仓 43703（余 2297）。
- **G 编号 +1（G24）**：arch-guard 条数 28 → 29、ok 27 → 28；「零新增 G 编号」守恒口径本波显式变更并登记
  （index §③ 与交接 §八）。G24 无 selftest case（CASES 48 冻结）⇒ 判别性靠三态手工变异，标 ⚠️。
- `MANIFEST_w105–w118` 锁件一字未动；本波证据入 `evidence/raw/w119/`；证据纸身份行为 `wave` + `head` + `dirty`
  （+ `at`），`commit` 由收尾批回填。
- 仓库内 tracked 树零设备标识 / 凭据 / 本机路径。

## 九、勘误登记（不回改 W118 锁件）

| # | 位置 | 偏差 | 处置 |
|---|---|---|---|
| 1 | `docs/w118-dispatch.md` §五 编译行 | APK 字节数写 70119762（源 g4 为 70111220） | 回填 70111220（docs 非锁件） |
| 2 | `docs/w118-dispatch.md` §十一 | `discover -s scripts/test_*.py`（跑不通）+ 126 条 | 改 `-s scripts/tests -p 'test_*.py'` + 130 条 |
| 3 | `docs/06-deferred-ledger.md` W118 段批2 | `scanned=1960`（同段锚句 1965） | 回填 1965 |
| 4 | `evidence/raw/w118/g0_ci_runs_w118.txt` | `at` 早于收尾批追加的主批 run `created`（08:59 vs 09:16） | 锁件不回改；W119 起 ⑩″ 扩面机械抓，本波 g0 按纪律写 `created` 且 at 取最后修改时刻 |
| 5 | W118 index ② 增量 | 「测试 +45 行（SandboxFilesViewModel）」实际新增文件是 `SandboxGateTest.kt` | 锁件不回改；登记 |
| 6 | `scripts/verify-manifests.py` docstring | ⑩″/⑬ 键号曾标错（E-118-03 / E-118-06） | 本波统一为 E-119-02…；历史注释保留但键号已对齐单一源 |

## 十、隐私与取证纪律

- 不截图；deviceLogTail 2 行经脱敏门（pre_send_gate PASS）；整段 logcat 未回灌；
  端点 / 型号 / 序列号 / 凭据 / 本机路径不复述（一律 `<workspace>` / `<local-proxy>` / `<设备序列号>`）。
- 真机探针已清理（default 与旧会话 workspace 均 0 项，恢复原状）。
- 本文件与 index 中所有数字均来自证据纸；凡未实跑项标 ⚠️ / ⛔vacuous，不写通过。

## 十一、复核命令（外审按纸可直接复跑）

```bash
# 基态（离线副本树有两条 git NOTE，属环境面）
python3 scripts/verify-manifests.py --selftest-paper-latest --expect-wave 119
python3 scripts/number-reconcile.py --wave 119 --expect-checks 8 --expect-targets 40 \
  --expect-spec-sha <RECONCILE_SPEC_SHA 常量值>
python3 scripts/number-reconcile.py --selftest                 # 9/9
python3 scripts/register_late_anchor.py --check-runs evidence/raw/w119/g0_ci_runs_w119.txt
python3 -m unittest discover -s scripts/tests -p 'test_*.py'   # 151 条
bash scripts/arch-guard.sh                                     # ok=28 vacuous=1
```

**负控清单（本波实测必红）**：g0 追加晚于 at 的 `created`（⑩″ 下界）/ g6 at 写次日（⑩″ 上界）/
删 `run_g10_exc_control` 调用（⑬ 脚本锚）/ index 写大写占位字面（⑭）/ 台账本波段写 `scanned 列写成 PENDING`（⑭）/
造 `w120` 假链后跑无 flag 命令（⑫）/ 交付件写裸「全链零 FAULT」且无限定（声明绑定 / 条件成立）（⑮）/ 内嵌执行头改成旧 sha（⑯-b）/
prev 回指主批（⑯-c）/ 等数量收窄 pattern（指纹 v2）/ 删 `readWhenSettled` 的 `awaitSettled()`（JVM 用例 + G24）。
