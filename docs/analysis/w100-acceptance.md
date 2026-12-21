# W100 验收物 — 批 C 遗留缺陷修复 + 批 D

> 基线 `main c56bba4`（W99 续波交付锚）。本件只登记**已行使**的判据；未行使的一律 ⛔ 并写原因。
> 数字来源：`evidence/raw/w100/` 五件 + CI 四字段公开 API。
> 判定四态 ✅ / ⚠️ / ⛔ / ⛔vacuous；**未触发 ≠ 通过**。

## 一、逐项判定

| # | 项 | 判定 | 证据 / 说明 |
|---|---|---|---|
| 1 | 新对话：save 成功才换身份并重下发 MCP | ✅ 结构 + 判据 | `switchIdentity` 纯函数 2 条（成功换 / 失败留旧）；新对话后 `conversation.json` 双 id 换新（真机 §二-3） |
| 2 | 新对话：save 失败回退旧身份并留痕 | ✅ 判据 | `conversation_identity_save_failed` 固定账行进 `PROBE_FORMS`（可落盘）；回退逻辑由 `switchIdentity` 钉住 |
| 3 | 首会话模板快照取当前设置（顺序修正） | ✅ 真机 | 真机「保存模板 → 新对话」后 `conversation.json` 含该模板（§二-3） |
| 4 | 会话内改模板不改 system | ✅ 真机 + 结构 | 保存后**当前**会话文件逐字节不变（§二-2）；run 只读 `identity.promptTemplate` |
| 5 | 恢复默认 == 常量 | ✅ 判据 | `setPromptTemplate("")` 删键 ⇒ 读回 `DEFAULT_PROMPT_TEMPLATE`（空串）；会话快照同样为空 |
| 6 | 诊断导出写失败上屏 | ✅ 判据 | `DiagnosticsUiState.exportFailed` + 纯映射判据；真机未行使（写失败需人为置只读）⚠️ |
| 7 | 模式轴 KDoc 与实现一致 | ✅ | `ChatUiState` KDoc 改为「回到设置默认模式」 |
| 8 | `setAgentMode` 写入口 | ✅ | 参数页「新对话默认模式」= 唯一写口（真机可点，§二-1） |
| 9 | `SessionRegistry` LRU 上限 | ✅ 判据 | 容量 2 建三会话 ⇒ 最久未用被逐出且再取重建；非正容量必抛 |
| 10 | `SANDBOX_ID` 长度上限 | ✅ 判据 | 64 放行 / 65 必拒 |
| 11 | `escapes` 编码分隔符 | ✅ 判据 | `%2f` / `%5c` 两形态必拒 + `pdf-toolkit` 正控不回归 |
| 12 | G11 例外「改大必红」 | ✅ 变异实测 | 已豁免方法 +8 行 ⇒ VIOLATION（132→140，例外 7→6）；还原 sha256 一致 |
| 13 | `w46` route1 故障与命中分流 | ✅ 结构 | 故障行单独计数并 `exit 2`，明细打印；真机/CI 未构造故障样本 ⚠️ |
| 14 | 免审放行留痕 | ✅ 结构 | 固定形态审计行 + `PROBE_FORMS` 认领（w55 20 认领）；真机未开该开关 ⚠️ |
| 15 | PLAN 不再承诺不存在的工具 | ✅ | `MODE_PLAN` 改为「输出编号步骤文本」；`PLAN_TOOLS` 白名单保留并注明「生产者未落地」 |
| 16 | `arch-guard` 全绿 | ✅ | `PASS ok=27 vacuous=1 violation=0 fault=0`；**42500/42500（余 0）** |
| 17 | Kotlin `@Test` 对账 | ✅ | **1058** = `build.yml EXPECTED_TESTS` |
| 18 | `fulltest` | ✅ | **1058 / 0 / 0 / 0**（19 模块 + 1 登记豁免） |
| 19 | 本地编译 | ✅ | `:app:assembleDebug` BUILD SUCCESSFUL |
| 20 | 真机 | ✅ 部分 | 二级页渲染 / 模板保存落盘 / 当前会话快照不变 / 新对话取新版 + 双 id 换新；MCP ⛔ 未测（用户明示） |
| 21 | 证据清单 | ✅ | `verify-manifests` 见收口纸 |
| 22 | 批 E / F | ⛔ **未开工** | 余量 0 行；最小形态 E ≥250、F 工具层 ≥150。**不写「维持现状」** |
| 23 | `branch()` UI / `toolsGraph` per-session | ⛔ **未做** | 同上（余量不足），交接如实登记 |

## 二、真机证据（脱敏记形态，不记标识）

| # | 步骤 | 观察 |
|---|---|---|
| 1 | 顶栏溢出菜单 → 「对话参数」 | 菜单两项（压缩上下文 / 对话参数）；参数页渲染：标题 + 副标题 + 模式三段 + 新对话默认模式三段 + 模板输入框 + 提示 + [恢复默认][保存] |
| 2 | 输入模板 → 保存 | `settings.preferences_pb` 出现该文本（落盘成功）；**当前** `conversation.json` 逐字节不变（无模板字段） |
| 3 | 点「新对话」 | `conversation.json` 的 conversationId 与 sandboxId 双换新，且新增 `promptTemplate` = 刚保存的文本；新沙箱目录建立 |
| 4 | 旧版本 `conversation.json`（无模板字段） | 新版本直接读入（反序列化默认空串），会话不丢 |

## 三、未行使（如实）

- **MCP 端到端**：用户明示不测 ⇒ 「新对话后 MCP 重下发」只有代码路径与结构判据，⛔ 无真机行使。
- **`/compact [focus]` 真机**：需带历史的多轮会话；本波只验了「确认框含重点输入框」的渲染，压缩产物未在设备上行使 ⛔。
- **诊断导出写失败**：未人为制造只读目录，只有代码路径与判据 ⛔。
- **免审审计行**：真机未打开「工作区完全读写」开关 ⛔。
- **批 E/F**：未开工 ⛔（见 §一-22）。

## 四、守恒

- 零新增 Gradle 模块 / G 编号 / CI job / 挂账号；`TOTAL_LINE_CAP 42500` 一字未动。
- 台账状态列零动（216 / 53 / 153 / 10）；段 74 → 75。
- `EXPECTED_TESTS` 1047 → **1058**（+11，逐项见 `build.yml` 变更史）；`EXPECTED_CLAIMS` 19 → **20**。
