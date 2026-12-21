# W119 证据索引 — 判据射程真实化波

> 唯一外审入口。五段形态（① 基线 ② 增量 ③ 已裁决常量与判据谱系 ④ 证据与制品 ⑤ 外审意见回执）。
> 本波一批 = 一套证据链 + 一个台账段（段 93 → 94）+ 一次外审。所有「零 FAULT」均为
> **声明绑定 + 条件成立时必红（git 可用时）**，不指执行来源验证（⑩ attestation 仍为 ⓒ）。

base = 44b1a7bdce275aecd98731b187724ece1594c577
code_tree = f08405fa9ae8ca1414f51d4b1a7c1cd3d10aeff5
final_evidence_tree = pending
prev_final_evidence_tree = 44b1a7bdce275aecd98731b187724ece1594c577

## ① 基线

- BASE（上一批最终证据树）= `44b1a7bdce275aecd98731b187724ece1594c577`（W118 收尾批真 tip）。
- 契约㉒ 补登：W118 收尾批双 run `48957520827`（Build）/ `48957520854`（Secret scan）已由本波首笔补入
  `docs/w105-dispatch.md` §五（公开 API 实取 completed/success/push，`created` 2026-12-12T09:24:52Z）。
- 代码树 = `f08405fa9ae8ca1414f51d4b1a7c1cd3d10aeff5`（本波主批，收尾批回填）；最终证据树 = 本波收尾批
  提交（提交不能包含自身 sha ⇒ `pending`），由下一批 index 的 `prev_final_evidence_tree` 承接。
  三术语：BASE / 代码树 / 最终证据树。

## ② 增量

- **判据面（Python，零行位）**：⑩″ 纸 at 时间线**扩面到本波全部证据纸**（含 g0 / 终态绿纸）并加**上界**
  （at ≤ 文件最后写入或最后提交 + 900s）；⑬ 增**脚本锚**（`run_g10_exc_control` 定义恰 1 + 顶层调用恰 1，
  与纸面 OK 行锚双面并行）；⑭ 扫描面扩到 `numbers.json` / 证据纸 / 台账本波段，增 `<指标>=PENDING` 窄规则，
  allowlist 收窄为 `RECONCILE_SPEC_SHA`；⑫ 无 flag 全仓扫描以 `CURRENT_WAVE` 钉波；⑮ 措辞强度锚；
  ⑯-b 内嵌执行头锚（g6 纸内 `arch-guard-selftest: head` ∈ {纸 head, 纸 commit}）；⑯-c 承接幂等锚
  （`prev_final_evidence_tree == base`）；覆盖面指纹 v2 **纳入 pattern**（收窄 pattern 必红）。
- **Kotlin（4 文件，净 +8 行）**：`ActiveSessionRegistry.readWhenSettled`（生产唯一实现）+ `AppContainer`
  两个门面改为经该实现 + 测试从 `feature-tools` 迁到 `core-data`（3 用例直接行使生产符号）。
  删生产 `awaitSettled()` ⇒ JVM 用例必红（实跑：`expected:<0> but was:<1>`）；绕过共用实现 ⇒
  arch-guard G24 必红。
- **口径收口**：W118 派单卡两处数字（APK 字节数、Python 单测条数）与复核命令形态勘误回填；
  台账段 92 行内 g7 中间值回填为终值；W118 锁件一字未动（只登记）。

## ③ 已裁决常量与判据谱系

- `CURRENT_WAVE = 119`；`EXPECTED_TESTS = 1117`（= 1116 − 2 + 3）；`RECONCILE_CHECKS = 8`；
  `RECONCILE_TARGETS = 40`；`RECONCILE_SPEC_SHA` = w119 numbers.json 的 pattern 入指纹版 sha256（按纸可复算）。
- **判据谱系第八层（W119）· 射程真实化层**：锚号跨层稳定、升级不换号；层号只标「本波新增 / 加固」的锚集。
  **⑩″** 纸 at 时间线（加固：面扩到本波全部证据纸，含 g0 / 终态绿纸；下界 `at ≥ 纸内最晚 ts`，
  上界 `at ≤ 文件最后写入或最后提交 + 900s`）；**⑬** 静默控制锚（加固：脚本锚与纸面 OK 行锚双面并行）；
  **⑭** 占位符扫描（加固：面扩到 numbers.json / 证据纸 / 台账本波段，增 `<指标>=PENDING` 窄规则，
  allowlist 收窄为 `RECONCILE_SPEC_SHA`）；**⑫** latest↔MANIFEST（加固：无 flag 全仓扫描以
  `CURRENT_WAVE` 为唯一期望波）；**⑮** 措辞强度锚（新增）；**⑯** 自声明交叉锚（新增：⑯-b 内嵌执行头 /
  ⑯-c 承接幂等；⑯-a g0 run 绑定登记下波）；**覆盖面指纹锚 v2**（加固：pattern 入指纹）。
  W118 及以前称第七层；W119 起一律称第八层。
- **G 编号 +1（G24）**：arch-guard 条数 28 → 29、ok 27 → 28。「零新增 G 编号」守恒口径本波显式变更，
  已登记（G24 = 冷启门闩生产唯一实现 + 接线锚；无 selftest case ⇒ 判别性靠三态手工变异，标 ⚠️）。
- **两阶段推送**：用户本轮字面已追认「主批 + 收尾批」可沿用前四波，不再挂账待确认。
- **⑩ 执行来源认证**：维持 ⓒ（本波不宣称闭环；用户仅追认推送形态）。

## ④ 证据与制品

| 件 | 内容 | 关键值 |
|---|---|---|
| `g0_ci_runs_w119.txt` | 契约㉒ 补登 + 差集正/负控 | 正控 rc=0（unregistered=0）/ 负控 rc=1（unregistered=1） |
| `g1_archguard_w119.txt` | arch-guard（含 G24） | PASS ok=28 vacuous=1 violation=0 fault=0；全仓 43703/46000（余 2297） |
| `g2_w55_w119.txt` | w55 写点形态 | rc=0（23/14/11） |
| `g3_fulltest_w119.txt` | fulltest | 1117/0/0/0（skipped=0） |
| `g4_build_w119.txt` | 编译 + APK 身份 | BUILD SUCCESSFUL；APK **70487560** B；sha256 `d8115928…43fa9` |
| `g5_device_w119.txt` | 真机（冷启文件页区分度正控 / rotate / 工具页 / journal / 装机身份） | 六项 ✅；journal 229/229 |
| `g6_selftest_w119.txt` | 守卫自测全套（独占） | selftest 52/52 PASS |
| `g7_secretgate_w119.txt` | 3b-ext 密钥/路径闸 | 三路 0（scanned=1984） |
| `g8_selftest_paper_w119.txt` | selftest-paper 判据（⑨–⑫ + 第八层） | rc=0（离线两条 git NOTE） |
| `g9_funcshare_w119.txt` | 功能占比 | 本波 0/8；累计 61/200 = 30.5% |
| `g10_number_reconcile_w119.txt` | 数字对账 + 九形态自证 | 8 检查 / 40 targets / 0 mismatch；`--selftest` 9/9 |
| `g11_python_tests_w119.txt` | Python 判据单测 | Python 单测 **151** 条（Ran 151 tests OK，skipped=0） |
| `numbers.json` | 8 指标 spec（新增 apk_bytes / py_unittests） | checks=8 / targets=40 |
| `MANIFEST_w119.txt` | 证据清单（14 件，自指不计） | 由 gen-manifest 生成 |
| `verify_manifests_w119_final.txt` | 终态绿纸 | verify rows=774（manifests 61） |

## ⑤ 外审意见回执

| 外审发现 | 本波处置 | 状态 |
|---|---|---|
| A-P1-1 / B-P1-2 门闩 JVM 判据非生产判别性 | `readWhenSettled` 生产唯一实现 + 3 用例直测生产符号 + G24 三锚 | ✅ 已闭环（G24 判别性标 ⚠️ 手工变异） |
| A-P1-2 / B-P1-1 / L-S1-2 ⑩″ 只挂 g6、g0 复发 | `check_paper_timeline` 扩到本波全部证据纸 + 上界 | ✅ 机器化 |
| L-S1-3 / B-P2-3 指纹不含 pattern | 指纹 v2 纳入 pattern + 第 9 形态「收窄必红」 | ✅ 机器化 |
| B-P2-1 / L-S2-3 ⑬ 纸面锚可手写 | 增脚本锚（定义 / 调用各恰 1） | ✅ 双面 |
| B-P2-2 / L-S2-4 ⑭ 射程与文案分裂 | 扩面 + `=PENDING` 窄规则 + allowlist 收窄 | ✅ 机器化 |
| L-S2-1 无 flag 全仓纳入假链 | ⑫ 以 CURRENT_WAVE 钉波 | ✅ 机器化 |
| L-S2-5 措辞降级未落实 | ⑮ 措辞锚 + 全部交付件改「声明绑定 + 条件成立时必红」 | ✅ 机器化 + 文本 |
| L-S2-6 / B-P2-4 权威面数字分裂与命令不可跑 | apk_bytes / py_unittests 入 spec；W118 派单卡勘误回填；命令改 `-s scripts/tests -p` | ✅ |
| A-P2-1 台账 :2080 残留 1960 | 回填 1965 | ✅ |
| L-P3-1 判据键号错位 | E-119-01…10 单一源（本索引 §③ 与派单卡 §E-POOL 同号） | ✅ |
| L-S1-1（M10″3 / M11′ 同源残余） | ⑯-b 内嵌执行头锚 + ⑯-c 承接幂等锚；⑩ attestation 仍 ⓒ | ⚠️ 子锚闭环、主锚待字面 |
| Android 线「W118 全落」 | 与 A/B/L 三线的 P1 判定冲突；本波以 A/B/L 为准（其证据为变异实测） | CONFLICT 已裁决 |
