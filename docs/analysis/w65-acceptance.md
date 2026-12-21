# W65 验收物 — W64 外审两个 P0 修复（证据链列错位 / journal 合流少弹卡）

> 基线：W64 tip `ee47b9d`（主体 `5090512` 双 run 全绿）。本波三份外审报告 + 方案裁决席 A–G 裁决 + 主理人两处自检修正（P0-1 时点差、P0-2 keep-first 证伪）。
> 判定四态：✅通过 / ⚠️部分 / ⛔不适用 / ⛔vacuous。

## 步 1 · 外审分歧裁决（三份报告，逐条给值）
见 `docs/w65-dispatch.md` 一：裁 1 P0-1 修（全行 in + 重算 MANIFEST）；裁 2 §2.5a 维持悬空指针 0（字面自指不可达）；裁 3 P0-2 split-all+trim（keep-first 被复刻证伪）；裁 4 904→905 追认；裁 5 六行销账维持 CLOSED；裁 6 范围主项 P0-2、零新开；裁 7 端点真机验证、MCP ⛔vacuous。

## 步 2 · 代码改动面（3 .kt + 2 证据文件 + MANIFEST）
| 文件 | 动作 | 说明 |
|---|---|---|
| `core-agent/.../journal/AgentRunJournal.kt` | 改 | 新增 `CONFLAT_SPLIT` + `findUnsettledIn` 纯函数（切分→trim→配对）；内存侧委托；KDoc 两条限定订正；**`wellFormed` 本体一字未改** |
| `core-agent/.../AgentRunnerTest.kt` | 改 | 既有方法 `wellFormedRejectsConflatedAndTruncatedJournalLines` 内追加 6 条断言（正控 2 + 必红 4）；零新增 @Test |
| `core-data/.../RunRecoveryStore.kt` | 改 | 落盘侧 `findUnsettled()` 委托内核纯函数（消 P3-1 双侧判据漂移） |
| `evidence/raw/w64/src_ledger_checks.py` | 改 | `row()` 按行首 ID 定位返回整行，判据改整行 `in`；W19-14 双查；§2.5a 时点差写实 |
| `evidence/raw/w64/g10_gate_exact.txt` | 改 | 重跑输出（五 token 翻正、§2.5a 时点注记） |
| `evidence/raw/w64/MANIFEST_w64.txt` | 改 | 仅重算 09/17 两行 sha256（LF 归一实算） |
| `evidence/raw/w65/` | 新增 | 18 件制品 + MANIFEST + manifest_check（20 文件） |

禁改核实：`build.yml`（EXPECTED_TESTS='905'）、`AgentRunner.kt`（199/200）、`docs/06-deferred-ledger.md`（收尾轮另写）三处零 diff。新增 @Test = 0（严格总数仍 905）。

行数（实跑）：AgentRunJournal 196/400、AgentRunnerTest 207、RunRecoveryStore 26/400、AgentRunner 199/200；core-agent 6263/6500、core-data 2814/4500；`LINE_CAPS` 未调。

## 步 3 · 判据先行与正控（必红变异）
- **P0-2 JVM 七形态**（并进既有方法，零新增 @Test）：正控 S1 单条 started⇒A、S2 同 runId started+settled⇒不弹；必红 S3 合流 settled 不同 runId⇒A、S4 合流两 started⇒B、S5 带空格两 started⇒B、S6 带空格 settled 不同 runId⇒A（trim 独占点）。S7（带空格同 runId settled⇒不弹）在真机覆盖、JVM 层未断言（P3，真机已证）。
- **变异自证**：删 `.trim()` ⇒ S6 RED（expected A, was null），cp 还原逐字节一致；删 split（直接 `listOf(line)`）⇒ S3 RED，还原后 `filecmp` True、CRLF=0。两次变异均响才采信。质量审查席独立复刻：删 trim 仅 S6 RED、删 split S3/S4/S5/S6 全 RED，声称成立。
- **P0-1 正控 + 注入**：W9-01 五 token 整行先证 True；删 token 注入（W9-01 行删 `net=-256`）⇒ 该项 RED、其余仍 True，仓外 cp 还原后 ledger 逐字节一致。W19-14 双查（CLOSED+删除 / 已删+consolidated）各 True。
- **MANIFEST 两行哈希**：主理人独立实算 `g10_gate_exact.txt`=`11a2b3a5…`、`src_ledger_checks.py`=`8dcb8d4e…`，与清单逐字节匹配，两文件纯 LF（CR=0）。

## 步 4 · 真机矩阵（<device> / Android 13 / 1080×2400，唤醒三步法，有线 adb）
新 APK 确定性出包后经 `adb install -r` 装入现役包 `com.rickeal.liquidharness.debug`；journal 注入用 base64 -d 绕 PTY CRLF（读回 `at=<digits>$` 纯 LF）；UI 判据用 uiautomator dump 文本，L2 回灌（脱敏判据 + deviceLogTail，不回灌整段 logcat）。

| 格 | 判据 | 实测 | 四态 |
|---|---|---|---|
| BASE | 干净 journal 冷启动无卡 | UI text = 开始一段对话/对话/设置，无恢复卡 | ✅ 基线 |
| S1 | 完整 A started 冷启动弹卡 | text=上次运行被中断 + 继续/丢弃 | ✅ 正控 |
| S2 | A+A settled（同 runId）不弹 | NO_CARD | ✅ |
| S3 | A+B settled（不同 runId）弹卡 | CARD | ✅（W64 少弹点已修） |
| S4 | A+B started 弹最新 B | CARD | ✅（W64 少弹点已修） |
| S5 | A+空格+B started 弹卡 | CARD | ✅ |
| S6 | A+空格+B settled 弹卡 | CARD | ✅（trim 缺失点，已修） |
| S7 | A+空格+A settled 不弹 | NO_CARD | ✅ |
| 回声 | `ping` ⇒ 模型回声 | text=pong，1.8k in / 30 out，run 正常结算 | ✅ |
| 浅色 | mNightMode=1(no)，思考块区域无黑块 | 像素统计 dark(<40)=0 / pureblack(<8)=0；展开文本未进 dump（观察位，不冒充逐字） | ✅（无黑块 + 文本节点在） |
| 手动压缩 | 短会话点「压缩上下文」 | UI「没有可压缩的内容」+ `manual_compress=noop reason=manual compress: nothing to drop` | ✅ 正确行为 |
| 自动压缩 | ping 请求 | `auto_compact=noop reason=below_trigger`（本波窗口） | ✅ 正确行为 |
| MULTI | NVIDIA 多模型矩阵 | 仅 1 个端点回声行使（当前 active 端点）；其余端点未逐个切换 | ⚠️ 部分 |
| MCP | 端到端 tools/list + GuardedDns 第二闸 | 内网设备关闭，本波未行使 | ⛔vacuous |

截图 2 张 1080×2400 真图（`png_theme_safe` / `png_think_safe`）：上缘 y=205..295 打码端点标识带（模型名 bounds y=220..270 落在带内），签名/IEND/verify()/load()/尺寸/打码带单色复扫全通过。UI dump 抽成脱敏 text 判据（端点/runId 占位），端点标识/凭据/本机路径 0 命中。

## 步 5 · 四闸门 + 探针 + 台账符号 + 隐私门禁
- 闸 1 `assembleDebug`：BUILD SUCCESSFUL；删 APK 两轮独立实跑 sha256 同为 `6ee1009e…`（确定性出包 ✓，改动入包）。
- 闸 2 `arch-guard`：`result=PASS ok=27 vacuous=1 violation=0 fault=0`（G19 VACUOUS 基线，G21 棘轮 1≤1 绿）；G20 挂账 143 ID；完整输出 35 行含汇总行入仓。
- 闸 3 `selftest`：**30/30 PASS（294s）**（含 VAC-G1b / VAC-G21 空转自证）。
- 闸 4 `fulltest`：**tests=905 failures=0 errors=0 skipped=0**（14 模块；92 个 TEST-*.xml 汇总，本波时间窗）。
- 隐私门禁：`w46-local-secret-gate.sh --ci-semantics` 三路 0 命中；w65 证据脱敏复扫 0 命中；MANIFEST 18/18 OK / BAD=0 / MISS=0。

## 步 6 · 证据可复算性收口（质量审查 5 项 P2）
- P2-1 S7 JVM 断言：审查席降级 P3（真机 S7 已覆盖，且非任何变异必需正控），不补（避免动已提交的 905 测试面）。
- P2-2 arch-guard 证据截断：已重跑完整 35 行输出（含汇总行）替换入仓、脱敏。
- P2-3 确定性 hash 未入仓：已补 `g1_deterministic_hash.txt` 入 w65 证据。
- P2-4 `MANIFEST_w64.txt:22` 描述行仍写「§2.5a 16 处分类」（哈希对应的 g10 已是 31 处）：属 W64 历史描述、白名单外，本次只重算 sha256 不改描述；写进 W65 段注记，后续波次订正。
- P2-5 g4 证据 xargs 告警：已在证据正文补注「find|xargs 参数长度提示、非测试失败」。

## 步 7 · CI（公开 API 四字段，curl 直连实时数据）
| run | workflow | status | conclusion | head_sha |
|---|---|---|---|---|
| `46148127075` | Secret scan | completed | **success** | `47d02e9a` |
| `46148126951` | Build | completed | **success** | `47d02e9a` |
交付判据恒锚唯一代码提交 `47d02e9` 双 run 全绿（2026-11-28T13:08–13:10Z）；final tip 交 atom 实取、不硬写 sha。

## 步 8 · 收尾契约（三处数字相等）
**本波计数：1 提交 / 2 条 run** —— 主体 `47d02e9`（代码 3 .kt + 证据脚本/g10/MANIFEST 重算 + 文档三件 + W65 段 + 证据 20 文件）一次 push 触发 Secret `46148127075` / Build `46148126951` 双 **success**。交付判据恒锚该提交双 run；handoff / 本验收物 / 台账 W65 段三处计数相等。最终 tip 交 atom 实取、不硬写 sha。

## 步 9 · 交给外部审查团队的制品 + 边界声明
**制品**：`docs/handoff-20261128-wave65.md`、本验收物、`docs/w65-dispatch.md`、`docs/06-deferred-ledger.md` 的 W65 段、`evidence/raw/w65/` 全部文件（逐件见 `MANIFEST_w65.txt`），以及 `evidence/raw/w64/` 中本波修订的 3 件（脚本/g10/MANIFEST）。

**不含**：会话历史 / 凭据 / 未打码账号字段 / 端点标识（型号名、URL、provider 一律占位符）/ 设备序列号 / 本机路径 / 用户私人图片 / 整段 logcat /「建议下一链做什么」。

**边界**：① P0-2 修的是恢复卡判据方向（少弹→fail-safe），`wellFormed` 本体未改、零新增 @Test；② 合流形态真机七形态全部行使（S1–S7），JVM 六形态 + S7 真机补位，trim 缺失由 S6 变异自证钉死；③ P0-1 只修 W9-01 五 token 真错位，W34-03 两项为回填时点差、§2.5a 维持悬空指针 0 口径（字面自指不可达）；④ 多模型矩阵仅 1 端点回声行使、其余未逐个切换，标 ⚠️ 部分；⑤ MCP 内网关闭 ⛔vacuous、R4/1M 不写通过、前台服务未做（R5 3/4）；⑥ 904→905 追认、6 行销账维持 CLOSED；⑦ 本波止于交接，交由外部团队审查。
