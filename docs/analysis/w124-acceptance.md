# W124 验收物 — MCP 真机测试波（W123 四份外审功能项收口）

## 一、功能验收（本波主体）

| 项 | 判据 | 结论 |
|---|---|---|
| MCP ① 测试连接 | 设置页新增 server → 「测试连接」上屏 `ok: 2 tools`；server 日志 `server/discover`(-32601)→`initialize`→`notifications/initialized`→`tools/list` | ✅ 先探后降真机行使 |
| MCP ② 工具注册 | 保存 + 冷启 → 工具页 14→**16/16**；journal rev 14→16 | ✅ |
| MCP ③ 模型调用全链 | AGENT 模式题面要求调 echo → 审批卡「允许一次」→ `tools/call id=4 ok=True` → journal `tools=1` → 输出 `W124_MCP_ECHO:<值>` 逐字回屏 | ✅ 全链闭合 |
| P1-1 落盘失败丢父快照 | `BranchReturnOpsTest.branchSaveFailureRestoresParentScene`；变异（删恢复块）必红 | ✅ |
| P2-1 代次门 + clear 时机 | 2 条（成功收敛 / 迟到完成丢弃）；变异（去门）必红 | ✅ |
| P2-2 连点覆盖 | `reBranchWhileSwitchingKeepsRealParentSnapshot`（in-flight 互斥） | ✅ |
| P2-3 编排零判据 | 端口接口 2 个 + 4 条用例（原 0）；3 组变异全红 | ✅ |
| F2 值来源 + undo 实值 | `cutAfterOf(outcome)` 唯一源 + undo 清指针前读实值；`ManualCompressTest` 2 条；变异（常量 4）必红 | ✅ |
| 并发测试加固 | ready 等齐 9 线程 + 「至少一步非 PENDING」必红钉 | ✅ |
| 新对话 clear 时机 | 移入 rotate 成功分支；真机分支复测通过 | ✅ |
| 注释漂移 4 处 | 逐处订正为实况 | ✅ |

## 二、常驻八件表（权威面 = 派单卡 §〇 = 本表 = 交接 §五 = 台账 W124 段）

| # | 事项 | 终态 |
|---|---|---|
| 1 | 行数 46000 冻结 | 44078/46000（余 1922），+85（功能 55 / KDoc 30） |
| 2 | tip run 递归 | W123 三 run 本波首笔补登；本波 tip 归 W125 |
| 3 | 销账三件套 | 零销账（216/53/153/10） |
| 4 | 隐私历史重写 | 待裁、未动 |
| 5 | 分支隔离新语义 | 待字面、未动 |
| 6 | g6 head↔树绑定 | ⑩ + 仓外真值源延续，收尾批对账 |
| 7 | 功能占比 | 本波 55/85 = 64.7% ⚠️；累计 278/562 = 49.5% ⚠️ |
| 8 | UI 大改门禁 | ⛔ 未放行，W125 |

## 三、闸门（机器输出）

| 闸 | 值 |
|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0（29 条，22 模块，caps 锚 294e1578） |
| fulltest | **1142/0/0/0**（= EXPECTED_TESTS '1142'） |
| selftest | **52/52 PASS**（独占） |
| 编译 / APK | BUILD SUCCESSFUL；APK **71268704** B；sha256 `f268d8af…e228c3`；装机逐字节一致 |
| w55 | rc=0（22 认领 / 14 样本 / 11 哨兵） |
| w46 + 端点名 | 三路 0（scanned=2086） |
| verify-manifests | verify rows=842（rc=0，收尾绿纸） |
| number-reconcile | 8/40/0/0 |
| Python 单测 | **203** OK |

## 四、真机判据明细（g5 摘要）

| 项 | 关键证据 | 判定 |
|---|---|---|
| MCP 测试连接 | `ok: 2 tools` + server 四步协议日志 | ✅ |
| MCP 工具注册 | 工具页 16/16 + journal rev=16 | ✅ |
| MCP 调用全链 | 审批卡 → tools/call → W124_MCP_ECHO 回屏 | ✅ |
| 分支回退复测 | 分支空态 → 菜单 → 父气泡逐字回屏 → 菜单消失 | ✅ |
| 回归六项 | 冷启 / 工具页 / 沙箱页 / journal 480 行 0 孤儿 / 装机 sha / 无 FATAL | ✅ |

## 五、未行使与边界（如实）

- MCP 失败码分类（401 / timeout / blocked_unsafe_url）与 tool 输出截断（>16K）⛔vacuous。
- 分支落盘失败真机注入不可构造 ⇒ JVM 替身判据承重；写写并发真机面 ⛔vacuous。
- B7 弱提示词自发调用 / B10 底栏几何未改（W125）/ F1·F2 真机压缩 run 未做 —— 沿 W123 残余。
- W123 治理层 P2/P3 按用户字面忽略；≥70% 累计口径待用户字面，不代裁。
