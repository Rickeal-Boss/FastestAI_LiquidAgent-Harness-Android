# W97 派单卡 — 上下文压缩 + 缓存命中改善（默认 fail-closed）

> 基线 `main 5fffeb7`（W96 批B tip）。本波按总裁 me.txt 五条裁决推进；裁决全文与回源核实见 `docs/analysis/w97-adjudication.md`。
> 不开功能车、不调上限、零销账、不触发 `release.yml`。判定四态 ✅/⚠️/⛔/⛔vacuous。

## 〇、总裁五条裁决 → 落地

| 裁 | 字面要点 | 本波落地 | 状态 |
|---|---|---|---|
| 1 | 诊断采纳为动 .kt 前事实基线；不改状态列 | 作事实基线（adjudication §一） | ✅ |
| 2 | 四判定可选开关；全过复用/任一失败回落冷请求+ASCII reason；落点限 `ContextBudget.prepare()` L2 摘要；会话级恒冷；不复制 system/tools 快照 | `EngineBackedSummarizer` 四判定门 + `summary cache=…`；`ContextBudget` ①②④ | ✅ 默认 fail-closed |
| 3 | 路线不整包授权；§九 7 项采纳；SYSTEM→USER W99；手动 B+ 受 `compressContext` 约束；判定①=显式配置默认 false + 端点管理可开；D12 重启持久化本波；host progress W99；「从上一份 summary 接续」+ undo W99 | 判定①字段已落；其余 W99/后续 | ⚠️ 部分 |
| 4 | 先修清单成表；core-context 拆包=第 0 车不可选前置、先拆后改；W16-03 维持 OPEN；LINE_CAPS/TOTAL 42500 不动 | core-context 拆包列**下一波前置**（本波不动结构） | ⓓ 部分 |
| 5 | 载体=台账段+派单卡；零 W数字-数字；不写 row-annotation-exempt；216/53/153/10 零动；@Test 998；发版 W100 | 本波收尾按此 | ✅ |

## 一、代码（默认-off，零行为变更）

| 文件 | 改动 | 判别 |
|---|---|---|
| `RemoteEndpoint.kt` | `supportsImplicitPrefixCache=false`（判定①） | 默认 fail-closed |
| `EngineBackedSummarizer.kt` | 四判定门 + `summary cache=reuse/cold reason=<ascii>` + `buildInstruction(focus)` | reuse/cold 双分支单测必红 |
| `ContextBudget.kt` | `summarizerFactory(reusePrefix)` + `activeCompressor` ①②④ | 默认冷 |
| 3 测试文件 | 扩双分支断言 + 修 lambda 签名 | @Test 998 守恒 |

## 二、两份外审报告裁决（三条 P1 全采纳）

| # | 报告 P1 | 裁决 | 本波 |
|---|---|---|---|
| P1-1 | carrier 判据终态走 NO_IDS 空分支 | ✅ 采纳 | 转后续波（裁5 本波走 NO_IDS） |
| P1-2 | g6 证据件回灌本机路径 | ✅ 采纳 | 转后续波（本波证据件已脱敏） |
| P1-3 | 批B tip `47541943995` 未登记 | ✅ 采纳 | **本波补 §七表内行** |

## 三、边界与未做（如实）

- 默认 `supportsImplicitPrefixCache=false` ⇒ 恒冷请求 ⇒ 与 W96 行为逐字节一致。
- 真机 L2 未触发（1M 档 + 工具截断，上下文峰值 ~25k token < 触发线）；L2 cache 路径由 JVM 998 单测断言。
- 内核级 400 自愈 device 侧 0 命中（未触发≠通过，R4 永久边界）；MCP ⛔vacuous；1M R4；4B / 第三方端点不测。
- 截图 / 整段 logcat / 凭据 / 端点标识 / 账号字段零回灌（deviceLogTail 过脱敏门 rc=0）。
- core-context 拆包 / 端点管理 UI / D12 / host progress / SYSTEM→USER / undo 重定义 / 常驻校验 / g6 内容自扫 / check-anchors 终态 / P2 五项 —— 按裁决转后续波/ⓓ，本波不落。

## 四、ⓓ 待字面（沿用 W96 裁决，本波不翻案）

W22-03（W97 / 维持并列）｜沙箱 per-session（W97 / 维持 per-run）｜⑤ 会话管理（W97 / 维持现状）｜`actions: read`（W97 / 保留最小权限）—— 四件到点值均为「维持」，销账权在用户；本波不翻案。