# W92 交接 — 分享授权面闭环 + 测试面板归属 + CI 差集断根

> 基线 `main 719d0ba`（W91 批C tip）。本波 = 四份 W91 外审 10 条分歧逐条裁决（见 `docs/w92-dispatch.md`），**不开收口波**：3 条 P0 随功能车带走；④ 系统分享补 W91 缺的授权面闭环。推仓与 CI 状态见 §七。现役仓 `harness-v2`。

## 一、本波做了什么（一段话）

按用户「读记忆 + 上三波 handoff + OPEN 行 + 四份审查报告、深度分析裁决分歧及方向、API 厂商节点多模型供测试（40rpm 免费端点，密钥留真机）、MCP 暂不测试仅理论推演、本地功能测试 + adb 调试、真机没问题推仓、handoff 不把推断写成事实、收尾契约 + 交外审制品清单」推进。**P0-1 CI 差集断根**：新建 `gen-ci-runs.py`（按 head 过滤 + 排除当前 run + 无匹配判故障），`build.yml` 现有 `Verify evidence manifests` step 并入 `--check-runs`（零新增 job），`unit-tests` job 补 `actions: read` + `GITHUB_TOKEN`，契约⑥ 增「最后一批纯 `.md` 提交自身 tip run 由下一波声明」显式例外；W91 批C tip run 随本波 §七 补登记，`--check-runs` 从 `unregistered=1 rc=1` 归零到 `0 rc=0`。**P0-2 测试面板归属**：新建 `scripts/test-module-exemptions.txt`（`:core-overlay` 登记豁免） + `:core-kernel` 补 `AgentPolicyTest`（4 条） + `fulltest.sh` 逐名比对（表内说明、表外 warning 列名）；覆盖 17/18 + 豁免 1 —— **差值已归属，覆盖仍缺**。**P0-3 ⓒ 五条改写**：到点预设统一为「显式给 收/缓/不收 + 理由并呈用户确认；销案/删覆盖不自动执行」。**功能（用户字面 P2-1）**：`SandboxShare.kt` 补 `setClipData(ClipData.newUri(...))`，授权面抽成纯函数 `sandboxShareSpec` 由 8 条 JVM 用例钉死；真机取得 W91 缺的端到端证据（ChooserActivity + `clip={text/plain {U(content)}}` + GRANT_READ + 接收方保存页）。**判据硬化**：`--rebuild-book` 加 `--allow-new N`（缺声明/声明≠实算 rc=2 且不写册）；脚本声明 Python ≥3.11；跨盘 `relpath` 加固。Kotlin `@Test` 978→**990**，Python unittest 59→**61**。**方向项一律不代裁**。

## 二、分歧裁决摘要（四份 W91 外审 10 条，全文见 `docs/w92-dispatch.md` §〇）

| # | 分歧 | 裁决 | 依据 |
|---|---|---|---|
| 1 | 批C tip 循环：进 CI vs 契约例外 | **A+B 合并，非二选一** | 同一次 run 取不到自己是物理事实；`gen-ci-runs` 排除当前 run + 契约⑥ 兜住最后一批 |
| 2 | ⓒ 到点预设含销案/删覆盖 | **收（统一改写）** | `w91-dispatch:123` G6 已写「需用户确认」，同栏另 4 条无 ⇒ 同波两套口径 |
| 3 | 测试面板 16/18 | **收（登记豁免 + 补最小测试）** | `fulltest.sh:202-206` 原本只 warning；`core-kernel/src/test` 空目录、`core-overlay/src` 无 test 目录 |
| 4 | ③ 文件添加到对话框 | **不收（后置 W93）** | `rememberFilePicker` 现役零调用点，不是「40–50 行接线」而是接已有 picker + 能力闸门 + 分流 |
| 5 | ④ 分享端到端 + 缺 ClipData | **收（代码面）** | `SandboxShare.kt` 只有 `putExtra(EXTRA_STREAM)` + flag，无 setClipData |
| 6 | `--rebuild-book` 一键豁免 | **收（脚本侧）/ 不收（CI 侧）** | commit message 自由文本机器判不了，写了是装饰 |
| 7 | `(?-i:)` Python 版本耦合 | **收（仅声明）** | 改写词条要动词表拼装 + selftest 双端，风险 > 一行声明 |
| 8 | `LATE_START_RE` 散文误报面 | **收（写进契约）** | 加「词后必须跟 `:`」白名单会重开 W91 刚堵的变体静默跳过洞 |
| 9 | `ci_runs` 快照不含本波 run | **收（落点从改改建）** | 现役树无生成器；新建 `gen-ci-runs.py` 按 head 过滤 |
| 10 | W5-02 / W9-08 处方 | **不收（两条均证伪）** | W5-02 `BudgetFormula.kt:35-40` 已实现更强；W9-08 需内核新路径，非一引擎级用例 |

## 三、判据（真修，逐件实测）

| 项 | 旧态 | 修法 | 新态 |
|---|---|---|---|
| CI 差集 | 人工跑 `--check-runs`，输入是推送前快照 | `gen-ci-runs` 按 head 过滤 + 排除当前 run | 补登记批C tip 前 `unregistered=1 rc=1`；补后 `0 rc=0` |
| 测试面板 | 16/18 warning 连挂五波无人管 | 豁免表 + core-kernel 测试 + 逐名比对 | **17 有测试 + 1 登记豁免**，差值已归属、覆盖仍缺 |
| 分享授权面 | 仅 `EXTRA_STREAM` + flag | `setClipData` + 纯函数 spec + 8 条 JVM 测试 | 真机 chooser `clip={text/plain {U(content)}}` + 接收方保存页 |
| `--rebuild-book` | 一键全收 | `--allow-new N` 与实算双键数不符 rc=2 | 缺 declaration rc=2 / 不符 rc=2 不写册 / 相符 rc=0 |
| 端点门禁 | 无 Python 版本声明 | 脚本头声明 ≥3.11 + 跨盘 relpath 加固 | selftest GREEN；local 1525/1354/0 rc=0 |
| `@Test` | 978 | +8（分享）+4（策略） | **990**（`EXPECTED_TESTS` 同提交） |
| Python unittest | 59 | +2（allow-new） | **61** |

**零新增挂账号、状态列零动、零 `W92-` 行、零新增 G 编号 / CI job、`TOTAL_LINE_CAP 42500` 不动。**

## 四、「未美化判据」如实登记

1. **接收方最终落盘字节未读回**：chooser + ClipData content URI + GRANT_READ + 接收方保存页均已取得机器证据，但「保存到本地后按字节 sha256 对账」未行使（第三方 UI 时序，非本应用失败）；不冒充端到端字节级闭环。
2. **端点回声非逐字**：厂商节点 B（高代码档）两次回 `This is the final answer`，属模型侧指令遵循问题，如实登记；节点 A 严格逐字 `w92 zulu` 已覆盖。
3. **MCP 未测**：用户指令本波不测 ⇒ ⛔vacuous；仅理论推演（`usesCleartextTraffic=false` 未解、0 server）。
4. **1M 满窗真压（R4）**：永久边界，档位闸 + RoundHeadGate 双阻断未解除。
5. **4B / 第三方端点不测**：历史判定，恢复条件 = 用户显式要求。
6. **停止三证未行使**：本波 run 在秒级内结算，未构造停止窗口。
7. **测试面板覆盖仍缺**：豁免表只让差值有归属，不提高覆盖率；`core-overlay` 两个 Compose 文件无 JVM 可测纯逻辑。
8. **`actions: read` 新增权限面**：job 级、`contents` 仍 read、不放宽顶层、不写仓库。
9. **`.workbuddy/` 已 ignore**；提交用显式路径，不用 `git add -A`。

## 五、账本与守恒

- 台账 **216 / 53 CLOSED / 153 OPEN / 10 CARRIED**（awk 实跑），段数 66→**67**，零 `W92-` 行。
- `check-row-annotations 92`：OK（W92 段提及 7 个 ID，行内均有 W92 注记）。
- `verify-manifests`：全仓 **34 份 / 506 行 / ok=505 / selfref=1 / rc=0**（W93 订正：本波新增 `MANIFEST_w92` 10 数据行，原写 33/496/495 系沿用 W91 基线；机器输出以 `verify_manifests_w92_final.txt` summary 为准，见 §六/§八）。
- `check-anchors`：**49/41/41/0/8**（终态）；`--verify-all`：**16/16 ok rc=0**（W92 绿纸后到件已登记）。
- Python unittest **59→61**；Kotlin `@Test` **978→990**；全仓 main 40653→**40680/42500**（feature-tools 1317→1344，其余模块不变）。

## 六、四闸门 + DET + 真机

| 闸 | 结果 |
|---|---|
| 0 门禁默认态 | 三路全 0 + 端点标识 local `1525/1354/0 rc=0` + selftest GREEN（g0） |
| 1 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 40680/42500、G20 154（g2） |
| 1b arch-guard selftest | 本波未改 arch-guard 判据面 ⇒ 未重跑（W91 基线 32/32，G6/G7 ⓒ 缓议维持） |
| 2 fulltest | **990/0/0/0**（g4，17 模块有结果 + 1 登记豁免） |
| 3 DET | 两次删包重建同 sha（见 `evidence/raw/w92/det_w92.txt`）+ 装机包拉回同值 |
| 4 verify-manifests | 34 份 / 506 行 / ok=505 / selfref=1 rc=0（W93 订正，同 §五） |

真机（Android 13 有线 adb，唤醒三步法；设备型号属隐私边界不复述）：分享键 → `ChooserActivity`（`clip={text/plain {U(content)}}`、`flg=0x8080001` 含 GRANT_READ）→ 接收方「文件管理」`ShareActivity` 保存页；沙箱树 30 项、文件行分享键在位；多模型端点：厂商节点 A（30B/TEXT）严格逐字 `w92 zulu`（1.8k/73），厂商节点 B（高代码档）非逐字如实登记；端点切换 `empty_session char_floor_unmeasured` 诊断可见；journal **124/124 / 0 孤儿**；deviceLogTail 经 pre_send_gate PASS；停止三证未行使；MCP ⛔vacuous；1M R4；4B / 第三方端点不测；截图未回灌；整段 logcat / 凭据 / 未打码账号字段 / 端点标识零回灌。

## 七、推仓与 CI（公开 API 四字段）

> **CI 首跑两处失败与本批修复（如实登记）**：代码批 `77cb5bd` 首跑 Secret scan `47489589166` failure（根因：`g2_arch_guard_w92.txt:2` 从 arch-guard 原始输出拷入时未脱敏本机路径，违反「原始输出入证据前脱敏 `<workspace>`」铁律）+ Unit tests failure（根因：`--check-runs` 抬头写死 `exclude_run_id` 具体数字被 `RUN_ID_RE` 误当 run；且单提交波检查了本波 head 的其它 workflow run，与契约⑥「最后一批由下一波声明」冲突）。两者均非功能缺陷；本批脱敏 + 抬头改形态 + 差集改查 `BASE_SHA`（上一波 tip）后重推。

**推送**：`719d0ba..<本波 tip>`（批A 代码+证据+文档单提交；收尾批随后）。PAT 只 URL inline 一次性、不落盘、不新增 remote；push 后回干净 URL。

**本波 CI（公开 API 四字段，curl 直连 + cache-busting 实取）**：终态交付锚 = `49a5f0b` 的 Build `47490717397` / completed / success / push / `49a5f0bda6bf…` + Secret `47490717211` / completed / success / push / 同 head；五 job 全 success（Unit tests / Arch guard / Lint / Assemble / Secret）。代码批 `77cb5bd` 首跑两红已于批B 修复并如实登记于下表。

**历史 run 补登记（W29：只声明存在、不累计、不宣称 tip）**：

| run id | workflow | status / conclusion / event | head | 归属 | 处置 |
|---|---|---|---|---|---|
| `47411539270` | Secret scan | completed / success / push | `719d0ba…` | W91 批C tip（纯 `.md` 收尾） | 本波补登记，`--check-runs` 差集归零；不作锚 |
| `47489589165` | Build | completed / **failure** / push | `77cb5bd…` | W92 代码批（批A） | 只声明存在、如实登记失败；不作锚（首跑失败根因见本节开头） |
| `47489589166` | Secret scan | completed / **failure** / push | `77cb5bd…` | W92 代码批（批A） | 同上 |
| `47489916691` | Secret scan | completed / success / push | `9633128…` | W92 批B（CI 修复） | 只声明存在、不作锚 |
| `47489916717` | Build | completed / **failure** / push | `9633128…` | W92 批B（CI 修复） | 如实登记：Unit tests 差集仍检查到批A 未登记的 failure run；本批补登记后断根 |
| `47490249589` | Secret scan | completed / success / push | `6676b45…` | W92 批C（纯 `.md` 收尾，Build 0 run = paths-ignore 既定口径） | 只声明存在、不作锚 |
| `47490418895` | Build | completed / **failure** / workflow_dispatch | `6676b45…` | W92 手动触发验证 | Unit tests ✅ / Arch guard ✅ / Assemble ✅ / Lint ✅；Secret scan failure 为 dispatch 缺 `--log-opts=-1` 扫全历史命中历史假密钥（既有行为差异，非本波引入） |
| `47490717211` | Secret scan | completed / success / push | `49a5f0b…` | W92 批D（终态，差集断根验证） | **本波 CI 双绿**：Secret `47490717211` + Build `47490717397`（五 job 全 success，含 Unit tests `--check-runs`） |

本波最后一批纯 `.md` 提交自身 tip run 按契约⑥由下一波 §七 补登记（机器判据在下一波列为未登记项不算判红）。`evidence/raw/w92/ci_runs_w92.txt` 为 W91 三 head 按 head 过滤的 4 条 run（抬头写死 head 列表 + `total_count` + `generated_at`），非「最近 N 条」快照。

## 八、收尾契约（一次性终止，W92 版）

- ① `check-row-annotations 92` rc=0；② 状态列 awk 216/53/153/10、段 67、零 `W92-` 行；③ 脱敏 tracked + untracked 复扫 rc=0（门禁三路 + 端点标识）；④ `verify-manifests` rc=0 且 W92 绿纸入仓；⑤ 变更报告按「本波区间 + 提交批次」表述。
- ⑥ 含证据件的 docs 提交 run 只声明存在（W29）：不累计、不宣称 tip；**显式例外**：最后一批纯 `.md` 提交自身 tip run 由下一波声明，机器判据在下一波列为未登记项不算判红。
- ⑦ 新增/修改的证据文本 + docs 文本按 3b-ext 形态自扫（evidence + docs 双面）。
- ⑧ **收尾批落盘后重跑 `check-anchors.py` 终态入证据**；head 由 `git rev-parse` 生成、at 由 `date -u` 生成，禁手写。
- ⑨ 描述句不得抄写被禁字面量：文档描述门禁命中一律写形态名。
- ⑩ 清单为证据批时点快照；后到件由 `register_late_anchor.py` 登记锚点，冻结件字节不动。
- ⑪ 不变式入 summary：`rows==ok+bad+selfref`、`checked==ok+mismatches`、`ok+bad==rows` 均机器可对账。
- ⑫ `EXPECTED_TESTS` 同提交对账：978→990（+12）。
- ⑬ 后到件四元组由脚本生成：`python scripts/register_late_anchor.py <wave> <path>`；`--verify <wave>` / `--verify-all` / `--check-runs <file>`。
- ⑭ **台账 / 交接不得以 `late_anchor` 起首写散文**（`LATE_START_RE = ^\s*>?\s*late_anchor\b` 会判 MALFORMED → `--verify-all` 红；宁可误报不可漏报）。
- ⑮ **测试面板表述纪律**：豁免表只让差值有归属，不提高覆盖；不得表述成「已解决覆盖问题」。

**W92 绿纸锚点（当场登记）**：`evidence/raw/w92/verify_manifests_w92_final.txt` git blob `7ab5e2052c7757ca249ed1f55aabc511dbbdc469`、内容 sha256 `3058174fdcbfcb8b3391471a22911473e3a8fa937e001ed90703554368895a60` / **3298 B（LF blob 口径）/ 40 行（全量逐件，非摘要）**；summary `manifests=34 rows=506 ok=505 bad=0 selfref=1 faults=0 backslash=31 rc=0`；纸内 `head = 77cb5bd…`（生成时 HEAD，即代码批交付锚）。双命令：blob id = `git rev-parse :<path>`；内容 sha256 = `git cat-file blob | sha256sum`。

## 九、明确未做 / 边界（四栏制）

### ⓐ 永久边界（条件不成立，不得写成通过）
- **1M 满窗真压**（R4）：档位闸 + RoundHeadGate 双阻断未解除时，任何「已验 / 可用 / 满窗通过」表述判红。
- **MCP 端到端**：`usesCleartextTraffic=false` 否决未解、0 server ⇒ ⛔vacuous；不推断「MCP 不可用」。
- **1M / MCP 的「终局」表述**：二者不实现且不得写成通过。

### ⓑ 已结案（裁决层关闭，不动状态列）
- **①② 应用内 md/HTML 源码预览**（W91 追认现役，零代码）。

### ⓒ 条件触发钩子 + 跨波登记债（W92 改写：销案权归用户）
- 5 条（`--sync` / `sensitive_scan` 双实现 / G6 三条禁边 selftest / G7 结构变异 / G24·G20）**到点预设统一为**：到点必须显式给 收 / 缓 / 不收 + 理由，并呈用户确认；**销案 / 删覆盖一律不自动执行**。截止 W94 或触发式不变。

### ⓓ 待字面（必须带截止波 + 到点预设）
- W22-03（第 18 波顺延）/ W5-02（代码面已闭，**是否改判真机面永久边界呈用户复核、待字面**）/ W9-08（需内核新路径）/ W22-05·W23-05 / W22-02·W23-02 / 沙箱 per-session / ⑤ 会话管理 / ③（W93）/ 测试面板表述 / `actions: read` 权限面 —— 销账权在用户，本波不代裁。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：① 本交接；② `docs/analysis/w92-acceptance.md`；③ `docs/06-deferred-ledger.md` 的 W92 段；④ `evidence/raw/w92/` 全部件（MANIFEST + 绿纸 + g0/g2/g4/g6 + check-anchors + det + device_probe + journal + device log tail + ci_runs）；⑤ `scripts/gen-ci-runs.py` + `scripts/test-module-exemptions.txt` + `check_endpoint_names.py` / `fulltest.sh` / 测试 diff；⑥ `build.yml` diff；⑦ `docs/w92-dispatch.md` 派单卡（裁决留痕）；⑧ 功能面 Kotlin diff（`feature-tools` / `core-kernel` 测试）。

**制品（不含）——硬边界**：会话历史 / 凭据 / 端点标识（型号名、URL、provider 名）/ 设备型号 / 本机路径 / 私人图片 / 整段 logcat / 截图 /「建议下一链做什么」类前瞻指令。

**边界声明**：CI 结论见 §七（不得把「纯 `.md` 提交无 Build run」读成构建失败）；MCP ⛔vacuous；1M R4 永久边界；「未触发」≠「已通过」；行级留痕 ≠ 销账（本波零销账）；接收方落盘字节未读回如实登记；端点 B 非逐字属模型侧行为；测试面板差值已归属但覆盖仍缺；W5-02 改判与 W9-08 不收均呈用户、销账权在用户。
