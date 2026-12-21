# W86 验收物 — 代码波：SSE retryMillis 消费 / 4B 模型智商判定

> 基线 `main e63cd0b`（W85 tip）。代码批 `ac43cd9`。现役仓 `harness-v2`。
> 判定四态：✅通过 / ⚠️部分 / ⛔不适用 / ⛔vacuous。每项只写三态：已交付(路径行号) / 部分(差什么) / 未做。

---

## 一、速览

| 面 | 结论 |
|---|---|
| 代码 | ✅ 真代码波：连续三波零 `.kt` 后首次落生产改动，`retryMillis` 从零消费到驱动退避；必红变异 M1/M2/M3/M5 实跑红→还原→绿 |
| 判据 | ✅ 3 个新 @Test 真行非空转；M4(:319) ⛔vacuous 如实登记；纯 retry 帧边界如实登记 |
| 闸门 | ✅ arch-guard PASS 27/1/0、fulltest 961/0/0/0、门禁 selftest GREEN、selftest 31/31、verify 28 份 rc=0 |
| 真机 | ✅ 4B 模型同波对照判定为模型侧智商问题；停止三证齐；journal 98 对 0 孤儿 |
| 4B 模型裁决 | 【实测】模型侧智商问题（⛔不适用=模型侧），非 app 缺陷；建议未来不测该 4B 模型（随交接呈用户，不代销账） |
| 分歧裁决 | 见 `docs/w86-dispatch.md §二`；代码波回座，其余悬置/否决/随批 |

---

## 二、生产代码改动（已交付）

| 文件 | 改动 | 行号指针 |
|---|---|---|
| `core-engine/.../RemoteLlmEngine.kt` | 顶层 `internal fun mergeRetryMillis(http, sse) = http ?: sse`；`runAttempt()` 声明 `streamRetryMillis`/`headerRetryMillis`（try 前，catch 可见）；SSE 循环捕获最近非空 retry 帧；五处 Retryable 的 retryAfterMillis 统一为合并值 | `:42-43` 合并函数；`:231/:234` 声明；`:260` header 固定；`:280` 捕获；`:269/:303/:356/:396/:407` 五处 |
| `core-engine/src/test/.../RemoteLlmEngineSseRetryTest.kt` | 3 @Test（新增） | `:73` 正控1；`:97` 正控2；`:120` 纯函数 |
| `.github/workflows/build.yml` | EXPECTED_TESTS 958→961 + W86 注释 | `:221-223` |

**零改动声明**：`generate()` 主循环 / `shouldRetry()` / `AttemptCancellation` / stop 链 / `RetryPolicy.kt` 全部零改动（W24-02 不变量、W80 stop 跨重试铁律保留）。未新增 Gradle 模块 / CI job / 依赖。

---

## 三、判据与变异（四态）

| 项 | 四态 | 证据 |
|---|---|---|
| 正控1 `sseRetryFrameDrivesBackoffOnZeroOutputRateLimit` | ✅ 真行 | `retry:3000` 与 error 帧同帧经 `decodeFrame` 放行（hasData=true）；走 `:276` 零产出限流帧；hits=2、gap 2000..6000 |
| 正控2 `httpRetryAfterHeaderWinsOverSseRetryFrame` | ✅ 真行 | Retry-After:1 + SSE:3000，merge 取 HTTP≈1s，gap<2200；优先级被真实区分 |
| 纯函数 `mergeRetryMillisPrefersHttpThenSseThenNull` | ✅ 真行 | 三组合穷举 |
| M1 删捕获行 | ✅ RED→还原→绿 | 开发席 RED 505ms；主理人独立复核 RED 506ms（`_scratch/m1_mutation_test.log`）、还原 sha `3bcbb9f0…` = 备份 |
| M2 merge 翻转 `sse ?: http` | ✅ RED→还原→绿 | 正控2 RED 3080ms + 纯函数 RED |
| M3 `:276` 改 null | ✅ RED→还原→绿 | 正控1 RED 503ms |
| M4 `:319` 改 null | ⛔vacuous（如实登记） | `:319` 进入条件保证 hasEmittedAny=true ⇒ shouldRetry 的 !emittedText 恒 false ⇒ 字段不进 backoffMillis；改不改都绿，不冒充通过 |
| M5 `awaitStopDuringBackoff`→delay | ✅ RED→还原→绿 | `RemoteLlmEngineBackoffStopTest` RED（TimeoutCancellationException） |
| 纯 retry 帧（无 data）被 `:204` 丢弃 | 已知边界（如实登记，非判据） | 本波按裁决不动解析器；正控用「retry 与 data 同帧」合法形态 |
| `:319/:359` 合并值 | 数据一致性改动（非行为判据） | 当前不被引擎退避循环消费，不冒充行为级判据 |

**还原态 sha**（全部变异还原后）：`3bcbb9f042356d11c228deeb93721ddaf481ff4ce7f1bf9db17af04dbf3a9f04`，MUTATION 字面零命中。

---

## 四、守恒与闸门（机器实跑）

| 项 | 值 | 出处 |
|---|---|---|
| arch-guard | PASS ok=27 vacuous=1 violation=0 fault=0；全仓 40252/42500；core-engine 1878/2600、core-net 913/1200；G12 183/200；core-design 12600/12600 | `evidence/raw/w86/g2_arch_guard_w86.txt` |
| arch-guard-selftest | 31/31 PASS（329s） | `g2b_arch_guard_selftest_w86.txt` |
| fulltest | tests=961 failures=0 errors=0 skipped=0（15 模块，core-overlay 无测试源集为既定口径） | `g4_fulltest_w86.txt` |
| 门禁默认态 | route1=0 route2=0 route3=0 rc=0（脱敏前 g2 抬头本机路径曾判红，脱敏后复跑全绿） | `g0_secret_gate_w86.txt` + `g0_..._predesens.txt` |
| 门禁 selftest | GREEN `SELFTEST_FAILS=0` rc=0（脱敏前 SELF_FAULT STATE1u 同源，脱敏后复跑 GREEN） | `g3_secret_gate_selftest_w86.txt` + `g3_..._predesens.txt` |
| verify-manifests | 28 manifests / 440 rows / ok=439 / bad=0 / selfref=1 / faults=0 / backslash=31 rc=0 | `g5_verify_manifests_w86.txt` |
| Python unittest | 16/16 OK（不计入 EXPECTED_TESTS） | `g6_python_unittest_w86.txt` |
| check-anchors | scanned=35 checked=27 ok=27 mismatches=0 empty=8 | `check_anchors_w86.txt` |
| check-anchors selftest | `SELFTEST_FAILS=0` | `check_anchors_selftest_w86.txt` |
| @Test 严格计数 | 958→961（+3），= EXPECTED_TESTS 961 | 机器 grep + build.yml:221 |
| 台账 | 216/53 CLOSED/153 OPEN/10 CARRIED；段 60→61；零 `W86-` 行 | 台账 W86 段 |

---

## 五、真机（有线 adb / Android 13 / 唤醒三步法；设备型号属隐私边界不复述）

### 5.1 出包 DET

- DET-1 删包重建两次同 sha：`e1ec0bb144674c936a48b3568232f55399ed50fc6baec09c533ae1de815a8c60` / 68,558,522 B（两次逐字节同值）。
- DET-2 装机包 `pm path` 拉回同 sha（e1ec0bb1…）。
- W85 旧锚 `d3f25e58…`（零 `.kt` 波）→ 本波新锚 `e1ec0bb1…`（字节数不变、内容变，证明确实入包）。

### 5.2 4B 模型智商判定（用户额外要求）

同波同机背靠背对照，题面英文 ASCII，端点用代称（不写真名/URL/provider 标识）：

| 题 | 对照组（大模型端点 X） | 4B 端点 Y |
|---|---|---|
| T1 逐字回显 `Reply tone verbatim: W86ECHO1` | `W86ECHO1` ✅ | `This is the final answer`（canned answer，非逐字）⛔ |
| T2 指令遵循 `What is 2+2? Reply with the number only.` | `4` ✅ | `This is the final answer\n4`（canned 前缀 + 正确数字，未遵循 number-only）⚠️ |
| T3 多轮上下文 `violet`→问 favorite color | `violet` ✅ | 正文空白（usage 30/16 out 正常、cancelled=false）⛔ |

**判定**：对照组三题全对证明 app 通路正常；4B 三题均内容级失败（canned / 不遵循 / 空白）且非超时/连接错误（usage 与缓存命中正常、run 正常结算）；排除 app bug 四证据齐。故 ⛔不适用（模型侧智商问题），**非 app 缺陷**。

**裁决**：【实测】建议未来不测该 4B 模型，随交接呈用户——本波只下「智商问题」结论，不代用户销账或永久移除矩阵。W83 历史同档曾固定输出 canned answer，本波同波对照重取，非跨波外推。

### 5.3 停止三证（W80 回归）

- 证1 UI：点击后回「发送」态。
- 证2 journal：`run_settled runId=2a47ed9a… inputChars=81 activeMs=7796 cancelled=true`。
- 证3 设备侧 `files/harness/logs/agent-0.log` 新行 `run cancelled: chars=1826 rounds=1`（前两条 3750/0 为 W84/W85 历史行，冻结不回改）。
- 首次尝试因跨工具调用点停止过晚（activeMs=10764 cancelled=false）判操作问题、非 app 缺陷，已在同脚本内动态 dump 坐标重取成功。

### 5.4 journal 配对

196 行 / 98 started / 98 settled / **0 孤儿**；cancelled=true 12 / false 86。

---

## 六、证据脱敏与隐私

- w86 证据目录 16 件逐文件复扫：本机路径 / 端点标识 / provider 名 / 凭据 / 序列号 / SSID **零命中**。
- g2/g2b 归档抬头原始输出含盘符绝对路径形态字面（`root =` 后接本机工作区路径，形态名登记不抄字面），已脱敏为 `<workspace>`；脱敏前诊断件 `*_predesens.txt` 保留作为根因留痕（其本身不含路径字面，仅文件名）。
- deviceLogTail 只回灌判据行（脱敏时间戳），不回灌截图 / 整段 logcat / 凭据 / 账号字段。
- 本波产出**不含**会话历史、凭据、端点标识、「建议下一链做什么」类前瞻指令。

---

## 七、未做 / 边界（不写成通过）

- MCP ⛔vacuous（U4 仅理论推演）；1M 满窗 R4 永久不写通过；端点 D / doze / 截图未行使；显式 LENGTH 端到端（A-10）登记观察；账本体检（A-11）未做。
- 终态锚搬 CI / 3b-ext `--redact-hits` 掩码 / 解析器窄修（纯 retry 帧）/ 四闸门 selftest 生产入口推广 / `empty=8` 分类：全部登记后续候选，本波不扩面。
- `core-design` 拆分 / `core-kernel` 二选一 / 发现 A / 两版《我的裁决》定版：用户未给值，维持悬置，不代裁。
- 「测试全绿」≠「行为级必红已证」：本波 M1/M2/M3/M5 有独立必红证据，M4 如实标 vacuous。

---

## 八、绿纸锚点（当场登记）

verify-manifests final 件 = `evidence/raw/w86/verify_manifests_w86_final.txt`：入仓 git blob `8593e43bbaab7eeb651497361c30dde120651612`、内容 sha256 `8b9184dcf9ab5cf1084b69f0eb8ea7fbfd510e0ef6dfb133c63d5d298d5572e4` / 2797 B（LF blob 口径）；summary `manifests=28 rows=440 ok=439 bad=0 selfref=1 faults=0 backslash=31 rc=0`；纸内 `head = ac43cd942871cd8aa76ddd31e539dc5f139c4b7b`（代码+证据批提交，取证时 HEAD，不再变）。证据批时点 MANIFEST 16 行、绿纸为后到件按契约⑩另登记（字节不动）。三处同值：交接 §八 / 台账 W86 段 / 本件 §八。
