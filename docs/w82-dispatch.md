# W82 派单卡 — 外审分歧裁决 / 门禁真修 / 两处文件级下沉 / 锚点订正

> 基线 `main 1720a7e`（W81 收尾 tip）。现役仓 `harness-v2`。本卡由主理人执笔（方案席 spawn 后 27m52s `429 token plan entitlement exhausted`、零落盘，按「429 ⇒ 主理人接手、不重试 spawn」处置）。
> 三份外审：R1《W81 深度审查与挂账分析及 W82 修补建议》、R2《W81 深度审查·挂账分析·W82 路线修补建议》、R3《W77–W81 五波增量审查（README 线）》。
> **裁决前置方法论**（W81 固化）：驳回外审命题前必须 ①逐字引原命题 ②给现役树必失败复现配方或标注时点差。本卡所有「不成立/过时」均附实测命令与输出。

---

## 一、用户裁决与输入（逐字登记，不推断）

用户 W82 开工指令中的裁决值：

| 项 | 用户逐字 | 本波落实 |
|---|---|---|
| 节奏 U5 | 「依旧不要『判据升级→全空转→重新取证』零改动循环」 | 每件改动必须可指到行为/证据变化；本波零纯判据重跑 |
| 端点 U3 | 「API nvidia节点多个模型供测试（all 40rpm,free endpoint），密钥像往常一样留于真机」 | 真机多模型行使，密钥不回灌、不入仓 |
| MCP U4 | 「MCP暂不测试，仅作理论推演」 | ⛔vacuous 维持，不新增端到端判据 |
| 流程 | 「先进行本地 UI 及功能测试及 adb调试（工作空间里编译工具），真机测试没问题老规矩推仓库及 CI 构建」 | 本地闸门链 → 真机 → 推仓 → CI 四字段 |
| 交接 U6 | 「handoff 不把推断写成事实」 | 交接逐条标「实测 / 外审值 / 推断」 |
| 制品 | 「交外部审查团队的制品清单（不含 会话历史、凭据、端点标识、『建议下一链做什么』）」 | 交接 §十 硬边界 |

**未给值、本波悬置（不代裁）**：`core-kernel` 余 1 的二选一（`:core-log` 新模块 vs 上限 450→500）；发现 A 方向（修/不修/先证潜伏面）；两版《我的裁决》定版；`core-overlay` 零测试源集表态。**core-design 模块级拆分**：W81 派单卡 #16 已裁「独立成波、独占验证周期」，本卡维持 —— 本波只出设计参数（§三.4），不动手。

---

## 二、外审分歧逐条裁决

编号 `A-n`（R1）、`B-n`（R2）、`C-n`（R3）。「改方向」= 是否改变现役实现/登记。

### 2.1 P1 级

| # | 原命题（逐字摘要） | 实测复核 | 裁决 | 验收判据 |
|---|---|---|---|---|
| A-1 / B-1 | R1：「绿纸 sha/bytes/head 三字段错（1864/`7d050645`/`652b860` vs 实际 1839/`c8d459fa`/`0671896`）」 | **成立**。主理人实跑：`git cat-file blob c7fa1a07… \| wc -c` = **1839**、`sha256sum` = **c8d459fa…**；工作树 `wc -c` = 1864 / `7d050645…`（CRLF 口径）；纸内首行 `head = 0671896…`；`git rev-parse HEAD:<file>` = 同一 blob `c7fa1a07…` | **改方向=是**。订正 `docs/analysis/w81-acceptance.md` §七 与 `docs/handoff-20261202-wave81.md` §八 三值为 LF blob 口径；补「`8268735` 脱敏重出后 head 随取证时 HEAD 变化」；台账 W81 段补绿纸锚点行（四字段 + 双命令 + 三限定，与 W74–W80 同格式） | 两处数值 == 实测；台账 W81 段含「绿纸锚点」四字段；`check-anchors.py`（A-11）对该四元组通过 |
| B-2 | R2：「交接 §八 `:68` / §九 `:73` / §十 `:83` 三处『CI 未触发/阻塞』与 §七 双绿自相矛盾」 | **成立**，且 R1 补充 `:3` 也是旧结论 ⇒ **四处**（`:3` / `:68` / `:73` / `:83`） | **改方向=是**。四处改为「首个 PAT 401 阻塞 → 换第二枚后同批提交推送成功，双 run success（见 §七）」，**保留 PAT 过程事实**（删过程反而丢失对账链） | `grep -c 'CI 未触发\|CI 行：阻塞' docs/handoff-20261202-wave81.md` = 0（历史叙述句除外） |

### 2.2 P2 级（门禁真缺陷）

| # | 原命题 | 实测复核 | 裁决 | 验收判据 |
|---|---|---|---|---|
| A-2 | R1：「`GATE_SELFTEST_PATHS` 在正常入口可静默绕过：`GATE_SELFTEST_PATHS=docs bash gate` rc=0，只扫 docs」 | **成立**。`scripts/w46-local-secret-gate.sh:160-174` 只判「变量非空」；正常入口（`:358` case 之后）不清理、不提示 | **改方向=是（安全门禁静默旁路，必修）**。正常入口检测到该变量非空 ⇒ 打印 `SCOPE_LIMITED=<值>` 并 `exit 2`（fail-closed）；`--selftest` 分支内保留（内部机制） | 造 `_w82/x/probe.txt` 含真路径形态 + `GATE_SELFTEST_PATHS=docs bash scripts/w46-local-secret-gate.sh` ⇒ **rc=2 且输出含 `SCOPE_LIMITED`**；不设变量时同树 rc=1（RED） |
| A-3 | R1：「`trap ... RETURN` 不覆盖 SIGTERM，杀 selftest 后探针留在 index」 | **成立**。`:221` 为 `trap '...' RETURN`；RETURN 只覆盖正常返回 | **改方向=是**。改 `trap cleanup EXIT INT TERM`，handler 内 `git rm --cached -f` + `rm -f` 后 `exit 143/130`（EXIT 走正常路径不额外 exit） | 副本脚本 STATE 2b 后注入 `sleep 30`，等探针入 index 后 `kill -TERM` ⇒ `git ls-files --error-unmatch _w48/forceadd_probe.jsonl` 非 0、文件不存在 |
| A-4 | R1：「g2/g3/g4 头部加 `dirty=`（各 2 行）」 | 事实成立（三件 0 处 `dirty`）；**但三件是 MANIFEST_w81 已锚定的证据件** | **改方向=否**（取 R1 同段第二选项）。理由：改字节 ⇒ MANIFEST_w81 哈希变 ⇒ 绿纸重出 ⇒ 锚点重登记链（W79 三次重登教训）；可读性由 B-4 逐件 head 对照表解决。文档侧措辞改「code-clean / evidence-dirty」 | `git diff` 对 `evidence/raw/w81/g{2,3,4}_*.txt` 为空；`verify-manifests` 不变 |
| A-5 | R1：「`MANIFEST_w79` 补『输入反斜杠 / 展示层归一、字节不动』口径（台账已声称，实物未改）」 | **成立**。`grep -c 反斜杠 evidence/raw/w79/MANIFEST_w79.txt` = **0**；台账 `:1215` 却写「已补」 | **改方向=是（改台账，不改证据字节）**。台账 `:1215` 改为如实表述：W81 台账曾登记「已补」，W82 复核实物未含（`grep -c` = 0），口径以 W81 段文字为准，`MANIFEST_w79` 字节不动 | 台账句与 `grep` 结果一致；`git diff` 对 MANIFEST_w79 为空 |
| A-6 | R1：「STATE 5 依赖本机 `_w12_archguard.log`，干净克隆 SKIP」 | **成立**。`:264-268` 走 `[ -f "$src" ]` 分支 else SKIP | **改方向=是（机制修，非文档免责）**。selftest 内**自生成**临时样本（`printf` 造一行类日志到 `_w49/selftest_src.log`，取 hash 登记于临时 LEGACY 表或直接复用双键逻辑），使 STATE 5 在干净克隆也行使 | 干净副本（无 `_w12_archguard.log`）跑 `--selftest` ⇒ 输出无 `SKIP STATE 5` 且 `SELFTEST_FAILS=0` |
| A-7 | R1：「W81 `g3b` 5 个失败未逐条列表，期望 `SELFTEST_FAILS=1`」 | **成立**（证据件 `g3b` 记 5 个失败，其中 3 个为注入字面自命中连带） | **改方向=是（W82 重出，不动 W81 件）**。W82 失败注入用**副本脚本**（`cp` 到 `_scratch/` 后 `sed` 注入 never-match，不写 tracked 树），期望失败集合可归因、逐条列出 | W82 注入证据含 `SELFTEST_FAILS=` 与每条失败 ID 全文；tracked 树 `git status` 干净 |
| A-8 | R1：「changed-files 报告只盖代码批 19/29 文件」 | **成立** | **改方向=是**。W82 报告按全范围 `1b64169..<W82 交付提交>` 生成，抬头写明区间与两批拆分 | 报告文件数 == `git diff --stat` 计数 |

### 2.3 P3 级（口径/文字）

| # | 原命题 | 实测 | 裁决 | 验收 |
|---|---|---|---|---|
| A-9 | 「Arch guard 26 条 vs 脚本 28 条」 | 成立（历史标签漂移，W81 验收物原样复述 26） | **改方向=否（注明）**。不改 `build.yml` job 名（改会让历史 run 的 job 名对照断点）；文档统一写「28 条判据（27 OK + 1 VACUOUS）；CI job 名历史标签为 26」 | 验收物/交接 W82 段措辞统一 |
| A-10 | 「`mask_screens_w81.py` docstring 写 W80；`99%%` 笔误」 | 成立（`mask_check_w81.txt:6` 确有 `99%%`） | **改方向=否**（两件均为 MANIFEST_w81 锚定证据件；文字级、不影响判据）。W82 交接如实登记两处笔误、字节冻结 | `git diff` 对两件为空；W82 交接含登记句 |
| A-11 | 「加 `scripts/check-anchors.py`：扫 docs/** 的 blob/sha/bytes/head 四元组逐件复算；本地跑、不进 CI、不新增 G」 | 方向成立（锚点错值已连续三波复发） | **改方向=是（新增）**。实现按「证据路径 + 四元组」正则配对、前缀匹配（docs 用 `…` 截断）、逐件复算；`--selftest` 喂三组历史错值必须报红 | `python scripts/check-anchors.py` rc=0；`--selftest` rc=0 且含三条历史错值判红记录；不新增 G 编号、不进 CI |
| B-3 | 「CI `head_sha` 只给 9 位，三处应 40 位」 | 成立（三处 `826873594`） | **改方向=是**。补全 `82687359494b3d13638d627a12ab5cb6fa60ecc7` | 三处 40 位全文 |
| B-4 | 「W81 自身 4 套 head 无统一对照表」 | 成立 | **改方向=是**。`w81-acceptance.md` 补 §九「W81 head 身份表」：`1b64169`（precommit g0 / 门禁 selftest / 真机，dirty）/ `652b860`（四闸门 + 绿纸首版 + 账实）/ `0671896`（脱敏重出绿纸）/ `8268735`（CI 双 run） | 表覆盖四套 head，每行带「身份」与「dirty 与否」 |
| B-5 | 「`mask_check_w81` 退化：4022 是颜色数不是差分值，与 `device_probe:36` 口径冲突」 | 成立 | **改方向=是（文档侧）**。两件均为证据件（冻结）；在 W81 验收物 §六 与 W82 交接注明「带外 4022 为颜色数，W81 未做带外逐像素差分；W82 起恢复差分判据」 | W82 `mask_check` 含带外差分 0 实测；文档口径句在案 |
| B-6 | 「脱敏自扫面仍不覆盖证据文本」 | 成立（三次同型） | **改方向=是**。W81 交接 §八 收尾契约加「新增/修改的**证据文本**按 3b-ext 形态自扫（不只 tracked 脚本）」；W82 收尾契约同 | 契约句在案；W82 证据件自扫显式 rc |
| B-7 | 「『纯 docs run 不逐号累计』未入契约」 | 成立 | **改方向=是**。W81 交接 §八 加一句；W82 交接同 | 契约句在案 |

### 2.4 拆分与 W80 遗留

| # | 原命题 | 实测 | 裁决 |
|---|---|---|---|
| A-12 | R1 W82-0：`core-design` 下沉 `design/liquid/**`（**33 文件 4079 行**）为 `:core-design-liquid`，拆后 8521/12600 | ~~行数事实错误~~ **W83 订正：本行原写「liquid 886 行」是错的，外审 4079 正确**。W83 三法同值实算（`find\|sort\|xargs cat\|wc -l`、`git ls-files\|xargs wc -l`、逐文件 `awk`）均 = **4079 行 / 33 文件**；`motion/` 3 文件 242 行 ⇒ 合计 **4321 行**、拆后 core-design **8279/12600（余 4321）** | **本波不做模块级拆分**。理由：① W81 #16 已裁「独立成波」；② 用户本波未给值。**W83 只订正参数（§三.4）**，等用户一句话放行 |
| A-13 | R1：`RemoteLlmEngine.kt` 三函数外提 `HttpFailureClassifier.kt`（499→~449） | 实读确认：`configFailure` / `classifyHttpFailure` / `looksLikeContextOverflow` 在 `:434-498`，纯函数、只依赖 `adapter.contextLimitHint` 与 `looksLikeContextOverflowMessage` | **改方向=是（文件级下沉，不新增 Gradle 模块）**。`contextLimitHint` 以 lambda 传入；同包 `core-engine` |
| A-14 | R1：`AgentRunner.kt` 外提 `cancel()` + `CANCELLED_MESSAGE` + `describe()`（199→~174） | 实读确认：`:182-189` cancel、`:191-198` companion | **改方向=是（文件级下沉）**。`internal class AgentRunnerCancel(activeRun, engine)` 承接；`activeRun` 降 `internal`；`AgentRunner.cancel()` 留 1 行委托。**顺带**把 `docs/01-architecture.md §6.2.1` 的窄窗说明在 KDoc 里指路（不重复正文） |
| A-15 | R1 W82-3.6：`core-kernel` 二选一 | 实读：`core-kernel` 只有 2 文件（`AgentLogStore` 207 + `AgentPolicy` 242 = 449/450），`AgentLogStore` 有 **31 个文件**引用 | **悬置（用户未给值）**。R1 的「5 个依赖方」低估，实际 31 文件引用 ⇒ `:core-log` 新模块的边成本远高于 R1 估算；本波不代裁，设计中继（§三.4） |
| A-16 | R1：`AttemptCancellation` 的 `stopSignal` 锁内取 + 1 条类级用例 | **部分不成立**。实读 `:43-44` `@Volatile private var stopSignal`；`:85` `stopSignal.await()` 在锁外 —— `CompletableDeferred` 自身线程安全 + `@Volatile` 保证引用可见性，**无数据竞争**；「1 条类级用例」已存在（`AttemptCancellationTest.stopDuringAnAttemptCancelsEveryLaterRegistrationUntilRunStart`，`:25-26` KDoc 点名） | **改方向=否（KDoc 补可见性一句）**。补 3 行 KDoc 说明「引用 `@Volatile`、`CompletableDeferred` 线程安全 ⇒ `await()` 锁外合法」；不新增用例、不改语义 |
| A-17 | R1：`SseEventParser` KDoc「上限−4」措辞 | **过时**。现文 `:53-56` 已写「分隔符最坏情况是 **4 字节**（`\r\n\r\n`；`\n\n` 2 字节、`\r\n\n`/`\n\r\n` 3 字节）……上限内最多能放 `上限 - 4` 字节」—— W80 已订正 | **改方向=否（已闭合）**。R1 该条为时点差 |
| A-18 | R1：`RemoteLlmEngineBackoffStopTest` 的 `delay(300)` 改轮询/放宽 | 实读 `:75` `delay(300)`：「等到第一次请求落地，再给 300ms 让它读完 429 并进入退避」 | **改方向=是（稳健性微修）**。改为「`hits` 达 1 后按 20ms 步进轮询至多 2s 等待 `events` 出现 `Failed(RATE_LIMIT)` 之前的状态稳定」不可行（退避期无事件）；取放宽：`delay(500)` + 注释说明「300ms 在慢 CI 上偶发不足；退避窗口 60s，多等 200ms 不影响判据」 |
| A-19 | R1：「验收『用户可见 60s』改『契约级加固』」 | 成立（`docs/handoff-20261202-wave80.md:7` 写「不再让『停止』等满 60s」；应用路径本就被 `job.cancel()` 打断） | **改方向=是（受控回改 + 注记）**。该句后加括号注记「W82 订正：应用路径本就被 `job.cancel()` 打断，本项为契约级加固（`AttemptCancellation` 信号不随重试丢失）」；不改历史结论 |

### 2.5 台账治理（C 系列）

| # | 原命题 | 裁决 |
|---|---|---|
| C-1 | R3：R1/R2/R3 逐条裁决 22 项；执行侧「AgentRunner 199 腾行五波未动」 | **部分采纳**：本波 A-14 落地外提（199→~174），但**不改状态列、不销账** |
| C-2 | R3：账实机械钩子（`git diff name-only` vs 交接 §五 自动比对） | **本波不做工具**，以 `changed-files-report.sh` 全范围报告承担（A-8）；钩子工具留下波 |
| C-3 | R3：脱敏前置机械化 | **部分采纳**：B-6 契约扩面（证据文本自扫）；脚本化钩子留下波 |
| C-4 | R3：153 OPEN 状态列不动 | **维持**，本波零状态列变更、零 `W82-` 行 |

---

## 三、执行路线

### 3.1 波次结构（四提交，交付判据锚唯一代码提交）

| 批 | 提交 | 内容 | CI 预期 |
|---|---|---|---|
| 1 | 第 0 车（纯 docs） | §二 A-1/A-5/A-9/A-10/A-11(脚本另批)/B-1/B-2/B-3/B-4/B-5/B-6/B-7 + A-19 注记 | Secret scan 跑；Build 因 `paths-ignore` 跳过（W29 只声明） |
| 2 | 代码批 | A-2/A-3/A-6 门禁修 + A-13/A-14 两处外提 + A-16 KDoc + A-18 测试时序 + `check-anchors.py` | Build + Secret 双跑（交付锚） |
| 3 | 证据批 | `evidence/raw/w82/` 全套 + `MANIFEST_w82` + 绿纸 | Secret 跑；Build 跑（证据入 `evidence/raw/*` 不跳过） |
| 4 | 收尾批 | 验收物 + 交接 + 台账 W82 段 + 制品清单 | Secret 跑；Build 跳过（纯 docs） |

### 3.2 顺序与依赖

1. **第 0 车**先落（锚点订正必须在任何新证据生成前完成，否则新绿纸一进仓，旧锚点订正又变成「对旧纸说新话」）。
2. **代码批**：门禁两修与 `.kt` 外提同批（域不冲突：`scripts/*.sh` vs `core-engine/**`、`core-agent/**`）。
3. 本地闸门链：`localbuild` → `arch-guard`（仓库根）→ `fulltest` → 门禁 selftest 三态（GREEN / 注入 RED / 旁路封堵 / SIGTERM 清理）→ `arch-guard-selftest`（后台）→ `verify-manifests`。
4. **真机**：唤醒三步法 → 三步安装 → DET 双编 + 装机 sha → 多模型矩阵 → 停止三证 → journal → 脱敏截图（带内单色 + 带外逐像素差分 0）。
5. **证据批**：绿纸按「先提交证据批 → 生成绿纸 → 登记内容 sha256 → 最终文档提交后再算 blob id」顺序（W79 三次重登教训）。
6. **收尾批**：台账 W82 段（零 `W82-` 行 + 行内注记）→ `check-row 82` rc=0 → 三处数字相等 → 制品清单。

### 3.3 必红/自证判据清单（每件改动一条）

| 改动 | 判据 | 期望 |
|---|---|---|
| 门禁旁路封堵 | `GATE_SELFTEST_PATHS=docs bash gate`（树内含真路径探针） | rc=2 + `SCOPE_LIMITED` |
| 门禁旁路封堵（正控） | 不设变量同树 | rc=1（RED 命中） |
| trap 信号清理 | 副本 STATE 2b 后 `kill -TERM` | index 无探针、文件不存在 |
| 门禁 selftest | 完整 `--selftest` | `SELFTEST_FAILS=0` / rc=0 |
| 门禁注入 | 副本脚本 `MNT_RE` 改 never-match | rc=1 + 失败项逐条可归因 |
| STATE 5 自生成样本 | 临时移走 `_w12_archguard.log` 跑 | 无 `SKIP STATE 5` |
| RemoteLlmEngine 外提 | 现有 `RemoteLlmEngine*Test` 全绿 + 行数 ≤ 460 | 行为不变 |
| AgentRunner 外提 | 现有 `AgentRunner*Test` 全绿 + G12 ≤ 185 | 行为不变 |
| check-anchors | `--selftest` 喂 W79/W80/W81 历史错值 | 三条全红 |
| 锚点订正 | `check-anchors.py` 对 W81 四元组 | rc=0 |

### 3.4 留给后续波的设计参数（本波不执行）

**core-design 模块级拆分（W83 候选）**：
- 拆出量：`liquid/` 33 文件 **4079 行** + `motion/` 3 文件 242 行 = **36 文件 4321 行**；拆后 core-design **8279/12600（余 4321）**；只拆 liquid = 4079 行、8521/12600。〔W83 订正：原写 886/1128/11472 错误，三法同值实测 4079/4321/8279。〕
- 新模块名建议 `:core-design-liquid`（禁 `feature-*`）；包名不变。
- 6 处必改面：`MODULES`（16→17）、`LINE_CAPS`（新模块 `600|4400`，core-design 12600 不动）、`MAIN_PATHS`、`CJK_SCAN_PATHS`、`FORBIDDEN_EDGES`（其余 16 模块各加一条 + 自身一条）、`arch-guard-selftest.sh preflight()`；另加 `settings.gradle.kts` include + `01-architecture.md` 两张表。〔W83 订正：原写 `600|1400`，4321 行进去首跑即 VIOLATION。〕
- 直接 import 边：`app`（**2 文件**：AppNavHost / AppScaffold）、`feature-chat`（1）、`core-overlay`（1）。〔W83 订正：原写 app 3 文件。〕
- 代价：新增 Gradle 模块的独立验证周期（`assembleDebug` + `fulltest` + `arch-guard-selftest` 全链）。

**core-kernel 二选一（需用户字面）**：
- 实测：模块 449/450，仅 `AgentLogStore`(207) + `AgentPolicy`(242)；`AgentLogStore` 被 **31 个文件**引用（R1 估「5 个依赖方」低估）。
- 选项① `:core-log`：边成本 31 文件可达性核查 + 6 处必改面；选项② 上限 450→500：需用户裁决（违反「禁调 LINE_CAPS」铁律，须用户显式覆盖）。

---

## 四、风险与历史坑

1. **blob id 漂移**：绿纸含 `head = <sha>` 行，任何后续提交都会改 blob id ⇒ 顺序必须是「证据批提交 → 生成绿纸 → 登记**内容 sha256**（稳定）→ 最终文档提交完成后 → 再算并登记 **blob id**」。
2. **台账段级点名 N 个 ID ⇒ 行内必须 N 个注记**：W82 段落笔后立即 `check-row-annotations.sh 82` 求 rc=0。
3. **handoff 正文禁 `W<数字>-<数字>` 复合形态**：G20 全文扫 handoff 会把 `W82-1M` 之类误判为挂账号。写法：两段拼接并注明。
4. **证据件字节冻结**：`evidence/raw/w79|w80|w81/**` 一律不动（A-4/A-5/A-10/B-5 均按此处置）。W82 新证据另立目录。
5. **行数复算口径**：任何行数复算必须逐文件 `awk 'END{print NR}'` 累加；`find | xargs wc -l | tail -1` 会静默少算。**W83 订正（A-12）**：`liquid/` 实测 4079 行，本条早期版本把外审 4079 疑为分批坑产物的说法不成立（三法同值复核见 W83 派单卡 §二 A-1）。
6. **PAT**：只 URL inline 一次性、不落盘、不新增 remote；`GIT_TERMINAL_PROMPT=0 ... -c credential.helper=`。
7. **真机**：灭屏时 `pm install-commit` 永久挂起 ⇒ 安装前 `KEYCODE_WAKEUP` + 验证 `SCREEN_STATE_ON`；`input text` 非 ASCII 会 NPE；IME 弹起时发送键 bounds 漂移 ⇒ 每次 dump 取实时 bounds。
8. **子代理 429**：本波方案席已 429（27m52s 零落盘）；后续派单若 429 ⇒ 主理人接手、不重试 spawn。
