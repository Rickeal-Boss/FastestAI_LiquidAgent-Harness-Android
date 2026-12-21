# W96 交接 — 审查债核修波：forcedCap 拆双量 / 改尺 / carrier 硬化 / 判据回归

> 基线 `main 79287ab`（W95 批E tip）。本波 = 四份 W95 外审报告的**分歧裁决 + 审查债核修**（见 `docs/w96-dispatch.md` §〇）。
> 现役仓 `harness-v2`。开功能车：否。调上限：否。销账：否。推仓与 CI 状态见 §七。

## 一、本波做了什么（一段话）

按用户「读记忆 + 上波 handoff + OPEN 行 + 四份审查报告、深度分析裁决分歧及方向、API 单模型（40rpm 免费端点、密钥留真机）、MCP 不测仅理论推演、本地功能 adb 调试 + 真机测试、真机没问题推仓 CI、handoff 不把推断写成事实、收尾契约 + 交外审制品清单」推进。四份报告分歧由主理人逐条回现役源码核实 + 方案席独立复核（11/12 预判一致、4 处精修采纳），**主车 = 三处审查债核修**：① `forcedCap` 拆双量（`compressCharCap` 整请求口径 / `shrinkCharCap` body 口径），订正 W95「修法成立」被行为测试掩盖的假象；② `calibrationChars`→`promptChars` 改尺（纯图片被丢仍重发）；③ carrier 载体硬化（固定白名单 W9-08/W5-02 + 结案语义锚 + 行内零注记反向断言，三变异必红）。判据回归：G6 两条回环禁边入 selftest CASES（35→37）。收尾：批E tip run `47530926918` 补表、端点终态锚 head/at、check_anchors head/at、批E 窗口定级改登「已触发」。Kotlin `@Test` 维持 **998**；Python **72**；零新增 G 编号、零销账、上限零动。

## 二、裁决与核修（逐件实测）

| # | 项 | 旧态 → 新态 | 判别 / 四态 |
|---|---|---|---|
| 1 | `forcedCap` | 单一量减 system（compress charBudget 塌成 1、L1 char 维退化）→ 拆 compressCharCap(整请求)/shrinkCharCap(body) | C.1 账行 char_budget>30000（旧=1）必红 ✅ |
| 2 | 进度判据 | `calibrationChars`（只算文本）→ `promptChars`（含图片当量） | C.2 纯图片被丢仍重发（旧尺不重发）必红 ✅ |
| 3 | carrier 载体 | 只查文件存在+形态 → 白名单子集 + 结案锚 + 行内零注记反向断言 | 三变异必红、正控 rc=0 ✅ |
| 4 | G6 回归表 | 4 条 G6、两禁边只在一次性证据 → 入 CASES（35→37） | 两新 case 真响、37/37 ✅ |
| 5 | 可见性 5 处 | 散在 KDoc → 01-architecture.md 清单登记 | ⚠️ 登记采纳 / G 守卫驳回（M3 冻结净 0） |
| 6 | 批E tip run | 未登记 → §七表内行 | API 四字段实取 ✅ |

**零新增挂账号、状态列零动、零 `W96-` 行；`LINE_CAPS` 与 `TOTAL_LINE_CAP 42500` 零动；零新增 G 编号 / CI job。**

## 三、未美化判据如实登记

1. **W9-08 真机 400 未构成**：device 侧 `overflow_forced_compress`/`overflow_shrink_inplace` **0 命中** —— 未触发不是通过；JVM 判据已行使；永久边界。
2. **真机只测一个免费端点**（用户指令）：单模型逐字回声 `PONGW96`（run `d20c6773…`，tools=0、activeMs=8975、settled）；第一 run `c8e47f48…` 回显 `W96ECHO-TOKEN-774`（题面尾字符未复现，模型侧非逐字，如实登记）。
3. **手动压缩 no-op**：本会话 2 条气泡「nothing to drop」是正确处置；`manual_compress=noop` 在迁移后状态层真机行使。
4. **自动压缩 below_trigger**：`auto_compact=noop reason=below_trigger` 在迁移后路径真机行使。
5. **C.3 测试辅助同源**（requestChars 改 promptChars）：无独立判别用例，随 C.1/C.2 覆盖，⚠️ 非独立必红。
6. **MCP 未测**：⛔vacuous，仅理论推演；1M R4 永久边界；4B / 第三方端点不测。
7. **分享字节闭环 / 停止三证**：本波未重复 / 未行使，沿用既有证据，不冒充。
8. **DET up-to-date 口径**：两轮 clean 后 60 条 UP-TO-DATE 均为 preBuild/preDebugBuild 配置任务，actionable 编译任务 0 up-to-date（全量执行）；两轮 sha 逐字节一致。

## 四、账本与守恒

- 台账 **216 / 53 CLOSED / 153 OPEN / 10 CARRIED**（awk 实跑），段 70→**71**，零 `W96-` 行。
- `check-row-annotations --latest` rc=0（W95 段 2 ID / 行内注记 0 / 段+派单卡载体 2）。
- `verify-manifests` **38/545/ok=544/bad=0/selfref=1 rc=0**（W96 绿纸，含 10 件新证据）；`check-anchors` **54/44/44/0/10**（head/at 机器生成，W96 绿纸到件前口径）；`--verify-all` **32/32 ok rc=0**（W96 绿纸 late_anchor 登记后）。
- Python unittest **72/72**；Kotlin `@Test` **998**（零增删）；全仓 main **40784/42500**（core-agent-loop 2917/3100）。
- DET sha `c914fcdd…` / 68,610,218 B（两轮真 clean 同 sha + 装机包拉回同值）；journal **260/260 / 0 孤儿**（基线 256 → +4 = 两 run 各 started/settled）。

## 五、四闸门 + DET + 真机

| 闸 | 结果 |
|---|---|
| 0 门禁默认态 | 3b-ext 三路全 0 + 端点门禁 `scanned=1588 / legacy_exempt=1354 / unregistered=0` rc=0（`g0_gate_default_w96.txt`，head/at 齐全） |
| 1 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；40784/42500、core-agent-loop 2917/3100 |
| 1b arch-guard selftest | **37/37 PASS（434s）**（35 变异 + 2 VAC，head/at 齐全） |
| 2 fulltest | **998/0/0/0**（19 模块 + 1 登记豁免） |
| 3 DET | 两轮真 clean 同 sha `c914fcdd…` / 68,610,218 B + 装机包拉回同值 |
| 4 verify-manifests | **38 / 545 / ok=544 / bad=0 / selfref=1 rc=0**（`verify_manifests_w96_final.txt`） |

## 六、四栏制边界

### ⓐ 永久边界（条件不成立，不得写成通过）
- 1M 满窗真压（R4）；MCP 端到端（⛔vacuous）；二者终局表述。
- W9-08 / W5-02 真机面：条件触发 + 永久不得写成通过（R4 句式）；W9-08 device 零账行。

### ⓑ 已结案（裁决层关闭，不动状态列）
- ①② 应用内 md/HTML 源码预览；`--sync` 机械写三处；`sensitive_scan` 双实现统一（后两项字面销案，不自动执行）。

### ⓒ 条件触发钩子 + 跨波登记债
- G6/G7/G24·G20 守卫、`late_anchor` 假绿面收紧｜触发式。
- **`gen-ci-runs` 窗口不足定级**：改登「**W95 批B+C 已触发**」（Build `47529741004` 假红即窗口不足时判 FAULT，批D 修 BASE_SHA 口径收敛）——与 §七实摔一致，不再写「本波未触发」。

### ⓓ 待字面（带截止波 + 到点值）
见 `docs/w96-dispatch.md` §四；本波不翻案。

## 七、推仓与 CI（公开 API 四字段）

**推送**：`79287ab..`（批A：三处核修 + 判据硬化 + 收尾）。CI 运行四字段在推送后由公开 API 实取并回填下表（不预判）。

| run id | workflow | status / conclusion / event | head | 归属 | 处置 |
|---|---|---|---|---|---|
| `47530926918` | Secret scan | completed / success / push | `79287ab` | W95 批E tip | **本波补表内行**（批D 查 BASE_SHA ⇒ 下次 BASE=批E tip，差集必抓；API 实取） |
| `47541390446` | Build | completed / success / push | `1fdec2a` | **W96 交付锚（批A）** | 五 job 全 success（Secret / Lint / Assemble / Unit tests / Arch guard）；Unit tests 的 check-runs 只查 `BASE_SHA=79287ab`，其 run `47530926918` 已在表内 |
| `47541390608` | Secret scan | completed / success / push | `1fdec2a` | W96 交付锚（批A） | 同 head 双绿 |

> **交付锚 = `1fdec2a`：Build `47541390446` success + Secret `47541390608` success（公开 API 四字段实取，`?_t` cache-busting，五 job 全 success）。** 本波唯一代码提交双绿，零红链。
> 最后一批纯 `.md` 提交（§七回填）自身 tip run 由下一波声明（契约⑥）。

<!-- W96-CI-ANCHOR -->

## 八、收尾契约（一次性终止，W96 版）

继承 W95 ①–⑱全部条款；本波增量：
- ⑲ **判据依赖完整历史**：`--verify-all` 在 unshallow 后跑；浅仓 ok=0 属环境假红，不改判据。
- ⑳ **载体完整性机器化**：carrier 最小充分集机读（两 ID + 波次号 + 结案锚）+ 固定白名单对账 + 行内零注记反向断言，三变异必红。
- ㉑ **新禁边入回归表**：新增 FORBIDDEN_EDGES 条目同批入 selftest CASES，case 数与文档出口同提交对账。
- ㉒ **tip run 自动差集**：契约⑥「由下一波声明」在只查 BASE_SHA 口径下 = 下一波首跑必查，收尾批写成表内行而非散文。
- 数字三处相等：交接 §四/§五、验收物 §二、台账 W96 段，以当波机器输出为锚（契约⑯）。

**W96 绿纸锚点（W98 批B 重登记，取代 W96 时点旧值）**：`evidence/raw/w96/verify_manifests_w96_final.txt` 内容 sha256 `b53ccaf2d6bafb7c6fe8cbf40f0c67100147aa9f90827d1f50d51c91696f03ac`（LF blob 口径）/ **3523 B（LF blob 口径）**；summary `manifests=38 rows=545 ok=544 bad=0 selfref=1 faults=0 backslash=31 rc=0`（三处对账锚 = 38/545/544）；纸内 `head = e80514f…`。入仓 git blob `ef2a6e4fa6ad5f2624656b0c35487a8fc10e59f8`；四元组登记见台账 W96 段末尾。

> **W98 批B 变更缘由（历史值不追改，仅说明）**：W96 时点旧四元组（sha `f261fa04…` / 3532 B / blob `41c89929…` / `head = 79287ab…`）因 W98 对 `evidence/raw/w96/g6_python_unittest_w96.txt` 做 redact（移除本机用户目录形态）而失效；按「最后一改 → gen-manifest → verify」重生成 `MANIFEST_w96.txt`（10 rows）与绿纸后，以本行新值为唯一现行锚。旧值按冻结纪律不追改历史结论，只在此说明替换关系。

## 九、交给外部审查团队的制品 + 边界声明

**制品（含）**：① 本交接；② `docs/analysis/w96-acceptance.md`；③ `docs/06-deferred-ledger.md` W96 段；④ `evidence/raw/w96/` 全部件（MANIFEST + 绿纸 + g0/g2/g2b/g4/g6 + det + mutation + device_log_tail）；⑤ `docs/w96-dispatch.md` 派单卡（裁决表 + 六件债逐件表 + ⓓ 值 + 可见性清单）；⑥ 代码核修 diff（ContextBudget/GenerationRound/测试 3 文件）；⑦ 判据硬化 diff（check-row-annotations / arch-guard-selftest 2 脚本）。

**制品（不含）——硬边界**：会话历史 / 凭据 / 端点标识（型号名、URL、provider 名）/ 设备型号 / 本机路径 / 私人图片 / 整段 logcat / 截图 /「建议下一链做什么」类前瞻指令。

**边界声明**：CI 结论见 §七；MCP ⛔vacuous；1M R4 永久边界；「未触发」≠「已通过」；行级留痕 ≠ 销账（本波零销账）；W9-08 / W5-02 真机面永久不得写成通过；上限零动。
