# W86 交接 — 代码波：SSE retryMillis 消费 / 4B 模型智商判定 / 分歧裁决

> 基线 `main e63cd0b`（W85 tip）。代码+证据批 `ac43cd9`。**推仓与 CI 状态见 §七**。现役仓 `harness-v2`。

## 一、本波做了什么（一段话）

按用户「读记忆 + 上十波 handoff + OPEN 行、继续裁决计划、不要零改动循环、加测 4B 模型」推进。四份外审（呈主理人线 / 深度线 / 深夜线 / 校验器自账线）分歧逐条裁决（§二，全文见 `docs/w86-dispatch.md`）。**本波是 W85 后第一个代码波**：连续三波（W83/W84/W85）零 `.kt` 后首次落生产代码——SSE `retry:` 帧的 `retryMillis` 消费（A-9，积压十四波），落 `RemoteLlmEngine.runAttempt()` 的 SSE 循环，五处 Retryable 退避值统一走 `mergeRetryMillis(http, sse)=http?:sse`（HTTP 头优先、SSE 帧兜底），复用既有 `awaitStopDuringBackoff` 与 60s 上限；`generate()` 主循环 / `shouldRetry` / `AttemptCancellation` / stop 链零改动。真机加测 4B 小模型：同波同机三题对照判定为**模型侧智商问题**（非 app 缺陷），建议未来不测该模型（随交接呈用户，不代销账）。验收：3 个新 @Test（958→961）+ M1/M2/M3/M5 必红变异实跑红→还原→绿、M4 ⛔vacuous 如实登记；闸门全绿；DET 新锚 `e1ec0bb1…`；停止三证齐；journal 98 对 0 孤儿。

## 二、分歧裁决摘要（逐条，全文见派单卡）

| # | 分歧 | 裁决 | 依据 |
|---|---|---|---|
| 1 | 代码波回座（四份共识） | **改方向=是**：W86 = 代码波，retryMillis 消费优先 | 连续三波零 `.kt`；U5 禁止零改动循环；A-9 判据面已备 |
| 2 | 3b-ext 受控占位符白名单 | **否**：维持纪律约束，不加扫描面窄化 | W47/W82/W83 收窄即成洞；与 CI 不可绕过口径不一致 |
| 3 | `--redact-hits` 显示层掩码 | **本波不做，登记后续候选** | 聚焦真代码波，门禁脚本改动稀释主线（主理人覆盖方案席「加」的建议） |
| 4 | 终态锚搬 CI / 加 evidence-anchors job | **悬置**，待用户方向字面；只采纳防手写内核 | 改 job 数=方向变更，按 M1 单点授权保留；与零新增 CI job 冲突 |
| 5 | 某历史挂账号的三模块拆分（参数已订正齐）/ core-kernel 二选一 / 发现 A / 两版定版 | **悬置不代裁**，不写第 16 段仪式注记 | 用户未给值；销账权在用户 |
| 6 | 解析器窄修（纯 retry 帧透出） | **本波不改**，如实登记已知边界 | 开发席实证同帧形态可达、已是真行为变化；窄修扰动 958 中 SseEventParserTest（证伪优先，主理人撤销早先「必须窄修」裁决） |
| 7 | M4（`:319` 变异） | **⛔vacuous 如实登记** | 控制流实证 `:319` 字段不进 backoffMillis；不冒充通过 |
| 8 | 证据层 P1/P2（真收名不副实 / 后到件 / journal 计数） | **随批带走**，不单开第四个收口波 | R1 §7.1；验收物逐项写三态 |

## 三、判据（真修，逐件实测）

| 项 | 旧态 | 修法 | 新态 |
|---|---|---|---|
| SSE retryMillis | 解析有、引擎零消费（十四波） | 捕获最近非空 retry 帧 + `mergeRetryMillis` 合并 + 五处 Retryable | 3 个 JVM 正控真行；M1/M2/M3/M5 必红实跑；M4 vacuous 如实 |
| @Test 计数 | 958 | +3（SSE 退避 / HTTP 优先 / 纯函数） | **961**，`EXPECTED_TESTS` 同提交对账 |
| 4B 模型 | 未测智商 | 同波同机三题对照 + 四态判定 | 【实测】⛔模型侧智商问题，非 app 缺陷 |

**生产代码改动 2 文件（+28 行）+ build.yml 计数；零阈值、零新增 Gradle 模块 / CI job、状态列零动、零 `W86-` 行。**

## 四、「未美化判据」如实登记

1. **M4 VACUOUS**：`:319` 改回 null 全绿——已进入条件保证 `hasEmittedAny=true` ⇒ `shouldRetry` 的 `!emittedText` 恒 false ⇒ 字段从不进 `backoffMillis`；如实登记，不伪报通过。
2. **M1 归属双证据**：开发席先跑 RED 505ms、主理人独立复核 RED 506ms，两次还原 sha 均 `3bcbb9f0…`；审查席曾以过期快照误报「M5 残留」P0，主理人以磁盘复核驳回（sha + MUTATION 零命中）——两次均以磁盘为准，非成员自述。
3. **纯 retry 帧边界**：`decodeFrame():204` 的 `!hasData` 丢弃无 data 的纯 retry 帧；本波不动解析器，正控用「retry 与 data 同帧」合法形态，边界登记为后续候选。
4. **4B 模型判定**：对照组三题全对 → app 通路正常；4B T1 canned answer / T2 canned 前缀 + 正确数字 / T3 正文空白，均为内容级失败且 usage/缓存/结算正常（非超时/连接错误）。W83 历史同档 canned answer 是【历史观察】，本波同波对照重取，非跨波外推。
5. **停止三证首次时序失败**：首次跨工具调用点停止过晚（activeMs=10764 cancelled=false）判操作问题、非 app 缺陷；同脚本内动态 dump 坐标重取成功（cancelled=true）。
6. **门禁脱敏前红**：g2 归档抬头含盘符绝对路径形态字面（`root =` 后接本机工作区路径，形态名登记不抄字面）触发门禁 route2 红 + selftest `SELF_FAULT STATE1u`；脱敏为 `<workspace>` 后三路全 0、selftest GREEN；脱敏前诊断件 `*_predesens.txt` 保留作根因留痕。

## 五、账本与守恒

- 台账 **216 / 53 CLOSED / 153 OPEN / 10 CARRIED**（awk 实跑），段数 60→**61**，零 `W86-` 行；本波段不点名任何挂账号（代码波无责任面变更），状态列零动。
- `check-row-annotations 86` rc=0（点名 ID 数 0 = 行内注记数 0）。
- `verify-manifests`：证据批时点 28 份 / 440 行 / ok=439 / selfref=1 / backslash=31 rc=0；绿纸同值（见 §八）。
- `check-anchors`：`scanned=35 checked=27 ok=27 mismatches=0 empty=8`（收尾批后终态见 `check_anchors_w86_final.txt`）。
- @Test 958→**961**（+3）；Python unittest 16/16（不计入 Kotlin 961）；全仓 main 40224→**40252**（+28）。

## 六、四闸门 + DET + 真机

| 闸 | 结果 |
|---|---|
| 0 门禁默认态 | 三路全 0 rc=0（脱敏后）；selftest GREEN `SELFTEST_FAILS=0` |
| 1 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 40252/42500、G12 183/200、core-engine 1878/2600 |
| 1b arch-guard selftest | **31/31 PASS**（329s，后台跑） |
| 2 fulltest | **961/0/0/0**（15 模块有结果，core-overlay 无测试源集告警保留） |
| 3 DET | 删包重建两次同 sha `e1ec0bb1…` / 68,558,522 B；装机包 pm path 拉回同值 |
| 4 verify-manifests | 28 份 / 440 行 / ok=439 / selfref=1 rc=0 |

真机（Android 13 有线 adb，唤醒三步法；设备型号属隐私边界不复述）：4B 判定见 §四.4；停止三证见 §四.5；journal 196 行 / **98 对 / 0 孤儿**（true 12 / false 86）；deviceLogTail 仅 3 行脱敏判据（W86 新行 `chars=1826`）；MCP 未测（U4）⇒ ⛔vacuous；1M 满窗未行使（R4）；截图未回灌；整段 logcat / 凭据 / 端点标识零回灌。

## 七、推仓与 CI（公开 API 四字段）

**推送**：`e63cd0b..ac43cd9`（代码+证据+派单卡同批 `ac43cd9`；收尾批纯 `.md` 随后）。PAT 只作 URL inline 一次性使用、不落盘、不新增 remote；push 后回干净 URL。

**CI（公开 API 四字段，curl 直连 + cache-busting 实取）**：推送 `e63cd0b..2f55abe`（两提交：代码+证据+派单卡 `ac43cd9`、收尾 `2f55abe`，同一 push）。**代码面交付锚 = `2f55abe` 的 Build `47148389355` success**（五 job 全 success：Lint / Secret scan / Assemble Debug / Unit tests / Arch guard）、Secret 面 `2f55abe` 的 Secret scan `47148389186` success。四字段：`47148389355` Build / completed / success / push / `2f55abefd0331dd9c7719dd7151becd597032034`；`47148389186` Secret scan / completed / success / push / 同 head。两提交同一 push ⇒ Build 覆盖全部代码改动（含 EXPECTED_TESTS 961 对账）。

## 八、收尾契约（一次性终止，W86 版）

- ① `check-row-annotations 86` rc=0 ✅；② 状态列 awk 216/53/153/10、段 61、零 `W86-` 行 ✅；③ 脱敏 tracked + untracked 复扫 rc=0 ✅（g2/g2b 归档抬头 `<workspace>`，门禁三路全 0）；④ `verify-manifests` rc=0 且 W86 绿纸入仓 ✅；⑤ 变更报告按「本波区间 + 提交批次」抬头 ✅。
- ⑥ 含证据件的 docs 提交 run 只声明存在（W29 口径）：不累计、不宣称 tip。
- ⑦ 新增/修改的证据文本 + docs 文本按 3b-ext 形态自扫（w86 全目录 16 件零命中）。
- ⑧ **收尾批落盘后重跑 `check-anchors.py` 终态入证据**（W83 立、W84/W85 延续）；head 由 `git rev-parse HEAD` 生成、at 由 `date -u` 生成，禁手写。
- ⑨ 描述句不得抄写被禁字面量：文档描述门禁命中一律写形态名（如「盘符路径形态」），不抄命中字面（自指递归）。
- ⑩ 清单为证据批时点快照；后到件（绿纸、终态 check-anchors）另登记锚点，字节不动。
- ⑪ 不变式入 summary：verify-manifests `rows==ok+bad+selfref`、check-anchors `checked==ok+mismatches` 均为机器可对账。
- ⑫ **EXPECTED_TESTS 同提交对账**（W86 新）：Kotlin @Test 增删必与 `build.yml` 常量同提交改，CI Reconcile 双向判红。

**W86 绿纸锚点（当场登记）**：`evidence/raw/w86/verify_manifests_w86_final.txt` 入仓 git blob `8593e43bbaab7eeb651497361c30dde120651612`、内容 sha256 `8b9184dcf9ab5cf1084b69f0eb8ea7fbfd510e0ef6dfb133c63d5d298d5572e4` / **2797 B（LF blob 口径；工作树 CRLF 不是锚点）**；summary `manifests=28 rows=440 ok=439 bad=0 selfref=1 faults=0 backslash=31 rc=0`；纸内 `head = ac43cd942871cd8aa76ddd31e539dc5f139c4b7b`（代码+证据批提交；取证时 HEAD）。双命令：blob id = `git rev-parse :<path>`；内容 sha256 = `git cat-file blob <blob> | sha256sum`。

**W86 后到件登记（契约⑩，收尾批后落盘）**：`evidence/raw/w86/check_anchors_w86_final.txt` 内容 sha256 `7cd9807f0dc5e5adb9bf5f4146161ec494aff39bb9a6138d454b6e03801807c7` / **2902 B（工作树 LF 口径）**；head = `ac43cd942871cd8aa76ddd31e539dc5f139c4b7b`；summary `scanned=38 checked=30 ok=30 mismatches=0 empty=8`（比证据批时点 35/27 多 3 件 = 本波三份收尾文档入树后重跑）。该件为收尾批后到件，不在证据批 MANIFEST 16 行内，按契约⑩另登记锚点、字节不动。

## 九、明确未做 / 边界

- 未做：`core-design` 拆分（用户未给值）；`core-kernel` 二选一；发现 A；两版定版；MCP 端到端；1M 满窗；显式 LENGTH（A-10 登记观察）；账本体检（A-11）；终态锚搬 CI；3b-ext 掩码；解析器窄修（纯 retry 帧）；四闸门 selftest 生产入口推广；`empty=8` 分类。
- 不写成通过：MCP ⛔vacuous；1M R4 永久边界；M4 ⛔vacuous；纯 retry 帧边界；「测试全绿」≠「行为级必红已证」；4B 智商判定只对当次实测负责、不跨波外推。
- 隐私：外审原文不整件入档；不入仓会话历史 / 凭据 / 端点标识（型号名、URL、provider 名）/ 设备型号序列号 / SSID / 本机绝对路径 / 私人图片 / 整段 logcat / 截图 /「建议下一链做什么」类前瞻指令。
- 后续波候选（**仅登记，不构成排期承诺**）：显式 LENGTH 端到端；账本体检；解析器窄修（纯 retry 帧）；终态锚搬 CI；`empty=8` 分类。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：① 本交接；② `docs/analysis/w86-acceptance.md`；③ `docs/06-deferred-ledger.md` 的 W86 段；④ `evidence/raw/w86/` 全部件（MANIFEST + 绿纸 + g0/g2/g2b/g3/g4/g5/g6 + check-anchors 两件 + DET + 真机 probe / journal tail / device log tail + 变更报告 + 脱敏前诊断件）；⑤ `docs/w86-dispatch.md` 派单卡（裁决留痕）；⑥ 代码批 `ac43cd9` 的 `.kt` + `build.yml` 改动（diff 可查）。

**制品（不含）——硬边界**：会话历史 / 凭据 / 端点标识（型号名、URL、provider 名）/ 设备型号序列号 / SSID / 本机绝对路径 / 私人图片 / 整段 logcat / 截图 /「建议下一链做什么」类前瞻指令。

**边界声明**：CI 结论见 §七（不得把「纯 `.md` 提交无 Build run」读成构建失败）；门禁 selftest GREEN 为 W86 脱敏后实测；MCP ⛔vacuous；1M R4 永久边界；「未触发」≠「已通过」；行级留痕 ≠ 销账（本波零销账）；4B 判定为模型侧、非 app 缺陷；M4 vacuous 不冒充通过。
