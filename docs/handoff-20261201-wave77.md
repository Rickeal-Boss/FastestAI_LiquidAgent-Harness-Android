# W77 交接 — 授权边界 / 取消语义 / 资源上限

> 基线 `main c0e572c`；唯一代码提交 `ff57795eb972d4061a101a72805fc169ea980541`（后续记录批不改代码）；现役仓 `harness-v2`。本波按用户要求先裁决四份审查分歧，再落真实代码与判据。
> 交付判据以代码提交 + 双 run 为锚，记录批只作回填；不硬写「最终 tip」sha。

## 一、用户指令履行

1. 四份报告逐条裁决：W76 两条 P1 记录错、三条 P3 计数错已订正；新报告 F01–F09 按射程裁决。
2. 本地 UI/功能测试：fulltest 951/0/0/0；真机 A/B 端点逐字回声、审批卡、待决新对话清卡、停止收敛。
3. CI 构建：以推仓后的公开 API 四字段为唯一判据，结果回填本文件 §七。
4. 用户资源：复用设备上已有端点配置；密钥未回灌、未入仓、未在证据中回显。

## 二、裁决摘要

- W76 verify 终态 = `18 份 / 282 行 / 281 可校验 / 1 自指 / 0 BAD / 0 FAULT / rc=0`；278/277、281/280 均为中间态。
- W76 悬空表已补入真值源并正名为「W75 各纸提交号对照表」；`1af933…` 是 W76 基线头，不是 W76 代码提交。
- F01/F04 是审批安全边界，按 P1 处理；F03/F02 部分闭合；F05/F08/F09 按用户边界延后或仅做门禁事实修复。
- 详情见 `docs/w77-dispatch.md` 与 `docs/analysis/w77-acceptance.md`。

## 三、代码变更

| 面 | 变更 | 判据 |
|---|---|---|
| 审批归属 | 新增 `ApprovalGenerationGate`；UI 三键携带 `(generation, callId)`；`newConversation` 清旧表并换新实例；旧 run 捕获旧实例 | 6 条 gate 单测 + 真机待决卡清卡 |
| memory | `memory_write` / `memory_delete` 强制审批；删除标 `dangerous`；搜索免审批 | 3 条 `MemoryToolsApprovalTest` 走真实 `ToolCallExecutor` |
| 工具面 | `GenerationRound` wire 用 run 内快照 | `GenerationWireSnapshotTest` 第二轮 wire 不含中途注册工具 |
| 生命周期 | `runOnce` 全生命周期 try/catch/finally；首个早退也进 finally；固定 ASCII 错误码 + 中文 UI 文案 | 静态 + 真机 stop；ViewModel 级无 Robolectric ⇒ ⛔vacuous |
| 引擎取消 | 传输层 `onCallCreated` + 引擎 watcher 覆盖 post+整段读流 | 响应头前两条 + 响应头后一条裸 socket 测试 |
| 资源上限 | 错误体限长、SSE 单帧 1 MiB、MCP body 2 MiB（413）、有界读取 | `BoundedReadTest` / `SseEventParserTest` |
| 空闲 stop | `AgentRunner.cancel()` 空闲 early-return | `cancelWithoutActiveRunDoesNotStopTheSharedEngine` |
| lint | `abortOnError=true`；CI arch job 固定 locale | 1 error 负控 rc=1；0 error/46 warning 正控 rc=0 |

## 四、闸门与判据

- fulltest **951/0/0/0**；严格 `@Test` 951，与 `EXPECTED_TESTS=951` 同提交对账。
- arch-guard `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 **40040**/42500；core-design **12600**/12600；core-agent 6410/6500；feature-chat 3474/3520；G12 198/200。
- selftest **31/31 PASS**（326s，TMPDIR 置于工作区）；Python **15/15**；3b-ext 三路 0。
- 六组必红变异全部 rc=1 并逐字节还原：`evidence/raw/w77/mutation_*`。
- lint 门禁：负控 1 error rc=1、正控 0 error/46 warning rc=0；日志与前提说明入仓。

## 五、真机与出包

- DET-1 双编同 sha256 `1c61981aab09695332022d408f5d8f169411dbef55c5fd1696de24a4617fc1a4` / 68,542,138 B；DET-2 装机包同 sha。
- 端点 A `W77PONG`、端点 B `W77NANO` 逐字；C/D 未行使。
- memory_write 审批卡出现；待决时新对话后旧卡计数 0；长回答停止后发送态恢复。
- journal W77 六对完整；截图四张应用栏纯色打码且带外差分 0。

## 六、未做与边界

- MCP 端到端 / token Keystore / 外部服务器矩阵；1M 满窗真压；doze 路径 (b)。
- 工具注册原子化、MCP refresh 原子替换、审批后工具身份重验；SSE 自定义极大上限分帧边界；剪贴板默认值。
- `W16-03/W24-01/W6-05/W9-07/W3-04` 全维持 OPEN；不销账、不新增挂账号。
- 「未触发」≠「通过」；MCP 结论标 ⛔vacuous。

## 七、CI 四字段

公开 API 四字段实取（curl 直连；check-runs 加 cache-busting 避旧快照）：

- push 范围 `c0e572c..670fbb0`（三笔，含唯一代码提交 `ff57795`）；run `head_sha=670fbb0c91557f81b009794ebb6b6c719968ac9b`（该次 push 的 tip，树含全部代码改动，非纯 docs run）。
- Secret scan：run `46675723004` / `completed` / `success` / `push`。
- Build：run `46675723188` / `completed` / `success` / `push`。
- 六个 check 全 `success`：Assemble Debug (JDK 21) / Unit tests / Arch guard (26 guards + mutation selftest) / Lint (baseline gate) / Secret scan (gitleaks + trufflehog) ×2。
- 回填提交只改 `.md`，按 W29 口径只声明存在、不作锚。

## 八、证据绿纸

`evidence/raw/w77/verify_manifests_w77_final.txt` git blob `sha256=8296bc9c26838cbc902c3ebb2cad2ba5b82467545661fa16ab633a2ebaaa34a5` / **1547 B**，对照命令 `git show HEAD:evidence/raw/w77/verify_manifests_w77_final.txt | sha256sum`；纸内 `summary: manifests=19 rows=306 ok=305 bad=0 selfref=1 faults=0 rc=0`。纸内 `head = ff57795eb972…` 是**取证时 HEAD（= 本波唯一代码提交）**，**非交付锚、非 tip**。**W78 订正**：本节原文写「纸内 `head=c0e572c…`、不冒充本波代码提交」，与实物逐字不符——同波实存两套 head：绿纸 = `ff57795…`（取证在代码提交后）、四闸门 `g2/g3/g4` = `c0e572c74b59…`（取证在代码提交前，当时 HEAD 是 W76 tip）。订正依据：`evidence/raw/w77/verify_manifests_w77_final.txt:1` 与 `g2_arch_guard_w77.txt:3`。
