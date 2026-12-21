# W65 交接 — W64 外审两个 P0 修复（证据链列错位 / journal 合流少弹卡）

## 一、本波做了什么（一段话）
按用户「继续按裁决计划全面推进、不要判据升级→全空转→重新取证的零改动循环」推进，本波是**真代码波**：三份 W64 外审报告分歧逐条裁决后，修两个 P0。① **P0-1 证据链**：`src_ledger_checks.py` 裸拆列导致 W9-01 五 token 假 False，改为按行首 ID 定位 + 整行 `in` 检查（5/5 翻正），W19-14 判据对象错位保留双查，W34-03 两项与 §2.5a 命中数按时点差写实，重算 MANIFEST 两行哈希；② **P0-2 合流少弹卡（主项）**：W64 的「`at=` 恰好一次」让合流行整行不合格、连前一条完整 `run_started` 一起丢弃，对「不同 runId 合流」从多弹翻转为少弹——抽 `findUnsettledIn` 纯函数按 `run_` 前缀切分全部子行、**每段 trim** 后逐段判定再配对，两侧共用（`wellFormed` 本体一字未改、零新增 @Test）；审查人建议的 keep-first 被主理人逐字复刻证伪（S2/S4/S5 不完备）。真机七形态恢复卡（S1–S7）全绿、NVIDIA 端点回声 `ping`⇒`pong`、浅色主题无黑块、手动/自动压缩 noop 正确语义；四闸门全绿、确定性出包双 hash。台账维持 216 行 / 45 CLOSED / 160 OPEN / 11 CARRIED、零新开、40 段。

## 二、三份外审分歧裁决（逐条给值，不回改 W54–W64 历史四态）
见 `docs/w65-dispatch.md` 一（裁 1–7）与 `docs/analysis/w65-acceptance.md` 步 1。要点：P0-1 修（全行 in + 重算 MANIFEST）、§2.5a 维持悬空指针 0（字面自指不可达）、P0-2 采 split-all+trim（keep-first 被证伪）、904→905 追认、6 行销账维持 CLOSED。

### 2.1 P0-2 修法：keep-first 被证伪，split-all+trim 5/5+ 全对
- 主理人 Python 逐字复刻 Kotlin 控制流，两轮验证：keep-first 在 S2（同 runId settled 误弹）、S4/S5（弹错/不弹）三格失败；split-all 无 trim 在 S6（带空格 B settled）漏弹；**split-all + trim = 7/7 全对**。
- 落地：抽纯函数 `findUnsettledIn(lines)` 到内核 companion，`CONFLAT_SPLIT=Regex("(?=run_(?:started|settled) )")` 零宽切分 → 每段 `.trim()` → 空段跳过 → 逐段 `wellFormed` → settled 集合 + started 反查最新。内存侧与落盘侧共用（消 P3-1 漂移）。`wellFormed` 本体未改（保回归断言、零新增 @Test）。
- KDoc 限定 2/3 订正：删 W64「后果仍 fail-safe（不会少弹）」的无支撑断言，写实习 runId settled 消除 started（不弹）、不同 runId 仍弹、前一条完整记录不再被吞；「不弹」必须来自配对成立而非整行被丢。

### 2.2 P0-1 时点差：真 bug 收敛到 W9-01 五 token 一项
- 真 bug：W9-01 五 token 裸拆列假 False（7 列、[4] 落触发信号列），全行 in = 5/5 True。
- 时点差（非当前缺陷，不写成仍需修）：W34-03「31 处/13 文件」「无判据覆盖」当前实跑已 True/True（回填前快照的 False 已随 `ee47b9d` 消失）；§2.5a 16→31 为脚本/MANIFEST 入仓后被扫入的扫描范围差。
- W19-14「已删/consolidated」判据对象错位：真值在 W34-03 行，保留双查（W19-14 行 CLOSED+删除、W34-03 行 已删+consolidated）。

## 三、账本与守恒
- 台账状态列实跑：**216 行 / 45 CLOSED / 160 OPEN / 11 CARRIED**（与 W64 逐值相等），零销账、零新开、状态列零变化。
- 段数 39 → 40（新增 W65 段）；`W65-` 行 0。`EXPECTED_TESTS` 维持 905（零新增 @Test）；`EXPECTED_CLAIMS` 15 未变；G20 仍 143 ID。
- 904→905 追认（W64 唯一受控破例）；6 行销账维持 CLOSED（授权基础写实为主理人依本波指令裁决 + g8 独立实跑）。

## 四、改动面
| 文件 | 动作 | 说明 |
|---|---|---|
| `core-agent/.../journal/AgentRunJournal.kt` | 改 | `CONFLAT_SPLIT` + `findUnsettledIn` 纯函数 + 内存侧委托 + KDoc 订正；`wellFormed` 本体未改 |
| `core-agent/.../AgentRunnerTest.kt` | 改 | 既有方法内追加 6 条断言（正控 2 + 必红 4）；零新增 @Test |
| `core-data/.../RunRecoveryStore.kt` | 改 | 落盘侧委托内核纯函数（消双侧判据漂移） |
| `evidence/raw/w64/src_ledger_checks.py` | 改 | 整行 in + W19-14 双查 + 时点差写实 |
| `evidence/raw/w64/g10_gate_exact.txt` | 改 | 重跑输出 |
| `evidence/raw/w64/MANIFEST_w64.txt` | 改 | 仅重算 09/17 两行 sha256 |
| `docs/w65-dispatch.md` / `docs/analysis/w65-acceptance.md` / 本交接 / 台账 W65 段 / `evidence/raw/w65/` | 新增 | 派单卡 / 验收物 / 交接 / 段声明 / 18 制品 + MANIFEST + manifest_check |

行数：AgentRunJournal 196/400、AgentRunner 199/200、core-agent 6263/6500、core-data 2814/4500；`LINE_CAPS`/`TOTAL_LINE_CAP` 未调；三顶格对象零触碰。

## 五、四闸门 + 真机
- 闸 1 `assembleDebug`：BUILD SUCCESSFUL；删 APK 两轮 sha256 同为 `6ee1009e…`（确定性出包 ✓）。
- 闸 2 `arch-guard`：`result=PASS ok=27 vacuous=1 violation=0 fault=0`（G19 VACUOUS 基线、G21 棘轮绿），G20=143；完整 35 行含汇总行入仓。
- 闸 3 `selftest`：**30/30 PASS（294s）**。
- 闸 4 `fulltest`：**tests=905 failures=0 errors=0 skipped=0**（14 模块）。
- 真机（<device> / Android 13 / 1080×2400，唤醒三步法，base64 注入绕 PTY CRLF）：

| 格 | 判据 | 实测 | 四态 |
|---|---|---|---|
| S1 | 完整 started 弹卡 | CARD（正控） | ✅ |
| S2 | 同 runId settled 不弹 | NO_CARD | ✅ |
| S3 | 不同 runId settled 弹卡 | CARD | ✅（W64 少弹点已修） |
| S4 | 两 started 弹最新 | CARD | ✅ |
| S5 | 带空格两 started 弹卡 | CARD | ✅ |
| S6 | 带空格 B settled 弹卡 | CARD | ✅（trim 点） |
| S7 | 带空格同 runId settled 不弹 | NO_CARD | ✅ |
| 回声 | ping⇒pong | 1.8k in / 30 out、正常结算 | ✅ |
| 浅色 | 思考块无黑块 | dark(<40)=0 / pureblack(<8)=0 | ✅ |
| 压缩 | 手动/自动 noop | nothing to drop / below_trigger | ✅ 正确行为 |
| MULTI | 多模型矩阵 | 1 端点回声行使，其余未逐个切换 | ⚠️ 部分 |
| MCP | tools/list + 第二闸 | 内网关闭，未行使 | ⛔vacuous |

截图 2 张 1080×2400 真图打码端点带 + 完整性校验全过；UI dump 脱敏为 text 判据；deviceLogTail 4 行探针。

## 六、CI（公开 API 四字段，curl 直连实时数据）
| run | workflow | status | conclusion | head_sha |
|---|---|---|---|---|
| `46148127075` | Secret scan | completed | **success** | `47d02e9a` |
| `46148126951` | Build | completed | **success** | `47d02e9a` |
交付判据恒锚唯一代码提交 `47d02e9` 双 run 全绿；final tip 交 atom 实取、不硬写 sha。

## 七、明确未做
- R1 拆分正式执行（本波无顶格落点，无触发即拆=贪多破冻结）；GlassLayerBudget 设备探针（触 core-design 余 35 须先 R1 拆包）；E03 north 404 归档；可达性不等式脚本；journal 三条老号销账（需用户字面）；MCP 端到端（内网关闭）。
- 多模型矩阵仅 1 端点回声行使，其余端点未逐个切换（⚠️ 部分，不冒充全模型通过）。
- 前台服务（R5 3/4）、1M 满窗真压（R4 永久不得写成通过）、思考块展开正文逐字回灌（观察位）。
- JVM 层 S7 断言：真机已覆盖、非变异必需正控，不补（P3）。
- `MANIFEST_w64.txt:22` 描述行「§2.5a 16 处分类」与哈希对应的 g10（31 处）分歧：白名单外、本波只重算 sha256，留后续波次订正。

## 八、OPEN 挂账
活跃主线不变：拆分三方（W20-02）｜压缩四条（W9-01）｜断词红态（W24-02）｜吞 CE 清零｜journal（W9-05/W24-03，内核层已落地、范围 3/4）｜MCP 明文（W5-03/05/06，G15b 维持否决）｜1M 真压（R4 永久不得写成通过）｜思考块渲染（W24-01）。外审 6 行维持 CLOSED；两版《我的裁决》定版仍留一句（不代裁）。

## 九、收尾契约（三处数字相等）
**本波计数：1 提交 / 2 条 run** —— 主体 `47d02e9`（代码 3 .kt + 证据脚本/g10/MANIFEST 重算 + 文档三件 + W65 段 + 证据 20 文件）一次 push 触发 Secret `46148127075` / Build `46148126951` 双 **success**（2026-11-28T13:08–13:10Z）。交付判据恒锚该提交双 run；handoff / 验收物 / 台账 W65 段三处计数相等。最终 tip 交 atom 实取、不硬写 sha。

## 十、交给外部审查团队的制品 + 边界声明
**制品**：本交接、`docs/analysis/w65-acceptance.md`、`docs/w65-dispatch.md`、`docs/06-deferred-ledger.md` 的 W65 段、`evidence/raw/w65/` 全部文件（逐件见 `MANIFEST_w65.txt`），及 `evidence/raw/w64/` 中本波修订的 3 件（脚本/g10/MANIFEST）。

**不含**：会话历史 / 凭据 / 未打码账号字段 / 端点标识（型号名/URL/provider 一律占位符）/ 设备序列号 / 本机路径 / 用户私人图片 / 整段 logcat /「建议下一链做什么」。

**边界**：① P0-2 修的是恢复卡判据方向（少弹→fail-safe），`wellFormed` 本体未改、零新增 @Test；② 合流七形态真机全行使，trim 缺失由 S6 变异自证钉死；③ P0-1 只修 W9-01 五 token 真错位，W34-03 两项为回填时点差、§2.5a 维持悬空指针 0（字面自指不可达）；④ 多模型仅 1 端点回声行使（⚠️ 部分）；⑤ MCP 内网关闭 ⛔vacuous、R4/1M 不写通过、前台服务未做；⑥ 904→905 追认、6 行销账维持 CLOSED；⑦ 本波止于交接，交由外部团队审查。
