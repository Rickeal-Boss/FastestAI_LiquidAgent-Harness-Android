# W123 证据索引 — 功能波末波（排期内五问题清零 + W122 外审功能项收口）

> 唯一外审入口。五段形态（① 基线 ② 增量 ③ 已裁决常量与判据谱系 ④ 证据与制品 ⑤ 外审意见回执）。
> 本波一批 = 一套证据链 + 一个台账段（段 97 → 98）+ 一次外审。本波所有「全链零 FAULT」结论均为**声明绑定 + 条件成立时必红（git 可用时）**，不指执行来源验证之外的超额宣称（⑩ 轻量形态只闭合第 1 层）。

base = 02376781b02d7ad42b9a0c45e1c0b70e0acde372
code_tree = 88de689d9856537eef719614203849567ce84650
final_evidence_tree = pending
prev_final_evidence_tree = 02376781b02d7ad42b9a0c45e1c0b70e0acde372

## ① 基线

- BASE（上一批最终证据树）= `02376781b02d7ad42b9a0c45e1c0b70e0acde372`（W122 收尾批真 tip）。
- 契约㉒ 补登：W122 收尾批双 run `49091071261`（Build，五 job 全 success）/ `49091071249`（Secret scan）
  已由本波首笔补入 `docs/w105-dispatch.md` §五（公开 API 实取 completed/success/push，
  `created` 2026-12-13T09:10:00Z）。
- **首推主批 `5e74922` 双 run 红（如实登记）**：红因均为证据纸缺陷（g6 缺逐条 PASS 行 / 绿纸未随批 /
  g7 note 词面字面），代码与 JVM 全绿（本地 fulltest 1136 通过 / 0 失败）；两 run 已登记 w105 §五，不销不掩。
- 代码树 = 收尾批6 `88de689`（**本波唯一 Build 绿提交**：其 attest/⑯-d/spec-truth 全部 NOTE
  或绿 ⇒ CI Build 全绿；attest 按 head=该 sha 查询得绿 run 49126241269 ⇒ 对账通过。
  修复批 f1fa1a6 红run 与全部 8 批 push 的 run 均已如实登记 w105 §五，不销不掩）。
  最终证据树 = 本波收尾批提交（提交不能包含自身 sha ⇒ `pending`），由下一批 index 的
  `prev_final_evidence_tree` 承接。三术语：BASE / 代码树（pending，收尾批回填绿 run 提交）/ 最终证据树。

## ② 增量

- **B7 `skill_create` 根因订正**：journal `run_started` 增 `mode=<ASK|PLAN|AGENT>` 字段（B7 三次
  tools=0 的可诊断性教训入行形态）；真机首跑即定位 `mode=PLAN`（设备默认模式持久化为计划 ⇒ WRITE
  工具被模式收窄出工具面）⇒ W114/W115 三次「端点方差」归因**证伪**；切执行后正控全链通过
  （调用 → 审批卡 → 允许 → `w123-probe/SKILL.md` frontmatter 正确）；工具描述改动作导向。
- **B10 审批等待中停止**：真机 bug = 底栏停止键被审批卡「本会话允许相同调用」**整宽按钮盖住**
  （可点区 [114,1278][966,1422] 与底栏停止键 [870,1284][1014,1428] 同带重叠）⇒ 想停止的自然点按
  **误触发会话级授权**（两次复现：tools=1、技能照常创建）；修复 = 审批卡新增「停止运行」显式动作
  （与底栏停止同一 ViewModel 入口）；复测 `run_settled … tools=0 cancelled=true`、技能未创建、卡清除。
- **注入面排他性**：错位标题双控（零代码）——12 步计划标题与序号错位（index 12 = "six"）；正控
  「titled six」⇒ plan_update 命中 **index 12**（按数字猜必错标 index 6）⇒ 只能来自注入段；
  负控「titled twenty」⇒ tools=0、零状态变更 ⇒ 不再依赖 1/8 概率论证。
- **`PlanStateHolder` 并发窗**：`PlanStateHolderConcurrencyTest` ×2（懒加载竞态：8 线程同起 snapshot +
  慢 persister 扩窗，全员同一非空快照；写写并发：replace/update 交错 + 纯读者全程良构 +
  唯一 IN_PROGRESS + 尾写落盘）。
- **分支单向门**：单层回退落地——`ParentContext`（纯状态机）+ `BranchReturnOps`（编排，从
  ChatViewModel 499/500 顶格外提）+ `SessionIdentityState.restoreParent`（TOCTOU 同纪律）+
  溢出菜单「回到父对话」（`canReturnToParent` 渲染开关）；真机验证分支 → 回退全链 + 一次性语义。
- **W122 外审功能项 F1–F5**：F1 条件清错（`errorAfterCompressSuccess` + 5 条 JVM）；F2 `cut_after`
  取产物实取值（单位 = 气泡序号）；F3 `!= OFF` true 侧表驱动（两 style × 五档，仅 OFF ⇒ false，
  默认档正控）；F4 两处 KDoc 订正；F5 旧二值形态负控补齐 3/3。

## ③ 已裁决常量与判据谱系

- `CURRENT_WAVE = 123`；`EXPECTED_TESTS = 1136`（+16：CompressSuccessErrorClearTest 5 +
  ParentContextTest 7 + 表驱动 1 + journal mode 1 + PlanStateHolder 并发 2）；
  `RECONCILE_CHECKS = 8`；`RECONCILE_TARGETS = 40`；`RECONCILE_SPEC_SHA` = w123 numbers.json 的指纹
  （pattern + expect_hits 入指纹版，按纸可复算）。
- **判据谱系延续**：⑩ 轻量 attestation（执行来源层）与仓外真值源（数值/覆盖层）在本波继续全量行使；
  ⑯-d / ⑬ / G24 锚不变。
- **⑩ 轻量形态边界（如实，延续）**：只闭合第 1 层（执行来源）。第 2 层离线面（⑪″）、第 3 层（时间线）、
  第 5 层（⑮ 措辞射程）维持已知边界；第 4 层残余 = asset 与仓内同持写权限者「改仓内 + 替换 asset」
  两次动作（release 审计面可见），⚠️ 不标 ✅。注入点参数在 CI 中未做环境隔离（workflow 属仓内可写文本）
  —— 已登记为已知根，不扩张。
- **真值清单节律**：每波主批推送前 `verify_spec_truth.py --wave <N> --emit --code-tree <主批 sha>` →
  上传 release asset → 两批 CI 各对账；asset 缺失 ⇒ CI 红（fail-closed）。
- **两阶段推送**：主批 + 收尾批。
- **功能波**：本波为**末波**（排期内五问题全清）；MCP 按用户排期 W124、UI 大改 W125（MCP 需修则
  W126 以上）；本波 MCP ⛔vacuous、UI 大改未动（A–E 未核销）。

## ④ 证据与制品

| 件 | 内容 | 关键值 |
|---|---|---|
| `g0_ci_runs_w123.txt` | 契约㉒ 补登 + 差集正/负控 + W122 收尾批 CI 实取留痕 | 正控 rc=0 / 负控 rc=1 |
| `g1_archguard_w123.txt` | arch-guard 全量 | PASS ok=28 vacuous=1 violation=0 fault=0；43980/46000（余 2020） |
| `g2_w55_w123.txt` | w55 写点形态 | rc=0（22/14/11，认领持平） |
| `g3_fulltest_w123.txt` | fulltest | 1136/0/0/0（skipped=0） |
| `g4_build_w123.txt` | 编译 + APK 身份 | BUILD SUCCESSFUL；APK **71268704** B；`72783a37…13a6af` |
| `g5_device_w123.txt` | 真机五项功能判据 + 回归六项 | B7 ✅ / B10 ✅ / 注入面双控 ✅ / 分支回退 ✅ / 六项 ✅ |
| `g6_selftest_w123.txt` | 守卫自测全套（独占） | selftest 52/52 PASS |
| `g7_secretgate_w123.txt` | 3b-ext 密钥/路径闸 + 端点名扫描 | 三路 0（scanned=2049）；unregistered=0 |
| `g9_funcshare_w123.txt` | 功能占比 | 本波 145/226 = 64.2%；累计 223/477 = 46.8% |
| `g10_number_reconcile_w123.txt` | 数字对账 + 十形态自证 | 8 检查 / 40 targets / 0 mismatch |
| `g11_python_tests_w123.txt` | Python 判据单测 | Python 单测 **203** 条（Ran 203 tests OK） |
| `numbers.json` | 8 指标 spec（含 expect_hits） | checks=8 / targets=40 |
| `MANIFEST_w123.txt` | 证据清单 | 由 gen-manifest 生成 |
| `verify_manifests_w123_final.txt` | 终态绿纸 | verify rows=828 |

## ⑤ 外审意见回执

| 外审发现（W122 四份，功能项） | 本波处置 | 状态 |
|---|---|---|
| A F1（P2）：`errorMessage=null` 无条件全清 + 零 JVM 用例 | 条件清错（`errorAfterCompressSuccess`）+ 5 条 JVM | ✅ |
| A F2（P2）：`cut_after` 用常量非产物实取值 | 两写点取 `headBubbleCount`；单位入 KDoc | ✅ |
| A F3（P2）：`!= OFF` true 侧四分支缺钉 | 表驱动 2 style × 5 档（含默认档正控） | ✅ |
| A F4（P3）：`thinkingMode` 字段 KDoc 矛盾 | KDoc 订正（w46 词面约束下改写） | ✅ |
| A F5（P3）：旧二值形态负控只钉 1/3 | 补齐 3/3 | ✅ |
| A F6/F7/F8（P3 边界观察） | 不扩修、留复查点（与 W122 建议一致） | ⚠️ 登记 |
| B 报告：skill_create 三次不调用（未验证项清单） | 本波根因订正 + 正控 | ✅ |
| B 报告：审批等待停止 / 注入面 / 并发窗 / 分支单向门（未验证项清单） | 本波全清（§②） | ✅ |
| C 报告：注入点边界 / `parse_selftest_summary` / ⑮ 排除 | 维持登记不扩张 | ⚠️ 边界 |
| D 报告：W122 治理层 P2（绿纸形态）+ P3 十三条 | 按用户字面忽略（已告知外审），未处置未代裁 | ⛔ 按指令 |

> 治理层项（D 报告 P2/P3）按用户本波字面「忽略上一次的治理层问题（已告知外审）」处理：
> 不回改锁件、不重生成历史绿纸、不代裁；如外审团队需要该层收口，另立波次呈用户字面。
