# W67 派单卡 — 外审分歧裁决 + 真代码收口（jsonMode 让路 / stripDecoration 哨兵 / N-1 运行时）+ 真机行使

> 波次：W67（2026-11-29）｜前序锚：W66 tip `64d2e9c`（交付锚 `11e3364` 双 run 全绿）。
> 授权：用户本波指令「读记忆与上四波交接、OPEN 行，继续按前面的裁决计划执行、全面推进；依旧不要『判据升级→全空转→重新取证』的零改动循环；深度分析并裁决分歧及方向；先本地 UI/功能测试与 adb 调试，据真机结果边测边改，真机没问题再推仓 + CI；多模型免费端点密钥留真机（端点标识不落盘）；MCP 内网关闭暂不测」。
> M1 裁决权分层：安全边界 / 方向变更 / 发版属用户单点，其余由主理人裁决并留痕。

## 一、三份外审件的分歧与裁决（第 0 车）

| 来源 | 核心主张 | 本波处置 |
|---|---|---|
| `W66深度审查与W67路线修补建议.md` | P1-1（R1 改 `LINE_CAPS` 与 `W16-03` 字面冲突）、P1-2（三处字面确认）、P2 七条；建议第 0 车先请用户两句话 | P1-1 采「拆分后重分配」定性并落行级留痕（裁 2）；P1-2 沿用 W65 裁决并登记边界（裁 3）；P2 逐条登记 |
| `W64-W66三波审查与挂账分析_20261129.md` | N-1 第 14 次承，主张 `parallel_tool_calls` 保存链 BLOCKED | **判定式在现役树与真机双向证伪**，以「外审命题不成立」结案（裁 1） |
| `W66-深度审查-R1结构腾行与P1可复核性收口核验.md` | R1 零语义改动坐实、P3 两处表述瑕疵、建议兑现腾行红利做真代码 | 采信；P3 两处并入本波收口 |
| `harness-w66-brief.md` | 建议 B 批 `.kt` 小件、@Test 905→≥915、真机第一批 | 采部分：真代码三件 + 4 条测试（@Test 905→909），B 批其余已修或不可验证的如实登记 |

### 裁 1 · N-1 以「外审判定式被现役树证伪」结案，不再做第 14 次同型重测

依据三条，缺一不可：

1. `core-model/.../EndpointAdvancedValidation.kt:68` 就是完整的 `"parallel_tool_calls"`；`:114` 用 `!in ALLOWED_EXTRA_BODY_KEYS` 精确匹配。
2. 保存链唯一生产调用点 `feature-settings/.../SettingsViewModel.kt:107` 在写盘前调用 `validateAdvanced`；全树无第二张白名单、无 `filterKeys` 二次过滤、无 `@Transient`。
3. **真机三证**（W67 实测）：保存 → 返回 → 重进编辑页读到同值；`am force-stop` 冷启动后重进仍读到同值；应用私有 `endpoints.json` 落盘为 `customProtocol.extraBody.parallel_tool_calls = false`。

外审的判定式与外审自己转述的「我方十余轮主张」都以该键被白名单排斥为前提；前提不成立，则「BLOCKED」不成立。**本项不写成「真机 wire 逐字验过」**：请求体明文不落日志（隐私纪律），运行时这一段由本波新增 JVM 断言 `parallelToolCallsCustomProtocolReachesRequestBody` 覆盖。外审若要继续主张，须给出与该键相关的可复现反例（而非换键重测）。

### 裁 2 · `LINE_CAPS` 变动定性 = 拆分后重分配，方向为收紧

- 事实：`feature-chat` 4000 → 3520（−480，低于 W16 临时扩容前的 3900），新增 `core-chat|500|680`；模块级合计 4200，`TOTAL_LINE_CAP=42500`、`VACUOUS_BASELINE`、`AGENT_RUNNER_CAP` 均未动。
- 定性：W16 的 4000 是**用户显式裁决的临时扩容**（原文「下波触顶必须先拆，不得再调上限」）；W66 正是先拆后收，把上限收回到 3520。因此这是「兑现 W16 裁决的回收半句」，不是「为进度调上限」。
- 反事实：若回滚到 4000 且不加 `core-chat` 条目，`core-chat` 596 行会**脱离 G10 计数**（`arch-guard.sh` 只遍历 `LINE_CAPS`），守卫反而更弱。
- 结论：在 M1 分层下由主理人裁定，**落 `W16-03` 行级留痕**（见本波台账段），不新开行、不改状态列。

### 裁 3 · P1-2 三处口径沿用 W65 裁决，不重复追认

| 项 | 本波口径 | 依据 |
|---|---|---|
| `§2.5a` 判据 | 沿用「悬空指针 0」＝权威目标不可达 0；**登记其对「引用全删」不敏感的空命中边界**（只登记，不加固） | W64 段裁定 + W65 裁 4 + W66 脚本计算值 |
| `@Test` 904→905 | 沿用 W65 裁 4 追认 | W65 段 |
| W64 外审 6 行 CLOSED | 沿用 W65 裁 5 维持 | W65 段 |

三项均**不写成「用户已确认」**；用户本波指令属泛授权，与 W65/W66 同型。

### 裁 4 · 本波形态 = 真代码收口波（不做判据升级、不做纯文档波）

三处代码都有**可复现缺陷**支撑，不是「为了有 diff 而改」：

| 项 | 缺陷事实 | 判据 |
|---|---|---|
| W11-04 `jsonMode` × `tools` | 两分支并列，同时为真时请求体带 `tools` + `response_format`，部分端点 400；共存路径 JVM 零覆盖 | 有 tools + jsonMode ⇒ 无 `response_format`、`tools`/`tool_choice` 照发 |
| `stripDecoration` 无哨兵 | 未装饰正文含引导锚点即被砍尾（**真机复现**：气泡只剩 `AB`） | 正文含锚点 ⇒ 原样返回；尾部合法引导 ⇒ 只剥尾部 |
| N-1 运行时 | 保存链已证，但 `buildBody` → wire 这一段无断言 | customProtocol 的 `parallel_tool_calls=false` ⇒ 请求体布尔 `false` |

### 裁 5 · 真机先行，顺序固定

先本机 `assembleDebug` + 真机安装行使（回声 / N-1 保存链 / stripDecoration 前后对照 / 深色思考块），再把真机结论写进验收物；**真机未行使的格一律 ⛔vacuous，不写成通过**。

### 裁 6 · `importSubtitle` 双因掩盖顺延

`feature-settings/.../SessionImportRow.kt:107` 的 `if (droppedBlank > 0) ... else if (dropped > 0)` 在两者同时大于 0 时只显示前者。修法要动 `private @Composable` 与 `strings.xml`，JVM 侧不可验证（需 Robolectric / 仪器测试），本波顺延并登记，不半改。

### 裁 7 · 端点与 MCP 口径不变

多模型免费端点仅用于真机行使，密钥留设备、不回灌；端点标识（型号名 / URL / provider）一律占位符；MCP 内网设备关闭，端到端 `tools/list` 本波不测（⛔vacuous）。

## 二、本波改动面（文件域切分，避免并行写冲突）

| 文件 | 动作 | 归属 |
|---|---|---|
| `core-engine/.../provider/OpenAiCompatibleAdapter.kt` | 改（1 条件 + 注释） | 开发席 |
| `core-engine/.../provider/OpenAiCompatibleAdapterTest.kt` | 改（+2 测试） | 开发席 |
| `core-agent/.../skill/SkillMention.kt` | 改（抽 `GUIDE_TAIL` 常量 + 哨兵正则） | 开发席 |
| `core-agent/.../skill/SkillMentionTest.kt` | 改（+2 测试） | 开发席 |
| `.github/workflows/build.yml` | 改（`EXPECTED_TESTS` 905→909） | 开发席 |
| `docs/06-deferred-ledger.md` | 改（W67 段 + `W16-03`/`W24-01` 行内留痕） | 主理人 |
| `scripts/arch-guard.sh` | 改（`:186-193` 滞后注释订正，仅注释） | 主理人 |
| `docs/01-architecture.md` | 改（结构图注记升级为永久注记） | 主理人 |
| `docs/w67-dispatch.md` / `docs/analysis/w67-acceptance.md` / `docs/handoff-20261129-wave67.md` | 新增 | 主理人 |
| `evidence/raw/w67/**` | 新增 | 主理人 |

## 三、出口判据（本波必须同时成立）

1. 三处代码改动落地，4 条新测试**各自有必红变异**（删条件 / 还原旧实现 ⇒ 对应测试必红，还原后逐字节一致）。
2. `@Test` 精确 909，`build.yml` 同提交改字面量；四闸门全绿（assembleDebug 确定性双 hash / arch-guard `violation=0` / selftest 30/30 / fulltest 909-0-0-0）。
3. 真机：回声、N-1 保存链三证、stripDecoration 修复前后对照、深色思考块展开 —— 逐条四态标注；未行使项 ⛔vacuous。
4. 台账：状态列不变（216/45/160/11）、零新开 `W67-` 行、段数 42；`W16-03` 与 `W24-01` 行内留痕（不销账）。
5. 收尾契约三处数字相等；最终 tip 交 atom 实取、不硬写 sha。
