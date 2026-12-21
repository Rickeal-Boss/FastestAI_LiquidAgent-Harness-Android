# W124 证据索引 — MCP 真机测试波（W123 四份外审功能项收口）

> 唯一外审入口。五段形态（① 基线 ② 增量 ③ 已裁决常量与判据谱系 ④ 证据与制品 ⑤ 外审意见回执）。
> 本波一批 = 一套证据链 + 一个台账段（98 → 99）+ 一次外审。本波所有「全链零 FAULT」结论均为**声明绑定
> + 条件成立时必红（git 可用时）**，不指执行来源验证之外的超额宣称（⑩ 轻量形态只闭合第 1 层）。

base = b322eb16094f39db35fd14f6d65a766d2b7ba0e2
code_tree = pending
final_evidence_tree = pending
prev_final_evidence_tree = b322eb16094f39db35fd14f6d65a766d2b7ba0e2

## ① 基线

- BASE（上一批真 tip）= `b322eb16094f39db35fd14f6d65a766d2b7ba0e2`（W123 终批后的验收物补三术语提交）。
- 契约㉒ 首笔补登（公开 API 实取 completed/success/push）：W123 终批 `dafdf3d` 双 run
  `49129371313`（Build）/ `49129371266`（Secret scan），W123 真 tip `b322eb1` Secret run
  `49130442901`（纯 docs ⇒ 仅 Secret 单行，paths-ignore 既定口径），均入 w105 §五；
  g0 差集正控 rc=0（run_ids=5 unregistered=0）、负控 rc=1（unregistered=1）。
- **承接链（⑯-c）**：本波 `prev_final_evidence_tree` = BASE = `b322eb16094f39db35fd14f6d65a766d2b7ba0e2`
  （W123 真 tip；其 Secret run `49130442901` 已在 w105 §五登记，公开 API 实取 head_sha 全 40 位）。
  W123 更早的最终证据树 `b716ea3b639aeec83f78eac1ef3f5a2eb0ea6e43`（收尾批8）的双 run 同已在册。
- 三术语：BASE / 代码树（主批 commit，收尾批回填）/ 最终证据树（收尾批 commit，由下一波承接）。

## ② 增量

- **MCP 真机全链（本波主体）**：设置页新增 server → 「测试连接」`ok: 2 tools`（server 日志实锤
  `server/discover` -32601 → `initialize` 降级 → `notifications/initialized` → `tools/list`）→ 保存 +
  冷启 ⇒ 工具页 14→16（journal rev 14→16）→ AGENT 模式题面要求调 `mcp__w124probe__echo` ⇒
  审批卡 → 允许一次 ⇒ `tools/call id=4 ok=True` → journal `tools=1` → 输出 `W124_MCP_ECHO:<值>`
  逐字回屏。通道 = `adb reverse` → loopback（NSC 明文白名单；G15b 不为测试放开）。
- **W123 外审 P1-1**：`branch()` 落盘失败恢复父现场（分支前 snapshot 的 bubbles/compression/mode），
  迟到完成不写回；`BranchReturnOpsTest.branchSaveFailureRestoresParentScene` + 变异必红。
- **P2-1**：`returnToParent()` 成功块入口 `isCurrent(generation)` 整块丢弃迟到完成；先恢复 UI 再清
  链接（同刻收敛）；两条用例 + 变异必红。同源次要：`newConversation()` 的 clearParentLink 移入
  rotate 成功分支。
- **P2-2**：`switching` 原子互斥门，切换在途重复 branch 早退（防 reset 后空白快照覆盖真父）。
- **P2-3**：`BranchSessionPort` / `BranchOpsPort` 窄端口（替身可测，不依赖 AppContainer）+
  `BranchReturnOpsTest` 4 条（原编排层 0 条）。
- **F2 残余 + 并发**：`cutAfterOf(outcome)` 为三写点唯一值源 + undo 清指针前读实值
  （`ManualCompressTest` 2 条、变异必红）；并发测试 ready 等齐 9 线程 + 「至少一步非 PENDING」。
- **注释漂移 4 处**：DiagnosticLogSink / ChatViewModel / BranchReturnOps / 并发测试逐处订正为实况。

## ③ 已裁决常量与判据谱系

- `CURRENT_WAVE = 124`；`EXPECTED_TESTS = 1142`（1136 + 编排 4 + F2 2）；`RECONCILE_CHECKS = 8`；
  `RECONCILE_TARGETS = 40`；覆盖面指纹常量 = w124 numbers.json 指纹（pattern + expect_hits
  入指纹版，按纸可复算）；`build.yml` 同常量随波 bump。
- **判据谱系延续**：⑩ 轻量 attestation（执行来源层）与仓外真值源（数值/覆盖层）继续全量行使；
  ⑯-d / ⑬ / G24 锚不变。
- **⑩ 轻量形态边界（如实，延续）**：只闭合第 1 层（执行来源）。第 2 层离线面（⑪″）、第 3 层
  （时间线）、第 5 层（⑮ 措辞射程）维持已知边界；第 4 层残余 = asset 与仓内同持写权限者两次动作
  —— 已登记为已知根，不扩张。注入点参数在 CI 中未做环境隔离（workflow 属仓内可写文本）。
- **真值清单节律**：每波主批推送前 `verify_spec_truth.py --wave <N> --emit --code-tree <主批 sha>`
  → 上传 release `spec-w<N>` → 各批 CI 各对账一次（修复批零代码变更 ⇒ asset 不重发）。

**对账锚（供 number-reconcile 转录；数字源 = 各 g 纸）**：全仓 44078/46000；
fulltest 1142/0/0/0；selftest 52/52 PASS；三路 0（scanned=2086）；verify rows=842；
APK **71268704** B；Python 单测 **203** 条；累计 278/562 = 49.5%。

## ④ 证据与制品

| 件 | 内容 |
|---|---|
| `g0_ci_runs_w124.txt` | W123 tip 三 run 补登 + 差集正/负控（含实测 rc） |
| `g1_archguard_w124.txt` | 架构守卫 28/1/0/0（行数见对账锚） |
| `g2_w55_w124.txt` | 写点形态 22/14/11 |
| `g3_fulltest_w124.txt` | 全量单测 1142/0/0/0 |
| `g4_build_w124.txt` | APK 71268704 B / f268d8af… |
| `g5_device_w124.txt` | MCP 全链 + 分支复测 + 回归六项 + deviceLogTail 3 行（过门） |
| `g6_selftest_w124.txt` | 守卫自测 52/52（独占） |
| `g7_secretgate_w124.txt` | 三路 0，scanned=2086 |
| `g9_funcshare_w124.txt` | 功能占比 55/85、累计 278/562 |
| `g10_number_reconcile_w124.txt` | 数字对账 8/40/0/0 |
| `g11_python_tests_w124.txt` | Python 单测 203 |
| `verify_manifests_w124_final.txt` | MANIFEST 复算 rc=0 |
| `numbers.json` / `MANIFEST_w124.txt` | 数字对账 spec / 证据清单 |

## ⑤ 外审意见回执

- 外审入口 = 本 index；治理层按用户字面忽略（已告知外审），不代裁。
- MCP 失败码分类 / 输出截断 ⛔vacuous；分支落盘失败真机面由 JVM 替身承重，均如实标注。
- ≥70% 累计核算周期 / 截止波 / 补救待用户字面，不代裁。
- 本波自身 tip run 由 W125 首笔按契约㉒ 补登记。
