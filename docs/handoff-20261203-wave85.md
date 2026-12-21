# W85 交接 — 第 0 车收口波：W84 尾巴收净 / 审查器自账统一 / 后到件登记制度化

> 基线 `main 4909359`（W84 tip）。代码批 `21795f1` + `5303a9d`，证据批 `7242025`。**推仓与 CI 状态见 §七**。现役仓 `harness-v2`。

## 一、本波做了什么（一段话）

按用户「读记忆 + 上十波 handoff + OPEN 行、深度裁决分歧、先本地与真机再推仓 CI、不要零改动循环」推进。四份外审（呈主理人线 / 深度线 / 晚间线 / 校验器自账线）分歧逐条裁决（§二，全文见 `docs/w85-dispatch.md`）。**本波是 W84 的尾巴收净波，不是新代码波**：① 契约⑧权威行两处改指终态件（此前指代码批时点件 28/20，真终态 32/24）；② W84 两件后到终态证据补 sha256/bytes/head 锚点，契约⑩补「后到件另登记」口径，`gen-manifest 84` 差值对账 `14−12=2`；③ 停止三证第 3 证（设备侧落盘日志行）本波真机新行回灌新证据件，不改 W84 冻结件；④ g0 补第五态带探针正控（响亮放行 + 命中明细同现，排除静默旁路）；⑤ 变更报告补六批 + W84 五批对照行；⑥ `verify-manifests` 加不变式 `rows == ok+bad+selfref`（与 check-anchors 五元组同物种），`check-anchors` 输出行路径展示层改正斜杠；⑦ `w83-acceptance` 时点值订正、`w84-acceptance` 判据命令订正、tip 第五笔声明。真机：三模型逐字（A/B/C 全 ✅）+ 停止三证（A 上行使）+ journal 83 对 0 孤儿。

## 二、分歧裁决摘要（逐条，全文口径见派单卡与台账 W85 段）

| # | 分歧 | 裁决 | 依据 |
|---|---|---|---|
| 1 | 契约⑧权威行指旧件旧值（四报告一致） | **改方向=是**：两行改指 `_final.txt` / 32/24 | grep 实证两处指代码批时点件，终态行本就给对，信息没丢但权威行没同步 |
| 2 | 两件终态证据无锚点 + 同源判据避开本波（呈主理人线 P1-2） | **改方向=是**：补锚点登记 + 契约⑩口径 + 差值对账 | `gen-manifest 84` 产 14 vs 入仓 12，差恰为两件 final；sha 实算与报告一致 |
| 3 | 停止三证第 3 证缺入仓证据件（呈主理人线 P1-3 / W72 同型） | **改方向=是**：本波真机新行回灌 W85 新件 | W84 `device_log_tail` 14 行全渲染行、判据行 0 命中；本波新行 `chars=0 rounds=1` 入仓 |
| 4 | g0 四态丢带探针正控（呈主理人线 P2-1） | **改方向=是**：补第五态 | 态 3 无探针只证响亮标记，需带探针证命中明细不丢 |
| 5 | verify-manifests 不变式（校验器自账线建议 2） | **最小采纳**：加 `rows==ok+bad+selfref` 断言 + 单测正控 | 全仓 26 份预核验逐份成立，成本几行，不改判定语义 |
| 6 | 3b-ext 受控占位符（深度线 P3-5） | **否，维持纪律约束**：不加扫描面窄化 | W47/W82/W83 三波教训「任何收窄都是洞」；真根因是后到件没被同一套判据扫，本波 A-2 直接补这一环 |
| 7 | empty=8 分类（晚间线建议 3） | **登记悬置**：后续波候选 | 全为历史纯引用登记非缺陷；分类属新判据工程面，本波预算全在收口 |
| 8 | 代码波回座（校验器自账线建议 1） | **本波不做，如实登记**：后续波优先 | 用户本波指令全在收口真机链；W84 已是 21 波来首次双 P1 全收，不为「有东西可审」制造提交 |
| 9 | 模块拆分（晚间线建议 1） | **悬置**：等用户字面 | 销账权与排期权均在用户，本波不动状态列 |
| 10 | 变更报告批次 / 四闸门双时点 / tip 第五笔 / 跨波代称 / 判据命令 | **全部改方向=是** | 逐件实测成立，均为文字/登记层 |

## 三、判据（真修，逐件实测）

| 项 | 旧态 | 修法 | 新态 |
|---|---|---|---|
| verify-manifests summary | 六值计数，读者无法从一行复核分桶 | 加 `rows == ok+bad+selfref` 断言（破坏 rc=2）+ 单测正控 | 全仓 `411==410+0+1`；单测 16/16；反向必红 |
| check-anchors 输出行 | `OK   docs\`+路径（反斜杠） | 展示层归一 POSIX `/`（判定语义零变化） | `docs/` 正斜杠；五元组 32/24 逐值不变；selftest 11 态全绿 |
| 后到件登记 | 两件 final 全树无锚点 | `late_anchors_w84_in_w85.txt` 补 sha/bytes/head；契约⑩补口径 | `gen-manifest 84` 差值 `14−12=2` 可对账 |

**零 `.kt` 改动、零 `@Test` 增删（958→958）、零阈值、零 CI job、零新增 Gradle 模块。**

## 四、「未美化判据」如实登记

1. **端点 C 档位行为跨波差异**：W84 同档位固定输出 6 token，本波逐字通过；两波端点代称体系不同名（W83 三模型挂单一端点、W84 起 A/B/C 并行），**不据单一档位名断言同端行为波动**，只登记档位行为本身，跨波对照以 probe 内双轴为真值源。
2. **停止的结算时延**：`activeMs=17374`（点停止 → run 结算 17.4s，含阻塞读等待），不写成「秒断」、不当新缺陷。
3. **停止第 3 证 `chars=0`**：点停止时长题面刚开始生成、尚无内容吐出，与 inputChars=113 自洽，非缺陷；与 W84 的 `chars=3750`（已有内容）形态不同，如实登记。
4. **fulltest 模块数告警**：15 模块有结果 vs settings include 16，因 core-overlay 无测试源集，958 全绿；告警如实保留，不掩盖。
5. **3b-ext 复扫的正则误报**：本地扩展词表把后到件 head sha 的 `e4b` 子串当端点标识命中——经核为 `67f322214b80e4b9…` 的十六进制子串，非真实端点标识；门禁权威判据 rc=0（三路全 0）。

## 五、账本与守恒

- 台账 **216 / 53 CLOSED / 153 OPEN / 10 CARRIED**（awk 实跑），段数 59→**60**，零 `W85-` 行。
- `check-row-annotations 85` rc=0（段内点名 ID 数与行内注记数一致）。
- `verify-manifests`：证据批时点 26 份/411 行/ok=410/selfref=1/backslash=31 rc=0；绿纸 27 份/424 行/ok=423 rc=0。
- `check-anchors`：证据批时点 `scanned=32 checked=24 ok=24 mismatches=0 empty=8`；收尾批后终态见 `check_anchors_w85_final.txt`（契约⑧）。
- 零 `@Test` 增删（958→958）/ 零阈值 / 零 CI job / 零新增 Gradle 模块；Python unittest 15→**16**（新增不变式正控 1 条，不计入 Kotlin 958）。

## 六、四闸门 + DET + 真机

| 闸 | 结果 |
|---|---|
| 0 门禁四态 + 第五态 | 默认 rc=0 / `PATHS=docs` rc=2+SCOPE_LIMITED / `INTERNAL+PATHS` rc=0+`GATE_SCOPE_INTERNAL` / `INTERNAL` 空 rc=2+SELF_FAULT / **态5 带探针 rc=0 + 命中明细保留** |
| 1 门禁 selftest | GREEN `SELFTEST_FAILS=0` rc=0 |
| 2 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 40224/42500、G12 183/200、core-design 12600/12600、core-kernel 449/450 |
| 2b arch-guard selftest | **31/31 PASS**（261s，后台跑） |
| 3 fulltest | **958/0/0/0**（15 模块有结果） |
| 4 DET | 删包重编 `d3f25e58…` / 68,558,522 B —— 与 W83/W84 锚点及装机包逐字节一致（零 `.kt` 波） |

真机（端点 A–C 代称，Android 13 有线 adb，唤醒三步法）：A 逐字 `W85ECHO1` ✅（2.9k in / 147 out）、B 逐字 `W85ECHO2` ✅（1.8k in / 83 out）、C 逐字 `W85ECHO3` ✅（1.4k in / 7 out）；停止三证在 A 上行使：UI 回「发送」/ journal `cancelled=true activeMs=17374` / 落盘日志 `run cancelled: chars=0 rounds=1`；journal 166 行 / **83 对 / 0 未结算 / 0 孤儿**（true 10 / false 73）。MCP 未测（U4）；1M 满窗未行使（R4）；截图未回灌；未回灌整段 logcat / 凭据 / 账号字段。

## 七、推仓与 CI（公开 API 四字段）

**推送**：`4909359..19f4ffb`（**四提交**：代码批 `21795f1` → 代码批 `5303a9d` → 证据批 `7242025` → 收尾批 `19f4ffb`；绿纸与终态 check-anchors 并入收尾批）。PAT 只作 URL inline 一次性使用、不落盘、不新增 remote；push 后回干净 URL。

**CI（公开 API 四字段，curl 直连 + cache-busting 实取）**：

- **代码面交付锚 = `19f4ffb` 的 Build `47124031879` success**（head_sha=`19f4ffb31dba…`，事件 push；五 job 全 success：Lint / Arch guard (26 guards + mutation selftest) / Unit tests / Secret scan / Assemble Debug (JDK 21)）。
- **Secret 面 = `19f4ffb` 的 Secret scan `47124031714` success**。
- 四字段：`47124031879` Build / completed / success / push / `19f4ffb`；`47124031714` Secret scan / completed / success / push / `19f4ffb`。
- 本波四提交同一 push ⇒ CI 为 push head 跑，Build 覆盖全部代码改动（两个代码批 + 证据批 + 收尾批）。
- 回填本段后的纯 `.md` 提交按 `paths-ignore` 跳过 Build、只跑 Secret —— 按 W29 只声明存在、不作交付锚。

## 八、收尾契约（一次性终止，W85 版）

- ① `check-row-annotations 85` rc=0 ✅；② 状态列 awk 216/53/153/10、段 60、零 `W85-` 行 ✅；③ 脱敏 tracked + untracked 复扫 rc=0 ✅（g2/g3 归档抬头路径形态字面脱敏为 `<workspace>`，门禁默认入口三路全 0）；④ `verify-manifests` rc=0 且 W85 绿纸入仓 ✅；⑤ 变更报告按「本波区间 + 提交批次」抬头 ✅（补 W84 五批对照行）。
- ⑥ 含证据件的 docs 提交 run 只声明存在（W29 口径）：不累计、不宣称 tip。
- ⑦ 新增/修改的证据文本 + docs 文本按 3b-ext 形态自扫（W84 扩至 docs，本波延续）。
- ⑧ **收尾批落盘后必须重跑 `check-anchors.py` 并把输出入证据**（W83 立、W84 首次终态真执行、W85 延续：`evidence/raw/w85/check_anchors_w85_final.txt`）。
- ⑨ **描述句不得抄写被禁字面量**：文档描述门禁命中一律写形态名（如「盘符路径形态」「设备序列号形态」），不抄命中字面（自指递归）。
- ⑩ **门禁/清单生成顺序 + 后到件口径**（W85 修）：证据件落盘 → 脱敏复扫 rc=0 → `gen-manifest.py`（默认口径）→ 提交证据批 → 生成绿纸 → 登记内容 sha256 → 收尾批 → 再算 blob id。**清单为证据批时点快照；终态批后到件（如两件 final、绿纸）另登记锚点，`gen-manifest` 现态产物允许比入仓清单多后到件**（W84 P1-2 根因）。
- ⑪ **不变式入 summary**（W85 新）：verify-manifests 的 `rows==ok+bad+selfref`、check-anchors 的 `checked==ok+mismatches` 均为机器可对账不变式，破坏即 rc 非 0，不静默。

**W85 绿纸锚点（当场登记）**：`evidence/raw/w85/verify_manifests_w85_final.txt` git blob `01a2a2c36623d3b83d47e0a61cdb684ca2dd3429`、内容 sha256 `e965f4566c94f624d04f9b2ac840ecd0965370779adbfda965ffcfa2ed192663` / **2497 B（LF blob 口径；工作树 CRLF 2526 B 不是锚点）**；summary `manifests=27 rows=424 ok=423 bad=0 selfref=1 faults=0 backslash=31 rc=0`；纸内 `head = 72420258a06b18cce560014a8275faccf11ee4af`（证据批提交；取证时 HEAD）。双命令：blob id = `git hash-object`；内容 sha256 = `git cat-file blob | sha256sum`。

## 九、明确未做 / 边界

- 未做：`core-design` 模块级拆分（用户未给值）；`core-kernel` 二选一；发现 A；两版定版；MCP 端到端；1M 满窗；`retryMillis` 消费（登记观察）；显式 LENGTH 端到端（登记观察）；四闸门 selftest 生产入口推广（后续波）；empty 项分类（后续波）；3b-ext 受控占位符（复发再评）。
- 不写成通过：MCP ⛔vacuous；1M R4 永久不得写通过；端点逐字按实际 ✅/⛔ 登记；「测试全绿」≠「行为级必红已证」；停止结算时延不写成「秒断」。
- 隐私：外审原文不整件入档；不入仓会话历史 / 凭据 / 端点标识（型号名、URL、provider 名）/ 设备型号序列号 / SSID / 本机绝对路径 / 私人图片 / 整段 logcat / 截图 /「建议下一链做什么」类前瞻指令。
- 后续波候选（**仅登记，不构成排期承诺**）：代码波回座（读取点消费优先）；`empty=8` 三类处置；模块拆分（等用户字面）。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：① 本交接；② `docs/analysis/w85-acceptance.md`；③ `docs/06-deferred-ledger.md` 的 W85 段；④ `evidence/raw/w85/` 全部件（MANIFEST + 绿纸 + g0/g2/g3/g4/g5 + check-anchors 两件 + 真机 probe / journal tail / device log tail + DET + 后到件锚点登记 + 变更报告）；⑤ `docs/w85-dispatch.md` 派单卡（裁决留痕）；⑥ W84 文档两处指路订正（`handoff-wave84 §八⑧`、`w84-acceptance §一/§3.1`）+ `w83-acceptance §八` 时点订正。

**制品（不含）——硬边界**：会话历史 / 凭据 / 端点标识（型号名、URL、provider 名）/ 设备型号序列号 / SSID / 本机绝对路径 / 私人图片 / 整段 logcat / 截图 /「建议下一链做什么」类前瞻指令。

**边界声明**：CI 结论见 §七（不得把「纯 `.md` 提交无 Build run」读成构建失败）；门禁 selftest GREEN 为 W85 实测；MCP ⛔vacuous；1M R4 永久边界；「未触发」≠「已通过」；行级留痕 ≠ 销账（本波零销账）；后到件锚点为新增登记、W84 冻结件字节未动。
