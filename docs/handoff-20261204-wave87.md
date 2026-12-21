# W87 交接 — 结构专波：C1 core-design→:core-design-liquid / C2 core-kernel→:core-log

> 基线 `main 0442e2a`（W86 tip）。代码+证据批 `7e35cad`。**推仓与 CI 状态见 §七**。现役仓 `harness-v2`。

## 一、本波做了什么（一段话）

按用户「读裁决继续执行、不要零改动循环」推进 W87 结构专波（`W86未做项裁决.md` 唯一允许的真代码波）。**C1**：`core-design` 拆出 `:core-design-liquid` —— liquid/ 33 文件 4079 行 + motion/ 3 文件 242 行 = 4321 行整体下沉（awk NR 实跑与 W83 订正值逐字一致），拆后 core-design 8279/12600（余 4321），新模块 4326/4400（实占 + 拆分开销 5 行）。**C2**：`core-kernel` 拆出 `:core-log` —— AgentLogStore.kt 207 行 + 单测下沉（31 文件引用逐件复核），core-kernel 242/450（余 208），新模块 207/600；不取「上限 450→500」。6 处必改面全落（MODULES 16→18、LINE_CAPS、MAIN_PATHS、CJK_SCAN_PATHS、FORBIDDEN_EDGES、selftest preflight）+ settings include + 01-architecture.md 两张表 + AGENTS.md 模块表。验收：必红变异 M-C1/M-C2 实跑红→还原→绿（还原 sha 逐字节一致）；四闸门全绿（门禁三路 0、arch-guard PASS 27/1/0/0、selftest 31/31、fulltest 961/0/0/0）；DET 新锚 `dc0071ca…`；真机双端点闭环；journal 107 对 0 孤儿。

## 二、分歧裁决摘要（本波无外审分歧；用户裁决 C0/C1~C15 全部落笔）

| # | 裁决 | 落地 | 依据 |
|---|---|---|---|
| C0-1 | §九 四栏制（ⓐ永久边界/ⓑ已结案/ⓒ条件钩子/ⓓ待字面） | ✅ 本交接 §九 | 用户裁决原文 |
| C0-2 | 删除「后续波候选」段 | ✅ §九 无候选段 | 同上 |
| C0-3 | 悬置项补「截止波+到点预设」 | ✅ ⓓ 栏每行带截止波 | 同上 |
| C0-4 | 禁止清债波；唯一真代码波=C1 结构专波 | ✅ 本波即结构专波 | 同上 |
| C1 | core-design 拆 :core-design-liquid | ✅ 4321 行下沉 | 出口判据①~⑥全过（台账 W87 段） |
| C2 | core-kernel 拆 :core-log | ✅ 207 行下沉 | 出口判据①~④全过 |
| C3~C6 | 两版定版/解析器窄修/3b-ext 白名单/empty=8 | ✅ 结案，清单删除 | 裁决层关闭 |
| C7~C9 | 1M/MCP/终局表述 | ✅ 合并永久边界声明 | §九 ⓐ 栏 |
| C10~C14 | 发现 A/--redact-hits/终态锚 CI/selftest 推广/A-10 | ✅ 转 ⓒ 钩子 | §九 ⓒ 栏 |
| C15 | 账本体检 | ✅ 不排期 | 已由 W60 口径覆盖 |

## 三、判据（真修，逐件实测）

| 项 | 旧态 | 修法 | 新态 |
|---|---|---|---|
| C1 拆分 | core-design 12600/12600 顶格 | liquid/+motion/ 4321 行下沉 | core-design 8279/12600；新模块 4326/4400；M-C1 必红 |
| C2 拆分 | core-kernel 449/450 触顶 | AgentLogStore 207 行下沉 | core-kernel 242/450；新模块 207/600；M-C2 必红 |
| 全仓总量 | 40252/42500 | +5 拆分开销（recordLayer 可见性） | 40257/42500，TOTAL_LINE_CAP 不动 |

**零功能增量、零 `@Test` 增删（961 不变）、零阈值、零 CI job、状态列零动、零 `W87-` 行。**

## 四、「未美化判据」如实登记

1. **停止三证未行使**：本波端点响应 1.7-15.9s 完成，点停止时已结算（cancelled=false）；多次尝试（含工具链窗口 15.9s）均未命中停止窗口 —— 如实登记未行使，非 app 缺陷（操作时序），不冒充通过。
2. **DET 首编 ≠ 锚**：首编（增量残留）`ace75560…`/69,347,436 B 不作锚；删包重建两次同 sha `dc0071ca…`/68,558,522 B 才是本波锚（W82 口径）。
3. **门禁脱敏前红**：7 件证据文件含本机路径形态（localbuild 抬头/arch-guard root 行）route2 RED；Python 归一 `<workspace>`/`<userhome>`/`<device-serial>` 后三路全 0（脱敏前诊断即本文件登记，不保留 RED 件）。
4. **G7 扫描面未扩**：liquid/ 拆出后 G7 扫描面自然缩小；实测 core-design-liquid 零业务 import（rc=1），扩面属新增判据（M3 冻结净 0）不做 —— 如实登记，不写成「G7 已覆盖新模块」。
5. **4B 模型**：W86 已判模型侧智商问题、用户条件「未来不测」已触发，本波未再测（矩阵维持，恢复条件=用户显式要求）。

## 五、账本与守恒

- 台账 **216 / 53 CLOSED / 153 OPEN / 10 CARRIED**（awk 实跑），段数 61→**62**，零 `W87-` 行。
- `check-row-annotations 87` rc=0（NO_IDS：纯裁决段合法）。
- `verify-manifests`：终态 29 份/452 行/ok=451/selfref=1/backslash=31 rc=0（终态；证据批时点 453/452 因后到件剔除收敛）；绿纸同值（见 §八）。
- `check-anchors`：`scanned=40 checked=32 ok=32 mismatches=0 empty=8`（终态）。
- 零 `@Test` 增删（961→961）；Python unittest 16/16（不计入 Kotlin 961）；全仓 main 40252→**40257**（+5 拆分开销）。

## 六、四闸门 + DET + 真机

| 闸 | 结果 |
|---|---|
| 0 门禁默认态 | 三路全 0 rc=0（脱敏后） |
| 1 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 40257/42500、G12 183/200、G9 include=18 |
| 1b arch-guard selftest | **31/31 PASS**（343s，后台跑） |
| 2 fulltest | **961/0/0/0**（16 模块有结果） |
| 3 DET | 删包重建两次同 sha `dc0071ca…` / 68,558,522 B；装机包 pm path 拉回同值 |
| 4 verify-manifests | 29 份 / 452 行 / ok=451 / selfref=1 rc=0 |

真机（Android 13 有线 adb，唤醒三步法；设备型号属隐私边界不复述）：端点 1 W87ECHO1 完整闭环 —— 工具链 12 次（file_write/file_read/审批弹窗）、思考过程、轮次上限正常收敛、run_settled tools=12 cancelled=false activeMs=92354，落盘 w87probe.txt 逐字 W87ECHO1；端点 2 W87ECHO2 完整闭环 —— skill_list + file_write 审批、缓存 93.8%、run_settled tools=4 cancelled=false，落盘逐字 W87ECHO2；停止三证未行使（§四.1）；journal 214 行 / **107 对 / 0 未结算 / 0 孤儿**（true 12 / false 95）；deviceLogTail 仅 3 行脱敏判据（auto_compact=noop below_trigger / prefix fp changed=none）；MCP 未测（U4）⇒ ⛔vacuous；1M 满窗未行使（R4）；截图未回灌；整段 logcat / 凭据 / 端点标识零回灌。

## 七、推仓与 CI（公开 API 四字段）

**推送**：`0442e2a..7e35cad`（代码+证据批 `7e35cad`；收尾批纯 `.md` 随后）。PAT 只作 URL inline 一次性使用，不落盘、不新增 remote；push 后回干净 URL。

**CI（公开 API 四字段，curl 直连 + cache-busting 实取）**：推送 `0442e2a..2b11b10`（三提交同一 push：代码+证据批 `7e35cad` + 收尾批 `df1e739` + 后到件 `63b60bf` + CI 修复 `1ccb496` + head 订正 `2b11b10`，同一 push head `2b11b10`）。**代码面交付锚 = `2b11b10` 的 Build `47275538249` success**（五 job 全 success：Lint / Secret scan / Assemble Debug / Unit tests / Arch guard，含 EXPECTED_TESTS 961 对账）；Secret 面 `2b11b10` 的 Secret scan `47275538247` success。四字段：`47275538249` Build / completed / success / push / `2b11b100e5f42a40cf29525339803362189c8365`；`47275538247` Secret scan / completed / success / push / 同 head。

**W87 CI 红链补记（本波 W88 登记）**：后到件批 63b60bf 的 Build 47273899411 曾 failure（Unit tests job "Verify evidence manifests" 步骤，MANIFEST 内 check_anchors_w87.txt 旧行哈希过期），由 1ccb496 剔除该行修复；63b60bf 的 Secret scan 47273899487 success、tip 3e1ec9a 的 Secret scan 47276282467 success。失败已修复，此为 W29/W83 口径的披露链补登记。

## 八、收尾契约（一次性终止，W87 版）

- ① `check-row-annotations 87` rc=0 ✅；② 状态列 awk 216/53/153/10、段 62、零 `W87-` 行 ✅；③ 脱敏 tracked + untracked 复扫 rc=0 ✅（门禁三路全 0）；④ `verify-manifests` rc=0 且 W87 绿纸入仓 ✅；⑤ 变更报告按「本波区间 + 提交批次」抬头 ✅。
- ⑥ 含证据件的 docs 提交 run 只声明存在（W29 口径）：不累计、不宣称 tip。
- ⑦ 新增/修改的证据文本 + docs 文本按 3b-ext 形态自扫（evidence + docs 双面）。
- ⑧ **收尾批落盘后重跑 `check-anchors.py` 终态入证据**；head 由 `git rev-parse` 生成、at 由 `date -u` 生成，禁手写。
- ⑨ 描述句不得抄写被禁字面量：文档描述门禁命中一律写形态名。
- ⑩ 清单为证据批时点快照；后到件（绿纸、终态 check-anchors）另登记锚点，字节不动。
- ⑪ 不变式入 summary：verify-manifests `rows==ok+bad+selfref`、check-anchors `checked==ok+mismatches` 均为机器可对账。
- ⑫ `EXPECTED_TESTS` 同提交对账：本波零 @Test 增删，961 不动。
- ⑬ **后到件四元组由脚本生成**（W87 新）：sha256=`git cat-file blob <blob> | sha256sum`、bytes=`git cat-file -s <blob>`、head=`git rev-parse HEAD`、at=`date -u`，四项均不经人手（W86 P1-1 断根）。

**W87 绿纸锚点（当场登记）**：`evidence/raw/w87/verify_manifests_w87_final.txt` git blob `70330a75fb90c69e204f5ad62a27d89253d74b3a`、内容 sha256 `e7bf8d8ffda7e555a0539ef52b2ae39e956cb9b712c675e50a473b6d52b3727f` / **2669 B（LF blob 口径）**；summary `manifests=29 rows=452 ok=451 bad=0 selfref=1 faults=0 backslash=31 rc=0`；纸内 `head = 63b60bf18b2b6fb0f393c062c98e994d36faeb46`（绿纸生成时 HEAD；本件随 CI 修复批入仓）。双命令：blob id = `git rev-parse :<path>`；内容 sha256 = `git cat-file blob | sha256sum`。

## 九、明确未做 / 边界（四栏制，W87 起生效）

### ⓐ 永久边界（条件不成立，不得写成通过；只在首次落笔与口径变更时出现）

- **1M 满窗真压**（R4）：`PreStepBudget` 档位闸 + `RoundHeadGate 400k` 双阻断未解除时，任何「已验 / 可用 / 满窗通过」表述判红；每波只确认状态，不计净关闭率。
- **MCP 端到端**：`usesCleartextTraffic=false` 否决未解，0 server ⇒ ⛔vacuous；不推断「MCP 不可用」。
- **1M / MCP 的「终局」表述**：二者不实现且不得写成通过，不是「待办未完成」。

### ⓑ 已结案（裁决层关闭，不动状态列，不出现）

（无 —— C3~C6 已从清单删除，见台账 W87 段裁决落笔。）

### ⓒ 条件触发钩子（带触发信号 + 到点预设，只在触发时出现）

- **发现 A**（非 OR style 无条件发 `enable_thinking:true`）：触发信号 = 出现 `supportsReasoning=true` / supporting style 端点；到点预设 = 维持现状并留痕（修法需 wire 语义 + UI 文案 + `hardOffDowngraded` 三处联动，属 M1 方向项）。
- **--redact-hits 显示层掩码**：随批候选，只在门禁脚本本来就要改时同批落地；落地条件 = 必红变异 + selftest 两态、只改显示不改判定语义、不加白名单。
- **终态锚搬 CI**：并入现有 `unit-tests` job 作为 step，不新增 CI job；触发信号 = 下次 `build.yml` 因其他原因必须改动时随批。
- **四闸门 selftest 生产入口推广**：不逐项推广；确要加须同时删一条同型旧条款（M3 冻结净 0）。
- **A-10 显式 LENGTH 端到端**：随批补 1 条用例，同提交对账 `EXPECTED_TESTS`（现 961）；触发信号 = 下次真动 `generate()` 主循环 / `shouldRetry` / 断流重试链时。

### ⓓ 待字面（必须带截止波 + 到点预设；允许逐波列，到点自动执行）

（无 —— 本波用户裁决已全部给值，无悬置项。「无悬置项」指 §九 四栏清单，台账状态列 153 OPEN 口径不变。）

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：① 本交接；② `docs/analysis/w87-acceptance.md`；③ `docs/06-deferred-ledger.md` 的 W87 段；④ `evidence/raw/w87/` 全部件（MANIFEST + 绿纸 + g0/g2/g2b/g4/g5 + check-anchors + DET 三件 + 变异两件 + 真机 journal tail / device log tail + 变更报告）；⑤ 代码批 `7e35cad` 的模块/build/守卫改动（diff 可查）。

**制品（不含）——硬边界**：会话历史 / 凭据 / 端点标识（型号名、URL、provider 名）/ 设备型号 / 本机路径 / 私人图片 / 整段 logcat / 截图 /「建议下一链做什么」类前瞻指令。

**边界声明**：CI 结论见 §七（不得把「纯 `.md` 提交无 Build run」读成构建失败）；门禁默认态为脱敏后实测；MCP ⛔vacuous；1M R4 永久边界；「未触发」≠「已通过」；行级留痕 ≠ 销账（本波零销账）；停止三证未行使如实登记；DET 首编不作锚；G7 扫描面未扩如实登记。