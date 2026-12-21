# W67 验收物 — 外审分歧裁决 + 真代码收口（jsonMode 让路 / stripDecoration 哨兵 / N-1 运行时）+ 真机行使

> 基线：W66 tip `64d2e9c`（交付锚 `11e3364` 双 run 全绿）。
> 判定四态：✅ 通过 / ⚠️ 部分 / ⛔ 不适用 / ⛔ vacuous（判据未触发）。
> 本波性质：**真代码波**（三处缺陷修复 + 4 条新增测试），不是判据升级波。

## 步 1 · 三份外审件的分歧裁决

| 稿 | 建议 | 本波处置 |
|---|---|---|
| `W66深度审查与W67路线修补建议.md` | 第 0 车先请用户两句话（R1 预算授权 / 三处口径） | 按 M1 分层由主理人裁定并落行级留痕（`W16-03` / `W24-01`），三项口径沿用 W65 裁决（裁 2、裁 3） |
| `W64-W66三波审查与挂账分析_20261129.md` | N-1 第 14 次承，主张保存链 BLOCKED | **双向证伪**：代码侧（白名单含该键 + 唯一调用点）+ 真机侧（落盘 / UI 读回 / 冷启动读回三证）；以「外审命题不成立」结案（裁 1） |
| `W66-深度审查-R1结构腾行与P1可复核性收口核验.md` | P3 两处表述瑕疵 + 兑现腾行红利做真代码 | 采信；P3 之一（`01-architecture` 上图）升级为永久注记，之二（`SessionCompression` KDoc 链接）登记 |
| `harness-w66-brief.md` | B 批 `.kt` 小件 / `@Test` ≥915 | 采部分：三处真缺陷 + 4 条测试（905→909）；`syncMcpTools` 吞 CE 与 `FAILURE_DIGEST` 复核后确认已修，不重复做 |

详细裁决见 `docs/w67-dispatch.md` 裁 1–7。

## 步 2 · 代码改动面

| 文件 | 动作 | 说明 |
|---|---|---|
| `core-engine/.../provider/OpenAiCompatibleAdapter.kt` | 改（+5/−1） | `if (endpoint.jsonMode && tools.isEmpty())`：tools 优先、jsonMode 让路；注释写明协议冲突与「本轮让路≠丢弃设置」 |
| `core-engine/.../provider/OpenAiCompatibleAdapterTest.kt` | 改（+41） | `jsonModeYieldsToToolsWhenBothEnabled`、`parallelToolCallsCustomProtocolReachesRequestBody` |
| `core-agent/.../skill/SkillMention.kt` | 改（+32/−3） | 引导尾部抽 `GUIDE_TAIL` 单常量；`stripDecoration` 改哨兵正则（`$` 锚定），匹配不到原样返回 |
| `core-agent/.../skill/SkillMentionTest.kt` | 改（+29） | `stripDecorationLeavesBodyWithAnchorLiteralAlone`、`stripDecorationStripsOnlyTheTrailingGuide` |
| `.github/workflows/build.yml` | 改（1 行） | `EXPECTED_TESTS` 905 → **909**（同提交对账） |
| `scripts/arch-guard.sh` | 改（仅注释） | `:191-193` 滞后注释订正：拆分已落地、`W16-03` 仍 OPEN 是销账权在用户、「挤掉下沉窗口」风险已解除 |
| `docs/01-architecture.md` | 改（注记） | W66 注升级为永久注记：本节注 + §二 预算表为唯一真值源，上图不重排 |
| `docs/06-deferred-ledger.md` | 改 | `W16-03`、`W24-01` 行内留痕（不销账）+ W67 段 |
| `evidence/raw/w67/**` | 新增 | 见 `MANIFEST_w67.txt` |

**禁改核实**：`TOTAL_LINE_CAP` / `VACUOUS_BASELINE` / `AGENT_RUNNER_CAP` / `LINE_CAPS` 全未动；台账状态列未动；`AgentRunner.kt` 未动。

## 步 3 · 判据与必红变异（每条都真跑）

| 判据 | 正控 | 必红变异 | 结果 |
|---|---|---|---|
| tools 在场不发 `response_format` | 定向测试绿 | 删 `&& tools.isEmpty()` ⇒ `jsonModeYieldsToToolsWhenBothEnabled` FAILED | ✅ 变异 rc=1，还原后 sha256 与变异前一致 |
| 未装饰正文含锚点原样返回 | 定向测试绿 | 还原旧 `lastIndexOf` 实现 ⇒ `stripDecorationLeavesBodyWithAnchorLiteralAlone` FAILED | ✅ 定向红，还原后 sha 一致 |
| 只剥尾部合法引导 | 定向测试绿 | 改 `indexOf`（首家命中）⇒ 两条 stripDecoration 新测试同时 FAILED | ✅ 定向红，还原后 sha 一致 |
| `parallel_tool_calls=false` 落到请求体 | 定向测试绿 | 由 `credentialishExtraBodyViolation` 的保留键表覆盖，未单独变异 | ⚠️ 正控已行使，无独立变异 |

变异记录：`w67_mut1.log`（adapter）、`w67_mut2b.log`（旧实现）、`w67_mut3.log`（首家命中）。
还原核验：`SkillMention.kt` sha256 `a3be60a6…`、`OpenAiCompatibleAdapter.kt` sha256 `e23bb519…` 与变异前逐字节一致。

## 步 4 · 真机行使

| # | 判据 | 结果 | 四态 |
|---|---|---|---|
| D1 | 浅色回声 | `pong! I'm here and responsive…`，`1.8k in / 73 out` | ✅ |
| D2 | 深色主题 + 思考块展开 | 文字可见、无黑面板 | ✅ |
| D3 | N-1 保存链（落盘 / UI 读回 / 冷启动读回） | 三证一致，`endpoints.json` 含该键 | ✅ |
| D4 | `stripDecoration` 缺陷复现（修复前） | 气泡只剩 `AB` | ❌ 缺陷成立 |
| D5 | 修复后同输入 | 气泡完整显示 | ✅ |
| D6 | 修复后回声回归 | `pong` | ✅ |
| D7 | `jsonMode` × `tools` 端到端 | 未取到干净样本（切换端点后 provider 超时） | ⚠️ 部分（JVM 必红覆盖） |
| D8 | MCP 端到端 | 内网关闭 | ⛔vacuous |
| D9 | journal 恢复卡七形态 | 本波无 journal 改动 | ⛔vacuous |

原始记录：`evidence/raw/w67/device_probe_w67.txt`、`n1_savechain_device.txt`、`strip_decoration_device_before.txt`；截图两张（应用栏打码）。

## 步 5 · 四闸门（本机实跑）

| 闸 | 结果 |
|---|---|
| assembleDebug | 删 APK 两轮独立重编，sha256 同为 `3421d8ea…`（确定性 ✓） |
| arch-guard | `result=PASS ok=27 vacuous=1 violation=0 fault=0`；G6 15 模块禁止边 0 命中；G9 `15==15==15`；G12 `199 ≤ 200`；G20 = **143** |
| selftest | **30/30 PASS（283s）** |
| fulltest | **tests=909 failures=0 errors=0 skipped=0**，覆盖 15/15 模块 |

行数（`src/main`，G10 口径）：`core-engine 1672/2600`、`core-agent 6327/6500`（余 173）、`feature-chat 3437/3520`、`core-chat 596/680`、`core-design 12565/12600`、全仓 **39627/42500**（较 39596 +31：本波功能行 + 注释/正则）。

`@Test` 精确 **909**（905 + 4），`build.yml` 同提交改字面量。

## 步 6 · 台账

- 状态列：**216 行 / 45 CLOSED / 160 OPEN / 11 CARRIED**（逐值不变，零销账、零新开）。
- 段数：41 → **42**（W67 段落笔）。
- `W67-` 行：0。
- 行内留痕：`W16-03`（预算重分配定性）、`W24-01`（深色已行使、判据级四态未闭合），两行状态维持 `OPEN`。

## 步 7 · 本波计数

**1 提交 / 2 条 run**：主体 `584af64` 一次 push 触发双 run，四字段公开 API 实取 —— Secret `46245835579` success（09:07:47Z）、Build `46245835424` success（09:09:49Z），两者 `head_sha` 均 `584af64`，为**交付判据**。本验收物所在回填提交为纯 `docs/**`，按 W29 降级只声明、不累计、不逐号回写；最终 tip 交 atom 实取、不硬写 sha。

## 步 8 · 明确未做与边界

- **`importSubtitle` 双因掩盖**（`droppedBlank` 与 `dropped` 同时 >0 时只显示前者）：顺延。修法需动 `private @Composable` 与 `strings.xml`，JVM 不可验证，不做半改。
- **`§2.5a` 判据对「引用全删」不敏感**：登记为空命中边界，本波只登记不加固。
- **`SessionCompression` KDoc 跨模块链接**（`[compressBubbles]` / `[ChatUiState.bubbles]`）：登记，未修（纯文档链接，不影响编译）。
- **1M 满窗真压**（R4）：永久不得写成通过，本波未行使。
- **MCP 明文 G15b**：R3-b 维持否决；端到端未测。
- 真机 D7 未取到干净样本，**不写成通过**。
