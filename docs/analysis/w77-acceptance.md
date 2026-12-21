# W77 验收物 — 授权边界 / 取消语义 / 资源上限

> 基线 `c0e572c`；唯一代码提交 `ff57795eb972d4061a101a72805fc169ea980541`。四态口径：✅ 成立并已闭合 / ⚠️ 部分成立 / ⛔ 未行使 / ⛔vacuous 仅静态。
> 隐私：本文与 W77 证据件不含端点标识、模型名、provider、URL、凭据、设备序列号或本机路径。

## 1. 外审分歧裁决

| 争点 | 裁决 | 结果 |
|---|---|---|
| W76 verify 终态 278/277 vs 绿纸 282/281 | P1 成立 | 两处文档改 282/281，并保留 278/277、281/280 时点说明；历史证据字节不动。 |
| W76 台账提交号表悬空 | P1 成立 | 表复制进 W76 段并正名「W75 各纸提交号对照表」，`1af933…` 标为 W75 终态/W76 基线，不冒充 W76 提交。 |
| 另一报告判 W76 无 P0/P1 | 不冲突 | 射程不同：一个审 W76 记录，一个审 W77 新代码；不相加、不互相否定。 |
| W76 P3 标签（六条/六次/34→46） | P3 成立 | 改七条、七次、34→48。 |

## 2. F01–F09 结果

| ID | 四态 | 本波处置 |
|---|---|---|
| F01 跨对话审批 | ✅ | `ApprovalGenerationGate` 代次门 + 当前卡归属；UI 三键回传 `(generation, callId)`；`newConversation` 清旧表并换新实例；旧 run 启动时捕获旧实例。 |
| F02 响应读取无界 | ⚠️ | LLM 错误体限长、SSE 单帧 1 MiB、MCP body 2 MiB；MCP 端到端未行使，JSON 长度/深度未做。 |
| F03 工具面快照 | ⚠️ | wire 请求改 `toolSpecsFor(ctx)` 并有 runner 级必红测试；注册原子化、refresh 原子替换、审批后重验未做。 |
| F04 memory 写删审批 | ✅ | 两工具 `requiresConfirmation=true`，删除另标 `dangerous`；搜索仍只读免审批；JVM 行为测试走真实 `ToolCallExecutor`。 |
| F05 MCP enabled/token | ⛔ | 用户明令 MCP 端到端不测；token 持久化属 W3-04，未改。 |
| F06 runOnce 前置异常 | ✅ | 全生命周期 try/catch/finally；取消透传，其他异常收敛 UI 并给固定 ASCII 码；首个早退也进 finally。 |
| F07 stop 连接前窗口 | ✅ | 传输层 `onCallCreated`；引擎 watcher 覆盖「建连 + 整段读流」；`stop()` 与 collect 取消均主动打断；响应头前后各有裸 socket 测试。 |
| F08 剪贴板开关 | ⛔ | 默认策略改动属方向变更，维持 W6-05/W9-07 OPEN。 |
| F09 lint / locale | ✅ | `abortOnError=true`；负控 1 error ⇒ rc=1、正控 0 error/46 warning ⇒ rc=0；arch job 固定 `LC_ALL=C.UTF-8`，不改 G20 逻辑。 |

## 3. 代码与测试

- 新增行为：审批代次门（6 用例）、记忆审批（3）、wire 快照（1）、响应头前取消（3）、有界读取（2）、SSE 帧上限（2）、空闲 cancel 不杀新 run（1）；严格 `@Test` **929 → 951**，`EXPECTED_TESTS=951`。
- 六组独立必红变异全部 rc=1 且还原后 sha256 相等：`evidence/raw/w77/mutation_*`。审批代次、memory 确认、wire 快照、SSE 上限、stop 打断、读取上限各有独立变异。
- 终态一致性汇总：`tests=951, lines=40040, core-design=12600, verify=306, apk-sha256=1c61981aab09695332022d408f5d8f169411dbef55c5fd1696de24a4617fc1a4`；数据源同为 `evidence/raw/w77/`。
- 仅正控/静态项：ChatViewModel 级 UI 取消无法在无 Robolectric/Hilt 条件下实例化，标 ⛔vacuous；MCP 413 与 UI 旧卡点击仅静态 + 真机间接覆盖。

## 4. 闸门

| 闸门 | 结果 |
|---|---|
| fulltest | **951 tests / 0 failures / 0 errors / 0 skipped**，15 模块有结果（core-overlay 无测试源集既定口径）。 |
| arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 **40040**/42500；core-design **12600**/12600；core-agent 6410/6500；feature-chat 3474/3520；G12 AgentRunner 198/200。 |
| arch-guard-selftest | **31/31 PASS**（326s，`TMPDIR` 指向工作区临时目录）。 |
| Python unittest | **15/15 rc=0**（不占 `EXPECTED_TESTS`）。 |
| 3b-ext | tracked/untracked/ignored 三路均 0 命中，rc=0。 |
| lint | baseline 空 `<issues>`；负控 rc=1（1 error），正控 rc=0（0 error / 46 warning）。 |

## 5. 出包与真机

- DET-1：连续两次删除 APK 重编，sha256 同为 `1c61981aab09695332022d408f5d8f169411dbef55c5fd1696de24a4617fc1a4`，**68,542,138 B**。
- DET-2：`pm path` → `adb exec-out run-as … cat base.apk`，装机包 sha256 与上值逐字节一致。
- 端点 A：逐字 `W77PONG`（1.8k in / 49 out）。
- 端点 B：逐字 `W77NANO`（1.8k in / 72 out）。端点 C/D 本波未行使，不写通过。
- F04 真机：显式要求 memory_write 后审批卡出现（允许一次/拒绝/本会话允许三键齐全）；待决时点「新对话」后 UI 卡片计数 0。
- F07/F06 真机：长输出 run 中「停止」后按钮恢复发送态；journal 该 run `cancelled=true`。
- journal：终态 62 行；W77 六对 started/settled（无孤儿），其中两次 `cancelled=true` 对应新对话与停止。
- 截图：`dev_w77_echo_a_masked.png`、`dev_w77_memory_approval_masked.png`、`dev_w77_echo_b_masked.png`、`dev_w77_stop_masked.png`，应用栏 `y=125..330` 纯色打码，带外差分 0；PNG 1080×2400。

## 6. 明确未做 / 不写成通过

- MCP 端到端与 token Keystore、外部服务器矩阵；1M 满窗真压；doze 路径 (b)。
- 工具注册原子化、refresh 原子替换、审批后工具身份重验。
- 剪贴板默认值与设置页接线；记忆来源标记/撤销。
- SSE `feed()` 自定义极大上限下的分帧计数边界、`BoundedRead` 的 `Int.MAX_VALUE` 增长边界，挂 W78。
- `W16-03`、`W24-01`、`W6-05`、`W9-07`、`W3-04` 全部维持 OPEN，不销账；`core-design` 顶格不动。

## 7. CI 四字段

- push `c0e572c..670fbb0`（三笔，含唯一代码提交 `ff57795`）；run `head_sha=670fbb0c91557f81b009794ebb6b6c719968ac9b`。
- Secret scan `46675723004` / `completed` / `success` / `push`；Build `46675723188` / `completed` / `success` / `push`。
- 6/6 check success：Assemble Debug (JDK 21) / Unit tests / Arch guard (26 guards + mutation selftest) / Lint (baseline gate) / Secret scan (gitleaks + trufflehog) ×2。
- curl 直连公开 API 实取；回填批 run 按 W29 只声明存在、不作锚。
