# W121 证据索引 — 裁决落地波（⑩ 轻量 attestation + 仓外真值源 + 判据收口）

> 唯一外审入口。五段形态（① 基线 ② 增量 ③ 已裁决常量与判据谱系 ④ 证据与制品 ⑤ 外审意见回执）。
> 本波一批 = 一套证据链 + 一个台账段（段 95 → 96）+ 一次外审。本波所有「零 FAULT」结论均为**声明绑定 +
> 条件成立时必红（git 可用时）**，不指执行来源验证之外的超额宣称（⑩ 轻量形态只闭合第 1 层，见 §③）。

base = baba574ff813e6e4e418ecb35e7f23c99b4e818a
code_tree = f167ba35c995087fc0886ac7f21aa87b05d35b0c
final_evidence_tree = pending
prev_final_evidence_tree = baba574ff813e6e4e418ecb35e7f23c99b4e818a

## ① 基线

- BASE（上一批最终证据树）= `baba574ff813e6e4e418ecb35e7f23c99b4e818a`（W120 收尾批真 tip）。
- 契约㉒ 补登：W120 收尾批双 run `48986759188`（Build，五 job 全 success）/ `48986759285`（Secret scan）已由本波首笔补入
  `docs/w105-dispatch.md` §五（公开 API 实取 completed/success/push，`created` 2026-12-12T14:40:17Z）。
- 代码树 = 本波主批 commit（收尾批回填）；最终证据树 = 本波收尾批提交（提交不能包含自身 sha ⇒ `pending`），
  由下一批 index 的 `prev_final_evidence_tree` 承接。三术语：BASE / 代码树 / 最终证据树。

## ② 增量

- **裁决 1（执行来源层）⑩ 轻量 attestation 上线**：`scripts/attest-selftest.py`（新增）+ CI unit-tests 接线 +
  arch-guard job attestation 块（step summary 落 run_id / head_sha / selftest 汇总行）。收尾批阶段对 head_sha ==
  code_tree 的 Build run 对账：run completed/success + Arch guard job 与 Mutation selftest step 均 success +
  job 日志 `selftest: <p>/<t> PASS` == g6 纸 + 纸 commit/内嵌执行头 ∈ {纸 head, 纸 commit} + code_tree 在
  w105 §五 40hex 命中。主批阶段 pending ⇒ NOTE；单提交波当前 run 不可自证 ⇒ NOTE（契约㉒ 同款）。
  **零新增 job / 权限 / CI 分钟**（对账并入既有 unit-tests step，权限沿用 actions: read）。
- **裁决 2（数值/覆盖层）仓外只读真值源上线**：`scripts/verify_spec_truth.py`（新增）+ release `spec-w<N>` asset
  （current_wave / RECONCILE_SPEC_SHA / numbers_sha256 / index 四字段）。asset 于主批推送前上传；CI 对账
  fail-closed；替换 asset 需独立 API 动作（release 审计面）。处置 E-120-02「完全自洽收窄」残余。
- **裁决 3（治理）**：ⓒ 逐波呈请机制终止（本波为最后一次）；E-120-14 转功能波排期，**W122 起功能波**；
  0/0 分母冻结口径随裁决写明。
- **五份 W120 回执波内 P1/P2 收口**：G24 ①′ 单行表达式体取体修复（D 报告 P1，`_g24_whenready_walks_gate`
  定义行判定 + 块体兼容 + 区间末行防吞；六态变异全红）+ ② 剥行尾注释（E 报告 P2-2）；⑬ 函数体 token 只认
  非注释行（E 报告 P2-1）；⑯-d code_tree 假 sha fail-closed（M 报告 P2-1）+ check_index_anchors 补对象库锚；
  CI step 名 26 → 29（M 报告 P3-1）。
- **零 Kotlin**：src/main diff = 0 ⇒ `@Test` 1117 不变、APK 与 W119/W120 逐字节一致（预期形态）、真机按回归六项行使。

## ③ 已裁决常量与判据谱系

- `CURRENT_WAVE = 121`；`EXPECTED_TESTS = 1117`（零 Kotlin 不变）；`RECONCILE_CHECKS = 8`；
  `RECONCILE_TARGETS = 40`；`RECONCILE_SPEC_SHA` = w121 numbers.json 的指纹（pattern + expect_hits 入指纹版，
  按纸可复算）。
- **判据谱系第九层（W120）延续 + 本波两个跨层锚**：锚号跨层稳定、升级不换号。
  **⑩ 轻量 attestation**（新增，执行来源层）；**仓外真值源对账**（新增，数值/覆盖层，裁决 2）；
  **⑯-d**（加固：code_tree 假 sha fail-closed）；**⑬**（加固：非注释行过滤）；**G24**（加固：取体修复 + 行尾注释）。
  W119 及以前称第八层；W120 起一律称第九层。
- **⑩ 轻量形态定性边界（如实）**：只闭合第 1 层（执行来源）。第 2 层离线面（⑪″ git 条件锚）、第 3 层
  （时间线，at 取证→写入区间自由）、第 5 层（⑮ 词形射程）维持已知边界；第 4 层残余 = asset 与仓内同持
  写权限的攻击者可「改仓内 + 替换 asset」两次动作伪造（release 审计面可见），⚠️ 不标 ✅；
  独立清单仓 / 保护分支 required check / OIDC 签名属更强形态，维持登记不扩张。
  主批即伪造 g6 纸（M 报告 P1 事实链 2）完整闭合需 run 产物哈希 / 独立 runner，维持登记不扩张。
- **⑩ 执行来源认证：已裁决（用户裁决 1 ① 轻量做，本波落地）**；逐波呈请机制终止（裁决 3）。
- **真值清单节律**：每波主批推送前 `verify_spec_truth.py --wave <N> --emit` → 上传 release asset →
  两批 CI 对账；asset 缺失 ⇒ CI 红（fail-closed）。
- **两阶段推送**：用户前轮已字面追认。
- **功能波排期（裁决 3）**：W122 起功能波；首候选 = W9-03 缓存主线 / 发现 A；≥70% 累计口径随功能波实占重算。

## ④ 证据与制品

| 件 | 内容 | 关键值 |
|---|---|---|
| `g0_ci_runs_w121.txt` | 契约㉒ 补登 + 差集正/负控 | 正控 rc=0（unregistered=0）/ 负控 rc=1（unregistered=1） |
| `g1_archguard_w121.txt` | arch-guard（G24 修取体）+ 六态变异 | PASS ok=28 vacuous=1 violation=0 fault=0；全仓 43703/46000（余 2297） |
| `g2_w55_w121.txt` | w55 写点形态 | rc=0（23/14/11） |
| `g3_fulltest_w121.txt` | fulltest | 1117/0/0/0（skipped=0） |
| `g4_build_w121.txt` | 编译 + APK 身份 | BUILD SUCCESSFUL；APK **70487560** B；sha256 `d8115928…43fa9` |
| `g5_device_w121.txt` | 真机回归六项 | 六项 ✅；journal 229/229；装机 sha256 逐字节 |
| `g6_selftest_w121.txt` | 守卫自测全套（独占） | selftest 52/52 PASS |
| `g7_secretgate_w121.txt` | 3b-ext 密钥/路径闸 | 三路 0（scanned=2026） |
| `g8_selftest_paper_w121.txt` | selftest-paper 判据 + ⑩ attest 正/负控 + 仓外真值正/负控 | rc=0（离线 git NOTE）；⑩ 正控 rc=0（W120 真实 run）+ 七类负控 rc=1；真值正控 rc=0 + 五类负控 rc=1 |
| `g9_funcshare_w121.txt` | 功能占比 | 本波 0/0（不适用）；累计 61/200 = 30.5% |
| `g10_number_reconcile_w121.txt` | 数字对账 + 十形态自证 | 8 检查 / 40 targets / 0 mismatch；`--selftest` 10/10 |
| `g11_python_tests_w121.txt` | Python 判据单测 | Python 单测 **196** 条（Ran 196 tests OK，skipped=0） |
| `numbers.json` | 8 指标 spec（含 expect_hits） | checks=8 / targets=40 |
| `MANIFEST_w121.txt` | 证据清单（14 件，自指不计） | 由 gen-manifest 生成 |
| `verify_manifests_w121_final.txt` | 终态绿纸 | verify rows=802（manifests 63 份） |

## ⑤ 外审意见回执

| 外审发现 | 本波处置 | 状态 |
|---|---|---|
| A-P1-1 / M-P1 / 专-§一：⑩ 四波 ⓒ，g6 纸与 CI run 无机器绑定 | 用户裁决 1 ① 轻量做落地（attest-selftest.py + CI） | ✅ 轻量形态上线 |
| M-P1 链3 / A-M3：完全自洽收窄仍全绿 | 用户裁决 2 落地（release asset 真值源 + fail-closed） | ✅ 锚上线（两次动作残余 ⚠️） |
| A-P1-1 / 专-§八：ⓒ 逐波呈请不终止、E-120-14 待字面 | 用户裁决 3：呈请终止 + 功能波排期（W122 起） | ✅ 治理收口 |
| D-P1 + B-§二：G24 ①′ 单行表达式体取体假绿 | `_g24_whenready_walks_gate` + 六态变异全红 | ✅ |
| E-P2-1：⑬ 函数体锚注释化假绿 | token 只认非注释行 + 单测 2 条 | ✅ |
| E-P2-2：G24 ② 行尾注释假绿 | 剥行尾注释 + 六态 case2b 必红 | ✅ |
| M-P2-1 + P1 链1：⑯-d 假 sha 整锚空转 | cat-file fail-closed + check_index_anchors 对象库锚 + 单测 2 条 | ✅ |
| M-P3-1：CI step 名 26 条陈旧 | 29（step 名 + 注释行） | ✅ |
| 专-§三/§九：+26min 口径错误 | 勘误登记（派单卡 §九 #1/#3）；CI 实测 selftest step 38s | ✅ 勘误 |
| E-P2-3：0/0 分母冻结需字面 | 随裁决 3 写明（派单卡 §九 #2） | ✅ 口径确认 |
| M-P2-3 / B-§五 / D-§六：功能占比连续七波 ⚠️、转功能主线 | 裁决 3：W122 起功能波（交接 §七） | ✅ 排期落地 |
| A-P3-1/2/3：⑯-d 追加行 × ⑮ 射程 / ⑮ 词形边界 / 第九层 flag 路径 | 定义格 + 交接 §七 边界登记 3 条 | ✅ 登记不扩张 |
