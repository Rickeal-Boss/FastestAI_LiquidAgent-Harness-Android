# W100 派单卡 — 批 C 遗留缺陷修复 + 批 D 落地（批 E/F 因行数包络未开工）

> 基线 `main c56bba4`（W99 续波交付锚）。本波性质：**缺陷修复 + 单批功能**。
> 用户字面：读记忆与 W99 交接 → 深度分析并裁决六份外审报告的分歧 → 修 W99 批 C 遗留 → 做批 D–F；
> 本地编译 + 真机 adb；MCP 暂不测；停于外部审查。
> 判定四态 ✅/⚠️/⛔/⛔vacuous；**未触发 ≠ 通过**。

## 〇、主理人裁决（吸收六份外审件）

| # | 议题 | 裁决 | 根因 |
|---|---|---|---|
| 裁1 | 行数包络（余 329 → 实测只剩 34） | **先瘦身、再按实测余量裁范围**（用户字面裁定）；结果：C 遗留 + D 全落，**E/F 未开工** | 真死代码仅 91 行（零引用文件/常量），不足以供 D+E+F 的 ~700 行；抬 `TOTAL_LINE_CAP` 未获授权 |
| 裁2 | G11 例外「改大仍必红」之争（深度审查 P1-1 vs 轻度审查席） | **采深度审查**：主张成立，例外正则不含行数 | 主理人变异实测：给已豁免方法 +8 行 ⇒ 例外仍命中、G11 仍 OK；两方分歧以实测定案 |
| 裁3 | 新对话后 MCP 工具消失（深度审查 P1-2） | **采纳并修** | `newConversation()` 不重跑 `syncMcpTools()`；新 sid 的 registry 惰性建、只含内置工具 |
| 裁4 | `memory_write` 移出免审集合（轻度审查席 §二） | **不改，回呈用户** | 四工具集合是用户 W99 字面裁决；团队无权缩小免审面，只补审计痕迹 |
| 裁5 | 免审放行零留痕（轻度审查席 §三） | **采纳**：补固定形态审计行并进 `PROBE_FORMS` | 三种放行结果里唯一无痕迹的恰是免审面最大的那条 |
| 裁6 | 隐私口径 `OPPO`/`iflytek` 残留 | **本波不动**，回呈用户定范围 | 历史 evidence/handoff 批量替换会砸 MANIFEST 与交付锚；`src/main` 仅 5 处 |
| 裁7 | PLAN 半开（Q1-4） | **批 E 顺延 ⇒ 先把语义改成「以文本给计划」** | 提示词承诺了不存在的工具，是用户可下达的假能力；在工具补齐前不能让模型去调 `unknown tool` |
| 裁8 | 绿纸/验收物陈旧（P1-3/P1-4） | **W99 件时点冻结 + 本波新件**；四闸门纸带 `head+dirty` 重生成 | 回改冻结件会作废其证据锚 |
| 裁9 | `DiagnosticsScreen` 37 处全限定名 | **不改**（实测 12 处，且改 import 不省行） | 纯风格，非瘦身项 |
| 裁10 | `branch()` UI / `toolsGraph` per-session | **未做**（如实登记） | 余量 34 行，不足以承载 UI 接线 + 判据 |

## 一、本波范围与出口判据

| 批 | 内容 | 状态 | 出口判据 |
|---|---|---|---|
| **C-1** | 新对话重同步 MCP + save 失败回退旧身份并留痕 | ✅ | `conversation.json` 新 sid 落盘后 MCP 重新下发；save 失败不换身份 |
| **C-2** | 写盘失败上屏（诊断导出） | ✅ | `DiagnosticsUiState.exportFailed` + Toast；单测钉状态 |
| **C-3** | KDoc 与实现对齐（模式轴） | ✅ | KDoc 与 `mode = defaultMode` 一致 |
| **C-4** | `SessionRegistry` LRU(32) + builder 锁外 | ✅ | 容量 2 建三会话 ⇒ 最久未用被逐出并重建；非正容量必抛 |
| **C-5** | `SANDBOX_ID` 长度上限 64 | ✅ | 64 放行 / 65 必拒 |
| **C-6** | `escapes` 补 `%2f`/`%5c` | ✅ | 两形态必拒 + 既有正控不回归 |
| **C-7** | G11 例外加行数上限 + 变异自证 | ✅ | 豁免方法 +8 行 ⇒ VIOLATION；还原后 sha256 一致 |
| **C-8** | `w46` route1 红因混淆（故障当命中） | ✅ | 故障行单独计数并 `exit 2`，不再「报红不说原因」 |
| **D** | 提示词模板快照 + 二级页 + `/compact [focus]` + 默认模式写口 | ✅ | 会话内改模板 system 不变；新会话取新版；恢复默认 == 常量 |
| **E** | `plan_set`/`plan_update` + 五格 | ⛔ **未开工** | 余量 34 行（见 §三）；PLAN 语义已降级为文本计划 |
| **F** | `skill_create` + 自由添加 | ⛔ **未开工** | 同上；校验器面（`\`/`%2e`/NUL/盘符/`%2f`/`%5c`）已齐 |

## 二、代码落点

| # | 文件 | 改动 |
|---|---|---|
| 1 | `core-model/ConversationId.kt` | `ConversationIdentity.promptTemplate`（默认空串，旧文件反序列化兼容）；`newConversation(template)`；`branch()` 沿用父模板 |
| 2 | `core-data/SettingsRepository.kt` | `promptTemplate` / `setPromptTemplate`（空串删键）/ `DEFAULT_PROMPT_TEMPLATE = ""` |
| 3 | `core-chat-state/ChatViewModel.kt` | init 先读设置再恢复/新建身份（首会话快照修正）；`saveTemplate`；`systemInstruction = identity.promptTemplate`；新对话 save 成功才切身份并 `syncMcpTools`，失败回退 + `conversation_identity_save_failed` |
| 4 | `feature-chat/ChatParamsSheet.kt`（新） | 二级页：模式 + 新对话默认模式 + 模板编辑 + 恢复默认；圆波形从面板右上角展开 |
| 5 | `feature-chat/ChatScreen.kt` / `ChatTopBar.kt` | 模式选择器移出输入区；顶栏菜单加「对话参数」；压缩确认框加「压缩重点」 |
| 6 | `feature-chat/ChatInputSlot.kt`（新） | 底部槽位外提（守 G11：`ChatScreen()` 曾 147 行） |
| 7 | `core-chat-state/ManualCompress.kt` / `ConversationOps.kt` | `focus` 参数只进机械摘要尾部注记，不改算法与切点 |
| 8 | `core-chat/ChatUiState.kt` | mode KDoc 与实现对齐 |
| 9 | `core-agent-loop/ToolApprovalFlow.kt` | 免审命中落审计行（固定形态） |
| 10 | `app/DiagnosticLogSink.kt` | `PROBE_FORMS` +2（免审审计 / 身份落盘失败） |
| 11 | `core-data/SessionRegistry.kt` | LRU(32) + builder 锁外 + 逐出语义 KDoc |
| 12 | `core-data/SessionStore.kt` / `core-skills/SkillImportValidator.kt` | 白名单长度上限 / 编码分隔符 |
| 13 | `scripts/arch-guard.sh` / `scripts/w46-local-secret-gate.sh` / `scripts/w55-probe-form-sync.sh` | G11 例外行数表 + 校验函数；route1 故障分流；`EXPECTED_CLAIMS 19→20` |
| 14 | `feature-chat/DiagnosticsScreen.kt` | `exportFailed` 状态 + 上屏 |

## 三、容量（机器输出为准）

| 项 | 值 |
|---|---|
| 全仓 main | **42171 → 42500 / 42500（余 0）** |
| 瘦身（零引用死代码） | −91：`Theme.kt`(24)、`backdrops/CanvasBackdrop.kt`(47)、`OVERLAY_TEXT_MIN_SCRIM` 悬空常量与 KDoc(20) |
| 顶格文件 | `AppContainer.kt 400/400`、`ChatViewModel.kt 499/500`、`RunState.kt 400/400` |
| `@Test` | **1058**（`build.yml EXPECTED_TESTS` 同提交对账；+11） |
| `EXPECTED_CLAIMS` | **20**（+1：免审审计行） |

**为什么 E/F 未开工**：D 落完余 0 行；E 的最小形态（两工具 + 归约 + 五格）实测估算 ≥250 行，F 工具层 ≥150 行。
按用户「不抬上限、只瘦身」的裁定，二者无法在本波落地。**不用「半 E」凑数**（无五格 = 出口判据不满足）。

## 四、判据与证据

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | **PASS ok=27 vacuous=1 violation=0 fault=0**；42500/42500 | `evidence/raw/w100/g1_archguard_w100.txt` |
| G11 例外变异 | **+8 行 ⇒ VIOLATION**（132→140，例外数 7→6），还原 sha256 一致 | `evidence/raw/w100/g1b_g11_mutation_w100.txt` |
| w55 写点自检 | **20 认领 / 14 渲染 / 11 哨兵 rc=0** | `evidence/raw/w100/g2_w55_w100.txt` |
| fulltest | **1058 / 0 / 0 / 0**（19 模块 + 1 豁免） | `evidence/raw/w100/g3_fulltest_w100.txt` |
| 本地编译 | `:app:assembleDebug` **BUILD SUCCESSFUL** | `evidence/raw/w100/g4_build_w100.txt` |
| 真机（Android 13） | 二级页渲染 / 模板保存落盘 / 当前会话快照不改写 / 新对话取新版 + 双 id 换新 | `evidence/raw/w100/g5_device_probe_w100.txt` |
| verify-manifests | 见收口纸 | `evidence/raw/w100/verify_manifests_w100_final.txt` |

## 五、CI 表（公开 API 四字段实取）

| run id | workflow | status / conclusion / event | head | 归属 |
|---|---|---|---|---|
| `47816298527` | Build | completed / success / push | `c56bba4` | W99 收尾 tip（本波首推补登记，契约㉒） |
| `47816298453` | Secret scan | completed / success / push | `c56bba4` | 同上 |
| `47845929628` | Build | completed / success / push | `7942395` | **本波代码批：五 job 全 success** |
| `47845929749` | Secret scan | completed / success / push | `7942395` | 同 head 双绿 |
| `47846831863` | Build | completed / success / push | `549d185` | 证据批 Build（五 job success） |
| `47846831675` | Secret scan | completed / **failure** / push | `549d185` | **真红**：3b-ext 命中证据纸里的本机路径（`localbuild` 环境回显四行）；已脱敏为 `<workspace>` 并重生成清单 |

> 契约㉒：W99 tip `c56bba4` 的 Build `47816298527` / Secret `47816298453` 由**本波首推**补登记（见台账段）。

## 六、边界

- 不触发 `release.yml`；零新增模块 / G 编号 / CI job。
- MCP 端到端 ⛔vacuous（用户明示不测）⇒ 「新对话后 MCP 重新下发」只有代码路径与单元判据，**无真机行使**，不得写「已验证」。
- 1M 满窗真压、内核级 400 真机面维持永久边界。
- 隐私：截图 / 端点标识 / 设备型号 / 凭据 / 整段 logcat 零入仓；真机证据只记形态与计数。
