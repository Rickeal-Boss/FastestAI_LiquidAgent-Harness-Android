# W122 证据索引 — 功能波首波（W9-03 缓存主线 / W11-03 二值订正 + 发现 A + W121 外审 P1/P2 收口）

> 唯一外审入口。五段形态（① 基线 ② 增量 ③ 已裁决常量与判据谱系 ④ 证据与制品 ⑤ 外审意见回执）。
> 本波一批 = 一套证据链 + 一个台账段（段 96 → 97）+ 一次外审。本波所有「全链零 FAULT」结论均为**声明绑定 + 条件成立时必红（git 可用时）**，不指执行来源验证之外的超额宣称（⑩ 轻量形态只闭合第 1 层）。

base = e9de14188891dcb57cacb613a651cc907987ebeb
code_tree = 7ee98fef819fb2324645de5d66d1ae5f0e0a844a
final_evidence_tree = pending
prev_final_evidence_tree = e9de14188891dcb57cacb613a651cc907987ebeb

## ① 基线

- BASE（上一批最终证据树）= `e9de14188891dcb57cacb613a651cc907987ebeb`（W121 收尾批真 tip）。
- 契约㉒ 补登：W121 收尾批双 run `49030460066`（Build，五 job 全 success）/ `49030460039`（Secret scan）
  已由本波首笔补入 `docs/w105-dispatch.md` §五（公开 API 实取 completed/success/push，
  `created` 2026-12-12T21:48:00Z）。
- 代码树 = 本波主批 commit（收尾批回填）；最终证据树 = 本波收尾批提交（提交不能包含自身 sha ⇒
  `pending`），由下一批 index 的 `prev_final_evidence_tree` 承接。三术语：BASE / 代码树 / 最终证据树。

## ② 增量

- **W11-03（本波功能主体之一）**：压缩账行由二值 `cache_invalidated=false/true` 改
  `cache_invalidated=partial head_anchor_preserved=true cut_after=4`（断点 = 头锚之后）。
  三处写点（自动 / 手动 / 撤销）同形；`DiagnosticLogSink` 三形态同步；`DiagnosticLogSinkTest`
  补「旧二值形态不再落盘」负控；w55 认领基线 23 → 22（形态归因，见 g2）。
- **W9-03（真机 M9）**：导入 60 条 → 32K 档手动压缩 → 发送；run 成对 settled（activeMs=10505、
  tools=2、cancelled=false）⇒ 尾置 `Role.SYSTEM` 摘要被端点接受（无 400）；`cached=4336(cumulative)`、
  UI 64.5% ⇒ 头锚段前缀缓存仍命中（partial 语义实证）。
- **发现 A**：`applyReasoningStyle` 两个 bool 形态按 `effectiveThinkingMode` 下发（OFF ⇒ false；
  能力位 false ⇒ FOLLOW_PROVIDER、线上字节不变）；`canHardOff` 补两形态。JVM 3 条新用例；
  真机 ⛔vacuous（设备端点全 `reasoningStyle=NONE`），不注入配置制造可达性。
- **真机缺陷**：成功压缩后不清 `errorMessage` ⇒ 已修；两段式复现（128K 失败 → 32K 成功）后错误条消失。
- **W121 外审收口**：P1 锁件勘误（g0 纸假 run id 不回改 W121 锁件，勘误入本波纸）；P2-1
  `select_run()` 死分支修复 + 5 条单测；P2-2 W121 收尾批 CI 实取两行补登；P3-1 `--emit` 40hex 校验。

## ③ 已裁决常量与判据谱系

- `CURRENT_WAVE = 122`；`EXPECTED_TESTS = 1120`（+3：发现 A 2 条 + `canHardOff` 1 条）；
  `RECONCILE_CHECKS = 8`；`RECONCILE_TARGETS = 40`；`RECONCILE_SPEC_SHA` = w122 numbers.json 的指纹
  （pattern + expect_hits 入指纹版，按纸可复算）。
- **判据谱系第九层（W120）延续 + W121 的两个跨层锚沿用**：⑩ 轻量 attestation（执行来源层）与
  仓外真值源（数值/覆盖层）在本波**功能波上首次全量行使**；⑯-d / ⑬ / G24 锚不变。
- **⑩ 轻量形态边界（如实，延续）**：只闭合第 1 层（执行来源）。第 2 层离线面（⑪″）、第 3 层（时间线）、
  第 5 层（⑮ 措辞射程）维持已知边界；第 4 层残余 = asset 与仓内同持写权限者「改仓内 + 替换 asset」
  两次动作（release 审计面可见），⚠️ 不标 ✅。注入点参数在 CI 中未做环境隔离（workflow 属仓内可写文本）
  —— 外审 C P3-1 已登记为已知根，不扩张。
- **真值清单节律**：每波主批推送前 `verify_spec_truth.py --wave <N> --emit --code-tree <主批 sha>` →
  上传 release asset → 两批 CI 各对账；asset 缺失 ⇒ CI 红（fail-closed）。
- **两阶段推送**：主批 + 收尾批。
- **功能波**：本波为 W121 裁决 3 排期后的首波（W9-03 + 发现 A）；MCP 按用户排期 W124、UI 大改 W125
  （MCP 需修则 W126 以上）；本波 MCP ⛔vacuous、UI 大改未动（A–E 未核销）。

## ④ 证据与制品

| 件 | 内容 | 关键值 |
|---|---|---|
| `g0_ci_runs_w122.txt` | 契约㉒ 补登 + 差集正/负控 + W121 收尾批 CI 实取留痕 + P1 勘误 | 正控 rc=0（run_ids=3 unregistered=0）/ 负控 rc=1 |
| `g1_archguard_w122.txt` | arch-guard 全量 | PASS ok=28 vacuous=1 violation=0 fault=0；43754/46000（余 2246） |
| `g2_w55_w122.txt` | w55 写点形态 | rc=0（22/14/11） |
| `g3_fulltest_w122.txt` | fulltest | 1120/0/0/0（skipped=0） |
| `g4_build_w122.txt` | 编译 + APK 身份 | BUILD SUCCESSFUL；APK **71268704** B；`8ffbbf8f…53b0` |
| `g5_device_w122.txt` | 真机回归六项 + M9 + 错误条 + 发现 A 边界 | 六项 ✅；M9 ✅（cached 4336 / 64.5%）；发现 A ⛔vacuous |
| `g6_selftest_w122.txt` | 守卫自测全套（独占） | selftest 52/52 PASS（1712s） |
| `g7_secretgate_w122.txt` | 3b-ext 密钥/路径闸 + 端点名扫描 | 三路 0（scanned=2044）；端点名 2026 / 0 |
| `g9_funcshare_w122.txt` | 功能占比 | 本波 17/51 = 33.3%；累计 78/251 = 31.1% |
| `g10_number_reconcile_w122.txt` | 数字对账 + 十形态自证 | 8 检查 / 40 targets / 0 mismatch |
| `g11_python_tests_w122.txt` | Python 判据单测 | Python 单测 **203** 条（Ran 203 tests OK） |
| `numbers.json` | 8 指标 spec（含 expect_hits） | checks=8 / targets=40 |
| `MANIFEST_w122.txt` | 证据清单 | 由 gen-manifest 生成 |
| `verify_manifests_w122_final.txt` | 终态绿纸 | verify rows=815 |

## ⑤ 外审意见回执

| 外审发现（W121 四份） | 本波处置 | 状态 |
|---|---|---|
| 四源 P1：g0 纸负控假 run id 入纸 ⇒ `--check-runs` rc=1 与 note 矛盾 | 锁件不回改（⑯-d 纪律）+ 勘误入 W122 纸；本波起描述性占位 | ✅ 已收口（历史事实留痕） |
| A P2-1：`attest-selftest.py` 单提交波 NOTE 死分支 | `select_run()` 先判 NOTE 再排除 + 5 条单测 | ✅ |
| A P2-2：仓外真值源缺 CI 实取留痕 | W121 收尾批 job 日志两行补登 g0 纸 | ✅ |
| A P3-1：`--emit` 无 40hex 校验 | 前置校验 + 2 条单测 | ✅ |
| A P3-2：step summary 与机器链无连接（措辞） | 口径登记：summary 为展示、机器链 = API + 日志 | ✅ 登记 |
| A P3-3：绿纸身份形态不一致 | 本波绿纸按 W120 形态（40hex head + commit 行 + flag） | ✅ |
| C P3-1：注入点可在 CI 被改 workflow 指向仓内件 | 已知根登记（不扩张脚本面） | ⚠️ 边界 |
| C P3-3：`parse_selftest_summary` 取首个匹配 | 现役单行输出，保留观察 | ⚠️ 边界 |
| C P3-4：⑮ 证据纸面为设计排除 | 维持 W120 已登记设计 | ✅ 登记 |
| 本波真机：`errorMessage` 残留 | 成功路径清错 + 真机两段式复现 | ✅ |
| 本波：压缩文案「命中为 0」与 partial 冲突 | 文案订正（保留代价警示） | ✅ |
