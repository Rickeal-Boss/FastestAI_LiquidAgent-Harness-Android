# W65 派单卡 — W64 外审两个 P0 修复（证据链列错位 / journal 合流少弹卡）

> 波次：W65（2026-11-28）｜前序锚：W64 tip `ee47b9d`（主体 `5090512` 双 run 全绿）。
> 授权：用户本波「继续按前面裁决计划全面推进、不要判据升级→全空转→重新取证的零改动循环、先本地 UI/功能 + adb 调试、真机没问题推仓 CI、NVIDIA 免费多模型密钥留真机、MCP 内网关闭暂不测」；M1 裁决权分层下安全边界/方向变更/发版属单点，其余主理人可裁决。

## 一、外审分歧裁决（第 0 车，三份报告逐条给值）

三份报告：`harness-w64-brief.md` / `W64-深度审查-首次条件销账与journal合流判据修复核验.md` / `W64深度审查与W65路线修补建议.md`。方案裁决席（沈思远）逐条给值，主理人交叉验证后定案。

### 裁 1 · P0-1 证据链列错位 = **修（全行 in 检查 + 重算 MANIFEST）**
- 真 bug：`src_ledger_checks.py` 用 `strip("|").split("|")` 裸拆，W9-01 行因注记含半角竖线拆 7 列，`[4]` 落触发信号列 ⇒ 五 token 全假 False。改「按行首 ID 定位 + 整行 `in`」，W9-01 五 token 实测 5/5 True。
- W19-14「已删/consolidated」判据对象错位：真值在 W34-03 行。**保留双查**（W19-14 行查 `CLOSED`+`删除`、W34-03 行查 `已删`+`consolidated`），任一侧缺即 RED。
- 时点差（非当前缺陷，移出必翻正项）：W34-03「31 处/13 文件」「无判据覆盖」当前实跑已 True/True（回填前快照的 False 已随 `ee47b9d` 消失）；`§2.5a` 16→31 为脚本与 MANIFEST 入仓后被扫入的扫描范围差。
- 修脚本后哈希变 ⇒ 重算 `MANIFEST_w64.txt` 第 09、17 两行（g10 输出 + 脚本），LF 归一后实算，manifest_check 18/18 OK。
- 正控先行 + 删 token 注入必红（仓外 cp 还原逐字节一致）。

### 裁 2 · `§2.5a` 字面口径 = **维持「悬空指针 0」，不回退销账行状态**
- 字面「全树 0 命中」自指不可达：判据脚本自身、g10 证据、MANIFEST 都含该字面，检查动作本身制造命中；扫描域含 evidence ⇒ 命中数随证据增长漂移（16→31）。
- 元引用（描述修正本身）非悬空指针，W34 验收物现存 §2.5/§2.2 可承接。维持 W64 裁定，四态写 ⚠️ 口径裁定（非 ✅ 字面通过）。

### 裁 3 · P0-2 journal 合流少弹卡方向翻转 = **修（split-all + trim，本波主项）**
- 缺陷：W64 `wellFormed` 加「` at=` 恰好一次」后合流行整行不合格 ⇒ `findUnsettled()` 两层跳过 ⇒ **前一条完整 `run_started` 也被丢弃**。对 `A started + B settled/started`（不同 runId）从 W63 的多弹翻转为少弹，与 KDoc「宁多弹不少弹」相反。W64 真机 G2 只注入同 runId 形态，未覆盖不同 runId。
- 审查人建议的 keep-first（只采信第一条）被主理人 Python 逐字复刻证伪：S2 同 runId settled 误弹、S4/S5 弹错/不弹（3/5 失败）。**唯一 5/5+ 全对 = split-all + trim**。
- 修法：抽纯函数 `findUnsettledIn(lines)` 到内核 companion，按 `run_(started|settled) ` 零宽 lookahead 切分 → 每段 `.trim()` → 空段跳过 → 逐段走既有 `wellFormed` → started/settled 配对 → 反查最新未结算。内存 buffer 侧与落盘侧（主战场）共用纯函数（消双侧判据漂移）。**`wellFormed` 本体一字未改**（保既有回归断言、零新增 @Test）。
- 🔴 每段必须 trim：合流缺 `\n` 时前段尾部残留空格，`tail.all{isDigit}` 因空格判 false ⇒ 不 trim 则「A started + 空格 + B settled」漏弹（S6，变异自证独占点）。
- KDoc 限定 2/3 订正：删无支撑的「不会少弹」，写实习 runId settled 消除 started（不弹）、不同 runId 仍弹、前一条完整记录不再被吞；「不弹」必须来自配对成立而非整行被丢。

### 裁 4 · 904→905 受控破例 = **追认维持，不回滚**
W64 破例机制合规（双向相等 + 同提交对账）、显式声明、可逆；W60 段否决的是请求体探针，本条是恢复卡 fail-safe 判据，边界区分成立；用户本波「继续按裁决计划」覆盖。回滚会移除 P0-2 唯一 JVM 回归护栏。W65 零新增 @Test。

### 裁 5 · 外审 6 行销账授权跨会话不可核 = **维持 CLOSED，补授权写实**
真值层面（g8 K6/K7 必红独立实跑 11/11 + 判据7 RED、6 行状态列 CLOSED）成立；不成立的是可复核性而非结论，由裁 1 修证据链补上。W65 段把授权基础写实为「主理人依本波指令裁决 + g8 独立实跑」。不回退 OPEN。

### 裁 6 · W65 范围取舍 = **主项 P0-2，零新增挂账，守恒**
做：P0-1 证据链、P0-2 主项、§2.5a 口径注记、浅色主题复测（并入真机循环）、McpTransport KDoc（P2 注记，若触其它文件则登记不做）、四处计数与收尾契约注记。
不做（条件触发）：R1 拆分正式执行（本波无顶格落点，AgentRunJournal 196/400、core-agent 余量足、AgentRunner.kt 199/200 不动，无触发即拆=贪多破冻结）、GlassLayerBudget 设备探针（触 core-design 余 35 须先 R1 拆包）、E03 north 404 归档（纯文档无判据缺口）、可达性不等式脚本（非 P0）、journal 三条老号销账（需用户字面）、MCP 端到端（用户明示内网关闭）。
M3 净 0：零新增 @Test、零新开挂账行、禁调 `LINE_CAPS`、状态列维持 45/160/11。

### 裁 7 · 端点/多模型 = **真机验证，密钥留设备**
NVIDIA 免费多模型（40rpm）回声/多模态/工具三类，正控先行、429 判 ⚠️ 不判通过；档位≠contextLength；R4/1M 真压永久不得写通过；端点标识一律占位符。MCP 内网设备关闭 ⇒ `tools/list` 与 GuardedDns 第二闸 ⛔vacuous（判据未触发，非通过非失败）。

## 二、判据（先判据后动手，正控先行）

| 判据 | 触发条件 | 空命中语义 |
|---|---|---|
| P0-2 JVM 七形态（并进既有方法，零新增 @Test） | 正控：单条 started⇒A、同 runId started+settled⇒不弹；必红：合流 settled 不同 runId⇒A、合流两 started⇒B、带空格两 started⇒B、带空格 settled 不同 runId⇒A | 「不弹」若因 findUnsettledIn 返回 null 且 started/settled 皆空 ⇒ vacuous，不得写成配对成功 |
| 变异自证 | 删 trim⇒S6 RED；删 split⇒S3/S4/S5 RED；还原后 filecmp 逐字节一致 | 变异不响则判据从未被行使 |
| 真机七形态恢复卡 | base64 注入绕 PTY CRLF、冷启动 dump 文本判「上次运行被中断」 | 正控 S1 必先响，才采信 S2/S7 的「不弹」 |
| P0-1 五 token | W9-01 整行先证 True，再采信翻正；删 token⇒RED | token=0 仅在正控响过才判失败 |
| 四闸门 | 905↔'905'、arch-guard PASS 27/1/0、selftest 30/30、确定性出包双 hash | tests=0 / VACUOUS 超基线 / hash 不一 ⇒ 判红 |

## 三、执行顺序
1. 第 0 车裁决（本卡）→ 2. 实现席两 P0 修复（5 文件白名单 + MANIFEST 重算一行）→ 3. 主理人四闸门复核 + 确定性出包 → 4. 真机 UI/功能循环（七形态 + 回声 + 浅色 + 压缩，L2 回灌）→ 5. 质量审查 → 6. 收尾契约 + 外审制品 → 7. 推仓 + CI 四字段。

## 四、边界
- 不改 `wellFormed` 本体、不新增 @Test、不动 `build.yml` 常量、不动台账状态列、不新开挂账行。
- 判据脚本在 `evidence/raw/w64/` 内、被 secret-scan 全历史扫：勿引入本机绝对路径 / 凭据形态字符串。
- 证据入仓前 LF 归一 + 脱敏（端点标识/runId/凭据/本机路径 0 命中）；PNG 逐张 verify/load/IEND/尺寸；MANIFEST 按入仓字节实算。
- 本次任务止于交接，交由外部团队审查。
