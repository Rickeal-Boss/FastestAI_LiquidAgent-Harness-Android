# W82 交接 — 门禁旁路封堵 / 信号清理 / 两处文件级下沉 / 锚点机械校验

> 基线 `main 1720a7e`（W81 tip）。代码批 `1d4c1aa`、证据批 `1bc2672`。**推仓与 CI 状态见 §七**。现役仓 `harness-v2`。

## 一、本波做了什么（一段话）

按用户「读记忆 + 上十波 handoff + OPEN 行、深度裁决分歧、先本地与真机再推仓 CI、不要零改动循环」推进。三份外审（R1 深审 / R2 路线 / R3 五波跨度）**19 项分歧逐条裁决**（`docs/w82-dispatch.md` §二）：**两处门禁真修** —— `GATE_SELFTEST_PATHS` 的静默旁路改 fail-closed（外审实测「`GATE_SELFTEST_PATHS=docs` 时全树探针 rc=0」，修后 rc=2 且打印 `SCOPE_LIMITED`）、`trap RETURN` 改 `EXIT`+`INT`/`TERM`（外审实测「杀 selftest 后探针留在 index」，修后 `staged=1 → exit=143 → in_index=no`）；`STATE 5` 改**自生成样本**（不再依赖本机历史日志，干净克隆不再 SKIP）。**两处文件级下沉**：`RemoteLlmEngine` 499→429（错误分类外提 `HttpFailureClassifier.kt`）(W88 订正：现役 458 行，W86 retryMillis 消费 +29；本注记只更新现役值，历史时点值保留)、`AgentRunner` 199→183（cancel/常量/describe 外提 `AgentRunnerCancel.kt`，G12 余量 1→17）。新增 `scripts/check-anchors.py`（绿纸四元组机械复算，23 条 0 误差）。**第 0 车**先把 W81 的绿纸三元组订正到 LF blob 口径、清交接四处「CI 未触发」旧结论、补 W81 自身 head 身份表。真机三模型逐字 + 停止三证 + journal 64 对 0 孤儿 + 脱敏截图带外差分 0。

## 二、分歧裁决摘要（要点，全文见派单卡）

1. **绿纸三元组（R1 P1-1 / R2 P1-2）**：成立。实测 LF blob = `c8d459fa…` / 1839 B / `head = 0671896…`；原登记 `7d050645…` / 1864 B / `652b860…` 为「CRLF 工作树字节 + 首版 head」混抄。**改文档，不改证据字节**。
2. **交接四处 CI 结论（R2 P1-1）**：成立。`:3` / `:68` / `:73` / `:83` 改为「首个 PAT 401 → 换第二枚后双 run success」，保留 PAT 过程事实。
3. **门禁旁路 / 信号清理（R1 P2-1/P2-2）**：均成立且为真缺陷（安全门禁静默旁路 / 探针残留 index）。**真修**，非文档免责。
4. **`g2/g3/g4` 加 `dirty=`（R1 P3）**：**不采纳**（改字节会引发 MANIFEST→绿纸→锚点重登记链）；取 R1 同段第二选项 —— 文档侧措辞改「code-clean / evidence-dirty」，可读性由 W81 自身 head 身份表（本次补）解决。
5. **`MANIFEST_w79` 补口径句（R1 P3-5）**：实测 `grep -c 反斜杠` = 0（实物未含该句，台账 W81 段曾声称已补）。**改台账措辞如实登记**，证据字节不动。
6. **`g3b` 失败态表述（R1 P3-1）**：成立。W82 用**副本脚本**注入（不写 tracked 树），失败集合 2 个（STATE9d+9f）可逐条归因；W81 历史件字节不动。
7. **`Arch guard 26 vs 28`（R1 P3-4）**：注明口径（「28 条判据（27 OK + 1 VACUOUS）；CI job 名历史标签 26」），不改 `build.yml` job 名（避免历史 run 名对照断点）。
8. **`core-design` 模块级拆分（R1 的 P0 建议）**：**本波不做**。行数事实修正 —— R1 写「`design/liquid/**` 33 文件 4079 行」，实测 `liquid/` **33 文件 886 行** + `motion/` **3 文件 242 行** = 1128 行（R1 自身 §十 已警告 xargs 分批坑，其 4079 与仓内任何子树不符）；且 W81 派单卡 #16 已裁「独立成波、独占验证周期」。本波只出设计参数（派单卡 §三.4）。
9. **`core-kernel` 二选一（R1）**：**悬置**（用户未给值）。实测 `AgentLogStore` 被 **31 个文件**引用（R1 估「5 个依赖方」低估），`:core-log` 边成本远高于估算。
10. **`AttemptCancellation` 锁内取（R1）**：**部分不成立**。`stopSignal` 为 `@Volatile`、`CompletableDeferred` 自身线程安全 ⇒ 锁外 `await()` 合法，挪进锁会在等待期锁住 `register`；「1 条类级用例」已存在。只补 KDoc 可见性说明。
11. **`SseEventParser` KDoc「上限−4」（R1）**：**过时**。现文 `:53-56` 已是 4 字节口径（W80 订正）。
12. **`changed-files` 报告范围（R1 P3-2）**：成立。W82 报告用全范围 `1b64169..HEAD`。
13. **`mask_check` 口径（R2 P2-5）**：成立。W81 的「4022」是颜色数不是差分值；W82 恢复「带外逐像素差分 0」判据（实测 bbox=None）。
14. **脱敏自扫扩面 / 纯 docs run 契约（R2 P2-6/P2-7）**：成立，写入 W81 与 W82 交接收尾契约。本波实测两次自命中（g2/g4 含本机路径、device_probe 含端点词）均被门禁抓出并当场脱敏 —— 判据在工作。
15. **台账治理 / 153 OPEN**：维持。零状态列变更、零 `W82-` 行。

## 三、门禁修法（根因 → 处置 → 判据）

| 项 | 旧态（外审实测） | 修法 | 新态（本波实测） |
|---|---|---|---|
| 旁路 | `GATE_SELFTEST_PATHS=docs bash gate` ⇒ **rc=0**（全树探针被漏） | 正常入口检测非空 ⇒ `SCOPE_LIMITED` + **rc=2**；selftest 内部经 `GATE_SELFTEST_INTERNAL=1` 放行（6 处子调用） | 四态 rc=1 / **2** / 1 / 0 |
| 信号 | 杀 selftest 后 `_w48/forceadd_probe.jsonl` 仍在 index | `trap cleanup EXIT` + `INT`/`TERM` 内 `exit 130/143` | `staged=1 → exit=143 → in_index=no / file_exists=no` |
| STATE 5 | 干净克隆 `SKIP STATE 5`（依赖本机 `_w12_archguard.log`） | 自生成样本 + 临时册（`LEGACY_HASHES` 命令级覆盖） | `RED same-content new path hit (double-key OK)` / `dup removed: GREEN`，无 SKIP |
| STATE 1 证据 | 只打 ROUTE1/3 | 补打 `ROUTE2_HITS` | 三路计数齐全 |

完整 `--selftest`：`SELFTEST_FAILS=0` / GREEN / rc=0（119s）。失败注入（副本脚本，`MNT_RE` → never-match）：`SELFTEST_FAILS=2` / RED / rc=1（STATE9d + STATE9f）。

## 四、两处文件级下沉

| 文件 | 前 → 后 | 余量 | 判据 |
|---|---|---|---|
| `RemoteLlmEngine.kt` | 499 → **429**（W88 订正：现役 458 行，W86 retryMillis 消费 +29；本注记只更新现役值，历史时点值保留） | 1 → 71 | core-engine 104 条全绿 |
| `AgentRunner.kt` | 199 → **183**（G12） | 1 → 17 | core-agent 298 条全绿 |

全仓 40175 → **40224（+49）** = 两新文件的 header/package/import/KDoc 拆分开销（W66 先例 +41 同型）；`TOTAL_LINE_CAP 42500` 未动。

**必红变异如实登记**：M1（删 `markCancelled`）、M2（删 `job.cancel`）**均不红** —— `executeLoop` 的 `catch (CancellationException)` 与 `engine.stop()` 分别兜住，三步互为冗余；M3（删 `engine.stop`）未行使（会让 `job.join()` 永久挂住）。**不外推为「行为级必红已证」**；外提正确性由 958 条全绿 + 真机停止三证保证。

## 五、账本与守恒

- 台账 **216 / 53 CLOSED / 153 OPEN / 10 CARRIED**（awk 实跑，零变化），段数 56→**57**，零 `W82-` 行。
- `check-row 82` rc=0（点名 1 个 ID：`W16-03`，行内均有 W82 注记）。
- `verify-manifests`：**24 份 / 388 行 / ok=387 / bad=0 / selfref=1 / rc=0**（W82 18 件）。
- 零 `@Test` 增删（958→958）/ 零阈值 / 零 CI job / 零新增 Gradle 模块。

## 六、四闸门 + DET + 真机

| 闸 | 结果 |
|---|---|
| 0 3b-ext 三路 | precommit rc=0（head `c3bcb76`）；代码提交后 rc=0（head `1d4c1aa`，dirty=yes 如实标注） |
| 1 出包 DET | DET-1 双删重编同 sha `d3f25e58…` / 68,558,522 B；DET-2 装机包同 sha；**首编 `802b4093…` / 68,964,852 B 登记为增量打包残留、不作锚** |
| 2 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 **40224**/42500、core-engine 1850/2600、core-agent 6467/6500、core-design 12600/12600、G12 **183/200**、G20 149 |
| 3 arch-guard selftest | **31/31 PASS**（365s） |
| 4 fulltest | **958/0/0/0**（15 模块有结果） |
| 门禁 selftest | GREEN rc=0（119s）；注入 RED rc=1 |

真机（Android 13 有线 adb，唤醒三步法，端点以 A–C 代称）：三模型逐字（`W82ECHO1/2/3`）→ 停止收敛三证（UI 3.7s 回「发送」/ journal `cancelled=true` activeMs=8156 / 设备日志 `run cancelled chars=0`）→ 对照全库 64 对（true 8 / false 56）→ journal 120→128 行 4 对 0 孤儿 → 脱敏截图应用栏 y=125..330 打码（带内主色 99.84%、**带外逐像素差分 0**）。MCP 未测（仅理论推演）；1M 满窗未行使（R4 永久边界）。

## 七、推仓与 CI（公开 API 四字段）

**推送**：`1720a7e..1bc2672`（三提交一次推送：第 0 车 `c3bcb76` → 代码批 `1d4c1aa` → 证据批 `1bc2672`）。PAT 只作 URL inline 一次性使用，仓内不存任何 token，不新增 remote；本波一次推送成功（W81 轮换后的第二枚仍有效）。

**CI（公开 API 四字段）**：交付判据 = **Build `46927959687` success / Secret scan `46927959744` success**，head_sha=`1bc2672766096b3db27aaf56ffd494e0c275f4b9`（push `1720a7e..1bc2672`，事件 push）。Build 五个 job 全 success（Assemble Debug / Unit tests / Arch guard **28 条判据（27 OK + 1 VACUOUS；job 名历史标签 26 条）** + mutation selftest / Lint baseline / Secret scan gitleaks + trufflehog），逐步实取含 `Verify evidence manifests (mechanical parser + real manifests)` 与 `Reconcile EXPECTED_TESTS with real @Test count`。curl 直连 + cache-busting（`?_t=`）实取。

**tip 声明**：收尾批（本交接 + 验收物 + 台账 + 绿纸）为纯 docs/证据提交，其 run 按 W29 只声明存在、不累计、不作交付锚。

## 八、收尾契约（一次性终止）

- ① `check-row 82` rc=0 ✅；② 状态列 awk 216/53/153/10、段 57、零 `W82-` 行 ✅；③ 九类脱敏 tracked + untracked 复扫显式 rc=0 ✅（本波两次自命中由门禁抓出：`g2`/`g4` 含 `<workspace>` 前路径、`device_probe` 含端点词）；④ `verify-manifests` rc=0 绿纸入仓 ✅；⑤ `changed-files-report 1b64169..HEAD` 入证据 ✅（全范围，A-8 订正）。
- ⑥ **纯 docs run 不逐号累计**（W29 口径）：`paths-ignore` 跳过 Build 的提交只声明存在、不累计、不宣称 tip。
- ⑦ **新增/修改的证据文本按 3b-ext 形态自扫**（不只 tracked 脚本）：三次同型泄漏源都是新生成的证据文本。
- **绿纸锚点（当场登记）**：`evidence/raw/w82/verify_manifests_w82_final.txt` git blob `fa0eb201f7c07eb4ad11611c47e6f79fb182c657`、内容 sha256 `3c59c58549fd03cbdfc728d2234b457f1cb17d2877f797ccae39f23fa9adc3d9` / **1912 B（LF blob 口径；工作树 CRLF 1938 B 不是锚点）**；summary `manifests=24 rows=388 ok=387 bad=0 selfref=1 faults=0 rc=0`；纸内 `head = 1bc2672766096b3db27aaf56ffd494e0c275f4b9`。双命令：blob id = `git hash-object <file>`；内容 sha256 = `git cat-file blob <blob> | sha256sum`。三限定：取证时 HEAD = 证据批、交付锚 = CI 双 run head_sha、重出时 head 变化需重登记。
- **机械复核**：`python scripts/check-anchors.py` 23 条 0 误差；`--selftest` 三组历史错值全红。

## 九、明确未做 / 边界

- 未做：`core-design` 模块级拆分（独立成波，设计参数见派单卡 §三.4）、`core-kernel` 二选一（待用户字面）、发现 A、两版《我的裁决》定版、MCP 端到端、1M 满窗、doze 强杀、端点 D。
- 不写成通过：MCP ⛔vacuous；1M R4 永久不得写通过；「测试全绿」≠「行为级必红已证」（§四）；端点 D 未行使。
- 已知笔误登记（证据字节冻结，不改）：`mask_screens_w81.py` docstring 写 W80；`mask_check_w81.txt` 有 `99%%`。
- **新增环境事实（写入交接，供后续波复用）**：`MSYS_NO_PATHCONV=1` 全局 export 会让 `git -C /d/...` 返回 rc=128 ⇒ 门禁证据头退化为 `head = <non-git-tree>`（不参与判定、rc 语义不变，但证据无身份）。取证脚本里 MSYS 只前置到 adb 命令，不要全局 export。
- 隐私：外审原文不整件入档；不入仓会话历史 / 凭据 / 端点标识 / 设备序列号 / 本机路径 / 私人图片 / 整段 logcat。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：① 本交接；② `docs/analysis/w82-acceptance.md`；③ `docs/w82-dispatch.md`（19 项裁决 + 执行路线 + 拆分设计参数）；④ `docs/06-deferred-ledger.md` 的 W82 段 + `W16-03` W82 行内注记 + W81 段绿纸锚点补登；⑤ `evidence/raw/w82/` 全部件（MANIFEST 18 行 + 绿纸 + g0 两件 + g2/g3/g3b/g3c/g3d/g4 + DET APK 哈希 + 真机 probe/log tail/journal/脱敏图/打码校验/打码脚本 + 锚点校验 + 变更报告）；⑥ W81 三份文档的 W82 订正（`docs/analysis/w81-acceptance.md` §六/§七/§八/§九、`docs/handoff-20261202-wave81.md` §一/§七/§八/§九/§十、`docs/analysis/w80-acceptance.md` 无改动）、`docs/handoff-20261202-wave80.md` §一 措辞注记。

**制品（不含）——硬边界**：会话历史 / 凭据（含本轮 PAT 与任何 token）/ 端点标识（型号名、URL、provider 名）/ 设备型号序列号 / SSID / 本机绝对路径 / 私人图片 / 整段 logcat /「建议下一链做什么」类前瞻指令。

**边界声明**：CI 结论见 §七（不得把「纯 docs 提交无 Build run」读成构建失败）；`--selftest` 完整 rc=0 为 W82 修后实测；MCP ⛔vacuous；1M R4 永久边界；「测试全绿」不等于「行为级必红已证」；行级留痕 ≠ 销账（本波零销账）「未触发」≠「已通过」。
