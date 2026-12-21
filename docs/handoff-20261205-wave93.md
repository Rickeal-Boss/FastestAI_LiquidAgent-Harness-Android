# W93 交接 — W9-08 内核级 400 自愈 + W92 遗留 2 P1 / 5 P2 随批

> 基线 `main 668d06d`（W92 批E tip）。本波 = 四份 W92 外审逐条裁决（见 `docs/w93-dispatch.md` §〇）；**不开收口波**：W9-08（153 OPEN 里唯一「有明确判据、单波可闭」的老账）做成本波主车，W92 的 2 条 P1 + 5 条 P2 随批带走；③ 文件添加到对话框**顺延 W94**（行数预算，见 §九）。推仓与 CI 状态见 §七。现役仓 `harness-v2`。

## 一、本波做了什么（一段话）

按用户「读记忆 + 上三波 handoff + OPEN 行 + 四份审查报告、深度分析裁决分歧及方向、API 厂商节点多模型供测试（40rpm 免费端点，密钥留真机）、MCP 暂不测试仅理论推演、本地功能测试 + adb 调试、真机没问题推仓、handoff 不把推断写成事实、收尾契约 + 交外审制品清单」推进。**主车 W9-08（内核级 400 自愈）**：`GenerationRound` 捕获 `CONTEXT_OVERFLOW` 且**本轮未吐任何正文/思考**时，强制压缩一次（目标 = `min(基准, 本次估算) × 0.6`，压缩器内建 0.6 水位线 ⇒ 有效 ≈0.36）再**重发一次**；每 run 只许一次，第二次 400 落成失败；压缩一条都丢不掉 ⇒ 不重发（无意义重发必再 400）。引擎侧不动（`RemoteLlmEngine` 的「不在此重试」原样保留），判据 = 新增 `GenerationRoundOverflowRecoveryTest` **5 条**（压缩后重发成功 / 不可压不重发 / 已吐正文不重发 / 自愈只一次 / 估算远低预算仍按实际大小压缩）。**W92 遗留**：① 收尾三处数字按机器输出订正（`verify-manifests 34/506/505`、`--verify-all 16/16`）；② ⓓ W5-02「改判」措辞收回用户单点（建议改判、待字面、状态维持 OPEN）；③ 批E tip run 与批D Build run 补登记；④ CI 差集口径硬化（注释对齐终态实现、`gen-ci-runs` 补「窗口不足」判据与 `newest_run_at` 差值、`--check-runs` 判定从「docs 任意文本提及」收紧到**表内登记行**，并显式区分 grep 故障 rc=2）；⑤ `arch-guard` 抬头**生产点内置脱敏**（`root = <workspace>`，替掉四波返工的人工 sed）；⑥ 分享授权位改「常量 + 必填参数」形态（把恒定 `true` 收进 `SandboxShareAuth`，避免恒真判据），真机补**接收方落盘字节 sha256 读回**（W92 的「未读回」本波闭合）。Kotlin `@Test` 990→**995**、Python unittest 61→**72**。**方向项一律不代裁**（W5-02 性质改判权仍在用户）。

## 二、分歧裁决摘要（四份 W92 外审 18 条 + 主理人三方向，全文见 `docs/w93-dispatch.md` §〇/§一）

| # | 分歧 | 裁决 | 依据 |
|---|---|---|---|
| 1 | 收尾三处数字不等（33/496/495 vs 34/506/505；15/15 vs 16/16） | **收（必做）** | 机器输出为准；三处同提交对账 |
| 2 | ⓓ W5-02「改判」把方向项性质预写进到点预设 | **收（仅措辞）** | 性质变更属用户单点（W59 M1）；状态列零动 |
| 3 | CI 差集注释与实现不符 / 窗口无判据 / 「文本提及即登记」 | **全收** | `build.yml` 注释对齐 `base..HEAD`；`gen-ci-runs` 补窗口判据；`--check-runs` 收紧到表内行 |
| 4 | `ci_runs_w92` 是批A 时点产物、抬头形态已变 | **收（只加标注不重生成）** | 冻结件重生成会制造二次登记债，收益为零 |
| 5 | 批E tip run 未登记（`47490922475`） | **收（必做）** | §七 补登记；差集归零 |
| 6 | dispatch 下 Secret scan 扫全历史判红 / g0 负控未标注 | **收（g0 标注）+ 降级（dispatch）** | 不给全事件加 `--log-opts`（会把 push 区间扫描改成单提交、弱化判据）⇒ dispatch 结论不作验收依据 |
| 7 | 分享终点未闭 / 授权位可构造覆盖 | **收（真机读回 + 常量形态）** | 落盘 sha256 与源一致；恒定 true 收进常量对象 |
| 8 | 端点门禁数字把批A 时点当终态 | **收（双标注）** | 验收物写「批A 1525 / 终态 1538」 |
| 9 | G6 三条禁边 selftest（截止 W94） | **缓（不触发）** | 本波改 arch-guard 抬头不动判据面，selftest 净数不变 |
| 10 | 拆分/新增模块必改面缺「扫描面」项 | **缓（触发式）** | 本波不拆不增模块 ⇒ 无落点；登记为 ⓒ 钩子 |
| 11 | W9-08 内核级处方（压缩后重发一次） | **收（主车）** | 现役树核实：引擎不重试、`prepare` 只在估算超预算时压 ⇒ 400 后无路径 |
| 12 | W5-02 构造性真机取证 | **尽力行使（本波未成）** | 见 §四.3：真实 400 需「真实窗口 < 请求」，现役免费端点做不到；不冒充 |
| 13 | `sensitive_scan` 推广（最小切口 = 守卫抬头内置脱敏） | **收（最小切口）** | `arch-guard` 抬头直接输出 `<workspace>`；同批重跑 selftest 32/32 |
| 14 | `gen-ci-runs` 抬头补生成时刻差值 | **收** | 抬头加 `newest_run_at` / `age_seconds` / `api_window_enough` |
| 15 | ③ 文件添加到对话框 | **顺延 W94** | `feature-chat` 余 38 行，落地需 picker + 能力闸门 + 分流 + 附件条交互；不为塞功能调上限 |
| 16 | `actions: read` 权限面是否保留 | **保留** | job 级、`contents: read` 不变、不放宽顶层、不写仓库；删了差集退回人工 |
| 17 | W5-02 性质改判权归谁 | **用户单点（不代裁）** | 仅把措辞改为「建议改判、待字面、呈用户复核」 |
| 18 | 五波增量线的「转译对账半步形态」 | **收（本卡即形态）** | §〇 三组逐条三态登记；件数守恒表尚未机器化，如实写进 ⓒ |

## 三、判据（真修，逐件实测）

| 项 | 旧态 | 修法 | 新态 |
|---|---|---|---|
| 400 超窗自愈 | 收到 `CONTEXT_OVERFLOW` 直接落成用户可见失败 | 内核强制压缩一次（`min(基准, 估算)×0.6`）+ 重发一次；不可压/已吐正文/第二次 400 各自有出口 | 5 条 JVM 用例全绿；`overflow_forced_compress` 可机读账行 |
| 分享授权位 | 构造参数有默认 `true`，调用方可显式传 `false` | `SandboxShareAuth` 常量 + 三个必填参数；判据对变异常量必红 | `SandboxShareTest` 8/8；真机落盘字节同 sha |
| 差集登记口径 | `grep -rq <rid> docs`（散文提及即算登记） | 表内登记行 / 台账 late_anchor 行；grep rc≥2 显式故障 | 散文-only 的 run id 判红（新增 2 条 Python 用例） |
| `gen-ci-runs` 窗口 | `per_page=100` 无判据，空匹配一律 rc=1 | `window_state()` 区分「窗口不足」与「确实无 run」；抬头写 `api_window_enough` | 3 条端到端用例（无匹配 / 窗口不足 / 命中） |
| arch-guard 抬头 | 原始输出含本机绝对路径，靠拷入前人工 sed | 生产点直接输出 `<workspace>` | 原始输出第 2 行恒 `<workspace>` |
| `@Test` | 990 | +5（自愈 5） | **995**（`EXPECTED_TESTS` 同提交） |
| Python unittest | 61 | +11（gen-ci 8 + 差集口径 2 + 台账/表形态 1） | **72** |

**零新增挂账号、状态列零动、零 `W93-` 行、零新增 G 编号 / CI job、`TOTAL_LINE_CAP 42500` 不动。**

## 四、「未美化判据」如实登记

1. **W9-08 真机构造成因未行使**：拿到真实 400 需「端点声明窗口 > 信封请求」且「provider 真实窗口 < 请求」；现役六个免费端点声明 128K–1M、真实窗口同量级，可构造的最小请求受 IME 输入成本限制（数十万字符不可行）。把端点声明窗口调小只会先撞 `PreStepBudget` 的 `context_overflow_prevented`（W14-10 面），不是 400 自愈面。**判据只在 JVM 层行使**（5 条），device 侧本波零 `overflow_forced_compress` 行 —— 是「未触发」不是「通过」。
2. **force 比率是叠加的**：传入 `min(基准, 估算) × 0.6`，压缩器内建水位线再乘 0.6 ⇒ 有效目标 ≈0.36。取更狠一侧的理由是「自愈只许一次，第二次 400 即失败」，宁可多丢。下一波按「×0.6」读有效值会读错，KDoc 与本行都写明了。
3. **W5-02 性质未改判**：代码面闭合（`BudgetFormula` 实证）属实，但「永久边界」是方向项性质变更，属用户单点；本波只把措辞收回「建议改判、待字面、呈用户复核」。
4. **dispatch 的 Secret scan 不作验收**：`gitleaks-action` 在 dispatch 下 `before` 为空 ⇒ 退化全历史，会命中未放行的历史样例；这是既有行为差异，本波只做文档级降级与注释，不改扫描面（改它会弱化 push 判据）。
5. **`ci_runs_w92.txt` 仍是批A 时点产物**：抬头 `exclude_run_id = <none>` 与终态 render（`exclude_current_run = yes`）不同形态；冻结件不重生成，标注在 §七。
6. **MCP 未测**：用户指令本波不测 ⇒ ⛔vacuous；仅理论推演（`usesCleartextTraffic=false` 未解、0 server）。
7. **1M 满窗真压（R4）**：永久边界，档位闸 + RoundHeadGate 双阻断未解除。
8. **4B / 第三方端点不测**：历史判定，恢复条件 = 用户显式要求。
9. **停止三证未行使**：本波 run 3.7s 结算，未构造停止窗口。
10. **③ 未做**：见 §九 ⓓ；不是遗忘，是行数预算裁决。
11. **g4 原始输出含本机绝对路径**：拷进证据前已替换为 `<workspace>`（本波 w46 首跑因此判红一次，如实留痕）。

## 五、账本与守恒

- 台账 **216 / 53 CLOSED / 153 OPEN / 10 CARRIED**（awk 实跑），段数 67→**68**，零 `W93-` 行。
- `check-row-annotations 93`：OK（W93 段提及的 ID 行内均有 W93 注记）。
- `verify-manifests`：全仓 **35 份 / 515 行 / ok=514 / selfref=1 / rc=0**（W93 新增 `MANIFEST_w93` 9 数据行；数字以当波机器输出为锚）。
- `check-anchors`：**50/42/42/0/8**（终态，W93 新增绿纸锚点 1 条后重跑）；`--verify-all`：**20/20 ok rc=0**（W93 新增 4 行后到件）。
- Python unittest **61→72**；Kotlin `@Test` **990→995**；全仓 main 40680→**40695/42500**（core-agent 6470（DiagnosticLogSink 的新账行不改 core-agent）、feature-tools 1344→1354 净 +10）。

## 六、四闸门 + DET + 真机

| 闸 | 结果 |
|---|---|
| 0 门禁默认态 | 3b-ext 三路全 0 + 端点标识 tracked `1539` / local `1555`（批A 时点 1538/1546，双标注）+ `legacy_exempt=1354` / `unregistered=0` rc=0 + 端点 selftest GREEN（g0） |
| 1 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 40695/42500、core-agent 6470/6500、feature-chat 3482/3520、G20 154（g2） |
| 1b arch-guard selftest | **32/32 PASS**（283s；本波改了 arch-guard 抬头渲染 ⇒ 必跑） |
| 2 fulltest | **995/0/0/0**（g4，17 模块有结果 + 1 登记豁免） |
| 3 DET | 两次「真 clean」构建同 sha `f1c23e79ca19d64a45a5adca8daa2fcab148a58d333826625f6370d524450288` / 68,593,002 B + 装机包拉回同值 |
| 4 verify-manifests | 35 份 / 515 行 / ok=514 / selfref=1 rc=0 |

真机（Android 13 有线 adb，唤醒三步法；设备型号属隐私边界不复述）：装 DET clean 包（`lastUpdateTime` 本波构建时点，`endpoints.json` / `secrets/` 保留 ⇒ 密钥留设备零重录）；**单模型回声**严格逐字 `w93echo`（1.8k in / 140 out，上下文条 1.9K/27.9K）；**分享字节级闭环** —— `SEND typ=text/plain flg=0x8080001 clip={text/plain {U(content)}}` → 接收方「保存到文件管理」→ `/sdcard/Download/…/output.txt` 9 B，**源 sha256 == 落盘 sha256**；journal **125/125 / 0 孤儿**；W9-08 真机构造成因未行使（§四.1）；MCP ⛔vacuous；1M R4；4B / 第三方端点不测；截图未回灌；整段 logcat / 凭据 / 未打码账号字段 / 端点标识零回灌。

## 七、推仓与 CI（公开 API 四字段）

**推送**：`668d06d..a0dfb1d`（批A 代码+证据+文档单提交）→ `a0dfb1d..7583eea`（批B：CI 首跑真修复）→ `7583eea..2834841`（批C：补登记 run，纯 `.md`）→ `2834841..21e75bf`（批D：空提交复核，实测不触发 Build）→ `21e75bf..fe708cf`（批E：交付锚，真改非 docs 文件 ⇒ 双 workflow）。PAT 只 URL inline 一次性、不落盘、不新增 remote；push 后回干净 URL。

**交付锚 = `fe708cf`：Build `47503921635` success（五 job 全 success：Assemble / Arch guard / Unit tests / Lint / Secret）+ Secret scan `47503921583` success。**

**本波 CI 实情（不写「一次双绿」，failure 如实登记）**：

| run id | workflow | status / conclusion / event | head | 归属 | 处置 |
|---|---|---|---|---|---|
| `47501873653` | Secret scan | completed / **failure** / push | `a0dfb1d…` | W93 批A | 根因：W9-08 新账行 `overflow_forced_compress` 未在 `PROBE_FORMS` 认领 ⇒ w55 判「认领逃逸」；批B 真修复（加形态 + 基线 15→16） |
| `47501873690` | Build | completed / success / push | `a0dfb1d…` | W93 批A | 五 job 全 success（批A 的 Build 面本身是绿的） |
| `47502779403` | Build | completed / **failure** / push | `7583eea…` | W93 批B | Unit tests 的差集步骤红：`a0dfb1d` 的两条 run 尚未登记（**机器正确抓到场内中间提交的漏登记**，本批补登记后断根） |
| `47502779440` | Secret scan | completed / success / push | `7583eea…` | W93 批B | 批B 修复生效（Secret 面复绿） |
| `47503302209` | Secret scan | completed / success / push | `2834841…` | W93 批C（纯 `.md`，Build 0 run = paths-ignore 既定口径） | 只声明存在、不作锚 |
| `47503519029` | Secret scan | completed / success / push | `21e75bf…` | W93 批D（**空提交**） | 只声明存在、不作锚；**实测：空提交触发不了 Build**（无文件变更 ⇒ paths 过滤 0 run），已写进 `build.yml` 的 `on.push` 注释 |
| `47503921635` | Build | completed / success / push | `fe708cf…` | W93 批E | **本波交付锚**：五 job 全 success（含 Unit tests `--check-runs` 差集归零） |
| `47503921583` | Secret scan | completed / success / push | `fe708cf…` | W93 批E | **本波交付锚**：与 Build 构成双绿 |
| `47490922475` | Secret scan | completed / success / push | `668d06d…` | W92 批E tip | 本波补登记；不作锚 |
| `47490717397` | Build | completed / success / push | `49a5f0b…` | W92 批D 交付锚的 Build | 本波补登记（W92 §七 表只登记同锚的 Secret 行；「散文提及不算登记」正是本波收紧口径抓到的） |

本批（纯 `.md`）自身 tip run 按契约⑥由下一波声明；`--check-runs` 本批输入 = `a0dfb1d..7583eea`（含两笔，均已在上表登记）。
`evidence/raw/w92/ci_runs_w92.txt` 系**批A 时点**产物（抬头 `exclude_run_id = <none>`），终态 render 已改 `exclude_current_run = yes`；作为冻结件不重生成，时点差异在此登记。

## 八、收尾契约（一次性终止，W93 版）

- ① `check-row-annotations 93` rc=0；② 状态列 awk 216/53/153/10、段 68、零 `W93-` 行；③ 脱敏 tracked + untracked 复扫 rc=0（门禁三路 + 端点标识）；④ `verify-manifests` rc=0 且 W93 绿纸入仓；⑤ 变更报告按「本波区间 + 提交批次」表述。
- ⑥ 含证据件的 docs 提交 run 只声明存在（W29）：不累计、不宣称 tip；**显式例外**：最后一批纯 `.md` 提交自身 tip run 由下一波声明，机器判据在下一波列为未登记项不算判红。
- ⑦ 新增/修改的证据文本 + docs 文本按 3b-ext 形态自扫（evidence + docs 双面）。
- ⑧ **收尾批落盘后重跑 `check-anchors.py` 终态入证据**；head 由 `git rev-parse` 生成、at 由 `date -u` 生成，禁手写。
- ⑨ 描述句不得抄写被禁字面量：文档描述门禁命中一律写形态名。
- ⑩ 清单为证据批时点快照；后到件由 `register_late_anchor.py` 登记锚点，冻结件字节不动。
- ⑪ 不变式入 summary：`rows==ok+bad+selfref`、`checked==ok+mismatches`、`ok+bad==rows` 均机器可对账。
- ⑫ `EXPECTED_TESTS` 同提交对账：990→995（+5）。
- ⑬ 后到件四元组由脚本生成：`python scripts/register_late_anchor.py <wave> <path>`；`--verify <wave>` / `--verify-all` / `--check-runs <file>`。
- ⑭ **台账 / 交接不得以 `late_anchor` 起首写散文**（`LATE_START_RE = ^\s*>?\s*late_anchor\b` 会判 MALFORMED → `--verify-all` 红）。
- ⑮ **测试面板表述纪律**：豁免表只让差值有归属，不提高覆盖；不得表述成「已解决覆盖问题」。
- ⑯ **三处 prose 数字以当波机器输出为锚，同提交对账**；禁止沿用上一波基线值（W92 于此自摔：机器写 34/506/505，prose 仍写 33/496/495）。

**W93 绿纸锚点（当场登记）**：`evidence/raw/w93/verify_manifests_w93_final.txt` 入仓 git blob `4b28e7654252443ad6c9390432a7674c92baa479`、内容 sha256 `7ab7bff22a29a8ffe176c064b156cf2986e29aa315c1b2d958281c8bf25205de` / **3183 B（LF blob 口径）/ 37 行（全量逐件，非摘要）**；summary `manifests=35 rows=515 ok=514 bad=0 selfref=1 faults=0 backslash=31 rc=0`；纸内 `head = a0dfb1d…`（W94 按契约⑯订正：批B 重出绿纸后的生成时 HEAD，非交付锚；原写 `668d06d…` 是批A 时点、已过期）。双命令：blob id = `git rev-parse :<path>`；内容 sha256 = `git cat-file blob | sha256sum`。

## 九、明确未做 / 边界（四栏制）

### ⓐ 永久边界（条件不成立，不得写成通过）
- **1M 满窗真压**（R4）：档位闸 + RoundHeadGate 双阻断未解除时，任何「已验 / 可用 / 满窗通过」表述判红。
- **MCP 端到端**：`usesCleartextTraffic=false` 否决未解、0 server ⇒ ⛔vacuous；不推断「MCP 不可用」。
- **1M / MCP 的「终局」表述**：二者不实现且不得写成通过。

### ⓑ 已结案（裁决层关闭，不动状态列）
- **①② 应用内 md/HTML 源码预览**（W91 追认现役，零代码）。

### ⓒ 条件触发钩子 + 跨波登记债
- `--sync` 机械写三处｜截止 W94｜到点预设：到点必须显式给 收 / 缓 / 不收 + 理由并呈用户确认；销案 / 删覆盖一律不自动执行。
- `sensitive_scan` 双实现统一｜截止 W94｜同上（**本波只做了「守卫抬头内置脱敏」这一个切口**，bash/py 双实现统一下一波处理）。
- G6 三条禁边 selftest｜截止 W94｜本波未触发（改抬头不动判据面，selftest 净数 32 不变）。
- G7 结构变异｜截止 W94｜同上。
- **新增**：拆分/新增模块必改面清单第 7 项「扫描面」+ 件数守恒断言｜触发式（下次结构拆分）｜本波不拆不增模块 ⇒ 无落点。
- **新增**：`workflow_dispatch` 的 Secret scan 不作验收依据｜触发式（若 dispatch 进入验收链）｜到点必须给处置 + 呈用户。
- G24 新守卫 / G20 反向对账｜触发信号 = 守卫脚本因其他原因必改｜本波改了抬头渲染（非判据面）⇒ 如实登记「未触发」。

### ⓓ 待字面（带截止波 + 到点预设）
W22-03（第 19 波顺延）/ W5-02（代码面已闭，**建议改判待字面**，呈用户复核）/ W9-08（**本波已做**，销账权仍在用户）/ W22-05·W23-05 / W22-02·W23-02 / 沙箱 per-session / ⑤ 会话管理 / ③（**W94**，行数预算）/ 测试面板表述 / `actions: read`（保留）—— 销账权在用户，本波不代裁。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：① 本交接；② `docs/analysis/w93-acceptance.md`；③ `docs/06-deferred-ledger.md` 的 W93 段；④ `evidence/raw/w93/` 全部件（MANIFEST + 绿纸 + g0/g2/g2b/g4/g6 + check-anchors + det + device_probe + journal + device log tail）；⑤ `scripts/gen-ci-runs.py` / `register_late_anchor.py` / `arch-guard.sh` 抬头段 + `scripts/tests/test_gen_ci_runs.py` + 差集口径用例 diff；⑥ `build.yml` diff；⑦ `docs/w93-dispatch.md` 派单卡（裁决留痕）；⑧ 功能面 Kotlin diff（`core-agent` 自愈 5 条 + `ContextBudget` / `GenerationRound`、`feature-tools` 授权面）。

**制品（不含）——硬边界**：会话历史 / 凭据 / 端点标识（型号名、URL、provider 名）/ 设备型号 / 本机路径 / 私人图片 / 整段 logcat / 截图 /「建议下一链做什么」类前瞻指令。

**边界声明**：CI 结论见 §七（不得把「纯 `.md` 提交无 Build run」读成构建失败）；MCP ⛔vacuous；1M R4 永久边界；「未触发」≠「已通过」；行级留痕 ≠ 销账（本波零销账）；W9-08 真机构造成因未行使；W5-02 性质改判权仍在用户；dispatch 的 Secret scan 不作验收；`feature-chat` 余 38 行、`core-agent` 余 30 行（下一波动前先拆）。
