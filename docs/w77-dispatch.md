# W77 派单与分歧裁决 — 授权边界 / 取消语义 / 资源上限

> 基线 `main c0e572c`。输入四份审查件（W76 挂账分析、W76 核验、W73–W76 四波增量、独立源码审查）。
> 本件只记录**裁决与执行范围**；结果与证据见 `docs/analysis/w77-acceptance.md`、`docs/handoff-20261201-wave77.md`。
> 隐私：不含凭据、端点标识、设备序列/型号、本机绝对路径与会话历史。

## 一、先裁决两份旧审查的冲突

| 争点 | 裁决 | 依据与处置 |
|---|---|---|
| W76 verify 终态写 278/277，绿纸 282/281 | **成立（P1，记录口径）** | 本环境实跑 `verify-manifests.py` = 18 份 / 282 行 / ok 281 / selfref 1 / rc=0。278/277 对应 W76 清单 11 件时点；改 handoff 与验收物为终态，并并列时点。历史绿纸字节不动。 |
| 台账指向「W76 段提交号对照表」但段内无表 | **成立（P1，真值源悬空）** | 把 `docs/w76-dispatch.md` 裁 2 的五套号表复制进 W76 段，标题明确为「W75 各纸提交号对照表」。 |
| 另一报告判「W76 无 P0/P1」 | **不冲突** | 它审查的是 W76 自身工具/记录改动；本波 W77 新报告审查的是更早的 Kotlin 生命周期与授权路径。两种结论射程不同，不相加也不互相否定。 |
| 台账「P2 六条」/「六次 run、34→46」 | **成立（P3 标签失准）** | 改「七条」与「七次 run、34→48」；`device_probe_w76.txt` 的 §3 内部 runId 计数不齐只在台账注记，不改已锚定证据字节。 |

## 二、新报告 F01–F09 逐条裁决

| 编号 | 裁决 | 本波动作 |
|---|---|---|
| F-01 跨对话审批回调缺代次门 | **成立（P1）** | 新增 `ApprovalGenerationGate`：运行代次、停止态、当前卡归属集中判定；旧回调一律取消。`newConversation` 清旧授权表并换新实例，旧 run 捕获旧实例，迟到 `AllowForSession` 无法污染新会话。`stop` 清当前卡与 pending 句柄。 |
| F-02 响应读取无界 | **部分成立（P1）** | LLM 错误体改为读取时限长；SSE 单帧上限 1 MiB；MCP body 读取上限 2 MiB，超限返回 413 + `response_too_large`。MCP 端到端仍不测（用户指令），标 ⚠️。JSON 深度/长度与外部服务器矩阵不在本波。 |
| F-03 工具面快照只覆盖预算 | **成立（P1）** | `GenerationRound` 请求体改用 `ContextBudget.toolSpecsFor(ctx)`，wire/预算/指纹同源；新增 `AgentRunner` 级 mutator 测试证明第二轮 wire 不包含 run 中途注册的工具。注册复合原子与 MCP refresh 原子替换仍属 MCP 面，本波不做。 |
| F-04 memory 写/删免审批 | **成立（P1）** | `memory_write` / `memory_delete` 标 `requiresConfirmation`（删除另标 `dangerous`）；`memory_search` 保持只读免审批。行为测试走真实 `ToolCallExecutor`，拒绝后存储零变化。来源标记、撤销与不可信数据标注延后。 |
| F-05 MCP enabled/token 语义 | **成立但不做（P2）** | 用户明令 MCP 暂不测试；且 token 属 W3-04 持久化面。仅作理论记录，不写已验证。 |
| F-06 runOnce 前置装配在 try 外 | **成立（P2）** | 从 `activeEndpoint` 起全部纳入 `try/catch/finally`；取消原样透传，其他异常收敛 `isStreaming` 并给固定 ASCII 错误码（UI 映射中文）。 |
| F-07 引擎 stop 无法取消响应头前请求 | **成立（P2）** | 传输层暴露 `onCallCreated` 取消句柄；引擎在 `execute()` 前登记，`stop()` 与 collect 取消都主动 cancel。JDK 裸 socket 端到端测试覆盖两条路径。 |
| F-08 剪贴板开关未接线 | **成立但延后（P2）** | 涉及设置页接线与默认值方向（登记在 W6-05/W9-07）；本波不改默认隐私策略，不代裁。 |
| F-09 lint 非硬门禁 / C locale 偶发 | **门禁件成立（P1 事实）** | baseline 已存在且为空 `<issues>`，把 `abortOnError` 翻为 true，Lint job 的 success 才代表新增 error 为零；arch-guard job 的 `env` 固定 `LC_ALL=C.UTF-8`，不改 G20 逻辑、不新增 job。 |

## 三、明确未做（不得写成通过）

- MCP 端到端 / 多服务器矩阵、MCP token Keystore（W3-04/W5 域）：**未行使**，仅理论核验。
- 1M 满窗真压：R4 永久边界，不写通过。
- doze 强杀 / 前台服务路径 (b)：维持关账。
- 工具注册复合原子、MCP refresh 原子替换、审批后工具版本重验：本波未改，属 MCP 工具面后续。
- 剪贴板开关、记忆来源标记/撤销、旧 finally 独立 Job 取消清理：未改。
- `core-design` G10 顶格口径、W16-03 / W24-01 销账：**不代裁**，状态不动。

## 四、判据纪律

1. 每条新增行为必须有独立必红变异；不能只靠正控的，在验收物如实标「仅正控/仅静态」。
2. 既有历史证据件字节不动；订正走文档，锚点仍按原 git blob 复核。
3. 真机结果先于推仓；UI 判据以 journal / 日志 / 数值 / 逐字回声为准，不以「没崩」代替通过。
4. 本波不销账、不新增挂账号、不调 `LINE_CAPS` / `TOTAL_LINE_CAP` / 模块数。
