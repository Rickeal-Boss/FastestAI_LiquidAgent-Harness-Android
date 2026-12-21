# W67 交接 — 外审分歧裁决 + 真代码收口（jsonMode 让路 / stripDecoration 哨兵 / N-1 运行时）+ 真机行使

## 一、本波做了什么（一段话）

按用户「继续按前面的裁决计划执行、全面推进、不要判据升级→全空转→重新取证的零改动循环；先本地/真机测试，边测边改，没问题再推仓 + CI」推进，本波是**真代码波**：三份外审件里最重的一条（N-1「`parallel_tool_calls` 保存链 BLOCKED」，被称第 14 次承）经**代码 + 真机双向证伪**结案；同时修三处可复现缺陷 —— `jsonMode` 与 `tools` 并存时让路（部分端点会 400）、`stripDecoration` 无哨兵（未装饰正文含引导锚点即被静默砍尾，**真机复现**）、`parallel_tool_calls` 落到请求体的运行时断言缺失。新增 4 条测试，`@Test` 905 → 909，`build.yml` 同提交对账。真机行使：浅色/深色回声、思考块展开、N-1 保存链三证、`stripDecoration` 修复前后对照。四闸门全绿、确定性出包同 hash。

## 二、分歧裁决（逐条给值）

见 `docs/w67-dispatch.md` 裁 1–7 与 `docs/analysis/w67-acceptance.md` 步 1。要点：

- **裁 1 · N-1 结案**：外审判定式 `'parallel_tool_calls' in ALLOWED_EXTRA_BODY_KEYS` = False 在现役树不成立（键在 `EndpointAdvancedValidation.kt:68`，保存链唯一生产调用点 `SettingsViewModel.kt:107` 写盘前调用 `validateAdvanced`，全树无第二张白名单 / `filterKeys`）。真机三证：保存后重进读到同值、`am force-stop` 冷启动后仍读到、私有 `endpoints.json` 落盘 `customProtocol.extraBody.parallel_tool_calls = false`。**不再做第 14 次同型重测**；请求体明文不落日志，运行时由新增 JVM 断言覆盖。
- **裁 2 · `LINE_CAPS` 定性**：W66 的 `feature-chat 4000→3520` + 新增 `core-chat 680` 是「先拆再收」的第二半（4000 是 W16 临时扩容，3520 低于扩容前 3900；`TOTAL_LINE_CAP` 未动；全仓仅 +41 行拆分开销）。回滚反而让 `core-chat` 596 行脱离 G10 计数。**拆分后重分配（方向收紧）**，非「调上限」；落 `W16-03` 行内留痕，状态维持 `OPEN`。
- **裁 3 · 三处口径**：`§2.5a` 沿用「悬空指针 0」并登记「对引用全删不敏感」的空命中边界；`904→905` 沿用 W65 裁 4；外审 6 行 CLOSED 沿用 W65 裁 5。三项都不写成「用户已确认」。
- **裁 4 · 形态**：三处代码都有可复现缺陷支撑，不做纯文档波、不做判据升级。
- **裁 5 · 真机先行**：先本机 + 真机，再推仓。
- **裁 6 · `importSubtitle` 双因掩盖顺延**（`private @Composable` + `strings.xml`，JVM 不可验证，不半改）。
- **裁 7 · 端点与 MCP 口径不变**：密钥留设备、端点标识不落盘、MCP 不测。

## 三、代码（三处，逐处给因果）

| 文件 | 改动 | 为什么 |
|---|---|---|
| `core-engine/.../OpenAiCompatibleAdapter.kt` | `if (endpoint.jsonMode && tools.isEmpty())` + 注释 | `json_object` 强制只输出 JSON 对象，与 `tool_calls` 协议冲突；部分端点同时收到两者直接 400。工具循环是 harness 主体 ⇒ tools 在场时本轮让路；无 tools 的轮次照发，不是静默丢弃设置 |
| `core-agent/.../SkillMention.kt` | 引导尾部抽 `GUIDE_TAIL` 单常量；`stripDecoration` 改哨兵正则（`$` 锚定） | 旧实现裸 `lastIndexOf(GUIDE_SEPARATOR)`，只要命中就截断 —— 用户正文写了 `\n\n(Referenced skill(s): ` 会被静默丢字（W19/W20 遗留，本波真机复现：气泡只剩 `AB`） |
| `core-engine/.../OpenAiCompatibleAdapterTest.kt` | +2 测试 | `jsonMode` 共存路径此前零覆盖；`parallel_tool_calls` 的 wire 段落此前无断言 |
| `core-agent/.../SkillMentionTest.kt` | +2 测试 | 一条钉「未装饰正文原样返回」（对旧实现必红），一条钉「只剥尾部那条」（对首家命中实现必红） |

`decorate` 输出逐字节不变（尾部文案由跨行拼接改为同一常量，语义相同）；`wellFormed` / 事件序列 / 压缩 / journal 全链一字未动。

## 四、账本与守恒

- 台账状态列实跑：**216 行 / 45 CLOSED / 160 OPEN / 11 CARRIED**，与 W66 逐值相等；段数 41 → **42**；零 `W67-` 行。
- `EXPECTED_TESTS` **905 → 909**（+4，同提交对账）；`EXPECTED_CLAIMS` 15 未变；G20 仍 143。
- 行数：`core-engine 1672/2600`、`core-agent 6327/6500`（余 173）、`feature-chat 3437/3520`、`core-chat 596/680`、`core-design 12565/12600`、全仓 **39627/42500**（+31）。
- `LINE_CAPS` / `TOTAL_LINE_CAP` / `VACUOUS_BASELINE` / `AGENT_RUNNER_CAP` 全未动。

## 五、改动面

| 文件 | 动作 | 说明 |
|---|---|---|
| `OpenAiCompatibleAdapter.kt` / 其测试 | 改 | 让路条件 + 2 测试 |
| `SkillMention.kt` / 其测试 | 改 | 哨兵 + 单常量 + 2 测试 |
| `.github/workflows/build.yml` | 改 | `EXPECTED_TESTS` 909 |
| `scripts/arch-guard.sh` | 改（仅注释） | 订正 `:191-193` 滞后注释（拆分已落地、`W16-03` 仍 OPEN 是销账权、下沉窗口风险已解除） |
| `docs/01-architecture.md` | 改（注记） | W66 注升级为永久注记（两真值源口径） |
| `docs/06-deferred-ledger.md` | 改 | `W16-03` / `W24-01` 行内留痕 + W67 段 |
| `docs/w67-dispatch.md` / `docs/analysis/w67-acceptance.md` / 本交接 | 新增 | 裁决 / 验收 / 交接 |
| `evidence/raw/w67/**` | 新增 | 逐件见 `MANIFEST_w67.txt` |

## 六、四闸门 + 真机

- 闸 1 `assembleDebug`：删 APK 两轮独立重编，sha256 同为 `3421d8ea…`（确定性 ✓）。
- 闸 2 `arch-guard`：`result=PASS ok=27 vacuous=1 violation=0 fault=0`；G6 15 模块禁止边 0 命中、G9 `15==15==15`、G12 `199 ≤ 200`、G20 143。
- 闸 3 `selftest`：**30/30 PASS（283s）**。
- 闸 4 `fulltest`：**tests=909 failures=0 errors=0 skipped=0**，15/15 模块。
- 真机：D1 浅色回声 ✅、D2 深色思考块展开 ✅、D3 N-1 保存链三证 ✅、D4 缺陷复现 ❌、D5 修复后同输入 ✅、D6 回声回归 ✅、D7 `jsonMode`×`tools` 端到端 ⚠️（provider 超时，未取干净样本）、D8 MCP ⛔vacuous、D9 journal 七形态 ⛔vacuous。

## 七、CI（公开 API 四字段，curl 直连实时数据）

主体提交 `584af64` 一次 push 触发双 run，四字段实取：

| run | workflow | status | conclusion | head_sha | 时间（Z） |
|---|---|---|---|---|---|
| `46245835579` | Secret scan | completed | **success** | `584af64` | 09:07:47 |
| `46245835424` | Build | completed | **success** | `584af64` | 09:09:49 |

本交接所在提交为纯 `docs/**` + 回填，按 W29 降级只追加 Secret 一条、不累计总数、不逐号回写 —— W57/W58/W65 三次「回填改数」递归的终止点维持。

## 八、明确未做

- `importSubtitle` 双因掩盖（顺延，理由见裁 6）。
- `§2.5a` 对「引用全删」不敏感（只登记边界，不加固）。
- `SessionCompression` KDoc 跨模块链接（登记，未修）。
- 1M 满窗真压（R4 永久不得写成通过）、MCP 端到端（内网关闭）、`GlassLayerBudget` 设备探针（本波未触发）。
- 真机 D7 未取到干净样本，不写成通过。

## 九、收尾契约（三处数字相等）

**本波计数：1 提交 / 2 条 run** —— 主体 `584af64` 双 run 全绿（Secret `46245835579` / Build `46245835424`）为交付判据；本交接所在回填提交为纯 `docs/**`，按 W29 降级只声明、不累计。handoff / 验收物步 7 / 台账 W67 段三处同值；最终 tip 交 atom 实取、不硬写 sha。

## 十、交给外部审查团队的制品 + 边界声明

**制品**：本交接、`docs/analysis/w67-acceptance.md`、`docs/w67-dispatch.md`、`docs/06-deferred-ledger.md` 的 W67 段与两行留痕、`evidence/raw/w67/` 全部文件（含 `MANIFEST_w67.txt`）、`docs/01-architecture.md` 注记、`scripts/arch-guard.sh` 注释订正。

**不含**：会话历史 / 凭据 / 未打码账号字段 / 端点标识（型号名、URL、provider 一律占位符）/ 设备序列号 / SSID / 本机路径 / 私人图片 / 整段 logcat /「建议下一链做什么」。

**边界**：① 三处代码均有必红变异，adapter 条件与 stripDecoration 各自独立变异；② `parallel_tool_calls` 的 JVM 断言只覆盖「请求体构造」，不等于「线上 wire 逐字」；③ N-1 结案的依据是**外审判定式被证伪**（代码 + 真机三证），不是「重测后仍然失败」；④ 真机 D7 未通过、D8/D9 未行使，均不写成通过；⑤ 台账状态列零变化，销账权仍在用户。
