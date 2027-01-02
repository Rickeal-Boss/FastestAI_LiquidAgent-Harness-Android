# AGENTS.md —— 本仓 agent 作业契约

> 给「未来接手本仓的 agent」看，不是人类入门文档（人看 `README.md`）。
> 本仓从 LiquidAgent（端侧优先）分叉而来，但**定位已变**：这是**纯 API 的 Android Agent Harness**，
> 端侧推理核心全部移除。凡旧仓文档里与「模型跑在设备上」绑定的判据，在本仓一律不适用。
>
> 纪律：本文件只写「能指到仓内既有机制」的规则。写不出出处的规则不写 —— 无出处的规则
> 会变成「看起来像规矩、实际无人执行」的装饰。
>
> `Verified as of 2027-01-02`（对照 W226 代码/文档批终态 tip `28e825a` 复核：27 模块表 / 闸门链命令 / CI 三工作流挂载面；
> 上一版戳 2027-01-01（W220 tip `5f7889c`））。
> **日期戳过期即视为可疑**：先复核再引用。

---

## 一、这个仓是什么

- **包名 / applicationId**：`com.rickeal.liquidharness`（debug 后缀 `.debug`）
- **模型在哪跑**：**云端**。本仓不含任何本地推理代码、不含模型权重、不下载模型。
- **核心资产**：Agent 内核（工具循环 / 审批闸门 / 上下文压缩 / 运行账本）、Skill 系统、MCP Client、
  多供应商远程引擎。UI 是这些能力的展示面，不是主体。
- **与旧仓的关系**：旧仓 `LiquidAgent`（`com.rickeal.agent`，Apache-2.0，同作者）是**来源**，不是依赖。
  可以搬代码（同许可），但**搬之前必须问「这条判据在 API 路径下还触发吗」** —— 不触发的就删，
  不要留成装饰。
- **历史起点**：本仓自 W152 起是 SHA-256 对象格式的全新历史；旧仓的 commit sha 在本仓不可寻，
  任何指路只能指本仓对象。

---

## 二、三条方法论底色（都从真实事故里长出来，别当口号）

1. **证据优先**：任何论断要能指到 `文件:行` / commit / 测试输出 / 真机日志。推断可以写，必须标【推断】。
2. **证伪优先于证实**：外审报告、交接文档、上一位 agent 的结论，**都可能不成立**。
   采纳任何处方前，先 `grep` 现役树核实它描述的状态还在不在（旧仓 W87 一次证伪 4 条外审，
   全是「报告查的是它那一版的树」）。
3. **「未触发」≠「已验证通过」**：没跑到的判据写「未走 / vacuous」，不能写成通过。
   「测试全绿」也不等于「口径被验证」—— 5 个纯函数单测对「谁来行使判据」是 vacuous 的。
4. **判定四态**：`✅ 通过` / `⚠️ 部分` / `⛔ 不适用` / `⛔vacuous`（判据没被行使）。结论必须落在其中一态。

---

## 三、构建与验证

```bash
# 唯一本地入口（注入 JDK/SDK/GRADLE_USER_HOME，不污染系统）
./scripts/localbuild.sh                 # 默认 :app:assembleDebug
./scripts/localbuild.sh test            # 全量 JVM 单测
./scripts/localbuild.sh :app:lintDebug  # lint
./scripts/fulltest.sh                   # 单测 + 解析 TEST-*.xml 汇总
                                        # （先 eval "$(bash scripts/localbuild.sh --env | grep '^export ')"）

# 本地闸门链（提交前全绿；与 CI 各 job 同口径）
bash scripts/arch-guard.sh              # 架构守卫（编号以脚本 id= 为准），必须在仓库根跑
bash scripts/arch-guard-selftest.sh     # 守卫自测：数十分钟，后台跑，终态看文件尾 selftest: <N>/<N> PASS
bash scripts/w55-probe-form-sync.sh     # 生产写点形态 ↔ PROBE_FORMS 认领自检（认领数波动即红）
bash scripts/w46-local-secret-gate.sh   # 3b-ext：路径/设备标识/PAT/端点名 自扫（含双分隔符转义形）
python3 scripts/verify_contract_status.py  # docs/03-contracts §五「现役状态」列机读对账
python3 scripts/verify-wave-anchors.py --latest  # 波次证据锚句对账（G10 四载体 ↔ g1 + g2 sha 链）
python3 -m unittest discover -s scripts/tests -p 'test_*.py'   # scripts 单测

# 证据链（每波；N = 波次号）
python3 scripts/gen-manifest.py <N>         # 生成 evidence/raw/w<N>/MANIFEST_w<N>.txt
python3 scripts/verify-manifests.py         # 证据清单逐件复算（文本 LF 归一 / 二进制原始字节）
bash scripts/check-row-annotations.sh <N>   # 台账行注记核对（参数是波次号）
```

- **裸 `./gradlew` 会失败**（JAVA_HOME 缺失）。必须走 `scripts/localbuild.sh` 或显式注入环境。
- 🔴 **凡 prose / commit message 出现的闸门数字，必须有对应证据件可寻**（W96/W97 两次外审点名）：写了
  「verify-manifests N 份 M 行」就要有 `verify_manifests_w*_final.txt` 入仓；写了「arch-guard PASS」就要有
  `g*_guard_w*.txt`。数字无件 = 欠账。**条数宣称必须有机器对账**（W224 补注，W223「24 条 vs 实算 21 条」）：
  「N 条 / N 份 / N 项」这类计数须有清单常量或测试钉（如 `assertEqual(21, len(REQUIRED_VARS))`），不得手算后写进文档。
- 🔴 **用户字面裁决留痕（W225 补注，W224 外审 P2-1）**：以「用户字面裁决」解锁的待字面项，载体须写明
  转述所在文件 + 日期 + 裁决要点原句（不抄用户原始提示词全文）；只写「用户裁决」四字不算留痕。
  对应行使须在台账段 / handoff 可寻；「执行面/销账」分层授权层级结论未获字面时，用词一律「行使（销账待字面）」。
  字面仅给动作名（如「扩表」）时，词条集合与排除面属执行面裁量——须在当波台账段**单列**
  「射程边界（执行面裁量）」并给出「实证 → 选词 → 验证」依据链，不得与授权句混写一行（W226 补注，W225 外审 P2-1）。
- **台账段内引用锚（W226 补注，M1；W223 提出，三波搁置后落地）**：仓内文档定位台账条目时，锚 = 波次段标题
  `### W<N> 段` ＋ 段内主键（如「ⓓ 待字面」行 / 「W<M> 勘误」行 / `W<id>` 表行行首），**不写绝对行号**
  （新波次段插在波次区头部，旧行号随波下漂；同族先例 = `verify-wave-anchors.py` ERRATA 去行号 W215、
  handoff 披露节章节号改锚 W225）。
- 🔴 **证据件必须带身份句**：`wave = w<N>` / `head = <完整 sha>`（本仓 SHA-256，64 位）/ `at = <UTC>` /
  `dirty = yes|no`（W78 起）。代码批提交后要在**干净树**重跑另存纸，不得拿提交前的 dirty 工作树纸冒充终态。
- **head 口径（W215 补注；W224 补第三语义）**：证据基线件（g1/g2/g3/g4/g5/aux/index）的 `head` = 本波代码批终态 tip；
  `ci_runs_w<N>.txt` 抬头的 `head` = 本波首笔按契约㉒补登的对象（上一波终态 tip = BASE）—— 两种口径并存，
  前者指「证据取自哪棵树」，后者指「补登哪一 tip 的双 run」。W223 纸起出现第三种历史语义：`ci_runs` 抬头
  `head` = 本波代码批终态 tip（W223 实测）；三字段 `registered_head / push_head / closing_head` 齐全时以三字段为准。
- **ci_runs 三字段（W220 补注，W219 外审 P2-4）**：`ci_runs_w<N>.txt` 纸头写全 `registered_head`（契约㉒ 补登对象 =
  上一波收尾批 tip）/ `push_head`（本波推送 head）/ `closing_head`（本波收尾批 tip，双 run 由下一波首笔补登）
  三字段；`head` 行保留历史原值不回改（W218 纸 = 补登对象、W219 纸 = 推送 head，两种历史语义并存，以三字段为准）。
  **closing_head 写纸口径（W222 补注）**：证据批写纸时收尾批尚未提交、自身 sha 不可知 ⇒ closing_head 允许留空
  （带「双 run 由下一波首笔按契约㉒补登」说明），下一波首笔回填全 sha 并追加补登段——w219/w220/w221 三波实践
  支撑，非缺陷；若收尾批之后还有纯文档尾笔，其 Secret-only run 一并在下一波首笔补登段登记（Build 按
  paths-ignore 0 run，不算绿也不算红）。
- 🔴 **证据链**：每波产物进 `evidence/raw/w<N>/`（`g1_guard` / `g2_mutations` / `g3_fulltest` / `g4_apk` /
  `g5_device` / `aux_gates` / `ci_runs_w<N>` / `index.md` / `MANIFEST_w<N>.txt`），一律 `.txt`（`.gitignore`
  静默排除 `*.log`）。顺序固定「最后一改 → `gen-manifest` → `verify-manifests` → 3b-ext 复扫 → 锚句对账
  （W222 起 `finalize-evidence.sh` 四步一体，缺脚本/命中即红；第 4 步 = `verify-wave-anchors --latest`，
  ⓓ-② 收口，与 CI 同口径）」
  （或一条命令：`bash scripts/finalize-evidence.sh <N>`）；CI 的
  `Verify evidence manifests` 差集非空即红。
- 🔴 **契约㉒（tip 补登）**：每次推送后，为**上一次 tip** 在 `ci_runs` 补登 Build 与 Secret scan 两个 run 的
  id / 结论 / head / 时间；本波 tip 由下一波首笔补。漏登即上述差集判红。
- 🔴 **handoff 披露与勘误节惯例（W223 补注；W224 补结构性约束句；W225 章节号改锚）**：每波 handoff「披露与勘误」节（标题以『披露与勘误』为准，章节号随波次结构可变，W224 起在 §3）的复核范围须含**收尾批**
  （以当波最终 tip 的完整提交链为准）；本波对上一波载体的**受控回改**须逐件登记（文件 + 改动性质 +
  原件 git 历史指路，W74 准入③）；不得只列到代码批或漏登受控回改（W221→W222 同型复发）。
  证据批写纸时收尾批 sha 尚不可知 ⇒ 范围可先写至代码批并括注证据批/收尾批，由**下一波**补全为完整链并补齐
  漏登件（首笔或同波更早批完成均可——W225 先例：W224 handoff §3 实由 W225 批A `e6695e3` 补全；
  与 closing_head 同型结构性约束，W224 补注、W226 放宽）。
- **g2 纸形态（W223 补注，W222 外审 P2-1；W224 口径订正）**：当波 g2 变异纸必须用可解析块形态——`[cN]` 行首 +
  `file=` + `sha_before=`（等号前无空格）+ `RESULT=RED` + `restored_ok=True`，参照 w220/w221 纸；
  `verify-wave-anchors.py::parse_g2` 对当波纸解析 0 条即格式漂移（现役对无空格 `sha_before=` 字面解析 0 条走
  FAULT；带空白形 `sha_before =` 的绊线放宽与波号门槛仍挂 ⓓ-⑦ 待用户字面）。
- 🔴 **测试基线同提交对账**：`.github/workflows/build.yml` 的 `EXPECTED_TESTS` 必须与严格行首 `@Test` 实数相等
  —— 新增 / 删除测试必须在**同一次提交**里改常量（现值以 `build.yml` 为准，不抄进文档）。
- **`CURRENT_WAVE`**（`build.yml`）：须 ≥ `evidence/raw/` 下最大波号，否则 fail-closed。
- **本地环境**：JDK 21（`_j2env/jdk/`）、Android SDK（`_j2env/sdk/`）、Gradle 缓存（`_j2env/gradle-home`）。
- **沙箱出网走 MITM 代理**：JVM 需 `-Dhttp.proxyHost=127.0.0.1 -Dhttp.proxyPort=<port>`，
  否则 PKIX 证书错误。`localbuild.sh` 已处理。
- **真机**：`_j2env/sdk/platform-tools/adb.exe`（PATH 里没有 adb）。设备 某 OPPO 机型 / Android 13（SDK 33）。
  含设备路径的 adb 命令（`push` / `pm install` / `dump /sdcard/…`）必须 `MSYS_NO_PATHCONV=1` 前置，源路径用
  Windows 盘符形态；该变量不得留在同 shell 再跑 gradle。读设备二进制用 `adb exec-out`。

### 🔴 安装前必须唤醒设备（2026-10-29 实测）

**灭屏状态下 `pm install-commit` 会永久挂起**（无输出、无退出码），`adb install` 直接返回
-1。根因不是 adb 参数，而是 ColorOS 在灭屏后把**安装服务一起冻住** —— 与已知的
「灭屏 ~10s cgroup 冻结」同源。

正确姿势：

```bash
A=_j2env/sdk/platform-tools/adb.exe
$A shell input keyevent KEYCODE_WAKEUP
MSYS_NO_PATHCONV=1 $A exec-out screencap -p > /tmp/s.png   # 确认不是全黑
# 再走 install-create / install-write / install-commit 三步
```

判据：截图非全黑 **且** 能读到桌面或应用界面。只做 `KEYCODE_WAKEUP` 不够 ——
AOD 状态下屏幕仍可能是黑的。

### 安装三步法（比 `adb install` 可诊断）

```bash
S=$(MSYS_NO_PATHCONV=1 $A shell pm install-create -r -t -S <bytes> | grep -o '\[[0-9]*\]' | tr -d '[]')
MSYS_NO_PATHCONV=1 $A shell pm install-write -S <bytes> $S base /data/local/tmp/x.apk
MSYS_NO_PATHCONV=1 $A shell pm install-commit $S     # 成功输出 "Success"
```

分步做的好处：挂起时能立刻定位是「写」还是「提交」卡住，而 `adb install` 只给一个 -1。

---

## 四、模块边界（编译能过 ≠ 架构没坏）

模块清单以 `settings.gradle.kts` 的 `include` 为准（G9：include 条目数 == `arch-guard.sh` 的 `MODULES` ==
实际目录数）；职责与行数预算的权威表在 `docs/01-architecture.md` §二。

| 模块 | 职责 | 禁止 |
|---|---|---|
| `:core-model` | 纯数据契约 | 依赖 Android API、依赖任何其他本仓模块 |
| `:core-kernel` | 策略基座（AgentPolicy） | 依赖 `:core-model` 以外的任何模块 |
| `:core-context` | 会话上下文策略：SwitchGuard / SettledCompressPolicy | 只许依赖 `:core-kernel` / `:core-log` / `:core-model` |
| `:core-log` | 诊断日志环形缓冲 | 依赖 `:core-model` 以外的任何模块 |
| `:core-net` | HTTP 传输、SSE 字节级分帧、JSON-RPC 编解码、URL 校验 | 依赖 `core-agent` |
| `:core-engine` | 多供应商 adapter、请求构造、流解码、工具增量装配、重试与取消 | 依赖 `core-agent`、持久化、设计系统、`feature-*` |
| `:core-agent` | 内核：工具契约/审批/prompt/记忆与技能工具 | 依赖 `core-data`、依赖 `feature-*`、依赖 UI、回指 `:core-agent-loop` |
| `:core-agent-loop` | 运行编排：TurnLoop/GenerationRound/上下文预算/400 自愈/AgentRunner 门面 | 依赖网络/引擎实现/持久化/UI |
| `:core-agent-run` | run 载体 + 工具执行管线：TurnContext/RunState/ToolCallExecutor/ToolApprovalFlow/ToolResultCommit（W203 自 core-agent-loop 拆出，包名保留） | 依赖网络/引擎实现/持久化/UI（只许 `:core-agent`/`:core-model`/`:core-kernel`/`:core-log`；core-context 仅 testImplementation） |
| `:core-chat` | 会话纯状态层：`AgentEvent` 归约、UI 状态、压缩区描述 | 直连网络 / 持久化 / 设计系统 / `feature-*` / `app`（只许 `:core-model`、`:core-agent`、`:core-agent-loop`） |
| `:core-chat-state` | 会话运行状态：ChatViewModel/ConversationOps | 依赖网络/引擎实现/设计系统/其它 feature |
| `:core-chat-history` | 对话历史装配：手动压缩/气泡↔history 映射/流缓冲（零 Android/零 ViewModel/零 IO） | 依赖网络/引擎实现/持久化/UI（只许 model/chat/context/kernel） |
| `:core-skills` | SKILL.md 解析与目录 | 反向被 `core-agent` 依赖实现（只经接口） |
| `:core-mcp` | MCP Client | 同上 |
| `:core-data` | 持久化（端点/密钥/会话） | 依赖 `feature-*` |
| `:core-design` | 设计系统（Glass 组件层） | 依赖业务模块 |
| `:core-design-liquid` | 渲染内核（liquid/ + motion/） | 依赖任何模块（零 project 依赖） |
| `:core-design-interactive` | 交互动效层：阻尼拖拽 + 交互高亮（W203 自 core-design-liquid 拆出，包名保留） | 零 project 依赖（只认 androidx/kotlinx）；消费者 = `:core-design`、`:core-overlay` |
| `:core-overlay` | 覆盖层 UI：会话抽屉、页签导航条 | 只许依赖 `:core-design` / `:core-design-liquid`（消费者 = `:app-ui`；W216 拆分后 `:app` 不再直接消费） |
| `:feature-chat` | 会话 UI + ViewModel | 依赖其它 `feature-*`、`app` |
| `:core-diagnostics` | 会话诊断域：诊断页 + 工具轨迹卡（W203 自 feature-chat 拆出，包名保留） | 只许 `:core-model`/`:core-data`/`:core-chat`/`:core-design`；消费者 = `:feature-chat`、`:app-ui`（W218 订正：原写 `:app`，实为 `:app-ui` 接线） |
| `:feature-settings` | 端点/MCP/审批/诊断 管理 UI | 依赖其它 `feature-*`、`app` |
| `:core-settings-extras` | 设置附加域子页：MCP 管理双屏 + 记忆页 + ExtrasViewModel（W203 自 feature-settings 拆出，包名保留） | 只许 `:core-model`/`:core-data`/`:core-design`/`:core-log`/`:core-mcp`；消费者 = `:feature-settings` |
| `:feature-tools` | 文件浏览页 + 工具页 | 依赖其它 `feature-*`、`app`、`core-data` |
| `:feature-skills` | 技能管理页 + 新建技能 | 依赖其它 `feature-*`、`app` |
| `:app-ui` | 壳 UI 层：导航 / 脚手架 / 路由 / 转场（W216 自 `:app` 拆出，包名保留） | 依赖 `feature-*` / `core-*`；仅被 `:app` 消费（`app-ui ↛ app`，壳回调经 `ShellCallbacks` 注入） |
| `:app` | 壳、DI 装配、进程入口 | 承载业务逻辑 |

- **禁边的唯一出处 = `scripts/arch-guard.sh` 的 `FORBIDDEN_EDGES`**；本表「禁止」列是人读摘要，与脚本冲突时以脚本为准。
- **DI 只走 `AppContainer`**（手写），不引入 Hilt/Dagger/Koin。
- **禁止依赖**：KSP / Room / Retrofit / Coil / 任何注解处理器 / 任何 JitPack 库。
  （OkHttp 允许；JSON 用 kotlinx.serialization。）
- 模块级 `repositories {}` 一律禁止（`FAIL_ON_PROJECT_REPOS`）。
- **新增 Gradle 模块**：`MODULES` / `LINE_CAPS` / `MAIN_PATHS` / `CJK_SCAN_PATHS` / `FORBIDDEN_EDGES` /
  selftest `preflight()` 六处必改 + `settings.gradle.kts` include + `docs/01-architecture.md` 两张表 +
  `README.md` 架构表（模块数与分层表，W205 补登记防同型漂移）。

---

## 五、内核纪律

1. **行数预算**：单文件上限与模块总量上限以 `scripts/arch-guard.sh` 的 `FILE_CAP` / `LINE_CAPS` 为准
   （G10，按模块不同），全仓硬顶 = `TOTAL_LINE_CAP`（扩容须经用户字面批准）。超了就拆，**不要调上限**；
   拆分是把行从原模块「搬」走，不给新模块加预算。（旧仓 `AgentRunner` 长到 2838 行、守卫余量 62 ——
   接一个新能力就踩线，这是本仓从第一天就要避免的死结。）
2. **新增能力前先问落点**：循环 / 工具执行 / 提示词组装 / 事件发射 / 压缩，各有归属文件。
   往 `AgentRunner` 里加分支是最贵的写法。
3. **事件序列改动必须先枚举路径矩阵**：`ToolResultReceived` / `ToolSkipped` 在 UI 侧
   **只更新不新建**（提前 return 必须自己保证轨迹创建点）；`ApprovalRequested` **无去重**。
4. **`runCatching` 不能兜协程内 IO**：吞 `CancellationException` 会让 Job 从 cancelled 变 completed。
   挂起点必须 `catch (c: CancellationException) { throw c }` 前置。纯阻塞 IO 不适用。
5. **取消语义**：SSE 是冷流，但 `stop()` 是显式调用，必须主动 `call.cancel()` ——
   否则 `readLine()` 会阻塞到 readTimeout，用户点停止毫无反应。
6. **「有内容但无 finish_reason」= 被截断**，不是正常结束。必须补终帧并留证据，
   否则半截回答会被当完整回答落库。
7. **契约状态列是机读契约**：`docs/03-contracts.md` §五的 `✅`/`♻`/`⛔` 由 `scripts/verify_contract_status.py`
   对账（✅/♻ 符号须存在、⛔ 零引用、冻结基线不漂）。改机制先改状态列；⛔ 机制不得无登记复活。

---

## 六、安全与密钥

- **API Key 绝不落明文**：Keystore 派生密钥 + AES-GCM 加密后再落盘；绝不进 APK、绝不进日志。
- **五处泄漏面都要兜**：用户输入 / 模型输出 / 工具参数 / HTTP 头 / 截图上屏。
  上屏风险 > 落盘风险（会进截图与 bug report）。
- **日志出口先脱敏再判 400**：`?k=x` → `?k=***`，只替换值保留参数名。
- 仓库**绝不含** `*.p12` / `*.jks` / `keystore.properties` / `*.env`。
- CI 的四个签名 secret 是 `KEYSTORE_BASE64` / `KEYSTORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD`；
  PKCS12 下 `KEY_PASSWORD` 必须等于 `KEYSTORE_PASSWORD`。

---

## 七、测试与门禁

- **测试框架 = `kotlin-test-junit` 跑在 JUnit4 上**（`gradle/libs.versions.toml`）：测试方法返回 `Unit`
  （Kotlin 里写 `fun x()`），**不要**写表达式体返回非 Unit。
  ⚠️ `kotlin.test` 的 `assertTrue` / `assertFalse` 参数序是 `(actual, message)`，与 `org.junit` 相反。
- 裸 `assertFailsWith {}` 收尾会让整个类 initializationError、全部用例不跑 —— 必须放在 `@Test` 内且断言其后无裸调用。
- **空跑不算通过**：`tests=0` 必须判红。`fulltest` 报「test-results 清不掉」是 Windows 句柄锁，
  拒绝判绿是正确行为。
- 纯逻辑（解析器 / 评分 / 压缩阈值 / SSE 帧）必须放可 JVM 单测的位置，不要埋进 Android 类。
- 静态守卫判据必须钉**行首代码形态**（`^[[:space:]]*fn\(`），裸子串匹配会被自家注释判成违规。
- **告警的量级本身就是判据**：全仓逐条告警 = 没有告警。已知例外显式登记带理由，只让**新**异常判红。
- **变异必红**：每个新行为配一条必红变异；注入后目标文件 sha256 必须变化，还原用备份原字节写回。
  没有独立变异的判据如实写「仅正控」，不得写成通过。

### 取证瑕疵类受控回改的准入（W74 起）

「历史证据不回改」约束的是**不改判定、不改数字**；取证件本身不可读 / 哈希口径错时，
允许受控回改，但必须同时满足四条，缺一即按篡改处理：

1. 可复算的根因（如 CRLF 归一、57 NUL），不是「看起来不对」；
2. 判定内容与计数逐行不变（重跑前后 diff 只允许编码 / 文件头差异）；
3. 同提交留订正记录 + 原件 git 历史指路；4. 清单行同步并跑 `verify-manifests.py`。

**适用范围（W75 订正，报告① P2-4）**：文档口径订正（措辞失实 / 算式 / 缺对照值）同属本准入 ——
「不改判定与计数」约束的是结论数字，措辞订正允许；但必须给出可复算根因、同提交订正记录与
**原件 git 历史指路**（指到本仓内可寻的提交，`git cat-file -t` 能验），否则按篡改处理。

---

## 八、CI

- 三个工作流文件（`.github/workflows/`，以现役内容为准）：
  - `build.yml`：零密钥，push main + PR 通配 + dispatch；job = assemble-debug / unit-tests / arch-guard /
    secret-scan / lint。unit-tests 跑 scripts 单测、`EXPECTED_TESTS` 对账、`verify-manifests.py`。
  - `release.yml`：tag `v*` + dispatch，带签名。
  - `secret-scan.yml`：**独立，对每个 push 都跑（含纯文档）** —— gitleaks + trufflehog 全历史、
    `check_endpoint_names.py`、`w55-probe-form-sync.sh`、`verify_contract_status.py`、`verify-wave-anchors.py --latest`、
    `arch-guard.sh`（W218 补挂：G20 读台账/handoff、G9/G10 读架构文档，纯文档提交此前零守卫）。
- **新建/切换分支第一件事 = 核对 `build.yml` 的 `on.push.branches`**。不在列表 ⇒ 推送 **0 run**，
  而 0 run 看起来和「构建通过」一模一样（旧仓有两个波次因此从未触发 CI）。
- **纯文档提交**：Build 按 `paths-ignore` 跳过（0 run，不算绿也不算红）；Secret scan 仍必跑 ⇒
  文档批也要看 Secret run。这是既定口径，不是绕过门禁。
- secret-scan 不 ignore 任何路径、禁止 `continue-on-error` / `|| true`。
- **Actions 默认 `bash -e`**：脚本里裸 `grep` rc=1 会直接终止步骤 ⇒ grep / 函数调用一律落在 `if` 条件内。
- 发布链只在 tag 上硬要求签名；分支/dispatch 缺 secret 时降级 debug 包并显式 `::notice::`。

---

## 九、提交

- 身份：`-c user.name="Rickeal-Boss" -c user.email="263587600+Rickeal-Boss@users.noreply.github.com"`。
- **凭据推送首选 `gh auth` / Git credential helper**（隐私扫描报告 Risk 8）：
  `gh auth login` 后 `git push` 自动用 token，不进命令行、不进 reflog、不留 shell history。
  **PAT inline URL 是兜底手段**：直接 `git push "https://<user>:<PAT>@github.com/<owner>/<repo>.git" <分支>`，
  不改 remote（remote 保持干净 URL）；仅一次性使用、绝不落盘，用完即轮换。
  ⚠️ inline token 仍可能残留在 shell history / 进程列表 中。
- push 真判据 = `git push --dry-run` 成功，不是 `git remote -v` 看起来对。
- 中文长 commit message 用 `git commit -F <file>`，不要塞进 `-m`。
- 推送后按 §三 契约㉒ 为上一次 tip 补登双 run。

---

## 十、任务契约三段式（W114 增补，D8）

> 来源：`docs/notes/w114-dclass-rule-values.md` §四。本节是**写派单的格式契约**，
> 与派单卡 §〇 对账表、验收物三列同源 —— 三处必须能逐条对上。

每项派单任务（无论代码 / 判据 / 文档）按三段写清，缺一段即退回：

1. **期望**：完成时世界是什么样（可判定的终态，不写「尽量」「酌情」）。
   允许引用 backlog 编号（A/B/C/D/E 类），不另造 ID。
2. **允许**：正向文件白名单（严格列举，列表外一个字节不许动）+ 禁止事项
   （git 写命令 / 全局常量 / 锁件）。并行轨按 `docs/w113-dispatch.md` §九边界表切分文件域。
3. **验证**：判据 = 机器输出（测试名 / 守卫 ID / 真机 journal 关键字）+ 变异必红方式；
   「仅正控」必须显式声明，不得写成通过。数字随 evidence/raw/w\<波\>/ 入仓。

三段与「四处数字相等」的关系：期望段产数字（目标值），验证段产证据（实跑值），
两值在验收物里逐条对账；对不上 = 未完成，不得以「已尽力」结项。
