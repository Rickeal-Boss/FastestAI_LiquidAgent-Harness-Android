# W124 派单卡 — MCP 真机测试波（W123 四份外审功能项收口）

> **波次定性**：用户字面「读取记忆及上波 handoff……继续 W124；老规矩外审报告（四份 W123 报告），
> 忽略上一次的治理层问题（已告知外审），现在专注于功能改造；还有现在可以进行 MCP 测试（目前
> 两台设备在同一网络下且路由器没有 AP 隔离）；老规矩进行本地功能 adb 调试，老规矩推仓库及 CI
> 构建……收尾契约验收物」。**本波 = MCP 测试波 + 外审功能项收口**：① MCP 真机全链（配置 →
> 工具注册 → 模型调用 → 审批 → 远端执行 → 结果回屏）首次行使；② W123 四份外审指出的 branch
> 编排三处真实窗口（P1-1 落盘失败丢父快照 / P2-1 代次门缺失 + clear 早于 UI / P2-2 连点覆盖）
> 修复 + 编排层 JVM 判据 4 条；③ F2 值来源判据 + undo 实值 + 并发测试加固 + 4 处注释漂移。
> **BASE = `b322eb16094f39db35fd14f6d65a766d2b7ba0e2`**（W123 真 tip；其 `dafdf3d` 终批双 run
> 与 `b322eb1` Secret run 由本波首笔补登）。src/main Kotlin 净增 **+85 行**（功能 55 / KDoc 30），
> `@Test` 1136 → **1142**，Python 单测 **203** 条（持平）。

## 〇、常驻八件表（权威面 = 本表 = 验收物 §二 = 交接 §五 = 台账 W124 段）

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数 46000 冻结（第 3 次也是最后一次扩容） | 绝对硬顶、不结转、触顶只拆不拓 | **44078/46000（余 1922）**；本波净增 +85（功能 55 / KDoc 30）；ChatViewModel / ConversationOps 双 500 顶格通过压注释守住，LINE_CAPS 22 条与 caps 锚未动 |
| 2 | tip run 递归死结 | 执行口径维持；三选项终局待字面 | W123 终批 `dafdf3d` 双 run + 真 tip `b322eb1` Secret run 本波首笔补登（公开 API 实取）；本波 tip 由 W125 首笔补 |
| 3 | 销账三件套 | 呈字面、不代裁 | 维持挂账、零销账（216/53/153/10 零动） |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；本波零新增设备标识/账号字段 |
| 5 | 分支隔离新语义（A5） | 呈字面、不代裁 | 未动；分支修复只堵真实串台窗口，单层/内存态语义不变 |
| 6 | g6 纸 head↔树绑定 | ⑩ attestation + 仓外真值源延续 | 收尾批 CI 全量对账；W123 tip 三行 CI 实取由本波首笔补登 |
| 7 | 方向 2 剩余口径 | 功能波后首波 | 本波 **55/85 = 64.7%** ⚠️；累计 **278/562 = 49.5%** ⚠️（≥70% 周期/截止波/补救仍待字面） |
| 8 | UI 大改放行门禁 | ⛔（A–E 未核销；行位覆盖 ≠ 放行） | 无 UI 大改；MCP 测试与分支修复均非版式重排；W125 仍为 UI 大改波 |

## 一、用户已给字面 → 执行

| 方向项 | 用户字面 | 执行 |
|---|---|---|
| 外审 | 「老规矩外审报告」（四份 W123 报告）「忽略治理层，专注功能改造」 | 功能项全收（§二、§三）；治理层 P2/P3 按字面忽略、不代裁 |
| MCP | 「现在可以进行 MCP 测试（两台设备同一网络、无 AP 隔离）」 | 真机全链（g5）；通道 = adb reverse → loopback（NSC 明文白名单，不为测试放开 G15b） |
| 真机 | 「老规矩本地功能 adb 调试（工作空间编译工具）」 | android-verify-loop：MCP 三部分 + 分支修复复测 + 回归六项（g5） |
| 推送 | 「老规矩推仓库及 CI 构建」 | 两阶段推送 + release `spec-w124` asset（主批前上传） |
| 收尾 | 「收尾契约验收物」 | index 五段 + 三术语（BASE / 代码树 / 最终证据树） |
| 隐私 | 「不截图与回灌截图，不回灌整段 logcat，不回灌凭据/未打码账号字段」 | 零截图；deviceLogTail 3 行过门；43571 行 logcat 不入仓；server 日志只记 method/id/ok |

## 二、W123 外审功能项收口（四份报告合并去重）

| 项 | 外审发现（源码核对成立） | 本波处置 | 判据 |
|---|---|---|---|
| **P1-1** | `branch()` 落盘失败：`resetForNewContext()` 已清空 UI，`parentContext.clear()` 又丢唯一父快照 ⇒ 父对话永久丢失（注释与实况矛盾） | 失败分支用分支前 snapshot 恢复 bubbles/compression/mode，再清链接；迟到完成（代次已变）不写回 | JVM `branchSaveFailureRestoresParentScene`；变异（删恢复块）必红 |
| **P2-1** | `returnToParent()` 成功块无 `isCurrent(generation)` 门（syncPlanMirror 有、气泡面无）；`clear()` 早于 UI 恢复两处 suspend 窗口 ⇒ 串台 / 快照先毁气泡未回 | 成功块入口代次门整块丢弃迟到完成；先恢复 UI 再清链接（同刻收敛）；两处 sync 后移 | JVM `returnToParentRestoresSceneAndClearsLinkAtomically` + `staleReturnCompletionDoesNotWriteParentScene`；变异（去门）必红 |
| **P2-2** | `stash()` 同步置 `canReturn=true` 而 `session.branch()` 异步 ⇒ 连点把 reset 后的空快照覆盖真父 | `switching` 原子互斥门，切换在途重复调用早退，finally 释放 | JVM `reBranchWhileSwitchingKeepsRealParentSnapshot` |
| **P2-3** | 编排层零 JVM 判据（只 ParentContext 纯状态机 7 条） | session/ops 收窄成 `BranchSessionPort`/`BranchOpsPort`，替身驱动整条编排；4 条用例 + 3 组变异全红 | `BranchReturnOpsTest` 4 条 |
| **次要** | `newConversation()` 在 rotate 落盘前 `clearParentLink()` ⇒ rotate 失败失去唯一回退机会 | 移入 rotate 成功分支（与 restoreParent 同语义） | 代码 diff + 真机分支复测 |
| **F2 残余** | `cut_after` 声称 JVM 承重但 M7 变异（回退常量）全绿；undo 路径仍用全局常量 | 抽 `cutAfterOf(outcome)` 纯函数为三写点唯一值源；undo 清指针前读实值 | `ManualCompressTest` 2 条；变异（回退常量 4）必红 |
| **并发** | 写写判据对锁不敏感（M8）+ 全 PENDING 也绿 | ready 等齐 8 写 + 1 读；补「终态至少一步非 PENDING」必红断言 | `PlanStateHolderConcurrencyTest` |
| **注释漂移** | 4 处（DiagnosticLogSink K = 常量 / ChatViewModel 净减行 / BranchReturnOps 499/500 / 并发测试 4 写者） | 逐处订正为实况 | w46 + 人工 diff |

## 三、判据（机器输出，证据入 `evidence/raw/w124/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；**44078/46000（余 1922）** | `g1` |
| fulltest | **1142/0/0/0**（EXPECTED_TESTS '1142' 同笔） | `g3` |
| selftest | **52/52 PASS**（独占） | `g6` |
| 编译 | BUILD SUCCESSFUL；APK **71268704** B；`f268d8af…e228c3` | `g4` |
| w55 / w46 | 22 认领持平；三路 0（scanned=2086） | `g2` / `g7` |
| verify-manifests | verify rows=842（rc=0） |
| verify / 对账 / Python | verify rows 见收尾绿纸；8/40/0/0；**203** | 绿纸 / `g10` / `g11` |
| 功能占比 | 本波 55/85 = 64.7% ⚠️；累计 278/562 = 49.5% ⚠️ | `g9` |
| Python 单测口径 | Python 单测 203 条（持平） | `g11` |
| 真机 MCP | 测试连接 ok:2 tools → 工具页 16/16 → 模型调用 → 审批 → tools/call → 输出回屏，全链 ✅ | `g5` |

## 四、未行使与边界（如实）

- MCP 失败码分类（401 / timeout / blocked_unsafe_url）本波未行使 ⇒ ⛔vacuous；
  tool 输出截断（>16K）未构造 ⇒ ⛔vacuous；不写成已验证。
- 分支落盘失败真机注入不可构造 ⇒ 由 JVM 替身判据承重；写写并发真机无构造路径 ⇒ ⛔vacuous。
- B7 弱提示词自发调用 / B10 底栏几何未改版式（W125）/ F1·F2 真机压缩 run 未做 —— 沿 W123 残余，本波未扩修。
- W123 治理层 P2/P3 按用户字面忽略，未处置、未代裁。
- ≥70% 累计核算周期 / 截止波 / 补救 —— 待用户字面，不代裁。
- 隐私历史重写、销账三件套、A5、policy.yaml 格式等挂账维持 OPEN。

## 五、守恒

- 零新增 G 编号 / CI job / Gradle 模块 / 挂账号；台账状态列零动；零销账；段 98 → 99。
- `LINE_CAPS` 22 条与 caps 锚 `294e1578` 未动；`TOTAL_LINE_CAP=46000` 未动。
- `MANIFEST_w105–w123` 锁件不回改（w105 §五只在表尾追加三行补登，属事实补录）。
- 隐私：不截图；deviceLogTail 3 行过门；整段 logcat 43571 行未回灌；端点 / 型号 / 序列号 /
  凭据 / 本机路径 / conversationId / sandboxId 复述值不入证据；PAT 只活在 shell 一次性。
